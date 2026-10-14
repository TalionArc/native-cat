package com.nativecat.word;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** [B-4] 전부 초록이면 B-4 끝. 이 파일은 고치지 않는다. */
public class AnswerCheckerTest {

    private final Word apple = new Word("apple", "사과");

    @Test
    public void 똑같이_쓰면_정답() {
        assertTrue(AnswerChecker.isCorrectSpelling("apple", apple));
    }

    @Test
    public void 대소문자는_상관없다() {
        assertTrue(AnswerChecker.isCorrectSpelling("Apple", apple));
        assertTrue(AnswerChecker.isCorrectSpelling("APPLE", apple));
    }

    @Test
    public void 앞뒤_공백은_무시한다() {
        assertTrue(AnswerChecker.isCorrectSpelling("  apple ", apple));
    }

    @Test
    public void 철자가_다르면_오답() {
        assertFalse(AnswerChecker.isCorrectSpelling("aple", apple));
        assertFalse(AnswerChecker.isCorrectSpelling("apples", apple));
    }

    @Test
    public void 비어_있으면_오답() {
        assertFalse(AnswerChecker.isCorrectSpelling("", apple));
        assertFalse(AnswerChecker.isCorrectSpelling("   ", apple));
        assertFalse(AnswerChecker.isCorrectSpelling(null, apple));
    }
}
