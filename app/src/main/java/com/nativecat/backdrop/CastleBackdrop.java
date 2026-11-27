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
 * 냥이 방 배경 "중세 판타지". 담당: 팀원 A
 * 밝은 돌벽 홀. 왼쪽 벽에 먼 성탑이 보이는 아치 창과 바닥으로 번지는 빛, 오른쪽 벽에 제비 꼬리 현수막(세로 화면은 횃불 하나 더),
 * 바닥은 큰 돌판과 소실점으로 좁아지는 붉은 카펫 길. 냥이 바로 뒤는 돌 이음선만 둔다.
 * 냥이 방에서 배경 움직임을 켜면 횃불은 빼고 그리고, CastleMotion 이 일렁이는 횃불과 창빛 속 먼지를 그린다.
 */
public final class CastleBackdrop extends Backdrop {

    private static final int WALL_TOP = 0xFFD9D2C9, WALL_LOW = 0xFFC8BFB5, BASE = 0xFFBDB4AA,
            FLOOR_FAR = 0xFFCDBFAE, FLOOR_NEAR = 0xFFBDAE9C, PLATE = 0xFFC6BDB3,
            CARPET = 0xFFD9A0A6, TRIM = 0xFFF1D9A8,
            SKY_TOP = 0xFFCFE3EE, SKY_LOW = 0xFFEAF2F6, TOWER = 0xFFAFC0CE, HILL = 0xFFC3D3CC,
            CLOTH = 0xFFB97A80, CLOTH_LOW = 0xFFA96A72, IRON = 0xFFA08C7A;
    // 불꽃과 불빛 색(CastleMotion 도 쓴다)
    static final int FLAME = 0xFFFFC978, FLAME_IN = 0xFFFFE9B8, GLOW = 0xFFFFD890;

    @Override
    public int baseColor() {
        return 0xFFD0C8BE;
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    public Motion motion(Stage s) {
        return new CastleMotion(s);
    }

    /** 창, 현수막, 횃불 자리(고양이 키 ch 와 벽 밑 wb 기준). 멈춘 그림과 움직임 층(CastleMotion)이 같이 쓴다. */
    static final class Hall {
        final float wx0, wx1, wTop, wBot, bx0, bx1, bTop, bBot, frame;
        final boolean torch;               // 횃불(세로 화면만)
        final float tx, ty, q;             // 횃불 불꽃 아래 가운데와 폭 단위

        Hall(Stage s) {
            final float w = s.w, h = s.h, u = s.u, wb = s.wallBottom, ch = s.catH;
            if (s.thumb) {
                wx0 = w * 0.15f;
                wx1 = w * 0.45f;
                wTop = h * 0.15f;
                wBot = wb - h * 0.12f;
                bx0 = w * 0.68f;
                bx1 = w * 0.85f;
                bTop = h * 0.11f;
                bBot = h * 0.46f;
                frame = Math.max(3f, 0.045f * ch);
            } else {
                float cx = s.wide ? s.catX - 0.46f * ch : s.catX - 0.43f * ch, ww = 0.20f * ch;
                float shiftX = Math.max(0f, 74f * u - (cx - ww / 2f));
                wx0 = cx - ww / 2f + shiftX;
                wx1 = cx + ww / 2f + shiftX;
                wTop = Math.max(h * 0.185f, wb - 1.12f * ch);
                wBot = wb - 0.48f * ch;
                bx0 = s.catX + 0.50f * ch;
                bx1 = bx0 + 0.17f * ch;
                bTop = Math.max(s.wide ? h * 0.26f : h * 0.06f, wb - 1.04f * ch);
                bBot = bTop + 0.49f * ch;
                frame = 0.034f * ch;
            }
            torch = !s.wide && !s.thumb;
            tx = s.catX + 0.36f * ch;
            ty = wb - 0.70f * ch;
            q = 0.062f * ch;
        }
    }

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    private static Paint stroke(float width, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color);
        return p;
    }

