package com.nativecat;

import android.Manifest;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.DynamicDrawableSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.ImageSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.DragEvent;
import android.view.HapticFeedbackConstants;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.nativecat.growth.GrowthRules;
import com.nativecat.word.Word;
import com.nativecat.word.WordListActivity;
import com.nativecat.word.WrongNoteActivity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 냥이 방(첫 화면). 담당: 팀원 A */
public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_MIC = 3;
    private static final float PURR_CHANCE = 0.4f; // 쓰다듬을 때 외운 단어가 있어도 이 확률로 단어 대신 골골거린다

    private GameState state;
    private CatVoice voice;
    private Sfx sfx;
    private final Random random = new Random();
    private TextView textDday, textSpeech, textStage, textNext;
    private CatActor cat;   // 냥이 동작(3D 냥이나 지금 냥이)
    private View catView;   // 같은 냥이를 뷰로 다룰 때(옮기기, 늦게 하기)
    private ProgressBar progressStage, progressFullness;
    private Button buttonWrongNote;
    private TextView textFullness, textCoins, textFoodCount, textSnackCount;
    private View groupFood, groupSnack;
    private ImageView imageYarn, imageBundle;
    private int lastSeenCorrect; // 냥이 방에서 마지막으로 본 "오늘 맞힌 수"
    private boolean hintPosted;  // 자동 먹기 안내를 띄우려고 걸어 둔 상태
    private AlertDialog hintDialog; // 떠 있는 자동 먹기 안내
    private RoomTilt tilt;          // 기울기와 흔들기(③)
    private boolean yarnPlaying;
    private boolean yarnWithCat; // 실뭉치가 냥이 그림 속에 있는 동안(방의 실뭉치 그림은 숨긴다)
    private final Runnable snackRoll = () -> cat.rollOver(); // 간식을 한 입 먹은 뒤 뒹굴기

    // 캣타워: 누르거나 방에 한동안 가만히 두면 냥이가 꼭대기로 올라가 앉았다가 내려온다
    private static final long TOWER_IDLE_MILLIS = 30000, TOWER_STAY_MILLIS = 6000;
    private CatTowerView towerView;
    private boolean onTower;
    private boolean comingDown;     // 캣타워에서 내려오는 중(0.7초). 그동안은 다시 올라가지 않는다
    private boolean yarnAfterDown;  // 캣타워 위에서 실뭉치를 눌렀으면 내려온 다음에 논다
    private ValueAnimator climb;
    private int lastFloors = -1; // 방에서 마지막으로 본 캣타워 층 수(층이 늘면 알려 준다)
    private final Runnable idleClimb = this::climbTower;
    private final Runnable climbDown = () -> comeDown(false);

    // 발음 반응(②): 냥이가 단어를 읽으면 따라 말한다. 냥이 목소리가 끝나면 듣기 시작한다.
    private SpeechRecognizer recognizer;
    private Word sayWord;
    private boolean waitingToListen, promptStarted, listening;
    private final Runnable listenAnyway = this::startListening; // 목소리가 꺼져 있거나 안 나오면 그냥 듣는다

    // 진화 연출
    private View groupEvolve;
    private EvolveView evolveView;
    private CatActor evolveCat;
    private View evolveCatView;
    private TextView textEvolveTitle, textEvolveMessage;
    private Button buttonEvolveOk;
    private boolean evolving;

    private boolean opening; // 다른 화면을 여는 중(빨리 두 번 눌러도 한 번만 연다). 방이 다시 보이면 푼다

    // 배경(상점에서 고른 것). 뒷벽과 바닥이 만나는 선을 냥이 발에 맞춘다.
    private View root;
    private RoomBackdrop backdrop;
    private final android.view.ViewTreeObserver.OnGlobalLayoutListener placeBackdrop = this::placeBackdrop;

    // 냥이가 반응해서 바꾼 말풍선을 잠시 뒤 원래 대사로 돌려놓는다.
    private final Runnable restoreSpeech = () -> textSpeech.setText(CatLook.speechFor(state.mood(), state.fullness()));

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
        sfx = Sfx.get(this);
        lastSeenCorrect = state.todayCorrect();
        textDday = findViewById(R.id.textDday);
        textSpeech = findViewById(R.id.textSpeech);
        textStage = findViewById(R.id.textStage);
        textNext = findViewById(R.id.textNext);
        // 설정에서 3D 냥이를 켰으면(기본) 배치의 CatView 자리에 3D 냥이를 끼운다. 폰이 못 그리면 기록하고 다시 열어 2D 로.
        cat = Cat3DView.swapIn(findViewById(R.id.catView), state.cat3dOn, this::recreate);
        catView = (View) cat;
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
        imageBundle = findViewById(R.id.imageBundle);
        towerView = findViewById(R.id.towerView);
        towerView.setUse3D(cat instanceof Cat3DView); // 냥이가 3D 면 캣타워도 같은 그림체의 3D 로
        root = findViewById(R.id.main);
        backdrop = new RoomBackdrop(this);
        backdrop.setTheme(state.backdrop(), backdropMoves());
        root.setBackground(backdrop); // 배경은 상태 표시줄 밑까지 화면 전체에 깐다
        root.getViewTreeObserver().addOnGlobalLayoutListener(placeBackdrop);
        groupEvolve = findViewById(R.id.groupEvolve);
        evolveView = findViewById(R.id.evolveView);
        evolveCat = Cat3DView.swapIn(findViewById(R.id.evolveCat), state.cat3dOn, this::recreate);
        evolveCatView = (View) evolveCat;
        textEvolveTitle = findViewById(R.id.textEvolveTitle);
        textEvolveMessage = findViewById(R.id.textEvolveMessage);
        buttonEvolveOk = findViewById(R.id.buttonEvolveOk);

        voice = new CatVoice(this, talking -> {
            cat.setTalking(talking);
            // 따라 말하기: 냥이가 단어를 다 읽고 나면 듣기 시작한다(읽는 소리를 듣지 않게).
            // 읽기 시작하면 2.5초 대비를 지우고, 끝났다는 알림이 안 올 때만 쓰는 넉넉한 대비로 바꾼다.
            if (talking && waitingToListen && !promptStarted) {
                promptStarted = true;
                catView.removeCallbacks(listenAnyway);
                catView.postDelayed(listenAnyway, 8000);
            }
            if (!talking && waitingToListen && promptStarted) startListening();
        });
        cat.setListener(new CatView.Listener() {
            @Override
            public void onPet() {
                scheduleIdleClimb(); // 같이 노는 동안은 저절로 캣타워에 올라가지 않는다
                if (waitingToListen || listening) return; // 따라 말하는 중에는 말하지 않는다
                // 외운 단어가 있으면 그중 하나를 원어민 발음으로 말해 준다 (쓰다듬기가 곧 복습).
                // 단어가 없거나, 있어도 PURR_CHANCE 확률로는 골골거린다(골골 소리는 이어 쓰다듬어도 겹치지 않는다).
                List<Word> learned = state.learnedWords();
                if (learned.isEmpty() || random.nextFloat() < PURR_CHANCE) {
                    saySoon("골골골!");
                    sfx.purr(1f, 0);
                } else {
                    Word word = learned.get(random.nextInt(learned.size()));
                    saySoon(word.english + " (" + word.meaning + ")");
                    voice.speak(word.english);
                }
            }

            @Override
            public void onPoke() {
                scheduleIdleClimb();
                if (onTower) { // 캣타워 위에서 톡 누르면 내려온다(탑은 냥이에 가려서 누르기 어렵다)
                    comeDown(false);
                    return;
                }
                if (!waitingToListen && !listening) {
                    saySoon("냥!");
                    sfx.play(Sfx.MEOW, 1f, 0.95f + 0.1f * random.nextFloat()); // 음 높이를 조금씩 바꿔 매번 같지 않게
                }
            }
        });
        findViewById(R.id.buttonQuiz).setOnClickListener(v -> open(QuizActivity.class));
        findViewById(R.id.buttonShop).setOnClickListener(v -> open(ShopActivity.class));
        buttonWrongNote.setOnClickListener(v -> open(WrongNoteActivity.class));
        textDday.setOnClickListener(v -> pickExamDate());
        buttonEvolveOk.setOnClickListener(v -> finishEvolution());

        // 방 물건 그림 (ItemArt)
        textCoins.setCompoundDrawablesRelativeWithIntrinsicBounds(ItemArt.icon(this, "coin", 18), null, null, null);
        ((ImageView) findViewById(R.id.imageFood)).setImageDrawable(ItemArt.icon(this, "food", 56));
        ((ImageView) findViewById(R.id.imageSnack)).setImageDrawable(ItemArt.icon(this, "snack", 48));
        imageYarn.setImageDrawable(ItemArt.icon(this, "yarn", 48));
        imageBundle.setImageDrawable(ItemArt.icon(this, "bundle", 56));

        // 사료 봉지와 간식은 손가락으로 끌어서 냥이 입에 넣는다(드래그 앤 드롭). 누르기만 하면 방법을 알려 준다.
        groupFood.setOnTouchListener((v, e) -> startCarry(v, e, "food"));
        groupSnack.setOnTouchListener((v, e) -> startCarry(v, e, "snack"));
        catView.setOnDragListener(this::onCatDrag);
        imageYarn.setOnClickListener(v -> playYarn());
        findViewById(R.id.buttonSay).setOnClickListener(v -> startSaying());
        towerView.setOnClickListener(v -> climbTower());

        // 폰을 기울이면 냥이가 굴러가고, 흔들면 놀란다(③)
        tilt = new RoomTilt(this, catView, new RoomTilt.Listener() {
            @Override
            public void onRollStart() {
                if (!waitingToListen && !listening) saySoon("데굴데굴~ 어지럽다냥!"); // 따라 말하는 중이면 그 말풍선을 둔다
            }

            @Override
            public void onShake() {
                cat.startle();
                if (!waitingToListen && !listening) { // 듣는 중이면 소리를 내지 않는다(마이크에 들어가지 않게)
                    saySoon("깜짝이야! 흔들지 말라냥!");
                    sfx.play(Sfx.STARTLE);
                }
            }
        });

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
            open(CollectionActivity.class);
            return true;
        } else if (item.getItemId() == R.id.menuStamps) {
            StampBoardDialog.show(this);
            return true;
        } else if (item.getItemId() == R.id.menuWordList) {
            open(WordListActivity.class);
            return true;
        } else if (item.getItemId() == R.id.menuSettings) {
            open(SettingsActivity.class);
            return true;
        } else if (item.getItemId() == R.id.menuHowTo) {
            showHowTo();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // 다른 화면을 연다. 버튼을 빨리 두 번 누르거나 두 버튼을 잇달아 눌러도 하나만 열린다.
    private void open(Class<?> screen) {
        if (opening) return;
        opening = true;
        startActivity(new Intent(this, screen));
    }

    // 냥이 방의 숨은 조작(끌기, 쓰다듬기, 센서, 음성 인식)을 한곳에서 알려 준다. 메뉴 맨 끝 "냥이랑 노는 법".
    // 한 덩어리로 쓰면 읽기 힘들어서 세 쪽으로 나누고, 놀이마다 발바닥 그림과 머리말을 달고 사이를 띄운다.
    private static final String[][][] HOW_TO = {
            {
                    {"밥 주기", "사료 봉지나 간식을 손가락으로 냥이 입까지 끌어다 주세요."},
                    {"쓰다듬기", "머리를 몇 번 문지르면 골골거려요. 외운 단어를 하나 읽어 줄 때도 있어요."},
                    {"톡 누르기", "몸을 톡 누르면 \"냥!\" 해요. 3D 냥이는 옆으로 끌면 빙글 돌아요."},
            },
            {
                    {"기울이기와 흔들기", "폰을 옆으로 기울이면 데굴데굴 굴러가요. 조금 지나면 일어나서 가운데로 돌아와요. 세게 흔들면 깜짝 놀라요."},
                    {"따라 말하기", "마이크 단추를 누르고, 냥이가 읽어 준 단어를 따라 말해 보세요."},
            },
            {
                    {"실뭉치와 캣타워", "상점에서 사면 방에 놓여요. 누르면 같이 놀아요."},
                    {"시험 날짜", "위의 D-day를 누르면 바꿀 수 있어요."},
            },
    };

    private void showHowTo() {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.menu_how_to)
                .setMessage(howToPage(0))
                .setPositiveButton("다음", null)  // 누르면 창을 닫지 않고 쪽을 넘긴다(아래에서 바꿔 단다)
                .setNeutralButton("이전", null)
                .create();
        dialog.setOnShowListener(d -> {
            int[] page = {0};
            Button next = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            Button back = dialog.getButton(AlertDialog.BUTTON_NEUTRAL);
            Runnable turn = () -> {
                dialog.setTitle(getString(R.string.menu_how_to) + " " + (page[0] + 1) + "/" + HOW_TO.length);
                dialog.setMessage(howToPage(page[0]));
                back.setVisibility(page[0] > 0 ? View.VISIBLE : View.INVISIBLE);
                next.setText(page[0] < HOW_TO.length - 1 ? "다음" : "알겠어요");
            };
            next.setOnClickListener(v -> {
                if (page[0] == HOW_TO.length - 1) {
                    dialog.dismiss();
                } else {
                    page[0]++;
                    turn.run();
                }
            });
            back.setOnClickListener(v -> {
                page[0] = Math.max(0, page[0] - 1);
                turn.run();
            });
            turn.run();
        });
        dialog.show();
    }

    // 노는 법 한 쪽. 머리말 앞에 발바닥 그림을 넣고, 놀이 사이는 한 줄 띄운다.
    private CharSequence howToPage(int page) {
        int paw = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 15, getResources().getDisplayMetrics()));
        int pawColor = ContextCompat.getColor(this, R.color.peach);
        int headColor = ContextCompat.getColor(this, R.color.peach_dark);
        SpannableStringBuilder text = new SpannableStringBuilder();
        for (String[] item : HOW_TO[page]) {
            if (text.length() > 0) text.append("\n\n");
            int start = text.length();
            text.append("￼ ").append(item[0]); // 맨 앞 글자 자리에 발바닥 그림이 들어간다
            Drawable icon = ContextCompat.getDrawable(this, R.drawable.ic_paw).mutate();
            icon.setTint(pawColor);
            icon.setBounds(0, 0, paw, paw);
            text.setSpan(new ImageSpan(icon, Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    ? DynamicDrawableSpan.ALIGN_CENTER : DynamicDrawableSpan.ALIGN_BASELINE),
                    start, start + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.setSpan(new StyleSpan(Typeface.BOLD), start + 2, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.setSpan(new ForegroundColorSpan(headColor), start + 2, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            text.append('\n').append(item[1]);
        }
        return text;
    }

    @Override
    protected void onDestroy() {
        root.getViewTreeObserver().removeOnGlobalLayoutListener(placeBackdrop);
        evolveView.stop();
        voice.shutdown();
        if (recognizer != null) recognizer.destroy();
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        tilt.stop();
        stopSaying(); // 다른 화면으로 가면 듣기를 그만둔다
        sfx.stopPurr(); // 골골은 방에서만(부드럽게 줄여 끝낸다)
        catView.removeCallbacks(snackRoll);
        catView.removeCallbacks(idleClimb);
        comeDown(true); // 캣타워 위에 있었으면 바로 내려 둔다(돌아오면 바닥에서 시작)
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        opening = false;
        GameState now = GameState.get(this);
        if (now != state) { // 설정에서 "처음부터 다시"를 했으면 새 상태로 바꾼다
            state = now;
            lastSeenCorrect = state.todayCorrect();
        }
        // 설정에서 3D 냥이를 켜거나 껐으면 냥이를 바꿔 끼우려고 화면을 다시 만든다
        boolean want3d = state.cat3dOn && Cat3DView.usable(this);
        if (want3d != (cat instanceof Cat3DView)) {
            recreate();
            return;
        }
        state.noteLowDay();                    // 배고팠던 날을 적어 둔다 (자동 먹기 안내용)
        int autoFed = state.autoFeedIfNeeded(); // 자동 먹기가 켜져 있으면 알아서 하나 먹는다
        refresh(); // 퀴즈를 풀고 돌아오면 다시 그린다.
        tilt.start();
        int floors = state.towerFloors();
        if (lastFloors >= 1 && floors > lastFloors) saySoon("캣타워가 " + floors + "층이 됐다냥!");
        lastFloors = floors;
        scheduleIdleClimb();

        // 퀴즈를 풀고 왔으면 기뻐하고, 단계가 올랐으면 그 뒤에 진화한다.
        int correct = state.todayCorrect();
        boolean studied = correct > lastSeenCorrect;
        if (autoFed == GameState.ATE || autoFed == GameState.BOUGHT_AND_ATE) {
            cat.eat();
            saySoon("배고파서 사료를 하나 먹었어!");
        } else if (studied) {
            cat.cheer();
            saySoon("골골… 공부 잘했어!");
            sfx.purr(0.9f, 3000);
        }
        lastSeenCorrect = correct;
        evolveIfNeeded(autoFed == GameState.ATE || autoFed == GameState.BOUGHT_AND_ATE ? 3000 : studied ? 1200 : 400);
        if (!evolving && !hintPosted && !hintShowing() && state.shouldSuggestAutoFeed()) {
            hintPosted = true; // 방을 빨리 들락거려도 안내 창이 겹쳐 뜨지 않게 한 번만 건다
            catView.postDelayed(this::suggestAutoFeed, 1500);
        }
        // 처음 켠 사람에게 한 번만 무엇부터 하면 되는지 알려 준다. 창이 아니라 말풍선이라 녹화 스크립트를 막지 않는다.
        if (state.needsWelcome()) {
            state.setWelcomed();
            saySoon("반갑다냥! 퀴즈를 풀면 밥이 생긴다냥.\n노는 법은 오른쪽 위 메뉴에 있다냥.", 7000);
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
            case DragEvent.ACTION_DRAG_STARTED:
                tilt.setPaused(true); // 끌어 주는 동안은 냥이가 굴러가지 않는다
                return true;
            case DragEvent.ACTION_DRAG_LOCATION:
                cat.watch(e.getX(), e.getY());
                return true;
            case DragEvent.ACTION_DRAG_EXITED:
                cat.stopWatching();
                return true;
            case DragEvent.ACTION_DROP:
                cat.stopWatching();
                if (!cat.isOnHead(e.getX(), e.getY())) return false;
                giveItem((String) e.getLocalState());
                return true;
            case DragEvent.ACTION_DRAG_ENDED:
                cat.stopWatching();
                if (!onTower && !comingDown) tilt.setPaused(false); // 캣타워 위에서는 기울여도 안 굴러간다
                if (!e.getResult()) saySoon("냥이 입까지 끌어다 달라냥!");
                return true;
            default:
                return true; // ACTION_DRAG_STARTED 에 true 를 돌려줘야 다음 일을 받는다
        }
    }

    private void giveItem(String id) {
        catView.removeCallbacks(snackRoll); // 앞서 준 간식의 뒹굴기가 이번 동작을 끊지 않게
        boolean snack = id.equals("snack");
        int result = snack ? state.giveSnack() : state.feed();
        refresh(); // 대사를 바꾸기 전에 다시 그린다(refresh 가 기분 대사로 되돌려 놓기 때문)
        if (result == GameState.ATE && snack) {
            cat.bite();
            catView.postDelayed(snackRoll, 1400); // 한 입 먹고 기뻐서 데굴 뒹군다
            saySoon("간식이다냥! 최고다냥!");
            sfx.play(Sfx.MEOW, 1f, 1.12f); // 신나서 조금 높게
        } else if (result == GameState.ATE) {
            cat.eat();
            saySoon("냠냠! 맛있다냥!");
            sfx.purr(0.9f, 3000);
        } else if (result == GameState.BOUGHT_AND_ATE) {
            cat.eat();
            saySoon("코인 " + ShopItem.find("food").price + "개로 사료를 사서 먹었다냥!");
            sfx.play(Sfx.COIN);
        } else if (result == GameState.FULL) {
            cat.refuse();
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
                .setNegativeButton("나중에", (dialog, which) -> state.declineAutoFeedHint())
                .show();
    }

    private boolean hintShowing() {
        return hintDialog != null && hintDialog.isShowing();
    }

    // 실뭉치를 누르면 냥이 쪽으로 굴러가고, 냥이가 앞발로 툭툭 치며 놀다가 다시 굴려 보낸다.
    // 냥이 그림 속 실뭉치는 냥이 뷰 밖으로 나가면 잘려 보여서 뷰 안에서만 움직인다. 그래서 방의 실뭉치 그림이
    // 냥이 뷰 안쪽 자리(cat.yarnSpot)까지 굴러가 넘겨주고, 놀이가 끝나면 그 자리에서 넘겨받아 제자리로 굴러온다.
    private void playYarn() {
        if (yarnPlaying) return;
        if (onTower || comingDown) { // 캣타워 위에서는 냥이가 작아져 있어 실뭉치 자리가 안 맞는다. 먼저 내려온다
            yarnAfterDown = true;
            comeDown(false);
            return;
        }
        yarnPlaying = true;
        saySoon("데굴데굴! 재밌다냥!");
        float[] spot = cat.yarnSpot();
        int[] catAt = new int[2], yarnAt = new int[2];
        catView.getLocationInWindow(catAt);
        imageYarn.getLocationInWindow(yarnAt);
        float dx = catAt[0] + spot[0] - (yarnAt[0] + imageYarn.getWidth() / 2f);
        float dy = catAt[1] + spot[1] - (yarnAt[1] + imageYarn.getHeight() / 2f);
        // 냥이 그림 속 실뭉치와 비슷한 빠르기로 굴린다(그림 폭의 24%를 0.45초에), 굴러간 거리만큼 돈다
        float speed = catView.getWidth() * 0.24f / 0.45f;
        long millis = Math.max(200, Math.min(600, Math.round(Math.hypot(dx, dy) / Math.max(1f, speed) * 1000)));
        float turn = (float) Math.toDegrees(dx / Math.max(1f, imageYarn.getWidth() * 0.35f));
        imageYarn.animate().translationX(dx).translationY(dy).rotation(turn).setDuration(millis)
                .setInterpolator(new LinearInterpolator())
                .withEndAction(() -> {
                    yarnWithCat = true;
                    imageYarn.setVisibility(View.INVISIBLE); // 여기서부터는 냥이 그림 속 실뭉치
                    cat.playYarn();
                    imageYarn.postDelayed(this::yarnBack, CatView.YARN_MILLIS);
                }).start();
    }

    // 놀이가 끝나 냥이가 실뭉치를 굴려 보내면 방의 실뭉치 그림이 넘겨받아 제자리로 굴러온다
    private void yarnBack() {
        yarnWithCat = false;
        if (state.count("yarn") > 0) imageYarn.setVisibility(View.VISIBLE);
        imageYarn.animate().translationX(0f).translationY(0f).rotation(0f).setDuration(450)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> yarnPlaying = false).start();
    }

    // ---------------- 캣타워 ----------------

    // 방에 한동안 가만히 두면 냥이가 저절로 캣타워에 올라간다
    private void scheduleIdleClimb() {
        catView.removeCallbacks(idleClimb);
        if (state.towerFloors() > 0) catView.postDelayed(idleClimb, TOWER_IDLE_MILLIS);
    }

    // 냥이가 캣타워 꼭대기로 폴짝 올라가 작게 앉는다. 올라가 있을 때 다시 누르면 내려온다.
    private void climbTower() {
        if (onTower) {
            comeDown(false);
            return;
        }
        if (comingDown) return; // 다 내려오면 comeDown 이 다음 저절로 오르기를 건다
        if (evolving || waitingToListen || listening || yarnPlaying || climb != null
                || towerView.getVisibility() != View.VISIBLE || towerView.getHeight() == 0) {
            scheduleIdleClimb();
            return;
        }
        onTower = true;
        catView.removeCallbacks(idleClimb);
        tilt.setPaused(true);
        catView.setRotation(0f);
        // 발(뷰 아래 가운데)을 축으로 줄여서 꼭대기 방석 위에 발을 올린다
        float w = catView.getWidth(), h = catView.getHeight();
        catView.setPivotX(w / 2f);
        catView.setPivotY(h * 0.94f);
        float fromX = catView.getTranslationX(), fromY = catView.getTranslationY();
        float toX = towerView.getLeft() + towerView.getWidth() / 2f - (catView.getLeft() + w / 2f);
        float toY = towerView.getTop() + towerView.topY() - (catView.getTop() + h * 0.94f);
        float toScale = Math.min(0.5f, towerView.getWidth() * 1.3f / w);
        float hop = 40 * getResources().getDisplayMetrics().density;
        cat.setRunning(true);
        climb = ValueAnimator.ofFloat(0f, 1f);
        climb.setDuration(900);
        climb.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            catView.setTranslationX(fromX + (toX - fromX) * t);
            catView.setTranslationY(fromY + (toY - fromY) * t - hop * (float) Math.sin(Math.PI * t));
            float sc = 1f + (toScale - 1f) * t;
            catView.setScaleX(sc);
            catView.setScaleY(sc);
        });
        climb.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                climb = null;
                cat.setRunning(false);
                if (!onTower) return;
                saySoon("높은 데가 좋다냥!");
                catView.postDelayed(climbDown, TOWER_STAY_MILLIS);
            }
        });
        climb.start();
    }

    // 캣타워에서 바닥(제자리)으로 내려온다. now 면 움직임 없이 바로 내려 둔다(방을 나갈 때).
    private void comeDown(boolean now) {
        if (!onTower && !(now && comingDown)) return;
        onTower = false;
        catView.removeCallbacks(climbDown);
        if (climb != null) {
            climb.cancel();
            climb = null;
        }
        if (now) {
            resetCatPose();
            return;
        }
        comingDown = true;
        cat.setRunning(true);
        catView.animate().translationX(0f).translationY(0f).scaleX(1f).scaleY(1f).setDuration(700)
                .withEndAction(() -> {
                    cat.setRunning(false);
                    boolean yarn = yarnAfterDown;
                    resetCatPose();
                    scheduleIdleClimb();
                    if (yarn) playYarn();
                }).start();
    }

    private void resetCatPose() {
        comingDown = false;
        yarnAfterDown = false;
        catView.animate().cancel();
        cat.setRunning(false);
        catView.setTranslationX(0f);
        catView.setTranslationY(0f);
        catView.setScaleX(1f);
        catView.setScaleY(1f);
        catView.setPivotX(catView.getWidth() / 2f);
        catView.setPivotY(catView.getHeight() / 2f);
        tilt.setPaused(false);
    }

    // ---------------- 발음 반응(②) ----------------

    // 냥이가 단어 하나를 읽고, 사용자가 따라 말하면 귀를 쫑긋 세우고 듣는다.
    private void startSaying() {
        if (waitingToListen || listening || isFinishing() || isDestroyed()) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            saySoon("이 폰에서는 냥이 귀가 안 들린다냥.");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_MIC);
            return;
        }
        // 외운 단어가 있으면 그중에서, 없으면 단어장 전체에서 하나 고른다
        List<Word> pool = state.learnedWords();
        if (pool.isEmpty()) pool = state.words;
        if (pool.isEmpty()) return;
        sayWord = pool.get(random.nextInt(pool.size()));
        textSpeech.removeCallbacks(restoreSpeech);
        textSpeech.setText("따라 말해 달라냥! " + sayWord.english + " (" + sayWord.meaning + ")");
        waitingToListen = true;
        promptStarted = false;
        sfx.stopPurr();
        Bgm.get(this).hold(true); // 읽고 듣는 동안 배경 음악을 멈춘다(마이크에 음악이 들어가지 않게)
        // 대비 타이머를 먼저 건다. 발음 파일은 speak 안에서 바로 "읽기 시작"을 알리고 이 타이머를 넉넉한 것으로 바꾼다.
        catView.removeCallbacks(listenAnyway);
        catView.postDelayed(listenAnyway, 2500);
        voice.speak(sayWord.english);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode != REQUEST_MIC) return;
        // 권한 창이 닫히면 onResume 이 대사를 다시 그리므로, 그 뒤에 시작하게 한 번 미룬다
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) catView.post(this::startSaying);
        else catView.post(() -> saySoon("마이크를 켜 줘야 들을 수 있다냥."));
    }

    private void startListening() {
        if (!waitingToListen || isFinishing()) return;
        waitingToListen = false;
        catView.removeCallbacks(listenAnyway);
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(sayListener);
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US");
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        listening = true;
        cat.listen(true);
        textSpeech.setText("듣고 있다냥… " + sayWord.english);
        recognizer.startListening(intent);
    }

    private void stopSaying() {
        catView.removeCallbacks(listenAnyway);
        waitingToListen = false;
        if (listening && recognizer != null) recognizer.cancel();
        listening = false;
        cat.listen(false);
        Bgm.get(this).hold(false);
    }

    // 잘 따라 말하면 그루밍, 다른 말로 들리거나 못 들으면 갸우뚱. 코인은 주지 않는다(코인은 공부로만).
    private void finishSaying(List<String> heard, int error) {
        if (!listening) return;
        listening = false;
        cat.listen(false);
        Bgm.get(this).hold(false);
        if (SpeechCheck.matches(sayWord.english, heard)) {
            cat.groom();
            saySoon("발음 좋다냥! " + sayWord.english);
            sfx.play(Sfx.CORRECT);
            return;
        }
        cat.puzzle();
        String said = SpeechCheck.firstHeard(heard);
        if (!said.isEmpty()) {
            saySoon("\"" + said + "\"? 다시 들려 달라냥!");
        } else if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                || error == SpeechRecognizer.ERROR_SERVER) {
            saySoon("지금은 잘 안 들린다냥.");
        } else {
            saySoon("잘 못 들었다냥. 다시 해 달라냥!");
        }
    }

    private final RecognitionListener sayListener = new RecognitionListener() {
        @Override
        public void onResults(Bundle results) {
            ArrayList<String> heard = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            finishSaying(heard, -1);
        }

        @Override
        public void onError(int error) {
            finishSaying(null, error);
        }

        @Override
        public void onReadyForSpeech(Bundle params) {
        }

        @Override
        public void onBeginningOfSpeech() {
        }

        @Override
        public void onRmsChanged(float rmsdB) {
        }

        @Override
        public void onBufferReceived(byte[] buffer) {
        }

        @Override
        public void onEndOfSpeech() {
        }

        @Override
        public void onPartialResults(Bundle partialResults) {
        }

        @Override
        public void onEvent(int eventType, Bundle params) {
        }
    };

    // 배치가 끝날 때마다 냥이 칸 자리를 배경에 알려 준다(바뀐 게 없으면 배경이 그냥 넘긴다)
    private void placeBackdrop() {
        boolean wide = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        backdrop.place(root, catView, wide);
    }

    // 배경 움직임: 설정에서 켜 두었고, 폰 설정에서 애니메이션을 끄지 않았을 때만
    private boolean backdropMoves() {
        return state.backdropMotionOn && ValueAnimator.areAnimatorsEnabled();
    }

    // 배경이 어두우면 상태 표시줄(위)과 내비게이션 막대(아래)의 글자와 아이콘을 밝게 바꾼다
    private void applyBackdrop() {
        backdrop.setTheme(state.backdrop(), backdropMoves());
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), root);
        bars.setAppearanceLightStatusBars(!backdrop.backdrop().darkTop());
        bars.setAppearanceLightNavigationBars(!backdrop.backdrop().darkBottom());
    }

    private void refresh() {
        applyBackdrop();
        int stage = state.shownStage(); // 새 단계는 진화 연출을 본 뒤에 보여 준다
        int mood = state.mood();
        cat.setStage(stage);
        cat.setMood(mood);
        cat.setOutfit(state.wearHead, state.wearNeck);
        int fullness = state.fullness();
        textSpeech.setText(CatLook.speechFor(mood, fullness));

        progressFullness.setProgress(fullness);
        textFullness.setText(String.valueOf(fullness));
        textCoins.setText(String.valueOf(state.coins()));
        textFoodCount.setText(String.valueOf(state.count("food")));
        int snacks = state.count("snack");
        groupSnack.setVisibility(snacks > 0 ? View.VISIBLE : View.GONE);
        textSnackCount.setText(String.valueOf(snacks));
        imageYarn.setVisibility(state.count("yarn") == 0 ? View.GONE : yarnWithCat ? View.INVISIBLE : View.VISIBLE);
        showBundle(mood == 3);
        int floors = state.towerFloors();
        towerView.setVisibility(floors > 0 ? View.VISIBLE : View.GONE);
        if (floors > 0) towerView.setFloors(floors);
        // 캣타워가 있으면 실뭉치는 그 왼쪽에 둔다
        FrameLayout.LayoutParams yarnParams = (FrameLayout.LayoutParams) imageYarn.getLayoutParams();
        int yarnEnd = floors > 0 ? towerView.getLayoutParams().width : 0;
        if (yarnParams.getMarginEnd() != yarnEnd) {
            yarnParams.setMarginEnd(yarnEnd);
            imageYarn.setLayoutParams(yarnParams);
        }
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

    // 가출 기분이면 냥이 옆에 싸 둔 짐을 놓는다. 먹거나 퀴즈를 맞혀 기분이 풀리면 작아지며 사라진다.
    // 퀴즈에서 돌아올 때 화면이 다 바뀐 뒤에 보이게 조금 기다렸다 시작한다.
    private void showBundle(boolean packed) {
        if (packed) {
            imageBundle.animate().cancel();
            imageBundle.setScaleX(1f);
            imageBundle.setScaleY(1f);
            imageBundle.setVisibility(View.VISIBLE);
        } else if (imageBundle.getVisibility() == View.VISIBLE) {
            imageBundle.animate().scaleX(0f).scaleY(0f).setStartDelay(400).setDuration(500)
                    .withEndAction(() -> imageBundle.setVisibility(View.GONE)).start();
        }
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
        evolveCat.setStage(from); // 첫 장면부터 옛 모습으로
        evolveCat.setSilhouette(0);
        groupEvolve.setVisibility(View.VISIBLE);
        if (!(evolveCat instanceof Cat3DView)) {
            startEvolution(from, to);
            return;
        }
        // 3D 냥이는 진화 칸이 보여야 GL 준비를 시작해서 첫 장면이 늦게 올라온다. 그동안 칸을 투명하게 두어
        // 빛살 가운데 냥이 자리가 비어 보이지 않게 하고, 첫 장면이 올라오면(늦어도 0.8초 뒤) 연출을 시작한다.
        groupEvolve.setAlpha(0f);
        Runnable begin = new Runnable() {
            private boolean started;

            @Override
            public void run() {
                if (started) return;
                started = true;
                groupEvolve.removeCallbacks(this);
                groupEvolve.setAlpha(1f);
                startEvolution(from, to);
            }
        };
        ((Cat3DView) evolveCat).whenDrawn(begin);
        groupEvolve.postDelayed(begin, 800);
    }

    private void startEvolution(int from, int to) {
        sfx.play(Sfx.EVOLVE_START); // 빛살이 돌기 시작할 때 올라가는 소리(1.4초, 새 모습은 2.9초에 나온다)
        evolveView.play(evolveCat, from, to, new EvolveView.Listener() {
            @Override
            public void onReveal() {
                textEvolveTitle.setText("축하해요!");
                textEvolveMessage.setText(GrowthRules.STAGE_NAMES[to] + "으로 진화했어요");
                textEvolveMessage.setVisibility(View.VISIBLE);
                // 새 모습이 톡 튀어나오게 한다 (속성 애니메이션)
                AnimatorSet pop = new AnimatorSet();
                pop.playTogether(ObjectAnimator.ofFloat(evolveCatView, "scaleX", 0.7f, 1f),
                        ObjectAnimator.ofFloat(evolveCatView, "scaleY", 0.7f, 1f));
                pop.setInterpolator(new OvershootInterpolator(3f));
                pop.setDuration(500);
                pop.start();
                groupEvolve.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                sfx.play(Sfx.EVOLVE_DONE); // "짜잔"(두 가지 중 하나)
                // "Wow!"는 짜잔 소리가 끝날 무렵에 해서 겹치지 않게 한다
                groupEvolve.postDelayed(() -> {
                    if (evolving && !isFinishing()) voice.speak("Wow!");
                }, 800);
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
        cat.eat(); // 새 모습으로 기념 한 끼
        saySoon("짠! 새 모습이다냥!");
    }

    // 냥이 반응 대사를 2.5초 보여 주고 원래 대사로 돌아간다.
    private void saySoon(String line) {
        saySoon(line, 2500);
    }

    private void saySoon(String line, long millis) {
        textSpeech.removeCallbacks(restoreSpeech);
        textSpeech.setText(line);
        textSpeech.postDelayed(restoreSpeech, millis);
    }

    private void pickExamDate() {
        LocalDate date = state.examDate;
        new DatePickerDialog(this, (picker, year, month, day) -> {
            state.setExamDate(LocalDate.of(year, month + 1, day)); // DatePicker 의 month 는 0부터 센다.
            refresh();
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show();
    }
}
