package com.nativecat.backdrop;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * "눈 오는 겨울"의 내리는 눈(움직임 층). 담당: 팀원 A
 * 눈송이마다 깊이가 있다. 먼 눈송이(지름 3dp)는 느리게 내려 지평선 바로 아래에서, 중간(5dp)은 눈밭 가운데쯤에서,
 * 가까운 눈송이(8dp)는 빠르게 내려 화면 아래쪽에서 녹듯이 옅어진다. 흐릿한 큰 눈송이 셋은 양옆 가장자리로 떨어진다.
 * 바람은 오른쪽으로 살짝 불고 눈송이마다 좌우로 천천히 흔들린다. 모양과 색은 SnowBackdrop 의 멈춘 눈송이와 같다.
 */
final class SnowMotion extends Motion {

    private final float w, vw, wb, cH, margin, wind;
    private final int sharp;          // 또렷한 눈송이 수. 그 뒤 칸은 흐릿한 큰 눈송이다
    private final float[] r, speed, sway, swayW, phase, top, land, fadeLen;
    private final double[] path, start;
    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint flake = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blur = new Paint(Paint.ANTI_ALIAS_FLAG);

    SnowMotion(Stage s) {
        float u = s.u;
        w = s.w;
        vw = s.wide ? s.uiX : s.w;
        wb = s.wallBottom;
        cH = s.catH;
        margin = 16 * u;
        wind = 5 * u;
        float k = areaScale(s);
        int far = Math.round(28 * k), mid = Math.round(17 * k), near = Math.round(8 * k), big = 3;
        sharp = far + mid + near;
        int n = sharp + big;
        r = new float[n];
        speed = new float[n];
        sway = new float[n];
        swayW = new float[n];
        phase = new float[n];
        top = new float[n];
        land = new float[n];
        fadeLen = new float[n];
        path = new double[n];
        start = new double[n];
        for (int i = 0; i < n; i++) {
            float d, v, sw, landT, fl;   // 지름(dp), 빠르기(dp/초), 흔들림(dp), 내려앉는 바닥 자리, 옅어지는 길이(dp)
            if (i < far) {
                d = 3f; v = 24f; sw = 4f; landT = 0.02f + 0.20f * rand(i, 1); fl = 10f;
            } else if (i < far + mid) {
                d = 5f; v = 36f; sw = 7f; landT = 0.18f + 0.45f * rand(i, 1); fl = 16f;
            } else if (i < sharp) {
                d = 8f; v = 54f; sw = 11f; landT = 0.55f + 0.65f * rand(i, 1); fl = 24f;
            } else {
                d = 2f * (9f + 4f * rand(i, 1)); v = 80f; sw = 5f; landT = 9f; fl = 1f;
            }
            r[i] = (i < sharp ? 0.9f + 0.2f * rand(i, 2) : 1f) * d * u / 2f;
            speed[i] = v * u * (0.85f + 0.3f * rand(i, 3));
            sway[i] = sw * u * (0.7f + 0.6f * rand(i, 4));
            swayW[i] = (float) (2 * Math.PI / (3.5f + 3f * rand(i, 5)));
            phase[i] = (float) (2 * Math.PI * rand(i, 6));
            top[i] = -(2f * r[i] + 2f * u);
            // 바닥 자리가 화면 밖(1 이상)이면 아래 끝을 지나 사라진다
            land[i] = landT >= 1f ? s.h + 2f * r[i] + 2f * u : s.floorY(landT);
            fadeLen[i] = fl * u;
            path[i] = land[i] - top[i];
            start[i] = rand(i, 7) * path[i];
        }
        blur.setShader(new RadialGradient(0, 0, 1f,
                new int[]{Backdrop.alpha(SnowBackdrop.WHITE, 0.85f), Backdrop.alpha(SnowBackdrop.WHITE, 0.45f),
                        Backdrop.alpha(SnowBackdrop.WHITE, 0f)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(Canvas c, double t, float fade) {
        float span = w + 2 * margin;
        for (int i = 0; i < r.length; i++) {
            double cyc = (start[i] + speed[i] * t) / path[i];
            double round = Math.floor(cyc);
            float f = (float) (cyc - round);
            int n = (int) (long) round;     // 몇 번째로 내려오는지. 내려올 때마다 가로 자리를 새로 고른다
            float y = top[i] + f * (float) path[i];
            float swayX = sway[i] * (float) Math.sin(swayW[i] * t + phase[i]);
            float rr = r[i];
            if (i < sharp) {
                float age = f * (float) path[i] / speed[i];   // 이번에 내려오기 시작한 뒤 지난 초
                float x = (float) wrap(rand(i, 100 + n) * span + wind * age + swayX, span) - margin;
                float a = fade * clamp01((land[i] - y) / fadeLen[i]);
                if (a <= 0f) continue;
                // 하늘에서는 푸른 그늘을 진하게, 눈밭 위에서는 옅게(멈춘 그림과 같은 값)
                float sa = 0.32f - 0.17f * smooth(wb - 0.06f * cH, wb + 0.06f * cH, y);
                shadow.setColor(Backdrop.alpha(SnowBackdrop.FLAKE_SH, sa * a));
                c.drawCircle(x + 0.45f * rr, y + 0.55f * rr, rr * 1.06f, shadow);
                flake.setColor(Backdrop.alpha(SnowBackdrop.WHITE, 0.97f * a));
                c.drawCircle(x, y, rr, flake);
            } else {
                // 흐릿한 큰 눈송이: 보이는 폭의 왼쪽이나 오른쪽 가장자리로 바람 없이 떨어진다
                float at = rand(i, 200 + n);
                float x = (rand(i, 100 + n) < 0.5f ? 0.02f + 0.11f * at : 0.87f + 0.11f * at) * vw + swayX;
                blur.setAlpha(Math.round(255 * fade));
                c.save();
                c.translate(x, y);
                c.scale(rr, rr);
                c.drawCircle(0, 0, 1f, blur);
                c.restore();
            }
        }
    }
}
