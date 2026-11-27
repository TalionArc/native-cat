package com.nativecat.backdrop;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * 냥이 방 배경 "현대". 담당: 팀원 A
 * 기본 배경. 크림빛 회색 벽과 걸레받이, 연한 오크 마룻바닥(소실점으로 모이는 판자선과 엇갈린 이음선)을 깐다.
 * 왼쪽 벽에 창과 창턱 화분, 바닥에 창빛 조각, 오른쪽 벽에 작은 민트, 복숭아 액자 둘, 냥이 발밑에 민트 러그를 둔다.
 * 냥이 바로 뒤는 단색 벽과 마루만 두고, 가로 화면은 소품을 왼쪽 반에 모은다. 상점 칸은 창, 러그, 마루만 남긴다.
 */
public final class ModernBackdrop extends Backdrop {

    private static final int WALL_TOP = 0xFFF6F0E6, WALL_LOW = 0xFFEBE2D5, BOARD = 0xFFDDD5C9,
            FLOOR_FAR = 0xFFE8D6B8, FLOOR_NEAR = 0xFFDBC299,
            GLASS_TOP = 0xFFD9EBF4, GLASS_LOW = 0xFFF0F7F8, FRAME = 0xFFFBF9F4,
            MINT = 0xFFBFE5D6, PEACH = 0xFFFFD3B8, LEAF = 0xFFA9D3B0, RUG = 0xFFB9E0CE,
            WHITE = 0xFFFFFFFF, WALL_DARK = 0xFFB9AC9C;

    @Override
    public int baseColor() {
        return 0xFFEFE6DA;
    }

