package com.nativecat.growth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * [C-10] 전부 초록이면 C-10 끝. 이 파일은 고치지 않는다.
 */
public class ShopRulesTest {

    @Test
    public void canBuy_코인이_넉넉하면() {
        assertTrue(ShopRules.canBuy(20, 10));
    }

    @Test
    public void canBuy_코인이_딱_맞으면() {
        assertTrue(ShopRules.canBuy(10, 10));
    }

    @Test
    public void canBuy_코인이_모자라면_못_산다() {
        assertFalse(ShopRules.canBuy(9, 10));
        assertFalse(ShopRules.canBuy(0, 1));
    }

    @Test
    public void canBuy_공짜는_산다() {
        assertTrue(ShopRules.canBuy(0, 0));
    }

    @Test
    public void canBuy_값이_음수면_못_산다() {
        assertFalse(ShopRules.canBuy(50, -5));
    }

    @Test
    public void pay_사고_남는_코인() {
        assertEquals(10, ShopRules.pay(20, 10));
        assertEquals(0, ShopRules.pay(10, 10));
    }

    @Test
    public void pay_못_사면_코인이_그대로() {
        assertEquals(9, ShopRules.pay(9, 10));
        assertEquals(50, ShopRules.pay(50, -5));
    }
}
