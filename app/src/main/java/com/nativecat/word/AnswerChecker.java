package com.nativecat.word;

/**
 * [B-4] 철자 쓰기 문제를 채점한다. 담당: 팀원 B
 *
 * 규칙 (예시는 test 폴더의 AnswerCheckerTest.java)
 *  - 앞뒤 공백은 무시한다. " apple " 은 정답이다.
 *  - 대소문자는 상관없다. "Apple", "APPLE" 도 정답이다.
 *  - typed 가 null 이거나 공백뿐이면 오답이다.
 */
public class AnswerChecker {

    public static boolean isCorrectSpelling(String typed, Word word) {
        // TODO(B-4): 위 규칙대로 만든다. 지금은 글자가 완전히 같을 때만 정답으로 본다.
        return typed != null && typed.equals(word.english);
    }
}
