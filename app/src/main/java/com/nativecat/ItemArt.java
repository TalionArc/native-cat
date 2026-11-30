package com.nativecat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/**
 * 상점 물건 그림(교재 10주 그래픽). 담당: 팀원 A
 * 상점 칸, 냥이 방의 사료 봉지와 코인, 냥이가 입은 꾸미기를 모두 이 코드로 그린다.
 * 그림 하나는 100×100 칸 안에 그리고, 부르는 쪽이 원하는 자리와 크기로 옮긴다.
 */
public final class ItemArt {

    private static final int LINE = 0xFF4A3B32, GOLD = 0xFFF2C14E, GOLD_DARK = 0xFFD9A21B, KIBBLE = 0xFFD98A4E,
            BAG = 0xFFF0A868, BAG_TOP = 0xFFD98A4E, WHITE = 0xFFFFFFFF, FISH = 0xFFF7A8A0, YARN = 0xFFF49AC1,
            YARN_DARK = 0xFFD9709E, RIBBON = 0xFFF0607F, STRAW = 0xFFF6D37A, STRAW_DARK = 0xFFD9B04E,
            RED = 0xFFE4572E, MINT = 0xFF9EDFC8, MINT_DARK = 0xFF6FC2A6, NAVY = 0xFF2F3A56, CREAM = 0xFFFFF6E9,
            WOOD = 0xFFD9A47A, SISAL = 0xFFEBD3A6, SISAL_DARK = 0xFFC9A574, PEACH = 0xFFF7C59F,
            CLOTH = 0xFFE8635A, CLOTH_DARK = 0xFFC2443F;

    private static final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Path path = new Path();
    private static final RectF oval = new RectF();
    private static float lineWidth; // 100×100 칸 기준 선 굵기

    static {
        fill.setStyle(Paint.Style.FILL);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
    }

    private ItemArt() {
    }

    /**
     * id 그림을 (cx, cy)를 가운데로 size 크기에 그린다. line 은 바깥 좌표 기준 선 굵기다.
     * id: coin, kibble, food, food5, snack, yarn, ribbon, strawhat, beanie, bell, bowtie, cattower, bundle
     */
    public static void draw(Canvas c, String id, float cx, float cy, float size, float line) {
        c.save();
        c.translate(cx - size / 2f, cy - size / 2f);
        c.scale(size / 100f, size / 100f);
        lineWidth = line * 100f / size;
        switch (id) {
            case "coin": coin(c); break;
            case "kibble": kibble(c); break;
            case "food": food(c); break;
            case "food5": food5(c); break;
            case "snack": snack(c); break;
            case "yarn": yarn(c); break;
            case "ribbon": ribbon(c); break;
            case "strawhat": strawHat(c); break;
            case "beanie": beanie(c); break;
            case "bell": bell(c); break;
            case "bowtie": bowTie(c); break;
            case "cattower": drawTower(c, 22f, 96f, 56f, 26f, 3, lineWidth); break;
            case "bundle": bundle(c); break;
        }
        c.restore();
    }

