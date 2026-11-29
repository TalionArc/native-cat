package com.nativecat.word;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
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
 * 단어장 화면. 담당: 팀원 B (B-13)
 * 냥이 방 오른쪽 위 메뉴의 "단어장"이 이 화면을 연다.
 * 전체 단어는 GameState.get(this).words, 거르기는 WordFilter.filter(B-12)를 쓴다.
 */
public class WordListActivity extends AppCompatActivity {

    private TextView textTitle;
    private RadioGroup groupFilter;
    private RadioButton radioAll;
    private RadioButton radioBasic;
    private RadioButton radioToeic;
    private EditText editSearch;
    private ListView listWords;
    private CatVoice voice;
    private List<Word> shown = new ArrayList<>();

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

        textTitle = findViewById(R.id.textTitle);
        groupFilter = findViewById(R.id.groupFilter);
        radioAll = findViewById(R.id.radioAll);
        radioBasic = findViewById(R.id.radioBasic);
        radioToeic = findViewById(R.id.radioToeic);
        editSearch = findViewById(R.id.editSearch);
        listWords = findViewById(R.id.listWords);

        voice = new CatVoice(this, talking -> { });

        showList();

        groupFilter.setOnCheckedChangeListener((group, checkedId) -> showList());

        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                showList();
            }
        });

        listWords.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < shown.size()) {
                voice.speak(shown.get(position).english);
            }
        });
    }

    private String selectedGroup() {
        if (radioBasic.isChecked()) {
            return Word.BASIC;
        }
        if (radioToeic.isChecked()) {
            return Word.TOEIC;
        }
        return WordFilter.ALL;
    }

    private void showList() {
        GameState state = GameState.get(this);
        String group = selectedGroup();
        String query = editSearch.getText() != null ? editSearch.getText().toString() : "";

        shown = WordFilter.filter(state.words, group, query);
        textTitle.setText("단어장 " + shown.size() + "개");

        List<String> lines = new ArrayList<>();
        for (Word word : shown) {
            String prefix = state.isLearned(word) ? "✓ " : "";
            lines.add(prefix + word.english + " - " + word.meaning);
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, lines);
        listWords.setAdapter(adapter);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (voice != null) {
            voice.shutdown();
        }
    }
}