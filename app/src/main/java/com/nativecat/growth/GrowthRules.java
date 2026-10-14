package com.nativecat.growth;

/**
 * 냥이 진화 규칙. 담당: 팀원 C
 *
 * 단계 번호: 0 아기냥, 1 안경냥, 2 책벌레냥, 3 학사냥, 4 원어민냥
 * 각 단계가 시작되는 '누적 외운 단어 수'는 STAGE_START 에 있다.
 * (임시값이라 팀에서 바꿀 수 있다. 바꿔도 테스트는 그대로 돌아간다.)
 */
public class GrowthRules {

    public static final int[] STAGE_START = {0, 30, 80, 150, 250};
    public static final String[] STAGE_NAMES = {"아기냥", "안경냥", "책벌레냥", "학사냥", "원어민냥"};

    /**
     * [C-1] 외운 단어 수로 단계 번호(0~4)를 구한다.
     * 예: 0~29 → 0, 30~79 → 1, 80~149 → 2, 150~249 → 3, 250 이상 → 4, 음수 → 0
     */
    public static int stageFor(int learnedCount) {
        // TODO(C-1): STAGE_START 를 써서 계산한다. 지금은 가짜로 늘 0(아기냥)이다.
        return 0;
    }

    /**
     * [C-2] 다음 단계까지 남은 단어 수를 구한다. 마지막 단계(원어민냥)면 0.
     * 예: 0 → 30, 25 → 5, 30 → 50, 249 → 1, 250 → 0, 음수 → 30
     */
    public static int wordsToNextStage(int learnedCount) {
        // TODO(C-2): stageFor 와 STAGE_START 를 써서 계산한다. 지금은 가짜로 늘 30이다.
        return 30;
    }
}
