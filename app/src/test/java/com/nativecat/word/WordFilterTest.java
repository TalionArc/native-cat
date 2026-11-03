package com.nativecat.word;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** [B-12] 전부 초록이면 B-12 끝. 이 파일은 고치지 않는다. */
public class WordFilterTest {

    private static final Word APPLE = new Word("apple", "사과", Word.BASIC);
    private static final Word APPLY = new Word("apply", "지원하다", Word.TOEIC);
    private static final Word CAT = new Word("cat", "고양이", Word.BASIC);
    private static final List<Word> WORDS = Arrays.asList(APPLE, APPLY, CAT);

    @Test
    public void 전체에_검색어가_없으면_전부() {
        assertEquals(WORDS, WordFilter.filter(WORDS, WordFilter.ALL, ""));
        assertEquals(WORDS, WordFilter.filter(WORDS, null, null));
    }

    @Test
    public void 묶음으로_거른다() {
        assertEquals(Arrays.asList(APPLE, CAT), WordFilter.filter(WORDS, Word.BASIC, ""));
        assertEquals(Collections.singletonList(APPLY), WordFilter.filter(WORDS, Word.TOEIC, ""));
    }

    @Test
    public void 영어로_찾는다() {
        assertEquals(Arrays.asList(APPLE, APPLY), WordFilter.filter(WORDS, WordFilter.ALL, "app"));
    }

    @Test
    public void 영어는_대소문자를_가리지_않는다() {
        assertEquals(Arrays.asList(APPLE, APPLY), WordFilter.filter(WORDS, WordFilter.ALL, "APP"));
    }

    @Test
    public void 묶음과_검색어를_같이_쓴다() {
        assertEquals(Collections.singletonList(APPLE), WordFilter.filter(WORDS, Word.BASIC, "app"));
    }

    @Test
    public void 뜻으로도_찾는다() {
        assertEquals(Collections.singletonList(CAT), WordFilter.filter(WORDS, WordFilter.ALL, "고양"));
    }

    @Test
    public void 검색어_앞뒤_공백은_무시한다() {
        assertEquals(Collections.singletonList(CAT), WordFilter.filter(WORDS, WordFilter.ALL, "  cat  "));
        assertEquals(WORDS, WordFilter.filter(WORDS, WordFilter.ALL, "   "));
    }

    @Test
    public void 없으면_빈_목록() {
        assertEquals(0, WordFilter.filter(WORDS, WordFilter.ALL, "zzz").size());
    }

    @Test
    public void 받은_목록은_바꾸지_않는다() {
        List<Word> words = new ArrayList<>(WORDS);
        List<Word> result = WordFilter.filter(words, Word.BASIC, "");
        result.clear();
        assertEquals(WORDS, words);
    }
}
