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
        // 저장할 문자열을 만들기 위해 StringBuilder를 준비한다.
        StringBuilder text = new StringBuilder();

// 아이템을 Map에 들어 있는 순서대로 확인한다.
        for (Map.Entry<String, Integer> entry : items.entrySet()) {
            // 현재 아이템의 개수를 가져온다.
            int count = entry.getValue();

            // 개수가 0 이하면 저장하지 않고 다음 아이템으로 넘어간다.
            if (count <= 0) {
                continue;
            }

            // 앞에 저장한 아이템이 있을 때만 구분자 ';'를 붙인다.
            if (text.length() > 0) {
                text.append(';');
            }

            // 현재 아이템을 '이름=개수' 형식으로 붙인다.
            text.append(entry.getKey()).append('=').append(count);
        }

// 저장할 아이템이 하나도 없으면 빈 문자열이 반환된다.
        return text.toString();

    }

    /**
     * [C-12] 글자를 표로. 순서를 지키게 LinkedHashMap 으로 만든다.
     * null 이나 빈 글자면 빈 표. 앞뒤 공백은 무시한다.
     * 망가진 조각(빈 조각, "=" 없음, 이름이 빔, 개수가 숫자가 아님, 개수가 0 이하)은 건너뛴다.
     * 예: "food=3;snack=1" → {food=3, snack=1}, "food=abc;yarn=1" → {yarn=1}
     */
    public static Map<String, Integer> fromText(String text) {
        // 저장 문자열에 나온 순서를 유지할 빈 표를 만든다.
        Map<String, Integer> items = new java.util.LinkedHashMap<>();

// 저장된 문자열이 없으면 빈 표를 반환한다.
        if (text == null || text.isEmpty()) {
            return items;
        }

// 세미콜론으로 나눈 조각을 하나씩 확인한다.
        for (String part : text.split(";")) {
            // 이름과 개수를 나누는 첫 번째 '='의 위치를 찾는다.
            int equalsIndex = part.indexOf('=');

            // '='가 없으면 빈 조각이거나 잘못된 형식이므로 건너뛴다.
            if (equalsIndex < 0) {
                continue;
            }

            // '=' 앞은 이름, 뒤는 개수이며 각각 앞뒤 공백을 제거한다.
            String name = part.substring(0, equalsIndex).trim();
            String countText = part.substring(equalsIndex + 1).trim();

            // 이름이 비어 있으면 이 조각을 건너뛴다.
            if (name.isEmpty()) {
                continue;
            }

            try {
                // 개수 문자열을 정수로 바꾼다.
                int count = Integer.parseInt(countText);

                // 개수가 1 이상인 아이템만 표에 넣는다.
                if (count > 0) {
                    items.put(name, count);
                }
            } catch (NumberFormatException ignored) {
                // 개수가 정수로 변환되지 않으면 이 조각만 건너뛴다.
                continue;
            }
        }

// 정상적으로 읽은 아이템만 담은 표를 반환한다.
        return items;

    }
}
