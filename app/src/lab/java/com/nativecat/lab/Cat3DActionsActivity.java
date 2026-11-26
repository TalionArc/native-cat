package com.nativecat.lab;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.nativecat.Cat3DView;

/**
 * 시안 2 확인용: 냥이 방에 들어간 3D 냥이(com.nativecat.Cat3DView)에 CatView 와 같은 동작을 버튼 하나씩으로 시킨다. lab 빌드에만 있다. 담당: 팀원 A
 */
public class Cat3DActionsActivity extends Activity {

    private static final String[] HEADS = {"", "ribbon", "strawhat", "beanie"};
    private static final String[] NECKS = {"", "bell", "bowtie"};

    private Cat3DView cat;
    private int stage, mood, head, neck;
    private boolean listening, running, talking, silhouette;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFF6E9);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setFitsSystemWindows(true);

        TextView title = new TextView(this);
        title.setText("3D 냥이 동작 모음");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTextColor(0xFF4A3B32);
        title.setPadding(0, dp(12), 0, 0);
        root.addView(title);

        cat = new Cat3DView(this);
        root.addView(cat, new LinearLayout.LayoutParams(dp(260), dp(260)));

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        add(grid, "먹기", () -> cat.eat());
        add(grid, "한 입", () -> cat.bite());
        add(grid, "기뻐하기", () -> cat.cheer());
        add(grid, "고개 돌리기", () -> cat.refuse());
        add(grid, "시무룩", () -> cat.sulk());
        add(grid, "그루밍", () -> cat.groom());
        add(grid, "갸우뚱", () -> cat.puzzle());
        add(grid, "깜짝", () -> cat.startle());
        add(grid, "뒹굴기", () -> cat.rollOver());
        add(grid, "실뭉치", () -> cat.playYarn());
        add(grid, "듣기", () -> cat.listen(listening = !listening));
        add(grid, "달리기", () -> cat.setRunning(running = !running));
        add(grid, "말하기", () -> cat.setTalking(talking = !talking));
        add(grid, "단계", () -> cat.setStage(stage = (stage + 1) % 5));
        add(grid, "기분", () -> cat.setMood(mood = (mood + 1) % 4));
        add(grid, "머리 꾸미기", () -> cat.setOutfit(HEADS[head = (head + 1) % HEADS.length], NECKS[neck]));
        add(grid, "목 꾸미기", () -> cat.setOutfit(HEADS[head], NECKS[neck = (neck + 1) % NECKS.length]));
        add(grid, "실루엣", () -> cat.setSilhouette((silhouette = !silhouette) ? Color.WHITE : 0));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(grid);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, 0, 1f));
        setContentView(root);
    }

    private void add(GridLayout grid, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(v -> action.run());
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = dp(116);
        grid.addView(b, lp);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
