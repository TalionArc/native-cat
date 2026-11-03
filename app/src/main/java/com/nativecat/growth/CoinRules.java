package com.nativecat.growth;

/**
 * 코인 규칙. 코인은 공부(퀴즈)로만 번다. 담당: 팀원 C
 * 코인 수는 임시값이라 팀에서 바꿀 수 있다. 바꿔도 테스트는 그대로 돌아간다.
 */
public class CoinRules {

    public static final int CORRECT_COINS = 2;  // 맞혔을 때
    public static final int WRONG_COINS = 1;    // 틀렸을 때 (도전한 만큼 조금)
    public static final int UDADA_TIMES = 2;    // 우다다 중에 맞히면 몇 배

    /**
     * [C-9] 답 하나에 주는 코인 수.
     * 틀리면 WRONG_COINS, 맞히면 CORRECT_COINS, 맞혔고 우다다 중이면 CORRECT_COINS * UDADA_TIMES.
     * 예: (true, false) → 2, (true, true) → 4, (false, false) → 1, (false, true) → 1
     */
    public static int reward(boolean correct, boolean udada) {
        // TODO(C-9): 위 규칙대로 만든다. 지금은 가짜로 늘 1개다.
        return 1;
    }
}
