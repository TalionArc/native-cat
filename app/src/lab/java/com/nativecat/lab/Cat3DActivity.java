package com.nativecat.lab;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

import com.nativecat.R;
import com.nativecat.growth.GrowthRules;

/** 시안 2 화면: 코드로 만든 3D 냥이. lab 빌드를 켜면 이 화면이 뜬다. 담당: 팀원 A */
public class Cat3DActivity extends AppCompatActivity {

    private Cat3DView cat;
    private Button buttonRun, buttonStage, buttonTower;
    private int stage, floors;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cat3d);
        cat = findViewById(R.id.cat3d);
        buttonRun = findViewById(R.id.buttonRun);
        buttonStage = findViewById(R.id.buttonStage);
        buttonTower = findViewById(R.id.buttonTower);
        if (savedInstanceState != null) {
            stage = savedInstanceState.getInt("stage");
            floors = savedInstanceState.getInt("floors");
        }
        cat.setStage(stage);
        cat.setFloors(floors);
        if (savedInstanceState != null && savedInstanceState.getBoolean("running")) cat.setRunning(true);
        showStage();
        showTower();
        showRun();

        findViewById(R.id.buttonEat).setOnClickListener(v -> {
            cat.eat();
            showRun();
        });
        buttonRun.setOnClickListener(v -> {
            cat.setRunning(!cat.isRunning());
            showRun();
        });
        findViewById(R.id.buttonCheer).setOnClickListener(v -> cat.cheer());
        findViewById(R.id.buttonRoll).setOnClickListener(v -> cat.roll());
        buttonStage.setOnClickListener(v -> {
            stage = (stage + 1) % GrowthRules.STAGE_NAMES.length;
            cat.setStage(stage);
            showStage();
        });
        // 캣타워: 없음, 1층 ... 6층을 차례로(본 앱에서는 외운 단어 50개마다 한 층)
        buttonTower.setOnClickListener(v -> {
            floors = (floors + 1) % 7;
            cat.setFloors(floors);
            showTower();
        });
        findViewById(R.id.buttonOld).setOnClickListener(v -> startActivity(new Intent(this, AnimLabActivity.class)));

        // 3D 화면은 꽉 차 있고 위 설명과 아래 버튼이 그 위에 뜬다. 가린 높이를 알려서 냥이가 그 사이에 보이게 한다.
        View header = findViewById(R.id.groupHeader), buttons = findViewById(R.id.groupButtons);
        // 형제 뷰가 다 배치된 뒤에 재야 하므로 부모에 건다
        // 버튼이 오른쪽 칸에 있으면(가로 화면) 오른쪽을, 아니면 아래를 가린 것으로 친다.
        ((View) cat.getParent()).addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            boolean side = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
            cat.setInsets(header.getBottom() - cat.getTop(),
                    side ? 0 : cat.getBottom() - buttons.getTop(),
                    side ? cat.getRight() - buttons.getLeft() : 0);
        });
    }

    private void showRun() {
        buttonRun.setText(cat.isRunning() ? "멈추기" : "뛰기");
    }

    private void showStage() {
        buttonStage.setText("단계: " + GrowthRules.STAGE_NAMES[stage]);
    }

    private void showTower() {
        buttonTower.setText(floors == 0 ? "캣타워: 없음" : "캣타워: " + floors + "층");
    }

    @Override
    protected void onResume() {
        super.onResume();
        cat.onResume();
    }

    @Override
    protected void onPause() {
        cat.onPause();
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("stage", stage);
        out.putInt("floors", floors);
        out.putBoolean("running", cat.isRunning());
    }
}
