package com.nativecat;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Point;
import android.os.Bundle;
import android.view.DragEvent;
import android.view.HapticFeedbackConstants;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nativecat.growth.GrowthRules;
import com.nativecat.word.Word;
import com.nativecat.word.WordListActivity;
import com.nativecat.word.WrongNoteActivity;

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
    private ProgressBar progressStage, progressFullness;
    private Button buttonWrongNote;
    private TextView textFullness, textCoins, textFoodCount, textSnackCount;
    private View groupFood, groupSnack;
    private ImageView imageYarn;
    private int lastSeenCorrect; // 냥이 방에서 마지막으로 본 "오늘 맞힌 수"
    private boolean hintPosted;  // 자동 먹기 안내를 띄우려고 걸어 둔 상태
    private AlertDialog hintDialog; // 떠 있는 자동 먹기 안내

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
        progressFullness = findViewById(R.id.progressFullness);
        buttonWrongNote = findViewById(R.id.buttonWrongNote);
        textFullness = findViewById(R.id.textFullness);
        textCoins = findViewById(R.id.textCoins);
        textFoodCount = findViewById(R.id.textFoodCount);
        textSnackCount = findViewById(R.id.textSnackCount);
        groupFood = findViewById(R.id.groupFood);
        groupSnack = findViewById(R.id.groupSnack);
        imageYarn = findViewById(R.id.imageYarn);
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
                    saySoon("골골골!");
                } else {
                    Word word = learned.get(random.nextInt(learned.size()));
                    saySoon(word.english + " (" + word.meaning + ")");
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
        findViewById(R.id.buttonShop).setOnClickListener(v ->
                startActivity(new Intent(this, ShopActivity.class)));
        buttonWrongNote.setOnClickListener(v ->
                startActivity(new Intent(this, WrongNoteActivity.class)));
        textDday.setOnClickListener(v -> pickExamDate());
        buttonEvolveOk.setOnClickListener(v -> finishEvolution());

        // 방 물건 그림 (ItemArt)
        textCoins.setCompoundDrawablesRelativeWithIntrinsicBounds(ItemArt.icon(this, "coin", 18), null, null, null);
        ((ImageView) findViewById(R.id.imageFood)).setImageDrawable(ItemArt.icon(this, "food", 56));
        ((ImageView) findViewById(R.id.imageSnack)).setImageDrawable(ItemArt.icon(this, "snack", 48));
        imageYarn.setImageDrawable(ItemArt.icon(this, "yarn", 48));

        // 사료 봉지와 간식은 손가락으로 끌어서 냥이 입에 넣는다(드래그 앤 드롭). 누르기만 하면 방법을 알려 준다.
        groupFood.setOnTouchListener((v, e) -> startCarry(v, e, "food"));
        groupSnack.setOnTouchListener((v, e) -> startCarry(v, e, "snack"));
        catView.setOnDragListener(this::onCatDrag);
        imageYarn.setOnClickListener(v -> playYarn());

        HungerWorker.schedule(this); // 1시간마다 배고픔을 확인해 알림을 보낸다

        // 시연용: 단계 이름을 길게 누르면 다음 단계까지 외운 것으로 친다(저장하지 않아서 앱을 다시 켜면 사라진다)
        // 녹화 영상에 찍히지 않게 안내 문구는 띄우지 않는다.
        textStage.setOnLongClickListener(v -> {
            if (state.stage() >= GrowthRules.STAGE_START.length - 1) return false;
            state.demoNextStage();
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
        } else if (item.getItemId() == R.id.menuWordList) {
            startActivity(new Intent(this, WordListActivity.class));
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
        state.noteLowDay();                    // 배고팠던 날을 적어 둔다 (자동 먹기 안내용)
        int autoFed = state.autoFeedIfNeeded(); // 자동 먹기가 켜져 있으면 알아서 하나 먹는다
        refresh(); // 퀴즈를 풀고 돌아오면 다시 그린다.

        // 퀴즈를 풀고 왔으면 기뻐하고, 단계가 올랐으면 그 뒤에 진화한다.
        int correct = state.todayCorrect();
        boolean studied = correct > lastSeenCorrect;
        if (autoFed == GameState.ATE || autoFed == GameState.BOUGHT_AND_ATE) {
            catView.eat();
            saySoon("배고파서 사료를 하나 먹었다냥!");
        } else if (studied) {
            catView.cheer();
            saySoon("공부 잘했다냥!");
        }
        lastSeenCorrect = correct;
        evolveIfNeeded(autoFed == GameState.ATE || autoFed == GameState.BOUGHT_AND_ATE ? 3000 : studied ? 1200 : 400);
        if (!evolving && !hintPosted && !hintShowing() && state.shouldSuggestAutoFeed()) {
            hintPosted = true; // 방을 빨리 들락거려도 안내 창이 겹쳐 뜨지 않게 한 번만 건다
            catView.postDelayed(this::suggestAutoFeed, 1500);
        }
    }

    // ---------------- 사료 주기 ----------------

    // 손가락이 닿자마자 끌기를 시작한다. 그림자는 사료 알갱이(또는 간식) 그림이다.
    private boolean startCarry(View source, MotionEvent e, String id) {
        if (e.getActionMasked() != MotionEvent.ACTION_DOWN) return false;
        int px = Math.round(56 * getResources().getDisplayMetrics().density);
        View.DragShadowBuilder shadow = new View.DragShadowBuilder(source) {
            @Override
            public void onProvideShadowMetrics(Point size, Point touch) {
                size.set(px, px);
                touch.set(px / 2, px / 2);
            }

            @Override
            public void onDrawShadow(Canvas canvas) {
                ItemArt.draw(canvas, id.equals("food") ? "kibble" : id, px / 2f, px / 2f, px, px * 0.035f);
            }
        };
        source.startDragAndDrop(ClipData.newPlainText("item", id), shadow, id, 0);
        return true;
    }

    // 끌고 오는 동안 냥이가 쳐다보고, 머리(입) 위에 놓으면 먹는다.
    // 다른 앱에서 끌어 온 것(분할 화면)은 받지 않는다. 우리 끌기는 localState 에 물건 이름이 들어 있다.
    private boolean onCatDrag(View view, DragEvent e) {
        if (!(e.getLocalState() instanceof String)) return false;
        switch (e.getAction()) {
            case DragEvent.ACTION_DRAG_LOCATION:
                catView.watch(e.getX(), e.getY());
                return true;
            case DragEvent.ACTION_DRAG_EXITED:
                catView.stopWatching();
                return true;
            case DragEvent.ACTION_DROP:
                catView.stopWatching();
                if (!catView.isOnHead(e.getX(), e.getY())) return false;
                giveItem((String) e.getLocalState());
                return true;
            case DragEvent.ACTION_DRAG_ENDED:
                catView.stopWatching();
                if (!e.getResult()) saySoon("냥이 입까지 끌어다 달라냥!");
                return true;
            default:
                return true; // ACTION_DRAG_STARTED 에 true 를 돌려줘야 다음 일을 받는다
        }
    }

    private void giveItem(String id) {
        boolean snack = id.equals("snack");
        int result = snack ? state.giveSnack() : state.feed();
        refresh(); // 대사를 바꾸기 전에 다시 그린다(refresh 가 기분 대사로 되돌려 놓기 때문)
        if (result == GameState.ATE && snack) {
            catView.bite();
            catView.postDelayed(catView::cheer, 1400);
            saySoon("간식이다냥! 최고다냥!");
        } else if (result == GameState.ATE) {
            catView.eat();
            saySoon("냠냠! 맛있다냥!");
        } else if (result == GameState.BOUGHT_AND_ATE) {
            catView.eat();
            saySoon("코인 " + ShopItem.find("food").price + "개로 사료를 사서 먹었다냥!");
        } else if (result == GameState.FULL) {
            catView.refuse();
            saySoon("배불러서 못 먹겠다냥!");
        } else if (result == GameState.NO_COINS) {
            saySoon("퀴즈 풀고 와 달라냥!");
        }
    }

    // 최근 자주 배고팠으면 자동 먹기를 알려 주고 바로 켤 수 있게 한다 (C-15)
    private void suggestAutoFeed() {
        hintPosted = false;
        // 기다리는 1.5초 사이에 화면을 돌리면 이 방은 없어지고 새 방이 다시 건다. 없어진 방에는 창을 띄우지 않는다.
        if (isFinishing() || isDestroyed() || evolving || hintShowing() || !state.shouldSuggestAutoFeed()) return;
        hintDialog = new AlertDialog.Builder(this)
                .setTitle("알아서 먹기")
                .setMessage("요즘 냥이가 자주 배고팠어요. 배부름이 " + GameState.AUTO_FEED_AT
                        + " 이하가 되면 사료를 알아서 하나 먹게 할까요? 설정에서 언제든 끌 수 있어요.")
                .setCancelable(false)
                .setPositiveButton("켜기", (dialog, which) -> {
                    state.setAutoFeedOn(true);
                    saySoon("이제 알아서 먹겠다냥!");
                })
                .setNegativeButton("괜찮아요", (dialog, which) -> state.declineAutoFeedHint())
                .show();
    }

    private boolean hintShowing() {
        return hintDialog != null && hintDialog.isShowing();
    }

    // 실뭉치를 누르면 데굴데굴 굴러갔다 돌아온다
    private void playYarn() {
        float distance = -70 * getResources().getDisplayMetrics().density;
        AnimatorSet roll = new AnimatorSet();
        roll.playTogether(ObjectAnimator.ofFloat(imageYarn, "translationX", 0f, distance, 0f),
                ObjectAnimator.ofFloat(imageYarn, "rotation", 0f, -360f, 0f));
        roll.setDuration(1600);
        roll.start();
        catView.cheer();
        saySoon("데굴데굴! 재밌다냥!");
    }

    private void refresh() {
        int stage = state.shownStage(); // 새 단계는 진화 연출을 본 뒤에 보여 준다
        int mood = state.mood();
        catView.setStage(stage);
        catView.setMood(mood);
        catView.setOutfit(state.wearHead, state.wearNeck);
        textSpeech.setText(CatLook.speechFor(mood));

        int fullness = state.fullness();
        progressFullness.setProgress(fullness);
        textFullness.setText(String.valueOf(fullness));
        textCoins.setText(String.valueOf(state.coins()));
        textFoodCount.setText(String.valueOf(state.count("food")));
        int snacks = state.count("snack");
        groupSnack.setVisibility(snacks > 0 ? View.VISIBLE : View.GONE);
        textSnackCount.setText(String.valueOf(snacks));
        imageYarn.setVisibility(state.count("yarn") > 0 ? View.VISIBLE : View.GONE);
        textStage.setText(GrowthRules.STAGE_NAMES[stage]);

        int learned = state.learnedCount();
        int lastStage = GrowthRules.STAGE_START.length - 1;
        if (stage >= lastStage) {
            progressStage.setMax(1);
            progressStage.setProgress(1);
            textNext.setText("외운 단어 " + learned + "개");
        } else {
            int size = GrowthRules.STAGE_START[stage + 1] - GrowthRules.STAGE_START[stage];
            int toNext = stage == state.stage() ? state.wordsToNextStage() : 0; // 진화를 기다리는 중이면 0
            progressStage.setMax(size);
            progressStage.setProgress(Math.max(0, size - toNext));
            textNext.setText("외운 단어 " + learned + "개, 다음 단계까지 " + toNext + "개");
        }

        int days = state.daysLeft();
        String dday = days > 0 ? "D-" + days : days == 0 ? "D-day" : "시험 끝";
        textDday.setText(dday + ", 오늘 " + state.learnedToday() + " / " + state.dailyGoal() + "단어");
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
        saySoon("짠! 새 모습이다냥!");
    }

    // 냥이 반응 대사를 2.5초 보여 주고 원래 대사로 돌아간다.
    private void saySoon(String line) {
        textSpeech.removeCallbacks(restoreSpeech);
        textSpeech.setText(line);
        textSpeech.postDelayed(restoreSpeech, 2500);
    }

    private void pickExamDate() {
        LocalDate date = state.examDate;
        new DatePickerDialog(this, (picker, year, month, day) -> {
            state.setExamDate(LocalDate.of(year, month + 1, day)); // DatePicker 의 month 는 0부터 센다.
            refresh();
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show();
    }
}
