package com.nativecat.word;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** [B-1] 전부 초록이면 B-1 끝. 이 파일은 고치지 않는다. */
public class WordParserTest {

    @Test
    public void 기본_한_줄() {
        assertEquals(new Word("apple", "사과"), WordParser.parseLine("apple,사과"));
    }

    @Test
    public void 앞뒤_공백은_지운다() {
        assertEquals(new Word("apple", "사과"), WordParser.parseLine("  apple , 사과  "));
    }

    @Test
    public void 첫_쉼표에서만_나눈다() {
        assertEquals(new Word("run", "달리다, 운영하다"), WordParser.parseLine("run,달리다, 운영하다"));
    }

    @Test
    public void 빈_줄은_null() {
        assertNull(WordParser.parseLine(""));
        assertNull(WordParser.parseLine("   "));
        assertNull(WordParser.parseLine(null));
    }

    @Test
    public void 샵으로_시작하면_주석이라_null() {
        assertNull(WordParser.parseLine("# 영어,뜻"));
        assertNull(WordParser.parseLine("   # 들여 쓴 주석"));
    }

    @Test
    public void 쉼표가_없으면_null() {
        assertNull(WordParser.parseLine("apple 사과"));
    }

    @Test
    public void 영어나_뜻이_비면_null() {
        assertNull(WordParser.parseLine(",사과"));
        assertNull(WordParser.parseLine("apple,"));
        assertNull(WordParser.parseLine("apple,   "));
    }

    @Test
    public void 여러_줄은_틀린_줄을_건너뛴다() {
        List<String> lines = Arrays.asList("# 단어장", "apple,사과", "", "book,책", "잘못된 줄");
        assertEquals(Arrays.asList(new Word("apple", "사과"), new Word("book", "책")),
                WordParser.parseAll(lines));
    }
}
