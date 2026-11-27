package com.nativecat.backdrop;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import java.util.Random;

/**
 * 냥이 방 배경 "벚꽃 봄날". 담당: 팀원 A
 * 하늘색 하늘과 연두 언덕 두 겹, 왼쪽 먼 곳의 작은 벽돌 건물, 냥이가 선 잔디 땅과 크림 흙길을 그린다.
 * 분홍(벚꽃 구름, 가지, 꽃잎)은 위쪽 모서리로 몰고 가운데는 연두와 하늘색으로 조용하게 비워 냥이 리본, 볼과 섞이지 않게 한다.
 * 가로 화면은 소품을 왼쪽 반에 모으고, 상점 작은 그림은 꽃구름 하나, 언덕 하나, 길, 꽃잎 5장만 남긴다.
 * 냥이 방에서 배경 움직임을 켜면 하늘에 떠 있는 꽃잎은 빼고 그리고, 날리는 꽃잎은 SakuraMotion 이 그린다.
 */
public final class SakuraBackdrop extends Backdrop {

    private static final int SKY_TOP = 0xFFD6ECF5, SKY_LOW = 0xFFF6F8F0, SUN = 0xFFFFF1DE;
    private static final int HILL_FAR = 0xFFD5EBC9, HILL_NEAR = 0xFFC3E2B2, HILL_THUMB = 0xFFB9DDA6;
    private static final int BRICK = 0xFFD9C3B8, ROOF = 0xFFC9ADA1, CREAM = 0xFFFFF3DC;
    private static final int GRASS_FAR = 0xFFCFE8BC, GRASS_NEAR = 0xFFBADCA5;
    private static final int PATH = 0xFFF1E4C9, PATH_FRONT = 0xFFE9D8B6;
    // 꽃 색과 꽃잎 색은 날리는 꽃잎(SakuraMotion)도 쓴다
    static final int BLOOM = 0xFFF4C9D6, BLOOM_LIGHT = 0xFFF9DDE5, BLOOM_HI = 0xFFFFF0F4, BLOOM_SH = 0xFFE6B3C4;
    static final int TWIG = 0xFFB89A88, PETAL = 0xFFF6C6D3;
    private static final int BLADE = 0xFF93C680, BLADE_LIGHT = 0xFFB4DB9F, SHADOW_GREEN = 0xFF86B873;
    private static final int BUSH_LIGHT = 0xFFB4DD9E, BUSH_MID = 0xFF9BCB86, BUSH_DARK = 0xFF82B56F;

    @Override
    public int baseColor() {
        return 0xFFE4F0E6;
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    public Motion motion(Stage s) {
        return new SakuraMotion(s);
    }

    @Override
    public void draw(Canvas c, Stage s) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        drawSky(c, s, p);
        drawHills(c, s);
        drawTrees(c, s);
        drawGround(c, s, p);
        drawPath(c, s);
        if (!s.thumb) {
            drawGroundDecor(c, s);
        }
        drawPetals(c, s);
    }

    // ---------------- 하늘 ----------------

    private static void drawSky(Canvas c, Stage s, Paint p) {
        p.setShader(new LinearGradient(0, 0, 0, s.wallBottom, SKY_TOP, s.thumb ? 0xFFEAF4EE : SKY_LOW, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, s.w, s.wallBottom + 2, p);
        // 왼쪽 위 해 번짐
        float sx = s.w * (s.thumb ? 0.12f : 0.1f);
        float sy = s.thumb ? s.wallBottom * 0.2f : s.wallBottom - 1.3f * s.catH;
        float sr = s.w * (s.wide ? 0.42f : 0.85f);
        p.setShader(new RadialGradient(sx, sy, sr, alpha(SUN, 0.5f), alpha(SUN, 0f), Shader.TileMode.CLAMP));
        c.drawCircle(sx, sy, sr, p);
        p.setShader(null);
        // 옅은 구름 둘
        if (s.thumb) {
            softCloud(c, s.w * 0.72f, s.h * 0.24f, s.w * 0.26f, s.w * 0.045f);
        } else if (s.wide) {
            softCloud(c, s.w * 0.30f, s.wallBottom - 1.0f * s.catH, s.w * 0.12f, s.w * 0.017f);
        } else {
            softCloud(c, s.w * 0.80f, s.wallBottom - 0.45f * s.catH, s.w * 0.2f, s.w * 0.034f);
            softCloud(c, s.w * 0.22f, s.wallBottom - 0.42f * s.catH, s.w * 0.12f, s.w * 0.02f);
        }
    }

    /** 하늘색 위의 부드러운 흰 구름(가장자리가 번지는 납작한 덩어리 셋) */
    private static void softCloud(Canvas c, float cx, float cy, float wd, float ht) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float[][] parts = {{-0.28f, 0.1f, 0.34f, 0.8f}, {0.0f, -0.2f, 0.42f, 1.0f}, {0.3f, 0.12f, 0.32f, 0.75f}};
        for (float[] a : parts) {
            float rx = wd * a[2];
            float ry = ht * a[3];
            p.setShader(new RadialGradient(0, 0, 1f, new int[]{0x99FFFFFF, 0x66FFFFFF, 0x00FFFFFF},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.save();
            c.translate(cx + wd * a[0], cy + ht * a[1]);
            c.scale(rx, ry);
            c.drawCircle(0, 0, 1f, p);
            c.restore();
        }
    }

    // ---------------- 언덕과 건물 ----------------

    /** 언덕 능선의 높이(위로 얼마나 솟는지). 냥이 뒤는 낮게, 양옆은 높게. */
    private static float ridge(float x, float w, float catX, float amp, float ph) {
        float k = (float) (x / w * Math.PI * 2);
        float b = 0.58f + 0.26f * (float) Math.sin(k + ph) + 0.16f * (float) Math.sin(k * 2.3f + ph * 1.7f);
        float d = Math.min(1f, Math.abs(x - catX) / (0.42f * w));
        float v = 0.5f + 0.5f * d * d * (3f - 2f * d);
        return amp * (0.05f + 0.95f * b * v);
    }

    private static void hill(Canvas c, Stage s, int color, float amp, float ph) {
        float sh = s.thumb ? 0.05f : 0.28f;
        float wb = s.wallBottom;
        Path path = new Path();
        path.moveTo(0, wb + 3);
        int n = 48;
        for (int i = 0; i <= n; i++) {
            float x = s.w * i / n;
            path.lineTo(x, wb - ridge(x, s.w, s.catX, amp, ph));
        }
        path.lineTo(s.w, wb + 3);
        path.close();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, wb - amp, 0, wb, shade(color, sh), color, Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        // 능선 위쪽 가는 빛
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, 1.1f * s.u));
        p.setColor(alpha(0xFFFFFFFF, 0.35f));
        Path top = new Path();
        for (int i = 0; i <= n; i++) {
            float x = s.w * i / n;
            float y = wb - ridge(x, s.w, s.catX, amp, ph) + 0.6f * s.u;
            if (i == 0) top.moveTo(x, y);
            else top.lineTo(x, y);
        }
        c.drawPath(top, p);
    }