    /** ImageView 나 TextView 에 붙일 그림. sizeDp 는 TextView 옆에 붙일 때의 크기다. */
    public static Drawable icon(Context context, String id, int sizeDp) {
        int px = Math.round(sizeDp * context.getResources().getDisplayMetrics().density);
        return new Drawable() {
            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                float size = Math.min(b.width(), b.height());
                ItemArt.draw(canvas, id, b.exactCenterX(), b.exactCenterY(), size, size * 0.035f);
            }

            @Override
            public int getIntrinsicWidth() {
                return px;
            }

            @Override
            public int getIntrinsicHeight() {
                return px;
            }

            @Override
            public void setAlpha(int alpha) {
            }

            @Override
            public void setColorFilter(ColorFilter colorFilter) {
            }

            @Override
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        };
    }

    // ---------------- 물건마다 ----------------

    // 금화. 가운데에 발바닥 도장.
    private static void coin(Canvas c) {
        circle(c, 50, 50, 40, GOLD);
        stroke.setColor(GOLD_DARK);
        stroke.setStrokeWidth(lineWidth * 0.8f);
        c.drawCircle(50, 50, 31, stroke);
        ovalFill(c, 50, 58, 10, 8, GOLD_DARK);
        dot(c, 38, 47, 4.5f, GOLD_DARK);
        dot(c, 45, 39, 4.5f, GOLD_DARK);
        dot(c, 55, 39, 4.5f, GOLD_DARK);
        dot(c, 62, 47, 4.5f, GOLD_DARK);
    }

    // 사료 세 알 (끌고 갈 때 손가락 밑에 보이는 그림)
    private static void kibble(Canvas c) {
        circle(c, 34, 60, 15, KIBBLE);
        circle(c, 64, 58, 15, KIBBLE);
        circle(c, 49, 34, 15, KIBBLE);
        dot(c, 30, 55, 3.5f, 0x66FFFFFF);
        dot(c, 60, 53, 3.5f, 0x66FFFFFF);
        dot(c, 45, 29, 3.5f, 0x66FFFFFF);
    }

    // 사료 봉지: 접힌 윗부분과 사료 그림 딱지
    private static void food(Canvas c) {
        path.reset();
        path.moveTo(26, 30);
        path.lineTo(74, 30);
        path.lineTo(80, 86);
        path.quadTo(80, 92, 74, 92);
        path.lineTo(26, 92);
        path.quadTo(20, 92, 20, 86);
        path.close();
        shape(c, BAG);
        oval.set(24, 18, 76, 32);
        fill.setColor(BAG_TOP);
        c.drawRoundRect(oval, 3, 3, fill);
        c.drawRoundRect(oval, 3, 3, outline());
        circle(c, 50, 62, 17, WHITE);
        dot(c, 43, 65, 5, KIBBLE);
        dot(c, 57, 65, 5, KIBBLE);
        dot(c, 50, 55, 5, KIBBLE);
    }

    // 사료 다섯 개 묶음: 봉지 둘 + 5 딱지
    private static void food5(Canvas c) {
        c.save();
        c.translate(-6, 4);
        c.scale(0.8f, 0.8f, 30, 50);
        food(c);
        c.restore();
        c.save();
        c.translate(10, 10);
        c.scale(0.8f, 0.8f, 60, 50);
        food(c);
        c.restore();
        circle(c, 78, 22, 15, RED);
        text.setColor(WHITE);
        text.setTextSize(20);
        c.drawText("5", 78, 29, text);
    }

    // 물고기 모양 간식
    private static void snack(Canvas c) {
        path.reset();
        path.moveTo(70, 50);
        path.lineTo(92, 32);
        path.quadTo(86, 50, 92, 68);
        path.close();
        shape(c, FISH);
        ovalFill(c, 44, 50, 30, 19, FISH);
        ovalLine(c, 44, 50, 30, 19);
        dot(c, 28, 46, 3.6f, LINE);
        stroke.setColor(0xFFE58C83);
        stroke.setStrokeWidth(lineWidth);
        c.drawLine(44, 38, 40, 62, stroke);
        c.drawLine(54, 38, 50, 62, stroke);
    }

    // 실뭉치: 감긴 실 줄무늬와 풀린 실 한 가닥
    private static void yarn(Canvas c) {
        path.reset();
        path.moveTo(70, 72);
        path.quadTo(90, 78, 84, 94);
        stroke.setColor(YARN_DARK);
        stroke.setStrokeWidth(lineWidth * 1.4f);
        c.drawPath(path, stroke);
        circle(c, 46, 52, 32, YARN);
        stroke.setColor(YARN_DARK);
        stroke.setStrokeWidth(lineWidth * 1.1f);
        path.reset();
        path.moveTo(20, 40);
        path.quadTo(46, 56, 70, 32);
        path.moveTo(16, 56);
        path.quadTo(46, 72, 76, 46);
        path.moveTo(26, 74);
        path.quadTo(50, 84, 74, 64);
        path.moveTo(34, 24);
        path.quadTo(30, 52, 44, 84);
        c.drawPath(path, stroke);
    }

    // 리본: 양쪽 날개, 늘어진 끈, 가운데 매듭
    private static void ribbon(Canvas c) {
        path.reset();
        path.moveTo(46, 54);
        path.lineTo(34, 82);
        path.lineTo(44, 78);
        path.close();
        path.moveTo(54, 54);
        path.lineTo(66, 82);
        path.lineTo(56, 78);
        path.close();
        shape(c, RIBBON);
        path.reset();
        path.moveTo(50, 50);
        path.lineTo(14, 28);
        path.quadTo(4, 50, 14, 72);
        path.close();
        path.moveTo(50, 50);
        path.lineTo(86, 28);
        path.quadTo(96, 50, 86, 72);
        path.close();
        shape(c, RIBBON);
        circle(c, 50, 50, 10, RIBBON);
        dot(c, 20, 44, 4, 0x55FFFFFF);
        dot(c, 80, 44, 4, 0x55FFFFFF);
    }

    // 밀짚모자: 넓은 챙, 둥근 윗부분, 빨간 띠
    private static void strawHat(Canvas c) {
        ovalFill(c, 50, 68, 47, 15, STRAW);
        ovalLine(c, 50, 68, 47, 15);
        path.reset();
        path.moveTo(27, 66);
        path.cubicTo(27, 22, 73, 22, 73, 66);
        path.close();
        shape(c, STRAW);
        path.reset();
        path.moveTo(28, 55);
        path.quadTo(50, 60, 72, 55);
        path.lineTo(72.6f, 63);
        path.quadTo(50, 68, 27.4f, 63);
        path.close();
        shape(c, RED);
        stroke.setColor(STRAW_DARK);
        stroke.setStrokeWidth(lineWidth * 0.7f);
        c.drawLine(40, 34, 38, 52, stroke);
        c.drawLine(50, 31, 50, 52, stroke);
        c.drawLine(60, 34, 62, 52, stroke);
    }

    // 털모자: 민트색에 골지 띠, 위에 방울
    private static void beanie(Canvas c) {
        path.reset();
        path.moveTo(16, 70);
        path.cubicTo(16, 12, 84, 12, 84, 70);
        path.close();
        shape(c, MINT);
        oval.set(12, 62, 88, 84);
        fill.setColor(MINT_DARK);
        c.drawRoundRect(oval, 9, 9, fill);
        stroke.setColor(0x33000000);
        stroke.setStrokeWidth(lineWidth * 0.7f);
        for (float x = 20; x <= 80; x += 7.5f) c.drawLine(x, 65, x, 81, stroke);
        c.drawRoundRect(oval, 9, 9, outline());
        circle(c, 50, 17, 10, CREAM);
    }

    // 방울 목걸이: 빨간 목줄에 금방울
    private static void bell(Canvas c) {
        path.reset();
        path.moveTo(8, 30);
        path.quadTo(50, 54, 92, 30);
        path.lineTo(92, 42);
        path.quadTo(50, 66, 8, 42);
        path.close();
        shape(c, RED);
        circle(c, 50, 66, 14, GOLD);
        stroke.setColor(LINE);
        stroke.setStrokeWidth(lineWidth);
        c.drawLine(38, 66, 62, 66, stroke);
        dot(c, 50, 72, 3, LINE);
        dot(c, 45, 60, 3, 0x88FFFFFF);
    }

    // 나비넥타이: 남색에 흰 물방울
    private static void bowTie(Canvas c) {
        path.reset();
        path.moveTo(50, 50);
        path.lineTo(12, 28);
        path.quadTo(6, 50, 12, 72);
        path.close();
        path.moveTo(50, 50);
        path.lineTo(88, 28);
        path.quadTo(94, 50, 88, 72);
        path.close();
        shape(c, NAVY);
        dot(c, 24, 42, 3.5f, WHITE);
        dot(c, 30, 58, 3.5f, WHITE);
        dot(c, 76, 42, 3.5f, WHITE);
        dot(c, 70, 58, 3.5f, WHITE);
        oval.set(41, 39, 59, 61);
        fill.setColor(0xFF1F2740);
        c.drawRoundRect(oval, 5, 5, fill);
        c.drawRoundRect(oval, 5, 5, outline());
    }

    // 가출 짐: 물방울무늬 보자기로 싸서 막대에 꿴 보따리
    private static void bundle(Canvas c) {
        path.reset();
        path.moveTo(50, 40);
        path.cubicTo(16, 42, 2, 95, 30, 95);
        path.lineTo(70, 95);
        path.cubicTo(98, 95, 84, 42, 50, 40);
        path.close();
        shape(c, CLOTH);
        dot(c, 33, 63, 4.5f, WHITE);
        dot(c, 50, 70, 4.5f, WHITE);
        dot(c, 67, 63, 4.5f, WHITE);
        dot(c, 26, 80, 4.5f, WHITE);
        dot(c, 40, 86, 4.5f, WHITE);
        dot(c, 60, 86, 4.5f, WHITE);
        dot(c, 74, 80, 4.5f, WHITE);
        // 매듭에서 퍼지는 주름
        stroke.setColor(CLOTH_DARK);
        stroke.setStrokeWidth(lineWidth);
        path.reset();
        path.moveTo(45, 45);
        path.quadTo(38, 48, 34, 54);
        path.moveTo(50, 46);
        path.lineTo(50, 57);
        path.moveTo(55, 45);
        path.quadTo(62, 48, 66, 54);
        c.drawPath(path, stroke);
        // 매듭에 꿴 막대
        c.save();
        c.rotate(-22, 50, 36);
        roundRect(c, 3, 32.5f, 97, 39.5f, 3.5f, WOOD);
        c.restore();
        // 매듭과 보자기 두 귀
        path.reset();
        path.moveTo(50, 36);
        path.quadTo(40, 8, 22, 14);
        path.quadTo(24, 34, 50, 41);
        path.close();
        path.moveTo(50, 36);
        path.quadTo(60, 8, 78, 14);
        path.quadTo(76, 34, 50, 41);
        path.close();
        shape(c, CLOTH);
        circle(c, 50, 38, 7.5f, CLOTH);
    }

    // ---------------- 그리기 도우미 ----------------

    /**
     * 캣타워를 그린다. 아래 왼쪽 (left, bottom)에서 위로 floors 층을 쌓는다. floorHeight 는 한 층 높이,
     * line 은 이 좌표 기준 선 굵기. 냥이 방(CatTowerView)과 상점 칸(cattower)이 같이 쓴다.
     * 맨 위 판의 윗면은 bottom - towerBase(floorHeight) - floors * floorHeight 이다.
     */
    public static void drawTower(Canvas c, float left, float bottom, float width, float floorHeight, int floors, float line) {
        lineWidth = line;
        float base = towerBase(floorHeight);
        roundRect(c, left, bottom - base, left + width, bottom, base * 0.4f, WOOD); // 받침
        float y = bottom - base;
        float plate = floorHeight * 0.2f;
        for (int i = 0; i < floors; i++) {
            float top = y - floorHeight; // 이번 층 판의 윗면
            // 밧줄을 감은 기둥: 층마다 왼쪽, 오른쪽을 번갈아 세운다
            float postW = width * 0.24f;
            float postX = left + width * (i % 2 == 0 ? 0.36f : 0.64f) - postW / 2f;
            roundRect(c, postX, top + plate, postX + postW, y, postW * 0.25f, SISAL);
            stroke.setColor(SISAL_DARK);
            stroke.setStrokeWidth(line * 0.7f);
            for (float s = top + plate + floorHeight * 0.14f; s < y - line; s += floorHeight * 0.14f) {
                c.drawLine(postX + line, s, postX + postW - line, s, stroke);
            }
            // 판: 위로 갈수록 색을 번갈아
            roundRect(c, left, top, left + width, top + plate, plate * 0.45f, i % 2 == 0 ? MINT : PEACH);
            y = top;
        }
        // 맨 위 방석
        float cx = left + width / 2f;
        path.reset();
        path.moveTo(cx - width * 0.36f, y);
        path.quadTo(cx - width * 0.36f, y - floorHeight * 0.22f, cx, y - floorHeight * 0.22f);
        path.quadTo(cx + width * 0.36f, y - floorHeight * 0.22f, cx + width * 0.36f, y);
        path.close();
        shape(c, CREAM);
        // 아래 판에 매달린 털방울 장난감
        if (floors >= 2) {
            float hx = left + width * 0.88f, hy = bottom - base - floorHeight + plate;
            stroke.setColor(LINE);
            stroke.setStrokeWidth(line * 0.6f);
            c.drawLine(hx, hy, hx, hy + floorHeight * 0.35f, stroke);
            circle(c, hx, hy + floorHeight * 0.42f, width * 0.08f, YARN);
        }
    }

    /** 캣타워 받침 높이 */
    public static float towerBase(float floorHeight) {
        return floorHeight * 0.22f;
    }

    private static void roundRect(Canvas c, float l, float t, float r, float b, float radius, int color) {
        oval.set(l, t, r, b);
        fill.setColor(color);
        c.drawRoundRect(oval, radius, radius, fill);
        c.drawRoundRect(oval, radius, radius, outline());
    }

    private static Paint outline() {
        stroke.setColor(LINE);
        stroke.setStrokeWidth(lineWidth);
        return stroke;
    }

    private static void shape(Canvas c, int color) {
        fill.setColor(color);
        c.drawPath(path, fill);
        c.drawPath(path, outline());
    }

    private static void circle(Canvas c, float cx, float cy, float r, int color) {
        fill.setColor(color);
        c.drawCircle(cx, cy, r, fill);
        c.drawCircle(cx, cy, r, outline());
    }

    private static void dot(Canvas c, float cx, float cy, float r, int color) {
        fill.setColor(color);
        c.drawCircle(cx, cy, r, fill);
    }

    private static void ovalFill(Canvas c, float cx, float cy, float rx, float ry, int color) {
        oval.set(cx - rx, cy - ry, cx + rx, cy + ry);
        fill.setColor(color);
        c.drawOval(oval, fill);
    }

    private static void ovalLine(Canvas c, float cx, float cy, float rx, float ry) {
        oval.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(oval, outline());
    }
}
