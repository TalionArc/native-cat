package com.nativecat;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

/**
 * 냥이 방의 캣타워. 상점에서 사면 방에 놓이고, 외운 단어가 늘면 한 층씩 높아진다(GameState.towerFloors). 담당: 팀원 A
 * 그림은 ItemArt.drawTower 가 그린다. 뷰 높이는 늘 가장 높은(TOWER_MAX_FLOORS) 캣타워가 꼭 차게 나눈다.
 */
public class CatTowerView extends View {

    private int floors = 1;
    private final float density;

    public CatTowerView(Context context) {
        this(context, null);
    }

    public CatTowerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
    }

    public void setFloors(int floors) {
        int f = Math.max(1, Math.min(GameState.TOWER_MAX_FLOORS, floors));
        if (f == this.floors) return;
        this.floors = f;
        invalidate();
    }

    public int floors() {
        return floors;
    }

    /** 맨 위 방석의 높이(이 뷰 좌표 y). 냥이가 올라가 앉는 자리다. */
    public float topY() {
        float floor = floorHeight();
        return getHeight() - pad() - ItemArt.towerBase(floor) - floors * floor;
    }

    private float pad() {
        return 2f * density;
    }

    // 받침과 가장 높은 캣타워, 맨 위 방석이 뷰 높이에 꼭 차게 한 층 높이를 정한다
    private float floorHeight() {
        return (getHeight() - 2f * pad()) / (GameState.TOWER_MAX_FLOORS + 0.5f);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float p = pad();
        ItemArt.drawTower(canvas, p, getHeight() - p, getWidth() - 2f * p, floorHeight(), floors, 1.8f * density);
    }
}
