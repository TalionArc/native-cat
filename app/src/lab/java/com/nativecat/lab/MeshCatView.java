package com.nativecat.lab;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.nativecat.R;

import java.util.Random;

/**
 * 시안 1: 그림 한 장을 격자(메시)로 나눠 휘게 해서 움직이는 냥이. 담당: 팀원 A
 *
 * 그림 자체가 움직이는 방식이라, 더 예쁜 일러스트로 바꿔도 같은 코드를 쓴다(아래 좌표만 다시 잰다).
 * 숨쉬기, 눈 깜빡임, 꼬리 살랑, 귀 움찔은 저절로 한다.
 * 몸을 톡 누르면 말랑하게 찌그러졌다 튕기고, 머리를 쓰다듬으면 눈을 감고 고개를 기댄다.
 * 몸 쪽에서 손가락을 끌면 그쪽으로 고개를 갸웃한다.
 */
public class MeshCatView extends View {

    // 그림(proto_cat.png, 900×900) 안의 좌표. 그림을 바꾸면 여기만 다시 잰다.
    private static final float FEET_Y = 865f, CENTER_X = 450f;
    private static final float NECK_X = 450f, NECK_Y = 573f;            // 고개가 도는 중심
    private static final float HEAD_X = 450f, HEAD_Y = 378f;            // 머리 원의 중심(반지름 약 195)
    private static final float[] EAR_TIP = {286f, 92f, 610f, 92f};
    private static final float[] EAR_BASE = {350f, 250f, 550f, 250f};  // 귀가 움찔할 때 도는 중심
    private static final float TAIL_BASE_X = 615f, TAIL_BASE_Y = 815f;
    private static final float[] EYE = {376.6f, 387.8f, 520.6f, 387.8f};
    private static final float EYE_RX = 23f, EYE_RY = 30f;
    private static final float BOX_LEFT = 200f, BOX_TOP = 50f, BOX_RIGHT = 820f, BOX_BOTTOM = 885f; // 화면에 담을 범위

    private static final int FUR = 0xFFF4B37A, LINE = 0xFF4A3B32;
    private static final int MESH = 36; // 격자 칸 수(가로·세로). 많을수록 부드럽지만 계산이 늘어난다.

    private final Bitmap bitmap;
    private final float[] src = new float[(MESH + 1) * (MESH + 1) * 2];
    private final float[] dst = new float[src.length];
    private final float[] point = new float[2];
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint lidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF oval = new RectF();
    private final Random random = new Random();

    private long lastFrameMillis;
    private float time;

    // 용수철 (값, 속도)
    private float squash, squashSpeed;          // 눌려 찌그러짐 (+ 납작, - 길쭉)
    private float tilt, tiltSpeed, tiltTarget;  // 고개 기울기(도)
    private final float[] ear = new float[2], earSpeed = new float[2];
    private float pet, petTarget;               // 쓰다듬기 (0 ~ 1)
    private float tailPhase, tailAngle;
    private float nextBlink = 1.5f, blinkStart = -1f, nextTwitch = 2.5f;

    // 한 프레임 동안 같은 값
    private float breath, purr, tiltCos = 1f, tiltSin;
    private float rotX, rotY; // rotate() 결과

    // 손가락
    private float scale = 1f, offsetX, offsetY;
    private boolean touching, onHead;
    private float downX, downY, moved;

    public MeshCatView(Context context) {
        this(context, null);
    }

    public MeshCatView(Context context, AttributeSet attrs) {
        super(context, attrs);
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;
        bitmap = BitmapFactory.decodeResource(getResources(), R.drawable.proto_cat, options);

        // 격자의 원래 위치: 그림 전체를 MESH × MESH 칸으로 나눈다
        int i = 0;
        for (int row = 0; row <= MESH; row++) {
            for (int col = 0; col <= MESH; col++) {
                src[i++] = bitmap.getWidth() * (float) col / MESH;
                src[i++] = bitmap.getHeight() * (float) row / MESH;
            }
        }
        lidPaint.setColor(FUR);
        linePaint.setColor(LINE);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(9f);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float boxW = BOX_RIGHT - BOX_LEFT, boxH = BOX_BOTTOM - BOX_TOP;
        scale = Math.min(w / boxW, h / boxH);
        offsetX = (w - boxW * scale) / 2f - BOX_LEFT * scale;
        offsetY = (h - boxH * scale) / 2f - BOX_TOP * scale;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        step();
        for (int i = 0; i < src.length; i += 2) {
            deform(src[i], src[i + 1], point);
            dst[i] = point[0];
            dst[i + 1] = point[1];
        }
        canvas.save();
        canvas.translate(offsetX, offsetY);
        canvas.scale(scale, scale);
        canvas.drawBitmapMesh(bitmap, MESH, MESH, dst, 0, null, 0, bitmapPaint);
        drawEyelids(canvas);
        canvas.restore();
        postInvalidateOnAnimation();
    }

