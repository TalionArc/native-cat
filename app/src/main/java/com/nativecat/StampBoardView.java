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
 * 달마다 줄 수(4~6)가 달라도 높이는 여섯 줄로 잡아서 달을 넘겨도 창 크기가 그대로다.
 */
public class StampBoardView extends View {

    private static final int INK = 0xFF4A3B32, PEACH = 0xFFFFB38A, SUN = 0xFFD9695F, SAT = 0xFF5F86C0;
    private static final int CELL = 0xFFFFF1E2, EXAM_CELL = 0xFFFFE3DF;
    private static final String[] WEEK = {"일", "월", "화", "수", "목", "금", "토"};
    private static final int ROWS = 6;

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

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED
                ? Math.round(320 * dp) : MeasureSpec.getSize(widthMeasureSpec);
        float cell = Math.min(w / 7f, 52f * dp); // 칸 높이: 넓은 화면에서도 52dp 까지만
        setMeasuredDimension(w, Math.round(headHeight() + ROWS * cell));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cellW = getWidth() / 7f, cellH = (getHeight() - headHeight()) / ROWS;
        float gap = 2f * dp, radius = 8f * dp;

        // 요일
        text.setTextSize(sp(12f));
        text.setTypeface(Typeface.DEFAULT);
        for (int col = 0; col < 7; col++) {
            text.setColor(col == 0 ? SUN : col == 6 ? SAT : withAlpha(INK, 0.6f));
            canvas.drawText(WEEK[col], (col + 0.5f) * cellW, headHeight() * 0.68f, text);
        }

        int offset = month.atDay(1).getDayOfWeek().getValue() % 7; // 일요일이 0
        for (int d = 1; d <= month.lengthOfMonth(); d++) {
            LocalDate date = month.atDay(d);
            int i = offset + d - 1, col = i % 7, row = i / 7;
            float x0 = col * cellW, y0 = headHeight() + row * cellH;
            rect.set(x0 + gap, y0 + gap, x0 + cellW - gap, y0 + cellH - gap);
            boolean future = date.isAfter(today);

            fill.setColor(withAlpha(date.equals(exam) ? EXAM_CELL : CELL, future ? 0.55f : 1f));
            canvas.drawRoundRect(rect, radius, radius, fill);

            if (stamps.has(date)) drawStamp(canvas, rect, date);

            if (date.equals(today)) canvas.drawRoundRect(rect, radius, radius, ring);

            // 날짜는 칸 왼쪽 위에 작게
            text.setTextAlign(Paint.Align.LEFT);
            text.setTextSize(sp(11f));
            text.setTypeface(date.equals(today) ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            int dayColor = col == 0 ? SUN : col == 6 ? SAT : INK;
            text.setColor(withAlpha(dayColor, future ? 0.35f : 0.85f));
            canvas.drawText(String.valueOf(d), rect.left + 4f * dp, rect.top + sp(12f), text);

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

    // 칸 가운데보다 조금 아래에 발자국을 찍는다. 발자국(가로 6, 세로 5.45 단위)이 칸 짧은 쪽의 62%쯤 된다.
    private void drawStamp(Canvas canvas, RectF cell, LocalDate date) {
        float size = Math.min(cell.width(), cell.height()) * 0.62f;
        float unit = size / 6f;
        float angle = Math.floorMod(date.toEpochDay() * 7919L, 25L) - 12f; // -12~12도, 날짜마다 같다
        canvas.save();
        canvas.translate(cell.centerX() + 0.04f * cell.width(), cell.centerY() + 0.08f * cell.height());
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
