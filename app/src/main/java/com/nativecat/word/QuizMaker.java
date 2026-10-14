package com.nativecat.word;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * [B-3] 뜻 고르기 문제를 만든다. 담당: 팀원 B
 *
 * 규칙 (예시는 test 폴더의 QuizMakerTest.java)
 *  - 보기는 최대 4개이고, 그중 하나는 answer 의 뜻이다.
 *  - 나머지 보기는 words 안 다른 단어들의 뜻에서 고른다.
 *  - 같은 뜻이 보기에 두 번 나오면 안 된다. answer 와 뜻이 같은 다른 단어도 빼야 한다.
 *  - 서로 다른 뜻이 4개가 안 되면 있는 만큼만 보기로 쓴다.
 *  - 보기 순서는 random 으로 섞는다. 예: Collections.shuffle(보기목록, random)
 *  - answerIndex 는 섞은 뒤 정답 뜻이 있는 자리다.
 */
public class QuizMaker {

    public static Question makeMeaningQuestion(List<Word> words, Word answer, Random random) {
        // TODO(B-3): 위 규칙대로 만든다. 지금은 정답이 늘 첫 번째인 가짜 문제를 돌려준다.
        List<String> choices = new ArrayList<>();
        choices.add(answer.meaning);
        choices.add("가짜 보기 1");
        choices.add("가짜 보기 2");
        choices.add("가짜 보기 3");
        return new Question(answer, choices, 0);
    }
}
