package com.nativecat.word;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nativecat.R;

/**
 * 오답 노트 화면. 담당: 팀원 B (B-10 화면 배치, B-11 목록 채우기)
 * 냥이 방의 "오답 노트" 버튼이 이 화면을 연다.
 * 틀린 단어는 GameState.get(this).wrongNote.all() 에 있다.
 */
public class WrongNoteActivity extends AppCompatActivity {

    // TODO(B-10): 화면에 놓은 것들(제목, 빈 안내, 목록, 닫기 버튼)을 담을 필드를 여기에 만든다.

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_wrong_note);
        // 화면 위아래의 상태 표시줄, 내비게이션 바에 내용이 가리지 않게 한다. (팀원 A가 해 둠, 고치지 않는다)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // TODO(B-10): findViewById 로 찾고, 닫기 버튼을 누르면 finish() 로 화면을 닫는다.
        // TODO(B-11): 목록에 틀린 단어를 채우고, 누르면 냥이가 읽어 준다.
    }
}
