package com.nativecat;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.TreeSet;

/**
 * 출석 도장판에 도장이 찍힌 날. 담당: 팀원 A (C 제안 ①)
 *
 * 퀴즈를 다 푼 날마다 하나씩 찍힌다(하루에 여러 번 풀어도 하나). 안드로이드와 상관없는 계산만 있어서 단위 테스트로 확인한다.
 * GameState 가 글자(toText)로 바꿔 저장한다.
 */
public final class StampBook {

    private final TreeSet<LocalDate> days = new TreeSet<>();

    public StampBook() {
    }

    /** 사본 */
    public StampBook(StampBook other) {
        days.addAll(other.days);
    }

    /** 그날 도장을 찍는다. 그날 처음이면 true. */
    public boolean add(LocalDate day) {
        return days.add(day);
    }

    public void addAll(StampBook other) {
        days.addAll(other.days);
    }

    public boolean has(LocalDate day) {
        return days.contains(day);
    }

    /** 모두 찍힌 도장 수 */
    public int total() {
        return days.size();
    }

    /** 그 달에 찍힌 도장 수 */
    public int countIn(YearMonth month) {
        return days.subSet(month.atDay(1), true, month.atEndOfMonth(), true).size();
    }

    /**
     * today 까지 하루도 빠지지 않고 이어진 날 수. 오늘 아직 안 찍었으면 어제까지 센다(오늘 풀면 이어지니까 끊긴 것으로 보지 않는다).
     */
    public int streak(LocalDate today) {
        LocalDate day = has(today) ? today : today.minusDays(1);
        int n = 0;
        while (days.contains(day)) {
            n++;
            day = day.minusDays(1);
        }
        return n;
    }

    /** 처음 도장을 찍은 날(없으면 null) */
    public LocalDate first() {
        return days.isEmpty() ? null : days.first();
    }

    /** 저장용 글자: 날짜를 차례대로 쉼표로 잇는다(예: 2026-11-27,2026-11-28). */
    public String toText() {
        StringBuilder text = new StringBuilder();
        for (LocalDate day : days) {
            if (text.length() > 0) text.append(',');
            text.append(day);
        }
        return text.toString();
    }

    /** toText 로 만든 글자를 읽는다. 망가진 날짜는 건너뛴다(앱이 죽지 않게). */
    public static StampBook fromText(String text) {
        StampBook book = new StampBook();
        if (text == null) return book;
        for (String part : text.split(",")) {
            try {
                if (!part.trim().isEmpty()) book.add(LocalDate.parse(part.trim()));
            } catch (RuntimeException e) {
                // 건너뜀
            }
        }
        return book;
    }
}
