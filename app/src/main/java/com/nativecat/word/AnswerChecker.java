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

        // 1. typed가 null이거나 word 또는 word.english가 null인 경우 안전하게 false 반환
        if (typed == null || word == null || word.english == null) {
            return false;
        }

        // 2. 앞뒤 공백 제거
        String trimmedTyped = typed.trim();

        // 3. 공백을 제거한 후 빈 문자열("")인지 체크 (공백뿐인 입력 방지)
        if (trimmedTyped.isEmpty()) {
            return false;
        }

        // 4. 대소문자 무시하고 정답 단어와 일치하는지 비교
        return trimmedTyped.equalsIgnoreCase(word.english);
    }
}
