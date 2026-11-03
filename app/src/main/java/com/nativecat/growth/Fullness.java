package com.nativecat.growth;

/**
 * 냥이 배부름(0~100). 시간이 지나면 줄고, 먹으면 찬다. 담당: 팀원 C
 * 기준 값은 임시값이라 팀에서 바꿀 수 있다. 바꿔도 테스트는 그대로 돌아간다.
 */
public class Fullness {

    public static final int MAX = 100;
    /** 이만큼(분) 지날 때마다 배부름이 1 준다. 20이면 한 시간에 3. */
    public static final int MINUTES_PER_POINT = 20;

    /**
     * [C-6] 저장해 둔 배부름 saved 에서 minutesPassed 분이 지난 뒤의 배부름.
     * MINUTES_PER_POINT 분마다 1씩 줄고 0 아래로는 안 내려간다. 다 차지 않은 분은 버린다.
     * 지난 시간이 음수면 줄이지 않는다. saved 가 0~MAX 를 벗어났으면 먼저 그 안으로 자른다.
     * 예: (100, 20) → 99, (100, 19) → 100, (100, 1200) → 40, (50, 6000) → 0, (70, -30) → 70, (120, 0) → 100
     */
    public static int current(int saved, long minutesPassed) {
        // TODO(C-6): 위 규칙대로 만든다. 지금은 가짜로 줄지 않고 saved 를 그대로 돌려준다.
        return saved;
    }

    /**
     * [C-7] 배부름 fullness 에 amount 를 더한 값. 0~MAX 를 벗어나지 않게 자른다.
     * 예: (10, 40) → 50, (90, 40) → 100, (5, -10) → 0
     */
    public static int add(int fullness, int amount) {
        // TODO(C-7): 위 규칙대로 만든다. 지금은 가짜로 더하지 않고 fullness 를 그대로 돌려준다.
        return fullness;
    }
}
