package com.nativecat;

/**
 * 냥이 대사. 담당: 팀원 A
 * 냥이 그림은 냥이 방과 퀴즈 화면 모두 CatView 가 직접 그린다.
 *
 * 말투는 평범한 반말이고 부탁은 "~줘"로 한다. 냥은 잘 붙는 몇 줄(냥!, 어지럽다냥, 흔들지 말라냥,
 * 맛있다냥, 발음 좋다냥, 거냥?, 어울리냥?, 사료와 간식을 입까지 끌어 달라는 말)에만 붙인다. 오류와 권한 안내는 원인을 그대로 말한다.
 */
public class CatLook {

    // 기분 번호(0 배부름, 1 배고픔, 2 삐짐, 3 가출) 순서. 배고픔 알림도 1~3을 그대로 쓴다.
    private static final String[] SPEECH = {
            "배불러~",
            "배고파… 퀴즈 풀어 줘.",
            "흥, 삐졌어. 퀴즈 풀고 달래 줘.",
            "짐 싸는 중이야… 돌아와 줘."
    };

    // 기분 0(배부름 41 이상) 가운데 이 값부터만 "배불러~"라고 한다
    private static final int FULL_SPEECH_FROM = 81;

    public static String speechFor(int mood) {
        return SPEECH[mood];
    }

    /** 냥이 방 말풍선. 배부름 41~80은 아직 가득 차지 않았으니 "기분 좋아!" */
    public static String speechFor(int mood, int fullness) {
        if (mood == 0 && fullness < FULL_SPEECH_FROM) return "기분 좋아!";
        return SPEECH[mood];
    }
}
