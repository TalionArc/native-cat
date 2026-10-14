package com.nativecat.growth;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * [C-1][C-2] 진화 규칙 확인. 이 파일은 고치지 않는다.
 * 지금 기준(STAGE_START)은 0, 30, 80, 150, 250 이다.
 * C-1이 끝나면 stageFor 로 시작하는 테스트가, C-2가 끝나면 나머지가 초록이 된다.
 */
public class GrowthRulesTest {

    private static final int[] S = GrowthRules.STAGE_START;
    private static final int LAST = S.length - 1;

    @Test
    public void stageFor_처음엔_아기냥() {
        assertEquals(0, GrowthRules.stageFor(0));
    }

    @Test
    public void stageFor_기준에_딱_맞으면_그_단계() {
        for (int i = 0; i < S.length; i++) {
            assertEquals("외운 단어 " + S[i] + "개", i, GrowthRules.stageFor(S[i]));
        }
    }

    @Test
    public void stageFor_기준_하나_전이면_아래_단계() {
        for (int i = 1; i < S.length; i++) {
            assertEquals("외운 단어 " + (S[i] - 1) + "개", i - 1, GrowthRules.stageFor(S[i] - 1));
        }
    }

    @Test
    public void stageFor_아주_많이_외워도_원어민냥까지() {
        assertEquals(LAST, GrowthRules.stageFor(100000));
    }

    @Test
    public void stageFor_음수면_아기냥() {
        assertEquals(0, GrowthRules.stageFor(-5));
    }

    @Test
    public void wordsToNextStage_단계_시작점에서는_다음_기준까지_전부() {
        for (int i = 0; i < LAST; i++) {
            assertEquals("외운 단어 " + S[i] + "개", S[i + 1] - S[i], GrowthRules.wordsToNextStage(S[i]));
        }
    }

    @Test
    public void wordsToNextStage_기준_하나_전이면_1() {
        for (int i = 1; i < S.length; i++) {
            assertEquals("외운 단어 " + (S[i] - 1) + "개", 1, GrowthRules.wordsToNextStage(S[i] - 1));
        }
    }

    @Test
    public void wordsToNextStage_원어민냥이면_0() {
        assertEquals(0, GrowthRules.wordsToNextStage(S[LAST]));
        assertEquals(0, GrowthRules.wordsToNextStage(100000));
    }

    @Test
    public void wordsToNextStage_음수면_처음부터_센다() {
        assertEquals(S[1], GrowthRules.wordsToNextStage(-5));
    }
}
