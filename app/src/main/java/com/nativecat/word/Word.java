package com.nativecat.word;

import java.util.Objects;

/**
 * 단어 하나. 영어와 뜻, 묶음(기본 또는 토익)을 담는다.
 * 모두가 쓰는 클래스라 고쳐야 하면 팀원 A에게 먼저 말한다.
 */
public class Word {
    public static final String BASIC = "기본";
    public static final String TOEIC = "토익";

    public final String english;
    public final String meaning;
    public final String group;   // 묶음. 단어장 화면에서 나눠 보고, 퀴즈는 기본부터 낸다.

    /** 묶음을 안 주면 기본 단어다. */
    public Word(String english, String meaning) {
        this(english, meaning, BASIC);
    }

    public Word(String english, String meaning, String group) {
        this.english = english;
        this.meaning = meaning;
        this.group = group;
    }

    // 영어와 뜻이 같으면 같은 단어로 본다. 묶음은 보지 않는다. (contains, remove, assertEquals 가 이걸 쓴다)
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
