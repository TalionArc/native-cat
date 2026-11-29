package com.nativecat.word;

import java.util.ArrayList;
import java.util.List;

/**
 * [B-1] 단어장 파일의 한 줄을 Word 로 바꾼다. 담당: 팀원 B
 *
 * 규칙 (예시는 test 폴더의 WordParserTest.java)
 *  - 한 줄 형식은 "영어,뜻" 이다. 예: "apple,사과"
 *  - 영어와 뜻의 앞뒤 공백은 지운다. "  apple , 사과 " → apple / 사과
 *  - 첫 번째 쉼표에서만 나눈다. "run,달리다, 운영하다" → run / 달리다, 운영하다
 *  - 아래 줄은 null 을 돌려준다.
 *    null, 빈 줄, '#'으로 시작하는 줄(주석), 쉼표가 없는 줄, 영어나 뜻이 비어 있는 줄
 */
public class WordParser {

    public static Word parseLine(String line) {
        if (line == null) {
            return null;
        }

        // 1. 앞뒤 공백 제거
        String trimmed = line.trim();

        // 2. 빈 줄이거나 '#'으로 시작하는 주석인 경우 null 반환
        if (trimmed.isEmpty() || trimmed.startsWith("#")) {
            return null;
        }

        // 3. 첫 번째 쉼표(,) 위치 찾기
        int commaIndex = trimmed.indexOf(',');
        if (commaIndex == -1) {
            return null; // 쉼표가 없으면 null
        }

        // 4. 쉼표를 기준으로 영어와 뜻 분리 후 각각 앞뒤 공백 제거
        String english = trimmed.substring(0, commaIndex).trim();
        String korean = trimmed.substring(commaIndex + 1).trim();

        // 5. 영어나 뜻 중 하나라도 비어 있는 경우 null 반환 (예: ",사과", "apple,", "apple,   ")
        if (english.isEmpty() || korean.isEmpty()) {
            return null;
        }

        return new Word(english, korean);
    }

    /** 여러 줄을 한꺼번에 바꾼다. parseLine 이 null 을 돌려준 줄은 건너뛴다. */
    public static List<Word> parseAll(List<String> lines) {
        List<Word> wordList = new ArrayList<>();
        if (lines == null) {
            return wordList;
        }

        for (String line : lines) {
            Word word = parseLine(line);
            if (word != null) {
                wordList.add(word);
            }
        }

        return wordList;
    }

    /**
     * [B-9] parseAll(lines)와 같지만, 만든 단어마다 묶음 이름 group 을 붙인다.
     * 예: parseAll(["apple,사과"], "토익") → [apple / 사과 / 토익]
     * 위의 parseAll(lines)는 지우지 않는다.
     */
    public static List<Word> parseAll(List<String> lines, String group) {
        List<Word> wordList = new ArrayList<>();
        if (lines == null) {
            return wordList;
        }

        for (String line : lines) {
            Word word = parseLine(line);
            if (word != null) {
                wordList.add(new Word(word.english, word.meaning, group));
            }
        }

        return wordList;
    }
}