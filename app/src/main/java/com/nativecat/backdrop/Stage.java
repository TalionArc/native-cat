package com.nativecat.backdrop;

/**
 * 배경을 그릴 자리. 담당: 팀원 A
 * 그림 크기, 냥이가 선 자리, 뒷벽과 바닥이 만나는 선, 바닥 원근(소실점)을 정한다. 모든 값은 px 이다.
 *
 *   ┌──────────────┐ 0
 *   │   뒷벽        │
 *   │     (냥이)    │
 *   ├──────────────┤ wallBottom  (냥이 발보다 조금 위: 냥이는 벽 앞 바닥에 선다)
 *   │  바닥 *feetY  │
 *   │  (앞으로 넓어짐)│
 *   └──────────────┘ h
 *
 * 바닥의 앞뒤 선(벽에 수직인 선)은 소실점(vpX, vpY)으로 모인다. floorX, floorY 로 원근을 맞춘다.
 */
public final class Stage {

    public final float w, h;        // 그림 크기
    public final float u;           // 1dp. 선 굵기, 무늬, 소품 크기는 이 값의 배수로 정한다
    public final float catX, feetY; // 냥이 가운데 x, 냥이 발 y
    public final float catH;        // 냥이 칸 높이(냥이 키는 이것의 약 0.8)
    public final float wallBottom;  // 뒷벽 아래 끝(벽과 바닥이 만나는 선)
    public final float vpX, vpY;    // 바닥 원근의 소실점
    public final boolean wide;      // 가로 화면이면 true. 오른쪽 반(x > uiX)에 글과 버튼이 있다
    public final float uiX;         // 가로 화면에서 글과 버튼 칸이 시작하는 x(세로 화면은 w)
    public final boolean thumb;     // 상점 칸의 작은 정사각형 그림이면 true(잔무늬는 줄여도 된다)
    public final boolean motion;    // 움직임 층(Motion)이 위에 그려지면 true. 그러면 움직임 층이 그리는 것(내리는 눈 등)은 빼고 그린다

    public Stage(float w, float h, float u, float catX, float feetY, float catH, boolean wide, boolean thumb) {
        this(w, h, u, catX, feetY, catH, wide, thumb, false);
    }

    public Stage(float w, float h, float u, float catX, float feetY, float catH, boolean wide, boolean thumb, boolean motion) {
        this.w = w;
        this.h = h;
        this.u = u;
        this.catX = catX;
        this.feetY = feetY;
        this.catH = catH;
        this.wide = wide;
        this.thumb = thumb;
        this.motion = motion;
        this.uiX = wide ? w * 0.5f : w;
        wallBottom = feetY - 0.16f * catH;
        vpX = catX;
        vpY = wallBottom - 1.2f * catH;
    }

    /** 상점 칸의 정사각형 그림(한 변 size px). 폰 세로 화면 폭(약 412dp)을 size 에 맞춘 비율로 그린다. */
    public static Stage thumb(float size) {
        return new Stage(size, size, size / 412f, size / 2f, size * 0.82f, size * 0.6f, false, true);
    }

    /** 벽 밑 선에서 x 였던 바닥 선(벽에 수직으로 앞으로 나오는 선)이 화면 높이 y 에서 지나는 x */
    public float floorX(float xAtWall, float y) {
        return vpX + (xAtWall - vpX) * (y - vpY) / (wallBottom - vpY);
    }

    /** 바닥을 벽 밑(t = 0)부터 화면 맨 아래(t = 1)까지 실제 거리로 고르게 나눈 t 자리의 y. 멀수록(벽 쪽) 간격이 좁다. */
    public float floorY(float t) {
        float k = wallBottom - vpY;
        float zFront = k / (h - vpY);
        float z = 1f + (zFront - 1f) * t;
        return vpY + k / z;
    }

    /** floorY 의 거꾸로: 바닥의 화면 높이 y 가 몇 t 인지 */
    public float floorT(float y) {
        float k = wallBottom - vpY;
        float zFront = k / (h - vpY);
        float z = k / Math.max(1e-3f, y - vpY);
        return (z - 1f) / (zFront - 1f);
    }

    /** 바닥 높이 y 에 놓인 물건의 크기 배율(벽 밑이 1, 앞으로 올수록 커진다) */
    public float floorScale(float y) {
        return (y - vpY) / (wallBottom - vpY);
    }

    /**
     * 바닥 높이 y 에 놓인 동그라미(러그, 그림자, 화분 받침)를 위에서 내려다볼 때의 세로 / 가로 비율.
     * 3D 냥이를 비추는 카메라(약 15도 내려다봄)에 맞췄다. 냥이 발 자리에서 약 0.26, 앞으로 올수록 커진다.
     */
    public float squash(float y) {
        return Math.max(0.05f, (y - vpY) / (5.2f * catH));
    }
}
