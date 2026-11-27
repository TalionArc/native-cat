package com.nativecat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import java.time.LocalDate;
import java.time.YearMonth;

/**
 * 출석 도장판의 한 달 달력. 담당: 팀원 A (C 제안 ①)
 *
 * 퀴즈를 다 푼 날 칸마다 분홍 젤리 발자국이 찍혀 있다. 발자국은 젤리 도장(StampView)과 같은 모양이고,
 * 날짜마다 정한 각도로 조금씩 비뚤게 찍힌다(손으로 찍은 것처럼, 열 때마다 바뀌지 않게).
 * 일요일부터 한 주씩 줄을 바꾼다. 칸은 크림색(창 바탕이 흰색이라), 오늘 칸은 복숭아색 테두리,
 * 시험 날 칸은 연한 분홍에 "시험"을 적는다. 오늘 뒤의 날은 흐리게 둔다.
 * 달력 자리 높이는 여섯 줄 기준(한 줄은 52dp 와 화면 높이의 1/16 가운데 작은 쪽)으로 늘 같아서 달을 넘겨도 창 크기가
 * 그대로이고 가로 화면에서도 한 달이 다 보인다. 줄이 적은 달(4, 5줄)은 칸을 키워 그 자리를 채운다(52dp 까지).
 * 칸이 너무 넓적해지지 않게 칸 너비는 높이의 1.4배까지만 쓰고 달력을 가운데에 둔다.
 */
public class StampBoardView extends View {

    private static final int INK = 0xFF4A3B32, PEACH = 0xFFFFB38A, SUN = 0xFFD9695F, SAT = 0xFF5F86C0;
    private static final int CELL = 0xFFFFF1E2, EXAM_CELL = 0xFFFFE3DF;
    private static final String[] WEEK = {"일", "월", "화", "수", "목", "금", "토"};
    private static final int ROWS = 6; // 가장 많은 줄 수

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF oval = new RectF();
    private final float dp;

    private YearMonth month = YearMonth.now();
    private StampBook stamps = new StampBook();
    private LocalDate today = LocalDate.now();
    private LocalDate exam;

    public StampBoardView(Context context) {
        this(context, null);
    }

    public StampBoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(2f * dp);
        ring.setColor(PEACH);
        text.setTextAlign(Paint.Align.CENTER);
    }

    /** 이 달을 보여 준다. exam 은 시험 날(없으면 null). */
    public void show(YearMonth month, StampBook stamps, LocalDate today, LocalDate exam) {
        this.month = month;
        this.stamps = stamps;
        this.today = today;
        this.exam = exam;
        invalidate();
    }

    private float headHeight() {
        return 26f * dp;
    }

    // 여섯 줄짜리 달의 한 줄 높이: 칸 너비, 52dp, 화면 높이의 1/16 가운데 가장 작은 것
    private float rowHeight(int width) {
        float screen = getResources().getDisplayMetrics().heightPixels / 16f;
        return Math.min(Math.min(width / 7f, 52f * dp), screen);
    }

    // 이 달의 줄 수(4~6)
    private int rows() {
        int offset = month.atDay(1).getDayOfWeek().getValue() % 7; // 일요일이 0
        return (offset + month.lengthOfMonth() + 6) / 7;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED
                ? Math.round(320 * dp) : MeasureSpec.getSize(widthMeasureSpec);
        setMeasuredDimension(w, Math.round(headHeight() + ROWS * rowHeight(w)));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cellH = Math.min((getHeight() - headHeight()) / rows(), 52f * dp); // 줄이 적은 달은 칸을 키운다
        float cellW = Math.min(getWidth() / 7f, cellH * 1.4f);
        float left = (getWidth() - 7 * cellW) / 2f; // 남는 너비는 양옆으로
        float gap = 2f * dp, radius = 8f * dp;

        // 요일
        text.setTextSize(sp(12f));
        text.setTypeface(Typeface.DEFAULT);
        for (int col = 0; col < 7; col++) {
            text.setColor(col == 0 ? SUN : col == 6 ? SAT : withAlpha(INK, 0.6f));
            canvas.drawText(WEEK[col], left + (col + 0.5f) * cellW, headHeight() * 0.68f, text);
        }

        int offset = month.atDay(1).getDayOfWeek().getValue() % 7; // 일요일이 0
        for (int d = 1; d <= month.lengthOfMonth(); d++) {
            LocalDate date = month.atDay(d);
            int i = offset + d - 1, col = i % 7, row = i / 7;
            float x0 = left + col * cellW, y0 = headHeight() + row * cellH;
            rect.set(x0 + gap, y0 + gap, x0 + cellW - gap, y0 + cellH - gap);
            boolean future = date.isAfter(today);

            fill.setColor(withAlpha(date.equals(exam) ? EXAM_CELL : CELL, future ? 0.55f : 1f));
            canvas.drawRoundRect(rect, radius, radius, fill);

            if (stamps.has(date)) drawStamp(canvas, rect, date);

            if (date.equals(today)) canvas.drawRoundRect(rect, radius, radius, ring);

            // 날짜는 칸 왼쪽 위에 작게
            text.setTextAlign(Paint.Align.LEFT);
            text.setTextSize(sp(10f));
            text.setTypeface(date.equals(today) ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            int dayColor = col == 0 ? SUN : col == 6 ? SAT : INK;
            text.setColor(withAlpha(dayColor, future ? 0.35f : 0.85f));
            canvas.drawText(String.valueOf(d), rect.left + 4f * dp, rect.top + sp(11f), text);

            if (date.equals(exam)) {
                text.setTextAlign(Paint.Align.CENTER);
                text.setTextSize(sp(10f));
                text.setTypeface(Typeface.DEFAULT_BOLD);
                text.setColor(SUN);
                canvas.drawText("시험", rect.centerX(), rect.bottom - 4f * dp, text);
            }
            text.setTextAlign(Paint.Align.CENTER);
        }
    }

    // 날짜 숫자(왼쪽 위)를 비켜 칸 오른쪽 아래쪽에 발자국을 찍는다. 발자국(가로 6, 세로 5.45 단위)은
    // 칸 너비의 55%, 높이의 70% 가운데 작은 쪽이라 낮은 칸(가로 화면)에서도 숫자와 겹치지 않는다.
    private void drawStamp(Canvas canvas, RectF cell, LocalDate date) {
        float size = Math.min(cell.width() * 0.55f, cell.height() * 0.70f);
        float unit = size / 6f;
        float angle = Math.floorMod(date.toEpochDay() * 7919L, 25L) - 12f; // -12~12도, 날짜마다 같다
        canvas.save();
        canvas.translate(cell.left + 0.70f * cell.width(), cell.top + 0.58f * cell.height());
        canvas.rotate(angle);
        canvas.scale(unit, unit);
        canvas.translate(0f, 0.275f); // 발자국 세로 가운데(-3~2.45)를 칸 가운데로
        StampView.drawPrint(canvas, fill, oval, withAlpha(StampView.PINK, 0.92f));
        canvas.restore();
    }

    private float sp(float size) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, size, getResources().getDisplayMetrics());
    }

    private static int withAlpha(int color, float alpha) {
        return (Math.round(alpha * 255) << 24) | (color & 0x00FFFFFF);
    }
}
