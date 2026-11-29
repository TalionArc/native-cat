package com.nativecat.word;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nativecat.CatVoice;
import com.nativecat.GameState;
import com.nativecat.R;

import java.util.ArrayList;
import java.util.List;

/**
 * 오답 노트 화면. 담당: 팀원 B (B-10 화면 배치, B-11 목록 채우기)
 * 냥이 방의 "오답 노트" 버튼이 이 화면을 연다.
 * 틀린 단어는 GameState.get(this).wrongNote.all() 에 있다.
 */
public class WrongNoteActivity extends AppCompatActivity {

    private TextView textTitle;
    private TextView textEmpty;
    private ListView listWrong;
    private Button buttonClose;
    private CatVoice voice;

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

        textTitle = findViewById(R.id.textTitle);
        textEmpty = findViewById(R.id.textEmpty);
        listWrong = findViewById(R.id.listWrong);
        buttonClose = findViewById(R.id.buttonClose);

        buttonClose.setOnClickListener(v -> finish());

        // 1. 목록 채우기
        List<Word> words = GameState.get(this).wrongNote.all();
        textTitle.setText("오답 노트 " + words.size() + "개");

        if (words.isEmpty()) {
            textEmpty.setVisibility(View.VISIBLE);
            listWrong.setVisibility(View.GONE);
        } else {
            textEmpty.setVisibility(View.GONE);
            listWrong.setVisibility(View.VISIBLE);
        }

        List<String> lines = new ArrayList<>();
        for (Word word : words) {
            lines.add(word.english + " - " + word.meaning);
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, lines);
        listWrong.setAdapter(adapter);

        // 2. 누르면 읽어 주기
        voice = new CatVoice(this, talking -> { });
        listWrong.setOnItemClickListener((parent, view, position, id) ->
                voice.speak(words.get(position).english));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (voice != null) {
            voice.shutdown();
        }
    }
}