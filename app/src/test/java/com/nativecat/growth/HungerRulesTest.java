package com.nativecat.growth;

import static com.nativecat.growth.HungerRules.HUNGRY_AFTER_HOURS;
import static com.nativecat.growth.HungerRules.RUNAWAY_AFTER_HOURS;
import static com.nativecat.growth.HungerRules.SULKY_AFTER_HOURS;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * [C-5] 전부 초록이면 C-5 끝. 이 파일은 고치지 않는다.
 * 지금 기준은 12시간 배고픔, 24시간 삐짐, 48시간 가출이다.
 */
public class HungerRulesTest {

    @Test
    public void 막_먹었으면_배부름() {
        assertEquals(0, HungerRules.moodFor(0));
        assertEquals(0, HungerRules.moodFor(HUNGRY_AFTER_HOURS - 1));
    }

    @Test
    public void 배고픔() {
        assertEquals(1, HungerRules.moodFor(HUNGRY_AFTER_HOURS));
        assertEquals(1, HungerRules.moodFor(SULKY_AFTER_HOURS - 1));
    }

    @Test
    public void 삐짐() {
        assertEquals(2, HungerRules.moodFor(SULKY_AFTER_HOURS));
        assertEquals(2, HungerRules.moodFor(RUNAWAY_AFTER_HOURS - 1));
    }

    @Test
    public void 가출() {
        assertEquals(3, HungerRules.moodFor(RUNAWAY_AFTER_HOURS));
        assertEquals(3, HungerRules.moodFor(1000));
    }

    @Test
    public void 음수면_배부름() {
        assertEquals(0, HungerRules.moodFor(-3));
    }
}
