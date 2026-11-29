package com.nativecat;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nativecat.growth.GrowthRules;

/**
 * 냥이 도감. 진화 다섯 단계를 두 줄 격자(GridView)로 보여 준다. 담당: 팀원 A
 * 진화 연출까지 본 단계는 제 모습으로, 아직 못 만난 단계는 회색 실루엣으로 그린다.
 * 만난 냥이를 누르면 단계마다 다른 한마디를 원어민 발음으로 한다.
 */
public class CollectionActivity extends AppCompatActivity {

    private static final int LOCKED = 0xFFDDD6CF; // 아직 못 만난 단계의 실루엣 색
    private static final String[] LINES = {
            "Meow!", "I can see the words!", "I love books!", "I graduated!", "Nice to meet you!"
    };

    private GameState state;
    private CatVoice voice;
    private CatActor talkingCat; // 지금 말하는 칸의 냥이

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_collection);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.collection), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // 아래 여백은 격자 안쪽에 줘서(clipToPadding=false) 칸이 내비게이션 바 위에서 평평하게 잘리지 않게 한다
            v.setPadding(bars.left + 16 * dp(), bars.top + 16 * dp(), bars.right + 16 * dp(), 0);
            findViewById(R.id.gridStages).setPadding(0, 0, 0, bars.bottom + 16 * dp());
            return insets;
        });

        state = GameState.get(this);
        voice = new CatVoice(this, talking -> {
            if (talkingCat != null) talkingCat.setTalking(talking);
        });
        int seen = state.bestStage() + 1;
        ((TextView) findViewById(R.id.textCollectionTitle))
                .setText("냥이 도감 " + seen + " / " + GrowthRules.STAGE_NAMES.length);

        GridView grid = findViewById(R.id.gridStages);
        grid.setAdapter(new StageAdapter());
        grid.setOnItemClickListener((parent, view, position, id) ->
                tapped(position, (CatActor) view.findViewById(R.id.stageCat)));
    }

    @Override
    protected void onDestroy() {
        voice.shutdown();
        super.onDestroy();
    }

    private boolean unlocked(int stage) {
        return stage <= state.bestStage();
    }

    private void tapped(int stage, CatActor cat) {
        if (!unlocked(stage)) {
            Toast.makeText(this, GrowthRules.STAGE_START[stage] + "단어를 외우면 만나요",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (talkingCat != null && talkingCat != cat) talkingCat.setTalking(false);
        talkingCat = cat;
        voice.speak(LINES[stage]);
    }

    private int dp() {
        return Math.round(getResources().getDisplayMetrics().density);
    }

    /** 도감 칸 다섯 개를 만든다. */
    private class StageAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return GrowthRules.STAGE_NAMES.length;
        }

        @Override
        public Object getItem(int position) {
            return GrowthRules.STAGE_NAMES[position];
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = convertView;
            if (view == null) {
                view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_stage, parent, false);
                // 설정에서 3D 냥이를 켰으면(기본) 칸의 냥이도 3D 로 바꿔 끼운다
                Cat3DView.swapIn(view.findViewById(R.id.stageCat), state.cat3dOn, CollectionActivity.this::recreate);
            }
            CatActor cat = (CatActor) view.findViewById(R.id.stageCat);
            TextView name = view.findViewById(R.id.stageName);
            TextView info = view.findViewById(R.id.stageInfo);

            cat.setStage(position);
            int start = GrowthRules.STAGE_START[position];
            if (unlocked(position)) {
                cat.setSilhouette(0);
                name.setText(GrowthRules.STAGE_NAMES[position]);
                info.setText(position == state.shownStage() ? start + "단어부터, 지금 모습" : start + "단어부터");
            } else {
                cat.setSilhouette(LOCKED);
                name.setText("???");
                info.setText(start + "단어에서 만나요");
            }
            // 냥이를 직접 눌러도 칸을 누른 것과 같다 (CatView, Cat3DView 모두 톡 누르면 performClick 을 부른다)
            ((View) cat).setOnClickListener(v -> tapped(position, cat));
            return view;
        }
    }
}
