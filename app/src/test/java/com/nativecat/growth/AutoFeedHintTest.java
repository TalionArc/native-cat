package com.nativecat.growth;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * [C-15] 전부 초록이면 C-15 끝. 이 파일은 고치지 않는다.
 * 지금 기준은 최근 7일 중 3일, 거절하면 7일 동안 다시 안 묻기다.
 */
public class AutoFeedHintTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 20);

    private static LocalDate nov(int day) {
        return LocalDate.of(2026, 11, day);
    }

    private static List<LocalDate> days(LocalDate... dates) {
        return Arrays.asList(dates);
    }

    @Test
    public void 최근_7일에_3일이면_안내한다() {
        assertTrue(AutoFeedHint.shouldSuggest(days(nov(18), nov(19), nov(20)), TODAY, null));
    }

    @Test
    public void 같은_날은_하루로_센다() {
        assertFalse(AutoFeedHint.shouldSuggest(days(nov(20), nov(20), nov(20)), TODAY, null));
        assertFalse(AutoFeedHint.shouldSuggest(days(nov(19), nov(20), nov(20)), TODAY, null));
    }

    @Test
    public void 일주일보다_오래된_날은_안_센다() {
        assertFalse(AutoFeedHint.shouldSuggest(days(nov(13), nov(19), nov(20)), TODAY, null));
    }

    @Test
    public void 일주일째_되는_날까지는_센다() {
        assertTrue(AutoFeedHint.shouldSuggest(days(nov(14), nov(19), nov(20)), TODAY, null));
    }

    @Test
    public void 앞으로의_날짜는_안_센다() {
        assertFalse(AutoFeedHint.shouldSuggest(days(nov(19), nov(20), nov(21)), TODAY, null));
    }

    @Test
    public void 배고팠던_날이_없으면_안내하지_않는다() {
        assertFalse(AutoFeedHint.shouldSuggest(Collections.emptyList(), TODAY, null));
    }

    @Test
    public void 거절한_지_얼마_안_됐으면_안내하지_않는다() {
        assertFalse(AutoFeedHint.shouldSuggest(days(nov(18), nov(19), nov(20)), TODAY, nov(15)));
        assertFalse(AutoFeedHint.shouldSuggest(days(nov(18), nov(19), nov(20)), TODAY, nov(20)));
    }

    @Test
    public void 거절하고_7일이_지나면_다시_안내한다() {
        assertTrue(AutoFeedHint.shouldSuggest(days(nov(18), nov(19), nov(20)), TODAY, nov(13)));
    }
}
