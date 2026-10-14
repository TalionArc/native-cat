package com.nativecat.word;

import java.util.ArrayList;
import java.util.List;

/**
 * [B-5] 오답 노트. 틀린 단어를 모아 둔다. 담당: 팀원 B
 * 지금은 메모리에만 둔다. 파일에 저장하는 일은 나중 카드에서 한다.
 *
 * 규칙 (예시는 test 폴더의 WrongNoteTest.java)
 *  - add: 이미 있는 단어면 다시 넣지 않는다.
 *  - remove: 없는 단어면 아무 일도 하지 않는다.
 *  - all: 넣은 순서대로 돌려준다. 돌려준 목록을 밖에서 고쳐도 노트 안은 바뀌지 않아야 한다(복사본).
 */
public class WrongNote {
    private final List<Word> words = new ArrayList<>();

    public void add(Word word) {
        // TODO(B-5): 이미 있으면 넣지 않게 한다. 지금은 같은 단어가 여러 번 들어간다.
        words.add(word);
    }

    public void remove(Word word) {
        words.remove(word);
    }

    public List<Word> all() {
        // TODO(B-5): 복사본을 돌려준다. 지금은 안쪽 목록을 그대로 내준다.
        return words;
    }

    public boolean contains(Word word) {
        return words.contains(word);
    }

    public int size() {
        return words.size();
    }
}
