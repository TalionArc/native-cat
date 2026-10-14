package com.nativecat.word;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** [B-5] 전부 초록이면 B-5 끝. 이 파일은 고치지 않는다. */
public class WrongNoteTest {

    private final Word apple = new Word("apple", "사과");
    private final Word book = new Word("book", "책");

    @Test
    public void 넣은_순서대로_돌려준다() {
        WrongNote note = new WrongNote();
        note.add(apple);
        note.add(book);
        assertEquals(Arrays.asList(apple, book), note.all());
    }

    @Test
    public void 같은_단어는_한_번만() {
        WrongNote note = new WrongNote();
        note.add(apple);
        note.add(apple);
        assertEquals(1, note.size());
    }

    @Test
    public void 빼기() {
        WrongNote note = new WrongNote();
        note.add(apple);
        note.add(book);
        note.remove(apple);
        assertEquals(Collections.singletonList(book), note.all());
        assertFalse(note.contains(apple));
    }

    @Test
    public void 없는_단어를_빼도_괜찮다() {
        WrongNote note = new WrongNote();
        note.remove(apple);
        assertEquals(0, note.size());
    }

    @Test
    public void 돌려준_목록을_고쳐도_노트는_그대로() {
        WrongNote note = new WrongNote();
        note.add(apple);
        note.all().clear();
        assertEquals(1, note.size());
    }
}
