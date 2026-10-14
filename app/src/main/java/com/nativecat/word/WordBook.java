package com.nativecat.word;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * [B-2] res/raw/words.txt 를 읽어 단어 목록을 만든다. 담당: 팀원 B (교재 9주 파일 처리)
 *
 *  - 파일은 UTF-8 이고 한 줄에 단어 하나("apple,사과")다.
 *  - 줄을 Word 로 바꾸는 일은 WordParser.parseAll 을 쓴다.
 */
public class WordBook {

    public static List<Word> load(Context context) {
        // TODO(B-2): context.getResources().openRawResource(R.raw.words) 로 파일을 열고
        //  BufferedReader 로 한 줄씩 읽어 List<String> 에 모은 뒤 WordParser.parseAll 로 바꿔 돌려준다.
        //  한글이 깨지지 않게 InputStreamReader 에 StandardCharsets.UTF_8 을 넘긴다.
        //  지금은 화면이 돌아가게 가짜 단어 5개를 돌려준다.
        return sample();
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