    // ---------------- 시간에 따라 바뀌는 값 ----------------

    private void step() {
        long now = SystemClock.uptimeMillis();
        float dt = lastFrameMillis == 0 ? 0f : Math.min(0.05f, (now - lastFrameMillis) / 1000f);
        lastFrameMillis = now;
        time += dt;

        // 고개: 손가락이 없으면 천천히 갸웃갸웃
        float target = touching ? tiltTarget : 3f * (float) Math.sin(time * 2 * Math.PI / 6f);
        tiltSpeed += (-(tilt - target) * 40f - tiltSpeed * 9f) * dt;
        tilt += tiltSpeed * dt;

        // 찌그러짐: 통통 튀는 용수철
        squashSpeed += (-squash * 170f - squashSpeed * 7f) * dt;
        squash += squashSpeed * dt;

        // 쓰다듬기는 천천히 따라간다
        pet += (petTarget - pet) * Math.min(1f, dt * 6f);

        // 귀 움찔
        for (int e = 0; e < 2; e++) {
            earSpeed[e] += (-ear[e] * 500f - earSpeed[e] * 16f) * dt;
            ear[e] += earSpeed[e] * dt;
        }
        if (time > nextTwitch) {
            int e = random.nextInt(2);
            earSpeed[e] += e == 0 ? -260f : 260f;
            nextTwitch = time + 2.5f + random.nextFloat() * 4f;
        }

        // 꼬리: 쓰다듬으면 더 빠르고 크게
        tailPhase += dt * 2f * (float) Math.PI / (1.8f - 0.9f * pet);
        tailAngle = (7f + 6f * pet) * (float) Math.sin(tailPhase);

        if (time > nextBlink) {
            blinkStart = time;
            nextBlink = time + 2.5f + random.nextFloat() * 3.5f;
        }

        breath = (float) Math.sin(time * 2 * Math.PI / 3.2f);
        purr = pet > 0.5f ? pet * (float) Math.sin(time * 2 * Math.PI * 9f) : 0f; // 쓰다듬는 동안 골골 떨림
        double a = Math.toRadians(tilt);
        tiltCos = (float) Math.cos(a);
        tiltSin = (float) Math.sin(a);
    }

    // ---------------- 그림 휘기 ----------------

    /** 그림 위의 한 점(x0, y0)이 이번 프레임에 어디로 가는지 out 에 넣는다. */
    private void deform(float x0, float y0, float[] out) {
        float x = x0, y = y0;

        // 1. 귀: 귀 끝에 가까울수록 많이 돈다
        for (int e = 0; e < 2; e++) {
            float d = (float) Math.hypot(x0 - EAR_TIP[e * 2], y0 - EAR_TIP[e * 2 + 1]);
            if (y0 < 320f && d < 190f) {
                float w = 1f - d / 190f;
                rotate(x, y, EAR_BASE[e * 2], EAR_BASE[e * 2 + 1], ear[e] * w * w);
                x = rotX;
                y = rotY;
            }
        }

        // 2. 꼬리: 꼬리 뿌리는 그대로, 끝으로 갈수록 많이 살랑(꼬리 끝이 머리에 가까워서 머리 원 안쪽은 빼다)
        float outsideHead = smooth(200f, 225f, (float) Math.hypot(x0 - HEAD_X, y0 - HEAD_Y));
        float wTail = smooth(600f, 650f, x0) * smooth(845f, 480f, y0) * smooth(455f, 485f, y0) * outsideHead;
        if (wTail > 0f) {
            rotate(x, y, TAIL_BASE_X, TAIL_BASE_Y, tailAngle * wTail);
            x = rotX;
            y = rotY;
        }

        // 3. 머리: 목 위쪽만 고개를 기울이고, 쓰다듬으면 살짝 눌린다(목 근처는 반쯤 따라와서 자연스럽게 꺾인다)
        float wHead = smooth(615f, 535f, y0) * smooth(668f, 648f, x0);
        if (x0 > 600f && y0 > 420f) wHead *= 1f - outsideHead; // 머리 옆 꼬리 끝은 고개를 따라가지 않는다
        if (wHead > 0f) {
            float dx = (x - NECK_X) * (1f + 0.05f * pet);
            float dy = (y - NECK_Y) * (1f - 0.07f * pet);
            float hx = NECK_X + dx * tiltCos - dy * tiltSin;
            float hy = NECK_Y + dx * tiltSin + dy * tiltCos;
            x += (hx - x) * wHead;
            y += (hy - y) * wHead;
        }

        // 4. 숨쉬기와 찌그러짐: 발은 바닥에 붙어 있고 위로 갈수록 많이 늘었다 줄었다 한다
        float stretchY = (1f + 0.02f * breath + 0.008f * purr) * (1f - squash);
        float stretchX = (1f - 0.012f * breath) * (1f + 0.7f * squash);
        float wWide = 1f - 0.6f * wHead; // 머리는 옆으로 덜 퍼진다
        out[0] = CENTER_X + (x - CENTER_X) * (1f + (stretchX - 1f) * wWide);
        out[1] = FEET_Y - (FEET_Y - y) * stretchY;
    }

