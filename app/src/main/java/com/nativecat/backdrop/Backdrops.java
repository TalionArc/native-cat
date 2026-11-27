package com.nativecat.backdrop;

/**
 * 배경 id 와 그림(Backdrop)을 잇는다. 담당: 팀원 A
 * id 는 상점 물건 id(ShopItem.ALL)와 같다. 모르는 id 면 기본 배경을 준다.
 * 배경 그림은 상태를 갖지 않아서(그릴 때마다 Paint 와 Path 를 새로 만든다) 하나씩만 만들어 같이 쓴다.
 */
public final class Backdrops {

    /** 처음부터 가진 기본 배경 */
    public static final String DEFAULT = "bg_modern";

    private static final Backdrop MODERN = new ModernBackdrop(), SAKURA = new SakuraBackdrop(),
            BEACH = new BeachBackdrop(), SNOW = new SnowBackdrop(), CASTLE = new CastleBackdrop(),
            SPACE = new SpaceBackdrop();

    private Backdrops() {
    }

    public static Backdrop get(String id) {
        if (id == null) return MODERN;
        switch (id) {
            case "bg_sakura":
                return SAKURA;
            case "bg_beach":
                return BEACH;
            case "bg_snow":
                return SNOW;
            case "bg_castle":
                return CASTLE;
            case "bg_space":
                return SPACE;
            default:
                return MODERN;
        }
    }
}
