package com.nativecat.word;

import java.util.Objects;

/**
 * 단어 하나. 영어와 뜻을 담는다.
 * 모두가 쓰는 클래스라 고쳐야 하면 팀원 A에게 먼저 말한다.
 */
public class Word {
    public final String english;
    public final String meaning;

    public Word(String english, String meaning) {
        this.english = english;
        this.meaning = meaning;
    }

    // 영어와 뜻이 같으면 같은 단어로 본다. (contains, remove, assertEquals 가 이걸 쓴다)
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Word)) return false;
        Word other = (Word) o;
        return english.equals(other.english) && meaning.equals(other.meaning);
    }

    @Override
    public int hashCode() {
        return Objects.hash(english, meaning);
    }

    @Override
    public String toString() {
        return english + "," + meaning;
    }
}
