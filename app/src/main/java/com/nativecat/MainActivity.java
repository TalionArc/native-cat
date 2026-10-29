package com.nativecat;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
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
import java.util.Random;

/** 냥이 방(첫 화면). 담당: 팀원 A */
public class MainActivity extends AppCompatActivity {

    private GameState state;
    private CatVoice voice;
    private final Random random = new Random();
    private TextView textDday, textSpeech, textStage, textNext;
    private CatView catView;
    private ProgressBar progressStage;
    private Button buttonWrongNote;
    private int lastSeenCorrect; // 냥이 방에서 마지막으로 본 "오늘 맞힌 수"

    // 냥이가 반응해서 바꾼 말풍선을 잠시 뒤 원래 대사로 돌려놓는다.
    private final Runnable restoreSpeech = () -> textSpeech.setText(CatLook.speechFor(state.mood()));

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
        lastSeenCorrect = state.todayCorrect();
        textDday = findViewById(R.id.textDday);
        textSpeech = findViewById(R.id.textSpeech);
        textStage = findViewById(R.id.textStage);
        textNext = findViewById(R.id.textNext);
        catView = findViewById(R.id.catView);
        progressStage = findViewById(R.id.progressStage);
        buttonWrongNote = findViewById(R.id.buttonWrongNote);

        voice = new CatVoice(this, talking -> catView.setTalking(talking));
        catView.setListener(new CatView.Listener() {
            @Override
            public void onPet() {
                // 외운 단어가 있으면 그중 하나를 원어민 발음으로 말해 준다 (쓰다듬기가 곧 복습)
                List<Word> learned = state.learnedWords();
                if (learned.isEmpty()) {
                    saySoon("골골골… 거기 좋아요");
                } else {
                    Word word = learned.get(random.nextInt(learned.size()));
                    saySoon("골골… " + word.english + "! (" + word.meaning + ")");
                    voice.speak(word.english);
                }
            }

            @Override
            public void onPoke() {
                saySoon("냥!");
            }
        });
        findViewById(R.id.buttonQuiz).setOnClickListener(v ->
                startActivity(new Intent(this, QuizActivity.class)));
        buttonWrongNote.setOnClickListener(v -> showWrongNote());
        findViewById(R.id.buttonExamDate).setOnClickListener(v -> pickExamDate());
    }

    @Override
    protected void onDestroy() {
        voice.shutdown();
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh(); // 퀴즈를 풀고 돌아오면 다시 그린다.

        // 퀴즈에서 맞히고 왔으면 그만큼 밥을 먹는다.
        int correct = state.todayCorrect();
        if (correct > lastSeenCorrect) {
            catView.eat();
            saySoon("냠냠, 맛있다냥!");
        }
        lastSeenCorrect = correct;
    }

    private void refresh() {
        int stage = state.stage();
        int mood = state.mood();
        catView.setStage(stage);
        catView.setMood(mood);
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
        textDday.setText(dday + " · 오늘 " + state.learnedToday() + " / " + state.dailyGoal() + "단어");
        buttonWrongNote.setText("오답 노트 " + state.wrongNote.size());
    }

    // 냥이 반응 대사를 2.5초 보여 주고 원래 대사로 돌아간다.
    private void saySoon(String line) {
        textSpeech.removeCallbacks(restoreSpeech);
        textSpeech.setText(line);
        textSpeech.postDelayed(restoreSpeech, 2500);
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
            state.setExamDate(LocalDate.of(year, month + 1, day)); // DatePicker 의 month 는 0부터 센다.
            refresh();
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show();
    }
}
