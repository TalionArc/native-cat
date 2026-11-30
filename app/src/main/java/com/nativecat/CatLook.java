package com.nativecat;

/**
 * 냥이 대사. 담당: 팀원 A
 * 냥이 그림은 냥이 방과 퀴즈 화면 모두 CatView 가 직접 그린다.
 *
 * 말투는 반말이다. 기분 좋을 때와 무난할 때 하는 말(배부름, 기분 좋음, 놀기, 먹기, 따라 말하기, 상점)은
 * 냥체(~다냥, ~달라냥)로 한다. 배고픔, 삐짐 말(알림 포함)과 배고파서 스스로 먹을 때는 냥을 빼고 "~줘"로 한다.
 * 가출 말은 냥체다. 퀴즈 뒤 "골골… 공부 잘했어!"는 냥이 없다.
 */
public class CatLook {

    // 기분 번호(0 배부름, 1 배고픔, 2 삐짐, 3 가출) 순서. 배고픔 알림도 1~3을 그대로 쓴다.
    private static final String[] SPEECH = {
            "배부르다냥!",
            "배고파… 퀴즈 풀어 줘.",
            "흥, 삐졌어. 퀴즈 풀고 달래 줘.",
            "퀴즈 풀어서 달래 주면 짐 풀겠다냥…"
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
