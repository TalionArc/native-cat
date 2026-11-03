package com.nativecat.word;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nativecat.R;

/**
 * 단어장 화면. 담당: 팀원 B (B-13)
 * 냥이 방 오른쪽 위 메뉴의 "단어장"이 이 화면을 연다.
 * 전체 단어는 GameState.get(this).words, 거르기는 WordFilter.filter(B-12)를 쓴다.
 */
public class WordListActivity extends AppCompatActivity {

    // TODO(B-13): 화면에 놓은 것들(제목, 묶음 고르기, 검색창, 목록)을 담을 필드를 여기에 만든다.

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_word_list);
        // 화면 위아래의 상태 표시줄, 내비게이션 바에 내용이 가리지 않게 한다. (팀원 A가 해 둠, 고치지 않는다)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.ime() | WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // TODO(B-13): findViewById 로 찾고, 목록을 보여 주고, 묶음을 고르거나 검색어를 칠 때마다 다시 보여 준다.
    }
}
