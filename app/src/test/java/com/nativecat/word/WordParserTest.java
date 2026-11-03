package com.nativecat.word;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/**
 * [B-1][B-9] 이 파일은 고치지 않는다.
 * B-1이 끝나면 group 으로 시작하지 않는 테스트가, B-9가 끝나면 group 으로 시작하는 테스트가 초록이 된다.
 */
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

    @Test
    public void group_단어마다_묶음_이름이_붙는다() {
        List<String> lines = Arrays.asList("# 토익 단어", "apply,지원하다", "", "budget,예산");
        List<Word> words = WordParser.parseAll(lines, Word.TOEIC);
        assertEquals(Arrays.asList(new Word("apply", "지원하다"), new Word("budget", "예산")), words);
        assertEquals(Word.TOEIC, words.get(0).group);
        assertEquals(Word.TOEIC, words.get(1).group);
    }

    @Test
    public void group_기본_묶음도_붙는다() {
        List<Word> words = WordParser.parseAll(Arrays.asList("apple,사과"), Word.BASIC);
        assertEquals(Word.BASIC, words.get(0).group);
    }

    @Test
    public void group_null이면_빈_목록() {
        assertEquals(0, WordParser.parseAll(null, Word.TOEIC).size());
    }

    @Test
    public void group_원래_parseAll은_기본_묶음() {
        assertEquals(Word.BASIC, WordParser.parseAll(Arrays.asList("apple,사과")).get(0).group);
    }
}
