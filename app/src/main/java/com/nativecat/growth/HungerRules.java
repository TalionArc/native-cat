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

    // 배부름(0~100)으로 기분을 정할 때의 기준 (C-8)
    public static final int HUNGRY_AT = 40;                 // 이하면 배고픔
    public static final int SULKY_AT = 15;                  // 이하면 삐짐
    public static final int RUNAWAY_AFTER_ZERO_HOURS = 24;  // 배부름 0인 채로 이만큼 지나면 가출

    /**
     * [C-8] 배부름 fullness 와, 배부름이 0이 된 뒤 지난 시간(분) minutesAtZero 로 기분 번호를 구한다.
     * fullness 가 0 이하이고 minutesAtZero 가 RUNAWAY_AFTER_ZERO_HOURS 시간 이상이면 3,
     * fullness 가 SULKY_AT 이하면 2, HUNGRY_AT 이하면 1, 아니면 0.
     * 예: (100, 0) → 0, (40, 0) → 1, (15, 0) → 2, (0, 600) → 2, (0, 1440) → 3
     * 아래 moodFor(C-5)는 그대로 둔다.
     */
    public static int moodForFullness(int fullness, long minutesAtZero) {
        // 가출 기준을 시간에서 분으로 바꾼다.
        long runawayAfterMinutes = RUNAWAY_AFTER_ZERO_HOURS * 60L;

// 배부름이 0 이하이고 기준 시간 이상 지났으면 가출이다.
        if (fullness <= 0 && minutesAtZero >= runawayAfterMinutes) {
            return 3; // 가출
        }

// 가출이 아니라면 삐짐 기준부터 확인한다.
        if (fullness <= SULKY_AT) {
            return 2; // 삐짐
        }

// 삐짐이 아니라면 배고픔 기준을 확인한다.
        if (fullness <= HUNGRY_AT) {
            return 1; // 배고픔
        }

// 위 조건에 모두 해당하지 않으면 배부른 상태다.
        return 0; // 배부름

    }

    /**
     * [C-5] 마지막으로 밥을 먹은 뒤 지난 시간(시간 단위)으로 기분 번호를 구한다.
     * 예: 0~11 → 0, 12~23 → 1, 24~47 → 2, 48 이상 → 3, 음수 → 0
     */
    public static int moodFor(long hoursSinceFed) {
        // 가출 기준 시간 이상이면 기분 번호 3을 반환한다.
        if (hoursSinceFed >= RUNAWAY_AFTER_HOURS) {
            return 3;
        }

        //삐짐 기준 시간 이상이면 기분 번호 2를 반환한다.
        if (hoursSinceFed >= SULKY_AFTER_HOURS) {
            return 2;
        }

        // 배고픔 기준 시간 이상이면 기분 번호 1을 반환한다.
        if (hoursSinceFed >= HUNGRY_AFTER_HOURS){
            return 1;
        }

        // 배고픔 기준 전이거나 음수이면 배부름을 뜻하는 0을 반환한다.
        return 0;
    }
}
