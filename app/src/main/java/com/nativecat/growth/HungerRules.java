package com.nativecat.growth;

/**
 * 냥이 기분(배고픔) 규칙. 담당: 팀원 C
 *
 * 기분 번호: 0 배부름, 1 배고픔, 2 삐짐, 3 가출
 * 기준 시간은 임시값이라 팀에서 바꿀 수 있다. 바꿔도 테스트는 그대로 돌아간다.
 */
public class HungerRules {

    public static final int HUNGRY_AFTER_HOURS = 12;
    public static final int SULKY_AFTER_HOURS = 24;
    public static final int RUNAWAY_AFTER_HOURS = 48;
    public static final String[] MOOD_NAMES = {"배부름", "배고픔", "삐짐", "가출"};

    /**
     * [C-5] 마지막으로 밥을 먹은 뒤 지난 시간(시간 단위)으로 기분 번호를 구한다.
     * 예: 0~11 → 0, 12~23 → 1, 24~47 → 2, 48 이상 → 3, 음수 → 0
     */
    public static int moodFor(long hoursSinceFed) {
        // TODO(C-5): 위 기준 상수를 써서 계산한다. 지금은 가짜로 늘 0(배부름)이다.
        return 0;
    }
}
