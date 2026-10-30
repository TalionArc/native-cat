package com.nativecat;

/**
 * 냥이 대사. 담당: 팀원 A
 * 냥이 그림은 냥이 방과 퀴즈 화면 모두 CatView 가 직접 그린다.
 */
public class CatLook {

    // 기분 번호(0 배부름, 1 배고픔, 2 삐짐, 3 가출) 순서
    private static final String[] SPEECH = {
            "배불러요! 오늘도 같이 공부하자냥",
            "배고파요… 단어 하나만 먹여 줘냥",
            "흥, 삐졌다냥. 퀴즈 풀어 주면 풀릴지도요",
            "짐 싸는 중이다냥… 얼른 돌아와요!"
    };

    public static String speechFor(int mood) {
        return SPEECH[mood];
    }
}
