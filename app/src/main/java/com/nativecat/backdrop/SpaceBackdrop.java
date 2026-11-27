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
 * 냥이 방 배경 "별빛 우주". 담당: 팀원 A
 * 벽 없이 파스텔 보라 우주 하늘과 위로 볼록한 달 표면 땅을 그린다. 하늘에는 별, 고리 행성, 초승달, 별똥별,
 * 냥이 머리 뒤의 옅은 성운을 두고, 땅에는 타원 호와 얕은 크레이터를 바닥 원근에 맞춰 깐다.
 * 가장 어두운 곳도 밝은 보라로 유지하고, 냥이 바로 뒤는 조용하게 비워 둔다.
 * 냥이 방에서 배경 움직임을 켜면 별 점 절반쯤과 네 갈래 반짝임, 별똥별은 빼고 그리고 SpaceMotion 이 반짝이게 그린다.
 */
public final class SpaceBackdrop extends Backdrop {

    private static final int SKY_TOP = 0xFF8F86C9, SKY_LOW = 0xFFCFC8EE;
    private static final int NEBULA = 0xFFE3DDF7;
    static final int CREAM = 0xFFFFF1B8;  // 별빛 색(SpaceMotion 도 쓴다)
    private static final int CREAM_DEEP = 0xFFF1D98F;
    private static final int GROUND_FAR = 0xFFCFCBE8, GROUND_NEAR = 0xFFB2ADD6;
    private static final int CRATER = 0xFFA9A4CF, CRATER_LIT = 0xFFE3DFF3;
    private static final int PLANET_LIT = 0xFFD9F6EB, PLANET = 0xFF9EDFC8, PLANET_DARK = 0xFF79BCA8;
    private static final int RIM = 0xFFF2EEFC;