    /** (x, y)를 (cx, cy) 둘레로 deg 도 돌린 점을 rotX, rotY 에 넣는다. */
    private void rotate(float x, float y, float cx, float cy, float deg) {
        double a = Math.toRadians(deg);
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        rotX = cx + (x - cx) * cos - (y - cy) * sin;
        rotY = cy + (x - cx) * sin + (y - cy) * cos;
    }

    /** v 가 a 에서 b 로 갈 때 0 에서 1 로 부드럽게 바뀌는 값(a > b 도 된다). */
    private static float smooth(float a, float b, float v) {
        float t = (v - a) / (b - a);
        t = t < 0f ? 0f : (t > 1f ? 1f : t);
        return t * t * (3f - 2f * t);
    }

    // ---------------- 눈 ----------------

    /** 눈을 털색으로 덮어 깜빡이게 한다. 쓰다듬는 동안에는 ^ ^ 웃는 눈. */
    private void drawEyelids(Canvas canvas) {
        float blink = 0f;
        if (blinkStart >= 0f) {
            float t = (time - blinkStart) / 0.16f;
            if (t < 1f) blink = 1f - Math.abs(2f * t - 1f);
            else blinkStart = -1f;
        }
        // 쓰다듬으면 눈꺼풀이 천천히 내려오는 대신 바로 ^ ^ 로 바뀐다(반쯤 감긴 눈은 졸리거나 시큰둥해 보여서)
        boolean happy = pet > 0.25f;
        float close = happy ? 1f : blink;
        if (close < 0.03f) return;

        for (int e = 0; e < 2; e++) {
            deform(EYE[e * 2], EYE[e * 2 + 1], point);
            float ex = point[0], ey = point[1];
            float top = ey - EYE_RY - 5f, bottom = ey + EYE_RY + 5f;

            canvas.save();
            canvas.rotate(tilt, ex, ey);
            canvas.save();
            canvas.clipRect(ex - EYE_RX - 6f, top, ex + EYE_RX + 6f, top + (bottom - top) * Math.min(1f, close * 1.15f));
            oval.set(ex - EYE_RX - 4f, top, ex + EYE_RX + 4f, bottom);
            canvas.drawOval(oval, lidPaint);
            canvas.restore();
            if (close > 0.6f) {
                path.reset();
                if (happy) {
                    path.moveTo(ex - EYE_RX, ey + 8f);
                    path.quadTo(ex, ey - EYE_RY * 0.9f, ex + EYE_RX, ey + 8f);
                } else {
                    path.moveTo(ex - EYE_RX, ey);
                    path.quadTo(ex, ey + EYE_RY * 0.55f, ex + EYE_RX, ey);
                }
                canvas.drawPath(path, linePaint);
            }
            canvas.restore();
        }
    }

    // ---------------- 손가락 ----------------

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float bx = (event.getX() - offsetX) / scale, by = (event.getY() - offsetY) / scale;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touching = true;
                onHead = by < NECK_Y && Math.abs(bx - CENTER_X) < 230f;
                downX = bx;
                downY = by;
                moved = 0f;
                tiltTarget = tilt;
                return true;
            case MotionEvent.ACTION_MOVE:
                moved = Math.max(moved, (float) Math.hypot(bx - downX, by - downY));
                if (onHead && moved > 25f) {
                    petTarget = 1f; // 쓰다듬는 쪽으로 고개를 기댄다
                    tiltTarget = clamp((bx - CENTER_X) / 9f, -15f, 15f);
                } else if (!onHead) {
                    tiltTarget = clamp((bx - CENTER_X) / 15f, -12f, 12f);
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                touching = false;
                petTarget = 0f;
                if (moved < 25f) {
                    if (onHead) { // 머리를 톡: 귀 둘 다 움찔, 살짝 움츠림
                        earSpeed[0] -= 300f;
                        earSpeed[1] += 300f;
                        squashSpeed += 0.9f;
                    } else {      // 몸을 톡: 말랑하게 찌그러졌다 튕긴다
                        squashSpeed += 2.2f;
                    }
                    performClick();
                }
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private static float clamp(float v, float min, float max) {
        return v < min ? min : (v > max ? max : v);
    }
}
