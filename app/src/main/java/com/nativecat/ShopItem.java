package com.nativecat;

import java.util.Arrays;
import java.util.List;

/**
 * 상점 물건 하나. 담당: 팀원 A
 * 값은 설계.md "임시 수치" 표와 같다. 바꾸려면 아래 ALL 목록의 숫자만 고친다.
 */
public class ShopItem {

    public static final int FOOD = 0;      // 사료 (먹으면 없어짐)
    public static final int SNACK = 1;     // 간식 (먹으면 없어짐)
    public static final int HEAD = 2;      // 머리 꾸미기 (한 번 사면 계속 가짐)
    public static final int NECK = 3;      // 목 꾸미기
    public static final int TOY = 4;       // 실뭉치 (한 번 사면 방에 놓임)
    public static final int ROOM = 5;      // 방 가구, 캣타워 (한 번 사면 방에 놓임)
    public static final int BACKDROP = 6;  // 냥이 방 배경 (한 번 사면 계속 가짐, 가진 것 중 하나를 골라 깐다)

    public final String id;       // 저장할 때 쓰는 이름이자 그림 이름(ItemArt)
    public final String name;
    public final String info;
    public final int price;
    public final int kind;
    public final String gives;    // 사면 늘어나는 물건 (사료 5개 묶음은 food)
    public final int amount;      // 사면 늘어나는 개수

    public ShopItem(String id, String name, String info, int price, int kind, String gives, int amount) {
        this.id = id;
        this.name = name;
        this.info = info;
        this.price = price;
        this.kind = kind;
        this.gives = gives;
        this.amount = amount;
    }

    public boolean isDeco() {
        return kind == HEAD || kind == NECK;
    }

    /** 한 번만 사는 물건(꾸미기, 실뭉치, 캣타워, 배경) */
    public boolean isKeep() {
        return isDeco() || kind == TOY || kind == ROOM || kind == BACKDROP;
    }

    public static final List<ShopItem> ALL = Arrays.asList(
            new ShopItem("food", "사료", "배부름 +40", 10, FOOD, "food", 1),
            new ShopItem("food5", "사료 5개", "하나에 8코인", 40, FOOD, "food", 5),
            new ShopItem("snack", "간식", "배부름 +10, 아주 좋아해요", 15, SNACK, "snack", 1),
            new ShopItem("yarn", "실뭉치", "방에서 굴리며 놀아요", 50, TOY, "yarn", 1),
            new ShopItem("cattower", "캣타워", "공부할수록 층이 늘어요", 150, ROOM, "cattower", 1),
            new ShopItem("ribbon", "리본", "머리에 달아요", 30, HEAD, "ribbon", 1),
            new ShopItem("bell", "방울 목걸이", "딸랑딸랑", 40, NECK, "bell", 1),
            new ShopItem("bowtie", "나비넥타이", "멋쟁이 냥이", 50, NECK, "bowtie", 1),
            new ShopItem("beanie", "털모자", "따뜻한 머리", 60, HEAD, "beanie", 1),
            new ShopItem("strawhat", "밀짚모자", "여름 냥이", 80, HEAD, "strawhat", 1),
            // 냥이 방 배경: 현대는 처음부터 가진 기본 배경이다(Backdrops.DEFAULT). 그림은 backdrop 패키지에 있다.
            new ShopItem("bg_modern", "현대", "포근한 기본 방이에요", 0, BACKDROP, "bg_modern", 1),
            new ShopItem("bg_sakura", "벚꽃 봄날", "꽃잎이 날려요", 120, BACKDROP, "bg_sakura", 1),
            new ShopItem("bg_beach", "여름 바닷가", "파도가 살랑거려요", 150, BACKDROP, "bg_beach", 1),
            new ShopItem("bg_snow", "눈 오는 겨울", "눈이 소복소복 와요", 200, BACKDROP, "bg_snow", 1),
            new ShopItem("bg_castle", "중세 판타지", "성 안 홀에서 쉬어요", 220, BACKDROP, "bg_castle", 1),
            new ShopItem("bg_space", "별빛 우주", "별이 반짝여요", 260, BACKDROP, "bg_space", 1));

    public static ShopItem find(String id) {
        for (ShopItem item : ALL) {
            if (item.id.equals(id)) return item;
        }
        return null;
    }
}
