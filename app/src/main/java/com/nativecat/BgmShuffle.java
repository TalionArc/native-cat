package com.nativecat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * 배경 음악 고르기. 담당: 팀원 A
 * 무작위로 고르되 최근에 튼 GAP 곡(방금 곡과 그 앞 곡)은 빼고 남은 곡 중에서 고른다.
 * 곡이 4개면 처음 두 번 뒤로는 늘 남은 두 곡 중 하나라 각각 1/2 이고, 한 곡이 다시 나오려면 다른 곡이 두 번 나와야 한다.
 * 곡이 GAP 개 이하면 직전 곡까지만 뺀다(2곡이면 번갈아, 1곡이면 그 곡만).
 */
final class BgmShuffle {

    static final int GAP = 2;

    private final int count;
    private final Random random;
    private final Deque<Integer> recent = new ArrayDeque<>(); // 최근에 튼 곡(앞이 오래된 것)

    BgmShuffle(int count, Random random) {
        if (count <= 0) throw new IllegalArgumentException("곡이 하나는 있어야 한다");
        this.count = count;
        this.random = random;
    }

    /** 다음에 틀 곡 번호(0부터). */
    int next() {
        List<Integer> choices = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (!recent.contains(i)) choices.add(i);
        }
        int pick = choices.get(random.nextInt(choices.size()));
        recent.addLast(pick);
        while (recent.size() > Math.min(GAP, count - 1)) recent.removeFirst();
        return pick;
    }
}
