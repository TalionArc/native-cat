package com.nativecat.backdrop;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.Random;

/**
 * 냥이 방 배경 "눈 오는 겨울"(bg_snow). 담당: 팀원 A
 * 위가 진한 맑은 하늘색에서 지평선 쪽으로 밝아지는 하늘, 라벤더빛 먼 언덕과 연한 가까운 언덕(윗선이 밝게 빛남), 밝은 눈밭으로 나눈다.
 * 오른쪽 언덕 위에 노란 창이 켜진 오두막과 눈 덮인 침엽수, 왼쪽 가장자리에 액자 같은 큰 침엽수를 두고 눈송이를 세 크기로 흩뿌린다.
 * 냥이 바로 뒤는 언덕을 낮춰 조용하게 두고, 위치는 모두 wallBottom 과 catH 에서 정한다.
 * 냥이 방에서 배경 움직임을 켜면 눈송이는 빼고 그리고, 내리는 눈은 SnowMotion 이 그린다.
 */
public final class SnowBackdrop extends Backdrop {

    private static final int SKY_TOP = 0xFFAFC8E6, SKY_MID = 0xFFCBDCF0, SKY_LOW = 0xFFE6EEF8,
            AURORA = 0xFF9EDFC8,
            HILL_FAR_TOP = 0xFFA6B5DB, HILL_FAR_BOT = 0xFFBAC7E5,
            HILL_NEAR_TOP = 0xFFC9D5EC, HILL_NEAR_BOT = 0xFFD5E0F2,
            RIM = 0xFFF6F9FF,
            SNOW_TOP = 0xFFF1F6FC, SNOW_MID = 0xFFF5F9FD, SNOW_FRONT = 0xFFE2EBF6,
            SNOW_SHADOW = 0xFFB3C6E3, CAP = 0xFFF6FAFE,
            PINE = 0xFF7FA3B3, TRUNK = 0xFF8E7F7B, FOG = 0xFFDCE6F3,
            WALL_LIT = 0xFFDAB9A3, WALL_SHD = 0xFFB4927E, DOOR = 0xFF9A7563, ROOF_UNDER = 0xFF8F7466,
            ROOF_SNOW = 0xFFFBFDFF, ROOF_SH = 0xFFD3DFF0,
            WINDOW = 0xFFFFC95E, WINDOW_HI = 0xFFFFE29B, WINDOW_LO = 0xFFFFB444;
    // 눈송이 그늘과 흰색은 내리는 눈(SnowMotion)도 쓴다
    static final int FLAKE_SH = 0xFF8FA9CF, WHITE = 0xFFFFFFFF;

