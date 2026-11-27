package com.nativecat.backdrop;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * "벚꽃 봄날"의 날리는 꽃잎(움직임 층). 담당: 팀원 A
 * 꽃잎이 바람을 타고 오른쪽 아래로 흩날린다. 뒤집히듯 폭이 좁아졌다 넓어지며 팔랑이고, 천천히 돌며 좌우로 흔들린다.
 * 먼 꽃잎은 작고 느리게 내려 지평선 가까이에, 가까운 꽃잎은 크고 빠르게 내려 앞쪽 바닥에 내려앉으며 옅어진다.
 * 절반 남짓은 왼쪽 꽃구름 아래에서 시작해 화면을 가로지른다. 색은 SakuraBackdrop 의 꽃잎과 같고,
 * 밝은 하늘에서도 보이게 조금 짙은 분홍 테두리를 얇게 두른다.
 */
final class SakuraMotion extends Motion {

    private final float w, margin;
    private final float[] len, speed, wind, sway, swayW, phase, spin, rot0, flipW, flipPh, bob, top, land, fadeLen;
    private final double[] path, start;
    private final Path shape = new Path();   // 꽃잎 모양(길이 2)
    private final Path drawn = new Path();   // 이번에 그릴 꽃잎(화면 자리로 옮긴 것)
    private final Matrix matrix = new Matrix();
    private final RadialGradient fill;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int edgeColor;

    SakuraMotion(Stage s) {
        float u = s.u;
        w = s.w;
        margin = 24 * u;
        int n = Math.round(20 * areaScale(s));
        len = new float[n];
        speed = new float[n];
        wind = new float[n];
        sway = new float[n];
        swayW = new float[n];
        phase = new float[n];
        spin = new float[n];
        rot0 = new float[n];
        flipW = new float[n];
        flipPh = new float[n];
        bob = new float[n];
        top = new float[n];
        land = new float[n];
        fadeLen = new float[n];
        path = new double[n];
        start = new double[n];
        for (int i = 0; i < n; i++) {
            float z = (i + rand(i, 1)) / n;   // 깊이(0 멀리 ~ 1 가까이). 고르게 나눠 먼 것과 가까운 것이 섞이게 한다
            len[i] = (8.5f + 6.5f * z) * u;
            speed[i] = (22f + 18f * z) * u * (0.85f + 0.3f * rand(i, 2));
            wind[i] = (12f + 12f * z) * u;
            sway[i] = (9f + 12f * z) * u * (0.7f + 0.6f * rand(i, 3));
            swayW[i] = (float) (2 * Math.PI / (3.2f + 2.4f * rand(i, 4)));
            phase[i] = (float) (2 * Math.PI * rand(i, 5));
            spin[i] = (rand(i, 6) < 0.5f ? -1f : 1f) * (25f + 35f * rand(i, 7));   // 도/초
            rot0[i] = 360f * rand(i, 8);
            flipW[i] = (float) (2 * Math.PI / (1.1f + 0.9f * rand(i, 9)));
            flipPh[i] = (float) (2 * Math.PI * rand(i, 10));
            bob[i] = (2.5f + 3f * z) * u;
            top[i] = -(len[i] + 6f * u);
            land[i] = s.floorY(0.04f + 0.92f * z);
            fadeLen[i] = (10f + 16f * z) * u;
            path[i] = land[i] - top[i];
            start[i] = rand(i, 11) * path[i];
        }
        // 꽃잎 모양: 길이 2(x -1 ~ 1), 넓은 끝(+x)에 작은 홈
        shape.moveTo(-1f, 0f);
        shape.cubicTo(-0.55f, -0.62f, 0.45f, -0.70f, 0.95f, -0.22f);
        shape.lineTo(0.68f, 0f);
        shape.lineTo(0.95f, 0.22f);
        shape.cubicTo(0.45f, 0.70f, -0.55f, 0.62f, -1f, 0f);
        shape.close();
        fill = new RadialGradient(-0.1f, -0.2f, 1.3f,
                new int[]{Backdrop.alpha(SakuraBackdrop.BLOOM_HI, 0.95f), Backdrop.alpha(SakuraBackdrop.PETAL, 0.95f),
                        Backdrop.alpha(SakuraBackdrop.BLOOM_SH, 0.95f)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
        paint.setShader(fill);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeJoin(Paint.Join.ROUND);
        edge.setStrokeWidth(0.8f * u);
        edgeColor = Backdrop.mix(SakuraBackdrop.BLOOM_SH, Backdrop.LINE, 0.3f);
    }

    @Override
    public void draw(Canvas c, double t, float fade) {
        float span = w + 2 * margin;
        for (int i = 0; i < len.length; i++) {
            double cyc = (start[i] + speed[i] * t) / path[i];
            double round = Math.floor(cyc);
            float f = (float) (cyc - round);
            int n = (int) (long) round;     // 몇 번째로 내려오는지. 내려올 때마다 시작 자리를 새로 고른다
            float age = f * (float) path[i] / speed[i];
            double flip = flipW[i] * t + flipPh[i];
            float y = top[i] + f * (float) path[i] + bob[i] * (float) Math.sin(flip);
            float a = fade * clamp01((land[i] - y) / fadeLen[i]);
            if (a <= 0f) continue;
            float pick = rand(i, 200 + n);
            float lane = (rand(i, 100 + n) < 0.55f ? -0.10f + 0.45f * pick : -0.10f + 1.10f * pick) * w;
            float x = (float) wrap(lane + margin + wind[i] * age + sway[i] * Math.sin(swayW[i] * t + phase[i]), span) - margin;
            float deg = rot0[i] + spin[i] * age + 18f * (float) Math.sin(flip);
            float half = len[i] * 0.5f;
            float sy = half * 1.3f * (0.22f + 0.78f * Math.abs((float) Math.cos(flip)));   // 뒤집히며 폭이 좁아진다
            float sx = half * (0.86f + 0.14f * (float) Math.cos(flip * 0.5 + 1.0));
            // 모양을 화면 자리로 옮겨 그린다(캔버스를 늘리면 테두리 굵기도 같이 늘어나서)
            matrix.setScale(sx, sy);
            matrix.postRotate(deg);
            matrix.postTranslate(x, y);
            shape.transform(matrix, drawn);
            fill.setLocalMatrix(matrix);
            paint.setAlpha(Math.round(255 * a));
            c.drawPath(drawn, paint);
            edge.setColor(Backdrop.alpha(edgeColor, 0.45f * a));
            c.drawPath(drawn, edge);
        }
    }
}
