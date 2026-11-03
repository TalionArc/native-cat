package com.nativecat.growth;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 가진 아이템(이름 → 개수)을 저장할 글자로 바꾸고, 다시 되살린다. 담당: 팀원 C
 * SharedPreferences(교재 13주)에 글자 하나로 넣어 두려고 쓴다.
 *
 * 글자 형식: "이름=개수"를 ";"로 이어 붙인다. 예: "food=3;snack=1"
 */
public class ItemSave {

    /**
     * [C-11] 표를 글자로. items 순서대로 쓰고, 개수가 0 이하인 것은 뺀다. 비어 있으면 "".
     * 예: {food=3, snack=1} → "food=3;snack=1", {food=0, yarn=1} → "yarn=1"
     */
    public static String toText(Map<String, Integer> items) {
        // TODO(C-11): 위 규칙대로 만든다. 지금은 가짜로 늘 빈 글자다(아무것도 저장되지 않는다).
        return "";
    }

    /**
     * [C-12] 글자를 표로. 순서를 지키게 LinkedHashMap 으로 만든다.
     * null 이나 빈 글자면 빈 표. 앞뒤 공백은 무시한다.
     * 망가진 조각(빈 조각, "=" 없음, 이름이 빔, 개수가 숫자가 아님, 개수가 0 이하)은 건너뛴다.
     * 예: "food=3;snack=1" → {food=3, snack=1}, "food=abc;yarn=1" → {yarn=1}
     */
    public static Map<String, Integer> fromText(String text) {
        // TODO(C-12): 위 규칙대로 만든다. 지금은 가짜로 늘 빈 표다(아무것도 불러오지 않는다).
        return new LinkedHashMap<>();
    }
}
