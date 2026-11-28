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
        // 틀렸다면 우다다 여부와 관계없이 오답 보상을 준다.
        if (!correct) {
            return WRONG_COINS; // 오답에는 배수를 적용하지 않는다.
        }

// 여기까지 왔다면 정답이므로, 우다다 중인지 확인한다.
        if (udada) {
            return CORRECT_COINS * UDADA_TIMES; // 우다다 중에는 정답 보상에 배수를 적용한다.
        }

// 우다다가 아닌 정답에는 기본 보상을 준다.
        return CORRECT_COINS;

    }
}
