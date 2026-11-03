package com.nativecat.growth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * [C-11][C-12] 아이템 저장 확인. 이 파일은 고치지 않는다.
 * C-11이 끝나면 toText 로 시작하는 테스트가, C-12가 끝나면 fromText 로 시작하는 테스트가 초록이 된다.
 */
public class ItemSaveTest {

    // 순서를 지키는 표를 만든다. items("food", 3, "snack", 1) → {food=3, snack=1}
    private static Map<String, Integer> items(Object... nameAndCount) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < nameAndCount.length; i += 2) {
            map.put((String) nameAndCount[i], (Integer) nameAndCount[i + 1]);
        }
        return map;
    }

    @Test
    public void toText_여러_개는_순서대로_이어_붙인다() {
        assertEquals("food=3;snack=1", ItemSave.toText(items("food", 3, "snack", 1)));
    }

    @Test
    public void toText_하나() {
        assertEquals("ribbon=1", ItemSave.toText(items("ribbon", 1)));
    }

    @Test
    public void toText_비었으면_빈_글자() {
        assertEquals("", ItemSave.toText(items()));
    }

    @Test
    public void toText_0개_이하는_뺀다() {
        assertEquals("yarn=1", ItemSave.toText(items("food", 0, "yarn", 1, "hat", -1)));
    }

    @Test
    public void fromText_여러_개를_순서대로() {
        Map<String, Integer> result = ItemSave.fromText("food=3;snack=1");
        assertEquals(Arrays.asList("food", "snack"), Arrays.asList(result.keySet().toArray()));
        assertEquals(Integer.valueOf(3), result.get("food"));
        assertEquals(Integer.valueOf(1), result.get("snack"));
    }

    @Test
    public void fromText_비었거나_null이면_빈_표() {
        assertTrue(ItemSave.fromText("").isEmpty());
        assertTrue(ItemSave.fromText(null).isEmpty());
    }

    @Test
    public void fromText_앞뒤_공백은_무시() {
        assertEquals(items("food", 3, "yarn", 1), ItemSave.fromText(" food = 3 ; yarn=1 "));
    }

    @Test
    public void fromText_빈_조각은_건너뛴다() {
        assertEquals(items("food", 3, "yarn", 1), ItemSave.fromText("food=3;;yarn=1"));
    }

    @Test
    public void fromText_숫자가_아니면_건너뛴다() {
        assertEquals(items("yarn", 1), ItemSave.fromText("food=abc;yarn=1"));
    }

    @Test
    public void fromText_등호가_없으면_건너뛴다() {
        assertEquals(items("yarn", 1), ItemSave.fromText("food;yarn=1"));
    }

    @Test
    public void fromText_이름이_비면_건너뛴다() {
        assertEquals(items("yarn", 1), ItemSave.fromText("=3;yarn=1"));
    }

    @Test
    public void fromText_0개_이하는_건너뛴다() {
        assertTrue(ItemSave.fromText("food=0;yarn=-2").isEmpty());
    }

    @Test
    public void fromText_toText로_만든_글자를_되살린다() {
        Map<String, Integer> original = items("food", 5, "snack", 2, "ribbon", 1);
        Map<String, Integer> restored = ItemSave.fromText(ItemSave.toText(original));
        assertEquals(original, restored);
        assertEquals(Arrays.asList(original.keySet().toArray()), Arrays.asList(restored.keySet().toArray()));
    }
}
