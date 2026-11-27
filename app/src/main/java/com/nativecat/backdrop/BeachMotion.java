package com.nativecat.backdrop;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/**
 * "여름 바닷가"의 파도(움직임 층). 담당: 팀원 A
 * 흰 물결 세 줄이 옆으로 살랑이며 조각마다 옅어졌다 짙어지고, 물 위에 햇빛 반짝임이 잠깐씩 돋는다.
 * 해안에서는 6초마다 물이 모래 위로 밀려왔다 빠지고(거품 줄이 따라 움직인다), 요트(세로 화면)는 물결에 흔들린다.
 * 파라솔(세로 화면)과 야자나무(가로 화면)는 물 위에 와야 해서, 처음에 작은 그림 한 장으로 그려 두고 맨 위에 붙인다.
 * 자리와 모양은 BeachBackdrop.Sea 와 BeachBackdrop 의 그리기 함수를 그대로 쓴다.
 */
final class BeachMotion extends Motion {

    private static final double SWASH_EVERY = 6.0;   // 물이 밀려왔다 빠지는 한 번(초)

    private final BeachBackdrop.Sea sea;
    private final float u, w, cH, catX, reach;
    private final float[][] rowBreathW, rowBreathPh;   // 물결 조각마다 옅어졌다 짙어지는 빠르기와 위상
    private final float[] foamBreathW, foamBreathPh;
    private final float[] gx, gy, gr, gw, gph;         // 햇빛 반짝임 자리, 크기, 빠르기, 위상
    private final int glints;
    private final Path path = new Path();
    private final Path spark = new Path();              // 반지름 1인 네 갈래 반짝임
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheet = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sprite = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final LinearGradient sheetShader;
    private final Matrix matrix = new Matrix();
    private Bitmap boat, props;                         // 요트, 파라솔이나 야자나무
    private float boatLeft, boatTop, boatPx, boatPy;    // 요트 그림의 왼쪽 위와 그 안의 흔들림 중심
    private int propsLeft, propsTop;

    /** 작은 그림 한 장에 그릴 것 */
    private interface Painter {
        void paint(Canvas c);
    }

