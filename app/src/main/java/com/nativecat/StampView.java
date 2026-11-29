package com.nativecat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.View;

import java.util.Random;

/**
 * 젤리 도장. 담당: 팀원 A (C 제안 ①)
 *
 * 냥이 앞발이 화면 아래에서 쑥 올라와 꾹꾹 두 번 누르고 내려가면, 그 자리에 분홍 젤리 발자국이 남고 "뽕" 하고 반짝인다.
 * "뽕"이 퍼질 때 onBurst 를 불러 효과음을 낸다(QuizActivity 가 Sfx 로 튼다).
 * 앞발은 CatView 의 drawPaw 를 발바닥 쪽에서 본 모양(크림색 바탕에 분홍 젤리)을 크게 그린 것이다.
 * 좌표는 앞발 가운데를 (0, 0)으로 둔 앞발 단위(가로 8.8)다. 발자국 모양(drawPrint)은 출석 도장판도 같이 쓴다.
 */
public class StampView extends View {

    // 색 (CatView 와 같다)
    private static final int LINE = 0xFF4A3B32, PAD = 0xFFFFF1E2, GOLD = 0xFFF2C14E;
    static final int PINK = 0xFFF7A8A0; // 젤리(출석 도장판도 쓴다)

    // 시간표(초): 올라오기 → 꾹 → 꾹 → 내려가기. 내려가는 동안 발자국 둘레가 "뽕" 하고 반짝인다.
    private static final float RISE_END = 0.45f;
    private static final float PRESS_TIME = 0.2f;                     // 한 번 누르는 시간
    private static final float PRESS_END = RISE_END + 2 * PRESS_TIME;
    private static final float LEAVE_END = PRESS_END + 0.4f;
    private static final float BURST_START = PRESS_END + 0.1f, BURST_TIME = 0.4f;
    private static final float DONE = BURST_START + BURST_TIME;      // 약 1.35초

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final Random random = new Random();

    private long startMillis = -1;
    private float angle;      // 도장은 살짝 비뚤게 찍힌다 (도)
    private int presses;      // 지금까지 손에 진동을 준 누르기 횟수
    private boolean burst;    // 이번 도장에서 onBurst 를 불렀는지
    private Runnable onStamped;
    private Runnable onBurst; // "뽕"이 퍼지기 시작할 때 한 번(효과음)

    public StampView(Context context) {
        super(context);
        init();
    }

