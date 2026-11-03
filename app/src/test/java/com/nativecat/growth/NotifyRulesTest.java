package com.nativecat.growth;

import static com.nativecat.growth.NotifyRules.NOTIFY_AT;
import static com.nativecat.growth.NotifyRules.QUIET_FROM_HOUR;
import static com.nativecat.growth.NotifyRules.QUIET_UNTIL_HOUR;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * [C-13] 전부 초록이면 C-13 끝. 이 파일은 고치지 않는다.
 * 지금 기준은 배부름 40 이하, 하루 한 번, 밤 10시~아침 8시에는 안 보냄이다.
 */
public class NotifyRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 20);
    private static final LocalDate YESTERDAY = LocalDate.of(2026, 11, 19);

    private static LocalDateTime at(int hour, int minute) {
        return TODAY.atTime(hour, minute);
    }

    @Test
    public void 배고프고_알림을_켰으면_보낸다() {
        assertTrue(NotifyRules.shouldNotify(true, NOTIFY_AT, null, at(15, 0)));
        assertTrue(NotifyRules.shouldNotify(true, 0, null, at(15, 0)));
    }

    @Test
    public void 아직_배부르면_안_보낸다() {
        assertFalse(NotifyRules.shouldNotify(true, NOTIFY_AT + 1, null, at(15, 0)));
    }

    @Test
    public void 알림을_껐으면_안_보낸다() {
        assertFalse(NotifyRules.shouldNotify(false, 10, null, at(15, 0)));
    }

    @Test
    public void 오늘_이미_보냈으면_안_보낸다() {
        assertFalse(NotifyRules.shouldNotify(true, 10, TODAY, at(15, 0)));
    }

    @Test
    public void 어제_보냈으면_오늘은_보낸다() {
        assertTrue(NotifyRules.shouldNotify(true, 10, YESTERDAY, at(15, 0)));
    }

    @Test
    public void 밤에는_안_보낸다() {
        assertFalse(NotifyRules.shouldNotify(true, 10, null, at(QUIET_FROM_HOUR, 0)));
        assertFalse(NotifyRules.shouldNotify(true, 10, null, at(23, 30)));
        assertFalse(NotifyRules.shouldNotify(true, 10, null, at(0, 0)));
        assertFalse(NotifyRules.shouldNotify(true, 10, null, at(QUIET_UNTIL_HOUR - 1, 59)));
    }

    @Test
    public void 밤이_끝나는_시각부터_보낸다() {
        assertTrue(NotifyRules.shouldNotify(true, 10, null, at(QUIET_UNTIL_HOUR, 0)));
        assertTrue(NotifyRules.shouldNotify(true, 10, null, at(QUIET_FROM_HOUR - 1, 59)));
    }
}