    BeachMotion(Stage s) {
        sea = new BeachBackdrop.Sea(s);
        u = s.u;
        w = s.w;
        cH = s.catH;
        catX = s.catX;
        reach = 0.05f * cH;

        rowBreathW = new float[3][];
        rowBreathPh = new float[3][];
        for (int i = 0; i < 3; i++) {
            int n = sea.rowSpans[i].length / 2;
            rowBreathW[i] = new float[n];
            rowBreathPh[i] = new float[n];
            for (int j = 0; j < n; j++) {
                rowBreathW[i][j] = (float) (2 * Math.PI / (3.5f + 2.5f * rand(i * 64 + j, 1)));
                rowBreathPh[i][j] = (float) (2 * Math.PI * rand(i * 64 + j, 2));
            }
        }
        int nb = sea.foamBSpans.length / 2;
        foamBreathW = new float[nb];
        foamBreathPh = new float[nb];
        for (int j = 0; j < nb; j++) {
            foamBreathW[j] = (float) (2 * Math.PI / (3f + 2f * rand(j, 3)));
            foamBreathPh[j] = (float) (2 * Math.PI * rand(j, 4));
        }

        // 햇빛 반짝임: 냥이 뒤와 해안 가까이는 피하고, 서로 너무 붙지 않게
        int want = s.wide ? 8 : 7;
        float maxX = s.wide ? s.uiX : w;
        gx = new float[want];
        gy = new float[want];
        gr = new float[want];
        gw = new float[want];
        gph = new float[want];
        int made = 0;
        for (int tries = 0; tries < 300 && made < want; tries++) {
            float x = (0.04f + 0.92f * rand(tries, 31)) * maxX;
            float d = 0.15f + 0.62f * rand(tries, 32);   // 0 수평선 ~ 1 해안
            float y = sea.horizon + d * sea.seaH;
            if (Math.abs(x - catX) < 0.55f * cH) continue;
            boolean crowded = false;
            for (int k = 0; k < made; k++) {
                if (Math.abs(x - gx[k]) < 0.09f * maxX && Math.abs(y - gy[k]) < 0.3f * sea.seaH) crowded = true;
            }
            if (crowded) continue;
            gx[made] = x;
            gy[made] = y;
            gr[made] = (2.2f + 1.6f * rand(tries, 33)) * u * (0.7f + 0.4f * d);
            gw[made] = (float) (2 * Math.PI / (2.6f + 2.0f * rand(tries, 34)));
            gph[made] = (float) (2 * Math.PI * rand(tries, 35));
            made++;
        }
        glints = made;

        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        // 해안 거품 줄: 멈춘 그림처럼 냥이 뒤는 옅게(가로 방향 알파)
        int stops = 25;
        int[] colors = new int[stops];
        float[] pos = new float[stops];
        for (int i = 0; i < stops; i++) {
            pos[i] = i / (float) (stops - 1);
            colors[i] = Backdrop.alpha(BeachBackdrop.FOAM,
                    0.62f * BeachBackdrop.calm(pos[i] * w, sea.calmOn, catX, cH, 0.5f, 0.45f));
        }
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeCap(Paint.Cap.ROUND);
        edge.setStrokeJoin(Paint.Join.ROUND);
        edge.setStrokeWidth(2.4f * u);
        edge.setShader(new LinearGradient(0, 0, w, 0, colors, pos, Shader.TileMode.CLAMP));
        // 밀려온 물: 해안 쪽은 옅고 물 끝으로 갈수록 하얗다(세로 0~1 을 그릴 때 늘린다)
        sheetShader = new LinearGradient(0, 0, 0, 1f, Backdrop.alpha(BeachBackdrop.FOAM, 0.08f),
                Backdrop.alpha(BeachBackdrop.FOAM, 0.42f), Shader.TileMode.CLAMP);
        sheet.setShader(sheetShader);
        float k = 0.18f;
        spark.moveTo(0, -1f);
        spark.quadTo(k, -k, 1f, 0);
        spark.quadTo(k, k, 0, 1f);
        spark.quadTo(-k, k, -1f, 0);
        spark.quadTo(-k, -k, 0, -1f);
        spark.close();

        // 작은 그림들(멈춘 그림과 같은 함수로 그린다)
        if (!s.wide) {
            float bx = catX + 0.56f * cH, by = sea.horizon + 0.035f * cH;
            int left = (int) Math.floor(bx - 0.13f * cH), top = (int) Math.floor(by - 0.21f * cH);
            boat = paint(left, top, (int) Math.ceil(0.26f * cH) + 2, (int) Math.ceil(0.27f * cH) + 2,
                    c -> BeachBackdrop.sailBoat(c, s, bx, by));
            boatLeft = left;
            boatTop = top;
            boatPx = bx + 0.01f * cH - left;   // 배 바닥 가운데쯤을 중심으로 흔든다
            boatPy = by - top;
            float cx = catX - 0.40f * cH, baseY = s.wallBottom + 0.07f * cH, ht = 0.28f * cH;
            propsLeft = (int) Math.floor(cx - 0.85f * ht);
            propsTop = (int) Math.floor(baseY - 1.35f * ht);
            props = paint(propsLeft, propsTop, (int) Math.ceil(2.2f * ht) + 2, (int) Math.ceil(1.7f * ht) + 2,
                    c -> BeachBackdrop.parasol(c, s, cx, baseY, ht));
        } else {
            float px = w * 0.126f, py = s.wallBottom + 0.02f * cH, H = cH * 0.46f;
            propsLeft = (int) Math.floor(px - 0.5f * H);
            propsTop = (int) Math.floor(py - 1.55f * H);
            props = paint(propsLeft, propsTop, (int) Math.ceil(1.4f * H) + 2, (int) Math.ceil(1.85f * H) + 2,
                    c -> BeachBackdrop.palm(c, s, px, py, H));
        }
    }