    public StampView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
    }

    /** 도장을 찍는다(약 1.4초). 다 찍으면 onStamped 를 부른다. */
    public void stamp(Runnable onStamped) {
        this.onStamped = onStamped;
        startMillis = SystemClock.uptimeMillis();
        angle = random.nextFloat() * 24f - 12f;
        presses = 0;
        burst = false;
        invalidate();
    }

    /** 애니메이션 없이 다 찍힌 자국만 보여 준다(화면을 돌려 결과 화면을 다시 띄울 때). 소리와 진동도 없다. */
    public void showStamped() {
        onStamped = null;
        startMillis = SystemClock.uptimeMillis() - (long) (DONE * 1000) - 1;
        angle = random.nextFloat() * 24f - 12f;
        presses = 2;
        burst = true;
        invalidate();
    }

    /** "뽕"이 퍼지기 시작할 때 부를 일(효과음). */
    public void setOnBurst(Runnable onBurst) {
        this.onBurst = onBurst;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (startMillis < 0) return;
        float t = (SystemClock.uptimeMillis() - startMillis) / 1000f;

        // 앞발 가로(8.8)가 화면 짧은 쪽의 절반쯤 되게 키운다
        float unit = Math.min(getWidth(), getHeight()) * 0.48f / 8.8f;
        float cx = getWidth() / 2f, cy = getHeight() * 0.42f;
        float below = getHeight() + 5f * unit; // 화면 아래 밖

        // 찍힌 발자국과 "뽕"
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(angle);
        canvas.scale(unit, unit);
        if (t >= PRESS_END) drawJellies(canvas);
        if (t >= BURST_START && t < DONE) drawBurst(canvas, (t - BURST_START) / BURST_TIME);
        canvas.restore();

        // 앞발
        if (t < LEAVE_END) {
            float y = cy, squash = 0f;
            if (t < RISE_END) {
                float k = t / RISE_END;
                y = below + (cy - below) * (1f - (1f - k) * (1f - k)); // 빠르게 올라와 끝에서 천천히 선다
            } else if (t < PRESS_END) {
                int press = (int) ((t - RISE_END) / PRESS_TIME);
                float k = (t - RISE_END - press * PRESS_TIME) / PRESS_TIME;
                squash = (float) Math.sin(k * Math.PI);
                if (presses <= press && k > 0.5f) { // 꾹 누를 때마다 손에 톡
                    presses = press + 1;
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                }
            } else {
                float k = (t - PRESS_END) / (LEAVE_END - PRESS_END);
                y = cy + (below - cy) * k * k; // 천천히 떼었다가 빠르게 내려간다
            }
            canvas.save();
            canvas.translate(cx, y);
            canvas.rotate(angle);
            canvas.scale(unit * (1f + 0.10f * squash), unit * (1f + 0.05f * squash)); // 누르면 유리에 눌려 퍼진다
            drawPaw(canvas);
            canvas.restore();
        }

        if (!burst && t >= BURST_START) { // 화면이 몇 장 건너뛰어도 한 번만
            burst = true;
            if (onBurst != null) post(onBurst);
        }
        if (t < DONE) {
            postInvalidateOnAnimation();
        } else if (onStamped != null) {
            Runnable done = onStamped;
            onStamped = null;
            post(done);
        }
    }

    // 발바닥 쪽에서 본 앞발: 크림색 바탕에 분홍 젤리
    private void drawPaw(Canvas c) {
        fillOval(c, 0f, 0f, 4.4f, 3.8f, PAD);
        drawJellies(c);
        oval.set(-4.4f, -3.8f, 4.4f, 3.8f);
        strokePaint.setColor(LINE);
        strokePaint.setStrokeWidth(0.22f);
        c.drawOval(oval, strokePaint);
    }

    // 큰 젤리 하나와 발가락 젤리 넷. 도장 자국도 이 모양이다.
    private void drawJellies(Canvas c) {
        drawPrint(c, fillPaint, oval, PINK);
    }

    /**
     * 젤리 발자국(큰 젤리 하나와 발가락 젤리 넷)을 color 로 칠한다. 가운데가 (0, 0)이고
     * 앞발 단위로 가로 -3~3, 세로 -3~2.45 안에 든다. 출석 도장판(StampBoardView)도 이 모양으로 찍는다.
     */
    static void drawPrint(Canvas c, Paint fill, RectF oval, int color) {
        fill.setColor(color);
        printOval(c, fill, oval, 0f, 1f, 1.9f, 1.45f);
        printOval(c, fill, oval, -2.2f, -1f, 0.8f, 0.8f);
        printOval(c, fill, oval, -0.8f, -2.2f, 0.8f, 0.8f);
        printOval(c, fill, oval, 0.8f, -2.2f, 0.8f, 0.8f);
        printOval(c, fill, oval, 2.2f, -1f, 0.8f, 0.8f);
    }

    private static void printOval(Canvas c, Paint fill, RectF oval, float cx, float cy, float rx, float ry) {
        oval.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(oval, fill);
    }

    // "뽕": 발자국 둘레로 금색 빛줄기 여덟 개가 퍼지며 사라진다 (k 는 0 ~ 1)
    private void drawBurst(Canvas c, float k) {
        strokePaint.setColor(GOLD);
        strokePaint.setAlpha((int) (255 * (1f - k * k)));
        strokePaint.setStrokeWidth(0.45f);
        float r1 = 5f + 1.5f * k, r2 = r1 + 0.3f + 1.3f * (1f - k);
        for (int i = 0; i < 8; i++) {
            float cos = (float) Math.cos(i * Math.PI / 4), sin = (float) Math.sin(i * Math.PI / 4);
            c.drawLine(r1 * cos, r1 * sin, r2 * cos, r2 * sin, strokePaint);
        }
    }

    private void fillOval(Canvas c, float cx, float cy, float rx, float ry, int color) {
        oval.set(cx - rx, cy - ry, cx + rx, cy + ry);
        fillPaint.setColor(color);
        c.drawOval(oval, fillPaint);
    }
}
