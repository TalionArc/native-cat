package com.nativecat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class BgmShuffleTest {

    @Test
    public void fourTracksNeverRepeatWithinTwo() {
        BgmShuffle shuffle = new BgmShuffle(4, new Random(1));
        int before2 = -1, before1 = -1;
        for (int i = 0; i < 10000; i++) {
            int pick = shuffle.next();
            assertTrue(pick >= 0 && pick < 4);
            assertNotEquals("바로 전 곡이 다시 나옴", before1, pick);
            assertNotEquals("두 곡 전 곡이 다시 나옴", before2, pick);
            before2 = before1;
            before1 = pick;
        }
    }

    @Test
    public void fourTracksEachOfTheTwoLeftIsHalf() {
        // 처음 두 곡 뒤로는 남은 두 곡 중 하나라서, 남은 두 곡 중 "번호가 작은 쪽"이 나오는 비율이 1/2 근처여야 한다
        BgmShuffle shuffle = new BgmShuffle(4, new Random(7));
        int before2 = shuffle.next(), before1 = shuffle.next();
        int lower = 0, n = 20000;
        for (int i = 0; i < n; i++) {
            int pick = shuffle.next();
            int other = -1;
            for (int t = 0; t < 4; t++) {
                if (t != before1 && t != before2 && t != pick) other = t;
            }
            if (pick < other) lower++;
            before2 = before1;
            before1 = pick;
        }
        double ratio = lower / (double) n;
        assertTrue("비율 " + ratio, ratio > 0.47 && ratio < 0.53);
    }

    @Test
    public void allFourTracksGetPlayed() {
        BgmShuffle shuffle = new BgmShuffle(4, new Random(3));
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < 100; i++) seen.add(shuffle.next());
        assertEquals(4, seen.size());
    }

    @Test
    public void twoTracksAlternate() {
        BgmShuffle shuffle = new BgmShuffle(2, new Random(5));
        int last = shuffle.next();
        for (int i = 0; i < 50; i++) {
            int pick = shuffle.next();
            assertEquals(1 - last, pick);
            last = pick;
        }
    }

    @Test
    public void oneTrackRepeats() {
        BgmShuffle shuffle = new BgmShuffle(1, new Random(9));
        for (int i = 0; i < 10; i++) assertEquals(0, shuffle.next());
    }
}
