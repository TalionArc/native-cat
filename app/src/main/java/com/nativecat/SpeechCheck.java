package com.nativecat;

import java.util.List;
import java.util.Locale;

/**
 * 발음 반응(②)에서 따라 말한 소리가 그 단어인지 본다. 담당: 팀원 A
 * 음성 인식(SpeechRecognizer)은 들은 말을 글자 후보 여러 개로 돌려준다. 그중 하나에 단어가 통째로 들어 있으면 맞힌 것으로 친다.
 * "Apple." 이나 "an apple" 처럼 대문자, 문장 부호, 앞뒤 말이 붙어도 된다. "apples" 처럼 모양이 다르면 틀린 것으로 본다.
 */
public final class SpeechCheck {

    private SpeechCheck() {
    }

    /** heard 후보 가운데 하나라도 word 를 말한 것이면 true */
    public static boolean matches(String word, List<String> heard) {
        String target = normalize(word);
        if (target.isEmpty() || heard == null) return false;
        for (String candidate : heard) {
            String said = normalize(candidate);
            if (said.equals(target) || (" " + said + " ").contains(" " + target + " ")) return true;
        }
        return false;
    }

    /** 말풍선에 "들은 말"로 보여 줄 첫 후보. 없으면 "" */
    public static String firstHeard(List<String> heard) {
        if (heard == null) return "";
        for (String candidate : heard) {
            if (candidate != null && !candidate.trim().isEmpty()) return candidate.trim();
        }
        return "";
    }

    // 소문자로 바꾸고, 영어 글자가 아닌 것(문장 부호, 붙임표)은 띄어쓰기로 바꾼 뒤 띄어쓰기를 하나로 줄인다.
    static String normalize(String text) {
        if (text == null) return "";
        String letters = text.toLowerCase(Locale.US).replaceAll("[^a-z']+", " ").replace("'", "");
        return letters.trim().replaceAll(" +", " ");
    }
}
