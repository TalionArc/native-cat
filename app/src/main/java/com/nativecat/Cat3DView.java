package com.nativecat;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.SurfaceTexture;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.opengl.Matrix;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.TextureView;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Random;

/**
 * 3D 냥이. lab 시안 2 의 3D 냥이를 냥이 방의 CatView 자리에 그대로 끼울 수 있게 만든 것이다. 담당: 팀원 A
 * - TextureView 에 따로 GL 스레드(OpenGL ES 2.0)를 두고 그린다. 배경이 투명하고, 화면 쪽이 옮기거나 돌리거나 줄여도 보통 뷰처럼 따라간다.
 * - 움직임 규칙과 걸리는 시간은 CatView 와 같다. 판정은 CatView 그림 좌표(0~100)로 하고, 그 결과(앞발 자리, 고개 기울기, 입 벌림 등)를
 *   3D 자리로 옮겨 그린다. 그림 좌표 (x, y)는 3D 로 ((x-50)/50, (95-y)/50) 에 온다(y 가 위, 냥이는 +z 를 본다, 바닥이 y=0).
 * - CatView 에 없는 것: 머리 밖을 옆으로 끌면 냥이가 돌고, 놓으면 잠시 뒤 앞을 본다. 기뻐하면 살짝 뛰어오른다.
 * - 폰이 3D 를 못 그리면(EGL, 셰이더 실패) 기록을 남기고 onFail 을 부른다. 화면 쪽은 다시 만들 때 CatView 로 바꾼다(swapIn).
 * 냥이 상태는 GL 스레드에서만 바꾼다. 화면 쪽(UI 스레드)에서 부르는 메서드는 할 일을 줄(events)에 넣어 넘긴다.
 */
public class Cat3DView extends TextureView implements TextureView.SurfaceTextureListener, CatActor {

    private static final String TAG = "Cat3DView";
    private static final String PREFS = "cat3d", KEY_BROKEN = "broken";

    // CatView, ItemArt 와 같은 색
    private static final int FUR = 0xFFF4B37A, LINE = 0xFF4A3B32, STRIPE = 0xFFD98A4E, PINK = 0xFFF7A8A0,
            BELLY = 0xFFFFF1E2, SHINE = 0xFFFFFFFF, NAVY = 0xFF2F3A56, NAVY_DARK = 0xFF1F2740, GOLD = 0xFFF2C14E,
            MINT = 0xFF9EDFC8, MINT_DARK = 0xFF6FC2A6, SHIRT = 0xFFFFFFFF, TIE = 0xFFE4572E, TEAR = 0xFF8EC5F0,
            MOUTH = 0xFFC9655B, KIBBLE = 0xFFD98A4E, HEART = 0xFFF26D7D, DUST = 0xFFD9C4A8, CREAM = 0xFFFFF6E9,
            YARN = 0xFFF49AC1, YARN_DARK = 0xFFD9709E, RIBBON = 0xFFF0607F,
            STRAW = 0xFFF6D37A, STRAW_DARK = 0xFFD9B04E, RED = 0xFFE4572E;

    // 머리 타원체 반지름(가로, 세로, 앞뒤)
    private static final float HA = 0.43f, HB = 0.40f, HC = 0.39f;
    private static final float OUTLINE = 0.016f, HEAD_PULL = 0.22f;

    // CatView 와 같은 시간(초)
    private static final float EAT_TIME = 2.8f, BITE_TIME = 1.4f, SULK_TIME = 2.6f, GROOM_TIME = 2.2f,
            PUZZLE_TIME = 1.8f, STARTLE_TIME = 1.6f, ROLL_TIME = 1.8f, YARN_TIME = 2.9f, HOP_TIME = 0.42f;
    private static final float YARN_HEIGHT = 0.14f, YARN_DEPTH = 0.42f; // 실뭉치 공 가운데의 높이와 앞쪽 거리(3D)

    private static final String VERTEX =
            "uniform mat4 uViewProj;\n" +
            "uniform mat4 uModel;\n" +
            "uniform mat4 uNormal;\n" +
            "uniform vec3 uEye;\n" +
            "uniform float uOutline;\n" +
            "uniform float uPull;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec3 aNormal;\n" +
            "varying vec3 vNormal;\n" +
            "varying vec3 vView;\n" +
            "void main() {\n" +
            "  vec4 w = uModel * vec4(aPos, 1.0);\n" +
            "  vec3 n = normalize((uNormal * vec4(aNormal, 0.0)).xyz);\n" +
            // 테두리: 법선 쪽으로 부풀리고, 머리는 눈 쪽으로 당겨서 몸 앞에도 선이 보이게 한다(당겨도 화면 위치는 그대로다)
            "  w.xyz += n * uOutline;\n" +
            "  w.xyz += normalize(uEye - w.xyz) * uPull;\n" +
            "  vNormal = n;\n" +
            "  vView = uEye - w.xyz;\n" +
            "  gl_Position = uViewProj * w;\n" +
            "}\n";

    private static final String FRAGMENT =
            "precision mediump float;\n" +
            "uniform vec3 uColor;\n" +
            "uniform float uShade;\n" +
            "uniform vec3 uLight;\n" +
            "uniform float uAlpha;\n" +
            // 카메라 위치는 정점 셰이더만 받는다(두 셰이더에 같은 uniform 을 다른 정밀도로 두면 링크가 실패하는 기기가 있다)
            "varying vec3 vNormal;\n" +
            "varying vec3 vView;\n" +
            "void main() {\n" +
            "  if (uShade < 0.5) { gl_FragColor = vec4(uColor * uAlpha, uAlpha); return; }\n" +
            "  vec3 n = normalize(vNormal);\n" +
            // 그림처럼 밝은 면과 그늘 두 칸으로 나누고 가장자리를 살짝 밝힌다
            "  float lit = mix(0.80, 1.0, smoothstep(-0.05, 0.3, dot(n, uLight)));\n" +
            "  float rim = pow(1.0 - max(dot(n, normalize(vView)), 0.0), 3.0);\n" +
            "  gl_FragColor = vec4(min(uColor * lit + vec3(0.09) * rim, vec3(1.0)), 1.0);\n" +
            "}\n";

    // ---------------- 바꿔 끼우기 ----------------

