package com.nativecat;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.util.AttributeSet;
import android.view.View;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 냥이 방의 캣타워. 상점에서 사면 방에 놓이고, 외운 단어가 늘면 한 층씩 높아진다(GameState.towerFloors). 담당: 팀원 A
 * - 방의 냥이가 3D 면(setUse3D) 3D 냥이와 같은 그림체의 3D 캣타워(Tower3D)를 그린다. 캣타워는 움직이지 않아서
 *   층 수나 크기가 바뀔 때만 백그라운드 스레드에서 한 장 그려 두고, 이 뷰는 그 그림을 붙인다.
 * - 3D 를 끄거나, 그리지 못하면 ItemArt.drawTower 가 2D 로 그린다.
 * - 뷰 높이는 늘 가장 높은(TOWER_MAX_FLOORS) 캣타워가 꼭 차게 나눈다.
 */
public class CatTowerView extends View {

    // 3D 그림은 한 줄로 차례대로 그린다(EGL 문맥을 여럿 동시에 만들지 않게)
    private static final ExecutorService RENDER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "tower3d");
        t.setDaemon(true);
        return t;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    // 최근 3D 그림 두 장(세로, 가로). 화면을 다시 만들어도(돌리기, 설정 바꾸기) 크기와 층 수가 같으면 바로 쓴다(UI 스레드에서만 쓴다).
    private static final Map<String, Bitmap> CACHE = new LinkedHashMap<String, Bitmap>(4, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Bitmap> eldest) {
            return size() > 2;
        }
    };

    private int floors = 1;
    private final float density;
    private boolean want3d, failed3d, rendering;
    private Bitmap image;
    private int imageW, imageH, imageFloors;
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect dst = new Rect();

    public CatTowerView(Context context) {
        this(context, null);
    }

    public CatTowerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
    }

    /** 3D 캣타워로 그릴지. 냥이 방은 냥이가 3D 일 때 켠다. */
    public void setUse3D(boolean on) {
        if (on == want3d) return;
        want3d = on;
        failed3d = false;
        requestImage();
        invalidate();
    }

    public void setFloors(int floors) {
        int f = Math.max(1, Math.min(GameState.TOWER_MAX_FLOORS, floors));
        if (f == this.floors) return;
        this.floors = f;
        requestImage();
        invalidate();
    }

    public int floors() {
        return floors;
    }

    /** 맨 위 방석의 높이(이 뷰 좌표 y). 냥이가 올라가 앉는 자리다. */
    public float topY() {
        if (in3d()) return Tower3D.topY(getWidth(), getHeight(), density, floors);
        float floor = floorHeight();
        return getHeight() - pad() - ItemArt.towerBase(floor) - floors * floor;
    }

    private boolean in3d() {
        return want3d && !failed3d;
    }

    private float pad() {
        return 2f * density;
    }

    // 받침과 가장 높은 캣타워, 맨 위 방석이 뷰 높이에 꼭 차게 한 층 높이를 정한다
    private float floorHeight() {
        return (getHeight() - 2f * pad()) / (GameState.TOWER_MAX_FLOORS + 0.5f);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        requestImage();
    }

    // 지금 크기와 층 수의 3D 그림이 없으면 그리게 한다. 그리는 동안에는 전 그림을 그대로 둔다.
    private void requestImage() {
        int w = getWidth(), h = getHeight(), f = floors;
        if (!in3d() || rendering || w == 0 || h == 0) return;
        if (image != null && imageW == w && imageH == h && imageFloors == f) return;
        String key = w + "x" + h + "x" + f;
        Bitmap kept = CACHE.get(key);
        if (kept != null) {
            setImage(kept, w, h, f);
            return;
        }
        rendering = true;
        RENDER.execute(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND); // 줄이는 계산이 화면 그리기를 밀어내지 않게
            Bitmap b = Tower3D.render(w, h, density, f);
            MAIN.post(() -> {
                rendering = false;
                if (b == null) { // 이 폰에서는 3D 로 못 그린다: 2D 로 그린다
                    failed3d = true;
                    invalidate();
                    return;
                }
                CACHE.put(key, b);
                setImage(b, w, h, f);
                requestImage(); // 그리는 동안 크기나 층 수가 바뀌었으면 다시 그린다
            });
        });
    }

    private void setImage(Bitmap b, int w, int h, int f) {
        image = b;
        imageW = w;
        imageH = h;
        imageFloors = f;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (in3d()) {
            if (image == null) return; // 첫 그림을 그리는 중(아주 잠깐)
            // 그림은 아래를 맞춰 붙인다(크기가 바뀌어 새 그림을 기다리는 동안에도 바닥이 그대로다)
            dst.set(0, getHeight() - imageH, imageW, getHeight());
            canvas.drawBitmap(image, null, dst, paint);
            return;
        }
        float p = pad();
        ItemArt.drawTower(canvas, p, getHeight() - p, getWidth() - 2f * p, floorHeight(), floors, 1.8f * density);
    }
}
