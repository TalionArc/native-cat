package com.nativecat.growth;

import java.time.LocalDate;
import java.util.List;

/**
 * 자동 먹기 안내. 밥 주는 걸 자주 깜빡하면 "자동 먹기" 설정이 있다고 한 번 알려 준다. 담당: 팀원 C
 * 기준 값은 임시값이라 팀에서 바꿀 수 있다. 바꿔도 테스트는 그대로 돌아간다.
 */
public class AutoFeedHint {

    public static final int MIN_LOW_DAYS = 3;          // 최근 7일 중 배고팠던 날이 이만큼 이상이면 안내
    public static final int ASK_AGAIN_AFTER_DAYS = 7;  // "괜찮아요"를 누르면 이만큼 지나야 다시 묻는다

    /**
     * [C-15] 자동 먹기를 안내할지. 둘 다 맞으면 true.
     *  - 최근 7일(today.minusDays(6) ~ today) 안에 lowDays 의 서로 다른 날짜가 MIN_LOW_DAYS 개 이상
     *  - lastDeclined 가 null 이거나, lastDeclined 부터 today 까지 ASK_AGAIN_AFTER_DAYS 일 이상 지남
     * lowDays: 배부름이 20 이하로 떨어졌던 날짜들(같은 날이 여러 번 있을 수 있다)
     */
    public static boolean shouldSuggest(List<LocalDate> lowDays, LocalDate today, LocalDate lastDeclined) {
        // 오늘을 포함한 최근 7일의 시작 날짜를 구한다.
        java.time.LocalDate firstDay = today.minusDays(6);

// 같은 날에 여러 번 기록됐어도 한 번만 세도록 집합을 만든다.
        java.util.HashSet<java.time.LocalDate> distinctLowDays = new java.util.HashSet<>();

// 배부름이 낮았던 날짜를 하나씩 확인한다.
        for (java.time.LocalDate day : lowDays) {
            // 시작 날짜와 오늘을 모두 포함하고, 미래 날짜는 제외한다.
            if (!day.isBefore(firstDay) && !day.isAfter(today)) {
                distinctLowDays.add(day);
            }
        }

// 서로 다른 날짜 수가 기준보다 적으면 안내하지 않는다.
        if (distinctLowDays.size() < MIN_LOW_DAYS) {
            return false;
        }

// 안내를 거절한 뒤 다시 물어볼 만큼 충분한 날이 지나지 않았으면 안내하지 않는다.
        if (lastDeclined != null
                && java.time.temporal.ChronoUnit.DAYS.between(lastDeclined, today) < ASK_AGAIN_AFTER_DAYS) {
            return false;
        }

// 두 조건을 모두 충족하면 안내한다.
        return true;

    }
}