    /** 이 폰에서 3D 냥이를 쓸 수 있는지(OpenGL ES 2.0 이 있고, 전에 그리다 실패한 적이 없는지). */
    public static boolean usable(Context context) {
        ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        boolean es2 = am != null && am.getDeviceConfigurationInfo().reqGlEsVersion >= 0x20000;
        return es2 && !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_BROKEN, false);
    }

    /** 전에 실패한 기록을 지운다. 설정에서 3D 냥이를 다시 켤 때 부른다. */
    public static void clearBroken(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_BROKEN).apply();
    }

    private static void markBroken(Context context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_BROKEN, true).apply();
    }

    /**
     * 배치 파일에 놓인 CatView 를 같은 자리, 같은 크기의 3D 냥이로 바꿔 끼운다. 쓸 수 없으면 CatView 를 그대로 돌려준다.
     * 3D 가 그리다 실패하면 기록을 남기고 onFail 을 부른다(화면을 다시 만들면 CatView 로 나온다).
     */
    public static CatActor swapIn(CatView plain, boolean want, Runnable onFail) {
        Context context = plain.getContext();
        if (!want || !usable(context) || !(plain.getParent() instanceof ViewGroup)) return plain;
        ViewGroup parent = (ViewGroup) plain.getParent();
        int index = parent.indexOfChild(plain);
        ViewGroup.LayoutParams params = plain.getLayoutParams();
        Cat3DView cat = new Cat3DView(context);
        cat.setContentDescription(plain.getContentDescription());
        cat.setVisibility(plain.getVisibility());
        parent.removeViewAt(index);
        cat.setId(plain.getId());
        parent.addView(cat, index, params);
        cat.onFail = () -> {
            markBroken(context);
            if (onFail != null) onFail.run();
        };
        return cat;
    }

    // ---------------- 화면 쪽(UI 스레드) ----------------

    private CatView.Listener listener;
    private Runnable onFail;
    private final float density;
    private final Handler main = new Handler(Looper.getMainLooper());
    private Renderer renderer;
    private boolean visibleUi; // 처음부터 숨겨진 냥이(퀴즈 결과, 진화)는 보일 때까지 아무것도 돌리지 않는다

    // 손가락
    private float lastX, lastY, lastPx, petDistance, moveDistance;
    private boolean petNotified, downOnHead;
    private VelocityTracker velocity;

    // 화면 쪽이 냥이를 옮기면(우다다, 기울기, 캣타워) 그 빠르기와 쪽을 잰다. CatView 와 같은 기준이다.
    private boolean uiFrameOn;
    private long uiLast;
    private float shiftXUi = Float.NaN, ownXUi = Float.NaN, speedXUi, ownSpeedXUi;

    // 화면 쪽이 정하고 GL 스레드가 장면마다 읽는 값
    private volatile int stageV, moodV, silhouetteV, facingV = -1;
    private volatile boolean talkingV, runningV, listeningV, wheeV, tiltedV;
    private volatile String wearHeadV = "", wearNeckV = "";
    private final ArrayDeque<Runnable> events = new ArrayDeque<>();

    // ---------------- GL 스레드 ----------------

    private int program, aPos, aNormal, uViewProj, uModel, uNormal, uEye, uOutline, uPull, uColor, uShade, uLight, uAlpha;
    private Mesh3D sphere, cone, disc, torus, bowl, band, puck, dome, heart, heartLine, board, boardLine, book, bookLine,
            tail, mouthW, mouthSad, browL, browR, bridge, tassel, hook;
    private Mesh3D[] stripes, happyEyes, waves;
    private final float[] viewProj = new float[16];
    private final float[] eye = new float[3], light = new float[3];
    private final float[] tmp = new float[16], normalM = new float[16];
    private final float[][] pool = new float[256][16];
    private int poolTop;
    private float viewWidth = 1, viewHeight = 1;
    private final Random random = new Random();
    private long lastNanos;

    // 장면마다 화면 쪽 값을 옮겨 둔 것
    private int stage, mood, silhouette;
    private String wearHead = "", wearNeck = "";

    // 움직임 (CatView 와 같은 이름, 같은 뜻)
    private float time;
    private float nextBlink = 2f, blinkStart = -1f;
    private float nextTwitch = 3f, twitchStart = -1f;
    private boolean twitchLeft;
    private float nextGlance = 4f;
    private float lookX, lookY, lookTargetX, lookTargetY;
    private float happy, happyTarget;
    private float tilt, tiltTarget, tiltUntil;
    private float squash, squashSpeed;
    private float mouth;
    private float sulk;
    private boolean touching;
    private final float[] pawX = {29f, 71f}, pawY = {73f, 73f}, pawRot = new float[2];
    private final boolean[] pawPalm = new boolean[2], pawKibble = new boolean[2];
    private float waveUntil = -1f, startleUntil = -1f, eatStart = -1f, sulkUntil = -1f, cheerUntil = -1f;
    private float eatLength = EAT_TIME;
    private boolean watching;
    private float watchOpen;
    private float run, listen, puff;
    private int runFacing = -1; // 달리는 쪽(1 오른쪽, -1 왼쪽). 바람 줄은 그 반대쪽에 그린다
    private float groomStart = -1f, puzzleUntil = -1f, startleStart = -1f, rollStart = -1f, yarnStart = -1f;
    private int rollDir = 1, puzzleSide = 1;
    private float tailPhase;
    // 3D 에만 있는 것: 돌기, 폴짝
    private float yaw, yawVel, lastTouch = -10f, hopStart = -1f;
    private boolean dragging;

    public Cat3DView(Context context) {
        this(context, null);
    }

    public Cat3DView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        setOpaque(false);
        setSurfaceTextureListener(this);
    }

    // ---------------- CatActor ----------------

    @Override
    public void setStage(int stage) {
        stageV = stage;
    }

    @Override
    public void setMood(int mood) {
        moodV = mood;
    }

    @Override
    public void setSilhouette(int color) {
        silhouetteV = color;
    }

    @Override
    public void setListener(CatView.Listener listener) {
        this.listener = listener;
    }

    @Override
    public void setTalking(boolean talking) {
        talkingV = talking;
    }

    @Override
    public void eat() {
        queue(() -> {
            eatStart = time;
            eatLength = EAT_TIME;
            sulkUntil = -1f;
        });
    }

    @Override
    public void bite() {
        queue(() -> {
            eatStart = time;
            eatLength = BITE_TIME;
            sulkUntil = -1f;
        });
    }

    @Override
    public void cheer() {
        queue(() -> {
            cheerUntil = time + 1f;
            waveUntil = time + 0.9f;
            squashSpeed = -6f;
            mouth = 1f;
            sulkUntil = -1f;
            hopStart = time; // 3D 는 실제로 살짝 뛰어오른다
        });
    }

    @Override
    public void refuse() {
        queue(() -> {
            boolean left = random.nextBoolean();
            tiltTarget = left ? -16f : 16f;
            tiltUntil = time + 1f;
            lookTargetX = left ? -1f : 1f;
            lookTargetY = -0.3f;
            nextGlance = time + 1.2f;
        });
    }

    @Override
    public void setOutfit(String head, String neck) {
        wearHeadV = head == null ? "" : head;
        wearNeckV = neck == null ? "" : neck;
    }

    @Override
    public void watch(float viewX, float viewY) {
        float x = toCatX(viewX), y = toCatY(viewY);
        queue(() -> {
            watching = true;
            lookAt(x, y);
            float distance = (float) Math.hypot(x - 50f, y - 52f);
            watchOpen = Math.max(0f, Math.min(1f, 1f - (distance - 8f) / 40f));
        });
    }

    @Override
    public void stopWatching() {
        queue(() -> {
            watching = false;
            watchOpen = 0f;
            lookTargetX = 0f;
            lookTargetY = 0f;
        });
    }

    @Override
    public boolean isOnHead(float viewX, float viewY) {
        return onHead(toCatX(viewX), toCatY(viewY));
    }

    @Override
    public void sulk() {
        queue(() -> {
            sulkUntil = time + SULK_TIME;
            eatStart = -1f;
            nextGlance = sulkUntil;
        });
    }

    @Override
    public void setRunning(boolean running) {
        runningV = running;
        if (running) queue(() -> sulkUntil = -1f);
    }

    @Override
    public void listen(boolean on) {
        listeningV = on;
        if (on) queue(() -> sulkUntil = -1f);
    }

    @Override
    public void groom() {
        queue(() -> {
            groomStart = time;
            eatStart = -1f;
            sulkUntil = -1f;
        });
    }

    @Override
    public void puzzle() {
        queue(() -> {
            puzzleUntil = time + PUZZLE_TIME;
            tiltTarget = random.nextBoolean() ? 17f : -17f;
            tiltUntil = puzzleUntil;
            puzzleSide = tiltTarget > 0 ? 1 : -1;
            twitchStart = time;
            twitchLeft = tiltTarget > 0;
        });
    }

    @Override
    public void startle() {
        queue(() -> {
            startleStart = time;
            startleUntil = time + 0.9f;
            squashSpeed = -8f;
            mouth = 1f;
            sulkUntil = -1f;
        });
    }

    @Override
    public void rollOver() {
        queue(() -> {
            rollStart = time;
            rollDir = random.nextBoolean() ? 1 : -1;
            eatStart = -1f;
            sulkUntil = -1f;
        });
    }

    @Override
    public void playYarn() {
        queue(() -> {
            yarnStart = time;
            eatStart = -1f;
            sulkUntil = -1f;
        });
    }

    private void queue(Runnable r) {
        synchronized (events) {
            if (events.size() > 200) events.pollFirst(); // 오래 안 보이는 동안 쌓이지 않게
            events.addLast(r);
        }
    }

    private void runEvents() {
        while (true) {
            Runnable r;
            synchronized (events) {
                r = events.pollFirst();
            }
            if (r == null) return;
            r.run();
        }
    }

    // 화면 좌표를 냥이 그림 좌표(0~100)로 바꾼다(CatView 와 같다)
    private float toCatX(float viewX) {
        float size = Math.max(1f, Math.min(getWidth(), getHeight()));
        return (viewX - (getWidth() - size) / 2f) * 100f / size;
    }

    private float toCatY(float viewY) {
        float size = Math.max(1f, Math.min(getWidth(), getHeight()));
        return (viewY - (getHeight() - size) / 2f) * 100f / size;
    }

    private static boolean onHead(float x, float y) {
        return Math.hypot(x - 50f, y - 42f) < 23f;
    }

    private static boolean onBody(float x, float y) {
        float dx = (x - 50f) / 22f, dy = (y - 75f) / 18f;
        return dx * dx + dy * dy <= 1f || (y > 86f && y < 97f && x > 35f && x < 65f);
    }

    // ---------------- 손가락 (UI 스레드) ----------------

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = toCatX(e.getX()), y = toCatY(e.getY());
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                // 퀴즈 화면처럼 스크롤 안에 있어도 쓰다듬는 손가락을 스크롤에 뺏기지 않게 한다
                ViewParent parent = getParent();
                if (parent != null) parent.requestDisallowInterceptTouchEvent(true);
                petNotified = false;
                petDistance = 0f;
                moveDistance = 0f;
                lastX = x;
                lastY = y;
                lastPx = e.getX();
                downOnHead = onHead(x, y);
                if (velocity == null) velocity = VelocityTracker.obtain();
                velocity.clear();
                velocity.addMovement(e);
                queue(() -> {
                    touching = true;
                    lookAt(x, y);
                    lastTouch = time;
                });
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (velocity != null) velocity.addMovement(e);
                float step = (float) Math.hypot(x - lastX, y - lastY);
                moveDistance += step;
                if (downOnHead && onHead(x, y)) petDistance += step; // 머리 밖에서 시작한 돌리기는 쓰다듬기로 세지 않는다
                boolean pet = petDistance > 45f; // 한 번 스치는 것 말고 몇 번 문질러야 쓰다듬기로 본다
                if (pet && !petNotified) {
                    petNotified = true;
                    if (listener != null) listener.onPet();
                }
                // 머리 밖에서 시작해 끌면 냥이가 돈다(손가락 1dp 에 1.2도)
                float spin = !downOnHead && moveDistance > 6f ? (e.getX() - lastPx) / density * 1.2f : 0f;
                lastPx = e.getX();
                lastX = x;
                lastY = y;
                queue(() -> {
                    lookAt(x, y);
                    lastTouch = time;
                    if (pet) {
                        happyTarget = 1f;
                        sulkUntil = -1f; // 쓰다듬어 주면 시무룩이 풀린다
                    }
                    if (spin != 0f) {
                        dragging = true;
                        yaw += spin;
                        yawVel = 0f;
                    }
                });
                return true;
            }
            case MotionEvent.ACTION_UP: {
                float fling = 0f;
                if (velocity != null) {
                    velocity.addMovement(e);
                    velocity.computeCurrentVelocity(1000);
                    fling = velocity.getXVelocity() / density * 1.2f;
                    velocity.recycle();
                    velocity = null;
                }
                boolean spun = !downOnHead && moveDistance > 6f;
                if (moveDistance < 6f) {
                    boolean head = onHead(x, y), body = !head && onBody(x, y);
                    queue(() -> tapped(head, body));
                    if (body && listener != null) listener.onPoke();
                    performClick();
                }
                float flingDeg = spun ? Math.max(-900f, Math.min(900f, fling)) : 0f;
                queue(() -> {
                    release();
                    if (flingDeg != 0f) yawVel = flingDeg;
                });
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                if (velocity != null) {
                    velocity.recycle();
                    velocity = null;
                }
                queue(this::release);
                return true;
            }
        }
        return super.onTouchEvent(e);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    // ---------------- 화면 쪽이 옮기는 것 재기 (UI 스레드) ----------------

    private final Choreographer.FrameCallback uiFrame = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long nanos) {
            if (!uiFrameOn) return;
            float dt = uiLast == 0 ? 0f : Math.min(0.05f, (nanos - uiLast) / 1e9f);
            if (nanos - uiLast > 100_000_000L) { // 한동안 안 쟀으면 옮겨진 거리를 새로 잰다(빠르기가 튀지 않게)
                shiftXUi = Float.NaN;
                ownXUi = Float.NaN;
            }
            uiLast = nanos;
            float shift = totalShiftX(), own = getTranslationX();
            if (!Float.isNaN(shiftXUi) && dt > 0f) {
                speedXUi = approach(speedXUi, (shift - shiftXUi) / dt, dt, 10f);
                ownSpeedXUi = approach(ownSpeedXUi, (own - ownXUi) / dt, dt, 10f);
            } else {
                speedXUi = 0f;
                ownSpeedXUi = 0f;
            }
            shiftXUi = shift;
            ownXUi = own;
            if (Math.abs(speedXUi) > 40f * density) facingV = speedXUi > 0 ? 1 : -1;
            wheeV = !runningV && Math.abs(ownSpeedXUi) > 120f * density; // 기울여서 빨리 굴러가는 중
            tiltedV = Math.abs(getRotation()) > 3f; // 기울기로 뷰째 돌아가 있으면 바닥 그림자가 같이 돌아 어색하다
            Choreographer.getInstance().postFrameCallback(this);
        }
    };

    // 이 뷰와 그 바깥 뷰들이 옆으로 옮겨진 거리(px). 우다다는 바깥 틀을, 기울기는 이 뷰를 옮긴다.
    private float totalShiftX() {
        float x = getTranslationX();
        for (ViewParent p = getParent(); p instanceof View; p = p.getParent()) x += ((View) p).getTranslationX();
        return x;
    }

    private void setUiFrames(boolean on) {
        if (on == uiFrameOn) return;
        uiFrameOn = on;
        if (on) {
            uiLast = 0;
            Choreographer.getInstance().postFrameCallback(uiFrame);
        } else {
            Choreographer.getInstance().removeFrameCallback(uiFrame);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        setUiFrames(visibleUi);
    }

    @Override
    protected void onDetachedFromWindow() {
        setUiFrames(false);
        super.onDetachedFromWindow();
    }

    @Override
    public void onVisibilityAggregated(boolean isVisible) {
        super.onVisibilityAggregated(isVisible);
        visibleUi = isVisible;
        if (renderer != null) renderer.setPaused(!isVisible); // 안 보이는 동안은 그리지 않는다
        setUiFrames(isVisible && isAttachedToWindow());
    }

    // ---------------- TextureView ----------------

    @Override
    public void onSurfaceTextureAvailable(SurfaceTexture texture, int width, int height) {
        renderer = new Renderer(texture, width, height);
        renderer.start(!isShown());
    }

    @Override
    public void onSurfaceTextureSizeChanged(SurfaceTexture texture, int width, int height) {
        if (renderer != null) renderer.resize(width, height);
    }

    @Override
    public boolean onSurfaceTextureDestroyed(SurfaceTexture texture) {
        if (renderer == null) return true;
        // UI 스레드는 기다리지 않는다. GL 스레드가 EGL 을 다 놓은 뒤 SurfaceTexture 도 직접 놓는다(그래서 false).
        renderer.stop();
        renderer = null;
        return false;
    }

    @Override
    public void onSurfaceTextureUpdated(SurfaceTexture texture) {
        Runnable r = afterDraw;
        if (r == null) return;
        afterDraw = null;
        post(r); // 그리는 도중에 불리므로, 화면을 바꾸는 일은 이번 그리기가 끝난 뒤에 한다
    }

    private Runnable afterDraw; // 다음 장면이 화면에 올라오면 한 번 부를 것(UI 스레드)

    /**
     * 다음 장면이 화면에 올라오면 r 을 한 번 부른다(UI 스레드). 숨겨 두었던 3D 냥이는 보여야 GL 준비를 시작하므로,
     * 처음 보여 줄 때 냥이 자리가 비어 보이지 않게 쓴다(진화 연출).
     */
    public void whenDrawn(Runnable r) {
        afterDraw = r;
    }

    /** GL 스레드 하나. 화면 주기(Choreographer)마다 한 장씩 그린다. */
    private final class Renderer implements Choreographer.FrameCallback {
        private final HandlerThread thread = new HandlerThread("cat3d");
        private final SurfaceTexture texture;
        private Handler handler;
        private int width, height;
        private EGLDisplay display = EGL14.EGL_NO_DISPLAY;
        private EGLContext context = EGL14.EGL_NO_CONTEXT;
        private EGLSurface surface = EGL14.EGL_NO_SURFACE;
        private boolean ready, paused, scheduled;
        private int restarts;              // GPU 문맥을 잃어 다시 만든 횟수
        private volatile boolean stopping; // 화면이 없어지는 중(UI 스레드가 켠다)

        Renderer(SurfaceTexture texture, int width, int height) {
            this.texture = texture;
            this.width = width;
            this.height = height;
        }

        void start(boolean startPaused) {
            paused = startPaused;
            thread.start();
            handler = new Handler(thread.getLooper());
            handler.post(this::init);
        }

        // EGL 을 열고, 설정을 좋은 것부터(4배 안티에일리어싱, 그다음 보통) 하나씩 화면까지 만들어 본다.
        // 이 폰이 3D 를 못 그리는 것이 확실할 때(EGL 시작, 쓸 설정 없음, 셰이더)만 실패로 알린다. 화면이 없어지는 중이면 조용히 끝낸다.
        private void init() {
            try {
                display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
                int[] version = new int[2];
                if (display == EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(display, version, 0, version, 1)) {
                    throw new IllegalStateException("EGL 시작 실패");
                }
                for (int[] attribs : CONFIGS) {
                    if (stopping) break;
                    EGLConfig config = pickConfig(display, attribs);
                    if (config == null) continue;
                    context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT,
                            new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE}, 0);
                    if (context == EGL14.EGL_NO_CONTEXT) continue;
                    try {
                        surface = EGL14.eglCreateWindowSurface(display, config, texture, new int[]{EGL14.EGL_NONE}, 0);
                    } catch (IllegalArgumentException gone) { // SurfaceTexture 가 이미 풀렸다
                        surface = EGL14.EGL_NO_SURFACE;
                    }
                    if (surface != EGL14.EGL_NO_SURFACE && EGL14.eglMakeCurrent(display, surface, surface, context)) break;
                    Log.w(TAG, "EGL 화면을 못 만듦, 다음 설정으로: " + EGL14.eglGetError());
                    dropSurfaceAndContext();
                }
                if (stopping) {
                    release();
                    return;
                }
                if (surface == EGL14.EGL_NO_SURFACE) throw new IllegalStateException("화면을 만들 EGL 설정이 없음");
                setUpGl();
            } catch (RuntimeException e) {
                Log.e(TAG, "3D 냥이를 시작하지 못함", e);
                release();
                if (!stopping) failed();
                return;
            }
            ready = true;
            lastNanos = 0;
            schedule();
        }

        private void schedule() {
            if (ready && !paused && !scheduled) {
                scheduled = true;
                Choreographer.getInstance().postFrameCallback(this);
            }
        }

        @Override
        public void doFrame(long nanos) {
            scheduled = false;
            if (!ready || paused) return;
            try {
                drawFrame(nanos, width, height);
            } catch (RuntimeException e) {
                Log.e(TAG, "3D 냥이를 그리지 못함", e);
                ready = false;
                release();
                failed();
                return;
            }
            if (!EGL14.eglSwapBuffers(display, surface)) {
                int error = EGL14.eglGetError();
                if (error == EGL14.EGL_CONTEXT_LOST) {
                    // GPU 문맥을 잃었다(드라이버 복구 등). 같은 화면에 한 번 다시 만들고, 또 잃으면 2D 로 돌린다.
                    ready = false;
                    release();
                    if (stopping) return;
                    if (++restarts <= 1) handler.post(this::init);
                    else failed();
                    return;
                }
                if (error == EGL14.EGL_BAD_SURFACE || error == EGL14.EGL_BAD_NATIVE_WINDOW) {
                    ready = false; // 화면이 없어지는 중이다. 새 화면이 오면 새 GL 스레드가 그린다.
                    return;
                }
            }
            schedule();
        }

        void resize(int w, int h) {
            handler.post(() -> {
                width = w;
                height = h;
            });
        }

        void setPaused(boolean p) {
            handler.post(() -> {
                paused = p;
                if (!p) {
                    lastNanos = 0; // 쉬는 동안 흐른 시간은 건너뛴다
                    schedule();
                }
            });
        }

        // UI 스레드에서 부른다. 기다리지 않고, 정리는 GL 스레드가 하던 일을 마친 뒤에 한다.
        void stop() {
            stopping = true;
            handler.post(() -> {
                ready = false;
                Choreographer.getInstance().removeFrameCallback(this);
                release();
                texture.release(); // onSurfaceTextureDestroyed 가 false 를 돌려줬으니 여기서 놓는다
            });
            thread.quitSafely();
        }

        private void dropSurfaceAndContext() {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
            if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface);
            if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context);
            surface = EGL14.EGL_NO_SURFACE;
            context = EGL14.EGL_NO_CONTEXT;
        }

        private void release() {
            if (display != EGL14.EGL_NO_DISPLAY) {
                dropSurfaceAndContext();
                EGL14.eglReleaseThread();
                EGL14.eglTerminate(display);
            }
            display = EGL14.EGL_NO_DISPLAY;
        }

        private void failed() {
            main.post(() -> {
                if (onFail != null) onFail.run();
            });
        }
    }

    // 고를 EGL 설정. 테두리가 덜 깨지게 4배 안티에일리어싱을 먼저 해 보고, 안 되면 보통 화면으로. 배경이 비치게 알파 8비트.
    private static final int[][] CONFIGS = {attribs(24, 4), attribs(16, 4), attribs(24, 0), attribs(16, 0)};

    private static EGLConfig pickConfig(EGLDisplay display, int[] attribs) {
        EGLConfig[] configs = new EGLConfig[1];
        int[] num = new int[1];
        if (EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, num, 0) && num[0] > 0) return configs[0];
        return null;
    }

    private static int[] attribs(int depth, int samples) {
        int[] base = {EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, depth, EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT};
        int extra = samples > 0 ? 4 : 0;
        int[] a = Arrays.copyOf(base, base.length + extra + 1);
        if (samples > 0) {
            a[base.length] = EGL14.EGL_SAMPLE_BUFFERS;
            a[base.length + 1] = 1;
            a[base.length + 2] = EGL14.EGL_SAMPLES;
            a[base.length + 3] = samples;
        }
        a[a.length - 1] = EGL14.EGL_NONE;
        return a;
    }

    // ---------------- GL (GL 스레드) ----------------

    private void setUpGl() {
        program = buildProgram();
        aPos = GLES20.glGetAttribLocation(program, "aPos");
        aNormal = GLES20.glGetAttribLocation(program, "aNormal");
        uViewProj = GLES20.glGetUniformLocation(program, "uViewProj");
        uModel = GLES20.glGetUniformLocation(program, "uModel");
        uNormal = GLES20.glGetUniformLocation(program, "uNormal");
        uEye = GLES20.glGetUniformLocation(program, "uEye");
        uOutline = GLES20.glGetUniformLocation(program, "uOutline");
        uPull = GLES20.glGetUniformLocation(program, "uPull");
        uColor = GLES20.glGetUniformLocation(program, "uColor");
        uShade = GLES20.glGetUniformLocation(program, "uShade");
        uLight = GLES20.glGetUniformLocation(program, "uLight");
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha");
        buildMeshes(); // 새 GL 문맥마다 버퍼를 새로 올린다
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_CULL_FACE);
        GLES20.glFrontFace(GLES20.GL_CCW);
        float lx = -0.45f, ly = 0.85f, lz = 0.6f, len = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        light[0] = lx / len;
        light[1] = ly / len;
        light[2] = lz / len;
    }

    private void drawFrame(long nanos, int width, int height) {
        float dt = lastNanos == 0 ? 0f : Math.min(0.05f, (nanos - lastNanos) / 1e9f);
        lastNanos = nanos;
        runEvents();
        stage = stageV;
        mood = moodV;
        silhouette = silhouetteV;
        wearHead = wearHeadV;
        wearNeck = wearNeckV;
        step(dt);

        viewWidth = Math.max(1, width);
        viewHeight = Math.max(1, height);
        updateCamera();
        GLES20.glViewport(0, 0, width, height);
        GLES20.glClearColor(0f, 0f, 0f, 0f); // 투명: 냥이 방 바닥이 비친다
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glEnableVertexAttribArray(aNormal);
        GLES20.glUniformMatrix4fv(uViewProj, 1, false, viewProj, 0);
        GLES20.glUniform3f(uEye, eye[0], eye[1], eye[2]);
        GLES20.glUniform3f(uLight, light[0], light[1], light[2]);
        GLES20.glUniform1f(uAlpha, 1f);
        poolTop = 0;
        drawScene();
    }

    // CatView 그림 칸(가운데 정사각형)이 3D 로 한 변 약 2.1 이 되게 맞춘다(그림보다 조금 물려서 그릇과 그림자가 아래 끝에 걸리지 않게).
    // 살짝 위에서 내려다본다. 손가락 판정은 그림 좌표로 하는데, 이 정도 차이는 머리, 몸 판정에 영향이 없다.
    private void updateCamera() {
        camera(viewWidth, viewHeight, eye, viewProj);
    }

    // 뷰 크기로 카메라(눈 자리 eye 와 viewProj)를 정한다. 실뭉치 자리(yarnSpot)를 화면 스레드에서 셀 때도 쓴다.
    private static void camera(float width, float height, float[] eye, float[] viewProj) {
        float size = Math.min(width, height);
        float halfH = 1.06f * height / size;
        float ty = 0.86f;
        eye[0] = 0f;
        eye[1] = ty + 0.43f;
        eye[2] = 4.8f;
        float dist = (float) Math.sqrt(0.43f * 0.43f + 4.8f * 4.8f);
        float fov = (float) Math.toDegrees(2 * Math.atan(halfH / dist));
        float[] proj = new float[16], view = new float[16];
        Matrix.perspectiveM(proj, 0, fov, width / height, 1f, 20f);
        Matrix.setLookAtM(view, 0, eye[0], eye[1], eye[2], 0f, ty, 0f, 0f, 1f, 0f);
        Matrix.multiplyMM(viewProj, 0, proj, 0, view, 0);
    }

    // 실뭉치가 들어오고 나가는 자리(drawYarn 에서 그림 x 가 YARN_EDGE_X 일 때)를 화면 픽셀로 옮긴다
    @Override
    public float[] yarnSpot() {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return new float[]{w / 2f, h / 2f};
        float[] vp = new float[16], clip = new float[4];
        camera(w, h, new float[3], vp);
        Matrix.multiplyMV(clip, 0, vp, 0, new float[]{(CatView.YARN_EDGE_X - 50f) / 50f, YARN_HEIGHT, YARN_DEPTH, 1f}, 0);
        return new float[]{(clip[0] / clip[3] + 1f) / 2f * w, (1f - clip[1] / clip[3]) / 2f * h};
    }

    // ---------------- 움직임 (CatView.update 와 같다) ----------------

    private void step(float dt) {
        time += dt;
        boolean running = runningV, listening = listeningV, whee = wheeV, talking = talkingV;
        int facing = facingV;
        runFacing = facing;

        if (groomStart >= 0 && time - groomStart > GROOM_TIME) groomStart = -1f;
        if (startleStart >= 0 && time - startleStart > STARTLE_TIME) startleStart = -1f;
        if (rollStart >= 0 && time - rollStart > ROLL_TIME + 1.2f) rollStart = -1f; // 하트가 다 떠오를 때까지
        if (yarnStart >= 0 && time - yarnStart > YARN_TIME) {
            yarnStart = -1f;
            nextGlance = time + 0.5f;
        }
        if (hopStart >= 0 && time - hopStart > HOP_TIME) hopStart = -1f;
        run = approach(run, running ? 1f : 0f, dt, 6f);
        listen = approach(listen, listening ? 1f : 0f, dt, 8f);
        float puffTarget = startleStart >= 0 && time - startleStart < STARTLE_TIME - 0.5f ? 1f : 0f;
        puff = approach(puff, puffTarget, dt, puffTarget > puff ? 25f : 3f); // 펑 부풀고 천천히 가라앉는다
        tailPhase += dt * 2f * (float) Math.PI / (2.4f - 1.9f * run);   // 달리면 꼬리를 빨리 흔든다
        if (whee) startleUntil = Math.max(startleUntil, time + 0.1f);   // 굴러가는 동안 두 손을 번쩍

        // 눈 깜빡임: 2~5초마다, 가끔은 두 번 연달아
        if (blinkStart < 0 && happy < 0.5f && time >= nextBlink) blinkStart = time;
        if (blinkStart >= 0 && time - blinkStart > 0.16f) {
            blinkStart = -1f;
            nextBlink = time + (random.nextInt(5) == 0 ? 0.25f : 2f + random.nextFloat() * 3f);
        }
        // 귀 움찔: 3~7초마다 한쪽
        if (twitchStart < 0 && time >= nextTwitch) {
            twitchStart = time;
            twitchLeft = random.nextBoolean();
        }
        if (twitchStart >= 0 && time - twitchStart > 0.3f) {
            twitchStart = -1f;
            nextTwitch = time + 3f + random.nextFloat() * 4f;
        }
        // 아무도 안 만지면 가끔 딴 데를 본다
        if (!touching && !watching && time >= nextGlance) {
            boolean center = random.nextInt(3) == 0;
            lookTargetX = center ? 0f : random.nextFloat() * 2f - 1f;
            lookTargetY = center ? 0f : (random.nextFloat() * 2f - 1f) * 0.6f;
            nextGlance = time + 2f + random.nextFloat() * 3f;
        }
        // 시무룩한 동안은 바닥을 본다
        boolean sulking = time < sulkUntil;
        if (sulking && !touching) {
            lookTargetX = 0f;
            lookTargetY = 1f;
        }
        // 놀이 중에 보는 곳
        if (run > 0.3f) {          // 달릴 때는 몸이 달리는 쪽을 보니 고개는 보는 사람 쪽으로 돌린다
            lookTargetX = -facing;
            lookTargetY = 0f;
        } else if (whee) {         // 굴러가는 쪽
            lookTargetX = facing;
            lookTargetY = -0.4f;
        } else if (yarnStart >= 0) { // 실뭉치
            lookTargetX = Math.max(-1f, Math.min(1f, (yarnX() - 50f) / 22f));
            lookTargetY = 1f;
        } else if (groomStart >= 0) { // 핥는 앞발
            lookTargetX = 0.6f;
            lookTargetY = 0.4f;
        } else if (time < puzzleUntil) { // 갸우뚱하며 위를 본다
            lookTargetX = tiltTarget > 0 ? 0.7f : -0.7f;
            lookTargetY = -0.7f;
        }

        if (time > tiltUntil) tiltTarget = 0f;
        lookX = approach(lookX, lookTargetX, dt, 10f);
        lookY = approach(lookY, lookTargetY, dt, 10f);
        boolean joyful = time < cheerUntil || run > 0.3f || rolling() || licking();
        happy = approach(happy, Math.max(happyTarget, joyful ? 1f : 0f), dt, 6f);
        sulk = approach(sulk, sulking ? 1f : 0f, dt, 5f);
        tilt = approach(tilt, tiltTarget + happy * 8f - sulk * 7f + (groomStart >= 0 ? 5f : 0f), dt, 6f);
        mouth = approach(mouth, 0f, dt, 3f);
        if (talking) { // 한 음절(0.15초쯤)마다 입을 벌렸다 오므린다
            float syllable = Math.abs((float) Math.sin(time * 21)) * (0.7f + 0.3f * (float) Math.sin(time * 7.3));
            mouth = Math.max(mouth, 0.2f + 0.8f * syllable);
        }
        if (watching) mouth = Math.max(mouth, watchOpen);
        if (run > 0.3f) mouth = Math.max(mouth, 0.45f);
        if (whee) mouth = Math.max(mouth, 0.7f);

        // 찌그러짐은 용수철처럼 몇 번 출렁이다 돌아온다
        squashSpeed += (-170f * squash - 9f * squashSpeed) * dt;
        squash += squashSpeed * dt;

        if (eatStart >= 0 && time - eatStart > eatLength) eatStart = -1f;
        updatePaws(dt);
        stepYaw(dt, running, whee, facing);
    }

    // 3D: 끄는 동안은 손가락대로 돌고, 놓으면 미끄러지다 서고, 잠시 뒤 앞을 본다. 달리면 달리는 쪽을 본다.
    // 먹기, 실뭉치, 그루밍, 구르기는 앞발과 그릇이 맞아야 하니 바로 앞을 본다.
    private void stepYaw(float dt, boolean running, boolean whee, int facing) {
        if (dragging) return;
        yaw += yawVel * dt;
        yawVel *= (float) Math.exp(-3.5 * dt);
        boolean busy = eatStart >= 0 || yarnStart >= 0 || groomStart >= 0 || (rollStart >= 0 && time - rollStart < ROLL_TIME);
        float target, rate;
        if (running) {
            target = facing * 55f; // 얼굴이 보이게 비스듬히
            rate = 6f;
            yawVel = 0f;
        } else if (busy) {
            target = 0f;
            rate = 8f;
            yawVel = 0f;
        } else if (whee) {
            target = facing * 25f;
            rate = 4f;
        } else if (time - lastTouch > 2.5f && Math.abs(yawVel) < 30f) {
            target = 0f;
            rate = 2.5f;
        } else {
            return;
        }
        float near = Math.round((yaw - target) / 360f) * 360f + target;
        yaw = near + (yaw - near) * (float) Math.exp(-rate * dt);
    }

    // 앞발이 가야 할 자리(그림 좌표)를 정하고 그쪽으로 따라가게 한다. CatView.updatePaws 와 같다.
    // 먹기 > 실뭉치 > 그루밍 > 구르기 > 달리기 > 놀람 > 손 흔들기 > 시무룩 > 꾹꾹이 > 둥둥 순서로 앞선다.
    private void updatePaws(float dt) {
        float bob = (float) Math.sin(time * 2 * Math.PI / 3.2 + 0.8);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1f : 1f;
            float tx = 50f + side * 21f;
            float ty = 73f + bob * (i == 0 ? 0.9f : 0.7f);
            float tr = -side * 8f;
            boolean palm = false, kibble = false;

            if (eatStart >= 0) {
                float e = time - eatStart;
                int biter = e < BITE_TIME ? 1 : 0;   // 오른발 먼저, 다음은 왼발
                float k = e % BITE_TIME;
                if (i == biter) {
                    if (k < 0.35f) {                  // 그릇으로
                        tx = 50f + side * 6f;
                        ty = 87f;
                        tr = 0f;
                    } else if (k < 0.7f) {            // 한 알 집어 입으로
                        tx = 50f + side * 3f;
                        ty = 57f;
                        tr = side * 10f;
                        kibble = true;
                    } else {                          // 내려놓고 오물오물
                        tx = 50f + side * 13f;
                        ty = 70f;
                        tr = 0f;
                    }
                } else {
                    tx = 50f + side * 13f;
                    ty = 76f;
                    tr = 0f;
                }
            } else if (yarnStart >= 0) {              // 실뭉치가 온 쪽 앞발로 툭툭, 다른 발은 들고 기다린다
                float bx = yarnX();
                if (side * (bx - 50f) > 6f) {
                    tx = bx - side * 3f;
                    ty = 84f;
                    tr = side * 25f;
                    palm = true;
                } else {
                    tx = 50f + side * 15f;
                    ty = 72f;
                    tr = -side * 10f;
                }
            } else if (groomStart >= 0) {             // 그루밍: 오른발을 핥고 그 발로 얼굴을 닦는다
                float e = time - groomStart;
                if (i == 1) {
                    if (e < 0.35f) {
                        tx = 57f;
                        ty = 57f;
                        tr = -25f;
                        palm = true;
                    } else if (e < 1.5f) {
                        tx = 56f;
                        ty = 55.5f + 1.3f * (float) Math.sin(e * 16);
                        tr = -25f;
                        palm = true;
                    } else {
                        float k = (e - 1.5f) / (GROOM_TIME - 1.5f);
                        tx = 58f + 3f * (float) Math.sin(k * Math.PI * 2);
                        ty = 44f - 4f * (float) Math.sin(k * Math.PI);
                        tr = -40f;
                    }
                } else {
                    tx = 37f;
                    ty = 76f;
                    tr = 8f;
                }
            } else if (rollStart >= 0 && time - rollStart < ROLL_TIME) { // 구르는 동안 앞발을 몸에 붙인다
                tx = 50f + side * 13f;
                ty = 71f;
                tr = 0f;
            } else if (run > 0.3f) {                  // 우다다: 앞발을 번갈아 휘젓는다
                float swing = (float) Math.sin(time * 13 + (i == 0 ? 0 : Math.PI));
                tx = 50f + side * 19f + swing * 4f;
                ty = 70f - swing * 3f;
                tr = swing * 30f;
            } else if (time < startleUntil) {         // 깜짝 놀라 두 손 번쩍
                tx += side * 3f;
                ty -= 9f;
                tr = side * 25f;
                palm = true;
            } else if (i == 1 && time < waveUntil) {  // 오른손 흔들기
                tx = 76f;
                ty = 47f;
                tr = (float) Math.sin(time * 18) * 28f;
                palm = true;
            } else if (time < sulkUntil) {            // 시무룩: 배 앞에 두 손을 모으고 콕콕
                tx = 50f + side * (4.6f + 1.3f * (float) Math.sin(time * 7));
                ty = 76f;
                tr = -side * 15f;
            } else if (happy > 0.4f) {                // 좋으면 꾹꾹이
                tx = 50f + side * 9f;
                ty = 76f + 1.8f * (float) Math.sin(time * 9 + (i == 0 ? 0 : Math.PI));
                tr = 0f;
            }

            pawX[i] = approach(pawX[i], tx, dt, 12f);
            pawY[i] = approach(pawY[i], ty, dt, 12f);
            pawRot[i] = approach(pawRot[i], tr, dt, 12f);
            pawPalm[i] = palm;
            pawKibble[i] = kibble;
        }
        // 먹는 동안 입을 오물오물
        if (eatStart >= 0) {
            float k = (time - eatStart) % BITE_TIME;
            if (k > 0.55f && k < 1.3f) mouth = Math.max(mouth, Math.abs((float) Math.sin((k - 0.55f) * Math.PI * 4)));
        }
    }

    // value 를 target 쪽으로 부드럽게 옮긴다(CatView 와 같다). speed 가 클수록 빨리 따라간다.
    private static float approach(float value, float target, float dt, float speed) {
        return value + (target - value) * Math.min(1f, dt * speed);
    }

    // 실뭉치 자리(그림 x). CatView 와 같이 YARN_EDGE_X 에서 굴러와 두 앞발 사이를 두 번 오간 뒤 그 자리로 굴러 나간다.
    // 뷰 밖으로 나가면 잘려 보여서 뷰 안에서만 움직이고, 뷰 밖은 방의 실뭉치 그림이 맡는다(MainActivity.playYarn).
    private float yarnX() {
        float e = time - yarnStart;
        float edge = CatView.YARN_EDGE_X;
        if (e < 0.45f) return edge - (edge - 62f) * (e / 0.45f);
        if (e < YARN_TIME - 0.45f) return 50f + 12f * (float) Math.cos((e - 0.45f) * 2 * Math.PI);
        return 62f + (edge - 62f) * ((e - (YARN_TIME - 0.45f)) / 0.45f);
    }

    private boolean rolling() {
        return rollStart >= 0 && time - rollStart < ROLL_TIME + 0.4f;
    }

    private boolean licking() {
        float e = time - groomStart;
        return groomStart >= 0 && e > 0.3f && e < 1.5f;
    }

    private void lookAt(float x, float y) {
        lookTargetX = Math.max(-1f, Math.min(1f, (x - 50f) / 25f));
        lookTargetY = Math.max(-1f, Math.min(1f, (y - 43f) / 25f));
    }

    private void tapped(boolean head, boolean body) {
        if (head) { // 머리를 톡: 고개를 갸우뚱하고 귀를 움찔, 손 흔들기
            tiltTarget = random.nextBoolean() ? 12f : -12f;
            tiltUntil = time + 0.7f;
            twitchStart = time;
            twitchLeft = tiltTarget < 0;
            waveUntil = time + 0.9f;
        } else if (body) { // 몸을 톡: 찌그러졌다 튕기고 두 손을 번쩍 들며 입을 벌린다
            squashSpeed = 7f;
            mouth = 1f;
            startleUntil = time + 0.35f;
        }
    }

    private void release() {
        touching = false;
        happyTarget = 0f;
        lookTargetX = 0f;
        lookTargetY = 0f;
        nextGlance = time + 1.5f;
        dragging = false;
        lastTouch = time;
    }

    private float blinkOpen() {
        if (blinkStart < 0) return 1f;
        float k = (time - blinkStart) / 0.16f;
        return 0.1f + 0.9f * Math.abs(1f - 2f * k);
    }

    private static float smooth(float k) {
        k = Math.max(0f, Math.min(1f, k));
        return k * k * (3f - 2f * k);
    }

    // ---------------- 그리기 ----------------

    private void drawScene() {
        float[] root = pool(null);
        float hop = hopStart >= 0 ? 0.13f * (float) Math.sin(Math.PI * Math.min(1f, (time - hopStart) / HOP_TIME)) : 0f;
        float bob = Math.abs((float) Math.sin(time * 13)) * 0.07f * run;

        // 그림자: 높이 뜰수록 작아진다(실루엣일 때와 뷰째 기울어 굴러갈 때는 없다)
        if (silhouette == 0 && !tiltedV) {
            float[] m = pool(root);
            Matrix.translateM(m, 0, 0f, 0.003f, 0.05f);
            float sh = 1f - Math.min(0.4f, (hop + bob) * 1.6f);
            Matrix.scaleM(m, 0, 0.6f * sh, 1f, 0.4f * sh);
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA); // 미리 곱한 알파
            GLES20.glDepthMask(false);
            GLES20.glUniform1f(uAlpha, 0.16f);
            drawPart(disc, m, LINE, false, 0f, 0f);
            GLES20.glUniform1f(uAlpha, 1f);
            GLES20.glDepthMask(true);
            GLES20.glDisable(GLES20.GL_BLEND);
        }

        // 냥이가 선 자리 틀(돌기만 한다): 그릇, 흙먼지
        float[] ground = pool(root);
        Matrix.rotateM(ground, 0, yaw, 0f, 1f, 0f);
        if (eatStart >= 0) drawBowl(ground);
        if (run > 0.05f) drawDust(ground);
        if (yarnStart >= 0) drawYarn(root); // 실뭉치는 화면 오른쪽에서 굴러온다

        // 냥이 전체: 폴짝, 달리며 통통, 돌기, 구르기, 달릴 때 앞으로 기울기
        float[] cat = pool(root);
        Matrix.translateM(cat, 0, 0f, hop + bob, 0f);
        Matrix.rotateM(cat, 0, yaw, 0f, 1f, 0f);
        if (rollStart >= 0 && time - rollStart < ROLL_TIME) {
            float k = (time - rollStart) / ROLL_TIME;
            float arc = (float) Math.sin(k * Math.PI), ease = (1f - (float) Math.cos(k * Math.PI)) / 2f;
            float s = 1f - 0.12f * arc; // 돌 때 귀가 뷰 밖으로 잘리지 않게 조금 웅크린다
            Matrix.translateM(cat, 0, 0f, 0.76f + 0.12f * arc, 0f); // 몸 가운데(그림 y=57)를 축으로
            Matrix.rotateM(cat, 0, -rollDir * 360f * ease, 0f, 0f, 1f);
            Matrix.scaleM(cat, 0, s, s, s);
            Matrix.translateM(cat, 0, 0f, -0.76f, 0f);
        }
        if (run > 0.01f) Matrix.rotateM(cat, 0, 8f * run, 1f, 0f, 0f); // 앞(+z)으로 기운다

        // 숨쉬기와 찌그러짐: 발바닥(그림 y=92) 높이를 기준으로 몸이 늘었다 줄었다
        float breath = (float) Math.sin(time * 2 * Math.PI / 3.2);
        float sy = 1f + 0.022f * breath - 0.12f * squash, sx = 1f - 0.012f * breath + 0.10f * squash;
        float headDy = -(sy - 1f) * 26f; // 그림 좌표. 몸이 부풀면 머리도 따라 올라간다
        float[] torso = pool(cat);
        Matrix.translateM(torso, 0, 0f, 0.06f, 0f);
        Matrix.scaleM(torso, 0, sx, sy, sx);
        Matrix.translateM(torso, 0, 0f, -0.06f, 0f);

        drawTail(torso);
        ellipsoid(torso, 0f, 0.40f, 0f, 0.44f, 0.36f, 0.34f, stage == 4 ? NAVY : FUR, true, OUTLINE);
        if (stage == 4) drawSuit(torso);
        else ellipsoid(torso, 0f, 0.31f, 0.21f, 0.22f, 0.19f, 0.15f, BELLY, true, 0f); // 배가 겉면을 비스듬히 뚫고 나와야 가장자리가 고르다
        if (stage == 2) drawBook(torso);
        drawFeet(cat);
        drawNeckOutfit(cat, headDy);
        float headY = drawHead(cat, headDy);
        drawPaws(cat, headY);
        drawJoy(root);
        if (run > 0.05f && silhouette == 0) drawWind(root); // 반투명이라 맨 나중에
    }

    // 달릴 때 몸 뒤쪽(달리는 쪽의 반대)에 바람 줄 세 개가 흘러가며 옅어진다. CatView.drawSpeedLines 와 같은 자리, 같은 진하기.
    // 화면 기준 가로줄이고, 몸에 가리는 데는 가린다(깊이는 보되 쓰지 않는다).
    private void drawWind(float[] root) {
        float flow = (time * 3f) % 1f;
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA); // 미리 곱한 알파
        GLES20.glDepthMask(false);
        for (int k = 0; k < 3; k++) {
            float t = (flow + k / 3f) % 1f;
            float x = 0.64f + 0.24f * t, y = 0.74f - 0.2f * k; // 그림 좌표로 줄 가운데 (82 + 12t, 58 + 10k)
            GLES20.glUniform1f(uAlpha, 0.5f * run * (1f - t));
            ellipsoid(root, -runFacing * x, y, 0.05f, 0.08f, 0.012f, 0.012f, LINE, false, 0f);
        }
        GLES20.glUniform1f(uAlpha, 1f);
        GLES20.glDepthMask(true);
        GLES20.glDisable(GLES20.GL_BLEND);
    }

    private void drawTail(float[] torso) {
        float s = (float) Math.sin(tailPhase);
        float[] c = {
                0.10f, 0.12f, -0.24f,
                0.40f, 0.08f, -0.42f,
                0.62f + 0.03f * s, 0.36f, -0.40f,
                0.50f + 0.14f * s, 0.74f - 0.03f * Math.abs(s), -0.30f + 0.06f * s};
        // 달리면 꼬리가 뒤로 눕는다
        float[] runTip = {0.12f + 0.05f * s, 0.55f, -0.78f};
        for (int i = 0; i < 3; i++) c[9 + i] += (runTip[i] - c[9 + i]) * run;
        c[6] += (0.30f - c[6]) * run;
        int n = 16;
        float[] p = new float[n * 3], radii = new float[n];
        for (int i = 0; i < n; i++) {
            float t = i / (n - 1f), u = 1f - t;
            float b0 = u * u * u, b1 = 3 * u * u * t, b2 = 3 * u * t * t, b3 = t * t * t;
            for (int k = 0; k < 3; k++) p[3 * i + k] = b0 * c[k] + b1 * c[3 + k] + b2 * c[6 + k] + b3 * c[9 + k];
            // 놀라면 털이 펑 부푼다(삐죽삐죽하게 굵기를 조금씩 달리한다)
            float fluff = 1f + puff * (0.9f + 0.25f * (float) Math.sin(i * 1.7f));
            radii[i] = (0.066f - 0.008f * t) * fluff;
        }
        tail.update(Mesh3D.tubeData(p, radii, 10));
        drawPart(tail, torso, FUR, true, OUTLINE, 0f);
    }

    private void drawFeet(float[] cat) {
        for (int j = 0; j < 2; j++) {
            float step = run > 0.01f ? (float) Math.sin(time * 13 + j * Math.PI) : 0f;
            float x = j == 0 ? -0.16f : 0.16f;
            float z = 0.2f + step * 0.09f * run, y = 0.065f + Math.max(0f, step) * 0.05f * run;
            ellipsoid(cat, x, y, z, 0.12f, 0.07f, 0.13f, BELLY, true, OUTLINE);
        }
    }

    // 떠 있는 앞발: 그림 좌표 자리를 3D 로 옮기고, 몸이나 얼굴 앞에 오게 앞뒤 자리를 정한다
    private void drawPaws(float[] cat, float headY) {
        for (int i = 0; i < 2; i++) {
            float x = (pawX[i] - 50f) / 50f, y = (95f - pawY[i]) / 50f;
            float z = Math.max(0.1f, Math.max(front(x, y, 0f, 0.40f, 0f, 0.44f, 0.36f, 0.34f),
                    front(x, y, 0f, headY, 0.06f, HA, HB, HC))) + 0.07f;
            float[] m = pool(cat);
            Matrix.translateM(m, 0, x, y, z);
            Matrix.rotateM(m, 0, -pawRot[i], 0f, 0f, 1f);
            float[] paw = pool(m);
            Matrix.scaleM(paw, 0, 0.088f, 0.076f, 0.085f);
            drawPart(sphere, paw, FUR, true, OUTLINE, 0f);
            if (pawPalm[i]) { // 발바닥: 크림색에 분홍 젤리(큰 것 하나, 발가락 넷)
                ellipsoid(m, 0f, 0f, 0.07f, 0.07f, 0.06f, 0.02f, BELLY, true, 0f);
                ellipsoid(m, 0f, -0.02f, 0.088f, 0.038f, 0.029f, 0.008f, PINK, false, 0f);
                float[][] toes = {{-0.044f, 0.02f}, {-0.016f, 0.044f}, {0.016f, 0.044f}, {0.044f, 0.02f}};
                for (float[] t : toes) ellipsoid(m, t[0], t[1], 0.084f, 0.016f, 0.016f, 0.008f, PINK, false, 0f);
            }
            if (pawKibble[i]) ellipsoid(m, 0f, 0.096f, 0.03f, 0.046f, 0.046f, 0.046f, KIBBLE, true, OUTLINE * 0.6f);
        }
    }

    // (x, y) 자리에서 타원체 앞쪽 겉면의 z. 밖이면 아주 작은 값.
    private static float front(float x, float y, float cx, float cy, float cz, float rx, float ry, float rz) {
        float dx = (x - cx) / rx, dy = (y - cy) / ry, k = 1f - dx * dx - dy * dy;
        return k <= 0f ? -10f : cz + rz * (float) Math.sqrt(k);
    }

    private void drawSuit(float[] torso) {
        ellipsoid(torso, 0f, 0.56f, 0.21f, 0.14f, 0.17f, 0.12f, SHIRT, true, 0f);
        ellipsoid(torso, 0f, 0.50f, 0.305f, 0.035f, 0.10f, 0.03f, TIE, true, 0f);
        ellipsoid(torso, 0f, 0.61f, 0.285f, 0.03f, 0.03f, 0.03f, TIE, true, 0f);
        ellipsoid(torso, 0f, 0.28f, 0.325f, 0.02f, 0.02f, 0.02f, GOLD, true, 0f);
        ellipsoid(torso, 0f, 0.18f, 0.275f, 0.02f, 0.02f, 0.02f, GOLD, true, 0f);
    }

    private void drawBook(float[] torso) {
        float[] m = pool(torso);
        Matrix.translateM(m, 0, 0f, 0.36f, 0.38f);
        Matrix.rotateM(m, 0, -12f, 1f, 0f, 0f);
        drawPart(book, m, MINT, true, 0f, 0f);
        drawHull(bookLine, m);
        float[] spine = pool(m);
        Matrix.translateM(spine, 0, 0f, 0f, 0.027f);
        Matrix.scaleM(spine, 0, 0.008f, 0.165f, 0.004f); // 책 높이(0.34)의 절반
        drawPart(sphere, spine, LINE, false, 0f, 0f);
    }

    // 사료 그릇. 먹기 시작할 때 커지며 나타나고 끝날 때 사라진다. 한 입 먹을 때마다 사료가 한 알씩 준다.
    private void drawBowl(float[] ground) {
        float e = time - eatStart;
        float grow = Math.max(0.02f, Math.min(1f, Math.min(e, eatLength - e) / 0.2f));
        float[] m = pool(ground);
        Matrix.translateM(m, 0, 0f, 0f, 0.52f);
        Matrix.scaleM(m, 0, 0.28f * grow, 0.28f * grow, 0.28f * grow);
        drawPart(bowl, m, MINT, true, OUTLINE * grow, 0f); // 작을 때 테두리만 남지 않게
        int picked = e < 0.35f ? 0 : 1 + (int) ((e - 0.35f) / BITE_TIME);
        int left = Math.max(0, 5 - picked);
        float[][] spots = {{-0.36f, 0.44f, 0.05f}, {0.34f, 0.44f, -0.08f}, {-0.12f, 0.47f, 0.28f}, {0.16f, 0.47f, 0.26f}, {0.02f, 0.5f, -0.24f}};
        for (int i = 0; i < left; i++) {
            float[] k = pool(m);
            Matrix.translateM(k, 0, spots[i][0], spots[i][1], spots[i][2]);
            Matrix.scaleM(k, 0, 0.17f, 0.15f, 0.17f);
            drawPart(sphere, k, KIBBLE, true, 0f, 0f);
        }
    }

    private void drawDust(float[] ground) {
        float flow = (time * 3f) % 1f;
        for (int k = 0; k < 3; k++) {
            float t = (flow + k / 3f) % 1f;
            float r = (0.035f + 0.05f * t) * (1f - t) * run;
            if (r < 0.004f) continue;
            float x = (k - 1) * 0.12f;
            ellipsoid(ground, x, 0.05f + 0.1f * t, -0.35f - 0.45f * t, r, r, r, DUST, true, 0f);
        }
    }

    // 굴러간 만큼 돌아가는 실뭉치(분홍 공에 진한 실 세 가닥)
    private void drawYarn(float[] root) {
        float x = yarnX();
        float[] m = pool(root);
        Matrix.translateM(m, 0, (x - 50f) / 50f, YARN_HEIGHT, YARN_DEPTH);
        Matrix.rotateM(m, 0, -x * 9.5f, 0f, 0f, 1f);
        float[] ball = pool(m);
        Matrix.scaleM(ball, 0, 0.1f, 0.1f, 0.1f);
        drawPart(sphere, ball, YARN, true, OUTLINE, 0f);
        float[][] turns = {{25f, 1f, 0f, 0f}, {-35f, 0f, 0f, 1f}, {70f, 1f, 0.3f, 0f}};
        for (float[] t : turns) {
            float[] ring = pool(m);
            Matrix.rotateM(ring, 0, t[0], t[1], t[2], t[3]);
            Matrix.scaleM(ring, 0, 0.098f, 0.098f, 0.098f);
            drawPart(torus, ring, YARN_DARK, true, 0f, 0f);
        }
    }

    // 머리. 몸을 따라 오르내리고 목을 축으로 기울어진다. 머리 가운데의 높이를 돌려준다(앞발 자리 정하기에 쓴다).
    private float drawHead(float[] cat, float headDy) {
        float[] head = pool(cat);
        Matrix.translateM(head, 0, 0f, 0.64f - (headDy + sulk * 2.5f) / 50f, 0.02f); // 목
        Matrix.rotateM(head, 0, lookX * 16f, 0f, 1f, 0f);
        Matrix.rotateM(head, 0, lookY * 9f + sulk * 8f, 1f, 0f, 0f);  // 아래를 보면 고개를 숙인다
        Matrix.rotateM(head, 0, -tilt - lookX * 4f, 0f, 0f, 1f);      // 그림의 기울기(시계 방향이 +)
        Matrix.translateM(head, 0, 0f, 0.42f, 0.04f);

        float[] m = pool(head);
        Matrix.scaleM(m, 0, HA, HB, HC);
        drawPart(sphere, m, FUR, true, OUTLINE, HEAD_PULL);
        for (Mesh3D s : stripes) drawPart(s, head, STRIPE, true, 0f, 0f);
        drawEars(head);
        drawFace(head);
        if (stage == 1 || stage == 2) drawGlasses(head);
        if (stage == 3 && wearHead.isEmpty()) drawCap(head); // 머리 꾸미기를 입으면 학사모 대신 그걸 쓴다
        drawHeadOutfit(head);
        drawHeadMarks(head);
        return 0.64f - (headDy + sulk * 2.5f) / 50f + 0.42f;
    }

    private void drawEars(float[] head) {
        float twitch = twitchStart >= 0 ? (float) Math.sin((time - twitchStart) / 0.3f * Math.PI) * 14f : 0f;
        // 쓰다듬거나 슬프거나 시무룩하면 귀가 옆으로 눕는다. 듣거나 놀라면 쫑긋 선다.
        float flat = happy * 10f + Math.max(mood >= 2 ? 14f : 0f, sulk * 16f) - listen * 9f - puff * 6f;
        for (int j = 0; j < 2; j++) {
            float side = j == 0 ? -1f : 1f;
            float angle = 18f + flat + ((j == 0) == twitchLeft ? twitch : 0f);
            float[] base = pool(head);
            Matrix.translateM(base, 0, side * 0.25f, 0.28f, -0.03f);
            Matrix.rotateM(base, 0, -side * angle, 0f, 0f, 1f);
            Matrix.rotateM(base, 0, -8f, 1f, 0f, 0f);
            float[] m = pool(base);
            Matrix.scaleM(m, 0, 0.15f, 0.36f, 0.075f);
            drawPart(cone, m, FUR, true, OUTLINE, 0f);
            float[] inner = pool(base);
            Matrix.translateM(inner, 0, 0f, 0.02f, 0.034f);
            Matrix.scaleM(inner, 0, 0.09f, 0.26f, 0.046f);
            drawPart(cone, inner, PINK, true, 0f, 0f);
        }
    }

    private void drawFace(float[] head) {
        boolean sad = mood >= 2;           // 오래 굶어서 슬프면 눈물까지 흘린다
        boolean down = sad || sulk > 0.5f; // 시무룩해도 눈썹과 입이 처진다
        float px = lookX * 1.3f, py = lookY;

        if (happy > 0.5f) {
            for (Mesh3D h : happyEyes) drawPart(h, head, LINE, false, 0f, 0f); // 좋아서 감은 ^^ 눈
        } else if (down) {
            eye(head, 42f + px * 0.6f, 44f + py * 0.6f, 2.6f, 2.6f * blinkOpen(), 0.8f);
            eye(head, 58f + px * 0.6f, 44f + py * 0.6f, 2.6f, 2.6f * blinkOpen(), 0.8f);
            drawPart(browL, head, LINE, false, 0f, 0f);
            drawPart(browR, head, LINE, false, 0f, 0f);
            if (sad) {
                float[] t = along(head, onHead2d(39f, 50.3f, 0.006f));
                Matrix.scaleM(t, 0, 0.025f, 0.042f, 0.012f);
                drawPart(sphere, t, TEAR, false, 0f, 0f);
            }
        } else {
            float wide = 1f + 0.3f * puff; // 놀라면 눈이 동그래진다
            eye(head, 42f + px, 43f + py, 2.6f * wide, 3.4f * wide * blinkOpen(), 0.9f);
            eye(head, 58f + px, 43f + py, 2.6f * wide, 3.4f * wide * blinkOpen(), 0.9f);
        }

        // 볼은 좋아하면 조금 커진다
        float blush = 1f + happy * 0.25f;
        for (int j = 0; j < 2; j++) {
            float[] m = along(head, onHead2d(j == 0 ? 35f : 65f, 50f, 0f));
            Matrix.scaleM(m, 0, 0.075f * blush, 0.042f * blush, 0.012f);
            drawPart(sphere, m, PINK, true, 0f, 0f);
        }
        float[] nose = along(head, onHead2d(50f, 49f, 0.004f));
        Matrix.scaleM(nose, 0, 0.036f, 0.024f, 0.022f);
        drawPart(sphere, nose, PINK, true, 0f, 0f);

        if (licking() && Math.sin((time - groomStart) * 16) > -0.3) {
            // 그루밍: 혀를 날름 내밀어 앞발을 핥는다
            float[] t = along(head, onHead2d(51.5f, 55.4f, 0.004f));
            Matrix.scaleM(t, 0, 0.038f, 0.046f, 0.014f);
            drawPart(sphere, t, PINK, false, 0.006f, 0f);
        } else if (mouth > 0.15f) {
            float[] o = along(head, onHead2d(50f, 53.6f, 0.002f));
            Matrix.scaleM(o, 0, 0.044f, Math.max(0.01f, 0.048f * mouth), 0.012f);
            drawPart(sphere, o, MOUTH, false, 0.006f, 0f);
        } else if (down) {
            drawPart(mouthSad, head, LINE, false, 0f, 0f);
        } else {
            drawPart(mouthW, head, LINE, false, 0f, 0f);
        }
    }

    // 눈 하나(그림 좌표 자리와 반지름). 세로가 충분히 열리면 반짝이를 얹는다.
    private void eye(float[] head, float x, float y, float rx, float ry, float shine) {
        float[] m = along(head, onHead2d(x, y, 0f));
        Matrix.scaleM(m, 0, rx / 50f, Math.max(0.007f, ry / 50f), 0.016f);
        drawPart(sphere, m, LINE, false, 0f, 0f);
        if (ry > 1.2f) {
            float[] s = along(head, onHead2d(x + 0.9f, y - 1.3f * ry / 3.4f, 0.012f));
            Matrix.scaleM(s, 0, shine / 50f, shine / 50f, 0.008f);
            drawPart(sphere, s, SHINE, false, 0f, 0f);
        }
    }

    private void drawGlasses(float[] head) {
        for (int j = 0; j < 2; j++) {
            float[] m = along(head, onHead2d(j == 0 ? 42f : 58f, 43f, 0.035f));
            Matrix.rotateM(m, 0, 90f, 1f, 0f, 0f); // 고리를 얼굴 쪽으로 세운다
            Matrix.scaleM(m, 0, 0.125f, 0.125f, 0.125f);
            drawPart(torus, m, LINE, false, 0f, 0f);
        }
        drawPart(bridge, head, LINE, false, 0f, 0f);
    }

    private void drawCap(float[] head) {
        float[] tilted = pool(head);
        Matrix.translateM(tilted, 0, 0f, 0.31f, -0.02f);
        Matrix.rotateM(tilted, 0, -10f, 1f, 0f, 0f);
        float[] m = pool(tilted);
        Matrix.scaleM(m, 0, 0.24f, 0.13f, 0.24f);
        drawPart(band, m, NAVY, true, OUTLINE, 0f);
        m = pool(tilted);
        Matrix.translateM(m, 0, 0f, 0.13f, 0f);
        Matrix.rotateM(m, 0, 45f, 0f, 1f, 0f);
        Matrix.rotateM(m, 0, -90f, 1f, 0f, 0f); // 판을 눕힌다
        drawPart(board, m, NAVY, true, 0f, 0f);
        drawHull(boardLine, m);
        // 술: 판 가운데에서 오른쪽 모서리로, 거기서 아래로
        ellipsoid(tilted, 0f, 0.16f, 0f, 0.03f, 0.015f, 0.03f, GOLD, true, 0f);
        drawPart(tassel, tilted, GOLD, true, 0f, 0f);
        ellipsoid(tilted, 0.455f, -0.07f, 0.02f, 0.032f, 0.04f, 0.032f, GOLD, true, 0f);
    }

    // 머리 꾸미기(상점). 머리와 같이 기울고 오르내린다. 모양과 색은 ItemArt 그림을 따른다.
    private void drawHeadOutfit(float[] head) {
        switch (wearHead) {
            case "ribbon": {
                // 오른쪽 귀 앞에 보는 사람 쪽을 향해 단다(그림처럼 18도 기울인다)
                float[] p = onHead2d(64f, 27f, 0f);
                float[] m = pool(head);
                Matrix.translateM(m, 0, p[0], p[1], p[2] + 0.07f);
                Matrix.rotateM(m, 0, -18f, 0f, 0f, 1f);
                Matrix.rotateM(m, 0, -25f, 1f, 0f, 0f);
                for (int j = 0; j < 2; j++) {
                    float side = j == 0 ? -1f : 1f;
                    float[] lobe = pool(m);
                    Matrix.translateM(lobe, 0, side * 0.075f, 0f, 0f);
                    Matrix.rotateM(lobe, 0, side * 18f, 0f, 0f, 1f);
                    Matrix.scaleM(lobe, 0, 0.07f, 0.055f, 0.03f);
                    drawPart(sphere, lobe, RIBBON, true, OUTLINE, 0f);
                    float[] end = pool(m);
                    Matrix.translateM(end, 0, side * 0.03f, -0.065f, -0.005f);
                    Matrix.rotateM(end, 0, side * 25f, 0f, 0f, 1f);
                    Matrix.scaleM(end, 0, 0.022f, 0.05f, 0.018f);
                    drawPart(sphere, end, RIBBON, true, OUTLINE, 0f);
                }
                ellipsoid(m, 0f, 0f, 0.02f, 0.032f, 0.032f, 0.028f, RIBBON, true, OUTLINE);
                break;
            }
            case "strawhat": {
                float[] hat = pool(head);
                Matrix.translateM(hat, 0, 0f, 0.27f, -0.01f);
                Matrix.rotateM(hat, 0, -6f, 1f, 0f, 0f);
                float[] m = pool(hat);
                Matrix.scaleM(m, 0, 0.47f, 0.035f, 0.47f);
                drawPart(puck, m, STRAW, true, OUTLINE, 0f); // 챙
                m = pool(hat);
                Matrix.translateM(m, 0, 0f, 0.02f, 0f);
                Matrix.scaleM(m, 0, 0.265f, 0.34f, 0.265f);
                drawPart(dome, m, STRAW, true, OUTLINE, 0f); // 머리 덮는 곳
                m = pool(hat);
                Matrix.translateM(m, 0, 0f, 0.03f, 0f);
                Matrix.scaleM(m, 0, 0.272f, 0.06f, 0.272f);
                drawPart(band, m, RED, true, 0f, 0f);       // 빨간 띠
                for (int j = -1; j <= 1; j++) {               // 밀짚 결
                    float[] s = pool(hat);
                    Matrix.rotateM(s, 0, j * 28f, 0f, 1f, 0f);
                    Matrix.translateM(s, 0, 0f, 0.2f, 0.215f);
                    Matrix.rotateM(s, 0, -38f, 1f, 0f, 0f);
                    Matrix.scaleM(s, 0, 0.006f, 0.07f, 0.004f);
                    drawPart(sphere, s, STRAW_DARK, false, 0f, 0f);
                }
                break;
            }
            case "beanie": {
                float[] m = pool(head);
                Matrix.translateM(m, 0, 0f, 0.08f, 0f);
                Matrix.scaleM(m, 0, 0.455f, 0.12f, 0.455f);
                drawPart(band, m, MINT_DARK, true, OUTLINE, 0f); // 접은 밑단
                m = pool(head);
                Matrix.translateM(m, 0, 0f, 0.19f, 0f);
                Matrix.scaleM(m, 0, 0.445f, 0.33f, 0.44f);
                drawPart(dome, m, MINT, true, OUTLINE, 0f);
                ellipsoid(head, 0f, 0.56f, 0f, 0.085f, 0.085f, 0.085f, CREAM, true, OUTLINE); // 방울
                break;
            }
        }
    }

    // 목 꾸미기(상점). 턱 바로 아래에서 머리를 따라 오르내리고 조금 같이 기운다.
    private void drawNeckOutfit(float[] cat, float headDy) {
        if (wearNeck.isEmpty()) return;
        float[] neck = pool(cat);
        Matrix.translateM(neck, 0, 0f, 0.64f - (headDy + sulk * 1.5f) / 50f, 0.02f);
        Matrix.rotateM(neck, 0, -tilt * 0.4f, 0f, 0f, 1f);
        if (wearNeck.equals("bell")) {
            float[] m = pool(neck);
            Matrix.translateM(m, 0, 0f, -0.02f, 0f);
            Matrix.rotateM(m, 0, 14f, 1f, 0f, 0f); // 앞쪽이 조금 낮게
            Matrix.scaleM(m, 0, 0.36f, 0.33f, 0.28f);
            drawPart(torus, m, RED, true, OUTLINE * 0.5f, 0f);
            ellipsoid(neck, 0f, -0.1f, 0.33f, 0.07f, 0.07f, 0.07f, GOLD, true, OUTLINE);
            ellipsoid(neck, 0f, -0.1f, 0.398f, 0.05f, 0.007f, 0.006f, LINE, false, 0f);
            ellipsoid(neck, 0f, -0.13f, 0.39f, 0.012f, 0.012f, 0.008f, LINE, false, 0f);
            ellipsoid(neck, -0.025f, -0.07f, 0.39f, 0.013f, 0.013f, 0.006f, SHINE, false, 0f);
        } else if (wearNeck.equals("bowtie")) {
            for (int j = 0; j < 2; j++) {
                float side = j == 0 ? -1f : 1f;
                float[] w = pool(neck);
                Matrix.translateM(w, 0, side * 0.085f, -0.03f, 0.30f);
                Matrix.rotateM(w, 0, side * 12f, 0f, 0f, 1f);
                Matrix.scaleM(w, 0, 0.075f, 0.058f, 0.03f);
                drawPart(sphere, w, NAVY, true, OUTLINE, 0f);
                ellipsoid(neck, side * 0.06f, -0.005f, 0.328f, 0.011f, 0.011f, 0.006f, SHIRT, false, 0f);
                ellipsoid(neck, side * 0.105f, -0.05f, 0.322f, 0.011f, 0.011f, 0.006f, SHIRT, false, 0f);
            }
            ellipsoid(neck, 0f, -0.03f, 0.315f, 0.034f, 0.034f, 0.024f, NAVY_DARK, true, OUTLINE);
        }
    }

    // 머리를 따라 움직이는 표시: 갸우뚱 ?, 깜짝 !, 듣는 동안 귀 옆 소리 물결
    private void drawHeadMarks(float[] head) {
        float bob = 1.5f * (float) Math.sin(time * 6);
        if (time < puzzleUntil) {
            float[] m = pool(head);
            Matrix.translateM(m, 0, ((puzzleSide > 0 ? 75f : 25f) - 50f) / 50f, (42f - 11f - bob) / 50f, 0.12f);
            Matrix.scaleM(m, 0, 1.4f, 1.4f, 1.4f);
            drawPart(hook, m, LINE, false, 0f, 0f);
            ellipsoid(m, 0f, -0.058f, 0f, 0.014f, 0.014f, 0.014f, LINE, false, 0f);
        }
        if (startleStart >= 0 && time - startleStart < 0.9f) {
            float[] m = pool(head);
            Matrix.translateM(m, 0, (76f - 50f) / 50f, (42f - 10f) / 50f, 0.12f);
            ellipsoid(m, 0f, 0.03f, 0f, 0.02f, 0.06f, 0.016f, LINE, false, 0f);
            ellipsoid(m, 0f, -0.06f, 0f, 0.019f, 0.019f, 0.016f, LINE, false, 0f);
        }
        if (listen > 0.05f) {
            for (int k = 0; k < 2; k++) {
                float r = (4f + k * 4f + ((time * 1.5f) % 1f) * 2f) / 50f;
                float thick = Math.max(0.003f, 0.011f * listen * (1f - k * 0.35f));
                int n = 9;
                float[] p = new float[n * 3];
                for (int i = 0; i < n; i++) {
                    double a = Math.toRadians(-45 + 90.0 * i / (n - 1));
                    p[3 * i] = (70f - 50f) / 50f + r * (float) Math.cos(a);
                    p[3 * i + 1] = (42f - 21f) / 50f - r * (float) Math.sin(a);
                    p[3 * i + 2] = 0.06f;
                }
                waves[k].update(Mesh3D.tubeData(p, same(n, thick), 6));
                drawPart(waves[k], head, LINE, false, 0f, 0f);
            }
        }
    }

    // 그루밍을 마치면 머리 옆에 반짝이, 뒹굴고 나면 하트 두 개가 떠오른다(화면 기준)
    private void drawJoy(float[] root) {
        if (groomStart >= 0 && time - groomStart > 1.4f) {
            float k = (time - groomStart - 1.4f) / (GROOM_TIME - 1.4f);
            float s = 3.5f * (float) Math.sin(k * Math.PI);
            sparkle(root, 27f, 30f, s);
            sparkle(root, 75f, 25f, s * 0.8f);
        }
        if (rollStart >= 0 && time - rollStart > ROLL_TIME * 0.6f) {
            float k = (time - rollStart - ROLL_TIME * 0.6f) / (ROLL_TIME * 0.4f + 1.2f);
            heart3d(root, 38f, 30f - k * 18f, 1f, 1f - k, 0);
            heart3d(root, 63f, 26f - k * 22f, 0.8f, 1f - k, 1);
        }
    }

    private void sparkle(float[] root, float x, float y, float s) {
        if (s <= 0.1f) return;
        float[] m = pool(root);
        Matrix.translateM(m, 0, (x - 50f) / 50f, (95f - y) / 50f, 0.3f);
        ellipsoid(m, 0f, 0f, 0f, s / 50f, 0.008f, 0.008f, GOLD, false, 0f);
        ellipsoid(m, 0f, 0f, 0f, 0.008f, 1.4f * s / 50f, 0.008f, GOLD, false, 0f);
    }

    private void heart3d(float[] root, float x, float y, float size, float fade, int j) {
        if (fade <= 0f) return;
        float s = 0.11f * size * (float) Math.sqrt(Math.min(1f, fade));
        float[] m = pool(root);
        Matrix.translateM(m, 0, (x - 50f) / 50f, (95f - y) / 50f, 0.3f);
        Matrix.rotateM(m, 0, (float) Math.sin(time * 3 + j) * 35f, 0f, 1f, 0f);
        Matrix.rotateM(m, 0, j == 0 ? 12f : -12f, 0f, 0f, 1f);
        Matrix.scaleM(m, 0, s, s, s);
        drawPart(heart, m, HEART, true, 0f, 0f);
        drawHull(heartLine, m);
    }

    // ---------------- 그리기 도우미 ----------------

    private void ellipsoid(float[] parent, float x, float y, float z, float rx, float ry, float rz, int color, boolean lit, float outline) {
        float[] m = pool(parent);
        Matrix.translateM(m, 0, x, y, z);
        Matrix.scaleM(m, 0, rx, ry, rz);
        drawPart(sphere, m, color, lit, outline, 0f);
    }

    // 머리 위 한 점(onHead 결과)으로 옮기고, 그 자리의 바깥쪽이 +z 가 되게 돌린 틀
    private float[] along(float[] head, float[] p) {
        float[] m = pool(head);
        Matrix.translateM(m, 0, p[0], p[1], p[2]);
        Matrix.rotateM(m, 0, (float) Math.toDegrees(Math.atan2(p[3], p[5])), 0f, 1f, 0f);
        Matrix.rotateM(m, 0, (float) -Math.toDegrees(Math.asin(Math.max(-1f, Math.min(1f, p[4])))), 1f, 0f, 0f);
        return m;
    }

    /** 머리 타원체 앞쪽 겉면의 한 점과 그 자리 법선 {x, y, z, nx, ny, nz}. u, v 는 머리 그림 좌표를 머리 반지름(21)으로 나눈 값. */
    private static float[] onHead(float u, float v, float lift) {
        float w = (float) Math.sqrt(Math.max(0.02f, 1f - u * u - v * v));
        float x = u * HA, y = v * HB, z = w * HC;
        float nx = x / (HA * HA), ny = y / (HB * HB), nz = z / (HC * HC);
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= len;
        ny /= len;
        nz /= len;
        return new float[]{x + nx * lift, y + ny * lift, z + nz * lift, nx, ny, nz};
    }

    private static float[] onHead2d(float x2d, float y2d, float lift) {
        return onHead((x2d - 50f) / 21f, (42f - y2d) / 21f, lift);
    }

    // CatView 머리 그림 위의 2차 곡선들(q: x0 y0 cx cy x1 y1 [cx cy x1 y1 ...])을 머리 겉면에 붙인 점들
    private static float[] faceCurve(float[] q, int n, float lift) {
        int curves = (q.length - 2) / 4;
        float[] out = new float[(curves * (n - 1) + 1) * 3];
        int o = 0;
        for (int c = 0; c < curves; c++) {
            float x0 = q[4 * c], y0 = q[4 * c + 1], cx = q[4 * c + 2], cy = q[4 * c + 3], x1 = q[4 * c + 4], y1 = q[4 * c + 5];
            for (int i = c == 0 ? 0 : 1; i < n; i++) {
                float t = i / (n - 1f), u = 1f - t;
                float x = u * u * x0 + 2 * u * t * cx + t * t * x1, y = u * u * y0 + 2 * u * t * cy + t * t * y1;
                float[] p = onHead2d(x, y, lift);
                out[o++] = p[0];
                out[o++] = p[1];
                out[o++] = p[2];
            }
        }
        return out;
    }

    private static float[] same(int n, float r) {
        float[] a = new float[n];
        Arrays.fill(a, r);
        return a;
    }

    private static Mesh3D faceTube(float[] q, int n, float lift, float radius) {
        float[] p = faceCurve(q, n, lift);
        return Mesh3D.tube(p, same(p.length / 3, radius), 6, false);
    }

    private void buildMeshes() {
        sphere = Mesh3D.sphere(24, 36);
        cone = Mesh3D.cone(16);
        disc = Mesh3D.disc(28);
        torus = Mesh3D.torus(0.1f, 10, 24);
        bowl = Mesh3D.bowl(24);
        band = Mesh3D.band(24);
        puck = Mesh3D.puck(24);
        // 위가 막힌 반구(모자): 바깥 면을 아래에서 위로 따라가는 옆모습
        int dn = 10;
        float[] dr = new float[dn + 1], dy = new float[dn + 1];
        for (int i = 0; i <= dn; i++) {
            double phi = Math.PI / 2 * i / dn;
            dr[i] = (float) Math.cos(phi);
            dy[i] = (float) Math.sin(phi);
        }
        dome = Mesh3D.lathe(dr, dy, dr, dy, 32);
        heart = Mesh3D.heart(0.5f, 0f);
        heartLine = Mesh3D.heart(0.5f, 0.13f);
        board = Mesh3D.box(0.64f, 0.64f, 0.035f);
        boardLine = Mesh3D.box(0.64f + 2 * OUTLINE, 0.64f + 2 * OUTLINE, 0.035f + 2 * OUTLINE);
        book = Mesh3D.box(0.5f, 0.34f, 0.05f);
        bookLine = Mesh3D.box(0.5f + 2 * OUTLINE, 0.34f + 2 * OUTLINE, 0.05f + 2 * OUTLINE);
        float[] line16 = new float[16 * 3];
        for (int i = 0; i < 16; i++) line16[3 * i + 1] = i * 0.05f;
        tail = Mesh3D.tube(line16, same(16, 0.06f), 10, true);
        float[] line9 = new float[9 * 3];
        for (int i = 0; i < 9; i++) line9[3 * i] = i * 0.02f;
        waves = new Mesh3D[]{Mesh3D.tube(line9, same(9, 0.01f), 6, true), Mesh3D.tube(line9, same(9, 0.01f), 6, true)};
        float[] tp = {0f, 0.155f, 0f, 0.22f, 0.157f, 0f, 0.44f, 0.155f, 0f, 0.45f, 0.05f, 0.01f, 0.455f, -0.04f, 0.02f};
        tassel = Mesh3D.tube(tp, same(5, 0.012f), 6, false);

        // 물음표: 위쪽 고리를 시계 방향으로 돌아 내려온 뒤 짧은 줄기(점은 따로 그린다)
        int hn = 11;
        float[] hp = new float[(hn + 1) * 3];
        for (int i = 0; i < hn; i++) {
            double a = Math.toRadians(160 - 230.0 * i / (hn - 1));
            hp[3 * i] = 0.04f * (float) Math.cos(a);
            hp[3 * i + 1] = 0.045f + 0.04f * (float) Math.sin(a);
        }
        hp[3 * hn] = 0f;
        hp[3 * hn + 1] = -0.025f;
        hook = Mesh3D.tube(hp, same(hn + 1, 0.011f), 6, false);

        // 이마 줄무늬 셋: CatView 의 (44,23)-(45,29), (50,21.5)-(50,28), (56,23)-(55,29)
        float[][] lines = {{44, 23, 45, 29}, {50, 21.5f, 50, 28}, {56, 23, 55, 29}};
        stripes = new Mesh3D[3];
        for (int i = 0; i < 3; i++) {
            float[] l = lines[i];
            stripes[i] = faceTube(new float[]{l[0], l[1], (l[0] + l[2]) / 2, (l[1] + l[3]) / 2, l[2], l[3]}, 5, 0.004f, 0.02f);
        }
        mouthW = faceTube(new float[]{46.5f, 52, 48.5f, 54, 50, 51.5f, 51.5f, 54, 53.5f, 52}, 7, 0.004f, 0.011f);
        mouthSad = faceTube(new float[]{46.5f, 54.5f, 50, 51.5f, 53.5f, 54.5f}, 7, 0.004f, 0.011f);
        browL = faceTube(new float[]{37, 38.5f, 41, 37.25f, 45, 36}, 5, 0.006f, 0.012f);
        browR = faceTube(new float[]{63, 38.5f, 59, 37.25f, 55, 36}, 5, 0.006f, 0.012f);
        happyEyes = new Mesh3D[]{
                faceTube(new float[]{39, 44, 42, 40, 45, 44}, 8, 0.008f, 0.014f),
                faceTube(new float[]{55, 44, 58, 40, 61, 44}, 8, 0.008f, 0.014f)};
        bridge = faceTube(new float[]{47.8f, 43, 50, 42.6f, 52.2f, 43}, 5, 0.035f, 0.0125f);
    }

    // 장면마다 다시 쓰는 행렬 칸. parent 를 베껴서 준다(null 이면 단위 행렬).
    private float[] pool(float[] parent) {
        if (poolTop >= pool.length) {
            Log.w(TAG, "matrix pool exhausted");
            poolTop = pool.length - 1;
        }
        float[] m = pool[poolTop++];
        if (parent == null) Matrix.setIdentityM(m, 0);
        else System.arraycopy(parent, 0, m, 0, 16);
        return m;
    }

    private void drawPart(Mesh3D mesh, float[] model, int color, boolean lit, float outline, float pull) {
        if (!Matrix.invertM(tmp, 0, model, 0)) return;
        Matrix.transposeM(normalM, 0, tmp, 0);
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0);
        GLES20.glUniformMatrix4fv(uNormal, 1, false, normalM, 0);
        int fill = silhouette != 0 ? silhouette : color, line = silhouette != 0 ? silhouette : LINE;

        GLES20.glCullFace(GLES20.GL_BACK);
        GLES20.glUniform1f(uOutline, 0f);
        GLES20.glUniform1f(uPull, 0f);
        GLES20.glUniform3f(uColor, r(fill), g(fill), b(fill));
        GLES20.glUniform1f(uShade, lit && silhouette == 0 ? 1f : 0f);
        mesh.draw(aPos, aNormal);

        if (outline > 0f) {
            // 테두리: 앞면을 버리고 부풀린 뒷면만 그린다
            GLES20.glCullFace(GLES20.GL_FRONT);
            GLES20.glUniform1f(uOutline, outline);
            GLES20.glUniform1f(uPull, pull);
            GLES20.glUniform3f(uColor, r(line), g(line), b(line));
            GLES20.glUniform1f(uShade, 0f);
            mesh.draw(aPos, aNormal);
        }
    }

    // 따로 만든 테두리용 껍데기(한 벌 큰 도형)의 뒷면만 테두리 색으로
    private void drawHull(Mesh3D hull, float[] model) {
        if (!Matrix.invertM(tmp, 0, model, 0)) return;
        Matrix.transposeM(normalM, 0, tmp, 0);
        int line = silhouette != 0 ? silhouette : LINE;
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0);
        GLES20.glUniformMatrix4fv(uNormal, 1, false, normalM, 0);
        GLES20.glCullFace(GLES20.GL_FRONT);
        GLES20.glUniform1f(uOutline, 0f);
        GLES20.glUniform1f(uPull, 0f);
        GLES20.glUniform3f(uColor, r(line), g(line), b(line));
        GLES20.glUniform1f(uShade, 0f);
        hull.draw(aPos, aNormal);
    }

    private static float r(int c) {
        return ((c >> 16) & 0xFF) / 255f;
    }

    private static float g(int c) {
        return ((c >> 8) & 0xFF) / 255f;
    }

    private static float b(int c) {
        return (c & 0xFF) / 255f;
    }

    // 3D 캣타워 그림(Tower3D)도 같은 셰이더로 그린다
    static int buildProgram() {
        int vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX), fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT);
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, vs);
        GLES20.glAttachShader(p, fs);
        GLES20.glLinkProgram(p);
        int[] ok = new int[1];
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new IllegalStateException("셰이더 연결 실패: " + GLES20.glGetProgramInfoLog(p));
        return p;
    }

    private static int compile(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new IllegalStateException("셰이더 컴파일 실패: " + GLES20.glGetShaderInfoLog(s));
        return s;
    }
}