    @Override
    public int baseColor() {
        return 0xFFB4ADDB;
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    public Motion motion(Stage s) {
        return new SpaceMotion(s);
    }

    /**
     * 하늘에 놓을 것의 자리: 고리 행성, 초승달, 별똥별, 별 점, 네 갈래 반짝임.
     * 멈춘 그림(draw)과 움직임 층(SpaceMotion)이 같은 자리에 그리도록 여기서 한 번에 정한다.
     */
    static final class Sky {
        final float hy;                    // 가운데 지평선 높이
        final float pr, px, py;            // 고리 행성 반지름과 가운데
        final float mx, my, mr;            // 초승달
        final boolean moon, shoot;         // 초승달과 별똥별을 그리는지(세로 화면만)
        final float sx1, sy1, sx2, sy2;    // 멈춘 별똥별의 꼬리와 머리
        final int n;                       // 별 점 수
        final float[] starX, starY, starR, starA;
        final boolean[] twinkle;           // 움직임 층이 반짝이게 그리는 별 점(맨 위 글자 칸의 옅은 점은 빼고 절반쯤)
        final float[][] sparkles;          // 네 갈래 반짝임 {x, y, 반지름, 알파}

        Sky(Stage s) {
            float wb = s.wallBottom, u = s.u;
            float catR = 0.45f * s.catH;   // 냥이 바로 뒤 조용한 구역의 반폭
            float catTop = s.feetY - s.catH;
            hy = wb - 0.012f * s.catH;
            float minWH = Math.min(s.w, s.h);
            pr = (s.thumb ? 0.135f : s.wide ? 0.06f : 0.07f) * minWH;
            if (s.thumb) {
                px = s.w * 0.58f;
                py = wb * 0.34f;
            } else if (s.wide) {
                px = s.uiX * 0.84f;
                py = wb * 0.46f;
            } else {
                px = s.w * 0.83f;
                py = wb * 0.50f;
            }
            mx = s.w * 0.20f;
            my = wb * 0.70f;
            mr = 0.040f * s.w;
            moon = !s.wide && !s.thumb;
            shoot = !s.wide && !s.thumb;
            sx1 = s.w * 0.93f;
            sy1 = wb * 0.345f;
            sx2 = s.w * 0.75f;
            sy2 = wb * 0.415f;

            Random rnd = new Random(2611);
            int want = s.thumb ? 6 : 30;
            float topBand = 0.30f * wb;      // 위 약 25% UI 칸: 아주 연한 점만
            float xMax = s.wide ? s.uiX * 1.02f : s.w;
            int made = 0;
            starX = new float[want];
            starY = new float[want];
            starR = new float[want];
            starA = new float[want];
            twinkle = new boolean[want];
            for (int tries = 0; tries < 900 && made < want; tries++) {
                float x = (0.03f + 0.94f * rnd.nextFloat()) * xMax;
                float y = (0.03f + 0.90f * rnd.nextFloat()) * (hy - 10 * u);
                if (s.thumb) {
                    x = (0.14f + 0.72f * rnd.nextFloat()) * s.w;
                    y = (0.14f + 0.62f * rnd.nextFloat()) * s.h;
                }
                float rr = (1.1f + 1.5f * rnd.nextFloat()) * u;
                float a = 0.50f + 0.40f * rnd.nextFloat();
                if (s.thumb) {
                    rr = (3.2f + 2.2f * rnd.nextFloat()) * u;   // 작은 칸에서도 보이게 크고 또렷하게
                    a = 0.85f + 0.15f * rnd.nextFloat();
                } else if (y < topBand) {
                    rr = (0.9f + 0.6f * rnd.nextFloat()) * u;
                    a = 0.25f + 0.15f * rnd.nextFloat();
                }
                if (Math.abs(x - s.catX) < catR + 6 * u && y > catTop - 0.1f * s.catH && y < wb) continue;
                if (!s.wide && !s.thumb && ((x < 0.24f * s.w && y > 0.74f * wb) || (x > 0.76f * s.w && y > 0.88f * wb))) continue;
                boolean crowded = false;
                for (int k = 0; k < made; k++) {
                    if (dist(x, y, starX[k], starY[k]) < 0.085f * minWH) crowded = true;
                }
                if (crowded) continue;
                if (dist(x, y, px, py) < pr * 2.6f) continue;
                if (moon && dist(x, y, mx, my) < mr * 2.4f) continue;
                if (shoot && nearSegment(x, y, sx1, sy1, sx2, sy2, 22 * u)) continue;
                if (s.thumb && dist(x, y, s.w * 0.5f, s.h * 0.35f) < s.w * 0.14f) continue;
                starX[made] = x;
                starY[made] = y;
                starR[made] = rr;
                starA[made] = a;
                twinkle[made] = !s.thumb && y >= topBand && Motion.rand(made, 7) < 0.5f;
                made++;
            }
            n = made;

            if (s.thumb) {
                sparkles = new float[][]{{s.w * 0.23f, s.h * 0.20f, 18 * u, 0.95f}, {s.w * 0.33f, s.h * 0.50f, 12 * u, 0.9f}};
            } else if (s.wide) {
                sparkles = new float[][]{{s.w * 0.27f, wb * 0.20f, 9 * u, 0.9f}, {s.w * 0.065f, wb * 0.64f, 7 * u, 0.85f}};
            } else {
                sparkles = new float[][]{{s.w * 0.10f, wb * 0.40f, 10 * u, 0.95f}, {s.w * 0.245f, wb * 0.44f, 6 * u, 0.8f},
                        {s.w * 0.945f, wb * 0.715f, 8 * u, 0.9f}, {s.w * 0.875f, wb * 0.84f, 6 * u, 0.8f},
                        {s.w * 0.36f, wb * 0.27f, 5 * u, 0.5f}};
            }
        }
    }

    @Override
    public void draw(Canvas c, Stage s) {
        float wb = s.wallBottom;
        float u = s.u;
        float bigR = (s.wide ? 2.5f : 2.3f) * s.w;  // 지평선 원호의 반지름(완만한 곡률)
        Sky k = new Sky(s);
        float hy = k.hy;                            // 가운데 지평선 높이

        // ---------- 하늘 ----------
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, 0, wb, new int[]{SKY_TOP, mix(SKY_TOP, SKY_LOW, 0.55f), SKY_LOW},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, s.w, s.h, p);
        // 왼쪽 위에서 오는 빛(하늘을 살짝 밝게)
        p.setShader(new RadialGradient(s.w * 0.12f, -0.05f * wb, s.w * 1.0f,
                new int[]{alpha(0xFFB9B1E4, 0.5f), alpha(0xFFB9B1E4, 0.18f), alpha(0xFFB9B1E4, 0f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, s.w, wb, p);
        p.setShader(null);

        // 옅은 구름 성운(은하수처럼 진하지 않게, 아주 연한 얼룩 둘)
        softBlob(c, s.w * 0.86f, wb * 0.20f, s.w * 0.55f, s.w * 0.17f, -12f, 0xFFB4ABE0, 0.22f);
        softBlob(c, s.w * 0.10f, wb * 0.66f, s.w * 0.50f, s.w * 0.15f, 14f, 0xFFD8D1F3, 0.20f);

        // 냥이 머리 뒤 성운(테두리가 묻히지 않게 받쳐 준다)
        float nr = Math.max(0.58f * s.catH, 0.40f * s.w);
        p.setShader(new RadialGradient(s.catX, s.feetY - 0.50f * s.catH, nr,
                new int[]{alpha(NEBULA, 0.60f), alpha(NEBULA, 0.42f), alpha(NEBULA, 0.14f), alpha(NEBULA, 0f)},
                new float[]{0f, 0.45f, 0.8f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(s.catX, s.feetY - 0.50f * s.catH, nr, p);
        p.setShader(null);

        // ---------- 별 점(움직임을 켜면 반짝이는 별은 SpaceMotion 이 그린다) ----------
        for (int i = 0; i < k.n; i++) {
            if (s.motion && k.twinkle[i]) continue;
            star(c, k.starX[i], k.starY[i], k.starR[i], k.starA[i], u);
        }
        // 아래 땅 그림은 처음부터 별 점을 칠한 붓(p)으로 그려 와서 마지막 별 점의 알파가 곱해져 있다. 그 모습 그대로 둔다.
        if (k.n > 0) p.setColor(alpha(CREAM, k.starA[k.n - 1]));

        // ---------- 네 갈래 반짝임(움직임을 켜면 SpaceMotion 이 커졌다 작아지게 그린다) ----------
        if (!s.motion) {
            for (float[] q : k.sparkles) sparkle(c, q[0], q[1], q[2], q[3]);
        }

        // ---------- 별똥별(오른쪽 위, 알파 0.5. 움직임을 켜면 가끔 지나가는 별똥별로 바뀐다) ----------
        if (k.shoot && !s.motion) {
            Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
            sp.setStrokeCap(Paint.Cap.ROUND);
            sp.setStyle(Paint.Style.STROKE);
            sp.setStrokeWidth(2.4f * u);
            sp.setShader(new LinearGradient(k.sx1, k.sy1, k.sx2, k.sy2,
                    new int[]{alpha(CREAM, 0f), alpha(CREAM, 0.5f)}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            c.drawLine(k.sx1, k.sy1, k.sx2, k.sy2, sp);
            sp.setShader(null);
            sp.setStyle(Paint.Style.FILL);
            sp.setShader(new RadialGradient(k.sx2, k.sy2, 7 * u,
                    new int[]{alpha(CREAM, 0.7f), alpha(CREAM, 0f)}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(k.sx2, k.sy2, 7 * u, sp);
        }

        // ---------- 초승달 ----------
        if (k.moon) {
            crescent(c, k.mx, k.my, k.mr, u);
        }

        // ---------- 고리 행성 ----------
        ringPlanet(c, k.px, k.py, k.pr, u);

        // ---------- 달 표면 땅(위로 볼록한 큰 원호) ----------
        float gcx = s.catX, gcy = hy + bigR;
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, hy, 0, s.h, new int[]{GROUND_FAR, mix(GROUND_FAR, GROUND_NEAR, 0.6f), GROUND_NEAR},
                new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(gcx, gcy, bigR, p);
        p.setShader(null);

        Path groundClip = new Path();
        groundClip.addCircle(gcx, gcy, bigR, Path.Direction.CW);
        c.save();
        c.clipPath(groundClip);

        // 왼쪽 위 빛이 땅을 옅게 밝힘, 오른쪽 아래는 살짝 가라앉음
        p.setShader(new RadialGradient(s.w * 0.15f, hy, s.w * 1.1f,
                new int[]{alpha(CRATER_LIT, 0.42f), alpha(CRATER_LIT, 0.14f), alpha(CRATER_LIT, 0f)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, hy - 2 * u, s.w, s.h, p);
        p.setShader(new RadialGradient(s.w * 0.95f, s.h, s.w * 1.2f,
                new int[]{alpha(0xFF9F99C8, 0.30f), alpha(0xFF9F99C8, 0f)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, hy, s.w, s.h, p);
        p.setShader(null);

        // 지평선 바로 아래 먼 땅은 하늘과 이어지게 한 겹 옅은 안개
        p.setShader(new LinearGradient(0, hy, 0, hy + 0.10f * s.catH,
                new int[]{alpha(SKY_LOW, 0.55f), alpha(SKY_LOW, 0f)}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, hy, s.w, hy + 0.10f * s.catH, p);
        p.setShader(null);

        // 바닥 타원 호 세 줄(알파 0.12)
        Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(1.6f * u);
        int arcCol = 0xFF6F68A8;
        float[] arcA = {0.12f, 0.10f, 0.08f};
        float[] arcDy = s.thumb ? new float[]{0.28f, 0.52f} : new float[]{0.34f, 0.62f, 0.98f};
        float[] arcRx = s.thumb ? new float[]{0.9f, 1.3f} : new float[]{0.95f, 1.15f, 1.35f};
        for (int i = 0; i < arcDy.length; i++) {
            float ay = s.feetY + arcDy[i] * (s.h - s.feetY) * (s.thumb ? 1.0f : 0.8f);
            float rx = arcRx[i] * s.w * (s.wide ? 0.62f : 1.0f);
            float ry = rx * s.squash(ay);
            float acx = s.catX + (i == 1 ? 0.10f * s.w : -0.06f * s.w);
            arc.setColor(alpha(arcCol, arcA[Math.min(i, 2)]));
            c.drawOval(new RectF(acx - rx, ay - ry, acx + rx, ay + ry), arc);
        }

        // 길쭉한 폰은 아래 바닥이 길어서 아주 옅은 호를 한 줄 더 둔다
        if (!s.thumb && !s.wide && (s.h - s.feetY) / s.catH > 1.5f) {
            arc.setColor(alpha(arcCol, 0.10f));
            float ay = s.feetY + 0.92f * (s.h - s.feetY);
            float rx = 1.5f * s.w;
            float ry = rx * s.squash(ay);
            c.drawOval(new RectF(s.catX + 0.05f * s.w - rx, ay - ry, s.catX + 0.05f * s.w + rx, ay + ry), arc);
        }

        // 크레이터 (catH 단위 위치: 냥이 가운데 x 와 발 y 에서)
        if (s.thumb) {
            crater(c, s, s.w * 0.22f, s.h * 0.90f, s.w * 0.15f);
            crater(c, s, s.w * 0.80f, s.h * 0.82f, s.w * 0.12f);
        } else if (s.wide) {
            // 가로 화면: 오른쪽 반은 글과 버튼이 덮으므로 왼쪽 반 빈 바닥에만
            crater(c, s, s.catX - 0.345f * s.catH, s.feetY + 0.23f * s.catH, 0.17f * s.catH);
            crater(c, s, s.catX + 0.13f * s.catH, s.feetY + 0.29f * s.catH, 0.125f * s.catH);
            crater(c, s, s.catX - 0.50f * s.catH, s.feetY - 0.09f * s.catH, 0.07f * s.catH);
        } else {
            // 세로 화면: 이름 판 양옆과 큰 버튼 아래 빈 바닥
            crater(c, s, s.catX - 0.655f * s.catH, s.feetY + 0.25f * s.catH, 0.105f * s.catH);
            crater(c, s, s.catX + 0.64f * s.catH, s.feetY + 0.27f * s.catH, 0.092f * s.catH);
            crater(c, s, s.catX - 0.60f * s.catH, s.feetY + 1.08f * s.catH, 0.11f * s.catH);
            crater(c, s, s.catX + 0.56f * s.catH, s.feetY + 1.02f * s.catH, 0.085f * s.catH);
            // 길쭉한 폰은 판과 버튼 사이 바닥이 길어지므로 크레이터를 더 둔다
            if ((s.h - s.feetY) / s.catH > 1.5f) {
                crater(c, s, s.catX - 0.20f * s.catH, s.feetY + 0.64f * s.catH, 0.17f * s.catH);
                crater(c, s, s.catX + 0.34f * s.catH, s.feetY + 0.95f * s.catH, 0.14f * s.catH);
                crater(c, s, s.catX - 0.40f * s.catH, s.feetY + 1.25f * s.catH, 0.11f * s.catH);
                crater(c, s, s.catX + 0.08f * s.catH, s.feetY + 1.80f * s.catH, 0.16f * s.catH);
            }
        }
        c.restore();

        // 지평선의 림라이트와 은은한 후광
        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(16 * u);
        rim.setShader(new LinearGradient(0, 0, s.w, 0, new int[]{alpha(RIM, 0.16f), alpha(RIM, 0.10f), alpha(RIM, 0.04f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(gcx, gcy, bigR + 6 * u, rim);
        rim.setStrokeWidth(6 * u);
        rim.setShader(new LinearGradient(0, 0, s.w, 0, new int[]{alpha(RIM, 0.30f), alpha(RIM, 0.24f), alpha(RIM, 0.12f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(gcx, gcy, bigR + 1 * u, rim);
        rim.setStrokeWidth(1.6f * u);
        rim.setShader(new LinearGradient(0, 0, s.w, 0, new int[]{alpha(RIM, 0.55f), alpha(RIM, 0.42f), alpha(RIM, 0.22f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(gcx, gcy, bigR, rim);
    }

    // ---------------- 그리기 도움 ----------------

    private static float dist(float x1, float y1, float x2, float y2) {
        float dx = x1 - x2, dy = y1 - y2;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** 점이 선분에서 d 안에 있는지 */
    private static boolean nearSegment(float x, float y, float x1, float y1, float x2, float y2, float d) {
        float vx = x2 - x1, vy = y2 - y1;
        float t = ((x - x1) * vx + (y - y1) * vy) / (vx * vx + vy * vy);
        t = Math.max(0f, Math.min(1f, t));
        return dist(x, y, x1 + vx * t, y1 + vy * t) < d;
    }

    /** 별 점 하나. 큰 별은 둘레에 옅은 빛무리를 두른다(빛무리 알파는 0.35a 에 칠 색 알파 a 가 한 번 더 곱해진다). */
    private static void star(Canvas c, float x, float y, float rr, float a, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(alpha(CREAM, a));
        c.drawCircle(x, y, rr, p);
        if (rr > 2.0f * u) {
            p.setShader(new RadialGradient(x, y, rr * 3.2f, new int[]{alpha(CREAM, 0.35f * a), alpha(CREAM, 0f)},
                    new float[]{0f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, rr * 3.2f, p);
        }
    }

    /** 가장자리가 부드러운 옅은 얼룩(기울어진 타원 그라디언트) */
    private static void softBlob(Canvas c, float cx, float cy, float rx, float ry, float deg, int color, float a) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(0, 0, 1f, new int[]{alpha(color, a), alpha(color, a * 0.5f), alpha(color, 0f)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.save();
        c.translate(cx, cy);
        c.rotate(deg);
        c.scale(rx, ry);
        c.drawCircle(0, 0, 1f, p);
        c.restore();
    }

    /** 네 갈래 반짝임 */
    private static void sparkle(Canvas c, float x, float y, float r, float a) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(x, y, r * 1.9f, new int[]{alpha(CREAM, 0.40f * a), alpha(CREAM, 0f)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r * 1.9f, p);
        p.setShader(null);
        float k = r * 0.14f;
        Path path = new Path();
        path.moveTo(x, y - r);
        path.quadTo(x + k, y - k, x + r, y);
        path.quadTo(x + k, y + k, x, y + r);
        path.quadTo(x - k, y + k, x - r, y);
        path.quadTo(x - k, y - k, x, y - r);
        path.close();
        p.setColor(alpha(CREAM, 0.95f * a));
        c.drawPath(path, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, r * 0.08f));
        p.setColor(alpha(LINE, 0.12f * a));
        c.drawPath(path, p);
    }

    /** 초승달(왼쪽이 빛을 받는다) */
    private static void crescent(Canvas c, float cx, float cy, float r, float u) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(cx, cy, r * 2.4f, new int[]{alpha(CREAM, 0.34f), alpha(CREAM, 0f)},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r * 2.4f, p);
        p.setShader(null);
        Path moon = new Path();
        moon.addCircle(cx, cy, r, Path.Direction.CW);
        Path cut = new Path();
        cut.addCircle(cx + r * 0.52f, cy - r * 0.12f, r * 0.86f, Path.Direction.CW);
        moon.op(cut, Path.Op.DIFFERENCE);
        p.setShader(new LinearGradient(cx - r, cy - r, cx + r * 0.4f, cy + r,
                new int[]{0xFFFFF8D8, CREAM, CREAM_DEEP}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(moon, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * u);
        p.setColor(alpha(LINE, 0.20f));
        c.drawPath(moon, p);
    }

    /** 고리 행성: 고리 뒤쪽 반, 행성, 고리 앞쪽 반 순서 */
    private static void ringPlanet(Canvas c, float x, float y, float r, float u) {
        float tilt = -16f;
        RectF ringA = new RectF(-1.78f * r, -0.40f * r, 1.78f * r, 0.40f * r);
        RectF ringB = new RectF(-1.98f * r, -0.45f * r, 1.98f * r, 0.45f * r);
        Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
        rp.setStyle(Paint.Style.STROKE);
        rp.setStrokeCap(Paint.Cap.ROUND);

        // 그림자 흔적(행성 오른쪽 아래로 아주 연하게)
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(x + r * 0.25f, y + r * 0.3f, r * 1.7f,
                new int[]{alpha(0xFF6F68A8, 0.18f), alpha(0xFF6F68A8, 0f)}, new float[]{0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(x + r * 0.25f, y + r * 0.3f, r * 1.7f, p);
        p.setShader(null);

        c.save();
        c.translate(x, y);
        c.rotate(tilt);
        rp.setStrokeWidth(Math.max(2.4f * u, r * 0.09f));
        rp.setColor(alpha(CREAM, 0.80f));
        c.drawArc(ringA, 180f, 180f, false, rp);
        rp.setStrokeWidth(Math.max(1.4f * u, r * 0.045f));
        rp.setColor(alpha(CREAM, 0.50f));
        c.drawArc(ringB, 180f, 180f, false, rp);
        c.restore();

        // 행성 본체
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(x - r * 0.38f, y - r * 0.42f, r * 1.6f,
                new int[]{PLANET_LIT, PLANET, PLANET_DARK}, new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
        // 둥근 줄무늬 한 줄(원 안으로 잘라서)
        c.save();
        Path clip = new Path();
        clip.addCircle(x, y, r, Path.Direction.CW);
        c.clipPath(clip);
        p.setColor(alpha(0xFF6FB89F, 0.22f));
        c.drawOval(new RectF(x - r * 1.2f, y + r * 0.05f, x + r * 1.2f, y + r * 0.35f), p);
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.1f * u, r * 0.03f));
        p.setColor(alpha(LINE, 0.22f));
        c.drawCircle(x, y, r, p);
        // 림라이트 한 줄(왼쪽 위 가장자리)
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.8f * u, r * 0.055f));
        p.setColor(alpha(0xFFF7FFFB, 0.85f));
        c.drawArc(new RectF(x - r * 0.93f, y - r * 0.93f, x + r * 0.93f, y + r * 0.93f), 195f, 80f, false, p);

        c.save();
        c.translate(x, y);
        c.rotate(tilt);
        rp.setStrokeWidth(Math.max(2.4f * u, r * 0.09f));
        rp.setColor(alpha(CREAM, 0.88f));
        c.drawArc(ringA, 0f, 180f, false, rp);
        rp.setStrokeWidth(Math.max(1.4f * u, r * 0.045f));
        rp.setColor(alpha(CREAM, 0.55f));
        c.drawArc(ringB, 0f, 180f, false, rp);
        // 고리 앞쪽 가장자리에 옅은 갈색 윤곽
        rp.setStrokeWidth(Math.max(0.9f * u, r * 0.02f));
        rp.setColor(alpha(LINE, 0.14f));
        c.drawArc(new RectF(ringA.left, ringA.top + r * 0.045f, ringA.right, ringA.bottom + r * 0.045f), 0f, 180f, false, rp);
        c.restore();
    }

    /** 얕은 크레이터: 바닥 원근에 맞춘 타원(위쪽 안쪽은 그늘, 아래쪽 안쪽 가장자리는 빛) */
    private static void crater(Canvas c, Stage s, float cx, float cy, float rx) {
        if (rx <= 0) return;
        float ry = Math.max(rx * s.squash(cy), 0.9f * s.u);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF outer = new RectF(cx - rx, cy - ry, cx + rx, cy + ry);
        // 안쪽: 위는 그늘, 아래로 갈수록 옅어지고 아래 가장자리에 빛이 든다
        p.setShader(new LinearGradient(0, cy - ry, 0, cy + ry,
                new int[]{alpha(CRATER, 0.42f), alpha(CRATER, 0.26f), alpha(CRATER_LIT, 0.35f)},
                new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
        c.drawOval(outer, p);
        p.setShader(null);
        // 둘레 윤곽
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.2f * s.u);
        p.setColor(alpha(LINE, 0.15f));
        c.drawOval(outer, p);
        // 위쪽 둑(그늘진 쪽 윤곽을 한 번 더)
        p.setStrokeWidth(1.8f * s.u);
        p.setColor(alpha(0xFF8E88BE, 0.22f));
        c.drawArc(outer, 185f, 170f, false, p);
        // 아래쪽 바깥 가장자리의 옅은 빛
        p.setStrokeWidth(1.4f * s.u);
        p.setColor(alpha(CRATER_LIT, 0.25f));
        c.drawArc(new RectF(cx - rx - 1.4f * s.u, cy - ry - 1.4f * s.u, cx + rx + 1.4f * s.u, cy + ry + 1.4f * s.u),
                20f, 100f, false, p);
    }
}
