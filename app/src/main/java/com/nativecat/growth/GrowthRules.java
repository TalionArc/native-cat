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
        // 외운 단어 수가 음수이면 아기냥 단계인 0을 반환한다.
        if (learnedCount < 0){
            return 0;
        }

        //가장 높은 단계부터 첫 번째 단계까지 차례대로 확인한다.
        for (int i = STAGE_START.length -1; i>= 0; i--){
            // 현재 단계의 시작 단어 수 이상인지 확인한다.
            if (learnedCount >= STAGE_START[i]) {
                // 조건을 만족하는 가장 높은 단계 번호를 변환한다.
                return i;
            }
        }

        //어떤 단계 조건에도 해당하지 않으면 0을 변환한다.
        return 0;
    }

    /**
     * [C-2] 다음 단계까지 남은 단어 수를 구한다. 마지막 단계(원어민냥)면 0.
     * 예: 0 → 30, 25 → 5, 30 → 50, 249 → 1, 250 → 0, 음수 → 30
     */
    public static int wordsToNextStage(int learnedCount) {
        // 외운 단어 수가 음수이면 0개로 보고 계산한다.
        int count = Math.max(0, learnedCount);

        // C-1에서 구현한 메서드로 현재 진화 단계를 구한다.
        int currentStage = stageFor(count);

        // 현재 단계가 마지막 단계이면 남은 단어 수는 0이다.
        if (currentStage == STAGE_START.length - 1){
            return 0;
        }
        // 다음 단계의 시작 단어 수에서 현재 외운 단어 수를 빼서 반환한다.
        return STAGE_START[currentStage + 1]- count;
    }
}
