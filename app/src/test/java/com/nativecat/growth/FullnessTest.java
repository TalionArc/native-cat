package com.nativecat.growth;

import static com.nativecat.growth.Fullness.MAX;
import static com.nativecat.growth.Fullness.MINUTES_PER_POINT;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * [C-6][C-7] 배부름 확인. 이 파일은 고치지 않는다.
 * C-6이 끝나면 current 로 시작하는 테스트가, C-7이 끝나면 add 로 시작하는 테스트가 초록이 된다.
 * 지금 기준은 20분마다 1씩 줄어드는 것이다.
 */
public class FullnessTest {

    @Test
    public void current_시간이_안_지났으면_그대로() {
        assertEquals(100, Fullness.current(100, 0));
        assertEquals(37, Fullness.current(37, 0));
    }

    @Test
    public void current_정해진_분마다_1씩_준다() {
        assertEquals(99, Fullness.current(100, MINUTES_PER_POINT));
        assertEquals(98, Fullness.current(100, 2L * MINUTES_PER_POINT));
        assertEquals(40, Fullness.current(100, 60L * MINUTES_PER_POINT));
    }

    @Test
    public void current_다_차지_않은_분은_버린다() {
        assertEquals(100, Fullness.current(100, MINUTES_PER_POINT - 1));
        assertEquals(99, Fullness.current(100, 2L * MINUTES_PER_POINT - 1));
    }

    @Test
    public void current_0_아래로는_안_내려간다() {
        assertEquals(0, Fullness.current(50, 1000L * MINUTES_PER_POINT));
        assertEquals(0, Fullness.current(0, 5L * MINUTES_PER_POINT));
    }

    @Test
    public void current_시간이_음수면_줄이지_않는다() {
        assertEquals(70, Fullness.current(70, -30));
    }

    @Test
    public void current_범위_밖_저장값은_먼저_자른다() {
        assertEquals(MAX, Fullness.current(MAX + 20, 0));
        assertEquals(0, Fullness.current(-5, 0));
        assertEquals(MAX - 1, Fullness.current(MAX + 20, MINUTES_PER_POINT));
    }

    @Test
    public void add_더한다() {
        assertEquals(50, Fullness.add(10, 40));
        assertEquals(3, Fullness.add(0, 3));
    }

    @Test
    public void add_MAX를_넘지_않는다() {
        assertEquals(MAX, Fullness.add(90, 40));
        assertEquals(MAX, Fullness.add(MAX, 3));
    }

    @Test
    public void add_0보다_작아지지_않는다() {
        assertEquals(0, Fullness.add(5, -10));
    }
}