    private static void drawHills(Canvas c, Stage s) {
        float ch = s.catH;
        if (s.thumb) {
            hill(c, s, HILL_THUMB, 0.36f * ch, 1.2f);
            return;
        }
        float ampFar = 0.19f * ch, ampNear = 0.14f * ch;
        hill(c, s, HILL_FAR, ampFar, 0.4f);
        drawBuilding(c, s, ampFar);
        hill(c, s, HILL_NEAR, ampNear, 2.3f);
    }

    /** 왼쪽 먼 곳의 낮은 벽돌 건물 실루엣(지붕 삼각, 창 점 셋) */
    private static void drawBuilding(Canvas c, Stage s, float ampFar) {
        float ch = s.catH, u = s.u;
        float bw = 0.12f * ch, bh = 0.065f * ch, rh = 0.05f * ch;
        float xc = s.wide ? 0.38f * s.w : 0.8f * s.w;
        float x0 = xc - bw / 2;
        float base = s.wallBottom - ridge(xc, s.w, s.catX, ampFar, 0.4f) + 0.005f * ch;
        // 그림자(오른쪽 뒤)
        softShadow(c, xc + bw * 0.55f, base, bw * 0.75f, 0.018f * ch, alpha(SHADOW_GREEN, 0.3f));
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(x0, 0, x0 + bw, 0, shade(BRICK, 0.15f), shade(BRICK, -0.08f), Shader.TileMode.CLAMP));
        c.drawRect(x0, base - bh, x0 + bw, base, p);
        // 굴뚝
        p.setShader(null);
        p.setColor(shade(BRICK, -0.1f));
        c.drawRect(x0 + bw * 0.68f, base - bh - rh * 0.95f, x0 + bw * 0.82f, base - bh - rh * 0.3f, p);
        // 지붕
        Path roof = new Path();
        roof.moveTo(x0 - 0.1f * bw, base - bh);
        roof.lineTo(xc, base - bh - rh);
        roof.lineTo(x0 + bw * 1.1f, base - bh);
        roof.close();
        p.setShader(new LinearGradient(x0, base - bh - rh, x0 + bw, base - bh, shade(ROOF, 0.12f), shade(ROOF, -0.1f), Shader.TileMode.CLAMP));
        c.drawPath(roof, p);
        // 윤곽
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.1f * u);
        p.setColor(alpha(LINE, 0.13f));
        c.drawRect(x0, base - bh, x0 + bw, base, p);
        c.drawPath(roof, p);
        // 창 점 셋
        p.setStyle(Paint.Style.FILL);
        p.setColor(CREAM);
        for (int i = 0; i < 3; i++) {
            c.drawCircle(x0 + bw * (0.25f + 0.25f * i), base - bh * 0.55f, 0.012f * ch + 0.3f * u, p);
        }
    }

    // ---------------- 벚나무(위쪽 모서리) ----------------

    private static void drawTrees(Canvas c, Stage s) {
        float w = s.w, ch = s.catH, wb = s.wallBottom;
        if (s.thumb) {
            blossom(c, s, 0.34f * w, 0.3f * s.h, 0.15f * w, 0.09f * s.h, 0.06f * w, 9, 5);
        } else if (s.wide) {
            // 왼쪽 위 모서리(마이크 버튼 위)와 중앙 위쪽(글 판 바로 앞)
            branch(c, s, -0.01f * w, wb - 1.0f * ch, 0.07f * w, wb - 1.1f * ch, 0.03f * w, wb - 1.02f * ch, 3.2f);
            blossom(c, s, 0.08f * w, wb - 1.08f * ch, 0.085f * w, 0.075f * ch, 0.052f * ch, 14, 1);
        } else {
            branch(c, s, -0.02f * w, wb - 0.88f * ch, 0.15f * w, wb - 0.97f * ch, 0.06f * w, wb - 0.88f * ch, 3.6f);
            blossom(c, s, 0.115f * w, wb - 0.98f * ch, 0.13f * w, 0.075f * ch, 0.06f * ch, 15, 1);
            branch(c, s, 1.02f * w, wb - 0.42f * ch, 0.9f * w, wb - 0.82f * ch, 0.99f * w, wb - 0.62f * ch, 4f);
            blossom(c, s, 0.925f * w, wb - 0.84f * ch, 0.115f * w, 0.17f * ch, 0.066f * ch, 24, 2);
        }
    }

    /** 가는 갈색 가지(밖에서 안으로 휘어 들어온다) */
    private static void branch(Canvas c, Stage s, float x0, float y0, float x1, float y1, float cx, float cy, float wd) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(alpha(TWIG, 0.9f));
        p.setStrokeWidth(wd * s.u * (s.thumb ? 0.6f : 1f));
        Path path = new Path();
        path.moveTo(x0, y0);
        path.quadTo(cx, cy, x1, y1);
        c.drawPath(path, p);
        // 곁가지 둘
        p.setStrokeWidth(wd * 0.55f * s.u * (s.thumb ? 0.6f : 1f));
        float mx = (x0 + x1) * 0.5f + (cx - (x0 + x1) * 0.5f) * 0.5f;
        float my = (y0 + y1) * 0.5f + (cy - (y0 + y1) * 0.5f) * 0.5f;
        float dir = x1 > x0 ? 1f : -1f;
        float sz = Math.abs(x1 - x0) * 0.22f + 8f * s.u;
        Path t1 = new Path();
        t1.moveTo(mx, my);
        t1.quadTo(mx + dir * sz * 0.4f, my + sz * 0.2f, mx + dir * sz * 0.6f, my + sz * 0.45f);
        c.drawPath(t1, p);
        Path t2 = new Path();
        t2.moveTo(mx + dir * sz * 0.25f, my - sz * 0.05f);
        t2.quadTo(mx + dir * sz * 0.5f, my - sz * 0.35f, mx + dir * sz * 0.9f, my - sz * 0.5f);
        c.drawPath(t2, p);
    }

    /** 노이즈로 일렁이는 부드러운 닫힌 덩어리 길(꽃 덩어리 한 개). rx, ry 는 평균 반지름 */
    private static Path blob(float cx, float cy, float rx, float ry, Random rnd, int pts) {
        float[] px = new float[pts], py = new float[pts];
        float ph = rnd.nextFloat() * 6.28f;
        for (int i = 0; i < pts; i++) {
            double a = ph + i * Math.PI * 2 / pts;
            float k = 0.72f + 0.4f * rnd.nextFloat();
            px[i] = cx + (float) Math.cos(a) * rx * k;
            py[i] = cy + (float) Math.sin(a) * ry * k;
        }
        Path path = new Path();
        path.moveTo((px[pts - 1] + px[0]) / 2f, (py[pts - 1] + py[0]) / 2f);
        for (int i = 0; i < pts; i++) {
            int j = (i + 1) % pts;
            path.quadTo(px[i], py[i], (px[i] + px[j]) / 2f, (py[i] + py[j]) / 2f);
        }
        path.close();
        return path;
    }

    /**
     * 꽃구름: 크기가 다른 불규칙 덩어리 여럿을 같은 그라디언트로 한 번에 깔아 한 덩어리로 보이게 하고(왼쪽 위 밝게, 아래 분홍 그늘),
     * 가장자리에 다섯 장 작은 꽃과 꽃잎을 흩어 꽃으로 풀리게 한다. 덩어리 사이로 가지가 비친다.
     * rx, ry 는 덩어리들이 퍼진 타원 반지름, rr0 은 기본 크기, n0 은 가장자리 꽃 수의 기준.
     */
    private static void blossom(Canvas c, Stage s, float cx, float cy, float rx, float ry, float rr0, int n0, int seed) {
        float u = s.u;
        float rr = rr0 * 1.05f;
        Random rnd = new Random(seed * 131L + 7);
        float edge = cx < s.w / 2f ? -1f : 1f; // 가지가 들어오는 화면 가장자리 쪽
        float ex = rx + rr * 0.9f, ey = ry + rr * 0.9f;

        // 덩어리 배치: 가운데 큰 것, 둘레 큰 것들, 가장자리 작은 것들
        final int nb = 9;
        float[][] bl = new float[nb][3];
        bl[0][0] = cx;
        bl[0][1] = cy;
        bl[0][2] = rr * 1.45f;
        for (int i = 1; i < nb; i++) {
            double a = (i - 1) * Math.PI * 2 / (nb - 1) + rnd.nextFloat() * 0.5f;
            boolean big = i % 2 == 1;
            float d = big ? 0.62f + 0.2f * rnd.nextFloat() : 0.82f + 0.2f * rnd.nextFloat();
            bl[i][0] = cx + (float) Math.cos(a) * rx * d;
            bl[i][1] = cy + (float) Math.sin(a) * ry * d * 1.1f;
            bl[i][2] = rr * (big ? 1.0f + 0.35f * rnd.nextFloat() : 0.6f + 0.25f * rnd.nextFloat());
        }
        Path[] paths = new Path[nb];
        for (int i = 0; i < nb; i++) {
            paths[i] = blob(bl[i][0], bl[i][1], bl[i][2] * 1.12f, bl[i][2] * 0.92f, rnd, 9);
        }

        // 덩어리 아래에 가는 가지 둘(가장자리에서 안쪽으로 짧게, 덩어리 틈으로만 살짝 비친다)
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (!s.thumb) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(alpha(TWIG, 0.5f));
            float ax = cx + edge * ex * 0.95f, ay = cy + ey * 0.35f;
            float[][] tips = {{0.3f, -0.15f}, {0.1f, 0.3f}};
            for (int i = 0; i < 2; i++) {
                float tx = cx + edge * ex * tips[i][0];
                float ty = cy + ey * tips[i][1];
                Path t = new Path();
                t.moveTo(ax, ay);
                t.quadTo((ax + tx) * 0.5f, (ay + ty) * 0.5f + ey * 0.2f, tx, ty);
                p.setStrokeWidth(1.6f * u * (1f - 0.2f * i));
                c.drawPath(t, p);
            }
        }

        // 덩어리들을 하나의 윤곽으로 합친다(겹친 윤곽이 보이지 않게)
        Path union = new Path(paths[0]);
        for (int i = 1; i < nb; i++) {
            Path r = new Path();
            if (r.op(union, paths[i], Path.Op.UNION)) {
                union = r;
            } else {
                union.addPath(paths[i]);
            }
        }

        // 덩어리 한 겹: 한 번만 채운다
        float pad = rr * 2.5f;
        c.saveLayerAlpha(cx - ex - pad, cy - ey - pad, cx + ex + pad, cy + ey + pad, s.thumb ? 240 : 222);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(cx - ex * 0.6f, cy - ey * 1.1f, cx + ex * 0.5f, cy + ey * 1.15f,
                new int[]{mix(BLOOM_HI, BLOOM_LIGHT, 0.4f), mix(BLOOM_LIGHT, BLOOM, 0.3f), mix(BLOOM, BLOOM_SH, 0.2f), mix(BLOOM, BLOOM_SH, 0.9f)},
                new float[]{0f, 0.38f, 0.7f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(union, p);
        // 안쪽 결: 큰 빛 덩이와 그늘 덩이(덩어리 위에만 얹힌다)
        Paint soft = new Paint(Paint.ANTI_ALIAS_FLAG);
        soft.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
        int nl = s.thumb ? 2 : 3;
        for (int i = 0; i < nl; i++) {
            float lx = cx + rx * (-0.55f + 0.45f * i) + (rnd.nextFloat() - 0.5f) * rr;
            float ly = cy - ry * (0.55f - 0.1f * i) + (rnd.nextFloat() - 0.5f) * rr * 0.5f;
            float lr = rr * (1.5f + 0.5f * rnd.nextFloat());
            soft.setShader(new RadialGradient(lx, ly, lr, alpha(BLOOM_HI, 0.55f), alpha(BLOOM_HI, 0f), Shader.TileMode.CLAMP));
            c.drawCircle(lx, ly, lr, soft);
        }
        for (int i = 0; i < nl; i++) {
            float lx = cx + rx * (-0.35f + 0.55f * i) + (rnd.nextFloat() - 0.5f) * rr;
            float ly = cy + ry * (0.5f + 0.2f * rnd.nextFloat());
            float lr = rr * (1.6f + 0.5f * rnd.nextFloat());
            soft.setShader(new RadialGradient(lx, ly, lr, alpha(0xFFE8A9BC, 0.58f), alpha(0xFFE8A9BC, 0f), Shader.TileMode.CLAMP));
            c.drawCircle(lx, ly, lr, soft);
        }
        c.restore();

        // 몸통을 채우는 안쪽 작은 꽃(점묘, 연하게)
        int inner = s.thumb ? 7 : 22;
        for (int i = 0; i < inner; i++) {
            float[] b = bl[rnd.nextInt(nb)];
            double a = rnd.nextDouble() * Math.PI * 2;
            float d = b[2] * 0.8f * (float) Math.sqrt(rnd.nextFloat());
            int pc = i % 7 == 6 ? BLOOM : (i % 2 == 0 ? BLOOM_HI : BLOOM_LIGHT);
            flower5(c, b[0] + (float) Math.cos(a) * d, b[1] + (float) Math.sin(a) * d * 0.9f,
                    rr * (0.12f + 0.08f * rnd.nextFloat()) * (s.thumb ? 1.7f : 1f), rnd.nextFloat() * 6.28f, pc, 0.6f, alpha(BLOOM, 0.5f));
        }

        // 가장자리 꽃: 다른 덩어리 안에 깊이 들어간 자리와 이미 놓은 꽃에 붙는 자리는 피한다
        p.setStyle(Paint.Style.FILL);
        int flowers = s.thumb ? 9 : n0;
        float[][] done = new float[flowers][3];
        int placed = 0;
        for (int tries = 0; tries < flowers * 14 && placed < flowers; tries++) {
            float[] b = bl[rnd.nextInt(nb)];
            double a = rnd.nextDouble() * Math.PI * 2;
            float x = b[0] + (float) Math.cos(a) * b[2] * 1.05f;
            float y = b[1] + (float) Math.sin(a) * b[2] * 0.9f;
            boolean inside = false;
            for (float[] o : bl) {
                if (o == b) continue;
                float dx = (x - o[0]) / (o[2] * 0.95f), dy = (y - o[1]) / (o[2] * 0.85f);
                if (dx * dx + dy * dy < 1f) {
                    inside = true;
                    break;
                }
            }
            if (inside) continue;
            float fr = rr * (s.thumb ? 0.36f : 0.22f) * (1f + 0.35f * rnd.nextFloat());
            boolean close = false;
            for (int k = 0; k < placed; k++) {
                float dx = x - done[k][0], dy = y - done[k][1];
                float lim = (fr + done[k][2]) * 1.6f;
                if (dx * dx + dy * dy < lim * lim) {
                    close = true;
                    break;
                }
            }
            if (close) continue;
            done[placed][0] = x;
            done[placed][1] = y;
            done[placed][2] = fr;
            flower5(c, x, y, fr, rnd.nextFloat() * 6.28f, rnd.nextInt(6) == 0 ? BLOOM : BLOOM_LIGHT, 0.95f, alpha(BLOOM_HI, 0.95f));
            placed++;
        }
        // 가장자리 밖으로 흩어진 꽃잎
        int loose = s.thumb ? 2 : 5;
        for (int i = 0; i < loose; i++) {
            float[] b = bl[rnd.nextInt(nb)];
            double a = rnd.nextDouble() * Math.PI * 2;
            float d = b[2] * (1.25f + 0.4f * rnd.nextFloat());
            petal(c, b[0] + (float) Math.cos(a) * d, b[1] + (float) Math.sin(a) * d * 0.9f, rr * 0.32f, rnd.nextFloat() * 3.1f, 1f);
        }
    }

    /** 다섯 장 작은 꽃(둥근 꽃잎 다섯, 가운데에 점). a 는 꽃잎 알파 */
    private static void flower5(Canvas c, float x, float y, float r, float rot, int petalColor, float a0, int center) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < 5; i++) {
            double a = rot + i * Math.PI * 2 / 5;
            p.setColor(alpha(petalColor, a0));
            c.drawCircle(x + (float) Math.cos(a) * r * 0.62f, y + (float) Math.sin(a) * r * 0.62f, r * 0.5f, p);
        }
        p.setColor(center);
        c.drawCircle(x, y, r * 0.3f, p);
    }

    // ---------------- 땅 ----------------

    private static void drawGround(Canvas c, Stage s, Paint p) {
        float wb = s.wallBottom;
        p.setShader(new LinearGradient(0, wb, 0, s.h, GRASS_FAR, GRASS_NEAR, Shader.TileMode.CLAMP));
        c.drawRect(0, wb, s.w, s.h, p);
        // 가로 띠를 밝고 어둡게 번갈아(원근에 맞춰 멀수록 얇다)
        int bands = s.thumb ? 5 : 14;
        for (int i = 0; i < bands; i++) {
            float y0 = s.floorY(i / (float) bands);
            float y1 = i == bands - 1 ? s.h : s.floorY((i + 1) / (float) bands);
            p.setShader(null);
            p.setColor(i % 2 == 0 ? alpha(0xFFF4FFE6, 0.065f) : alpha(0xFF7DAE6B, 0.065f));
            c.drawRect(0, y0, s.w, y1 + 0.5f, p);
        }
        // 지평선 쪽 안개(언덕 색에서 부드럽게 이어진다)
        float hz = (s.thumb ? 0.2f : 0.14f) * s.catH;
        p.setShader(new LinearGradient(0, wb - 1, 0, wb + hz, alpha(HILL_NEAR, 0.85f), alpha(HILL_NEAR, 0f), Shader.TileMode.CLAMP));
        c.drawRect(0, wb - 1, s.w, wb + hz, p);
        // 왼쪽은 밝게, 오른쪽은 살짝 어둡게(빛은 왼쪽 위에서)
        p.setShader(new LinearGradient(0, 0, s.w, 0, alpha(0xFFFFFFFF, 0.10f), alpha(0xFF6E9E5E, 0.10f), Shader.TileMode.CLAMP));
        c.drawRect(0, wb, s.w, s.h, p);
        p.setShader(null);
    }

    /** 흙길의 한쪽 반폭(y 높이에서). f 는 지평선(0)에서 냥이 발(1)까지의 비율. */
    private static float pathHalf(Stage s, float y) {
        float ch = s.catH;
        float ht = (s.thumb ? 0.04f : 0.09f) * ch, hf = 0.22f * ch;
        if (y <= s.feetY) {
            float f = Math.max(0f, (y - s.wallBottom) / (s.feetY - s.wallBottom));
            return ht + (hf - ht) * f;
        }
        return hf * (1f + 0.30f * (s.floorScale(y) / s.floorScale(s.feetY) - 1f));
    }

    private static float pathCenter(Stage s, float y) {
        if (y >= s.feetY) return s.catX + 0.05f * s.catH * (float) Math.sin((y - s.feetY) / (0.45f * s.catH));
        float f = Math.max(0f, (y - s.wallBottom) / (s.feetY - s.wallBottom));
        return s.catX + 0.06f * s.catH * (1f - f) * (1f - f);
    }

    private static void drawPath(Canvas c, Stage s) {
        float wb = s.wallBottom;
        int n = 36;
        float[] ys = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            // 위는 촘촘하게(원근) 아래로 갈수록 성기게
            float t = i / (float) n;
            ys[i] = wb + (s.h - wb) * t * t * 0.5f + (s.h - wb) * t * 0.5f;
        }
        Path fill = new Path();
        Path left = new Path();
        Path right = new Path();
        for (int i = 0; i <= n; i++) {
            float y = ys[i];
            float x = pathCenter(s, y) - pathHalf(s, y);
            if (i == 0) {
                fill.moveTo(x, y);
                left.moveTo(x, y);
            } else {
                fill.lineTo(x, y);
                left.lineTo(x, y);
            }
        }
        for (int i = n; i >= 0; i--) {
            float y = ys[i];
            float x = pathCenter(s, y) + pathHalf(s, y);
            fill.lineTo(x, y);
            if (i == n) right.moveTo(x, y);
            else right.lineTo(x, y);
        }
        fill.close();
        // 길 전체를 한 겹에 그린 뒤 먼 끝을 풀밭 속으로 흐려 보낸다
        c.saveLayer(0, wb, s.w, s.h, null);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, wb, 0, s.h, PATH, PATH_FRONT, Shader.TileMode.CLAMP));
        c.drawPath(fill, p);
        // 왼쪽 빛, 오른쪽 그늘
        float hw = pathHalf(s, s.h);
        p.setShader(new LinearGradient(s.catX - hw, 0, s.catX + hw, 0,
                new int[]{alpha(0xFFFFFFFF, 0.22f), alpha(0xFFFFFFFF, 0f), alpha(0xFFB59B73, 0.14f)},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(fill, p);
        // 가장자리: 풀이 닿는 부드러운 연두 띠와 가는 갈색 선
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth((s.thumb ? 2.2f : 5f) * s.u);
        p.setColor(alpha(GRASS_FAR, 0.55f));
        c.drawPath(left, p);
        c.drawPath(right, p);
        p.setStrokeWidth(1.1f * s.u * (s.thumb ? 1.6f : 1f));
        p.setColor(alpha(LINE, 0.13f));
        c.drawPath(left, p);
        c.drawPath(right, p);
        Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        float fade = (s.thumb ? 0.75f : 0.34f) * s.catH;
        mask.setShader(new LinearGradient(0, wb, 0, wb + fade, 0x00000000, 0xFF000000, Shader.TileMode.CLAMP));
        c.drawRect(0, wb, s.w, s.h, mask);
        c.restore();
    }

    // ---------------- 땅 위 장식(풀포기, 작은 꽃, 덤불) ----------------

    /** 장식을 두면 안 되는 자리(냥이, 글 판, 버튼, 사료와 간식, 실뭉치와 캣타워, 마이크 버튼) */
    private static boolean blocked(Stage s, float x, float y, float pad) {
        float ch = s.catH, w = s.w, fy = s.feetY, wb = s.wallBottom;
        if (Math.abs(x - s.catX) < 0.5f * ch + pad && y > fy - ch - pad && y < fy + 0.05f * ch + pad) return true;
        if (x < 0.36f * ch + pad && y > wb - 1.0f * ch - pad && y < wb - 0.68f * ch + pad) return true;
        if (s.wide) {
            if (x > s.uiX - pad) return true;
            if (x < 0.45f * ch + pad && y > fy - 0.1f * ch - pad) return true;
            if (x > s.catX + 0.27f * ch - pad && y > fy - 0.5f * ch - pad) return true;
            return false;
        }
        if (x > 0.22f * w - pad && x < 0.78f * w + pad && y > fy - 0.02f * ch - pad && y < fy + 0.34f * ch + pad) return true;
        if (y > fy + 0.5f * ch - pad && y < fy + 0.99f * ch + pad) return true;
        if (x < 0.24f * w + pad && y > fy - 0.55f * ch - pad && y < fy + 0.05f * ch + pad) return true;
        if (x > 0.66f * w - pad && y > fy - 0.5f * ch - pad && y < fy + 0.1f * ch + pad) return true;
        return false;
    }

    private static void drawGroundDecor(Canvas c, Stage s) {
        float w = s.w, ch = s.catH, fy = s.feetY, wb = s.wallBottom, u = s.u;
        float limitX = s.wide ? s.uiX : w;
        Random rnd = new Random(2026);

        // 덤불 그림자와 덤불(가장자리, 앞에 있어 크고 진하다)
        if (s.wide) {
            bush(c, s, 0.02f * w, fy + 0.46f * ch, 0.16f * ch, 3);
        } else {
            bush(c, s, -0.02f * w, fy + 0.3f * ch, 0.15f * ch, 3);
            bush(c, s, 1.04f * w, fy + 0.28f * ch, 0.17f * ch, 4);
            bush(c, s, -0.01f * w, fy + 1.13f * ch, 0.14f * ch, 5);
            bush(c, s, 1.01f * w, fy + 1.14f * ch, 0.15f * ch, 6);
            if (s.h > fy + 1.3f * ch) {
                bush(c, s, -0.02f * w, s.h - 0.07f * ch, 0.15f * ch, 7);
                bush(c, s, 1.02f * w, s.h - 0.06f * ch, 0.16f * ch, 8);
            }
        }

        // 풀포기
        int tufts = s.wide ? 16 : 26;
        for (int i = 0; i < tufts; i++) {
            for (int tries = 0; tries < 14; tries++) {
                float y = s.floorY(0.04f + 0.96f * rnd.nextFloat());
                float x = rnd.nextFloat() * limitX;
                float sc = s.floorScale(y);
                if (blocked(s, x, y, 8f * u * sc)) continue;
                tuft(c, x, y, sc, u);
                break;
            }
        }
        // 작은 꽃(크림 데이지, 노랑, 가끔 연분홍)
        int flowers = s.wide ? 9 : 15;
        for (int i = 0; i < flowers; i++) {
            for (int tries = 0; tries < 14; tries++) {
                float y = s.floorY(0.08f + 0.92f * rnd.nextFloat());
                float x = rnd.nextFloat() * limitX;
                float sc = s.floorScale(y);
                if (blocked(s, x, y, 10f * u * sc)) continue;
                int kind = i % 5 == 4 ? 2 : (i % 3 == 0 ? 1 : 0);
                flower(c, x, y, sc, u, kind, rnd.nextFloat() * 6f);
                break;
            }
        }
    }

    private static void tuft(Canvas c, float x, float y, float sc, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        float hgt = 9f * u * sc;
        softShadow(c, x + 2f * u * sc, y + 0.6f * u * sc, 6f * u * sc, 1.6f * u * sc, alpha(SHADOW_GREEN, 0.3f));
        float[] lean = {-0.55f, -0.15f, 0.25f, 0.6f};
        float[] len = {0.8f, 1.1f, 1f, 0.7f};
        for (int i = 0; i < 4; i++) {
            float bx = x + (i - 1.5f) * 1.7f * u * sc;
            Path b = new Path();
            b.moveTo(bx, y);
            b.quadTo(bx + lean[i] * hgt * 0.2f, y - hgt * len[i] * 0.6f, bx + lean[i] * hgt * 0.55f, y - hgt * len[i]);
            p.setStrokeWidth(1.5f * u * sc);
            p.setColor(i % 2 == 0 ? alpha(BLADE, 0.7f) : alpha(BLADE_LIGHT, 0.9f));
            c.drawPath(b, p);
        }
    }

    /** kind 0 크림 데이지, 1 노랑, 2 연분홍 */
    private static void flower(Canvas c, float x, float y, float sc, float u, int kind, float rot) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float r = 3.1f * u * sc;
        int petal = kind == 2 ? 0xFFF7D3DC : (kind == 1 ? 0xFFFBE7A6 : 0xFFFFF7E6);
        int core = kind == 1 ? 0xFFF1BE62 : 0xFFF3CF77;
        // 줄기는 짧게
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * u * sc);
        p.setColor(alpha(BLADE, 0.8f));
        c.drawLine(x, y, x, y - r * 0.9f, p);
        float cy = y - r * 1.3f;
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 5; i++) {
            double a = rot + i * Math.PI * 2 / 5;
            float px = x + (float) Math.cos(a) * r * 0.62f;
            float py = cy + (float) Math.sin(a) * r * 0.5f;
            p.setColor(petal);
            c.drawCircle(px, py, r * 0.46f, p);
        }
        p.setColor(core);
        c.drawCircle(x, cy, r * 0.34f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(0.9f * u * sc);
        p.setColor(alpha(LINE, 0.12f));
        c.drawCircle(x, cy, r * 1.05f, p);
    }

    /** 땅 가장자리의 둥근 덤불(오른쪽 뒤로 연한 초록 그림자, 작은 벚꽃 몇 송이) */
    private static void bush(Canvas c, Stage s, float cx, float cy, float r, int seed) {
        Random rnd = new Random(seed * 77L + 3);
        float u = s.u;
        softShadow(c, cx + r * 0.5f, cy + r * 0.62f, r * 1.7f, r * 0.34f, alpha(SHADOW_GREEN, 0.34f));
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int n = 5;
        float[][] cs = new float[n][3];
        for (int i = 0; i < n; i++) {
            float a = (i / (float) (n - 1)) * 2f - 1f;
            cs[i][0] = cx + a * r * 1.05f;
            cs[i][1] = cy - (1f - Math.abs(a)) * r * 0.35f + (rnd.nextFloat() - 0.5f) * r * 0.2f;
            cs[i][2] = r * (0.62f + 0.3f * (1f - Math.abs(a)) + 0.1f * rnd.nextFloat());
        }
        // 먼저 윤곽만(겹친 원의 바깥쪽 선만 남게), 그 위에 면
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.6f * u);
        p.setColor(alpha(LINE, 0.17f));
        for (float[] a : cs) {
            c.drawCircle(a[0], a[1], a[2], p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF000000);
        for (float[] a : cs) {
            p.setShader(new RadialGradient(a[0] - a[2] * 0.3f, a[1] - a[2] * 0.4f, a[2] * 1.4f,
                    new int[]{BUSH_LIGHT, BUSH_MID, BUSH_DARK}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(a[0], a[1], a[2], p);
        }
        p.setShader(null);
        // 덤불 위 작은 벚꽃(연분홍 점 몇 개)
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 5; i++) {
            float[] a = cs[rnd.nextInt(n)];
            float x = a[0] + (rnd.nextFloat() - 0.5f) * a[2] * 1.1f;
            float y = a[1] - a[2] * (0.1f + 0.5f * rnd.nextFloat());
            float rr = r * (0.07f + 0.03f * rnd.nextFloat());
            p.setColor(alpha(BLOOM_LIGHT, 0.95f));
            c.drawCircle(x, y, rr, p);
            p.setColor(alpha(BLOOM_HI, 0.95f));
            c.drawCircle(x - rr * 0.25f, y - rr * 0.25f, rr * 0.5f, p);
        }
    }

    // ---------------- 꽃잎 ----------------

    private static void drawPetals(Canvas c, Stage s) {
        float w = s.w, ch = s.catH, wb = s.wallBottom, u = s.u;
        if (s.thumb) {
            float[][] pts = {{0.5f, 0.2f, 0.3f}, {0.78f, 0.33f, 1.2f}, {0.62f, 0.62f, 2.2f}, {0.3f, 0.78f, 0.6f}, {0.86f, 0.84f, 1.8f}};
            for (float[] a : pts) {
                petal(c, a[0] * w, a[1] * s.h, 0.052f * w, a[2], 1f);
            }
            return;
        }
        // 하늘 5장(냥이 뒤와 말풍선, 마이크 버튼은 피한다). 움직임을 켜면 SakuraMotion 이 날리는 꽃잎을 그린다.
        float[][] sky;
        if (s.wide) {
            sky = new float[][]{{0.07f, wb - 0.45f * ch, 0.4f}, {0.10f, wb - 0.17f * ch, 2.0f}, {0.40f, wb - 0.98f * ch, 1.1f},
                    {0.435f, wb - 0.38f * ch, 2.6f}, {0.17f, wb - 0.75f * ch, 0.2f}};
        } else {
            sky = new float[][]{{0.86f, wb - 0.62f * ch, 0.5f}, {0.76f, wb - 0.36f * ch, 1.9f}, {0.94f, wb - 0.27f * ch, 2.8f},
                    {0.16f, wb - 0.56f * ch, 1.3f}, {0.27f, wb - 0.4f * ch, 0.1f}};
        }
        float size = ch * 0.021f;
        for (int i = 0; i < sky.length && !s.motion; i++) {
            petal(c, sky[i][0] * w, sky[i][1], size * (0.85f + 0.12f * (i % 3)), sky[i][2], 1f);
        }
        // 길과 잔디 9장(바닥에 누워 있어 납작하다)
        Random rnd = new Random(99);
        int count = s.wide ? 7 : 9;
        float limitX = s.wide ? s.uiX : w;
        for (int i = 0; i < count; i++) {
            for (int tries = 0; tries < 20; tries++) {
                float y = s.floorY(0.1f + 0.9f * rnd.nextFloat());
                float x = rnd.nextFloat() * limitX;
                float sc = s.floorScale(y);
                if (blocked(s, x, y, 9f * u * sc)) continue;
                petal(c, x, y, size * (0.8f + 0.3f * rnd.nextFloat()) * sc, rnd.nextFloat() * 3.1f, Math.max(0.3f, s.squash(y) * 2.2f));
                break;
            }
        }
    }

    /** 꽃잎 한 장(길쭉한 타원, 가운데가 밝다). flat 은 세로 눌림(바닥에 놓인 것) */
    private static void petal(Canvas c, float x, float y, float len, float rot, float flat) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.save();
        c.translate(x, y);
        c.rotate((float) Math.toDegrees(rot));
        c.scale(1f, Math.min(1f, flat));
        float rx = len * 0.5f, ry = len * 0.29f;
        p.setShader(new RadialGradient(-0.25f, -0.3f, 1.2f,
                new int[]{alpha(BLOOM_HI, 0.8f), alpha(PETAL, 0.7f), alpha(BLOOM_SH, 0.7f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.save();
        c.scale(rx, ry);
        c.drawCircle(0, 0, 1f, p);
        c.restore();
        c.restore();
    }
}
