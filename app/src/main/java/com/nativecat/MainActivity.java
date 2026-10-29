package com.nativecat;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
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

    // 진화 연출
    private View groupEvolve;
    private EvolveView evolveView;
    private CatView evolveCat;
    private TextView textEvolveTitle, textEvolveMessage;
    private Button buttonEvolveOk;
    private boolean evolving;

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
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayShowTitleEnabled(false); // 가운데에는 D-day를 둔다

        state = GameState.get(this);
        lastSeenCorrect = state.todayCorrect();
        textDday = findViewById(R.id.textDday);
        textSpeech = findViewById(R.id.textSpeech);
        textStage = findViewById(R.id.textStage);
        textNext = findViewById(R.id.textNext);
        catView = findViewById(R.id.catView);
        progressStage = findViewById(R.id.progressStage);
        buttonWrongNote = findViewById(R.id.buttonWrongNote);
        groupEvolve = findViewById(R.id.groupEvolve);
        evolveView = findViewById(R.id.evolveView);
        evolveCat = findViewById(R.id.evolveCat);
        textEvolveTitle = findViewById(R.id.textEvolveTitle);
        textEvolveMessage = findViewById(R.id.textEvolveMessage);
        buttonEvolveOk = findViewById(R.id.buttonEvolveOk);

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
        buttonEvolveOk.setOnClickListener(v -> finishEvolution());

        // 시연용: 단계 이름을 길게 누르면 다음 단계까지 외운 것으로 친다(저장하지 않아서 앱을 다시 켜면 사라진다)
        textStage.setOnLongClickListener(v -> {
            if (state.stage() >= GrowthRules.STAGE_START.length - 1) return false;
            state.demoNextStage();
            Toast.makeText(this, "시연용: 다음 단계까지 외운 것으로 칠게요", Toast.LENGTH_SHORT).show();
            refresh();
            evolveIfNeeded(300);
            return true;
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menuCollection) {
            startActivity(new Intent(this, CollectionActivity.class));
            return true;
        } else if (item.getItemId() == R.id.menuSettings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        evolveView.stop();
        voice.shutdown();
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        GameState now = GameState.get(this);
        if (now != state) { // 설정에서 "처음부터 다시"를 했으면 새 상태로 바꾼다
            state = now;
            lastSeenCorrect = state.todayCorrect();
        }
        refresh(); // 퀴즈를 풀고 돌아오면 다시 그린다.

        // 퀴즈에서 맞히고 왔으면 그만큼 밥을 먹고, 단계가 올랐으면 다 먹은 뒤 진화한다.
        int correct = state.todayCorrect();
        boolean ate = correct > lastSeenCorrect;
        if (ate) {
            catView.eat();
            saySoon("냠냠, 맛있다냥!");
        }
        lastSeenCorrect = correct;
        evolveIfNeeded(ate ? 3000 : 400);
    }

    private void refresh() {
        int stage = state.shownStage(); // 새 단계는 진화 연출을 본 뒤에 보여 준다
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
            int toNext = stage == state.stage() ? state.wordsToNextStage() : 0; // 진화를 기다리는 중이면 0
            progressStage.setMax(size);
            progressStage.setProgress(Math.max(0, size - toNext));
            textNext.setText("외운 단어 " + learned + "개 · 다음 단계까지 " + toNext + "개");
        }

        int days = state.daysLeft();
        String dday = days > 0 ? "D-" + days : days == 0 ? "D-day" : "시험 끝";
        textDday.setText(dday + " · 오늘 " + state.learnedToday() + " / " + state.dailyGoal() + "단어");
        buttonWrongNote.setText("오답 노트 " + state.wrongNote.size());
    }

    // ---------------- 진화 연출 ----------------

    // 단계가 올랐는데 아직 진화 연출을 안 봤으면 delayMillis 뒤에 보여 준다.
    private void evolveIfNeeded(long delayMillis) {
        if (evolving || state.stage() <= state.bestStage()) return;
        evolving = true;
        catView.postDelayed(this::playEvolution, delayMillis);
    }

    private void playEvolution() {
        int from = state.shownStage(), to = state.stage();
        textEvolveTitle.setText("어? 냥이 모습이…!");
        textEvolveMessage.setVisibility(View.INVISIBLE);
        buttonEvolveOk.setVisibility(View.INVISIBLE);
        groupEvolve.setVisibility(View.VISIBLE);
        evolveView.play(evolveCat, from, to, new EvolveView.Listener() {
            @Override
            public void onReveal() {
                textEvolveTitle.setText("축하해요!");
                textEvolveMessage.setText(GrowthRules.STAGE_NAMES[to] + "으로 진화했어요");
                textEvolveMessage.setVisibility(View.VISIBLE);
                // 새 모습이 톡 튀어나오게 한다 (속성 애니메이션)
                AnimatorSet pop = new AnimatorSet();
                pop.playTogether(ObjectAnimator.ofFloat(evolveCat, "scaleX", 0.7f, 1f),
                        ObjectAnimator.ofFloat(evolveCat, "scaleY", 0.7f, 1f));
                pop.setInterpolator(new OvershootInterpolator(3f));
                pop.setDuration(500);
                pop.start();
                groupEvolve.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                voice.speak("Wow!");
            }

            @Override
            public void onDone() {
                buttonEvolveOk.setVisibility(View.VISIBLE);
            }
        });
    }

    private void finishEvolution() {
        int to = state.stage();
        evolveView.stop();
        groupEvolve.setVisibility(View.GONE);
        state.markEvolved(to);
        evolving = false;
        refresh();
        catView.eat(); // 새 모습으로 기념 한 끼
        saySoon("짠! 새 모습 어때냥?");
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
