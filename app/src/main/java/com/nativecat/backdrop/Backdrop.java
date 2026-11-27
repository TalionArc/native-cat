package com.nativecat.backdrop;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/**
 * 냥이 방 배경 하나(상점에서 고른다). 담당: 팀원 A
 * 배경마다 이 클래스를 이어받아 draw 하나로 화면 전체를 그린다. 그림 파일 없이 Canvas 도형과 그라디언트로만 그린다.
 * 같은 코드가 세로 화면, 가로 화면, 상점 칸의 작은 정사각형 그림을 모두 그리므로 자리와 크기는 Stage 값으로 정한다.
 * 냥이 방은 백그라운드 스레드에서 Bitmap 에 한 장 그려 두고 붙인다(RoomBackdrop). 그래서 draw 는 매번 같은 그림을 그려야 한다
 * (무작위는 씨앗을 정한 java.util.Random 만 쓴다). 내리는 눈처럼 움직이는 것은 Motion 이 그 위에 따로 그린다.
 */
public abstract class Backdrop {

    /** 냥이와 상점 그림의 테두리 색 */
    public static final int LINE = 0xFF4A3B32;

    /** 화면 전체를 그린다. 캔버스는 비어 있고(투명) 크기는 s.w × s.h 다. */
    public abstract void draw(Canvas c, Stage s);

    /** 그림이 나오기 전에 잠깐 칠해 둘 색(벽의 평균 색에 가깝게) */
    public abstract int baseColor();

    /** 화면 맨 위(시계, 배터리가 있는 줄)가 어두우면 true. 그러면 상태 표시줄 글자를 밝게 바꾼다. */
    public boolean darkTop() {
        return false;
    }

    /** 화면 맨 아래(내비게이션 막대 자리)가 어두우면 true. 그러면 막대의 아이콘을 밝게 바꾼다. */
    public boolean darkBottom() {
        return false;
    }

    /** 움직임 층(내리는 눈, 날리는 꽃잎, 반짝이는 별)이 있으면 true */
    public boolean moves() {
        return false;
    }

    /**
     * 냥이 방에서 그림 위에 겹쳐 그릴 움직임 층을 만든다. moves() 가 false 면 null.
     * s 는 그림을 그린 것과 같은 자리(s.motion 이 true)여야 한다. 상점 칸은 늘 멈춘 그림이다.
     */
    public Motion motion(Stage s) {
        return null;
    }

    // ---------------- 도움 함수 (모든 배경이 같이 쓴다) ----------------

    /** a 에서 b 로 t(0~1)만큼 섞은 색. 알파도 섞는다. */
    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return Color.argb(
                Math.round(Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * t),
                Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * t),
                Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * t),
                Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t));
    }

    /** color 의 알파만 a(0~1)로 바꾼다. 그라디언트를 투명하게 끝낼 때 Color.TRANSPARENT 대신 이걸 쓴다(가장자리가 거뭇해지지 않게). */
    public static int alpha(int color, float a) {
        return (Math.round(Math.max(0f, Math.min(1f, a)) * 255) << 24) | (color & 0x00FFFFFF);
    }

    /** 밝게(f > 0, 흰색 쪽) 또는 어둡게(f < 0, 테두리 갈색 쪽) 한다. f 는 -1~1. */
    public static int shade(int color, float f) {
        int to = f >= 0 ? (0xFF000000 | 0xFFFFFF) : (0xFF000000 | (LINE & 0xFFFFFF));
        return (color & 0xFF000000) | (mix(color, to, Math.abs(f)) & 0x00FFFFFF);
    }

    /** 바닥에 떨어지는 부드러운 그림자(가운데 color, 가장자리로 갈수록 투명한 타원) */
    public static void softShadow(Canvas c, float cx, float cy, float rx, float ry, int color) {
        if (rx <= 0 || ry <= 0) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(0, 0, 1f, new int[]{color, alpha(color, Color.alpha(color) / 255f * 0.5f), alpha(color, 0f)},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.save();
        c.translate(cx, cy);
        c.scale(rx, ry);
        c.drawCircle(0, 0, 1f, p);
        c.restore();
    }
}
