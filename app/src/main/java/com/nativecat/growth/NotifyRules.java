package com.nativecat.growth;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 배고픔 알림을 보낼지 정하는 규칙. 알림은 순하게 보낸다. 담당: 팀원 C
 * 기준 값은 임시값이라 팀에서 바꿀 수 있다. 바꿔도 테스트는 그대로 돌아간다.
 */
public class NotifyRules {

    public static final int NOTIFY_AT = 40;         // 배부름이 이 값 이하면 알림
    public static final int QUIET_FROM_HOUR = 22;   // 이 시각부터
    public static final int QUIET_UNTIL_HOUR = 8;   // 이 시각 전까지는 보내지 않는다(밤)

    /**
     * [C-13] 지금 배고픔 알림을 보낼지. 아래가 모두 맞아야 true.
     *  - alarmOn 이 true (설정에서 알림을 켬)
     *  - fullness 가 NOTIFY_AT 이하
     *  - 오늘 아직 안 보냄: lastSent 가 null 이거나 now 의 날짜와 다름
     *  - 밤이 아님: now 의 시(hour)가 QUIET_UNTIL_HOUR 이상이고 QUIET_FROM_HOUR 미만
     */
    public static boolean shouldNotify(boolean alarmOn, int fullness, LocalDate lastSent, LocalDateTime now) {
        // 설정에서 알림을 껐으면 보내지 않는다.
        if (!alarmOn) {
            return false;
        }

// 배부름이 기준보다 높으면 보내지 않는다.
        if (fullness > NOTIFY_AT) {
            return false;
        }

// 마지막으로 보낸 날짜가 오늘이면 다시 보내지 않는다.
        if (lastSent != null && lastSent.equals(now.toLocalDate())) {
            return false;
        }

// 현재 시각에서 시간 부분을 가져온다.
        int hour = now.getHour();

// 알림을 허용하는 시간대 밖이면 보내지 않는다.
        if (hour < QUIET_UNTIL_HOUR || hour >= QUIET_FROM_HOUR) {
            return false;
        }

// 네 조건을 모두 통과했으므로 알림을 보낸다.
        return true;

    }
}
