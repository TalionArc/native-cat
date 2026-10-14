package com.nativecat;

/**
 * 냥이 그림과 대사. 담당: 팀원 A
 * 슬픈 얼굴과 밥 먹는 그림은 아직 아기냥 모습뿐이라 모든 단계에서 같이 쓴다.
 */
public class CatLook {

    private static final int[] STAGE_IMAGES = {
            R.drawable.cat_baby,
            R.drawable.cat_glasses,
            R.drawable.cat_bookworm,
            R.drawable.cat_grad,
            R.drawable.cat_native
    };

    // 기분 번호(0 배부름, 1 배고픔, 2 삐짐, 3 가출) 순서
    private static final String[] SPEECH = {
            "배불러요! 오늘도 같이 공부하자냥",
            "배고파요… 단어 하나만 먹여 줘냥",
            "흥, 삐졌다냥. 퀴즈 풀어 주면 풀릴지도요",
            "짐 싸는 중이다냥… 얼른 돌아와요!"
    };

    public static int imageFor(int stage, int mood) {
        if (mood >= 2) {
            return R.drawable.cat_sad;
        }
        return STAGE_IMAGES[stage];
    }

    public static String speechFor(int mood) {
        return SPEECH[mood];
    }
}
