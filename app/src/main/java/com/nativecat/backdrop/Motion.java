package com.nativecat.backdrop;

import android.graphics.Canvas;

/**
 * 냥이 방 배경 위에 겹쳐 그리는 움직임 층(내리는 눈, 날리는 꽃잎, 반짝이는 별). 담당: 팀원 A
 * 배경 그림(Backdrop)은 한 번 그려 두고, 움직이는 것만 이 층이 화면 주기마다 다시 그린다(RoomBackdrop).
 * - 알갱이 자리는 시계 t 하나로 정한다. 알갱이마다 고정 난수(rand)를 쓰고 프레임마다 쌓아 가는 값이 없어서,
 *   화면을 껐다 켜거나 프레임이 빠져도 어긋나지 않는다.
 * - UI 스레드에서만 쓴다. Paint, Path, 그라디언트는 만들 때 한 번 만들고, 그리는 동안에는 새 객체를 만들지 않는다.
 */
public abstract class Motion {

    /**
     * 움직임 층을 그린다. 캔버스 자리는 배경 그림과 같다.
     * t 는 초 단위 시계(계속 늘어난다), fade 는 전체 투명도 0~1(배경이 바뀌며 밝아지는 동안 1보다 작다).
     */
    public abstract void draw(Canvas c, double t, float fade);

    /**
     * i 번째 알갱이의 k 번째 고정 난수(0 이상 1 미만). 같은 i, k 면 늘 같은 값이다.
     * 배경 그림(SpaceBackdrop)도 쓴다. lab 미리 보기는 배경 클래스를 다른 클래스 로더로 올려서 public 이어야 한다.
     */
    public static float rand(int i, int k) {
        int h = i * 0x9E3779B9 + k * 0x632BE5AB + 0x165667B1;
        h ^= h >>> 16;
        h *= 0x7FEB352D;
        h ^= h >>> 15;
        h *= 0x846CA68B;
        h ^= h >>> 16;
        return (h >>> 8) / 16777216f;
    }

    /** v 를 0 이상 m 미만으로 돌린다 */
    static double wrap(double v, double m) {
        double r = v % m;
        return r < 0 ? r + m : r;
    }

    static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    /** e0 에서 e1 사이를 부드럽게 0에서 1로 */
    static float smooth(float e0, float e1, float x) {
        float t = clamp01((x - e0) / (e1 - e0));
        return t * t * (3f - 2f * t);
    }

    /** 화면 넓이(dp 기준)가 세로 폰 한 화면(411 x 731dp)의 몇 배인지. 알갱이 수를 맞춘다. */
    static float areaScale(Stage s) {
        float a = (s.w / s.u) * (s.h / s.u) / (411f * 731f);
        return Math.max(0.6f, Math.min(1.6f, a));
    }
}
