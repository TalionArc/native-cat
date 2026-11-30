package com.nativecat;

/**
 * 설정의 소리 크기(0~100)를 소리에 곱할 값(0~1)으로 바꾼다. 담당: 팀원 A
 * 귀는 소리 크기를 비율로 느껴서 그대로 곱하면 오른쪽 절반에서는 거의 안 바뀌어 들린다. 그래서 제곱해서 줄인다
 * (50이면 1/4, 약 -12dB). 효과음은 80, 배경 음악은 50에서 시작한다.
 */
final class SoundLevel {

    static final int SFX_DEFAULT = 80, BGM_DEFAULT = 50;

    private SoundLevel() {
    }

    static float gain(int percent) {
        float s = clamp(percent) / 100f;
        return s * s;
    }

    static int clamp(int percent) {
        return Math.max(0, Math.min(100, percent));
    }
}
