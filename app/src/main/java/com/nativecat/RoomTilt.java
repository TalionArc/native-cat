package com.nativecat;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.Display;
import android.view.Surface;
import android.view.View;

/**
 * 냥이 방의 기울기와 흔들기(③). 담당: 팀원 A
 * 폰을 옆으로 기울이면 냥이가 낮은 쪽으로 데굴데굴 굴러가고(SensorManager 가속도 센서), 멈추면 일어선다.
 * 기울기는 들고 있는 자세를 기준으로 잰다. 켤 때 들고 있던 자세가 기준이고, 기울인 채로 두면 2~3초 사이에
 * 그 자세가 새 기준이 되어 냥이가 가운데로 돌아온다. 누워서 폰을 비스듬히 들고 켜도 냥이가 벽에 붙어 있지 않게 하려는 것이다.
 * 폰을 세게 흔들면 깜짝 놀란다. 냥이 방이 보이는 동안만(onResume ~ onPause) 켠다.
 */
public class RoomTilt implements SensorEventListener, Choreographer.FrameCallback {

    public interface Listener {
        void onRollStart(); // 빨리 굴러가기 시작했을 때 (한 번 굴러갈 때마다 한 번)
        void onShake();     // 세게 흔들었을 때
    }

    private static final float DEAD_ZONE = 1.5f;      // 기준보다 이만큼 덜 기울이면(m/s²) 평평한 것으로 본다
    private static final float PUSH = 65f;            // 기울기(m/s²) 하나에 붙는 가속도(dp/s²)
    private static final float FRICTION = 3f;         // 저절로 느려지는 정도(1/s)
    private static final float SPRING = 12f;          // 평평하면 가운데로 돌아오는 힘(1/s²)
    private static final float SETTLE = 0.4f;         // 기울인 채로 두면 그 자세를 새 기준으로 삼는 빠르기(1/s)
    private static final float ROLL_SPEED = 40f;      // 기울기에 밀려 이보다 빨리(dp/s) 갈 때만 구른다
    private static final float STAND_UP = 6f;         // 멈추면 일어서는 빠르기(1/s)
    private static final float SHAKE = 2.3f * SensorManager.GRAVITY_EARTH; // 이보다 세면 흔든 것
    private static final long SHAKE_GAP = 1500;       // 흔들기 반응 사이 최소 간격(밀리초)

    private final SensorManager sensors;
    private final Sensor accel;
    private final View cat;
    private final Listener listener;
    private final float density;

    private float gravityX;           // 옆으로 기운 정도(m/s², 저역 통과)
    private float baseX;              // 기준 자세의 기운 정도(m/s²). 켤 때의 자세에서 시작해 천천히 따라간다
    private boolean haveBase;         // 켠 뒤로 센서 값을 받아 기준을 정했는지
    private float x, v;               // 냥이 위치(px, 가운데가 0)와 빠르기(px/s)
    private float angle;              // 냥이가 구르며 돈 각도(도)
    private long lastFrame;
    private long lastShake;
    private boolean on, paused, rolling;

    public RoomTilt(Context context, View cat, Listener listener) {
        sensors = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        accel = sensors == null ? null : sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        this.cat = cat;
        this.listener = listener;
        density = context.getResources().getDisplayMetrics().density;
    }