    private static Bitmap paint(int left, int top, int width, int height, Painter p) {
        Bitmap bm = Bitmap.createBitmap(Math.max(1, width), Math.max(1, height), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bm);
        c.translate(-left, -top);
        p.paint(c);
        return bm;
    }

    /** 물이 밀려온 정도 0~1. 빨리 밀려오고(0.4) 천천히 빠진다(0.6). */
    private static float swash(double p) {
        if (p < 0.4) {
            float q = (float) (p / 0.4);
            return 1f - (1f - q) * (1f - q);
        }
        float q = (float) ((p - 0.4) / 0.6);
        return 1f - q * q * (3f - 2f * q);
    }

    /** 밀려온 물 끝(거품 줄)의 높이 */
    private float edgeY(float x, double t, float e) {
        return sea.shore(x) - 1.2f * u
                + e * reach * (0.8f + 0.2f * (float) Math.sin(6.2832 * x / (0.23f * w) + 0.6 * t + 1.0))
                + 0.005f * cH * (float) Math.sin(x / (9f * u) + 1.7 * t);
    }

    @Override
    public void draw(Canvas c, double t, float fade) {
        drawRows(c, t, fade);
        drawGlints(c, t, fade);
        if (boat != null) {
            float bob = (float) Math.sin(1.25 * t), rock = (float) Math.sin(1.25 * t + 0.9), drift = (float) Math.sin(0.23 * t + 0.4);
            sprite.setAlpha(Math.round(255 * fade));
            c.save();
            c.translate(boatLeft + boatPx + 3f * u * drift, boatTop + boatPy + 1.3f * u * bob);
            c.rotate(2.2f * rock);
            c.drawBitmap(boat, -boatPx, -boatPy, sprite);
            c.restore();
        }
        double p = wrap(t / SWASH_EVERY, 1.0);
        float e = swash(p);
        boolean coming = p < 0.4;
        drawFoamB(c, t, fade, e);
        drawSwash(c, t, fade, e, coming);
        if (props != null) {
            sprite.setAlpha(Math.round(255 * fade));
            c.drawBitmap(props, propsLeft, propsTop, sprite);
        }
    }

    // 흰 물결 세 줄: 줄마다 옆으로 살랑이고 물마루가 천천히 흐르며, 조각마다 옅어졌다 짙어진다
    private void drawRows(Canvas c, double t, float fade) {
        for (int i = 0; i < 3; i++) {
            float[] sp = sea.rowSpans[i];
            float sway = 5f * u * (float) Math.sin(0.45 * t + 1.3 * i);
            double ph = sea.rowPh[i] + (0.6 + 0.15 * i) * t;
            float y0 = sea.rowY[i], amp = sea.rowAmp[i], wl = sea.rowWl[i];
            line.setStrokeWidth(sea.rowWidth[i]);
            for (int j = 0; j < sp.length / 2; j++) {
                float xa = sp[2 * j] + sway, xb = sp[2 * j + 1] + sway;
                float f = BeachBackdrop.calm((xa + xb) / 2f, sea.calmOn, catX, cH, 0.85f, 0f);
                if (f <= 0.02f) continue;
                float breath = 0.6f + 0.4f * (float) Math.sin(rowBreathW[i][j] * t + rowBreathPh[i][j]);
                int n = Math.max(2, (int) ((xb - xa) / (4f * u)));
                path.reset();
                for (int k = 0; k <= n; k++) {
                    float x = xa + (xb - xa) * k / n;
                    float y = y0 + amp * (float) Math.sin(6.2832 * x / wl + ph);
                    if (k == 0) path.moveTo(x, y);
                    else path.lineTo(x, y);
                }
                line.setColor(Backdrop.alpha(BeachBackdrop.WHITE, 0.45f * f * breath * fade));
                c.drawPath(path, line);
            }
        }
    }

