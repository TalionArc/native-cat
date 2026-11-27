package com.nativecat.lab;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.View;

import com.nativecat.GameState;
import com.nativecat.MainActivity;
import com.nativecat.R;
import com.nativecat.ShopItem;

/**
 * 배경 시안 미리 보기용 냥이 방 캡처(lab 빌드 전용).
 * 배경 자리를 단색(--es solid "#000000" 또는 "#FFFFFF")으로 칠하고 냥이를 숨긴 냥이 방을 띄운다.
 * 검은 바탕과 흰 바탕 화면을 한 장씩 찍어 비교하면 글, 버튼, 방 물건만 남은 투명 그림(덮개)을 얻는다.
 * 캣타워, 실뭉치, 간식이 보이게 미리 사 둔다.
 */
public class RoomShotActivity extends MainActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        GameState state = GameState.get(this);
        for (String id : new String[]{"cattower", "yarn", "snack"}) {
            ShopItem item = ShopItem.find(id);
            if (item != null && !state.owns(item) && state.count(item.gives) == 0) state.buy(item);
        }
        super.onCreate(savedInstanceState);
        String solid = getIntent().getStringExtra("solid");
        findViewById(R.id.main).setBackground(new ColorDrawable(solid == null ? Color.BLACK : Color.parseColor(solid)));
        findViewById(R.id.catView).setVisibility(View.INVISIBLE);
    }
}
