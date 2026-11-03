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
        // TODO(B-12): 위 규칙대로 거른다. 지금은 가짜로 거르지 않고 전부 돌려준다.
        return new ArrayList<>(words);
    }
}
