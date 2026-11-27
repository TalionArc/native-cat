package com.nativecat;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import android.view.Choreographer;
import android.view.View;
import android.view.animation.AnimationUtils;

import com.nativecat.backdrop.Backdrop;
import com.nativecat.backdrop.Backdrops;
import com.nativecat.backdrop.Motion;
import com.nativecat.backdrop.Stage;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 냥이 방 배경. 냥이 방 맨 바깥 뷰의 배경(Drawable)으로 붙는다. 담당: 팀원 A
 * - 배경(Backdrop)은 움직이지 않아서, 배경이나 화면 크기, 냥이 자리가 바뀔 때만 백그라운드 스레드에서
 *   화면 크기 Bitmap 한 장에 그려 두고 붙인다. 처음에는 배경의 바탕색을 칠해 두고, 다 되면 살짝 밝아지며 나온다.
 * - 뒷벽과 바닥이 만나는 선은 냥이 발에 맞춘다(Stage). 냥이 칸이 움직이면(말풍선이 세 줄이 되는 것처럼 드문 경우) 다시 그린다.
 * - 상점 칸의 작은 그림(thumb)도 같은 배경 코드로 그린다.
 * - 배경 움직임(설정, 기본 켜짐)이 켜져 있으면 내리는 눈, 날리는 꽃잎, 반짝이는 별(Motion)을 그림 위에 화면 주기마다 다시 그린다.
 *   그때 그림은 움직이는 것을 빼고 그린다. 화면이 안 보이면 멈추고, 화면이 초당 90, 120장이어도 60장까지만 그린다.
 */
public class RoomBackdrop extends Drawable {

    private static final String TAG = "RoomBackdrop";
    private static final long FADE_MILLIS = 220;
    private static final long FRAME_MILLIS = 15; // 움직임을 다시 그리는 가장 짧은 간격(초당 60장까지)

