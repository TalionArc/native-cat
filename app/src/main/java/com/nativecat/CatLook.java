package com.nativecat;

/**
 * 냥이 대사. 담당: 팀원 A
 * 냥이 그림은 냥이 방과 퀴즈 화면 모두 CatView 가 직접 그린다.
 */
public class CatLook {

    // 기분 번호(0 배부름, 1 배고픔, 2 삐짐, 3 가출) 순서
    private static final String[] SPEECH = {
            "배부르다냥!",
            "배고프다냥! 퀴즈 풀어 달라냥.",
            "삐졌다냥! 퀴즈로 풀어 달라냥.",
            "짐 싸는 중이다냥! 돌아와 달라냥."
    };

    // 기분 0(배부름 41 이상) 가운데 이 값부터만 "배부르다냥!"이라고 한다
    private static final int FULL_SPEECH_FROM = 81;

    public static String speechFor(int mood) {
        return SPEECH[mood];
    }

    /** 냥이 방 말풍선. 배부름 41~80은 아직 가득 차지 않았으니 "기분 좋다냥!" */
    public static String speechFor(int mood, int fullness) {
        if (mood == 0 && fullness < FULL_SPEECH_FROM) return "기분 좋다냥!";
        return SPEECH[mood];
    }
}
