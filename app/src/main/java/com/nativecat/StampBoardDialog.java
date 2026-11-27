package com.nativecat;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * 냥이 방 메뉴의 "출석 도장판" 창. 담당: 팀원 A (C 제안 ①)
 * 이번 달 달력(StampBoardView)과 그 달 도장 수, 이어진 날 수를 보여 준다(앞으로 올 달은 시험 날).
 * 화살표로 처음 도장을 찍은 달부터 이번 달(시험 날이 뒤면 시험 달)까지 넘겨 본다.
 */
final class StampBoardDialog {

    private StampBoardDialog() {
    }

    static void show(Context context) {
        GameState state = GameState.get(context);
        StampBook stamps = state.stamps();
        LocalDate today = LocalDate.now();
        LocalDate exam = state.examDate;
        YearMonth now = YearMonth.from(today);
        LocalDate first = stamps.first();
        YearMonth min = first == null || YearMonth.from(first).isAfter(now) ? now : YearMonth.from(first);
        YearMonth max = YearMonth.from(exam).isAfter(now) ? YearMonth.from(exam) : now;

        View root = LayoutInflater.from(context).inflate(R.layout.dialog_stamp_board, null);
        StampBoardView board = root.findViewById(R.id.stampBoard);
        TextView textMonth = root.findViewById(R.id.textMonth);
        TextView textCount = root.findViewById(R.id.textStampCount);
        ImageButton prev = root.findViewById(R.id.buttonPrevMonth);
        ImageButton next = root.findViewById(R.id.buttonNextMonth);

        YearMonth[] shown = {now};
        Runnable update = () -> {
            YearMonth m = shown[0];
            // 제목 줄을 따로 두지 않고 달 이름과 합친다(가로 화면에서 높이를 아끼려고). 올해가 아니면 해도 적는다.
            String year = m.getYear() == today.getYear() ? "" : m.getYear() + "년 ";
            textMonth.setText(year + m.getMonthValue() + "월 출석 도장판");
            board.show(m, stamps, today, exam);
            textCount.setText(countText(stamps, m, today, exam, state.daysLeft()));
            boolean hasPrev = m.isAfter(min), hasNext = m.isBefore(max);
            prev.setEnabled(hasPrev);
            prev.setAlpha(hasPrev ? 1f : 0.25f);
            next.setEnabled(hasNext);
            next.setAlpha(hasNext ? 1f : 0.25f);
        };
        prev.setOnClickListener(v -> {
            shown[0] = shown[0].minusMonths(1);
            update.run();
        });
        next.setOnClickListener(v -> {
            shown[0] = shown[0].plusMonths(1);
            update.run();
        });
        update.run();

        new AlertDialog.Builder(context)
                .setView(root)
                .setPositiveButton("닫기", null)
                .show();
    }

    // 아래 줄: 앞으로 올 달이면 시험 날, 아직 하나도 없으면 찍는 법, 있으면 그 달 도장 수(이번 달이면 이어진 날 수도)
    static String countText(StampBook stamps, YearMonth month, LocalDate today, LocalDate exam, int daysLeft) {
        if (month.isAfter(YearMonth.from(today))) {
            String dday = daysLeft > 0 ? "D-" + daysLeft : daysLeft == 0 ? "D-day" : "시험 끝";
            return exam.getMonthValue() + "월 " + exam.getDayOfMonth() + "일 시험 (" + dday + ")";
        }
        if (stamps.total() == 0) return "퀴즈를 다 풀면 오늘 칸에 도장이 찍혀요";
        String text = month.getMonthValue() + "월 도장 " + stamps.countIn(month) + "개";
        if (month.equals(YearMonth.from(today))) {
            int streak = stamps.streak(today);
            if (streak >= 2) text += ", " + streak + "일 연속";
        }
        return text;
    }
}
