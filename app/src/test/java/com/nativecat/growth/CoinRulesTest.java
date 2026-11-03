package com.nativecat.growth;

import static com.nativecat.growth.CoinRules.CORRECT_COINS;
import static com.nativecat.growth.CoinRules.UDADA_TIMES;
import static com.nativecat.growth.CoinRules.WRONG_COINS;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * [C-9] 전부 초록이면 C-9 끝. 이 파일은 고치지 않는다.
 * 지금 기준은 정답 2, 오답 1, 우다다 중 정답은 2배다.
 */
public class CoinRulesTest {

    @Test
    public void 맞히면_정답_코인() {
        assertEquals(CORRECT_COINS, CoinRules.reward(true, false));
    }

    @Test
    public void 우다다_중에_맞히면_배로() {
        assertEquals(CORRECT_COINS * UDADA_TIMES, CoinRules.reward(true, true));
    }

    @Test
    public void 틀리면_오답_코인() {
        assertEquals(WRONG_COINS, CoinRules.reward(false, false));
    }

    @Test
    public void 틀리면_우다다라도_배가_아니다() {
        assertEquals(WRONG_COINS, CoinRules.reward(false, true));
    }

    @Test
    public void 정답이_오답보다_많다() {
        // 숫자를 바꿀 때 지켜야 할 약속: 맞히는 게 늘 더 이득이어야 한다.
        assertEquals(true, CoinRules.reward(true, false) > CoinRules.reward(false, false));
    }
}
