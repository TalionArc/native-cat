package com.nativecat.growth;

import static com.nativecat.growth.HungerRules.HUNGRY_AT;
import static com.nativecat.growth.HungerRules.RUNAWAY_AFTER_ZERO_HOURS;
import static com.nativecat.growth.HungerRules.SULKY_AT;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * [C-8] 전부 초록이면 C-8 끝. 이 파일은 고치지 않는다.
 * 지금 기준은 40 이하 배고픔, 15 이하 삐짐, 0인 채로 24시간이면 가출이다.
 */
public class HungerRulesFullnessTest {

    private static final long RUNAWAY_MINUTES = RUNAWAY_AFTER_ZERO_HOURS * 60L;

    @Test
    public void 배가_차_있으면_배부름() {
        assertEquals(0, HungerRules.moodForFullness(100, 0));
        assertEquals(0, HungerRules.moodForFullness(HUNGRY_AT + 1, 0));
    }

    @Test
    public void 배고픔() {
        assertEquals(1, HungerRules.moodForFullness(HUNGRY_AT, 0));
        assertEquals(1, HungerRules.moodForFullness(SULKY_AT + 1, 0));
    }

    @Test
    public void 삐짐() {
        assertEquals(2, HungerRules.moodForFullness(SULKY_AT, 0));
        assertEquals(2, HungerRules.moodForFullness(1, 0));
    }

    @Test
    public void 배부름이_0이어도_오래되지_않았으면_삐짐() {
        assertEquals(2, HungerRules.moodForFullness(0, 0));
        assertEquals(2, HungerRules.moodForFullness(0, 600));
        assertEquals(2, HungerRules.moodForFullness(0, RUNAWAY_MINUTES - 1));
    }

    @Test
    public void 배부름_0인_채로_오래되면_가출() {
        assertEquals(3, HungerRules.moodForFullness(0, RUNAWAY_MINUTES));
        assertEquals(3, HungerRules.moodForFullness(0, 5000));
    }

    @Test
    public void 배부름이_음수여도_0처럼() {
        assertEquals(3, HungerRules.moodForFullness(-5, RUNAWAY_MINUTES));
        assertEquals(2, HungerRules.moodForFullness(-5, 0));
    }
}
