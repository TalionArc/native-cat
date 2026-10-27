package com.nativecat.word;

import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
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
        List<String> choices = new ArrayList<>();

        if (words == null || answer == null) {
            return new Question(answer, choices, 0);
        }

        // 1. 다른 뜻 후보 목록 만들기 (정답의 뜻과 같거나 중복되는 뜻 제외)
        List<String> otherMeanings = new ArrayList<>();
        for (Word word : words) {
            if (word != null) {
                String meaning = word.meaning;
                // 정답 뜻과 다르고, 아직 후보에 포함되지 않은 뜻일 때만 추가
                if (!meaning.equals(answer.meaning) && !otherMeanings.contains(meaning)) {
                    otherMeanings.add(meaning);
                }
            }
        }

        // 2. 다른 뜻 후보들을 random을 이용해 섞기
        if (random != null) {
            Collections.shuffle(otherMeanings, random);
        }

        // 3. 앞에서 최대 3개까지 고르기
        int takeCount = Math.min(3, otherMeanings.size());
        for (int i = 0; i < takeCount; i++) {
            choices.add(otherMeanings.get(i));
        }

        // 4. 정답 뜻 넣기
        choices.add(answer.meaning);

        // 5. 전체 보기 다시 섞기
        if (random != null) {
            Collections.shuffle(choices, random);
        }

        // 6. 섞은 뒤 정답 뜻이 있는 자리(인덱스) 찾기
        int answerIndex = choices.indexOf(answer.meaning);

        return new Question(answer, choices, answerIndex);
    }
}
