package com.nativecat.word;

import java.util.List;

/** 뜻 고르기 문제 하나. QuizMaker 가 만든다. */
public class Question {
    public final Word word;            // 정답 단어
    public final List<String> choices; // 보기 (최대 4개)
    public final int answerIndex;      // choices 안에서 정답 뜻이 있는 자리

    public Question(Word word, List<String> choices, int answerIndex) {
        this.word = word;
        this.choices = choices;
        this.answerIndex = answerIndex;
    }
}
