package com.nativecat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/**
 * 진화 연출의 배경. 담당: 팀원 A
 *
 * 냥이 뒤로 금색 빛살이 돌고, 냥이(CatView)는 흰 실루엣으로 옛 모습과 새 모습을 점점 빠르게 오간다.
 * 그러다 화면이 하얗게 번쩍이면 새 모습이 나타나고 반짝이가 터진다.
 * 냥이는 이 뷰 위에 따로 놓인 CatView 이고, play 로 넘겨받아 단계와 실루엣을 바꾼다.
 */
public class EvolveView extends View {

    public interface Listener {
        void onReveal(); // 새 모습이 나타나는 순간
        void onDone();   // 연출이 끝나 버튼을 보여 줄 때
    }

    private static final int GOLD = 0xFFF2C14E, WHITE = 0xFFFFFFFF;

    // 시간표(초): 빛이 모이고 → 실루엣이 오가다가 → 번쩍 → 새 모습과 반짝이
    private static final float FLICKER_START = 0.6f, REVEAL = 2.9f, FLASH_TIME = 0.5f, DONE = 3.6f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Random random = new Random();
    private final int[] here = new int[2], there = new int[2];
    private final float[][] sparks = new float[14][3]; // 반짝이마다 방향(라디안), 빠르기, 크기

    private long startMillis = -1;
    private CatActor cat;
    private int from, to;
    private Listener listener;
    private boolean revealed, done;

    public EvolveView(Context context) {
        super(context);
    }

    public EvolveView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    /** cat 을 from 단계에서 to 단계로 진화시키는 연출을 시작한다(약 3.6초). */
    public void play(CatActor cat, int from, int to, Listener listener) {
        this.cat = cat;
        this.from = from;
        this.to = to;
        this.listener = listener;
        revealed = false;
        done = false;
        for (float[] s : sparks) {
            s[0] = (float) (random.nextFloat() * Math.PI * 2);
            s[1] = 0.6f + random.nextFloat() * 0.6f;
            s[2] = 0.5f + random.nextFloat() * 0.7f;
        }
        cat.setStage(from);
        cat.setSilhouette(0);
        startMillis = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (startMillis < 0 || cat == null) return;
        float t = (SystemClock.uptimeMillis() - startMillis) / 1000f;

        // 냥이 가운데 (이 뷰 기준 좌표)
        ((View) cat).getLocationInWindow(there);
        getLocationInWindow(here);
        float cx = there[0] - here[0] + ((View) cat).getWidth() / 2f;
        float cy = there[1] - here[1] + ((View) cat).getHeight() / 2f;
        float r = ((View) cat).getWidth() / 2f;

        // 냥이: 실루엣으로 옛 모습과 새 모습을 오간다. 바뀌는 간격이 점점 짧아진다.
        if (t < FLICKER_START) {
            cat.setStage(from);
        } else if (t < REVEAL) {
            float k = (t - FLICKER_START) / (REVEAL - FLICKER_START);
            int flips = (int) (k * k * 16);
            cat.setStage(flips % 2 == 0 ? from : to);
            cat.setSilhouette(WHITE);
        } else {
            cat.setStage(to);
            cat.setSilhouette(0);
            if (!revealed) {
                revealed = true;
                if (listener != null) listener.onReveal();
            }
        }

        // 빛살: 냥이 뒤로 열두 갈래가 천천히 돈다. 번쩍이기 직전에 가장 밝다.
        float glow = t < REVEAL ? 0.25f + 0.75f * Math.min(1f, t / REVEAL) : 0.6f;
        drawRays(canvas, cx, cy, Math.max(getWidth(), getHeight()), t * 20f, glow);
        paint.setColor(WHITE);
        paint.setAlpha((int) (70 * glow));
        canvas.drawCircle(cx, cy, r * (0.9f + 0.15f * glow), paint);

        // 반짝이: 새 모습이 나타날 때 사방으로 튀었다가 사라진다
        if (t >= REVEAL && t < REVEAL + 0.9f) drawSparks(canvas, cx, cy, r, (t - REVEAL) / 0.9f);

        // 번쩍: 화면 전체가 하얗게 됐다가 걷힌다
        if (t >= REVEAL && t < REVEAL + FLASH_TIME) {
            paint.setColor(WHITE);
            paint.setAlpha((int) (255 * (1f - (t - REVEAL) / FLASH_TIME)));
            canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
        }

        if (t >= DONE && !done) {
            done = true;
            if (listener != null) post(listener::onDone);
        }
        postInvalidateOnAnimation(); // 버튼을 누를 때까지 빛살은 계속 돈다
    }

    private void drawRays(Canvas c, float cx, float cy, float len, float degrees, float glow) {
        paint.setColor(GOLD);
        paint.setAlpha((int) (90 * glow));
        path.reset();
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(degrees + i * 30);
            double half = Math.toRadians(6);
            path.moveTo(cx, cy);
            path.lineTo(cx + (float) (Math.cos(a - half) * len), cy + (float) (Math.sin(a - half) * len));
            path.lineTo(cx + (float) (Math.cos(a + half) * len), cy + (float) (Math.sin(a + half) * len));
            path.close();
        }
        c.drawPath(path, paint);
    }

    // 네 갈래 반짝이 (k 는 0 ~ 1)
    private void drawSparks(Canvas c, float cx, float cy, float r, float k) {
        paint.setColor(GOLD);
        paint.setAlpha((int) (255 * (1f - k * k)));
        for (float[] s : sparks) {
            float d = r * (0.6f + s[1] * 1.1f * k);
            float x = cx + (float) Math.cos(s[0]) * d, y = cy + (float) Math.sin(s[0]) * d;
            float size = r * 0.09f * s[2] * (1f - 0.5f * k);
            path.reset();
            path.moveTo(x, y - size * 2);
            path.lineTo(x + size * 0.5f, y - size * 0.5f);
            path.lineTo(x + size * 2, y);
            path.lineTo(x + size * 0.5f, y + size * 0.5f);
            path.lineTo(x, y + size * 2);
            path.lineTo(x - size * 0.5f, y + size * 0.5f);
            path.lineTo(x - size * 2, y);
            path.lineTo(x - size * 0.5f, y - size * 0.5f);
            path.close();
            c.drawPath(path, paint);
        }
    }

    /** 연출을 멈춘다(창을 닫을 때). */
    public void stop() {
        startMillis = -1;
        cat = null;
        listener = null;
    }
}
