package com.nativecat.word;

import java.util.ArrayList;
import java.util.List;

/**
 * 단어장 화면의 거르기와 검색. 담당: 팀원 B
 * 화면과 상관없는 순수 자바라 테스트로 확인한다.
 */
public class WordFilter {

    /** 묶음으로 거르지 않을 때 쓰는 이름 */
    public static final String ALL = "전체";

    /**
     * [B-12] words 에서 조건에 맞는 단어만 원래 순서대로 새 목록으로 돌려준다. words 는 바꾸지 않는다.
     *  - group 이 null 이거나 ALL 이면 묶음으로 거르지 않는다. 아니면 word.group 이 group 과 같은 단어만.
     *  - query 는 앞뒤 공백을 지운다. null 이거나 비면 검색으로 거르지 않는다.
     *  - 검색어가 있으면 영어나 뜻에 검색어가 들어 있는 단어만. 영어는 대소문자를 가리지 않는다.
     * 예: ("기본", "app") → apple, ("전체", "고양") → cat
     */
    public static List<Word> filter(List<Word> words, String group, String query) {
        List<Word> result = new ArrayList<>();
        if (words == null) {
            return result;
        }

        boolean filterByGroup = group != null && !ALL.equals(group);
        String trimmedQuery = (query == null) ? "" : query.trim();
        boolean hasQuery = !trimmedQuery.isEmpty();
        String lowerQuery = trimmedQuery.toLowerCase();

        for (Word word : words) {
            if (word == null) {
                continue;
            }

            if (filterByGroup && !group.equals(word.group)) {
                continue;
            }

            if (hasQuery) {
                String lowerEnglish = (word.english == null) ? "" : word.english.toLowerCase();
                String meaning = (word.meaning == null) ? "" : word.meaning;
                String lowerMeaning = meaning.toLowerCase();

                boolean matchesEnglish = lowerEnglish.contains(lowerQuery);
                boolean matchesMeaning = meaning.contains(trimmedQuery) || lowerMeaning.contains(lowerQuery);
                if (!matchesEnglish && !matchesMeaning) {
                    continue;
                }
            }

            result.add(word);
        }

        return result;
    }
}