    public void start() {
        if (accel == null || on) return;
        on = true;
        lastFrame = 0;
        haveBase = false;  // 첫 센서 값(지금 들고 있는 자세)을 기준으로 삼는다
        baseX = gravityX;  // 첫 값이 오기 전에는 기울지 않은 것으로 둔다
        sensors.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME);
        Choreographer.getInstance().postFrameCallback(this);
    }

    /** 멈추면 냥이를 가운데에 바로 세워 둔다. */
    public void stop() {
        if (!on) return;
        on = false;
        sensors.unregisterListener(this);
        Choreographer.getInstance().removeFrameCallback(this);
        x = 0f;
        v = 0f;
        angle = 0f;
        rolling = false;
        cat.setTranslationX(0f);
        cat.setRotation(0f);
    }

    /** 사료를 끌어 주는 동안처럼 냥이가 가만히 있어야 할 때 잠시 멈춘다. */
    public void setPaused(boolean paused) {
        this.paused = paused;
        v = 0f;
        if (!paused) { // 멈춘 동안 캣타워 쪽이 냥이를 옮기고 세웠을 수 있어서 지금 모습에서 다시 시작한다
            x = cat.getTranslationX();
            angle = cat.getRotation() % 360f;
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float ax = event.values[0], ay = event.values[1], az = event.values[2];
        float strength = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        // 센서 축은 폰의 원래(세로) 방향 기준이라, 화면을 돌렸으면 화면 가로축에 맞게 바꾼다(AccelerometerPlay 예제와 같다).
        Display display = cat.getDisplay();
        int rotation = display == null ? Surface.ROTATION_0 : display.getRotation();
        float screenX = rotation == Surface.ROTATION_90 ? -ay
                : rotation == Surface.ROTATION_180 ? -ax
                : rotation == Surface.ROTATION_270 ? ay : ax;
        // 화면 오른쪽이 낮아지면 screenX 가 음수가 된다. 낮은 쪽으로 굴러가게 부호를 바꿔 둔다.
        // 흔들거나 부딪힌 순간 값은 기울기가 아니라서, 세기가 중력 근처일 때만 기울기로 쓴다.
        float g = SensorManager.GRAVITY_EARTH;
        if (strength > 0.7f * g && strength < 1.3f * g) {
            if (!haveBase) {
                gravityX = baseX = -screenX;
                haveBase = true;
            } else {
                gravityX = 0.85f * gravityX + 0.15f * -screenX;
            }
        }
        long now = SystemClock.uptimeMillis();
        if (strength > SHAKE && now - lastShake > SHAKE_GAP) {
            lastShake = now;
            listener.onShake();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!on) return;
        float dt = lastFrame == 0 ? 0f : Math.min(0.05f, (frameTimeNanos - lastFrame) / 1e9f);
        lastFrame = frameTimeNanos;
        // 기울인 채로 두면 그 자세가 조금씩 새 기준이 된다(사료를 끌어 주느라 멈춘 동안에도)
        baseX += (gravityX - baseX) * Math.min(1f, SETTLE * dt);
        if (!paused) step(dt);
        Choreographer.getInstance().postFrameCallback(this);
    }

    private void step(float dt) {
        View parent = (View) cat.getParent();
        float range = Math.max(0f, (parent.getWidth() - cat.getWidth()) / 2f);
        float lean = gravityX - baseX;
        float tilt = Math.abs(lean) > DEAD_ZONE ? lean - Math.signum(lean) * DEAD_ZONE : 0f;
        float a = tilt * PUSH * density - FRICTION * v - (tilt == 0f ? SPRING * x : 0f);
        v += a * dt;
        float before = x;
        x += v * dt;
        if (Math.abs(x) > range) { // 벽에 닿으면 멈춘다
            x = Math.signum(x) * range;
            v = 0f;
        }
        float fast = 120f * density;
        if (!rolling && Math.abs(v) > fast) {
            rolling = true;
            listener.onRollStart();
        } else if (rolling && Math.abs(v) < 10f * density && tilt == 0f) {
            rolling = false;
        }
        cat.setTranslationX(x);
        if (tilt != 0f && Math.abs(v) > ROLL_SPEED * density) {
            // 기울기에 밀려 갈 때는 간 거리만큼 굴러서 돈다. 냥이 몸 반지름을 뷰 폭의 0.2 로 본다.
            float radius = Math.max(1f, cat.getWidth() * 0.2f);
            angle = (angle + (float) Math.toDegrees((x - before) / radius)) % 360f;
        } else {
            // 벽에 닿아 멈추거나 가운데로 돌아올 때는 가까운 쪽으로 일어선다
            float upright = Math.round(angle / 360f) * 360f;
            angle += (upright - angle) * Math.min(1f, STAND_UP * dt);
            if (Math.abs(upright - angle) < 0.5f) angle = 0f;
        }
        cat.setRotation(angle);
    }
}
