package com.nativecat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** 발음 반응(②)의 판정. A 몫이라 B, C 카드와 상관없이 통과해야 한다. */
public class SpeechCheckTest {

    @Test
    public void sameWordMatches() {
        assertTrue(SpeechCheck.matches("apple", Collections.singletonList("apple")));
    }

    @Test
    public void capitalAndPunctuationAreIgnored() {
        assertTrue(SpeechCheck.matches("apple", Collections.singletonList("Apple.")));
        assertTrue(SpeechCheck.matches("Library", Collections.singletonList("library!")));
    }

    @Test
    public void wordInsideSentenceMatches() {
        assertTrue(SpeechCheck.matches("apple", Collections.singletonList("an apple please")));
    }

    @Test
    public void anyCandidateCanMatch() {
        assertTrue(SpeechCheck.matches("dream", Arrays.asList("cream", "dream", "drum")));
    }

    @Test
    public void otherWordDoesNotMatch() {
        assertFalse(SpeechCheck.matches("apple", Arrays.asList("apples", "happy", "pineapple")));
    }

    @Test
    public void emptyHeardDoesNotMatch() {
        assertFalse(SpeechCheck.matches("apple", Collections.emptyList()));
        assertFalse(SpeechCheck.matches("apple", null));
        assertFalse(SpeechCheck.matches("", Collections.singletonList("")));
    }

    @Test
    public void firstHeardSkipsBlank() {
        assertEquals("cream", SpeechCheck.firstHeard(Arrays.asList(" ", "cream ", "dream")));
        assertEquals("", SpeechCheck.firstHeard(null));
    }
}
