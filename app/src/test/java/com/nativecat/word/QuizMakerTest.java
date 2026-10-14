package com.nativecat.word;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** [B-3] 전부 초록이면 B-3 끝. 이 파일은 고치지 않는다. */
public class QuizMakerTest {

    private final List<Word> words = Arrays.asList(
            new Word("apple", "사과"),
            new Word("book", "책"),
            new Word("cat", "고양이"),
            new Word("dream", "꿈"),
            new Word("happy", "행복한"),
            new Word("river", "강"));

    @Test
    public void 보기는_4개이고_정답이_한_번_들어간다() {
        Word answer = words.get(2);
        Question q = QuizMaker.makeMeaningQuestion(words, answer, new Random(1));
        assertEquals(4, q.choices.size());
        assertEquals(answer, q.word);
        assertEquals("고양이", q.choices.get(q.answerIndex));
        assertEquals(1, Collections.frequency(q.choices, "고양이"));
    }

    @Test
    public void 보기는_모두_단어장_속_뜻이고_겹치지_않는다() {
        Set<String> meanings = new HashSet<>();
        for (Word w : words) meanings.add(w.meaning);
        for (int seed = 0; seed < 30; seed++) {
            Question q = QuizMaker.makeMeaningQuestion(words, words.get(seed % words.size()), new Random(seed));
            assertEquals("보기가 겹친다: " + q.choices, q.choices.size(), new HashSet<>(q.choices).size());
            assertTrue("단어장에 없는 보기가 있다: " + q.choices, meanings.containsAll(q.choices));
        }
    }

    @Test
    public void 정답_자리가_섞인다() {
        Set<Integer> spots = new HashSet<>();
        for (int seed = 0; seed < 30; seed++) {
            spots.add(QuizMaker.makeMeaningQuestion(words, words.get(0), new Random(seed)).answerIndex);
        }
        assertTrue("정답이 늘 같은 자리에 있다", spots.size() >= 2);
    }

    @Test
    public void 단어가_적으면_있는_만큼만() {
        List<Word> few = Arrays.asList(new Word("apple", "사과"), new Word("book", "책"));
        Question q = QuizMaker.makeMeaningQuestion(few, few.get(0), new Random(1));
        assertEquals(2, q.choices.size());
        assertEquals("사과", q.choices.get(q.answerIndex));
    }

    @Test
    public void 정답과_뜻이_같은_다른_단어는_보기에서_뺀다() {
        List<Word> same = Arrays.asList(
                new Word("big", "큰"),
                new Word("large", "큰"),
                new Word("cat", "고양이"),
                new Word("book", "책"),
                new Word("dream", "꿈"));
        for (int seed = 0; seed < 30; seed++) {
            Question q = QuizMaker.makeMeaningQuestion(same, same.get(0), new Random(seed));
            assertEquals(1, Collections.frequency(q.choices, "큰"));
            assertEquals(4, q.choices.size());
        }
    }
}
