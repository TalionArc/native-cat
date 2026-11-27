package com.nativecat.backdrop;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Arrays;
import java.util.Random;

/**
 * 냥이 방 배경 "여름 바닷가"(bg_beach). 담당: 팀원 A
 * 위에서부터 하늘(왼쪽 위 해 번짐, 구름 둘), 연한 청록 바다 띠(흰 물결, 오른쪽 요트), 해안선 거품, 노란 모래로 나눈다.
 * 소품은 반원 파라솔(모든 화면), 야자나무(가로 화면 왼쪽), 조개 둘(모래)이고, 냥이 바로 뒤 바다는 물결을 줄여 조용하게 둔다.
 * 위치는 모두 wallBottom(해안선)과 catH 에서 정해서 위아래 여백이 늘어도 같은 그림이 된다.
 * 냥이 방에서 배경 움직임을 켜면 흰 물결, 해안선 거품 줄, 요트, 파라솔, 야자나무는 빼고 그리고 BeachMotion 이 그린다.
 */
public final class BeachBackdrop extends Backdrop {

    private static final int SKY_TOP = 0xFFCBE9F6, SKY_LOW = 0xFFF2FAFB;
    private static final int SEA_FAR = 0xFFA9DDDD, SEA_NEAR = 0xFFBEE6E2;
    private static final int SAND_FAR = 0xFFF4E6BE, SAND_MID = 0xFFEEDBAA, SAND_NEAR = 0xFFEFDDB0;
    private static final int SAND_DARK = 0xFFD9C48C, WET = 0xFFD7BE88, SHADOW = 0xFFCBB57E;
    private static final int MINT = 0xFF9EDFC8, CREAM = 0xFFFFF6E9, POLE = 0xFFDCC5A2;
    private static final int PINK = 0xFFF7C6D0, SHELL_CREAM = 0xFFFFF1DC;
    private static final int LEAF = 0xFFA9D3B0, TRUNK = 0xFFB89A88;
    private static final int SUN = 0xFFFFF6C8;
    static final int WHITE = 0xFFFFFFFF, FOAM = 0xFFFFFEFA;   // 물결과 거품 색(BeachMotion 도 쓴다)

    interface Curve {
        float y(float x);
    }

