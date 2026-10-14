package com.nativecat.growth;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.LocalDate;

/**
 * [C-3][C-4] 공부 계획 확인. 이 파일은 고치지 않는다.
 * C-3이 끝나면 daysLeft 로 시작하는 테스트가, C-4가 끝나면 dailyGoal 로 시작하는 테스트가 초록이 된다.
 */
public class StudyPlanTest {

    private static LocalDate day(int year, int month, int dayOfMonth) {
        return LocalDate.of(year, month, dayOfMonth);
    }

    @Test
    public void daysLeft_같은_날이면_0() {
        assertEquals(0, StudyPlan.daysLeft(day(2026, 10, 14), day(2026, 10, 14)));
    }

    @Test
    public void daysLeft_며칠_남았는지() {
        assertEquals(6, StudyPlan.daysLeft(day(2026, 10, 14), day(2026, 10, 20)));
        assertEquals(20, StudyPlan.daysLeft(day(2026, 10, 14), day(2026, 11, 3)));
    }

    @Test
    public void daysLeft_해가_바뀌어도() {
        assertEquals(1, StudyPlan.daysLeft(day(2026, 12, 31), day(2027, 1, 1)));
    }

    @Test
    public void daysLeft_시험이_지났으면_음수() {
        assertEquals(-6, StudyPlan.daysLeft(day(2026, 10, 20), day(2026, 10, 14)));
    }

    @Test
    public void dailyGoal_나누어_떨어지면_그대로() {
        assertEquals(10, StudyPlan.dailyGoal(100, 10));
        assertEquals(4, StudyPlan.dailyGoal(12, 3));
    }

    @Test
    public void dailyGoal_나머지가_있으면_올림() {
        assertEquals(11, StudyPlan.dailyGoal(101, 10));
        assertEquals(1, StudyPlan.dailyGoal(5, 10));
    }

    @Test
    public void dailyGoal_남은_날이_없으면_오늘_전부() {
        assertEquals(50, StudyPlan.dailyGoal(50, 0));
        assertEquals(50, StudyPlan.dailyGoal(50, -3));
    }

    @Test
    public void dailyGoal_남은_단어가_없으면_0() {
        assertEquals(0, StudyPlan.dailyGoal(0, 10));
        assertEquals(0, StudyPlan.dailyGoal(-4, 10));
    }
}
