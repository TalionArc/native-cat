package com.nativecat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDate;
import java.time.YearMonth;

/** 출석 도장판(StampBook) 계산. 담당: 팀원 A */
public class StampBookTest {

    private static LocalDate d(String text) {
        return LocalDate.parse(text);
    }

    @Test
    public void 하루에_도장은_하나만() {
        StampBook book = new StampBook();
        assertTrue(book.add(d("2026-11-28")));
        assertFalse(book.add(d("2026-11-28")));
        assertEquals(1, book.total());
        assertTrue(book.has(d("2026-11-28")));
        assertFalse(book.has(d("2026-11-27")));
    }

    @Test
    public void 달마다_센다() {
        StampBook book = StampBook.fromText("2026-10-31,2026-11-01,2026-11-15,2026-11-30,2026-12-01");
        assertEquals(3, book.countIn(YearMonth.of(2026, 11)));
        assertEquals(1, book.countIn(YearMonth.of(2026, 10)));
        assertEquals(1, book.countIn(YearMonth.of(2026, 12)));
        assertEquals(0, book.countIn(YearMonth.of(2027, 1)));
    }

    @Test
    public void 연속은_오늘이나_어제까지_이어진_날() {
        StampBook book = StampBook.fromText("2026-11-24,2026-11-26,2026-11-27");
        assertEquals(2, book.streak(d("2026-11-27")));  // 26, 27
        assertEquals(2, book.streak(d("2026-11-28")));  // 오늘 아직 안 찍음: 어제까지
        assertEquals(0, book.streak(d("2026-11-29")));  // 어제도 안 찍음: 끊김
        book.add(d("2026-11-28"));
        assertEquals(3, book.streak(d("2026-11-28")));
        book.add(d("2026-11-25"));
        assertEquals(5, book.streak(d("2026-11-28")));  // 24~28
    }

    @Test
    public void 달과_해를_넘어도_이어진다() {
        StampBook book = StampBook.fromText("2026-12-30,2026-12-31,2027-01-01");
        assertEquals(3, book.streak(d("2027-01-01")));
    }

    @Test
    public void 글자로_저장하고_다시_읽는다() {
        StampBook book = new StampBook();
        book.add(d("2026-11-28"));
        book.add(d("2026-11-03"));
        assertEquals("2026-11-03,2026-11-28", book.toText());
        StampBook back = StampBook.fromText(book.toText());
        assertEquals(2, back.total());
        assertEquals(d("2026-11-03"), back.first());
    }

    @Test
    public void 망가진_날짜는_건너뛴다() {
        StampBook book = StampBook.fromText("2026-11-03,,abc, 2026-11-05 ,2026-13-01");
        assertEquals(2, book.total());
        assertEquals(0, StampBook.fromText("").total());
        assertEquals(0, StampBook.fromText(null).total());
        assertNull(new StampBook().first());
    }

    @Test
    public void 사본은_따로_논다() {
        StampBook book = StampBook.fromText("2026-11-03");
        StampBook copy = new StampBook(book);
        copy.add(d("2026-11-04"));
        assertEquals(1, book.total());
        assertEquals(2, copy.total());
    }
}