    private static final ExecutorService RENDER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "backdrop");
        t.setDaemon(true);
        return t;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    // 최근 그림 세 장(세로, 가로, 상점에서 미리 그린 것). UI 스레드에서만 쓴다.
    private static final Map<String, Bitmap> CACHE = new LinkedHashMap<String, Bitmap>(4, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Bitmap> eldest) {
            return size() > 3;
        }
    };
    private static final Map<String, Bitmap> THUMBS = new HashMap<>();
    private static Spot lastSpot; // 냥이 방이 마지막으로 쓴 자리(상점에서 고르면 미리 그려 둔다)
    private static boolean lastMotion; // 냥이 방이 마지막으로 쓴 배경 움직임 설정

    /** 냥이 방 화면에서 배경을 그릴 자리: 크기와 냥이 위치(px) */
    private static final class Spot {
        final int w, h;
        final float catX, feetY, catH, density;
        final boolean wide;

        Spot(int w, int h, float catX, float feetY, float catH, boolean wide, float density) {
            this.w = w;
            this.h = h;
            this.catX = catX;
            this.feetY = feetY;
            this.catH = catH;
            this.wide = wide;
            this.density = density;
        }

        String key(String theme, boolean motion) {
            return theme + "|" + w + "x" + h + "|" + Math.round(catX) + "," + Math.round(feetY) + "," + Math.round(catH)
                    + (wide ? "|wide" : "") + (motion ? "|motion" : "");
        }

        Stage stage(boolean motion) {
            return new Stage(w, h, density, catX, feetY, catH, wide, false, motion);
        }
    }

    private final float density;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private String theme = Backdrops.DEFAULT;
    private boolean motionOn;   // 배경 움직임(설정)
    private Spot spot;          // 지금 화면의 자리
    private Bitmap image;       // 붙이고 있는 그림
    private String imageTheme;
    private Motion motion;      // 붙이고 있는 그림 위에 그리는 움직임 층(없으면 null)
    private Bitmap fadeFrom;    // 밝아지며 바뀌는 동안 아래에 둘 옛 그림(없으면 바탕색)
    private Motion fadeMotion;  // 옛 그림의 움직임 층(밝아지는 동안 옅어진다)
    private int fadeFromColor;
    private long fadeStart;
    private String pendingKey;
    private boolean framePosted;
    private long lastFrameMillis; // 움직임을 마지막으로 그린 화면 주기 시각

    // 다음 화면 주기에 움직임을 다시 그린다. 지난번에 그린 지 FRAME_MILLIS 가 안 됐으면 한 주기 더 기다린다.
    private final Choreographer.FrameCallback nextFrame = new Choreographer.FrameCallback() {
        @Override
        public void doFrame(long frameTimeNanos) {
            framePosted = false;
            if (motion == null || !isVisible()) return;
            if (frameTimeNanos / 1_000_000L - lastFrameMillis < FRAME_MILLIS) {
                postFrame();
            } else {
                invalidateSelf();
            }
        }
    };

    public RoomBackdrop(Context context) {
        density = context.getResources().getDisplayMetrics().density;
    }

    public Backdrop backdrop() {
        return Backdrops.get(theme);
    }

    /** 배경(상점에서 고른 id)과 배경 움직임(설정)을 정한다 */
    public void setTheme(String id, boolean moving) {
        if (id == null) id = Backdrops.DEFAULT;
        lastMotion = moving;
        if (id.equals(theme) && moving == motionOn) return;
        theme = id;
        motionOn = moving;
        request();
        invalidateSelf();
    }

    /**
     * 냥이 칸(cat)의 자리로 배경의 바닥을 맞춘다. root 는 이 배경이 붙은 뷰다.
     * 옮기기(굴러가기, 캣타워 오르기)는 빼고 배치 자리만 쓴다.
     */
    public void place(View root, View cat, boolean wide) {
        if (root.getWidth() == 0 || cat.getHeight() == 0) return;
        float x = 0, y = 0;
        View v = cat;
        while (v != root && v.getParent() instanceof View) {
            View parent = (View) v.getParent();
            x += v.getLeft() - parent.getScrollX();
            y += v.getTop() - parent.getScrollY();
            v = parent;
        }
        if (v != root) return; // root 안에 없는 뷰
        Spot next = new Spot(root.getWidth(), root.getHeight(), x + cat.getWidth() / 2f,
                y + cat.getHeight() * 0.94f, cat.getHeight(), wide, density);
        if (spot != null && spot.key("", false).equals(next.key("", false))) return;
        spot = next;
        lastSpot = next;
        Log.i(TAG, "자리 " + next.w + "x" + next.h + " catX " + next.catX + " feetY " + next.feetY + " catH " + next.catH
                + (wide ? " 가로" : " 세로"));
        request();
    }

    private void request() {
        if (spot == null) return;
        boolean moving = motionOn && Backdrops.get(theme).moves();
        String key = spot.key(theme, moving);
        Bitmap hit = CACHE.get(key);
        if (hit != null) {
            pendingKey = null;
            show(hit, theme, spot, moving);
            return;
        }
        if (key.equals(pendingKey)) return;
        pendingKey = key;
        Spot at = spot;
        String th = theme;
        RENDER.execute(() -> {
            Bitmap bm = render(th, at, moving);
            MAIN.post(() -> {
                if (bm != null) CACHE.put(key, bm);
                if (!key.equals(pendingKey)) return; // 그 사이에 다른 그림을 부탁했다
                pendingKey = null;
                if (bm != null) show(bm, th, at, moving);
            });
        });
    }

    /** 상점에서 배경을 고르면 냥이 방에 돌아가기 전에 미리 그려 둔다 */
    public static void prerender(String theme) {
        Spot at = lastSpot;
        if (at == null || theme == null) return;
        boolean moving = lastMotion && Backdrops.get(theme).moves();
        String key = at.key(theme, moving);
        if (CACHE.containsKey(key)) return;
        RENDER.execute(() -> {
            Bitmap bm = render(theme, at, moving);
            if (bm != null) MAIN.post(() -> CACHE.put(key, bm));
        });
    }

    // 백그라운드 스레드에서 그린다. 실패하면 null(바탕색만 칠해 둔다). moving 이면 움직임 층이 그릴 것은 뺀다.
    private static Bitmap render(String theme, Spot at, boolean moving) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
        long start = SystemClock.uptimeMillis();
        try {
            Bitmap bm = Bitmap.createBitmap(at.w, at.h, Bitmap.Config.ARGB_8888);
            Backdrops.get(theme).draw(new Canvas(bm), at.stage(moving));
            Log.i(TAG, theme + " " + at.w + "x" + at.h + (moving ? " 움직임" : "") + " "
                    + (SystemClock.uptimeMillis() - start) + "ms");
            return bm;
        } catch (RuntimeException | OutOfMemoryError e) {
            Log.e(TAG, "배경을 그리지 못함: " + theme, e);
            return null;
        }
    }

    private void show(Bitmap bm, String th, Spot at, boolean moving) {
        if (bm == image) return;
        Motion next = null;
        if (moving) {
            try {
                next = Backdrops.get(th).motion(at.stage(true));
            } catch (RuntimeException e) {
                Log.e(TAG, "움직임 층을 만들지 못함: " + th, e);
            }
        }
        // 처음 나올 때와 배경이 바뀔 때만 밝아지며 바뀐다(같은 배경을 냥이 자리에 맞춰 다시 그린 것은 바로 바꾼다)
        if (!th.equals(imageTheme)) {
            fadeFrom = image;
            fadeMotion = motion;
            fadeFromColor = Backdrops.get(th).baseColor();
            fadeStart = SystemClock.uptimeMillis();
        }
        image = bm;
        imageTheme = th;
        motion = next;
        invalidateSelf();
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (image == null) { // 첫 그림을 그리는 중
            canvas.drawColor(Backdrops.get(theme).baseColor());
            return;
        }
        long frameMillis = AnimationUtils.currentAnimationTimeMillis(); // 이번 화면 주기 시각(움직임의 시계)
        double clock = frameMillis / 1000.0;
        // 배경을 바꿔 새 그림을 그리는 동안은 옛 그림을 그대로 두었다가, 다 되면 밝아지며 바꾼다
        float t = fadeStart == 0 ? 1f : (SystemClock.uptimeMillis() - fadeStart) / (float) FADE_MILLIS;
        if (t < 1f) {
            t = Math.max(0f, t);
            if (fadeFrom != null) {
                paint.setAlpha(255);
                canvas.drawBitmap(fadeFrom, b.left, b.top, paint);
            } else {
                canvas.drawColor(fadeFromColor);
            }
            fadeMotion = drawMotion(canvas, b, fadeMotion, clock, 1f - t);
            paint.setAlpha(Math.round(255 * t));
            invalidateSelf();
        } else {
            fadeStart = 0;
            fadeFrom = null;
            fadeMotion = null;
            paint.setAlpha(255);
        }
        canvas.drawBitmap(image, b.left, b.top, paint);
        if (motion != null) {
            motion = drawMotion(canvas, b, motion, clock, Math.min(1f, t));
            lastFrameMillis = frameMillis;
            if (isVisible()) postFrame();
        }
    }

    // 움직임 층을 그린다. 그리다 오류가 나면 기록하고 null 을 돌려줘 그만 그린다(멈춘 그림은 그대로 둔다).
    private static Motion drawMotion(Canvas canvas, Rect b, Motion m, double clock, float alpha) {
        if (m == null || alpha <= 0f) return m;
        int save = canvas.save();
        canvas.translate(b.left, b.top);
        try {
            m.draw(canvas, clock, alpha);
            return m;
        } catch (RuntimeException e) {
            Log.e(TAG, "움직임을 그리지 못함", e);
            return null;
        } finally {
            canvas.restoreToCount(save);
        }
    }

    private void postFrame() {
        if (framePosted) return;
        framePosted = true;
        Choreographer.getInstance().postFrameCallback(nextFrame);
    }

    // 냥이 방이 다른 화면에 가려지면 움직임은 저절로 멈춘다(그리지 않으니 다음 주기를 부탁하지 않는다). 다시 보이면 이어서 그린다.
    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        boolean changed = super.setVisible(visible, restart);
        if (changed && visible) invalidateSelf();
        return changed;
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

    // ---------------- 상점 칸 그림 ----------------

    /** 상점 칸에 붙일 배경 그림(둥근 네모 액자). sizeDp 는 한 변 크기다. */
    public static Drawable thumb(Context context, String id, int sizeDp) {
        int px = Math.round(sizeDp * context.getResources().getDisplayMetrics().density);
        return new Drawable() {
            private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            private final Path clip = new Path();
            private final RectF box = new RectF();

            @Override
            public void draw(Canvas canvas) {
                Rect b = getBounds();
                int size = Math.min(b.width(), b.height());
                if (size <= 0) return;
                String key = id + "|" + size;
                Bitmap bm = THUMBS.get(key);
                if (bm == null) {
                    bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
                    try {
                        Backdrops.get(id).draw(new Canvas(bm), Stage.thumb(size));
                    } catch (RuntimeException e) {
                        Log.e(TAG, "상점 그림을 그리지 못함: " + id, e);
                        bm.eraseColor(Backdrops.get(id).baseColor());
                    }
                    THUMBS.put(key, bm);
                }
                float left = b.exactCenterX() - size / 2f, top = b.exactCenterY() - size / 2f;
                float line = size * 0.035f, radius = size * 0.16f;
                box.set(left + line / 2, top + line / 2, left + size - line / 2, top + size - line / 2);
                clip.reset();
                clip.addRoundRect(box, radius, radius, Path.Direction.CW);
                canvas.save();
                canvas.clipPath(clip);
                p.setStyle(Paint.Style.FILL);
                canvas.drawBitmap(bm, left, top, p);
                canvas.restore();
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(line);
                p.setColor(Backdrop.LINE);
                canvas.drawRoundRect(box, radius, radius, p);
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
}