    // 햇빛 반짝임: 저마다 다른 때에 잠깐 돋았다 사라진다
    private void drawGlints(Canvas c, double t, float fade) {
        for (int i = 0; i < glints; i++) {
            float k = (float) Math.sin(gw[i] * t + gph[i]);
            if (k <= 0.2f) continue;
            float a = (k - 0.2f) / 0.8f;
            a = a * a * a;
            float r = gr[i] * (0.5f + 0.5f * a);
            glint.setColor(Backdrop.alpha(BeachBackdrop.WHITE, 0.95f * a * fade));
            c.save();
            c.translate(gx[i], gy[i]);
            c.scale(r * 1.4f, r * 0.9f);
            c.drawPath(spark, glint);
            c.restore();
        }
    }

    // 물 쪽 거품 둘째 줄: 물이 밀려올 때 조금 따라 내려오고, 조각마다 옅어졌다 짙어진다
    private void drawFoamB(Canvas c, double t, float fade, float e) {
        float[] sp = sea.foamBSpans;
        float dy = 0.15f * reach * e;
        line.setStrokeWidth(1.6f * u);
        for (int j = 0; j < sp.length / 2; j++) {
            float xa = sp[2 * j], xb = sp[2 * j + 1];
            float f = BeachBackdrop.calm((xa + xb) / 2f, sea.calmOn, catX, cH, 0.6f, 0.3f);
            if (f <= 0.02f) continue;
            float breath = 0.6f + 0.4f * (float) Math.sin(foamBreathW[j] * t + foamBreathPh[j]);
            int n = Math.max(2, (int) ((xb - xa) / (4f * u)));
            path.reset();
            for (int k = 0; k <= n; k++) {
                float x = xa + (xb - xa) * k / n;
                float y = sea.foamB(x) + dy;
                if (k == 0) path.moveTo(x, y);
                else path.lineTo(x, y);
            }
            line.setColor(Backdrop.alpha(BeachBackdrop.FOAM, 0.5f * f * breath * fade));
            c.drawPath(path, line);
        }
    }

    // 해안: 물이 모래 위로 밀려왔다 빠진다. 밀려온 물은 옅은 흰 막, 그 끝은 거품 줄
    private void drawSwash(Canvas c, double t, float fade, float e, boolean coming) {
        float step = sea.step;
        float top = sea.wb - sea.amp - 1.5f * u, bottom = sea.wb + sea.amp + e * reach + 2f * u;
        path.reset();
        path.moveTo(-step, sea.shore(-step) - 1.5f * u);
        for (float x = 0; x < w + step; x += step) path.lineTo(x, sea.shore(x) - 1.5f * u);
        path.lineTo(w + step, sea.shore(w + step) - 1.5f * u);
        path.lineTo(w + step, edgeY(w + step, t, e) + 1.2f * u);
        for (float x = w; x > -step; x -= step) path.lineTo(x, edgeY(x, t, e) + 1.2f * u);
        path.lineTo(-step, edgeY(-step, t, e) + 1.2f * u);
        path.close();
        matrix.setScale(1f, Math.max(1f, bottom - top));
        matrix.postTranslate(0, top);
        sheetShader.setLocalMatrix(matrix);
        sheet.setAlpha(Math.round(255 * fade * (coming ? 1f : 0.35f + 0.65f * e)));
        c.drawPath(path, sheet);

        path.reset();
        path.moveTo(-step, edgeY(-step, t, e));
        for (float x = 0; x < w + step; x += step) path.lineTo(x, edgeY(x, t, e));
        path.lineTo(w + step, edgeY(w + step, t, e));
        edge.setAlpha(Math.round(255 * fade * (coming ? 1f : 0.55f + 0.45f * e)));
        c.drawPath(path, edge);
    }
}
