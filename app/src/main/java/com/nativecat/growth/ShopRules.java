package com.nativecat.growth;

/**
 * 상점과 사료 봉지가 쓰는 규칙. 담당: 팀원 C
 * 상점 화면(ShopActivity, 팀원 A)이 이 메서드들을 부른다.
 */
public class ShopRules {

    /**
     * [C-10] 가진 코인 coins 로 값이 price 인 물건을 살 수 있으면 true.
     * 값이 음수면(잘못된 값) false.
     * 예: (20, 10) → true, (10, 10) → true, (9, 10) → false, (0, 0) → true, (50, -5) → false
     */
    public static boolean canBuy(int coins, int price) {
        // 가격이 음수면 잘못된 값이므로 구매할 수 없다.
        if (price < 0) {
            return false;
        }

// 가진 코인이 가격과 같거나 더 많으면 구매할 수 있다.
        return coins >= price;

    }

    /**
     * [C-10] 물건을 사고 남는 코인. 살 수 없으면(canBuy 가 false) 코인을 줄이지 않는다.
     * 예: (20, 10) → 10, (10, 10) → 0, (9, 10) → 9
     */
    public static int pay(int coins, int price) {
        if (canBuy(coins, price)) {
            return coins - price;
        }
        return coins;

    }
}
