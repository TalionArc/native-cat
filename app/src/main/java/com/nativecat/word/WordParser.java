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
        // TODO(B-1): 위 규칙대로 만든다. 지금은 가짜로 늘 null 을 돌려준다.
        return null;
    }

    /** 여러 줄을 한꺼번에 바꾼다. parseLine 이 null 을 돌려준 줄은 건너뛴다. */
    public static List<Word> parseAll(List<String> lines) {
        // TODO(B-1): lines 를 하나씩 parseLine 에 넣고, null 이 아닌 것만 모아 돌려준다.
        return new ArrayList<>();
    }
}
