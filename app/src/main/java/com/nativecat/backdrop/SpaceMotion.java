package com.nativecat.backdrop;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * "별빛 우주"의 반짝이는 별(움직임 층). 담당: 팀원 A
 * 별 점 절반쯤이 저마다 다른 빠르기로 밝아졌다 어두워지고, 가장 밝을 때 작은 네 갈래 빛이 잠깐 돋는다.
 * 네 갈래 반짝임은 천천히 커졌다 작아지고, 10초 안팎에 한 번 별똥별이 하늘 위쪽을 가로지른다.
 * 자리는 SpaceBackdrop.Sky 와 같다(멈춘 그림은 여기서 그리는 것을 빼고 그린다).
 */
final class SpaceMotion extends Motion {

    private static final double SHOOT_EVERY = 9.0, SHOOT_TIME = 0.8;   // 별똥별 한 칸 길이와 지나가는 시간(초)

    private final SpaceBackdrop.Sky sky;
    private final float u, w, wb, uiX;
    private final boolean wide;
    private final int[] tw;                  // 반짝이는 별 점 번호
    private final float[] twW, twPh;         // 별 점마다 반짝이는 빠르기와 시작 위상
    private final float[] spW, spPh;         // 네 갈래 반짝임마다
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);    // 반지름 1인 빛무리(그릴 때 늘린다)
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint streak = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path spark = new Path();   // 반지름 1인 네 갈래 별
    private final LinearGradient streakShader;
    private final Matrix matrix = new Matrix();

    SpaceMotion(Stage s) {
        sky = new SpaceBackdrop.Sky(s);
        u = s.u;
        w = s.w;
        wb = s.wallBottom;
        uiX = s.uiX;
        wide = s.wide;
        int count = 0;
        for (int i = 0; i < sky.n; i++) if (sky.twinkle[i]) count++;
        tw = new int[count];
        twW = new float[count];
        twPh = new float[count];
        for (int i = 0, j = 0; i < sky.n; i++) {
            if (!sky.twinkle[i]) continue;
            tw[j] = i;
            twW[j] = (float) (2 * Math.PI / (1.8f + 2.2f * rand(i, 11)));
            twPh[j] = (float) (2 * Math.PI * rand(i, 12));
            j++;
        }
        int ns = sky.sparkles.length;
        spW = new float[ns];
        spPh = new float[ns];
        for (int i = 0; i < ns; i++) {
            spW[i] = (float) (2 * Math.PI / (2.6f + 1.4f * rand(i, 21)));
            spPh[i] = (float) (2 * Math.PI * rand(i, 22));
        }
        glow.setShader(new RadialGradient(0, 0, 1f,
                new int[]{SpaceBackdrop.CREAM, Backdrop.alpha(SpaceBackdrop.CREAM, 0f)}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        line.setStyle(Paint.Style.STROKE);
        streak.setStyle(Paint.Style.STROKE);
        streak.setStrokeCap(Paint.Cap.ROUND);
        streak.setStrokeWidth(2.4f * u);
        streakShader = new LinearGradient(0, 0, 1f, 0, Backdrop.alpha(SpaceBackdrop.CREAM, 0f), SpaceBackdrop.CREAM,
                Shader.TileMode.CLAMP);
        streak.setShader(streakShader);
        float k = 0.14f;   // SpaceBackdrop.sparkle 과 같은 모양
        spark.moveTo(0, -1f);
        spark.quadTo(k, -k, 1f, 0);
        spark.quadTo(k, k, 0, 1f);
        spark.quadTo(-k, k, -1f, 0);
        spark.quadTo(-k, -k, 0, -1f);
        spark.close();
    }

    @Override
    public void draw(Canvas c, double t, float fade) {
        drawStars(c, t, fade);
        drawSparkles(c, t, fade);
        drawShootingStar(c, t, fade);
    }

    private void drawStars(Canvas c, double t, float fade) {
        for (int j = 0; j < tw.length; j++) {
            int i = tw[j];
            float x = sky.starX[i], y = sky.starY[i], r0 = sky.starR[i], a0 = sky.starA[i];
            float k = 0.5f + 0.5f * (float) Math.sin(twW[j] * t + twPh[j]);
            float b = 0.30f + 0.70f * k;              // 밝기(가장 밝을 때 멈춘 그림의 별과 같다)
            float rr = r0 * (0.85f + 0.25f * k);
            dot.setColor(Backdrop.alpha(SpaceBackdrop.CREAM, a0 * b * fade));
            c.drawCircle(x, y, rr, dot);
            if (r0 > 2.0f * u) {   // 큰 별의 빛무리(멈춘 그림처럼 알파 0.35a 에 a 가 한 번 더 곱해진다)
                glow.setAlpha(Math.round(255 * 0.35f * a0 * a0 * b * fade));
                c.save();
                c.translate(x, y);
                c.scale(rr * 3.2f, rr * 3.2f);
                c.drawCircle(0, 0, 1f, glow);
                c.restore();
            }
            if (k > 0.82f && r0 > 1.6f * u) {   // 가장 밝을 때 잠깐 돋는 네 갈래 빛
                float g = r0 * 3.0f * (k - 0.82f) / 0.18f;
                fill.setColor(Backdrop.alpha(SpaceBackdrop.CREAM, 0.9f * a0 * fade));
                c.save();
                c.translate(x, y);
                c.scale(g, g);
                c.drawPath(spark, fill);
                c.restore();
            }
        }
    }

    private void drawSparkles(Canvas c, double t, float fade) {
        for (int i = 0; i < sky.sparkles.length; i++) {
            float[] q = sky.sparkles[i];
            double ph = spW[i] * t + spPh[i];
            float k = 0.5f + 0.5f * (float) Math.sin(ph);
            float r = q[2] * (0.78f + 0.30f * k);
            float a = q[3] * (0.55f + 0.45f * k) * fade;
            c.save();
            c.translate(q[0], q[1]);
            c.rotate(5f * (float) Math.sin(ph * 0.5 + 0.7));
            c.scale(r, r);
            glow.setAlpha(Math.round(255 * 0.40f * a));
            c.save();
            c.scale(1.9f, 1.9f);
            c.drawCircle(0, 0, 1f, glow);
            c.restore();
            fill.setColor(Backdrop.alpha(SpaceBackdrop.CREAM, 0.95f * a));
            c.drawPath(spark, fill);
            line.setStrokeWidth(Math.max(1f, r * 0.08f) / r);
            line.setColor(Backdrop.alpha(Backdrop.LINE, 0.12f * a));
            c.drawPath(spark, line);
            c.restore();
        }
    }

    private void drawShootingStar(Canvas c, double t, float fade) {
        long n = (long) Math.floor(t / SHOOT_EVERY);
        int id = (int) n;
        if (rand(id, 1) > 0.8f) return;   // 다섯 칸에 한 칸쯤은 쉬어 간격이 들쭉날쭉하다
        double local = t - n * SHOOT_EVERY - rand(id, 2) * (SHOOT_EVERY - SHOOT_TIME);
        if (local < 0 || local >= SHOOT_TIME) return;
        float p = (float) (local / SHOOT_TIME);
        // 오른쪽 위에서 왼쪽 아래로 비스듬히. 세로 화면은 고리 행성 위쪽, 가로 화면은 냥이가 있는 왼쪽 반의 위쪽
        float sx, sy, dist;
        if (wide) {
            sx = uiX * (0.60f + 0.25f * rand(id, 3));
            sy = wb * (0.08f + 0.10f * rand(id, 4));
            dist = uiX * (0.30f + 0.08f * rand(id, 5));
        } else {
            sx = w * (0.88f + 0.12f * rand(id, 3));
            sy = wb * (0.30f + 0.06f * rand(id, 4));
            dist = w * (0.22f + 0.06f * rand(id, 5));
        }
        float deg = 158f + 8f * rand(id, 6);
        float dx = (float) Math.cos(Math.toRadians(deg)), dy = (float) Math.sin(Math.toRadians(deg));
        float hx = sx + dx * dist * p, hy = sy + dy * dist * p;
        float tail = dist * 0.5f * Math.min(1f, p / 0.3f);
        float tx = hx - dx * tail, ty = hy - dy * tail;
        float env = (float) Math.pow(Math.sin(Math.PI * p), 0.7);   // 나타났다 사라짐
        if (tail > 0.5f) {
            matrix.setScale(tail, tail);
            matrix.postRotate(deg);
            matrix.postTranslate(tx, ty);
            streakShader.setLocalMatrix(matrix);
            streak.setAlpha(Math.round(255 * 0.85f * env * fade));
            c.drawLine(tx, ty, hx, hy, streak);
        }
        glow.setAlpha(Math.round(255 * 0.75f * env * fade));
        c.save();
        c.translate(hx, hy);
        c.scale(7 * u, 7 * u);
        c.drawCircle(0, 0, 1f, glow);
        c.restore();
    }
}