    private static Paint grad(Shader sh) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(sh);
        return p;
    }

    private static Path arch(float x0, float x1, float top, float bot) {
        float r = (x1 - x0) / 2f;
        Path path = new Path();
        path.moveTo(x0, bot);
        path.lineTo(x0, top + r);
        path.arcTo(new RectF(x0, top, x1, top + 2 * r), 180f, 180f);
        path.lineTo(x1, bot);
        path.close();
        return path;
    }

    @Override
    public void draw(Canvas c, Stage s) {
        final float w = s.w, h = s.h, u = s.u, wb = s.wallBottom, ch = s.catH;
        final float lw = Math.max(1f, 1.2f * u);
        final boolean thumb = s.thumb;

        // 창, 현수막, 횃불 자리
        Hall hall = new Hall(s);
        float wx0 = hall.wx0, wx1 = hall.wx1, wTop = hall.wTop, wBot = hall.wBot, bx0 = hall.bx0, bx1 = hall.bx1,
                bTop = hall.bTop, bBot = hall.bBot;
        float frame = hall.frame;

        // ---- 돌벽 ----
        c.drawRect(0, 0, w, wb + 1, grad(new LinearGradient(0, 0, 0, wb, WALL_TOP, WALL_LOW, Shader.TileMode.CLAMP)));

        int rows = thumb ? 4 : 5;
        float[] rh = {1.0f, 1.2f, 0.9f, 1.1f, 0.95f};
        float sum = 0;
        for (int i = 0; i < rows; i++) sum += rh[i];
        float[] ry = new float[rows + 1];
        for (int i = 0; i < rows; i++) ry[i + 1] = ry[i] + wb * rh[i] / sum;

        Random rnd = new Random(20261127L);
        Path joints = new Path();
        Path lights = new Path();
        float qL = s.catX - 0.45f * ch, qR = s.catX + 0.45f * ch;
        Paint toneLight = fill(alpha(0xFFFFFFFF, 0.05f)), toneDark = fill(alpha(LINE, 0.025f));
        for (int r = 0; r < rows; r++) {
            float rowH = ry[r + 1] - ry[r];
            float x = -rnd.nextFloat() * rowH * 1.6f;
            while (x < w) {
                float bw = rowH * (1.5f + rnd.nextFloat() * 0.8f);
                int tone = rnd.nextInt(3);
                float xa = Math.max(0, x), xb = Math.min(w, x + bw);
                boolean quiet = xb > qL && xa < qR;
                if (!quiet && xb > xa && tone != 0) {
                    c.drawRect(xa, ry[r], xb, ry[r + 1], tone == 1 ? toneLight : toneDark);
                }
                if (x + bw > 0 && x + bw < w) {
                    joints.moveTo(x + bw, ry[r]);
                    joints.lineTo(x + bw, ry[r + 1]);
                    lights.moveTo(x + bw + lw, ry[r]);
                    lights.lineTo(x + bw + lw, ry[r + 1]);
                }
                x += bw;
            }
            if (r > 0) {
                joints.moveTo(0, ry[r]);
                joints.lineTo(w, ry[r]);
                lights.moveTo(0, ry[r] + lw);
                lights.lineTo(w, ry[r] + lw);
            }
        }
        c.drawPath(lights, stroke(lw, alpha(0xFFFFFFFF, 0.20f)));
        c.drawPath(joints, stroke(lw, alpha(LINE, 0.07f)));

        // 위쪽을 살짝 눌러 홀의 높이를 낸다
        c.drawRect(0, 0, w, wb * 0.3f, grad(new LinearGradient(0, 0, 0, wb * 0.3f,
                alpha(LINE, 0.04f), alpha(LINE, 0f), Shader.TileMode.CLAMP)));
        // 왼쪽 위에서 오는 따뜻한 빛
        c.drawRect(0, 0, w, wb, grad(new LinearGradient(0, 0, w * 0.8f, wb,
                alpha(0xFFFFE6BE, 0.42f), alpha(0xFFFFE6BE, 0f), Shader.TileMode.CLAMP)));

        // ---- 창 ----
        float wcx = (wx0 + wx1) / 2f, wcy = (wTop + wBot) / 2f;
        // 창 둘레의 은은한 빛 번짐
        c.drawCircle(wcx, wcy, 1.1f * ch, grad(new RadialGradient(wcx, wcy, 1.1f * ch,
                new int[]{alpha(0xFFFFFFFF, 0.16f), alpha(0xFFFFFFFF, 0f)}, null, Shader.TileMode.CLAMP)));
        // 창에서 바닥으로 내려오는 빛줄기(벽 부분)
        Path beam = new Path();
        beam.moveTo(wx0, wBot);
        beam.lineTo(wx1, wBot);
        beam.lineTo(wx1, wb);
        beam.lineTo(wx0, wb);
        beam.close();
        float bwid = wx1 - wx0;
        c.drawPath(beam, grad(new LinearGradient(0, wBot, 0, wb,
                alpha(0xFFFFF4DC, 0.08f), alpha(0xFFFFF4DC, 0.02f), Shader.TileMode.CLAMP)));
        // 빛줄기 가장자리를 풀어 경계를 없앤다
        c.drawRect(wx0 - bwid * 0.3f, wBot, wx1 + bwid * 0.3f, wb, grad(new LinearGradient(wx0 - bwid * 0.3f, 0, wx1 + bwid * 0.3f, 0,
                new int[]{alpha(0xFFFFF4DC, 0f), alpha(0xFFFFF4DC, 0.05f), alpha(0xFFFFF4DC, 0f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP)));

        drawWindow(c, wx0, wx1, wTop, wBot, frame, lw);
        drawBanner(c, bx0, bx1, bTop, bBot, lw);

        // 횃불(세로 화면만). 움직임을 켜면 CastleMotion 이 일렁이게 그린다.
        if (hall.torch && !s.motion) {
            drawTorch(c, hall.tx, hall.ty, hall.q, ch, lw);
        }

        // ---- 걸레받이 ----
        float bh = Math.max(4f, 9f * u);
        c.drawRect(0, wb - bh, w, wb + 1, grad(new LinearGradient(0, wb - bh, 0, wb, PLATE, BASE, Shader.TileMode.CLAMP)));
        c.drawRect(0, wb - bh, w, wb - bh + lw, fill(alpha(0xFFFFFFFF, 0.35f)));
        c.drawRect(0, wb - bh - lw * 0.5f, w, wb - bh + lw * 0.5f, fill(alpha(LINE, 0.12f)));

        // ---- 돌 바닥 ----
        c.drawRect(0, wb, w, h, grad(new LinearGradient(0, wb, 0, h, FLOOR_FAR, FLOOR_NEAR, Shader.TileMode.CLAMP)));

        float[] ts = thumb ? new float[]{0f, 0.35f, 0.7f, 1f} : new float[]{0f, 0.12f, 0.28f, 0.48f, 0.72f, 1f};
        float slab = 0.42f * ch;
        Path fl = new Path();
        Path fh = new Path();
        for (int i = 0; i < ts.length - 1; i++) {
            float ya = s.floorY(ts[i]), yb = s.floorY(ts[i + 1]);
            float off = (i % 2 == 0) ? 0f : 0.5f;
            for (int k = -12; k <= 12; k++) {
                float xw = s.vpX + (k + off) * slab;
                float xa = s.floorX(xw, ya), xb = s.floorX(xw, yb);
                if ((xa < -50 && xb < -50) || (xa > w + 50 && xb > w + 50)) continue;
                fl.moveTo(xa, ya);
                fl.lineTo(xb, yb);
            }
            if (i > 0) {
                fl.moveTo(0, ya);
                fl.lineTo(w, ya);
                fh.moveTo(0, ya + lw);
                fh.lineTo(w, ya + lw);
            }
        }
        c.drawPath(fh, stroke(lw, alpha(0xFFFFFFFF, 0.16f)));
        c.drawPath(fl, stroke(lw, alpha(LINE, 0.10f)));

        // 벽 밑 그늘
        float ao = Math.max(8f, 0.1f * ch);
        c.drawRect(0, wb, w, wb + ao, grad(new LinearGradient(0, wb, 0, wb + ao,
                alpha(LINE, 0.12f), alpha(LINE, 0f), Shader.TileMode.CLAMP)));

        // 냥이 둘레 바닥을 따뜻하게(알파 낮게, 큰 단색 면이 되지 않게)
        {
            float wy = s.floorY(0.2f), wr = 0.9f * ch;
            c.save();
            c.translate(0, wy);
            c.scale(1f, Math.max(0.3f, s.squash(wy) * 1.6f));
            c.drawCircle(s.catX, 0, wr, grad(new RadialGradient(s.catX, 0, wr,
                    alpha(0xFFFFE9C4, 0.18f), alpha(0xFFFFE9C4, 0f), Shader.TileMode.CLAMP)));
            c.restore();
        }

        // 창에서 바닥에 떨어진 빛 웅덩이(왼쪽): 눌린 타원 그라디언트로 경계 없이
        {
            float py = s.floorY(thumb ? 0.18f : 0.2f);
            float pxc = s.floorX((wx0 + wx1) / 2f - 0.05f * ch, py);
            float pr = (thumb ? 0.55f : 0.40f) * ch;
            c.save();
            c.translate(pxc, py);
            c.scale(1f, Math.max(0.2f, s.squash(py) * 1.3f));
            c.drawCircle(0, 0, pr, grad(new RadialGradient(0, 0, pr,
                    new int[]{alpha(0xFFFFF4DC, 0.24f), alpha(0xFFFFF4DC, 0.10f), alpha(0xFFFFF4DC, 0f)},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP)));
            c.restore();
        }

        // ---- 붉은 카펫 길 ----
        float half = (thumb ? 0.62f : 0.34f) * ch;
        float trimA = thumb ? 0.76f : 0.80f, trimB = thumb ? 0.86f : 0.88f;
        float xl = s.vpX - half, xr = s.vpX + half;
        Path carpet = new Path();
        carpet.moveTo(xl, wb);
        carpet.lineTo(xr, wb);
        carpet.lineTo(s.floorX(xr, h), h);
        carpet.lineTo(s.floorX(xl, h), h);
        carpet.close();
        // 카펫 아래 옅은 그림자(오른쪽 아래로)
        c.save();
        c.translate(0.012f * ch, 0.008f * ch);
        c.drawPath(carpet, fill(alpha(0xFF6E6358, 0.16f)));
        c.restore();
        c.drawPath(carpet, grad(new LinearGradient(0, wb, 0, h, alpha(0xFFD39AA0, 0.74f), alpha(0xFFE0AAAE, 0.74f), Shader.TileMode.CLAMP)));
        // 가운데는 밝게, 가장자리는 어둡게(입체감)
        c.drawPath(carpet, grad(new LinearGradient(xl, 0, xr, 0,
                new int[]{alpha(LINE, 0.06f), alpha(0xFFFFFFFF, 0.10f), alpha(LINE, 0.06f)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP)));
        // 앞쪽(화면 아래)을 살짝 눌러 거대한 면이 되지 않게
        float press = (h - wb) * 0.25f;
        c.drawPath(carpet, grad(new LinearGradient(0, h, 0, h - press,
                alpha(LINE, 0.05f), alpha(LINE, 0f), Shader.TileMode.CLAMP)));
        // 가장자리 크림 줄
        for (int sd = -1; sd <= 1; sd += 2) {
            float o1 = half * trimA, o2 = half * trimB;
            Path band = new Path();
            band.moveTo(s.vpX + sd * o1, wb);
            band.lineTo(s.vpX + sd * o2, wb);
            band.lineTo(s.floorX(s.vpX + sd * o2, h), h);
            band.lineTo(s.floorX(s.vpX + sd * o1, h), h);
            band.close();
            c.drawPath(band, fill(alpha(TRIM, 0.85f)));
        }
        Path edge = new Path();
        edge.moveTo(xl, wb);
        edge.lineTo(s.floorX(xl, h), h);
        edge.moveTo(xr, wb);
        edge.lineTo(s.floorX(xr, h), h);
        c.drawPath(edge, stroke(lw, alpha(LINE, 0.18f)));
    }

    /** 위가 둥근 아치 창과 안에 보이는 먼 성탑 */
    private static void drawWindow(Canvas c, float x0, float x1, float top, float bot, float f, float lw) {
        float ww = x1 - x0, hh = bot - top, cx = (x0 + x1) / 2f;

        // 창턱 그림자와 턱
        c.drawRect(x0 - f * 1.6f, bot + f * 1.1f, x1 + f * 1.6f, bot + f * 2.4f,
                grad(new LinearGradient(0, bot + f * 1.1f, 0, bot + f * 2.4f, alpha(LINE, 0.16f), alpha(LINE, 0f), Shader.TileMode.CLAMP)));

        // 돌 테두리
        Path outer = arch(x0 - f, x1 + f, top - f, bot);
        c.drawPath(outer, grad(new LinearGradient(x0 - f, top - f, x1 + f, bot,
                shade(BASE, 0.28f), shade(BASE, -0.10f), Shader.TileMode.CLAMP)));

        // 하늘
        Path inner = arch(x0, x1, top, bot);
        c.save();
        c.clipPath(inner);
        c.drawRect(x0, top, x1, bot, grad(new LinearGradient(0, top, 0, bot, SKY_TOP, SKY_LOW, Shader.TileMode.CLAMP)));
        // 구름
        float cw = ww * 0.34f;
        c.drawOval(new RectF(x0 + ww * 0.12f, top + hh * 0.30f, x0 + ww * 0.12f + cw, top + hh * 0.30f + cw * 0.42f), fill(alpha(0xFFFFFFFF, 0.55f)));
        c.drawOval(new RectF(x0 + ww * 0.52f, top + hh * 0.20f, x0 + ww * 0.52f + cw * 0.8f, top + hh * 0.20f + cw * 0.34f), fill(alpha(0xFFFFFFFF, 0.45f)));
        // 먼 언덕
        Path hill = new Path();
        hill.moveTo(x0, bot);
        hill.lineTo(x0, bot - hh * 0.20f);
        hill.cubicTo(x0 + ww * 0.3f, bot - hh * 0.30f, x0 + ww * 0.6f, bot - hh * 0.12f, x1, bot - hh * 0.22f);
        hill.lineTo(x1, bot);
        hill.close();
        c.drawPath(hill, fill(alpha(HILL, 0.9f)));
        // 성탑 둘(원뿔 지붕, 작은 깃발)
        tower(c, x0 + ww * 0.30f, bot - hh * 0.10f, ww * 0.20f, hh * 0.24f, lw);
        tower(c, x0 + ww * 0.68f, bot - hh * 0.10f, ww * 0.26f, hh * 0.36f, lw);
        // 안쪽 그늘(왼쪽, 위)
        c.drawRect(x0, top, x0 + ww * 0.30f, bot, grad(new LinearGradient(x0, 0, x0 + ww * 0.30f, 0,
                alpha(LINE, 0.16f), alpha(LINE, 0f), Shader.TileMode.CLAMP)));
        c.drawRect(x0, top, x1, top + ww * 0.35f, grad(new LinearGradient(0, top, 0, top + ww * 0.35f,
                alpha(LINE, 0.12f), alpha(LINE, 0f), Shader.TileMode.CLAMP)));
        c.restore();
        // 가장자리 정리(클립의 거친 테두리를 덮는다)
        c.drawPath(inner, stroke(lw * 1.6f, shade(BASE, 0.08f)));
        c.drawPath(inner, stroke(lw, alpha(LINE, 0.22f)));

        // 아치를 이루는 쐐기돌 이음
        float r = ww / 2f, cy = top + r;
        Path vou = new Path();
        for (int i = 1; i <= 5; i++) {
            double a = Math.PI + Math.PI * i / 6.0;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            vou.moveTo(cx + r * ca, cy + r * sa);
            vou.lineTo(cx + (r + f) * ca, cy + (r + f) * sa);
        }
        c.drawPath(vou, stroke(lw, alpha(LINE, 0.14f)));
        // 옆 돌 이음
        Path side = new Path();
        for (float y = cy + hh * 0.18f; y < bot - f; y += hh * 0.20f) {
            side.moveTo(x0 - f, y);
            side.lineTo(x0, y);
            side.moveTo(x1, y + hh * 0.07f);
            side.lineTo(x1 + f, y + hh * 0.07f);
        }
        c.drawPath(side, stroke(lw, alpha(LINE, 0.12f)));
        c.drawPath(outer, stroke(lw, alpha(LINE, 0.24f)));

        // 창턱
        RectF sill = new RectF(x0 - f * 1.6f, bot, x1 + f * 1.6f, bot + f * 1.1f);
        c.drawRoundRect(sill, f * 0.3f, f * 0.3f, grad(new LinearGradient(0, sill.top, 0, sill.bottom,
                shade(BASE, 0.30f), shade(BASE, -0.04f), Shader.TileMode.CLAMP)));
        c.drawRoundRect(sill, f * 0.3f, f * 0.3f, stroke(lw, alpha(LINE, 0.24f)));
    }

    /** 먼 성탑 하나. (cx, baseY) 는 몸통 아래 가운데, bw 는 몸통 폭, bh 는 몸통 높이 */
    private static void tower(Canvas c, float cx, float baseY, float bw, float bh, float lw) {
        float l = cx - bw / 2f, r = cx + bw / 2f, top = baseY - bh;
        c.drawRect(l, top, r, baseY + bh * 0.3f, grad(new LinearGradient(l, 0, r, 0,
                shade(TOWER, 0.18f), shade(TOWER, -0.08f), Shader.TileMode.CLAMP)));
        // 몸통의 작은 창 하나
        RectF slit = new RectF(cx - bw * 0.07f, top + bh * 0.28f, cx + bw * 0.07f, top + bh * 0.50f);
        c.drawRoundRect(slit, bw * 0.07f, bw * 0.07f, fill(alpha(LINE, 0.16f)));
        // 지붕(원뿔)
        float rw = bw * 0.62f, rt = top - bw * 1.05f;
        Path roof = new Path();
        roof.moveTo(cx - rw, top);
        roof.lineTo(cx, rt);
        roof.lineTo(cx + rw, top);
        roof.close();
        c.drawPath(roof, grad(new LinearGradient(cx - rw, 0, cx + rw, 0, shade(TOWER, 0.05f), shade(TOWER, -0.18f), Shader.TileMode.CLAMP)));
        c.drawPath(roof, stroke(lw, alpha(LINE, 0.14f)));
        // 깃발
        float fl = bw * 0.42f;
        c.drawLine(cx, rt, cx, rt - fl * 1.3f, stroke(lw, alpha(LINE, 0.25f)));
        Path flag = new Path();
        flag.moveTo(cx, rt - fl * 1.3f);
        flag.lineTo(cx + fl, rt - fl * 1.0f);
        flag.lineTo(cx, rt - fl * 0.6f);
        flag.close();
        c.drawPath(flag, fill(0xFFD9A0A6));
    }

    /** 아래가 제비 꼬리 모양인 세로 현수막 */
    private static void drawBanner(Canvas c, float x0, float x1, float top, float bot, float lw) {
        float bw = x1 - x0, cx = (x0 + x1) / 2f;
        float clothTop = top + bw * 0.06f;
        float notch = bw * 0.34f;
        Path cloth = new Path();
        cloth.moveTo(x0, clothTop);
        cloth.lineTo(x1, clothTop);
        cloth.lineTo(x1, bot);
        cloth.lineTo(cx, bot - notch);
        cloth.lineTo(x0, bot);
        cloth.close();

        c.save();
        c.translate(bw * 0.07f, bw * 0.05f);
        c.drawPath(cloth, fill(alpha(0xFF6E6358, 0.12f)));
        c.restore();
        c.save();
        c.translate(bw * 0.14f, bw * 0.10f);
        c.drawPath(cloth, fill(alpha(0xFF6E6358, 0.06f)));
        c.restore();

        c.drawPath(cloth, grad(new LinearGradient(0, clothTop, 0, bot, CLOTH, CLOTH_LOW, Shader.TileMode.CLAMP)));
        // 왼쪽 위 빛, 오른쪽 그늘
        c.drawPath(cloth, grad(new LinearGradient(x0, 0, x1, 0,
                new int[]{alpha(0xFFFFFFFF, 0.18f), alpha(0xFFFFFFFF, 0f), alpha(LINE, 0.12f)}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP)));
        // 막대 아래로 천이 걸린 그늘
        c.drawRect(x0, clothTop, x1, clothTop + bw * 0.12f, grad(new LinearGradient(0, clothTop, 0, clothTop + bw * 0.12f,
                alpha(LINE, 0.10f), alpha(LINE, 0f), Shader.TileMode.CLAMP)));
        // 윗단 크림 줄
        c.drawRect(x0, clothTop + bw * 0.10f, x1, clothTop + bw * 0.16f, fill(alpha(TRIM, 0.85f)));
        // 가운데 마름모
        float dcy = clothTop + (bot - clothTop) * 0.42f;
        float dw = bw * 0.26f, dh = bw * 0.36f;
        Path dia = new Path();
        dia.moveTo(cx, dcy - dh);
        dia.lineTo(cx + dw, dcy);
        dia.lineTo(cx, dcy + dh);
        dia.lineTo(cx - dw, dcy);
        dia.close();
        c.drawPath(dia, grad(new LinearGradient(cx - dw, dcy - dh, cx + dw, dcy + dh, shade(TRIM, 0.25f), shade(TRIM, -0.06f), Shader.TileMode.CLAMP)));
        c.drawPath(dia, stroke(lw, alpha(LINE, 0.20f)));
        c.drawPath(cloth, stroke(lw, alpha(LINE, 0.24f)));

        // 막대와 끝 장식
        RectF rod = new RectF(x0 - bw * 0.14f, top, x1 + bw * 0.14f, top + bw * 0.10f);
        c.drawRoundRect(rod, bw * 0.05f, bw * 0.05f, grad(new LinearGradient(0, rod.top, 0, rod.bottom, shade(IRON, 0.25f), shade(IRON, -0.10f), Shader.TileMode.CLAMP)));
        c.drawRoundRect(rod, bw * 0.05f, bw * 0.05f, stroke(lw, alpha(LINE, 0.26f)));
        for (int sd = -1; sd <= 1; sd += 2) {
            float kx = cx + sd * (bw / 2f + bw * 0.14f);
            float ky = top + bw * 0.05f;
            c.drawCircle(kx, ky, bw * 0.065f, grad(new RadialGradient(kx - bw * 0.02f, ky - bw * 0.02f, bw * 0.09f,
                    shade(IRON, 0.4f), shade(IRON, -0.12f), Shader.TileMode.CLAMP)));
            c.drawCircle(kx, ky, bw * 0.065f, stroke(lw, alpha(LINE, 0.26f)));
        }
    }

    /** 벽 횃불 하나(불꽃, 쇠 받침, 둘레의 따뜻한 빛). q 는 폭 단위 */
    private static void drawTorch(Canvas c, float tx, float ty, float q, float ch, float lw) {
        float gr = 0.26f * ch;
        c.drawCircle(tx, ty - 0.6f * q, gr, grad(new RadialGradient(tx, ty - 0.6f * q, gr,
                new int[]{alpha(GLOW, 0.45f), alpha(GLOW, 0.16f), alpha(GLOW, 0f)}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP)));
        drawTorchBase(c, tx, ty, q, lw);

        // 불꽃
        Path fire = new Path();
        fire.moveTo(tx, ty - 1.75f * q);
        fire.cubicTo(tx + 0.62f * q, ty - 0.75f * q, tx + 0.55f * q, ty + 0.05f * q, tx, ty + 0.05f * q);
        fire.cubicTo(tx - 0.55f * q, ty + 0.05f * q, tx - 0.62f * q, ty - 0.75f * q, tx, ty - 1.75f * q);
        fire.close();
        c.drawPath(fire, grad(new LinearGradient(0, ty - 1.75f * q, 0, ty, shade(FLAME, 0.15f), 0xFFFFB45E, Shader.TileMode.CLAMP)));
        c.drawPath(fire, stroke(lw, alpha(LINE, 0.22f)));
        Path core = new Path();
        core.moveTo(tx, ty - 1.0f * q);
        core.cubicTo(tx + 0.28f * q, ty - 0.45f * q, tx + 0.26f * q, ty - 0.02f * q, tx, ty - 0.02f * q);
        core.cubicTo(tx - 0.26f * q, ty - 0.02f * q, tx - 0.28f * q, ty - 0.45f * q, tx, ty - 1.0f * q);
        core.close();
        c.drawPath(core, fill(FLAME_IN));
    }

    /** 횃불의 쇠 부분(벽에 붙는 판, 막대, 받침 컵). 움직임 층은 이것을 작은 그림으로 그려 두고 불꽃만 다시 그린다. */
    static void drawTorchBase(Canvas c, float tx, float ty, float q, float lw) {
        // 벽에 붙는 판과 막대
        RectF plate = new RectF(tx - 0.42f * q, ty + 2.1f * q, tx + 0.42f * q, ty + 2.66f * q);
        c.drawRoundRect(new RectF(tx - 0.14f * q, ty + 0.7f * q, tx + 0.14f * q, ty + 2.4f * q), 0.08f * q, 0.08f * q,
                grad(new LinearGradient(tx - 0.14f * q, 0, tx + 0.14f * q, 0, shade(IRON, 0.2f), shade(IRON, -0.12f), Shader.TileMode.CLAMP)));
        c.drawRoundRect(plate, 0.1f * q, 0.1f * q, fill(shade(IRON, -0.05f)));
        c.drawRoundRect(plate, 0.1f * q, 0.1f * q, stroke(lw, alpha(LINE, 0.24f)));

        // 받침 컵
        Path cup = new Path();
        cup.moveTo(tx - 0.58f * q, ty);
        cup.lineTo(tx + 0.58f * q, ty);
        cup.lineTo(tx + 0.34f * q, ty + 0.95f * q);
        cup.lineTo(tx - 0.34f * q, ty + 0.95f * q);
        cup.close();
        c.drawPath(cup, grad(new LinearGradient(tx - 0.58f * q, 0, tx + 0.58f * q, 0, shade(IRON, 0.3f), shade(IRON, -0.14f), Shader.TileMode.CLAMP)));
        c.drawPath(cup, stroke(lw, alpha(LINE, 0.26f)));
    }
}
