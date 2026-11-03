package com.nativecat.word;

import static com.nativecat.word.QuizScore.UDADA_FROM;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.nativecat.growth.CoinRules;

import org.junit.Test;

/**
 * [B-7][B-8] 퀴즈 점수판 확인. 이 파일은 고치지 않는다.
 * B-7이 끝나면 record, udada 로 시작하는 테스트가, B-8이 끝나면 coins 로 시작하는 테스트가 초록이 된다.
 * coins 테스트는 C의 CoinRules 를 불러 답을 맞춰 보므로, C-9가 아직이어도 B-8을 끝낼 수 있다.
 */
public class QuizScoreTest {

    // 맞힘을 times 번 기록한다.
    private static void correct(QuizScore score, int times) {
        for (int i = 0; i < times; i++) score.record(true);
    }

    @Test
    public void record_처음엔_모두_0() {
        QuizScore score = new QuizScore();
        assertEquals(0, score.correctCount());
        assertEquals(0, score.wrongCount());
        assertEquals(0, score.combo());
    }

    @Test
    public void record_맞히면_맞힌_수와_연속_정답이_오른다() {
        QuizScore score = new QuizScore();
        correct(score, 2);
        assertEquals(2, score.correctCount());
        assertEquals(2, score.combo());
        assertEquals(0, score.wrongCount());
    }

    @Test
    public void record_틀리면_연속_정답이_0() {
        QuizScore score = new QuizScore();
        correct(score, 2);
        score.record(false);
        assertEquals(2, score.correctCount());
        assertEquals(1, score.wrongCount());
        assertEquals(0, score.combo());
    }

    @Test
    public void record_틀린_뒤_다시_맞히면_1부터() {
        QuizScore score = new QuizScore();
        score.record(false);
        score.record(true);
        assertEquals(1, score.combo());
    }

    @Test
    public void udada_처음엔_아니다() {
        assertFalse(new QuizScore().isUdada());
    }

    @Test
    public void udada_기준_바로_전까지는_아니다() {
        QuizScore score = new QuizScore();
        correct(score, UDADA_FROM - 1);
        assertFalse(score.isUdada());
    }

    @Test
    public void udada_기준만큼_연속으로_맞히면_우다다() {
        QuizScore score = new QuizScore();
        correct(score, UDADA_FROM);
        assertTrue(score.isUdada());
        score.record(true);
        assertTrue(score.isUdada());
    }

    @Test
    public void udada_틀리면_끝난다() {
        QuizScore score = new QuizScore();
        correct(score, UDADA_FROM);
        score.record(false);
        assertFalse(score.isUdada());
    }

    @Test
    public void coins_답마다_CoinRules_만큼_더한다() {
        QuizScore score = new QuizScore();
        score.record(true);
        score.record(false);
        int expected = CoinRules.reward(true, false) + CoinRules.reward(false, false);
        assertEquals(expected, score.coins());
    }

    @Test
    public void coins_우다다가_된_정답부터_우다다로_센다() {
        QuizScore score = new QuizScore();
        correct(score, UDADA_FROM + 1);
        int expected = (UDADA_FROM - 1) * CoinRules.reward(true, false)  // 우다다 전
                + 2 * CoinRules.reward(true, true);                       // 우다다가 된 정답, 그다음 정답
        assertEquals(expected, score.coins());
    }

    @Test
    public void coins_틀리면_우다다_없이_다시_센다() {
        QuizScore score = new QuizScore();
        correct(score, UDADA_FROM);
        score.record(false);
        score.record(true);
        int expected = (UDADA_FROM - 1) * CoinRules.reward(true, false)
                + CoinRules.reward(true, true)
                + CoinRules.reward(false, false)
                + CoinRules.reward(true, false);
        assertEquals(expected, score.coins());
    }
}
