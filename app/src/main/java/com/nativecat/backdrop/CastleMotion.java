package com.nativecat.backdrop;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * "중세 판타지"의 횃불과 창빛 먼지(움직임 층). 담당: 팀원 A
 * 횃불(세로 화면)은 불꽃이 일렁이고 둘레 불빛이 조금씩 밝아졌다 어두워지며, 가끔 불티가 올라가다 사라진다.
 * 쇠 받침은 처음에 작은 그림 한 장으로 그려 두고, 멈춘 그림과 같은 차례(불빛, 받침, 불꽃)로 그린다.
 * 창에서 들어오는 빛 속에는 작은 먼지가 천천히 떠오르며 반짝인다(가로 화면도).
 * 자리는 CastleBackdrop.Hall 과 같다.
 */
final class CastleMotion extends Motion {

    private static final int EMBERS = 4, MOTES = 12;
    private static final int MOTE = 0xFFFFF7E6;   // 빛 속 먼지 색

    private final CastleBackdrop.Hall hall;
    private final float u, glowR;
    private final Path fire = new Path(), core = new Path();
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);      // 반지름 1인 불빛(그릴 때 늘린다)
    private final Paint fireFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fireLine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint coreFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haze = new Paint(Paint.ANTI_ALIAS_FLAG);      // 반지름 1인 먼지 빛무리
    private final Paint sprite = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private Bitmap base;                                                // 횃불 쇠 받침
    private int baseLeft, baseTop;
    private final float[] emberLife = new float[EMBERS], emberOff = new float[EMBERS];
    private final float mx0, mx1, my0, my1;                             // 먼지가 떠다니는 칸
    private final float[] mSway = new float[MOTES], mSwayW = new float[MOTES], mSwayPh = new float[MOTES],
            mRise = new float[MOTES], mR = new float[MOTES], mTwW = new float[MOTES], mTwPh = new float[MOTES],
            mStart = new float[MOTES];

    CastleMotion(Stage s) {
        hall = new CastleBackdrop.Hall(s);
        u = s.u;
        float ch = s.catH, lw = Math.max(1f, 1.2f * u);
        glowR = 0.26f * ch;
        if (hall.torch) {
            float tx = hall.tx, ty = hall.ty, q = hall.q;
            baseLeft = (int) Math.floor(tx - 0.7f * q - 2 * lw);
            baseTop = (int) Math.floor(ty - 2 * lw);
            base = Bitmap.createBitmap((int) Math.ceil(1.4f * q + 4 * lw) + 2, (int) Math.ceil(2.75f * q + 4 * lw) + 2,
                    Bitmap.Config.ARGB_8888);
            Canvas bc = new Canvas(base);
            bc.translate(-baseLeft, -baseTop);
            CastleBackdrop.drawTorchBase(bc, tx, ty, q, lw);
            glow.setShader(new RadialGradient(0, 0, 1f,
                    new int[]{Backdrop.alpha(CastleBackdrop.GLOW, 0.45f), Backdrop.alpha(CastleBackdrop.GLOW, 0.16f),
                            Backdrop.alpha(CastleBackdrop.GLOW, 0f)},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            fireFill.setShader(new LinearGradient(0, ty - 1.75f * q, 0, ty, Backdrop.shade(CastleBackdrop.FLAME, 0.15f), 0xFFFFB45E,
                    Shader.TileMode.CLAMP));
            fireLine.setStyle(Paint.Style.STROKE);
            fireLine.setStrokeWidth(lw);
            fireLine.setStrokeJoin(Paint.Join.ROUND);
            fireLine.setStrokeCap(Paint.Cap.ROUND);
            for (int i = 0; i < EMBERS; i++) {
                emberLife[i] = 1.3f + 0.7f * rand(i, 1);
                emberOff[i] = 5f * rand(i, 2);
            }
        }
        // 창에서 바닥 빛 웅덩이까지 내려오는 빛 기둥
        float bw = hall.wx1 - hall.wx0;
        mx0 = hall.wx0 - 0.45f * bw;
        mx1 = hall.wx1 + 0.45f * bw;
        my0 = hall.wBot - 0.05f * ch;
        my1 = Math.max(my0 + ch * 0.2f, s.floorY(0.25f));
        for (int i = 0; i < MOTES; i++) {
            mSway[i] = (4f + 6f * rand(i, 12)) * u;
            mSwayW[i] = (float) (2 * Math.PI / (5f + 4f * rand(i, 13)));
            mSwayPh[i] = (float) (2 * Math.PI * rand(i, 14));
            mRise[i] = (2.5f + 3.5f * rand(i, 15)) * u;
            mR[i] = (0.9f + 0.9f * rand(i, 16)) * u;
            mTwW[i] = (float) (2 * Math.PI / (3f + 3f * rand(i, 17)));
            mTwPh[i] = (float) (2 * Math.PI * rand(i, 18));
            mStart[i] = rand(i, 19);
        }
        haze.setShader(new RadialGradient(0, 0, 1f, new int[]{Backdrop.alpha(MOTE, 0.55f), Backdrop.alpha(MOTE, 0f)}, null,
                Shader.TileMode.CLAMP));
    }

    /** 불꽃이 일렁이는 값 -1~1(k 마다 다른 박자) */
    private static float flick(double t, int k) {
        if (k == 0) return (float) (0.5 * Math.sin(7.3 * t) + 0.3 * Math.sin(12.9 * t + 1.1) + 0.2 * Math.sin(21.7 * t + 2.3));
        if (k == 1) return (float) (0.5 * Math.sin(5.1 * t + 0.7) + 0.3 * Math.sin(9.7 * t + 2.9) + 0.2 * Math.sin(17.3 * t + 0.4));
        return (float) (0.6 * Math.sin(8.3 * t + 1.9) + 0.4 * Math.sin(14.1 * t + 0.2));
    }

    @Override
    public void draw(Canvas c, double t, float fade) {
        drawMotes(c, t, fade);
        if (hall.torch) drawTorch(c, t, fade);
    }

    private void drawTorch(Canvas c, double t, float fade) {
        float tx = hall.tx, ty = hall.ty, q = hall.q;
        float f1 = flick(t, 0), f2 = flick(t, 1), f3 = flick(t, 2);

        // 둘레 불빛: 조금씩 밝아졌다 어두워진다
        float gr = glowR * (1f + 0.04f * f2);
        glow.setAlpha(Math.round(255 * fade * (0.86f + 0.14f * f1)));
        c.save();
        c.translate(tx, ty - 0.6f * q);
        c.scale(gr, gr);
        c.drawCircle(0, 0, 1f, glow);
        c.restore();

        sprite.setAlpha(Math.round(255 * fade));
        c.drawBitmap(base, baseLeft, baseTop, sprite);

        // 불꽃: 끝이 좌우로 흔들리고 키와 폭이 일렁인다(멈춘 그림의 불꽃 모양에서)
        float tipX = tx + 0.16f * q * f2, tipY = ty - 1.75f * q * (1f + 0.09f * f1);
        float bulge = 1f + 0.07f * f3, lean = 0.07f * q * f2;
        fire.reset();
        fire.moveTo(tipX, tipY);
        fire.cubicTo(tx + 0.62f * q * bulge + lean, ty - 0.75f * q, tx + 0.55f * q * bulge, ty + 0.05f * q, tx, ty + 0.05f * q);
        fire.cubicTo(tx - 0.55f * q * bulge, ty + 0.05f * q, tx - 0.62f * q * bulge + lean, ty - 0.75f * q, tipX, tipY);
        fire.close();
        fireFill.setAlpha(Math.round(255 * fade));
        c.drawPath(fire, fireFill);
        fireLine.setColor(Backdrop.alpha(Backdrop.LINE, 0.22f * fade));
        c.drawPath(fire, fireLine);

        float ctipX = tx + 0.10f * q * f2, ctipY = ty - 1.0f * q * (1f + 0.12f * f1);
        float cb = 1f + 0.08f * f3;
        core.reset();
        core.moveTo(ctipX, ctipY);
        core.cubicTo(tx + 0.28f * q * cb + 0.5f * lean, ty - 0.45f * q, tx + 0.26f * q * cb, ty - 0.02f * q, tx, ty - 0.02f * q);
        core.cubicTo(tx - 0.26f * q * cb, ty - 0.02f * q, tx - 0.28f * q * cb + 0.5f * lean, ty - 0.45f * q, ctipX, ctipY);
        core.close();
        coreFill.setColor(Backdrop.alpha(CastleBackdrop.FLAME_IN, fade));
        c.drawPath(core, coreFill);

        // 불티: 불꽃 끝에서 올라가며 흔들리다 사라진다(넷 중 하나쯤은 쉰다)
        for (int i = 0; i < EMBERS; i++) {
            double cyc = (t + emberOff[i]) / emberLife[i];
            double n = Math.floor(cyc);
            float p = (float) (cyc - n);
            int id = (int) (long) n;
            if (rand(i, 300 + id) > 0.75f) continue;
            float x0 = tx + (rand(i, 400 + id) - 0.5f) * 0.5f * q;
            float rise = (2.2f + 1.6f * rand(i, 500 + id)) * q;
            float y = ty - 1.3f * q - rise * p * (2f - p);
            float x = x0 + 0.35f * q * (float) Math.sin(6.2832 * (1.2 * p + rand(i, 600 + id)));
            float a = fade * Math.min(1f, p / 0.12f) * (float) Math.pow(1f - p, 1.4);
            float r = (1.0f + 0.6f * rand(i, 700 + id)) * u * (1f - 0.45f * p);
            dot.setColor(Backdrop.alpha(Backdrop.mix(0xFFFFD27A, 0xFFFF9B55, rand(i, 800 + id)), 0.95f * a));
            c.drawCircle(x, y, r, dot);
        }
    }

    // 창빛 속 먼지: 빛 기둥 안을 천천히 떠오르며 반짝이고, 칸 가장자리에서는 옅어진다
    private void drawMotes(Canvas c, double t, float fade) {
        float hh = my1 - my0, ww = mx1 - mx0;
        for (int i = 0; i < MOTES; i++) {
            double cyc = mStart[i] + mRise[i] * t / hh;
            double n = Math.floor(cyc);
            float f = (float) (cyc - n);
            int id = (int) (long) n;
            float y = my1 - f * hh;
            float x = mx0 + ww * rand(i, 100 + id) + mSway[i] * (float) Math.sin(mSwayW[i] * t + mSwayPh[i]);
            float edgeFade = smooth(0f, 0.15f, f) * (1f - smooth(0.85f, 1f, f))
                    * smooth(mx0, mx0 + 0.15f * ww, x) * (1f - smooth(mx1 - 0.15f * ww, mx1, x));
            float k = 0.5f + 0.5f * (float) Math.sin(mTwW[i] * t + mTwPh[i]);
            float a = fade * edgeFade * (0.25f + 0.6f * k);
            if (a <= 0.01f) continue;
            float r = mR[i];
            haze.setAlpha(Math.round(255 * a));
            c.save();
            c.translate(x, y);
            c.scale(3.5f * r, 3.5f * r);
            c.drawCircle(0, 0, 1f, haze);
            c.restore();
            dot.setColor(Backdrop.alpha(MOTE, 0.9f * a));
            c.drawCircle(x, y, r, dot);
        }
    }
}
