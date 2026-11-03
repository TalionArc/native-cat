package com.nativecat.word;

import android.content.Context;

import com.nativecat.R;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * [B-2] 단어장 파일을 읽어 단어 목록을 만든다. 담당: 팀원 B (교재 9주 파일 처리)
 *
 *  - 파일은 UTF-8 이고 한 줄에 단어 하나("apple,사과")다.
 *  - 줄을 Word 로 바꾸는 일은 WordParser.parseAll 을 쓴다.
 *  - 단어장은 res/raw/words_basic.txt(기본)와 words_toeic.txt(토익) 두 개다.
 *    지금은 기본만 읽는다. 둘 다 읽는 일은 B-9에서 한다.
 */
public class WordBook {

    public static List<Word> load(Context context) {
        List<String> lines = new ArrayList<>();

        // 파일 읽기 및 UTF-8 인코딩 적용 (try-with-resources 사용으로 안전하게 자원 해제)
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(context.getResources().openRawResource(R.raw.words_basic), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            // 예외 발생 시 빈 목록 반환
            return new ArrayList<>();
        }

        // B-1에서 만든 WordParser.parseAll을 이용해 List<Word>로 변환 후 반환
        return WordParser.parseAll(lines);
    }

    private static List<Word> sample() {
        List<Word> words = new ArrayList<>();
        words.add(new Word("apple", "사과"));
        words.add(new Word("book", "책"));
        words.add(new Word("cat", "고양이"));
        words.add(new Word("dream", "꿈"));
        words.add(new Word("happy", "행복한"));
        return words;
    }
}
