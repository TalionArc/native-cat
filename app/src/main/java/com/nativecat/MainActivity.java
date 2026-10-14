package com.nativecat;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nativecat.growth.GrowthRules;
import com.nativecat.word.Word;

import java.time.LocalDate;
import java.util.List;

/** 냥이 방(첫 화면). 담당: 팀원 A */
public class MainActivity extends AppCompatActivity {

    private GameState state;
    private TextView textDday, textSpeech, textStage, textNext;
    private ImageView imageCat;
    private ProgressBar progressStage;
    private Button buttonWrongNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        state = GameState.get(this);
        textDday = findViewById(R.id.textDday);
        textSpeech = findViewById(R.id.textSpeech);
        textStage = findViewById(R.id.textStage);
        textNext = findViewById(R.id.textNext);
        imageCat = findViewById(R.id.imageCat);
        progressStage = findViewById(R.id.progressStage);
        buttonWrongNote = findViewById(R.id.buttonWrongNote);

        imageCat.setOnClickListener(v -> bounce(v));
        findViewById(R.id.buttonQuiz).setOnClickListener(v ->
                startActivity(new Intent(this, QuizActivity.class)));
        buttonWrongNote.setOnClickListener(v -> showWrongNote());
        findViewById(R.id.buttonExamDate).setOnClickListener(v -> pickExamDate());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh(); // 퀴즈를 풀고 돌아오면 다시 그린다.
    }

    private void refresh() {
        int stage = state.stage();
        int mood = state.mood();
        imageCat.setImageResource(CatLook.imageFor(stage, mood));
        textSpeech.setText(CatLook.speechFor(mood));
        textStage.setText(GrowthRules.STAGE_NAMES[stage]);

        int learned = state.learnedCount();
        int lastStage = GrowthRules.STAGE_START.length - 1;
        if (stage >= lastStage) {
            progressStage.setMax(1);
            progressStage.setProgress(1);
            textNext.setText("외운 단어 " + learned + "개 · 마지막 단계예요");
        } else {
            int size = GrowthRules.STAGE_START[stage + 1] - GrowthRules.STAGE_START[stage];
            int toNext = state.wordsToNextStage();
            progressStage.setMax(size);
            progressStage.setProgress(Math.max(0, size - toNext));
            textNext.setText("외운 단어 " + learned + "개 · 다음 단계까지 " + toNext + "개");
        }

        int days = state.daysLeft();
        String dday = days > 0 ? "D-" + days : days == 0 ? "D-day" : "시험 끝";
        textDday.setText(dday + " · 오늘 " + state.todayCorrect() + " / " + state.dailyGoal() + "단어");
        buttonWrongNote.setText("오답 노트 " + state.wrongNote.size());
    }

    // 냥이를 누르면 통통 튄다. 애니메이션은 여기서부터 늘려 간다.
    private void bounce(View view) {
        ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.08f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 0.92f, 1f));
        animator.setDuration(300);
        animator.start();
    }

    // 임시 창. 12주(어댑터 뷰)를 배운 뒤 카드 B-6에서 제대로 된 화면으로 바꾼다.
    private void showWrongNote() {
        List<Word> words = state.wrongNote.all();
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("오답 노트")
                .setPositiveButton("닫기", null);
        if (words.isEmpty()) {
            builder.setMessage("틀린 단어가 없어요.");
        } else {
            String[] items = new String[words.size()];
            for (int i = 0; i < words.size(); i++) {
                items[i] = words.get(i).english + "   " + words.get(i).meaning;
            }
            builder.setItems(items, null);
        }
        builder.show();
    }

    private void pickExamDate() {
        LocalDate date = state.examDate;
        new DatePickerDialog(this, (picker, year, month, day) -> {
            state.examDate = LocalDate.of(year, month + 1, day); // DatePicker 의 month 는 0부터 센다.
            refresh();
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show();
    }
}
