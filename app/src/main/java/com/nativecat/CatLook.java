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

    public static String speechFor(int mood) {
        return SPEECH[mood];
    }
}