    @Override
    public int baseColor() {
        return 0xFFDDF0F6;
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    public Motion motion(Stage s) {
        return new BeachMotion(s);
    }

    /**
     * 바다와 해안선 자리: 해안선 곡선, 흰 물결 세 줄과 거품 곡선의 모양과 끊어 그릴 조각.
     * 멈춘 그림(draw)과 움직임 층(BeachMotion)이 같은 자리에 그리도록 여기서 한 번에 정한다.
     * 조각 길이와 틈은 고정 씨앗 난수(7)를 물결 세 줄, 거품 둘째 줄 차례로 쓰고, 이어지는 모래 무늬는 rnd 를 이어 쓴다.
     */
    static final class Sea {
        final float u, w, cH, wb, catX, seaH, horizon, amp, step;
        final boolean calmOn;
        final float[] rowY = new float[3], rowWl = new float[3], rowAmp = new float[3], rowPh = new float[3],
                rowWidth = new float[3];
        final float[][] rowSpans = new float[3][];
        final float[] foamBSpans;
        final Random rnd;

        Sea(Stage s) {
            u = s.u;
            w = s.w;
            cH = s.catH;
            wb = s.wallBottom;
            catX = s.catX;
            calmOn = !s.thumb;
            seaH = cH * (s.thumb ? 0.36f : 0.40f);
            horizon = wb - seaH;
            amp = cH * 0.018f;
            step = Math.max(6f * u, w / 140f);
            rnd = new Random(7);
            float[] depth = {0.24f, 0.54f, 0.82f};
            for (int i = 0; i < 3; i++) {
                float sc = 0.55f + 0.45f * depth[i];
                rowY[i] = horizon + depth[i] * seaH;
                rowWl[i] = cH * 0.24f * sc;
                rowAmp[i] = cH * 0.012f * sc;
                rowPh[i] = i * 1.7f;
                rowWidth[i] = (1.2f + 0.9f * depth[i]) * u;
                rowSpans[i] = spans(-cH * 0.1f, w + cH * 0.1f, cH * 0.5f * sc, cH * 0.30f * sc, rnd);
            }
            foamBSpans = spans(-step, w + step, cH * 0.55f, cH * 0.13f, rnd);
        }

        /** 해안선 곡선(완만하게 출렁인다) */
        float shore(float x) {
            return wb + amp * (0.6f * (float) Math.sin(x / w * 6.2832f * 1.3f + 0.6f)
                    + 0.4f * (float) Math.sin(x / w * 6.2832f * 2.9f + 1.9f));
        }

        /** i 번째 흰 물결 줄 */
        float row(int i, float x) {
            return rowY[i] + rowAmp[i] * (float) Math.sin(6.2832f * x / rowWl[i] + rowPh[i]);
        }

        /** 해안선 바로 위 거품 줄 */
        float foamA(float x) {
            return shore(x) - 1.2f * u + 0.005f * cH * (float) Math.sin(x / (9f * u));
        }

        /** 물 쪽 거품 둘째 줄 */
        float foamB(float x) {
            return shore(x) - 0.07f * cH + 0.006f * cH * (float) Math.sin(x / w * 6.2832f * 3.3f + 2.2f);
        }
    }

    @Override
    public void draw(Canvas c, Stage s) {
        final float u = s.u, w = s.w, h = s.h, cH = s.catH, wb = s.wallBottom;
        final boolean calmOn = !s.thumb;
        final Sea k = new Sea(s);
        final float horizon = k.horizon;
        final float amp = k.amp;
        final float step = k.step;

        // 해안선 곡선(완만하게 출렁인다)
        final Curve shore = k::shore;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 하늘
        p.setShader(new LinearGradient(0, 0, 0, horizon, new int[]{SKY_TOP, mix(SKY_TOP, SKY_LOW, 0.6f), SKY_LOW},
                new float[]{0f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, horizon + 2, p);

        // 해 번짐(왼쪽 위)
        float sx = s.thumb ? w * 0.2f : (s.wide ? w * 0.11f : w * 0.16f);
        float sy = wb - (s.thumb ? 0.85f : (s.wide ? 1.1f : 1.0f)) * cH;
        float glowR = cH * (s.thumb ? 0.55f : 0.42f);
        p.setShader(new RadialGradient(sx, sy, glowR, new int[]{alpha(SUN, 0.78f), alpha(SUN, 0.34f), alpha(SUN, 0f)},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(sx, sy, glowR, p);
        float coreR = cH * (s.thumb ? 0.09f : 0.06f);
        p.setShader(new RadialGradient(sx, sy, coreR, new int[]{alpha(0xFFFFFBE3, 0.9f), alpha(0xFFFFFBE3, 0.7f), alpha(0xFFFFFBE3, 0f)},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(sx, sy, coreR, p);
        p.setShader(null);

        // 구름 둘: 큰 것은 오른쪽 위, 작은 것은 왼쪽
        float cr = cH * (s.thumb ? 0.15f : 0.085f);
        cloud(c, s.thumb ? w * 0.74f : s.catX + 0.51f * cH, wb - (s.thumb ? 0.86f : 0.85f) * cH, cr, 0.82f);
        if (!s.thumb) {
            if (s.wide) cloud(c, s.catX + 0.05f * cH, wb - 1.05f * cH, cr * 0.62f, 0.78f);
            else cloud(c, w * 0.30f, wb - 0.72f * cH, cr * 0.62f, 0.78f);
        }

        // 바다
        float seaBottom = wb + amp + 2 * u;
        p.setShader(new LinearGradient(0, horizon, 0, wb, SEA_FAR, SEA_NEAR, Shader.TileMode.CLAMP));
        c.drawRect(0, horizon, w, seaBottom, p);

        // 수평선 아지랑이(냥이 뒤를 조용하게)
        p.setShader(new RadialGradient(0, 0, 1f, new int[]{alpha(FOAM, 0.55f), alpha(FOAM, 0.26f), alpha(FOAM, 0f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.save();
        c.translate(s.catX, horizon);
        c.scale(cH * (s.thumb ? 0.9f : 0.62f), cH * 0.15f);
        c.drawCircle(0, 0, 1f, p);
        c.restore();
        p.setShader(null);

        // 흰 물결 세 줄(깊을수록 크고 굵다. 냥이 뒤는 비운다). 움직임을 켜면 BeachMotion 이 그린다.
        if (!s.motion) {
            for (int i = 0; i < 3; i++) {
                final int row = i;
                dashes(c, s, x -> k.row(row, x), k.rowSpans[i], true, k.rowWidth[i], WHITE, 0.45f, 0.85f, 0f, calmOn);
            }
        }

        // 요트 삼각 돛(세로 화면만). 움직임을 켜면 BeachMotion 이 물결에 흔들리게 그린다.
        if (!s.wide && !s.thumb && !s.motion) {
            sailBoat(c, s, s.catX + 0.56f * cH, horizon + 0.035f * cH);
        }

        // 모래(해안선 아래)
        Path sand = new Path();
        sand.moveTo(0, shore.y(0));
        for (float x = step; x < w + step; x += step) sand.lineTo(Math.min(x, w), shore.y(Math.min(x, w)));
        sand.lineTo(w, h);
        sand.lineTo(0, h);
        sand.close();
        p.setShader(new LinearGradient(0, wb, 0, h, new int[]{SAND_FAR, SAND_MID, SAND_NEAR},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(sand, p);
        // 왼쪽 위 빛
        p.setShader(new LinearGradient(0, 0, w, 0, alpha(FOAM, 0.22f), alpha(FOAM, 0f), Shader.TileMode.CLAMP));
        c.drawPath(sand, p);

        // 젖은 모래 띠(거품 바로 아래)
        float band = cH * 0.075f;
        Path wet = new Path();
        wet.moveTo(0, shore.y(0));
        for (float x = step; x < w + step; x += step) wet.lineTo(Math.min(x, w), shore.y(Math.min(x, w)));
        for (float x = w + step; x > -step; x -= step) wet.lineTo(Math.max(x - step, 0), shore.y(Math.max(x - step, 0)) + band);
        wet.close();
        p.setShader(new LinearGradient(0, wb - amp, 0, wb + amp + band, alpha(WET, 0.5f), alpha(WET, 0f), Shader.TileMode.CLAMP));
        c.drawPath(wet, p);

        // 해안선 거품(물 쪽으로 옅게 번지는 면)
        final float fh = cH * 0.038f;
        Path foam = new Path();
        foam.moveTo(0, shore.y(0) - fh);
        for (float x = step; x < w + step; x += step) {
            float xx = Math.min(x, w);
            foam.lineTo(xx, shore.y(xx) - fh * (1f + 0.5f * (float) Math.sin(xx / w * 6.2832f * 5f + 1f)));
        }
        for (float x = w + step; x > -step; x -= step) {
            float xx = Math.max(x - step, 0);
            foam.lineTo(xx, shore.y(xx) + 1.5f * u);
        }
        foam.close();
        p.setShader(new LinearGradient(0, wb - amp - fh * 1.6f, 0, wb + amp + 2 * u, alpha(FOAM, 0f), alpha(FOAM, 0.55f), Shader.TileMode.CLAMP));
        c.drawPath(foam, p);
        p.setShader(null);

        // 거품 곡선 두 줄. 움직임을 켜면 BeachMotion 이 밀려왔다 빠지는 물과 함께 그린다.
        if (!s.motion) {
            dashes(c, s, k::foamA, spans(-step, w + step, 14f * u, 0f, null), false, 2.4f * u, FOAM, 0.62f, 0.5f, 0.45f, calmOn);
            dashes(c, s, k::foamB, k.foamBSpans, true, 1.6f * u, FOAM, 0.5f, 0.6f, 0.3f, calmOn);
        }

        Random rnd = k.rnd;
        if (!s.thumb) {
            // 모래 언덕의 부드러운 명암(아래쪽이 비어 보이지 않게)
            float[] dy = {0.6f, 1.05f, 1.55f, 2.05f};
            float[] dx = {0.15f, 0.9f, 0.25f, 0.8f};
            for (int i = 0; i < dy.length; i++) {
                float ey = s.feetY + dy[i] * cH, ex = w * dx[i];
                if (ey > h + cH * 0.3f) continue;
                boolean light = i % 2 == 0;
                int col = light ? FOAM : SAND_DARK;
                p.setShader(new RadialGradient(0, 0, 1f, new int[]{alpha(col, light ? 0.30f : 0.14f), alpha(col, light ? 0.14f : 0.10f), alpha(col, 0f)},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                c.save();
                c.translate(ex, ey);
                c.scale(w * 0.62f, cH * 0.3f);
                c.drawCircle(0, 0, 1f, p);
                c.restore();
            }
            p.setShader(null);
            // 모래 잔물결 무늬(원근에 맞춰 멀수록 짧고 가늘다)
            float[] ts = {0.1f, 0.22f, 0.36f, 0.5f, 0.64f, 0.78f, 0.92f};
            for (int i = 0; i < ts.length; i++) {
                final float ry = s.floorY(ts[i]);
                if (ry > h - 2 * u) continue;
                final float sc = Math.max(0.6f, s.floorScale(ry));
                final float wl = cH * 0.34f * sc, ra = cH * 0.008f * sc, ph = i * 2.3f;
                Curve cv = x -> ry + ra * (float) Math.sin(6.2832f * x / wl + ph);
                boolean nearCat = ry > s.feetY - 0.16f * cH && ry < s.feetY + 0.2f * cH;
                dashes(c, s, cv, spans(-cH * 0.2f, w + cH * 0.2f, cH * 0.55f * sc, cH * 0.34f * sc, rnd), true,
                        1.3f * u * (float) Math.sqrt(sc), SAND_DARK, 0.34f, 0.6f, 0.15f, nearCat);
            }
            // 모래 알갱이(냥이 주변을 피해 가장자리에)
            for (int i = 0; i < 12; i++) {
                float gx = rnd.nextFloat() * w;
                float gy = shore.y(gx) + cH * 0.12f + rnd.nextFloat() * (h - wb - cH * 0.16f);
                if (Math.abs(gx - s.catX) < 0.6f * cH && gy < s.feetY + 0.2f * cH) continue;
                if (s.wide && gx > s.uiX) continue;
                float gr = (1.1f + rnd.nextFloat() * 0.9f) * u;
                p.setColor(alpha(SAND_DARK, 0.35f));
                c.drawCircle(gx, gy, gr, p);
            }
        }

        // 소품: 야자나무(가로 화면), 파라솔, 조개. 움직임을 켜면 야자나무와 파라솔은 BeachMotion 이 물 위에 얹는다(물결이 그 뒤로 지나가게).
        if (s.wide && !s.thumb && !s.motion) {
            palm(c, s, w * 0.126f, wb + 0.02f * cH, cH * 0.46f);
        }
        if (s.thumb) {
            parasol(c, s, w * 0.34f, wb + 0.13f * cH, cH * 0.66f);
        } else if (!s.wide && !s.motion) {
            parasol(c, s, s.catX - 0.40f * cH, wb + 0.07f * cH, cH * 0.28f);
        }
        if (!s.thumb) {
            float r = cH * 0.045f;
            if (s.wide) {
                scallop(c, s, s.catX - 0.22f * cH, s.feetY + 0.27f * cH, r, 18f);
                spiralShell(c, s, s.catX + 0.32f * cH, s.feetY + 0.3f * cH, r * 0.78f);
            } else {
                scallop(c, s, w * 0.17f, s.feetY + 0.12f * cH, r, 18f);
                spiralShell(c, s, w * 0.86f, s.feetY + 0.34f * cH, r * 0.78f);
                if (s.feetY + 1.06f * cH < h - 20 * u) starfish(c, s, w * 0.93f, s.feetY + 1.06f * cH, r * 0.8f, 14f);
            }
            if (s.feetY + 1.55f * cH < h - 20 * u) starfish(c, s, w * 0.2f, s.feetY + 1.55f * cH, r * 1.05f, -18f);
            if (s.feetY + 1.9f * cH < h - 20 * u) scallop(c, s, w * 0.74f, s.feetY + 1.9f * cH, r * 1.1f, -25f);
        }
    }

    // ---------------- 도움 그림 ----------------

    /** x 가 냥이 가운데에서 멀수록 1 에 가까운 값(냥이 뒤 조용한 자리는 floor 까지 줄인다) */
    static float calm(float x, boolean on, float catX, float catH, float core, float floor) {
        if (!on) return 1f;
        float d = Math.abs(x - catX) / (catH * 0.5f);
        float t = Math.max(0f, Math.min(1f, (d - core) / 0.6f));
        t = t * t * (3f - 2f * t);
        return floor + (1f - floor) * t;
    }

    /**
     * x0 에서 x1 까지 끊어 그릴 조각들의 x 범위 {xa, xb, xa, xb, ...}(gap 0 이면 이어진 선).
     * rnd 가 있으면 조각마다 길이와 틈에 난수를 하나씩 쓴다.
     */
    static float[] spans(float x0, float x1, float len, float gap, Random rnd) {
        float[] out = new float[16];
        int n = 0;
        float x = x0;
        while (x < x1) {
            float l = len * (rnd == null ? 1f : 0.7f + 0.6f * rnd.nextFloat());
            float xe = Math.min(x1, x + l);
            if (n + 2 > out.length) out = Arrays.copyOf(out, out.length * 2);
            out[n++] = x;
            out[n++] = xe;
            x = xe + (gap <= 0 ? 0f : gap * (rnd == null ? 1f : 0.6f + 0.8f * rnd.nextFloat()));
        }
        return Arrays.copyOf(out, n);
    }

    /** 곡선을 따라 조각(spans)마다 끊어 그리는 선. round 면 끝이 둥글다. 냥이 가까이는 알파를 줄인다. */
    private static void dashes(Canvas c, Stage s, Curve cv, float[] sp, boolean round,
                               float width, int color, float a, float core, float floor, boolean calmOn) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(round ? Paint.Cap.ROUND : Paint.Cap.BUTT);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(width);
        for (int k = 0; k + 1 < sp.length; k += 2) {
            float x = sp[k], xe = sp[k + 1];
            float f = calm((x + xe) / 2f, calmOn, s.catX, s.catH, core, floor);
            if (f > 0.02f) {
                Path pa = new Path();
                int n = Math.max(2, (int) ((xe - x) / (4f * s.u)));
                for (int i = 0; i <= n; i++) {
                    float xx = x + (xe - x) * i / n;
                    float yy = cv.y(xx);
                    if (i == 0) pa.moveTo(xx, yy);
                    else pa.lineTo(xx, yy);
                }
                p.setColor(alpha(color, a * f));
                c.drawPath(pa, p);
            }
        }
    }

    /** 구름(원 세 개와 둥근 밑판을 한 덩어리로 칠한다) */
    private static void cloud(Canvas c, float cx, float cy, float r, float a) {
        Path pa = new Path();
        pa.addCircle(cx - 1.25f * r, cy + 0.15f * r, 0.85f * r, Path.Direction.CW);
        pa.addCircle(cx - 0.1f * r, cy - 0.35f * r, 1.15f * r, Path.Direction.CW);
        pa.addCircle(cx + 1.2f * r, cy + 0.1f * r, 0.9f * r, Path.Direction.CW);
        pa.addRoundRect(new RectF(cx - 2.1f * r, cy + 0.05f * r, cx + 2.1f * r, cy + 1.0f * r), 0.9f * r, 0.9f * r, Path.Direction.CW);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, cy - 1.5f * r, 0, cy + r,
                new int[]{alpha(WHITE, a), alpha(0xFFEAF5F9, a * 0.5f), alpha(0xFFE3F1F7, 0f)},
                new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(pa, p);
    }

    /** 수평선 위 작은 요트(돛 둘과 배) */
    static void sailBoat(Canvas c, Stage s, float x, float baseY) {
        float cH = s.catH, u = s.u;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setStyle(Paint.Style.STROKE);
        ln.setStrokeWidth(1.1f * u);
        ln.setStrokeJoin(Paint.Join.ROUND);
        ln.setColor(alpha(LINE, 0.34f));
        softShadow(c, x + 0.01f * cH, baseY + 0.02f * cH, 0.1f * cH, Math.max(1.5f * u, 0.02f * cH), alpha(0xFF7FBDBD, 0.25f));
        // 큰 돛
        Path big = new Path();
        big.moveTo(x + 0.008f * cH, baseY - 0.18f * cH);
        big.lineTo(x + 0.008f * cH, baseY - 0.012f * cH);
        big.lineTo(x + 0.09f * cH, baseY - 0.012f * cH);
        big.close();
        p.setShader(new LinearGradient(x, baseY - 0.17f * cH, x + 0.085f * cH, baseY, 0xFFFFFFFF, 0xFFE9D8C4, Shader.TileMode.CLAMP));
        c.drawPath(big, p);
        c.drawPath(big, ln);
        // 작은 돛
        Path small = new Path();
        small.moveTo(x - 0.004f * cH, baseY - 0.13f * cH);
        small.lineTo(x - 0.004f * cH, baseY - 0.014f * cH);
        small.lineTo(x - 0.07f * cH, baseY - 0.014f * cH);
        small.close();
        p.setShader(new LinearGradient(x - 0.05f * cH, baseY - 0.1f * cH, x, baseY, 0xFFF7C2C0, 0xFFEAA6A8, Shader.TileMode.CLAMP));
        c.drawPath(small, p);
        c.drawPath(small, ln);
        // 배
        Path hull = new Path();
        hull.moveTo(x - 0.065f * cH, baseY - 0.008f * cH);
        hull.lineTo(x + 0.085f * cH, baseY - 0.008f * cH);
        hull.lineTo(x + 0.065f * cH, baseY + 0.016f * cH);
        hull.lineTo(x - 0.045f * cH, baseY + 0.016f * cH);
        hull.close();
        p.setShader(null);
        p.setColor(0xFFE3C6AE);
        c.drawPath(hull, p);
        c.drawPath(hull, ln);
    }

    /** 반원 파라솔(민트와 크림 줄무늬). baseY 는 모래에 꽂힌 자리, ht 는 키. */
    static void parasol(Canvas c, Stage s, float cx, float baseY, float ht) {
        float u = s.u;
        float W = ht * 0.92f, hc = ht * 0.36f;
        float lean = ht * 0.05f;
        float topX = cx + lean, topY = baseY - ht * 0.84f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 그림자: 오른쪽 뒤로
        float sr = W * 0.62f;
        softShadow(c, cx + W * 0.58f, baseY - ht * 0.01f, sr, Math.max(2f * u, sr * s.squash(baseY) * 0.9f), alpha(SHADOW, 0.32f));
        // 꽂힌 자리의 모래 둔덕
        softShadow(c, cx, baseY + 0.01f * ht, W * 0.2f, W * 0.05f, alpha(SHADOW, 0.3f));

        // 기둥
        float pw = Math.max(2.4f * u, W * 0.034f);
        Paint pole = new Paint(Paint.ANTI_ALIAS_FLAG);
        pole.setStyle(Paint.Style.STROKE);
        pole.setStrokeCap(Paint.Cap.ROUND);
        pole.setStrokeWidth(pw + 1.8f * u);
        pole.setColor(alpha(LINE, 0.28f));
        c.drawLine(cx, baseY, topX, topY - hc * 0.15f, pole);
        pole.setStrokeWidth(pw);
        pole.setColor(POLE);
        c.drawLine(cx, baseY, topX, topY - hc * 0.15f, pole);

        // 지붕
        c.save();
        c.translate(topX, topY);
        c.rotate(4f);
        RectF oval = new RectF(-W / 2, -hc, W / 2, hc);
        Path dome = new Path();
        dome.arcTo(oval, 180f, 180f, true);
        for (int i = 3; i >= 0; i--) {
            float xm = -W / 2 + W * (i + 0.5f) / 4f;
            float xe = -W / 2 + W * i / 4f;
            dome.quadTo(xm, -hc * 0.26f, xe, 0);
        }
        dome.close();
        p.setColor(0xFFFFEBD2);
        c.drawPath(dome, p);

        c.save();
        c.clipPath(dome);
        for (int i = 0; i < 4; i += 2) {
            float xa = -W / 2 + W * i / 4f, xb = -W / 2 + W * (i + 1) / 4f;
            float ka = i == 0 ? 1.12f : 0.914f;
            Path g = new Path();
            g.moveTo(0, -hc * 1.02f);
            g.quadTo(xa * ka, -hc * 0.914f, xa, 0);
            g.lineTo(xb, 0);
            g.quadTo(xb * 0.914f, -hc * 0.914f, 0, -hc * 1.02f);
            g.close();
            p.setColor(MINT);
            c.drawPath(g, p);
        }
        // 입체: 왼쪽 위는 밝게, 오른쪽 아래는 어둡게
        p.setShader(new LinearGradient(-W * 0.45f, -hc, W * 0.5f, hc * 0.2f,
                new int[]{alpha(FOAM, 0.4f), alpha(FOAM, 0f), alpha(LINE, 0.17f)}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(-W / 2 - 1, -hc - 1, W / 2 + 1, hc + 1, p);
        p.setShader(null);
        c.restore();

        // 살(바큇살) 선과 테두리
        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setStyle(Paint.Style.STROKE);
        ln.setStrokeJoin(Paint.Join.ROUND);
        ln.setStrokeWidth(1.1f * u);
        ln.setColor(alpha(LINE, 0.16f));
        for (int i = 1; i < 4; i++) {
            float xr = -W / 2 + W * i / 4f;
            Path rib = new Path();
            rib.moveTo(0, -hc);
            rib.quadTo(xr * 0.914f, -hc * 0.914f, xr, 0);
            c.drawPath(rib, ln);
        }
        ln.setStrokeWidth(1.4f * u);
        ln.setColor(alpha(LINE, 0.34f));
        c.drawPath(dome, ln);
        // 꼭대기 장식
        p.setColor(POLE);
        c.drawCircle(0, -hc - 0.01f * W, 0.036f * W, p);
        ln.setStrokeWidth(1.1f * u);
        c.drawCircle(0, -hc - 0.01f * W, 0.036f * W, ln);
        c.restore();
    }

    /** 먼 곳 야자나무(줄기 곡선과 부채꼴 잎). 가로 화면 왼쪽 */
    static void palm(Canvas c, Stage s, float px, float py, float H) {
        float u = s.u;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 그림자
        float srx = 0.38f * H;
        softShadow(c, px + 0.3f * H, py + 0.02f * H, srx, Math.max(2f * u, srx * s.squash(py)), alpha(SHADOW, 0.3f));

        // 줄기(아래가 굵고 위로 가늘다)
        float kx = px - 0.07f * H, ky = py - 0.55f * H;
        float tx = px + 0.08f * H, ty = py - H;
        int n = 16;
        float[] lx = new float[n + 1], ly = new float[n + 1], rx = new float[n + 1], ry = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n, m = 1f - t;
            float x = m * m * px + 2 * t * m * kx + t * t * tx;
            float y = m * m * py + 2 * t * m * ky + t * t * ty;
            float dx = 2 * m * (kx - px) + 2 * t * (tx - kx);
            float dy = 2 * m * (ky - py) + 2 * t * (ty - ky);
            float len = (float) Math.sqrt(dx * dx + dy * dy);
            float nx = -dy / len, ny = dx / len;
            float wd = H * (0.034f - 0.014f * t) * 0.5f;
            lx[i] = x + nx * wd;
            ly[i] = y + ny * wd;
            rx[i] = x - nx * wd;
            ry[i] = y - ny * wd;
        }
        Path trunk = new Path();
        trunk.moveTo(lx[0], ly[0]);
        for (int i = 1; i <= n; i++) trunk.lineTo(lx[i], ly[i]);
        for (int i = n; i >= 0; i--) trunk.lineTo(rx[i], ry[i]);
        trunk.close();
        p.setShader(new LinearGradient(px - 0.06f * H, 0, px + 0.1f * H, 0,
                new int[]{shade(TRUNK, 0.22f), TRUNK, shade(TRUNK, -0.16f)}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(trunk, p);
        p.setShader(null);
        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setStyle(Paint.Style.STROKE);
        ln.setStrokeJoin(Paint.Join.ROUND);
        ln.setStrokeWidth(1.1f * u);
        ln.setColor(alpha(LINE, 0.14f));
        for (int i = 2; i < n; i += 2) c.drawLine(lx[i], ly[i], rx[i], ry[i], ln);
        ln.setColor(alpha(LINE, 0.24f));
        ln.setStrokeWidth(1.3f * u);
        c.drawPath(trunk, ln);

        // 잎 여덟 장
        float[] ang = {-172f, -146f, -120f, -94f, -68f, -42f, -16f, 8f};
        float L = 0.34f * H;
        for (int k = 0; k < ang.length; k++) {
            double a = Math.toRadians(ang[k]);
            float dx = (float) Math.cos(a), dy = (float) Math.sin(a);
            float droop = L * 0.4f * Math.abs(dx);
            float ex = tx + L * dx, ey = ty + L * dy + droop;
            float cx0 = tx + 0.55f * L * dx, cy0 = ty + 0.55f * L * dy - 0.2f * L * Math.abs(dx);
            int m = 9;
            float[] ax = new float[m + 1], ay = new float[m + 1], bx = new float[m + 1], by = new float[m + 1];
            for (int i = 0; i <= m; i++) {
                float t = i / (float) m, q = 1f - t;
                float x = q * q * tx + 2 * t * q * cx0 + t * t * ex;
                float y = q * q * ty + 2 * t * q * cy0 + t * t * ey;
                float ddx = 2 * q * (cx0 - tx) + 2 * t * (ex - cx0);
                float ddy = 2 * q * (cy0 - ty) + 2 * t * (ey - cy0);
                float len = Math.max(1e-3f, (float) Math.sqrt(ddx * ddx + ddy * ddy));
                float wd = 0.085f * L * (float) Math.pow(Math.sin(Math.PI * Math.min(1f, t * 0.92f + 0.04f)), 0.8);
                ax[i] = x - ddy / len * wd;
                ay[i] = y + ddx / len * wd;
                bx[i] = x + ddy / len * wd;
                by[i] = y - ddx / len * wd;
            }
            Path leaf = new Path();
            leaf.moveTo(ax[0], ay[0]);
            for (int i = 1; i <= m; i++) leaf.lineTo(ax[i], ay[i]);
            for (int i = m; i >= 0; i--) leaf.lineTo(bx[i], by[i]);
            leaf.close();
            float lit = dx < 0 ? 0.12f : -0.1f;
            p.setShader(new LinearGradient(tx, ty - L * 0.3f, ex, ey, shade(LEAF, lit + 0.1f), shade(LEAF, lit - 0.14f), Shader.TileMode.CLAMP));
            c.drawPath(leaf, p);
            p.setShader(null);
            Path rib = new Path();
            rib.moveTo(tx, ty);
            rib.quadTo(cx0, cy0, ex, ey);
            ln.setStrokeWidth(1f * u);
            ln.setColor(alpha(LINE, 0.18f));
            c.drawPath(rib, ln);
            ln.setStrokeWidth(1.1f * u);
            ln.setColor(alpha(LINE, 0.2f));
            c.drawPath(leaf, ln);
        }
        // 코코넛
        p.setColor(0xFF9C8068);
        c.drawCircle(tx - 0.03f * H, ty + 0.045f * H, 0.036f * H, p);
        c.drawCircle(tx + 0.028f * H, ty + 0.055f * H, 0.032f * H, p);
        ln.setColor(alpha(LINE, 0.25f));
        ln.setStrokeWidth(1f * u);
        c.drawCircle(tx - 0.03f * H, ty + 0.045f * H, 0.036f * H, ln);
        c.drawCircle(tx + 0.028f * H, ty + 0.055f * H, 0.032f * H, ln);
    }

    /** 분홍 가리비 조개 */
    private static void scallop(Canvas c, Stage s, float cx, float cy, float r, float rot) {
        float u = s.u;
        softShadow(c, cx + r * 0.55f, cy + r * 0.12f, r * 1.05f, Math.max(u, r * 0.36f), alpha(SHADOW, 0.32f));
        c.save();
        c.translate(cx, cy + r * 0.5f);
        c.rotate(rot);
        Path sh = new Path();
        sh.moveTo(0, 0);
        sh.lineTo((float) Math.cos(Math.toRadians(-145)) * r, (float) Math.sin(Math.toRadians(-145)) * r);
        for (int i = 0; i < 5; i++) {
            double a1 = Math.toRadians(-145 + 22 * (i + 1)), am = Math.toRadians(-145 + 22 * (i + 1) - 11);
            sh.quadTo((float) Math.cos(am) * r * 1.2f, (float) Math.sin(am) * r * 1.2f,
                    (float) Math.cos(a1) * r, (float) Math.sin(a1) * r);
        }
        sh.close();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(-0.25f * r, -0.7f * r, r * 1.4f, 0xFFFDE2E7, 0xFFF1AEBE, Shader.TileMode.CLAMP));
        c.drawPath(sh, p);
        p.setShader(null);
        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setStyle(Paint.Style.STROKE);
        ln.setStrokeJoin(Paint.Join.ROUND);
        ln.setStrokeWidth(1f * u);
        ln.setColor(alpha(LINE, 0.16f));
        for (int i = 0; i <= 5; i++) {
            double a = Math.toRadians(-145 + 22 * i);
            c.drawLine(0, 0, (float) Math.cos(a) * r * 0.97f, (float) Math.sin(a) * r * 0.97f, ln);
        }
        ln.setStrokeWidth(1.3f * u);
        ln.setColor(alpha(LINE, 0.3f));
        c.drawPath(sh, ln);
        p.setColor(0xFFE8A0B0);
        c.drawOval(new RectF(-0.17f * r, -0.1f * r, 0.17f * r, 0.16f * r), p);
        c.restore();
    }

    /** 불가사리(연한 산호색 별 모양) */
    private static void starfish(Canvas c, Stage s, float cx, float cy, float r, float rot) {
        float u = s.u;
        softShadow(c, cx + r * 0.5f, cy + r * 0.3f, r * 1.2f, Math.max(u, r * 0.4f), alpha(SHADOW, 0.3f));
        Path st = new Path();
        for (int i = 0; i < 10; i++) {
            double a = Math.toRadians(rot - 90 + 36 * i);
            float rr = (i % 2 == 0) ? r : r * 0.46f;
            float x = cx + (float) Math.cos(a) * rr, y = cy + (float) Math.sin(a) * rr * 0.8f;
            if (i == 0) st.moveTo(x, y);
            else st.lineTo(x, y);
        }
        st.close();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(cx - 0.3f * r, cy - 0.4f * r, r * 1.4f, 0xFFFBCDB8, 0xFFEFA48E, Shader.TileMode.CLAMP));
        p.setStrokeJoin(Paint.Join.ROUND);
        c.drawPath(st, p);
        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setStyle(Paint.Style.STROKE);
        ln.setStrokeJoin(Paint.Join.ROUND);
        ln.setStrokeWidth(1.3f * u);
        ln.setColor(alpha(LINE, 0.28f));
        c.drawPath(st, ln);
        p.setShader(null);
        p.setColor(alpha(0xFFE08A78, 0.8f));
        for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(rot - 90 + 72 * i);
            c.drawCircle(cx + (float) Math.cos(a) * r * 0.5f, cy + (float) Math.sin(a) * r * 0.4f, 0.06f * r, p);
        }
    }

    /** 크림색 소라 조개 */
    private static void spiralShell(Canvas c, Stage s, float cx, float cy, float r) {
        float u = s.u;
        softShadow(c, cx + r * 0.6f, cy + r * 0.55f, r * 1.3f, Math.max(u, r * 0.38f), alpha(SHADOW, 0.32f));
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(cx - 0.35f * r, cy - 0.4f * r, r * 1.6f, 0xFFFFF9EE, 0xFFEBD2B2, Shader.TileMode.CLAMP));
        c.drawOval(new RectF(cx - 1.2f * r, cy - 0.85f * r, cx + 1.2f * r, cy + 0.85f * r), p);
        p.setShader(null);
        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setStyle(Paint.Style.STROKE);
        ln.setStrokeCap(Paint.Cap.ROUND);
        ln.setStrokeWidth(1.2f * u);
        ln.setColor(alpha(LINE, 0.22f));
        c.drawArc(new RectF(cx - 0.75f * r, cy - 0.55f * r, cx + 0.75f * r, cy + 0.55f * r), 200f, 250f, false, ln);
        c.drawArc(new RectF(cx - 0.45f * r, cy - 0.33f * r, cx + 0.45f * r, cy + 0.33f * r), 220f, 250f, false, ln);
        c.drawArc(new RectF(cx - 0.18f * r, cy - 0.13f * r, cx + 0.18f * r, cy + 0.13f * r), 240f, 250f, false, ln);
        ln.setStrokeWidth(1.3f * u);
        ln.setColor(alpha(LINE, 0.28f));
        c.drawOval(new RectF(cx - 1.2f * r, cy - 0.85f * r, cx + 1.2f * r, cy + 0.85f * r), ln);
    }
}