    @Override
    public void draw(Canvas c, Stage s) {
        final float u = s.u;
        final float wb = s.wallBottom;
        final float[] win = windowRect(s);

        // ---- 벽: 위에서 아래로 살짝 어두워지고 왼쪽 위에서 빛이 온다 ----
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh(p, new LinearGradient(0, 0, 0, wb, WALL_TOP, WALL_LOW, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, s.w, wb + 1, p);
        float gr = Math.min(0.6f * s.w, 1.25f * wb);
        sh(p, new RadialGradient(s.thumb ? 0.28f * s.w : 0.16f * s.w, 0.30f * wb, gr,
                new int[]{alpha(WHITE, 0.42f), alpha(WHITE, 0.17f), alpha(WHITE, 0f)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, s.w, wb + 1, p);
        p.setShader(null);

        // ---- 걸레받이 ----
        float bh = Math.max(5f * u, wb * 0.04f);
        sh(p, new LinearGradient(0, wb - bh, 0, wb, shade(BOARD, 0.25f), shade(BOARD, -0.04f), Shader.TileMode.CLAMP));
        c.drawRect(0, wb - bh, s.w, wb, p);
        p.setShader(null);
        p.setColor(alpha(WHITE, 0.55f));
        c.drawRect(0, wb - bh, s.w, wb - bh + 1.1f * u, p);
        p.setColor(alpha(LINE, 0.07f));
        c.drawRect(0, wb - bh - 0.8f * u, s.w, wb - bh, p);

        // ---- 벽 소품(창, 액자) ----
        drawWindow(c, s, win);
        if (!s.thumb) {
            drawFrames(c, s);
        }

        // ---- 마룻바닥 ----
        sh(p, new LinearGradient(0, wb, 0, s.h, FLOOR_FAR, FLOOR_NEAR, Shader.TileMode.CLAMP));
        c.drawRect(0, wb, s.w, s.h, p);
        p.setShader(null);
        drawPlanks(c, s);

        // 벽 밑 그늘과 걸레받이 아래 선
        sh(p, new LinearGradient(0, wb, 0, wb + 30 * u,
                alpha(LINE, 0.12f), alpha(LINE, 0f), Shader.TileMode.CLAMP));
        c.drawRect(0, wb, s.w, wb + 30 * u, p);
        p.setShader(null);
        p.setColor(alpha(LINE, 0.15f));
        c.drawRect(0, wb - 0.6f * u, s.w, wb + 0.6f * u, p);

        // 냥이 둘레의 은은한 바닥 광택(냥이 뒤는 부드러운 단색 느낌)
        if (!s.thumb) {
            float rx = 0.8f * s.catH;
            float cy = s.feetY - 0.04f * s.catH;
            sh(p, new RadialGradient(0, 0, 1f,
                    new int[]{alpha(WHITE, 0.16f), alpha(WHITE, 0.07f), alpha(WHITE, 0f)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.save();
            c.translate(s.catX, cy);
            c.scale(rx, rx * 0.36f);
            c.drawCircle(0, 0, 1f, p);
            c.restore();
            p.setShader(null);
        }

        drawLightPatch(c, s, win);
        drawRug(c, s);
    }

    /** 창 자리(왼쪽, 위쪽 글 칸과 마이크 버튼, 냥이 사이). 배열은 왼쪽, 위, 오른쪽, 아래. */
    private static float[] windowRect(Stage s) {
        float l, t, r, b;
        if (s.thumb) {
            l = 0.14f * s.w;
            r = 0.60f * s.w;
            t = 0.10f * s.wallBottom;
            b = 0.80f * s.wallBottom;
        } else {
            l = 86f * s.u;
            r = s.catX - 0.27f * s.catH;
            if (r - l < 44f * s.u) l = r - 44f * s.u;   // 좁은 폰이면 왼쪽으로 넓힌다(냥이 쪽으로 밀지 않는다)
            t = s.wide ? s.wallBottom * 0.17f : s.wallBottom * 0.38f;
            b = t + 96f * s.u;
        }
        return new float[]{l, t, r, b};
    }

    /** 벽에 걸린 둥근 모서리 사각형 뒤로 퍼지는 부드러운 그림자(오른쪽 아래) */
    private static void softRect(Canvas c, RectF r, float radius, float dx, float dy, float spread, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 3; i >= 1; i--) {
            float g = spread * i / 3f;
            p.setColor(alpha(color, alphaOf(color) * (0.55f / i)));
            c.drawRoundRect(new RectF(r.left - g + dx, r.top - g + dy, r.right + g + dx, r.bottom + g + dy),
                    radius + g, radius + g, p);
        }
    }

    private static float alphaOf(int color) {
        return ((color >>> 24) & 0xFF) / 255f;
    }

    /** 그라디언트를 칠할 때는 앞서 setColor 로 낮춰 둔 알파가 섞이지 않게 색을 불투명으로 되돌린다. */
    private static void sh(Paint p, Shader shader) {
        p.setColor(0xFF000000);
        p.setShader(shader);
    }

    private static void drawWindow(Canvas c, Stage s, float[] win) {
        final float u = s.u;
        float l = win[0], t = win[1], r = win[2], b = win[3];
        float bar = s.thumb ? 3.2f * u : 5f * u;     // 틀 두께
        float rad = s.thumb ? 3f * u : 5f * u;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setStyle(Paint.Style.STROKE);
        ln.setStrokeWidth(1.3f * u);

        // 창턱
        float sillH = s.thumb ? 3.5f * u : 6f * u;
        float ext = s.thumb ? 3f * u : 6f * u;
        RectF sill = new RectF(l - ext, b - 1f * u, r + ext, b + sillH);
        softRect(c, sill, 2f * u, 2f * u, 4f * u, 6f * u, alpha(WALL_DARK, 0.30f));

        // 틀 그림자와 틀
        RectF frame = new RectF(l, t, r, b);
        softRect(c, frame, rad, 3f * u, 4f * u, 5f * u, alpha(WALL_DARK, 0.22f));
        sh(p, new LinearGradient(l, t, r, b, WHITE, shade(FRAME, -0.06f), Shader.TileMode.CLAMP));
        c.drawRoundRect(frame, rad, rad, p);
        p.setShader(null);
        ln.setColor(alpha(LINE, 0.22f));
        c.drawRoundRect(frame, rad, rad, ln);

        // 유리
        RectF glass = new RectF(l + bar, t + bar, r - bar, b - bar);
        float gw = glass.width(), gh = glass.height();
        Path clip = new Path();
        clip.addRoundRect(glass, 2f * u, 2f * u, Path.Direction.CW);
        c.save();
        c.clipPath(clip);
        sh(p, new LinearGradient(0, glass.top, 0, glass.bottom, GLASS_TOP, GLASS_LOW, Shader.TileMode.CLAMP));
        c.drawRect(glass, p);
        p.setShader(null);
        // 구름과 먼 언덕(아주 옅게)
        p.setColor(alpha(WHITE, 0.6f));
        c.drawOval(new RectF(glass.left + 0.10f * gw, glass.top + 0.12f * gh, glass.left + 0.62f * gw, glass.top + 0.22f * gh), p);
        c.drawOval(new RectF(glass.left + 0.40f * gw, glass.top + 0.18f * gh, glass.left + 0.92f * gw, glass.top + 0.28f * gh), p);
        p.setColor(alpha(LEAF, 0.40f));
        c.drawOval(new RectF(glass.left - 0.30f * gw, glass.top + 0.80f * gh, glass.left + 0.85f * gw, glass.bottom + 0.30f * gh), p);
        p.setColor(alpha(mix(LEAF, WHITE, 0.4f), 0.45f));
        c.drawOval(new RectF(glass.left + 0.35f * gw, glass.top + 0.86f * gh, glass.right + 0.40f * gw, glass.bottom + 0.30f * gh), p);
        // 비스듬한 빛 줄기
        p.setColor(alpha(WHITE, 0.30f));
        Path shaft = new Path();
        shaft.moveTo(glass.left + 0.05f * gw, glass.top);
        shaft.lineTo(glass.left + 0.40f * gw, glass.top);
        shaft.lineTo(glass.left - 0.05f * gw, glass.bottom);
        shaft.lineTo(glass.left - 0.40f * gw, glass.bottom);
        shaft.close();
        c.drawPath(shaft, p);
        c.restore();
        ln.setColor(alpha(LINE, 0.14f));
        ln.setStrokeWidth(1f * u);
        c.drawRoundRect(glass, 2f * u, 2f * u, ln);

        // 십자 문살
        float mw = s.thumb ? 2.6f * u : 3.6f * u;
        float cx = (glass.left + glass.right) / 2f;
        float cy = glass.top + 0.42f * gh;
        RectF vbar = new RectF(cx - mw / 2f, glass.top, cx + mw / 2f, glass.bottom);
        RectF hbar = new RectF(glass.left, cy - mw / 2f, glass.right, cy + mw / 2f);
        p.setColor(FRAME);
        c.drawRect(vbar, p);
        c.drawRect(hbar, p);
        ln.setColor(alpha(LINE, 0.12f));
        ln.setStrokeWidth(0.9f * u);
        c.drawRect(vbar, ln);
        c.drawRect(hbar, ln);

        // 창턱 본체
        sh(p, new LinearGradient(0, sill.top, 0, sill.bottom, WHITE, shade(FRAME, -0.08f), Shader.TileMode.CLAMP));
        c.drawRoundRect(sill, 2f * u, 2f * u, p);
        p.setShader(null);
        ln.setColor(alpha(LINE, 0.22f));
        ln.setStrokeWidth(1.2f * u);
        c.drawRoundRect(sill, 2f * u, 2f * u, ln);

        drawPlant(c, s, r - bar - 14f * (s.thumb ? 2.1f : 1f) * u, b - 1f * u);
    }

    /** 창턱 위 흰 화분과 둥근 잎 다섯 개(bx 는 화분 가운데 x, by 는 창턱 윗면) */
    private static void drawPlant(Canvas c, Stage s, float bx, float by) {
        final float q = s.thumb ? 2.1f * s.u : s.u;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setStyle(Paint.Style.STROKE);
        ln.setStrokeWidth(Math.max(1f * s.u, 1.1f * q));
        ln.setColor(alpha(LINE, 0.14f));

        // 잎(뒤에서 앞으로). 맨 위 잎은 길쭉한 타원으로 둔다.
        float potTop = by - 15f * q;
        float[][] leaf = {
                {0f, -29f, 9f}, {-10f, -19f, 7.7f}, {10f, -21f, 8.1f}, {-3f, -12f, 7.2f}, {8f, -10f, 5.9f}
        };
        for (int i = 0; i < leaf.length; i++) {
            float[] lf = leaf[i];
            float lx = bx + lf[0] * q, ly = potTop + (lf[1] + 8f) * q, lr = lf[2] * q;
            float ry = i == 0 ? lr * 1.15f : lr, rx = i == 0 ? lr * 0.9f : lr;
            if (i == 0) ly -= 1f * q;
            RectF lv = new RectF(lx - rx, ly - ry, lx + rx, ly + ry);
            sh(p, new RadialGradient(lx - lr * 0.35f, ly - lr * 0.4f, lr * 1.5f,
                    mix(LEAF, WHITE, 0.35f), shade(LEAF, -0.16f), Shader.TileMode.CLAMP));
            c.drawOval(lv, p);
            p.setShader(null);
            c.drawOval(lv, ln);
        }
        // 화분 그림자와 화분
        RectF pot = new RectF(bx - 10.5f * q, potTop, bx + 10.5f * q, by);
        p.setColor(alpha(WALL_DARK, 0.30f));
        c.drawOval(new RectF(bx - 10f * q, by - 2f * q, bx + 15f * q, by + 2f * q), p);
        sh(p, new LinearGradient(pot.left, 0, pot.right, 0, WHITE, shade(FRAME, -0.10f), Shader.TileMode.CLAMP));
        c.drawRoundRect(pot, 3.5f * q, 3.5f * q, p);
        p.setShader(null);
        c.drawRoundRect(pot, 3.5f * q, 3.5f * q, ln);
        // 화분 아가리 선
        p.setColor(alpha(LINE, 0.10f));
        c.drawRect(pot.left + 1f * q, potTop + 3.4f * q, pot.right - 1f * q, potTop + 4.4f * q, p);
    }

    /** 오른쪽 벽의 작은 액자 둘(민트, 복숭아 단색 안쪽). 크기와 높이를 다르게 둔다. */
    private static void drawFrames(Canvas c, Stage s) {
        final float u = s.u;
        float k = s.wide ? 0.85f : 1f;   // 가로 화면은 왼쪽 반이 좁아 조금 작게
        float right = s.wide ? s.catX + 0.46f * s.catH
                : Math.min(0.865f * s.w, s.uiX - 52f * u);
        float top = s.wide ? s.wallBottom * 0.30f : s.wallBottom * 0.40f;
        // 복숭아(작은 정사각형, 오른쪽, 조금 아래)
        float sb = 27f * k * u;
        drawFrame(c, s, right - sb, top + 20f * k * u, sb, sb, PEACH);
        // 민트(세로로 긴 것, 왼쪽)
        float aw = 34f * k * u, ah = 43f * k * u;
        drawFrame(c, s, right - sb - 12f * k * u - aw, top, aw, ah, MINT);
    }

    private static void drawFrame(Canvas c, Stage s, float x, float y, float w, float h, int inner) {
        final float u = s.u;
        RectF o = new RectF(x, y, x + w, y + h);
        softRect(c, o, 2.5f * u, 2.5f * u, 3.5f * u, 6f * u, alpha(WALL_DARK, 0.30f));
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh(p, new LinearGradient(x, y, x + w, y + h, WHITE, shade(FRAME, -0.07f), Shader.TileMode.CLAMP));
        c.drawRoundRect(o, 2.5f * u, 2.5f * u, p);
        p.setShader(null);
        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setStyle(Paint.Style.STROKE);
        ln.setStrokeWidth(1.2f * u);
        ln.setColor(alpha(LINE, 0.22f));
        c.drawRoundRect(o, 2.5f * u, 2.5f * u, ln);
        float m = 4.2f * u;
        RectF in = new RectF(x + m, y + m, x + w - m, y + h - m);
        sh(p, new LinearGradient(in.left, in.top, in.right, in.bottom,
                mix(inner, WHITE, 0.35f), inner, Shader.TileMode.CLAMP));
        c.drawRoundRect(in, 1.2f * u, 1.2f * u, p);
        p.setShader(null);
        ln.setColor(alpha(LINE, 0.13f));
        ln.setStrokeWidth(0.9f * u);
        c.drawRoundRect(in, 1.2f * u, 1.2f * u, ln);
    }

    /** 마룻바닥 판자선(소실점으로 모인다), 판자마다 옅은 명암, 엇갈린 이음선 */
    private static void drawPlanks(Canvas c, Stage s) {
        final float u = s.u;
        final float wb = s.wallBottom;
        float step = 36f * u;
        float reach = Math.max(s.vpX, s.w - s.vpX) + step;
        int n = (int) Math.ceil(reach / step) + 1;
        Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        lineP.setStyle(Paint.Style.STROKE);
        lineP.setStrokeWidth(1.2f * u);
        lineP.setColor(alpha(LINE, s.thumb ? 0.16f : 0.10f));
        Paint seamP = new Paint(Paint.ANTI_ALIAS_FLAG);
        seamP.setStyle(Paint.Style.STROKE);
        seamP.setStrokeWidth(1.1f * u);
        seamP.setColor(alpha(LINE, 0.06f));

        Path lines = new Path();
        Path seams = new Path();
        Path lights = new Path();
        Path darks = new Path();
        for (int k = -n; k <= n; k++) {
            float x0 = s.vpX + (k - 0.5f) * step;
            float x1 = x0 + step;
            // 판자마다 명암(한 Path 에 모아 한 번에 그린다)
            Path quad = ((k % 3) + 3) % 3 == 0 ? lights : darks;
            int m = ((k % 3) + 3) % 3;
            if (m != 2) {
                quad.moveTo(x0, wb);
                quad.lineTo(x1, wb);
                quad.lineTo(s.floorX(x1, s.h), s.h);
                quad.lineTo(s.floorX(x0, s.h), s.h);
                quad.close();
            }

            lines.moveTo(x0, wb);
            lines.lineTo(s.floorX(x0, s.h), s.h);

            // 이음선: 판자마다 위치를 달리해 엇갈리게(판자가 길게 보이도록 간격을 넓게)
            float off = ((k * 0.618f) % 1f + 1f) % 1f;
            for (int j = 0; j < 3; j++) {
                float t = 0.08f + off * 0.34f + j * 0.34f;
                if (t > 1f) break;
                float y = s.floorY(t);
                seams.moveTo(s.floorX(x0, y), y);
                seams.lineTo(s.floorX(x1, y), y);
            }
        }
        fillP.setColor(alpha(WHITE, 0.10f));
        c.drawPath(lights, fillP);
        fillP.setColor(alpha(LINE, 0.022f));
        c.drawPath(darks, fillP);
        c.drawPath(seams, seamP);
        c.drawPath(lines, lineP);
    }

    /** 창에서 바닥 왼쪽으로 떨어지는 빛 조각(하나의 부드러운 평행사변형, 끝으로 갈수록 투명) */
    private static void drawLightPatch(Canvas c, Stage s, float[] win) {
        final float u = s.u;
        float l = win[0] + (s.thumb ? 3f : 5f) * u, r = win[2] - (s.thumb ? 3f : 5f) * u;
        float y0 = s.wallBottom - 4f * u;   // 걸레받이 아래부터 겹쳐 시작해 윗변이 잘려 보이지 않게
        float y1 = s.floorY(s.thumb ? 0.55f : 0.34f);
        float shear = (y1 - y0) * 0.22f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        sh(p, new LinearGradient(0, y0, 0, y1, alpha(WHITE, 0.24f), alpha(WHITE, 0f), Shader.TileMode.CLAMP));
        float bx0 = s.floorX(l, y1) + shear, bx1 = s.floorX(r, y1) + shear;
        Path q = new Path();
        q.moveTo(l, y0);
        q.lineTo(r, y0);
        q.lineTo(bx1, y1);
        q.lineTo(bx0, y1);
        q.close();
        c.drawPath(q, p);
    }

    /** 냥이 발밑 러그(가로 rx 에 세로 rx * squash 인 타원). 상점 칸에서는 아래쪽 가운데. */
    private static void drawRug(Canvas c, Stage s) {
        final float u = s.u;
        float cx, cy, rx;
        if (s.thumb) {
            cx = 0.50f * s.w;
            cy = s.wallBottom + 0.40f * (s.h - s.wallBottom);
            rx = 0.24f * s.w;
        } else {
            cx = s.catX;
            cy = s.feetY - 8f * u;
            rx = Math.min(0.265f * s.w, 0.46f * s.catH);
        }
        float ry = rx * s.squash(cy);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 두께(아래쪽 옅은 갈색 그늘)
        p.setColor(alpha(LINE, 0.22f));
        c.drawOval(new RectF(cx - rx, cy - ry + 4f * u, cx + rx, cy + ry + 4f * u), p);
        // 러그 면(불투명 민트, 위쪽이 약간 밝다)
        RectF face = new RectF(cx - rx, cy - ry, cx + rx, cy + ry);
        sh(p, new LinearGradient(0, cy - ry, 0, cy + ry,
                mix(RUG, WHITE, 0.16f), shade(RUG, -0.08f), Shader.TileMode.CLAMP));
        c.drawOval(face, p);
        p.setShader(null);
        Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
        ln.setStyle(Paint.Style.STROKE);
        // 복숭아 고리(0.80~0.90 배 사이)와 안쪽 띠 한 줄
        ln.setStrokeWidth(2.5f * u);
        ln.setColor(alpha(PEACH, 0.55f));
        c.drawOval(new RectF(cx - rx * 0.85f, cy - ry * 0.85f, cx + rx * 0.85f, cy + ry * 0.85f), ln);
        ln.setStrokeWidth(1.2f * u);
        ln.setColor(alpha(shade(RUG, -0.18f), 0.50f));
        c.drawOval(new RectF(cx - rx * 0.80f, cy - ry * 0.80f, cx + rx * 0.80f, cy + ry * 0.80f), ln);
        // 가장자리 흰 선
        ln.setStrokeWidth(1.6f * u);
        ln.setColor(alpha(WHITE, 0.35f));
        c.drawOval(face, ln);
    }
}
