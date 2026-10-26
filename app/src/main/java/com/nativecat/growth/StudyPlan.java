package com.nativecat.growth;

import java.time.LocalDate;

/** 시험 날짜에 맞춘 공부 계획. 담당: 팀원 C */
public class StudyPlan {

    /**
     * [C-3] today 부터 exam 까지 남은 날 수.
     * 같은 날이면 0, 시험이 지났으면 음수다.
     * 예: 10/14 → 10/20 은 6, 12/31 → 다음 해 1/1 은 1, 10/20 → 10/14 는 -6
     */
    public static int daysLeft(LocalDate today, LocalDate exam) {
        // 오늘부터 시험일까지의 날짜 차이를 구하고 int형으로 변환하여 반환한다.
        return (int) java.time.temporal.ChronoUnit.DAYS.between(today, exam);
    }

    /**
     * [C-4] 하루에 외울 단어 수. 남은 단어를 남은 날로 나누고 올림한다.
     * 예: (100, 10) → 10, (101, 10) → 11, (5, 10) → 1
     * 남은 날이 0 이하면 남은 단어 전부, 남은 단어가 0 이하면 0.
     */
    public static int dailyGoal(int wordsLeft, int daysLeft) {
        // 남은 단어 수가 0 이하이면 외울 단어가 없으므로 0을 반환한다.
        if (wordsLeft <= 0){
            return 0;
        }

        //시험 당일이거나 시험이 지났으면 남은 단어 수 전부를 반환한다.
        if (daysLeft <= 0){
            return wordsLeft;
        }
        return (int) Math.ceil((double) wordsLeft / daysLeft);
    }
}
