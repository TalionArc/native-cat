package com.nativecat.word;

import com.nativecat.growth.CoinRules;

/**
 * 퀴즈 한 판의 점수판. 담당: 팀원 B
 * 퀴즈 화면이 답을 낼 때마다 record 를 부르고, 다 풀면 맞힌 수와 번 코인을 보여 준다.
 * 연속 정답이 UDADA_FROM 개째가 되면 냥이가 우다다(뛰어다니기)를 하고 코인이 2배가 된다.
 */
public class QuizScore {

    /** 연속 정답이 이 수 이상이면 우다다 */
    public static final int UDADA_FROM = 3;

    private int correctCount; // 맞힌 수
    private int wrongCount;   // 틀린 수
    private int combo;        // 지금 연속 정답 수
    private int coins;        // 이 판에 번 코인

    /**
     * 답 하나를 기록한다.
     * [B-7] 맞히면 correctCount 와 combo 를 1 올리고, 틀리면 wrongCount 를 1 올리고 combo 를 0으로 한다.
     * [B-8] 그다음 이 답으로 받는 코인을 coins 에 더한다: CoinRules.reward(correct, correct && isUdada())
     */
    public void record(boolean correct) {
        if (correct) {
            correctCount++;
            combo++;
        } else {
            wrongCount++;
            combo = 0;
        }
        // 연속 정답을 먼저 센 뒤에 불러야, 3개째 정답이 우다다(2배)로 들어간다.
        coins += CoinRules.reward(correct, correct && isUdada());
    }

    /** [B-7] 우다다 중인지. combo 가 UDADA_FROM 이상이면 true */
    public boolean isUdada() {
        return combo >= UDADA_FROM;
    }

    public int correctCount() {
        return correctCount;
    }

    public int wrongCount() {
        return wrongCount;
    }

    public int combo() {
        return combo;
    }

    public int coins() {
        return coins;
    }
}