    @Override
    public int baseColor() {
        return 0xFFCFDFF0;
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    public Motion motion(Stage s) {
        return new SnowMotion(s);
    }

    // ---------------- 능선 ----------------

    /** 보이는 폭(가로 화면은 글과 버튼이 덮기 전까지) */
    private static float vw(Stage s) {
        return s.wide ? s.uiX : s.w;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** 냥이 바로 뒤에서 언덕을 낮추는 배율(상점 칸은 냥이가 없으니 그대로) */
    private static float damp(Stage s, float x) {
        if (s.thumb) return 1f;
        float dx = (x - s.catX) / (0.42f * s.catH);
        return 1f - 0.40f * (float) Math.exp(-dx * dx);
    }

    /** 오른쪽(상점 칸은 왼쪽)에 솟는 큰 언덕의 높이. 오두막이 이 위에 앉는다. */
    private static float moundX(Stage s) {
        if (s.thumb) return 0.34f * s.w;
        return (s.wide ? 0.85f : 0.86f) * vw(s);
    }

    private static float mound(Stage s, float x) {
        float cx = moundX(s), sw, hh;
        if (s.thumb) {
            sw = 0.28f * s.w;
            hh = 0.27f * s.w;
        } else {
            float vw = vw(s);
            sw = (s.wide ? 0.24f : 0.21f) * vw;
            hh = (s.wide ? 0.38f : 0.44f) * s.catH;
        }
        // 꼭대기가 넓고 평평하게(오두막이 앉는다), 옆구리는 가파르게
        float d = Math.abs(x - cx) / sw;
        return hh * (float) Math.exp(-Math.pow(d, 3.2));
    }

    /** 먼 언덕 능선 y */
    private static float ridgeFar(Stage s, float x) {
        float t = x / s.w;
        float v = clamp(0.62f + 0.28f * (float) Math.sin(t * 5.2f + 0.8f) + 0.10f * (float) Math.sin(t * 11.0f + 2.1f), 0.40f, 1f);
        float amp = s.thumb ? 0.06f * s.w : 0.15f * s.catH;
        return s.wallBottom - amp * v * damp(s, x) - mound(s, x);
    }

    /** 가까운 언덕 능선 y. 먼 언덕보다 늘 조금 아래에 있고, 지평선(wallBottom)을 넘지 않는다. */
    private static float ridgeNear(Stage s, float x) {
        float t = x / s.w;
        float v = clamp(0.62f + 0.30f * (float) Math.sin(t * 4.1f + 3.6f) + 0.12f * (float) Math.sin(t * 9.3f + 0.4f), 0.30f, 1f);
        float amp = s.thumb ? 0.035f * s.w : 0.05f * s.catH;
        float gap = s.thumb ? 0.03f * s.w : 0.05f * s.catH;
        float raw = s.wallBottom - amp * v * damp(s, x) - 0.40f * mound(s, x);
        return Math.min(Math.max(raw, ridgeFar(s, x) + gap), s.wallBottom);
    }

    private static Path hillPath(Stage s, boolean near) {
        Path path = new Path();
        float step = s.w / 72f;
        path.moveTo(0, s.wallBottom + 2);
        for (float x = 0; x < s.w + step; x += step) {
            float xx = Math.min(x, s.w);
            path.lineTo(xx, near ? ridgeNear(s, xx) : ridgeFar(s, xx));
        }
        path.lineTo(s.w, s.wallBottom + 2);
        path.close();
        return path;
    }

    private static Path crestPath(Stage s, boolean near) {
        Path path = new Path();
        float step = s.w / 72f;
        for (float x = 0; x < s.w + step; x += step) {
            float xx = Math.min(x, s.w);
            float y = near ? ridgeNear(s, xx) : ridgeFar(s, xx);
            if (x == 0) path.moveTo(xx, y);
            else path.lineTo(xx, y);
        }
        return path;
    }

    // ---------------- 그리기 ----------------

    @Override
    public void draw(Canvas c, Stage s) {
        final float w = s.w, h = s.h, u = s.u, wb = s.wallBottom, cH = s.catH;
        final boolean th = s.thumb;
        final float vw = vw(s);
        final float lw = th ? Math.max(0.9f, w * 0.0055f) : 1.1f * u;   // 가는 윤곽선 굵기
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 하늘: 위는 진한 맑은 하늘색, 지평선 쪽은 밝게
        float skyTop = th ? 0f : wb - (s.wide ? 1.38f : 1.62f) * cH;
        p.setShader(new LinearGradient(0, skyTop, 0, wb, new int[]{SKY_TOP, SKY_MID, SKY_LOW},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, wb + 2, p);
        // 왼쪽 위 빛
        float gx = w * 0.08f, gy = skyTop + (wb - skyTop) * 0.05f;
        p.setShader(new RadialGradient(gx, gy, Math.max(w, wb) * 0.8f,
                new int[]{alpha(WHITE, 0.34f), alpha(WHITE, 0.10f), alpha(WHITE, 0f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, wb + 2, p);
        p.setShader(null);

        drawAurora(c, s);

        // 먼 언덕(라벤더빛 푸른색, 윗선이 밝게 빛난다)
        float farTop = th ? wb - 0.42f * w : wb - 0.80f * cH;
        p.setShader(new LinearGradient(0, farTop, 0, wb, HILL_FAR_TOP, HILL_FAR_BOT, Shader.TileMode.CLAMP));
        c.drawPath(hillPath(s, false), p);
        p.setShader(null);
        rim(c, crestPath(s, false), lw, 0.80f);

        // 먼 풍경: 오른쪽 언덕 위 침엽수와 오두막
        final float k = th ? w * 0.0076f : (s.wide ? 1.5f : 1.75f) * u;
        final float cabX = moundX(s);
        final float cabBase = ridgeFar(s, cabX) + (th ? 0.016f * w : 5f * u);
        if (th) {
            float x0 = w * 0.08f;
            pine(c, x0, ridgeFar(s, x0) + 0.01f * w, 0.20f * w, 0.085f * w, 0.30f, lw);
        } else {
            if (!s.wide) {
                float x2 = 0.745f * vw;
                pine(c, x2, ridgeFar(s, x2) + 4 * u, 0.20f * cH, 0.085f * cH, 0.20f, lw);
            } else {
                float x2 = 0.30f * vw;
                pine(c, x2, ridgeFar(s, x2) + 4 * u, 0.26f * cH, 0.105f * cH, 0.30f, lw);
            }
            float x1 = (s.wide ? 0.97f : 1.01f) * vw;
            pine(c, x1, ridgeFar(s, x1) + 4 * u, (s.wide ? 0.38f : 0.42f) * cH, (s.wide ? 0.17f : 0.20f) * cH, 0.10f, lw);
        }
        cabin(c, cabX, cabBase, k, lw);

        // 가까운 언덕
        p.setShader(new LinearGradient(0, wb - (th ? 0.25f * w : 0.50f * cH), 0, wb, HILL_NEAR_TOP, HILL_NEAR_BOT, Shader.TileMode.CLAMP));
        c.drawPath(hillPath(s, true), p);
        p.setShader(null);
        rim(c, crestPath(s, true), lw, 0.95f);

        // 눈밭: 지평선 바로 아래가 가장 밝고 앞으로 올수록 푸른 그늘이 든다
        float gh = h - wb;
        float mid = clamp(0.15f * cH / Math.max(1f, gh), 0.08f, 0.5f);
        p.setShader(new LinearGradient(0, wb, 0, h, new int[]{SNOW_TOP, SNOW_MID, SNOW_FRONT},
                new float[]{0f, mid, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, wb, w, h, p);
        p.setShader(null);
        // 지평선 바로 아래 언덕 그림자
        float sh = th ? 0.05f * w : 0.07f * cH;
        p.setShader(new LinearGradient(0, wb, 0, wb + sh, alpha(SNOW_SHADOW, 0.42f), alpha(SNOW_SHADOW, 0f), Shader.TileMode.CLAMP));
        c.drawRect(0, wb, w, wb + sh, p);
        p.setShader(null);

        drawDrifts(c, s);

        // 앞 침엽수: 왼쪽 가장자리의 큰 나무(액자), 상점 칸은 오른쪽 두 그루
        if (th) {
            float by = wb + 0.02f * w;
            pine(c, w * 0.74f, by, 0.46f * w, 0.20f * w, 0f, lw);
            pine(c, w * 0.93f, by - 0.01f * w, 0.32f * w, 0.14f * w, 0.14f, lw);
        } else {
            float fh = (s.wide ? 0.55f : 0.58f) * cH;
            pine(c, 0.02f * vw, wb + 0.03f * cH, fh, 0.22f * cH, 0f, lw);
            lump(c, s, lw);
            if (!s.wide) pine(c, 1.0f * vw, wb + 0.52f * cH, 0.30f * cH, 0.15f * cH, 0.04f, lw);
            drawSparkles(c, s);
        }

        if (!s.motion) drawFlakes(c, s);
    }

    /** 능선의 밝은 윗선: 가는 갈색 윤곽 한 줄과 그 안쪽 눈빛 띠 */
    private static void rim(Canvas c, Path crest, float lw, float a) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(lw);
        p.setColor(alpha(LINE, 0.16f));
        c.drawPath(crest, p);
        p.setStrokeWidth(lw * 2.2f);
        p.setColor(alpha(RIM, a));
        c.save();
        c.translate(0, lw * 1.3f);
        c.drawPath(crest, p);
        c.restore();
    }

    // ---------------- 오로라 ----------------

    private static void drawAurora(Canvas c, Stage s) {
        float wb = s.wallBottom, w = s.w;
        float yc = s.thumb ? wb * 0.40f : wb - 0.98f * s.catH;
        float thick = s.thumb ? wb * 0.13f : 0.20f * s.catH;
        float amp = s.thumb ? wb * 0.045f : 0.07f * s.catH;
        Path path = new Path();
        int n = 40;
        for (int i = 0; i <= n; i++) {
            float t = i / (float) n;
            float y = yc + amp * (float) Math.sin(t * 5.0f + 0.5f) - amp * 0.7f * t;
            float th = thick * (float) Math.pow(Math.sin(Math.PI * t), 1.3);
            if (i == 0) path.moveTo(w * t, y - th * 0.5f);
            else path.lineTo(w * t, y - th * 0.5f);
        }
        for (int i = n; i >= 0; i--) {
            float t = i / (float) n;
            float y = yc + amp * (float) Math.sin(t * 5.0f + 0.5f) - amp * 0.7f * t;
            float th = thick * (float) Math.pow(Math.sin(Math.PI * t), 1.3);
            path.lineTo(w * t, y + th * 0.5f);
        }
        path.close();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float top = yc - thick * 0.8f, bot = yc + thick * 0.8f;
        p.setShader(new LinearGradient(0, top, 0, bot,
                new int[]{alpha(AURORA, 0f), alpha(AURORA, 0.26f), alpha(AURORA, 0.12f), alpha(AURORA, 0f)},
                new float[]{0f, 0.38f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
    }

    // ---------------- 침엽수 ----------------

    /** 눈 덮인 침엽수. cx 가운데, base 땅 y, h 키, wd 아랫단 너비, fog 안개(0~1, 멀수록), lw 윤곽 굵기 */
    private static void pine(Canvas c, float cx, float base, float h, float wd, float fog, float lw) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int body = mix(PINE, FOG, fog);
        int lit = shade(body, 0.22f), dark = shade(body, -0.16f);
        float lineA = 0.26f * (1f - fog * 0.8f);

        // 눈 위 뿌리 그림자(오른쪽 아래)
        softShadow(c, cx + wd * 0.22f, base + 0.01f * h, wd * 0.70f, wd * 0.14f, alpha(SNOW_SHADOW, 0.62f * (1f - fog * 0.4f)));

        // 줄기
        p.setColor(mix(TRUNK, FOG, fog));
        c.drawRect(cx - wd * 0.06f, base - h * 0.14f, cx + wd * 0.06f, base, p);

        float[] baseK = {0.07f, 0.27f, 0.47f, 0.67f};
        float[] apexK = {0.46f, 0.64f, 0.82f, 1.00f};
        float[] widK = {1.00f, 0.80f, 0.60f, 0.40f};
        for (int i = 0; i < 4; i++) {
            float by = base - h * baseK[i], ay = base - h * apexK[i];
            float half = wd * widK[i] * 0.5f;
            Path tri = new Path();
            tri.moveTo(cx, ay);
            tri.lineTo(cx + half, by);
            tri.lineTo(cx - half, by);
            tri.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            p.setShader(new LinearGradient(cx - half, 0, cx + half, 0, lit, dark, Shader.TileMode.CLAMP));
            c.drawPath(tri, p);

            // 쌓인 눈(아래 가장자리는 둥근 덩어리): 맨 위 단은 꼭대기, 나머지는 윗단 치마 바로 아래에 얹힌다
            float th = by - ay;
            Path sn = new Path();
            if (i == 3) {
                float sy = ay + th * 0.46f;
                float sx = half * 0.46f;
                sn.moveTo(cx, ay);
                sn.lineTo(cx + sx, sy);
                for (int j = 0; j < 3; j++) {
                    float xb = cx + sx - 2f * sx * (j + 1) / 3f;
                    sn.quadTo(xb + sx / 3f, sy + th * (j % 2 == 0 ? 0.16f : 0.09f), xb, sy);
                }
                sn.close();
            } else {
                float yUp = base - h * baseK[i + 1];
                float yt = yUp - h * 0.015f, yb = yUp + h * 0.075f;
                float wt = half * (yt - ay) / th, wbm = half * (yb - ay) / th;
                sn.moveTo(cx - wt, yt);
                sn.lineTo(cx + wt, yt);
                sn.lineTo(cx + wbm, yb);
                int lobes = 4;
                for (int j = 0; j < lobes; j++) {
                    float xb = cx + wbm - 2f * wbm * (j + 1) / lobes;
                    sn.quadTo(xb + wbm / lobes, yb + h * (j % 2 == 0 ? 0.035f : 0.02f), xb, yb);
                }
                sn.close();
            }
            p.setShader(new LinearGradient(cx - half, 0, cx + half, 0, CAP, mix(CAP, SNOW_SHADOW, 0.30f), Shader.TileMode.CLAMP));
            c.drawPath(sn, p);
            p.setShader(null);

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(lw);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(alpha(LINE, lineA));
            c.drawPath(tri, p);
        }
    }

    // ---------------- 오두막 ----------------

    /** 노란 창이 켜진 작은 오두막. cx 가운데, base 땅 y, k 단위(몸통 너비 34k) */
    private static void cabin(Canvas c, float cx, float base, float k, float lw) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float bw = 34 * k, bh = 20 * k;
        float x0 = cx - bw / 2, x1 = cx + bw / 2, y0 = base - bh;

        // 창 뒤의 따뜻한 빛무리
        float gcx = cx - 8 * k, gcy = base - 10 * k;
        p.setShader(new RadialGradient(gcx, gcy, 46 * k,
                new int[]{alpha(WINDOW, 0.46f), alpha(WINDOW, 0.16f), alpha(WINDOW, 0f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(gcx, gcy, 46 * k, p);
        p.setShader(null);

        // 발밑에 쌓인 눈과 그림자
        softShadow(c, cx + 8 * k, base + 2.5f * k, 28 * k, 4f * k, alpha(SNOW_SHADOW, 0.55f));
        softShadow(c, cx, base + 0.5f * k, 27 * k, 4.2f * k, alpha(CAP, 0.92f));

        // 굴뚝
        float chx = cx + 8 * k;
        p.setColor(0xFFB9A59B);
        c.drawRect(chx, y0 - 20 * k, chx + 5.5f * k, y0 - 4 * k, p);
        p.setColor(ROOF_SNOW);
        c.drawRect(chx - 1 * k, y0 - 22.5f * k, chx + 6.5f * k, y0 - 19 * k, p);

        // 벽(통나무 결)
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(x0, 0, x1, 0, WALL_LIT, WALL_SHD, Shader.TileMode.CLAMP));
        c.drawRect(x0, y0, x1, base, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(lw * 0.9f);
        p.setColor(alpha(LINE, 0.14f));
        for (int i = 1; i <= 3; i++) {
            float ly = y0 + bh * i / 4f;
            c.drawLine(x0, ly, x1, ly, p);
        }
        p.setStrokeWidth(lw);
        p.setColor(alpha(LINE, 0.24f));
        c.drawRect(x0, y0, x1, base, p);
        p.setStyle(Paint.Style.FILL);

        // 지붕: 갈색 처마 위에 눈이 두툼하게 덮인다
        Path under = new Path();
        under.moveTo(cx, y0 - 17 * k);
        under.lineTo(x1 + 4.5f * k, y0 + 2.2f * k);
        under.lineTo(x0 - 4.5f * k, y0 + 2.2f * k);
        under.close();
        p.setColor(ROOF_UNDER);
        c.drawPath(under, p);

        float ey = y0 - 0.2f * k, ex = bw / 2 + 4.5f * k;
        Path roof = new Path();
        roof.moveTo(cx, y0 - 17.5f * k);
        roof.lineTo(cx + ex, ey);
        int lobes = 5;
        for (int j = 0; j < lobes; j++) {
            float xb = cx + ex - 2f * ex * (j + 1) / lobes;
            float xm = xb + ex / lobes;
            roof.quadTo(xm, ey + (j % 2 == 0 ? 3.4f : 2.2f) * k, xb, ey);
        }
        roof.close();
        p.setShader(new LinearGradient(x0, y0 - 17 * k, x1, y0, ROOF_SNOW, ROOF_SH, Shader.TileMode.CLAMP));
        c.drawPath(roof, p);
        p.setShader(null);

        // 처마 아래 그늘
        p.setColor(alpha(LINE, 0.20f));
        c.drawRect(x0, y0 + 2.2f * k, x1, y0 + 4.2f * k, p);

        // 켜진 창(왼쪽)과 문(오른쪽)
        float ww = 8.5f * k, wh = 8f * k, wx = cx - 12.5f * k, wy = y0 + 6.5f * k;
        RectF win = new RectF(wx, wy, wx + ww, wy + wh);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, wy, 0, wy + wh, WINDOW_HI, WINDOW_LO, Shader.TileMode.CLAMP));
        c.drawRect(win, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(lw);
        p.setColor(alpha(DOOR, 0.85f));
        c.drawRect(win, p);
        p.setStrokeWidth(lw * 0.8f);
        p.setColor(alpha(DOOR, 0.6f));
        c.drawLine(wx + ww / 2, wy, wx + ww / 2, wy + wh, p);
        c.drawLine(wx, wy + wh / 2, wx + ww, wy + wh / 2, p);
        p.setStyle(Paint.Style.FILL);

        float dw = 7f * k, dx = cx + 3.5f * k, dy = base - 12.5f * k;
        RectF door = new RectF(dx, dy, dx + dw, base);
        p.setColor(DOOR);
        c.drawRect(door, p);
        p.setColor(alpha(WINDOW_HI, 0.85f));
        c.drawCircle(dx + dw - 1.6f * k, base - 6f * k, 0.55f * k, p);

        // 창빛이 눈 위로 번진다
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(wx + ww / 2, base + 1.5f * k, 13 * k,
                new int[]{alpha(WINDOW, 0.42f), alpha(WINDOW, 0.14f), alpha(WINDOW, 0f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawOval(new RectF(wx - 8 * k, base - 1.5f * k, wx + ww + 8 * k, base + 4.5f * k), p);
        p.setShader(null);

        // 윤곽
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(lw);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(alpha(LINE, 0.24f));
        c.drawPath(roof, p);
        p.setStyle(Paint.Style.FILL);

        // 굴뚝 연기: 위로 갈수록 커지고 옅어진다
        float sxp = chx + 2.7f * k;
        float[][] sm = {{0f, -26.5f, 2.6f}, {2.5f, -31.5f, 3.4f}, {6f, -37.5f, 4.4f}};
        for (float[] q : sm) {
            float mx = sxp + q[0] * k, my = y0 + q[1] * k, mr = q[2] * k;
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(mx, my, mr,
                    new int[]{alpha(ROOF_SNOW, 0.85f), alpha(ROOF_SNOW, 0.45f), alpha(ROOF_SNOW, 0f)},
                    new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(mx, my, mr, p);
        }
        p.setShader(null);
    }

    // ---------------- 눈밭 눈더미 ----------------

    private static void drawDrifts(Canvas c, Stage s) {
        float[] ts = s.thumb ? new float[]{0.30f, 0.72f} : new float[]{0.08f, 0.34f, 0.62f, 0.90f};
        float[] amps = {4f, 8f, 5f, 9f};          // 줄마다 굽이 크기
        float[] xs = {0f, 0f, 0.28f, 0f};         // 줄이 시작하는 가로 비율
        float[] xe = {1f, 0.70f, 1f, 1f};         // 줄이 끝나는 가로 비율
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < ts.length; i++) {
            float y0 = s.floorY(ts[i]);
            float sc = s.floorScale(y0);
            float amp = s.thumb ? 0.010f * s.w : amps[i] * s.u * sc;
            float depth = s.thumb ? 0.045f * s.w : 0.075f * s.catH * sc;
            float a = i == 0 ? 0.55f : 1f;
            float x0 = s.thumb ? 0f : xs[i] * s.w, x1 = s.thumb ? s.w : xe[i] * s.w;
            float step = s.w / 48f;
            float fq = 2.3f + i * 0.8f;
            Path crest = new Path();
            Path fill = new Path();
            boolean first = true;
            for (float x = x0; x < x1 + step; x += step) {
                float xx = Math.min(x, x1);
                float t = xx / s.w;
                float y = y0 + amp * (float) Math.sin(t * fq + i * 1.9f + 0.4f)
                        + amp * 0.45f * (float) Math.sin(t * 7.1f + i * 2.3f);
                if (first) {
                    crest.moveTo(xx, y);
                    fill.moveTo(xx, y);
                    first = false;
                } else {
                    crest.lineTo(xx, y);
                    fill.lineTo(xx, y);
                }
            }
            boolean fadeL = x0 > 0, fadeR = x1 < s.w - 1;
            float len = Math.max(1f, x1 - x0);
            for (float x = x1 + step; x >= x0; x -= step) {
                float xx = Math.min(Math.max(x, x0), x1);
                float t = xx / s.w;
                float y = y0 + amp * (float) Math.sin(t * fq + i * 1.9f + 0.4f)
                        + amp * 0.45f * (float) Math.sin(t * 7.1f + i * 2.3f);
                // 끊기는 쪽 끝은 그늘 깊이가 줄어 사라진다
                float f = 1f;
                if (fadeL) f = Math.min(f, clamp((xx - x0) / (0.40f * len), 0f, 1f));
                if (fadeR) f = Math.min(f, clamp((x1 - xx) / (0.40f * len), 0f, 1f));
                f = f * f * (3f - 2f * f);
                fill.lineTo(xx, y + depth * f);
            }
            fill.close();
            // 능선 바로 아래가 푸른 그늘이고 아래로 옅어진다
            float top = y0 - 1.5f * amp, bot = y0 + depth + 1.5f * amp;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            p.setShader(new LinearGradient(0, top, 0, bot,
                    new int[]{alpha(SNOW_SHADOW, 0f), alpha(SNOW_SHADOW, 0.50f * a), alpha(SNOW_SHADOW, 0f)},
                    new float[]{0f, 0.28f, 1f}, Shader.TileMode.CLAMP));
            c.drawPath(fill, p);
            // 능선 위쪽의 밝은 선(끊기는 끝은 옅어진다)
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(s.thumb ? 1.3f : 2.6f * s.u * sc);
            float la = 0.75f * a;
            p.setShader(new LinearGradient(x0, 0, x1, 0,
                    new int[]{alpha(RIM, fadeL ? 0f : la), alpha(RIM, la), alpha(RIM, la), alpha(RIM, fadeR ? 0f : la)},
                    new float[]{0f, fadeL ? 0.25f : 0.01f, fadeR ? 0.75f : 0.99f, 1f}, Shader.TileMode.CLAMP));
            c.save();
            c.translate(0, s.thumb ? -0.9f : -1.3f * s.u * sc);
            c.drawPath(crest, p);
            c.restore();
            p.setShader(null);
        }
    }

    /** 앞쪽 눈 덮인 둥근 눈더미(왼쪽 가장자리). 둥글게 솟고 오른쪽 아래가 푸르게 그늘진다. */
    private static void lump(Canvas c, Stage s, float lw) {
        float cx = (s.wide ? 0.30f * vw(s) : 0.045f * s.w), y = s.floorY(s.wide ? 0.66f : 0.46f), sc = s.floorScale(y);
        float rw = 34f * s.u * sc, rh = 15f * s.u * sc;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        softShadow(c, cx + rw * 0.25f, y + 0.5f * rh, rw * 1.15f, rh * 0.55f, alpha(SNOW_SHADOW, 0.55f));
        Path body = new Path();
        body.moveTo(cx - rw, y);
        body.cubicTo(cx - rw * 0.9f, y - rh * 1.55f, cx + rw * 0.55f, y - rh * 1.65f, cx + rw, y);
        body.quadTo(cx, y + rh * 0.35f, cx - rw, y);
        body.close();
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(cx - rw * 0.7f, y - rh * 1.4f, cx + rw * 0.8f, y + rh * 0.3f,
                new int[]{CAP, mix(CAP, SNOW_SHADOW, 0.20f), mix(CAP, SNOW_SHADOW, 0.60f)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(body, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(lw);
        p.setColor(alpha(LINE, 0.18f));
        c.drawPath(body, p);
    }

    // ---------------- 반짝임 ----------------

    private static void drawSparkles(Canvas c, Stage s) {
        float vw = vw(s);
        float[][] pts = {{0.10f, 0.28f, 9f}, {0.93f, 0.40f, 8f}, {0.30f, 0.97f, 9f}, {0.76f, 0.94f, 8f},
                {0.58f, 0.20f, 7f}, {0.20f, 0.66f, 8f}};
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (float[] q : pts) {
            float x = vw * q[0];
            float y = s.floorY(q[1]);
            float r = q[2] * s.u * (0.8f + 0.2f * s.floorScale(y));
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(x, y, r * 2.2f,
                    new int[]{alpha(WHITE, 0.6f), alpha(WHITE, 0.18f), alpha(WHITE, 0f)},
                    new float[]{0f, 0.4f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r * 2.2f, p);
            p.setShader(null);
            p.setColor(alpha(SNOW_SHADOW, 0.55f));
            c.drawPath(star(x + 0.7f * s.u, y + 0.8f * s.u, r), p);
            p.setColor(alpha(WHITE, 0.98f));
            c.drawPath(star(x, y, r), p);
        }
    }

    private static Path star(float x, float y, float r) {
        Path path = new Path();
        float in = r * 0.18f;
        path.moveTo(x, y - r);
        path.lineTo(x + in, y - in);
        path.lineTo(x + r, y);
        path.lineTo(x + in, y + in);
        path.lineTo(x, y + r);
        path.lineTo(x - in, y + in);
        path.lineTo(x - r, y);
        path.lineTo(x - in, y - in);
        path.close();
        return path;
    }

    // ---------------- 눈송이 ----------------

    /** 흰 눈송이 하나. 오른쪽 아래로 어긋난 옅은 푸른 그늘(sa 알파)을 깔아 밝은 하늘에서도 보인다. */
    private static void flake(Canvas c, Paint p, float x, float y, float r, float sa) {
        p.setShader(null);
        p.setColor(alpha(FLAKE_SH, sa));
        c.drawCircle(x + 0.45f * r, y + 0.55f * r, r * 1.06f, p);
        p.setColor(alpha(WHITE, 0.97f));
        c.drawCircle(x, y, r, p);
    }

    private static void drawFlakes(Canvas c, Stage s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (s.thumb) {
            float[][] f = {{0.12f, 0.14f, 1}, {0.31f, 0.05f, 0}, {0.52f, 0.20f, 2}, {0.67f, 0.07f, 1},
                    {0.85f, 0.17f, 0}, {0.93f, 0.36f, 2}, {0.06f, 0.37f, 0}, {0.57f, 0.52f, 1}};
            float[] d = {0.020f, 0.032f, 0.048f};
            for (float[] q : f) flake(c, p, q[0] * s.w, q[1] * s.h, s.w * d[(int) q[2]] * 0.5f, 0.32f);
            return;
        }
        final float vw = vw(s), u = s.u, wb = s.wallBottom, cH = s.catH;

        // 가장자리의 크고 흐린 눈송이(깊이감)
        float[][] big = {{0.05f, -1.25f, 11f}, {0.95f, -0.95f, 13f}, {0.12f, -0.40f, 9f},
                {0.90f, -0.20f, 10f}, {0.03f, 0.55f, 12f}, {0.97f, 0.35f, 9f}};
        for (float[] q : big) {
            float x = vw * q[0], y = wb + q[1] * cH, r = q[2] * u;
            p.setShader(new RadialGradient(x, y, r,
                    new int[]{alpha(WHITE, 0.85f), alpha(WHITE, 0.45f), alpha(WHITE, 0f)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r, p);
        }
        p.setShader(null);

        // 지름 3u, 5u, 8u 세 단계. 하늘 쪽, 가장자리에 많고 냥이 얼굴 뒤는 적게. 눈밭 위는 드물게
        Random rnd = new Random(2611);
        float spread = Math.max(1f, Math.max(s.catX, vw - s.catX));
        for (int i = 0; i < 90; i++) {
            float nx = rnd.nextFloat(), ny = rnd.nextFloat(), pr = rnd.nextFloat(), ts = rnd.nextFloat();
            float x = nx * vw;
            float y = wb + (ny * 2.5f - 1.45f) * cH;
            if (y < 0 || y > s.h) continue;
            float e = Math.min(1f, Math.abs(x - s.catX) / (0.5f * spread));
            float prob = 0.35f + 0.65f * e;
            if (y > wb + 0.2f * cH) prob *= 0.25f;
            boolean face = Math.abs(x - s.catX) < 0.34f * cH && y > s.feetY - 0.98f * cH && y < s.feetY;
            if (face) prob *= 0.12f;
            if (pr > prob) continue;
            float d = (ts < 0.45f ? 3f : ts < 0.80f ? 5f : 8f) * u;
            flake(c, p, x, y, d * 0.5f, y > wb ? 0.15f : 0.32f);
        }
    }
}
