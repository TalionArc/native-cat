package com.nativecat;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;

import java.util.Random;

/**
 * 앱 안에서 직접 그리는 냥이. 담당: 팀원 A
 *
 * 그림은 제안발표 때 만든 catSVG(100×100 좌표)를 Canvas 로 옮긴 것이다(교재 10주 그래픽).
 * 숨쉬기, 눈 깜빡임, 꼬리 흔들기, 귀 움찔은 시간에 따라 저절로 움직인다.
 * 눈동자는 손가락을 따라가고, 머리를 쓰다듬으면 좋아하고, 몸을 톡 누르면 튕긴다.
 * 앞발은 레이맨처럼 팔 없이 몸 옆에 떠 있어서 손을 흔들거나 사료를 집어 먹을 수 있다.
 */
public class CatView extends View implements CatActor {

    public interface Listener {
        void onPet();   // 머리를 쓰다듬기 시작했을 때 (한 번 쓰다듬는 동안 한 번)
        void onPoke();  // 몸을 톡 눌렀을 때
    }

    // 색 (catSVG 와 같다)
    private static final int FUR = 0xFFF4B37A, LINE = 0xFF4A3B32, STRIPE = 0xFFD98A4E, PINK = 0xFFF7A8A0,
            BELLY = 0xFFFFF1E2, SHINE = 0xFFFFFFFF, NAVY = 0xFF2F3A56, GOLD = 0xFFF2C14E, MINT = 0xFF9EDFC8,
            SHIRT = 0xFFFFFFFF, TIE = 0xFFE4572E, TEAR = 0xFF8EC5F0, MOUTH = 0xFFC9655B, KIBBLE = 0xFFD98A4E,
            HEART = 0xFFF26D7D, DUST = 0xFFD9C4A8;

    private static final float EAT_TIME = 2.8f;  // 밥 먹는 동작 길이(초): 한 입씩 두 번
    private static final float BITE_TIME = 1.4f;
    private static final float SULK_TIME = 2.6f; // 틀렸을 때 시무룩한 시간(초)
    private static final float GROOM_TIME = 2.2f, PUZZLE_TIME = 1.8f, STARTLE_TIME = 1.6f, ROLL_TIME = 1.8f,
            YARN_TIME = 2.9f;

    /** playYarn 이 끝나기까지 걸리는 시간(밀리초). 방의 실뭉치는 그동안 숨긴다. */
    public static final long YARN_MILLIS = 2900;
    /** 실뭉치가 들어오고 나가는 자리(그림 좌표). 공 반지름이 8쯤이라 86이면 뷰(0~100) 안에 다 들어온다. Cat3DView 도 같다. */
    static final float YARN_EDGE_X = 86f, YARN_Y = 88f;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF oval = new RectF();
    private final Random random = new Random();

    private int stage;  // 0 아기냥 ~ 4 원어민냥
    private int mood;   // 0 배부름 ~ 3 가출
    private int silhouette; // 0 이 아니면 냥이 전체를 이 색 하나로 그린다
    private Listener listener;

    // 시간
    private long lastFrameMillis;
    private float time;

    // 저절로 하는 움직임
    private float nextBlink = 2f, blinkStart = -1f;
    private float nextTwitch = 3f, twitchStart = -1f;
    private boolean twitchLeft;
    private float nextGlance = 4f;

    // 손가락에 대한 반응
    private float lookX, lookY, lookTargetX, lookTargetY; // 눈동자 (-1 ~ 1)
    private float happy, happyTarget;                      // 쓰다듬기 (0 ~ 1)
    private float tilt, tiltTarget, tiltUntil;             // 고개 기울기 (도)
    private float squash, squashSpeed;                     // 눌렸을 때 찌그러짐 (용수철)
    private float mouth;                                   // 입 벌림 (0 ~ 1)
    private float sulk;                                    // 시무룩 (0 ~ 1)
    private boolean talking;                               // 말하는 중 (CatVoice)
    private boolean touching, petNotified;
    private float lastX, lastY, petDistance, moveDistance;

    // 떠 있는 앞발 (0 왼쪽, 1 오른쪽)
    private final float[] pawX = {29f, 71f}, pawY = {73f, 73f}, pawRot = new float[2];
    private final boolean[] pawPalm = new boolean[2];   // 발바닥(젤리)이 보이는지
    private final boolean[] pawKibble = new boolean[2]; // 사료 한 알을 들고 있는지
    private float waveUntil = -1f, startleUntil = -1f, eatStart = -1f, sulkUntil = -1f, cheerUntil = -1f;
    private float eatLength = EAT_TIME; // 이번에 먹는 시간 (eat 은 두 입, bite 는 한 입)

    // 사료를 끌고 오는 손가락을 쳐다본다
    private boolean watching;
    private float watchOpen; // 사료가 입에 가까울수록 입을 크게 벌린다 (0 ~ 1)

    // 입은 꾸미기 (ItemArt 그림 이름, 없으면 "")
    private String wearHead = "", wearNeck = "";

    // 놀이: 우다다(④), 발음 반응(②), 흔들기(③), 간식 뒹굴기, 실뭉치
    private boolean running, listening;
    private float run, listen, puff; // 달리기, 귀 쫑긋, 놀라서 부푼 꼬리 (0 ~ 1)
    private float groomStart = -1f, puzzleUntil = -1f, startleStart = -1f, rollStart = -1f, yarnStart = -1f;
    private int rollDir = 1;
    private float tailPhase;         // 꼬리 흔들기 위상. 달리면 빨라진다.
    // 화면 쪽이 냥이를 옮기면(우다다, 기울기) 옮긴 거리(px)와 빠르기(px/초)로 움직이는 쪽(-1 왼쪽, 1 오른쪽)을 정한다.
    // 굴러가는 자세(두 손 번쩍)는 이 뷰 자신이 옮겨질 때(기울기)만 본다. 우다다는 바깥 틀을 옮긴다.
    private float shiftX = Float.NaN, speedX, ownX = Float.NaN, ownSpeedX;
    private int facing = -1;
    private int puzzleSide = 1; // ? 를 띄울 쪽 (갸우뚱을 시작할 때 정한다)
    private float density = 1f;
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final PathMeasure measure = new PathMeasure();
    private final float[] point = new float[2];

    public CatView(Context context) {
        super(context);
        init();
    }

    public CatView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setColor(LINE);
        density = getResources().getDisplayMetrics().density;
    }

    public void setStage(int stage) {
        this.stage = stage;
        invalidate();
    }

    public void setMood(int mood) {
        this.mood = mood;
        invalidate();
    }

    /** 냥이를 한 가지 색 실루엣으로 그린다(0 이면 원래 색). 진화 연출과 도감의 아직 못 만난 단계에 쓴다. */
    public void setSilhouette(int color) {
        if (color == silhouette) return;
        silhouette = color;
        PorterDuffColorFilter filter = color == 0 ? null : new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN);
        fillPaint.setColorFilter(filter);
        strokePaint.setColorFilter(filter);
        invalidate();
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /** 말하는 동안 입을 오물오물 움직인다. CatVoice 가 말을 시작하고 끝낼 때 부른다. */
    public void setTalking(boolean talking) {
        this.talking = talking;
    }

    /** 사료 그릇에서 한 알씩 집어 두 번 먹는다(약 2.8초). */
    public void eat() {
        eatStart = time;
        eatLength = EAT_TIME;
        sulkUntil = -1f;
    }

    /** 한 입만 먹는다(약 1.4초). 퀴즈에서 맞혔을 때 쓴다. */
    public void bite() {
        eatStart = time;
        eatLength = BITE_TIME;
        sulkUntil = -1f;
    }

    /** 기뻐서 폴짝 뛰며 손을 흔든다(약 1초). */
    public void cheer() {
        cheerUntil = time + 1f;
        waveUntil = time + 0.9f;
        squashSpeed = -6f; // 위로 쭉 늘어났다가 튕긴다
        mouth = 1f;
        sulkUntil = -1f;
    }

    /** 배불러서 고개를 홱 돌린다(약 1초). */
    public void refuse() {
        boolean left = random.nextBoolean();
        tiltTarget = left ? -16f : 16f;
        tiltUntil = time + 1f;
        lookTargetX = left ? -1f : 1f;
        lookTargetY = -0.3f;
        nextGlance = time + 1.2f;
    }

    /** 머리 꾸미기와 목 꾸미기를 입힌다. 없으면 "" 나 null. 그림은 ItemArt 가 그린다. */
    public void setOutfit(String head, String neck) {
        wearHead = head == null ? "" : head;
        wearNeck = neck == null ? "" : neck;
        invalidate();
    }

    /** 사료를 끌고 오는 손가락(이 뷰 좌표)을 쳐다보고, 입 가까이 오면 입을 벌린다. */
    public void watch(float viewX, float viewY) {
        float x = toCatX(viewX), y = toCatY(viewY);
        watching = true;
        lookAt(x, y);
        float distance = (float) Math.hypot(x - 50f, y - 52f);
        watchOpen = Math.max(0f, Math.min(1f, 1f - (distance - 8f) / 40f));
    }

    public void stopWatching() {
        watching = false;
        watchOpen = 0f;
        lookTargetX = 0f;
        lookTargetY = 0f;
    }

    /** (이 뷰 좌표) 자리가 냥이 머리 위인지. 사료를 입에 넣었는지 볼 때 쓴다. */
    public boolean isOnHead(float viewX, float viewY) {
        return onHead(toCatX(viewX), toCatY(viewY));
    }

    // 화면 좌표를 냥이 좌표(0~100)로 바꾼다
    private float toCatX(float viewX) {
        float size = Math.min(getWidth(), getHeight());
        return (viewX - (getWidth() - size) / 2f) * 100f / size;
    }

    private float toCatY(float viewY) {
        float size = Math.min(getWidth(), getHeight());
        return (viewY - (getHeight() - size) / 2f) * 100f / size;
    }

    /** 틀렸을 때 고개를 떨구고 두 손을 모아 콕콕 맞댄다(약 2.6초). 쓰다듬으면 금방 풀린다. */
    public void sulk() {
        sulkUntil = time + SULK_TIME;
        eatStart = -1f;
        nextGlance = sulkUntil;
    }

    /**
     * 우다다(④): 켜 두는 동안 신나게 달린다. 화면을 가로질러 옮기는 것은 화면 쪽(translationX)이 하고,
     * 냥이는 옮겨지는 쪽을 보고 달린다.
     */
    public void setRunning(boolean running) {
        this.running = running;
        if (running) sulkUntil = -1f;
    }

    /** 발음 반응(②): 듣는 동안 귀를 쫑긋 세우고 귀 옆에 소리 물결을 띄운다. */
    public void listen(boolean on) {
        listening = on;
        if (on) sulkUntil = -1f;
    }

    /** 발음 반응(②): 잘 따라 말하면 앞발을 핥아 얼굴을 닦는다(그루밍, 약 2.2초). */
    public void groom() {
        groomStart = time;
        eatStart = -1f;
        sulkUntil = -1f;
    }

    /** 발음 반응(②): 못 알아들으면 고개를 갸우뚱하고 머리 위에 ? 를 띄운다(약 1.8초). */
    public void puzzle() {
        puzzleUntil = time + PUZZLE_TIME;
        tiltTarget = random.nextBoolean() ? 17f : -17f;
        tiltUntil = puzzleUntil;
        puzzleSide = tiltTarget > 0 ? 1 : -1;
        twitchStart = time;
        twitchLeft = tiltTarget > 0;
    }

    /** 흔들기(③): 깜짝 놀라 꼬리가 펑 부풀고 두 손을 번쩍 든다(약 1.6초). */
    public void startle() {
        startleStart = time;
        startleUntil = time + 0.9f;
        squashSpeed = -8f;
        mouth = 1f;
        sulkUntil = -1f;
    }

    /** 간식: 기뻐서 데굴 한 바퀴 구르고 하트를 띄운다(약 1.8초). */
    public void rollOver() {
        rollStart = time;
        rollDir = random.nextBoolean() ? 1 : -1;
        eatStart = -1f;
        sulkUntil = -1f;
    }

    /** 실뭉치: 오른쪽에서 굴러온 실뭉치를 두 앞발로 툭툭 치다가 다시 굴려 보낸다(YARN_MILLIS). */
    public void playYarn() {
        yarnStart = time;
        eatStart = -1f;
        sulkUntil = -1f;
    }

    // ---------------- 움직임 계산 ----------------

    @Override
    protected void onDraw(Canvas canvas) {
        long now = SystemClock.uptimeMillis();
        float dt = lastFrameMillis == 0 ? 0f : Math.min(0.05f, (now - lastFrameMillis) / 1000f);
        if (now - lastFrameMillis > 100) { // 한동안 안 보였으면 옮겨진 거리를 새로 잰다(빠르기가 튀지 않게)
            shiftX = Float.NaN;
            ownX = Float.NaN;
        }
        lastFrameMillis = now;
        update(dt);

        float size = Math.min(getWidth(), getHeight());
        canvas.save();
        canvas.translate((getWidth() - size) / 2f, (getHeight() - size) / 2f);
        canvas.scale(size / 100f, size / 100f);
        drawCat(canvas);
        canvas.restore();

        // 다음 화면 주기에 또 그린다. 화면에 안 보이면 저절로 멈추고, 다시 보이면 이어진다.
        postInvalidateOnAnimation();
    }

    private void update(float dt) {
        time += dt;

        // 화면 쪽이 냥이를 옮기면(우다다, 기울기) 그 빠르기와 쪽을 잰다
        float shift = totalShiftX(), own = getTranslationX();
        if (!Float.isNaN(shiftX) && dt > 0f) {
            speedX = approach(speedX, (shift - shiftX) / dt, dt, 10f);
            ownSpeedX = approach(ownSpeedX, (own - ownX) / dt, dt, 10f);
        } else {
            speedX = 0f;
            ownSpeedX = 0f;
        }
        shiftX = shift;
        ownX = own;
        if (Math.abs(speedX) > 40f * density) facing = speedX > 0 ? 1 : -1;
        boolean whee = !running && Math.abs(ownSpeedX) > 120f * density; // 기울여서 빨리 굴러가는 중

        // 놀이 동작이 끝났는지 보고, 정도(0 ~ 1)를 부드럽게 바꾼다
        if (groomStart >= 0 && time - groomStart > GROOM_TIME) groomStart = -1f;
        if (startleStart >= 0 && time - startleStart > STARTLE_TIME) startleStart = -1f;
        if (rollStart >= 0 && time - rollStart > ROLL_TIME + 1.2f) rollStart = -1f; // 하트가 다 떠오를 때까지
        if (yarnStart >= 0 && time - yarnStart > YARN_TIME) {
            yarnStart = -1f;
            nextGlance = time + 0.5f;
        }
        run = approach(run, running ? 1f : 0f, dt, 6f);
        listen = approach(listen, listening ? 1f : 0f, dt, 8f);
        float puffTarget = startleStart >= 0 && time - startleStart < STARTLE_TIME - 0.5f ? 1f : 0f;
        puff = approach(puff, puffTarget, dt, puffTarget > puff ? 25f : 3f); // 펑 부풀고 천천히 가라앉는다
        tailPhase += dt * 2f * (float) Math.PI / (2.4f - 1.9f * run);   // 달리면 꼬리를 빨리 흔든다
        if (whee) startleUntil = Math.max(startleUntil, time + 0.1f);   // 굴러가는 동안 두 손을 번쩍

        // 눈 깜빡임: 2~5초마다, 가끔은 두 번 연달아
        if (blinkStart < 0 && happy < 0.5f && time >= nextBlink) blinkStart = time;
        if (blinkStart >= 0 && time - blinkStart > 0.16f) {
            blinkStart = -1f;
            nextBlink = time + (random.nextInt(5) == 0 ? 0.25f : 2f + random.nextFloat() * 3f);
        }

        // 귀 움찔: 3~7초마다 한쪽
        if (twitchStart < 0 && time >= nextTwitch) {
            twitchStart = time;
            twitchLeft = random.nextBoolean();
        }
        if (twitchStart >= 0 && time - twitchStart > 0.3f) {
            twitchStart = -1f;
            nextTwitch = time + 3f + random.nextFloat() * 4f;
        }

        // 아무도 안 만지면 가끔 딴 데를 본다
        if (!touching && !watching && time >= nextGlance) {
            boolean center = random.nextInt(3) == 0;
            lookTargetX = center ? 0f : random.nextFloat() * 2f - 1f;
            lookTargetY = center ? 0f : (random.nextFloat() * 2f - 1f) * 0.6f;
            nextGlance = time + 2f + random.nextFloat() * 3f;
        }

        // 시무룩한 동안은 바닥을 본다
        boolean sulking = time < sulkUntil;
        if (sulking && !touching) {
            lookTargetX = 0f;
            lookTargetY = 1f;
        }

        // 놀이 중에 보는 곳
        if (run > 0.3f) {          // 달릴 때는 앞을 본다(오른쪽으로 달리면 뒤집어 그리므로 그림에서는 늘 왼쪽이 앞)
            lookTargetX = -0.9f;
            lookTargetY = 0f;
        } else if (whee) {         // 굴러가는 쪽
            lookTargetX = facing;
            lookTargetY = -0.4f;
        } else if (yarnStart >= 0) { // 실뭉치
            lookTargetX = Math.max(-1f, Math.min(1f, (yarnX() - 50f) / 22f));
            lookTargetY = 1f;
        } else if (groomStart >= 0) { // 핥는 앞발
            lookTargetX = 0.6f;
            lookTargetY = 0.4f;
        } else if (time < puzzleUntil) { // 갸우뚱하며 위를 본다
            lookTargetX = tiltTarget > 0 ? 0.7f : -0.7f;
            lookTargetY = -0.7f;
        }

        if (time > tiltUntil) tiltTarget = 0f;
        lookX = approach(lookX, lookTargetX, dt, 10f);
        lookY = approach(lookY, lookTargetY, dt, 10f);
        boolean joyful = time < cheerUntil || run > 0.3f || rolling() || licking();
        happy = approach(happy, Math.max(happyTarget, joyful ? 1f : 0f), dt, 6f);
        sulk = approach(sulk, sulking ? 1f : 0f, dt, 5f);
        // 좋아하면 고개를 살짝 기울이고, 시무룩하면 반대쪽으로 떨군다. 그루밍할 때는 앞발 쪽으로.
        tilt = approach(tilt, tiltTarget + happy * 8f - sulk * 7f + (groomStart >= 0 ? 5f : 0f), dt, 6f);
        mouth = approach(mouth, 0f, dt, 3f);
        // 말하는 동안은 한 음절(0.15초쯤)마다 입을 벌렸다 오므린다. 크기를 조금씩 달리해 말하는 것처럼 보이게 한다.
        if (talking) {
            float syllable = Math.abs((float) Math.sin(time * 21)) * (0.7f + 0.3f * (float) Math.sin(time * 7.3));
            mouth = Math.max(mouth, 0.2f + 0.8f * syllable);
        }
        if (watching) mouth = Math.max(mouth, watchOpen);
        if (run > 0.3f) mouth = Math.max(mouth, 0.45f);
        if (whee) mouth = Math.max(mouth, 0.7f);

        // 찌그러짐은 용수철처럼 몇 번 출렁이다 돌아온다
        squashSpeed += (-170f * squash - 9f * squashSpeed) * dt;
        squash += squashSpeed * dt;

        if (eatStart >= 0 && time - eatStart > eatLength) eatStart = -1f;
        updatePaws(dt);
    }

    // 앞발이 가야 할 자리를 정하고 그쪽으로 따라가게 한다.
    // 먹기 > 실뭉치 > 그루밍 > 구르기 > 달리기 > 놀람 > 손 흔들기 > 시무룩 > 꾹꾹이 > 둥둥 순서로 앞선다.
    private void updatePaws(float dt) {
        float bob = (float) Math.sin(time * 2 * Math.PI / 3.2 + 0.8);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -1f : 1f;
            float tx = 50f + side * 21f;
            float ty = 73f + bob * (i == 0 ? 0.9f : 0.7f);
            float tr = -side * 8f;
            boolean palm = false, kibble = false;

            if (eatStart >= 0) {
                float e = time - eatStart;
                int biter = e < BITE_TIME ? 1 : 0;   // 오른발 먼저, 다음은 왼발
                float k = e % BITE_TIME;
                if (i == biter) {
                    if (k < 0.35f) {                  // 그릇으로
                        tx = 50f + side * 6f; ty = 87f; tr = 0f;
                    } else if (k < 0.7f) {            // 한 알 집어 입으로
                        tx = 50f + side * 3f; ty = 57f; tr = side * 10f; kibble = true;
                    } else {                          // 내려놓고 오물오물
                        tx = 50f + side * 13f; ty = 70f; tr = 0f;
                    }
                } else {
                    tx = 50f + side * 13f; ty = 76f; tr = 0f;
                }
            } else if (yarnStart >= 0) {              // 실뭉치가 온 쪽 앞발로 툭툭, 다른 발은 들고 기다린다
                float bx = yarnX();
                if (side * (bx - 50f) > 6f) {
                    tx = bx - side * 3f; ty = 84f; tr = side * 25f; palm = true;
                } else {
                    tx = 50f + side * 15f; ty = 72f; tr = -side * 10f;
                }
            } else if (groomStart >= 0) {             // 그루밍: 오른발을 핥고 그 발로 얼굴을 닦는다
                float e = time - groomStart;
                if (i == 1) {
                    if (e < 0.35f) {
                        tx = 57f; ty = 57f; tr = -25f; palm = true;
                    } else if (e < 1.5f) {
                        tx = 56f; ty = 55.5f + 1.3f * (float) Math.sin(e * 16); tr = -25f; palm = true;
                    } else {
                        float k = (e - 1.5f) / (GROOM_TIME - 1.5f);
                        tx = 58f + 3f * (float) Math.sin(k * Math.PI * 2);
                        ty = 44f - 4f * (float) Math.sin(k * Math.PI);
                        tr = -40f;
                    }
                } else {
                    tx = 37f; ty = 76f; tr = 8f;
                }
            } else if (rollStart >= 0 && time - rollStart < ROLL_TIME) { // 구르는 동안 앞발을 몸에 붙인다
                tx = 50f + side * 13f; ty = 71f; tr = 0f;
            } else if (run > 0.3f) {                  // 우다다: 앞발을 번갈아 휘젓는다
                float swing = (float) Math.sin(time * 13 + (i == 0 ? 0 : Math.PI));
                tx = 50f + side * 19f + swing * 4f; ty = 70f - swing * 3f; tr = swing * 30f;
            } else if (time < startleUntil) {         // 깜짝 놀라 두 손 번쩍
                tx += side * 3f; ty -= 9f; tr = side * 25f; palm = true;
            } else if (i == 1 && time < waveUntil) {  // 오른손 흔들기
                tx = 76f; ty = 47f; tr = (float) Math.sin(time * 18) * 28f; palm = true;
            } else if (time < sulkUntil) {            // 시무룩: 배 앞에 두 손을 모으고 콕콕
                tx = 50f + side * (4.6f + 1.3f * (float) Math.sin(time * 7));
                ty = 76f;
                tr = -side * 15f;
            } else if (happy > 0.4f) {                // 좋으면 꾹꾹이
                tx = 50f + side * 9f;
                ty = 76f + 1.8f * (float) Math.sin(time * 9 + (i == 0 ? 0 : Math.PI));
                tr = 0f;
            }

            pawX[i] = approach(pawX[i], tx, dt, 12f);
            pawY[i] = approach(pawY[i], ty, dt, 12f);
            pawRot[i] = approach(pawRot[i], tr, dt, 12f);
            pawPalm[i] = palm;
            pawKibble[i] = kibble;
        }

        // 먹는 동안 입을 오물오물
        if (eatStart >= 0) {
            float k = (time - eatStart) % BITE_TIME;
            if (k > 0.55f && k < 1.3f) mouth = Math.max(mouth, Math.abs((float) Math.sin((k - 0.55f) * Math.PI * 4)));
        }
    }

    // value 를 target 쪽으로 부드럽게 옮긴다. speed 가 클수록 빨리 따라간다.
    private static float approach(float value, float target, float dt, float speed) {
        return value + (target - value) * Math.min(1f, dt * speed);
    }

    // 실뭉치 자리(냥이 좌표 x). 오른쪽 YARN_EDGE_X 에서 굴러와 두 앞발 사이를 두 번 오간 뒤 다시 그 자리로 굴러 나간다.
    // 뷰 밖은 방의 실뭉치 그림이 맡는다(MainActivity.playYarn).
    private float yarnX() {
        float e = time - yarnStart;
        if (e < 0.45f) return YARN_EDGE_X - (YARN_EDGE_X - 62f) * (e / 0.45f);
        if (e < YARN_TIME - 0.45f) return 50f + 12f * (float) Math.cos((e - 0.45f) * 2 * Math.PI);
        return 62f + (YARN_EDGE_X - 62f) * ((e - (YARN_TIME - 0.45f)) / 0.45f);
    }

    @Override
    public float[] yarnSpot() {
        float size = Math.min(getWidth(), getHeight());
        return new float[]{(getWidth() - size) / 2f + YARN_EDGE_X * size / 100f,
                (getHeight() - size) / 2f + YARN_Y * size / 100f};
    }

    private boolean rolling() {
        return rollStart >= 0 && time - rollStart < ROLL_TIME + 0.4f;
    }

    // 그루밍에서 앞발을 핥는 동안
    private boolean licking() {
        float e = time - groomStart;
        return groomStart >= 0 && e > 0.3f && e < 1.5f;
    }

    // 이 뷰와 그 바깥 뷰들이 옆으로 옮겨진 거리(px). 우다다는 바깥 틀을, 기울기는 이 뷰를 옮긴다.
    private float totalShiftX() {
        float x = getTranslationX();
        for (ViewParent p = getParent(); p instanceof View; p = p.getParent()) x += ((View) p).getTranslationX();
        return x;
    }

    private static int withAlpha(int color, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255)));
        return (a << 24) | (color & 0x00FFFFFF);
    }

    // ---------------- 그리기 ----------------

    private void drawCat(Canvas c) {
        float breath = (float) Math.sin(time * 2 * Math.PI / 3.2); // 3.2초에 한 번 숨쉬기
        float bodyScaleY = 1f + 0.022f * breath - 0.12f * squash;
        float bodyScaleX = 1f - 0.012f * breath + 0.10f * squash;
        float headDy = -(bodyScaleY - 1f) * 26f; // 몸이 부풀면 머리도 따라 올라간다

        c.save();
        moveForPlay(c); // 구르기와 달리기는 냥이 전체를 옮기고 돌린다

        // 몸과 꼬리: 발바닥(y=92)을 기준으로 늘었다 줄었다 한다
        c.save();
        c.scale(bodyScaleX, bodyScaleY, 50f, 92f);
        drawTail(c);
        fillOval(c, 50, 75, 22, 18, FUR);
        strokeOval(c, 50, 75, 22, 18, 1.6f);
        fillOval(c, 50, 79, 11, 10, BELLY);
        if (stage == 2) drawBook(c);
        if (stage == 4) drawSuit(c);
        c.restore();
        drawFeet(c, stage == 4 ? 93 : 92);
        if (yarnStart >= 0) drawYarn(c);

        // 머리: 몸을 따라 오르내리고 목을 축으로 기울어진다. 시무룩하면 조금 숙인다.
        c.save();
        c.translate(0, headDy + sulk * 2.5f);
        c.rotate(tilt, 50f, 62f);
        drawEars(c);
        fillCircle(c, 50, 42, 21, FUR);
        strokeCircle(c, 50, 42, 21, 1.6f);
        line(c, 44, 23, 45, 29, STRIPE, 2f);
        line(c, 50, 21.5f, 50, 28, STRIPE, 2f);
        line(c, 56, 23, 55, 29, STRIPE, 2f);
        drawFace(c);
        if (stage == 1 || stage == 2) drawGlasses(c);
        if (stage == 3 && wearHead.isEmpty()) drawCap(c); // 머리 꾸미기를 입으면 학사모 대신 그걸 쓴다
        drawHeadOutfit(c);
        drawHeadMarks(c);
        c.restore();

        // 목 꾸미기: 턱 바로 아래. 머리를 따라 오르내리고 조금 같이 기운다.
        if (!wearNeck.isEmpty()) {
            c.save();
            c.translate(0, headDy + sulk * 1.5f);
            c.rotate(tilt * 0.4f, 50f, 62f);
            if (wearNeck.equals("bell")) ItemArt.draw(c, "bell", 50, 66, 30, 1.3f);
            else ItemArt.draw(c, wearNeck, 50, 65, 17, 1.2f);
            c.restore();
        }

        if (eatStart >= 0) drawBowl(c);
        drawPaw(c, 0);
        drawPaw(c, 1);
        c.restore();

        drawJoy(c); // 그루밍 뒤 반짝이, 뒹군 뒤 하트
    }

    // 구르기: 몸 가운데를 축으로 한 바퀴 돌며 살짝 뜬다. 달리기: 통통 뛰며 앞으로 기운다.
    private void moveForPlay(Canvas c) {
        if (rollStart >= 0 && time - rollStart < ROLL_TIME) {
            float k = (time - rollStart) / ROLL_TIME;
            float arc = (float) Math.sin(k * Math.PI);
            float ease = (1f - (float) Math.cos(k * Math.PI)) / 2f;
            c.translate(0f, -6f * arc);
            c.rotate(rollDir * 360f * ease, 50f, 57f);
            c.scale(1f - 0.12f * arc, 1f - 0.12f * arc, 50f, 57f); // 돌 때 귀가 뷰 밖으로 잘리지 않게 조금 웅크린다
        }
        if (run > 0.01f) {
            c.translate(0, -Math.abs((float) Math.sin(time * 13)) * 3.5f * run);
            // 오른쪽으로 달리면 뒤집어 그려서 꼬리가 뒤로 가게 한다. 멈추면 바로 앞을 본다(서서히 풀리다 홱 뒤집히지 않게).
            if (running && facing > 0) c.scale(-1f, 1f, 50f, 0f);
            c.rotate(-8f * run, 50f, 92f);             // 앞(그림의 왼쪽)으로 기운다
            drawSpeedLines(c);
        }
    }

    // 달릴 때 뒤쪽(그림의 오른쪽)에 바람 줄과 흙먼지
    private void drawSpeedLines(Canvas c) {
        float flow = (time * 3f) % 1f;
        for (int k = 0; k < 3; k++) {
            float t = (flow + k / 3f) % 1f;
            float x = 78f + t * 12f, y = 58f + k * 10f;
            line(c, x, y, x + 8f, y, withAlpha(LINE, 0.5f * run * (1f - t)), 1.3f);
        }
        for (int k = 0; k < 3; k++) {
            float t = (flow * 2f + k / 3f) % 1f;
            fillCircle(c, 66f + t * 14f, 93f - t * 3f, 1.5f + t * 2.5f, withAlpha(DUST, 0.7f * run * (1f - t)));
        }
    }

    // 굴러간 만큼 돌아가는 실뭉치
    private void drawYarn(Canvas c) {
        float x = yarnX();
        c.save();
        c.rotate(x * 9.5f, x, YARN_Y);
        ItemArt.draw(c, "yarn", x, YARN_Y, 16f, 0.9f);
        c.restore();
    }

    // 머리를 따라 움직이는 표시: 갸우뚱 ?, 깜짝 !, 듣는 동안 귀 옆 소리 물결
    private void drawHeadMarks(Canvas c) {
        float bob = 1.5f * (float) Math.sin(time * 6);
        if (time < puzzleUntil) drawMark(c, "?", puzzleSide > 0 ? 75f : 25f, 17f + bob);
        if (startleStart >= 0 && time - startleStart < 0.9f) drawMark(c, "!", 76f, 16f);
        if (listen > 0.05f) {
            strokePaint.setStrokeWidth(1.3f);
            for (int k = 0; k < 2; k++) {
                float r = 4f + k * 4f + ((time * 1.5f) % 1f) * 2f;
                strokePaint.setColor(withAlpha(LINE, 0.7f * listen * (1f - k * 0.35f)));
                oval.set(70f - r, 21f - r, 70f + r, 21f + r);
                c.drawArc(oval, -45f, 90f, false, strokePaint);
            }
        }
    }

    private void drawMark(Canvas c, String mark, float x, float y) {
        textPaint.setTextSize(17f);
        textPaint.setColorFilter(fillPaint.getColorFilter());
        c.drawText(mark, x, y, textPaint);
    }

    // 그루밍을 마치면 머리 옆에 반짝이, 뒹굴고 나면 하트 두 개가 떠오른다
    private void drawJoy(Canvas c) {
        if (groomStart >= 0 && time - groomStart > 1.4f) {
            float k = (time - groomStart - 1.4f) / (GROOM_TIME - 1.4f);
            float s = 3.5f * (float) Math.sin(k * Math.PI);
            sparkle(c, 27f, 30f, s);
            sparkle(c, 75f, 25f, s * 0.8f);
        }
        if (rollStart >= 0 && time - rollStart > ROLL_TIME * 0.6f) {
            float k = (time - rollStart - ROLL_TIME * 0.6f) / (ROLL_TIME * 0.4f + 1.2f);
            heart(c, 38f, 30f - k * 18f, 3.2f, 1f - k);
            heart(c, 63f, 26f - k * 22f, 2.6f, 1f - k);
        }
    }

    private void sparkle(Canvas c, float x, float y, float s) {
        if (s <= 0.1f) return;
        line(c, x - s, y, x + s, y, GOLD, 1.2f);
        line(c, x, y - s * 1.4f, x, y + s * 1.4f, GOLD, 1.2f);
    }

    private void heart(Canvas c, float x, float y, float s, float alpha) {
        path.reset();
        path.moveTo(x, y + s * 0.9f);
        path.cubicTo(x - s * 1.6f, y - s * 0.2f, x - s * 0.7f, y - s * 1.3f, x, y - s * 0.4f);
        path.cubicTo(x + s * 0.7f, y - s * 1.3f, x + s * 1.6f, y - s * 0.2f, x, y + s * 0.9f);
        path.close();
        fillPath(c, withAlpha(HEART, alpha));
    }

    // 몸에 붙지 않은 동그란 앞발. 손등은 털색 그대로, 발바닥은 크림색에 분홍 젤리 도장.
    private void drawPaw(Canvas c, int i) {
        float x = pawX[i], y = pawY[i];
        c.save();
        c.rotate(pawRot[i], x, y);
        if (pawKibble[i]) {
            fillCircle(c, x, y - 4.8f, 2.3f, KIBBLE);
            strokeCircle(c, x, y - 4.8f, 2.3f, 0.8f);
        }
        if (pawPalm[i]) {
            fillOval(c, x, y, 4.4f, 3.8f, BELLY);
            fillOval(c, x, y + 1f, 1.9f, 1.45f, PINK);   // 큰 젤리
            fillCircle(c, x - 2.2f, y - 1f, 0.8f, PINK);  // 발가락 젤리 넷
            fillCircle(c, x - 0.8f, y - 2.2f, 0.8f, PINK);
            fillCircle(c, x + 0.8f, y - 2.2f, 0.8f, PINK);
            fillCircle(c, x + 2.2f, y - 1f, 0.8f, PINK);
        } else {
            fillOval(c, x, y, 4.4f, 3.8f, FUR);
        }
        strokeOval(c, x, y, 4.4f, 3.8f, 1.4f);
        c.restore();
    }

    // 사료 그릇 (catSVG 의 bowl). 먹기 시작할 때 아래에서 커지며 나타나고 끝날 때 사라진다.
    private void drawBowl(Canvas c) {
        float e = time - eatStart;
        float grow = Math.min(1f, Math.min(e, eatLength - e) / 0.2f);
        c.save();
        c.scale(grow, grow, 50f, 97f);
        float[][] kibbles = {{40, 84.5f}, {45.5f, 83.5f}, {51, 84.5f}, {56.5f, 83.5f}, {61, 85}};
        for (float[] k : kibbles) {
            fillCircle(c, k[0], k[1], 2.6f, KIBBLE);
            strokeCircle(c, k[0], k[1], 2.6f, 0.8f);
        }
        path.reset();
        path.moveTo(33, 86);
        path.lineTo(67, 86);
        path.quadTo(66, 97.5f, 50, 97.5f);
        path.quadTo(34, 97.5f, 33, 86);
        path.close();
        fillPath(c, MINT);
        strokePath(c, LINE, 1.5f);
        c.restore();
    }

    private void drawTail(Canvas c) {
        float sway = (float) Math.sin(tailPhase); // 보통은 2.4초에 한 번 까딱, 달리면 빨라진다
        path.reset();
        path.moveTo(60, 86);
        path.quadTo(76, 92, 80 + sway * 1.5f, 78);
        path.quadTo(83 + sway * 4f, 66, 77 + sway * 6f, 58 - Math.abs(sway) * 1.5f);
        if (puff < 0.05f) {
            strokePath(c, LINE, 9f);
            strokePath(c, FUR, 5.6f);
            return;
        }
        // 놀라서 펑 부푼 꼬리: 꼬리 길을 따라 털 뭉치(동그라미)를 겹쳐 그린다. 테두리를 먼저 다 그리고 털색으로 덮는다.
        measure.setPath(path, false);
        float length = measure.getLength();
        float r = 4.2f + 3f * puff;
        for (int pass = 0; pass < 2; pass++) {
            for (float d = 0; d <= length; d += 3f) {
                measure.getPosTan(d, point, null);
                float rr = r * (0.8f + 0.2f * (float) Math.sin(d * 1.7f)); // 털이 삐죽삐죽
                if (pass == 0) strokeCircle(c, point[0], point[1], rr, 1.6f);
                else fillCircle(c, point[0], point[1], rr, FUR);
            }
        }
    }

    private void drawFeet(Canvas c, float y) {
        float[] xs = {42, 58};
        for (int j = 0; j < 2; j++) {
            // 달리면 두 발이 번갈아 앞뒤로 움직이고 살짝 뜬다
            float step = run > 0.01f ? (float) Math.sin(time * 13 + j * Math.PI) : 0f;
            float x = xs[j] + step * 4f * run, fy = y - Math.max(0f, step) * 2.5f * run;
            fillOval(c, x, fy, 6, 3.5f, BELLY);
            strokeOval(c, x, fy, 6, 3.5f, 1.4f);
        }
    }

    private void drawEars(Canvas c) {
        float twitch = 0f;
        if (twitchStart >= 0) twitch = (float) Math.sin((time - twitchStart) / 0.3f * Math.PI) * 14f;
        // 쓰다듬거나 슬프거나 시무룩하면 귀가 옆으로 눕는다. 듣거나 놀라면 쫑긋 선다.
        float flat = happy * 10f + Math.max(mood >= 2 ? 14f : 0f, sulk * 16f) - listen * 9f - puff * 6f;
        drawEar(c, false, -(twitchLeft ? twitch : 0f) - flat);
        drawEar(c, true, (twitchLeft ? 0f : twitch) + flat);
    }

    // 오른쪽 귀는 왼쪽 귀를 좌우로 뒤집은 모양이다. 귀 밑동 가운데를 축으로 돌린다.
    private void drawEar(Canvas c, boolean right, float angle) {
        c.save();
        c.rotate(angle, right ? 62f : 38f, 29f);
        path.reset();
        path.moveTo(mirror(29, right), 34);
        path.lineTo(mirror(32, right), 11);
        path.lineTo(mirror(47, right), 24);
        path.close();
        fillPath(c, FUR);
        strokePath(c, LINE, 1.6f);
        path.reset();
        path.moveTo(mirror(33, right), 27);
        path.lineTo(mirror(34, right), 17);
        path.lineTo(mirror(41, right), 23);
        path.close();
        fillPath(c, PINK);
        c.restore();
    }

    private static float mirror(float x, boolean right) {
        return right ? 100f - x : x;
    }

    private void drawFace(Canvas c) {
        boolean sad = mood >= 2;           // 오래 굶어서 슬프면 눈물까지 흘린다
        boolean down = sad || sulk > 0.5f; // 시무룩해도 눈썹과 입이 처진다
        float px = lookX * 1.3f, py = lookY * 1.0f;

        if (happy > 0.5f) {
            // 좋아서 눈을 감은 ^^ 모양
            path.reset();
            path.moveTo(39, 44);
            path.quadTo(42, 40, 45, 44);
            path.moveTo(55, 44);
            path.quadTo(58, 40, 61, 44);
            strokePath(c, LINE, 1.6f);
        } else if (down) {
            eye(c, 42 + px * 0.6f, 44 + py * 0.6f, 2.6f, 2.6f * blinkOpen(), 0.8f);
            eye(c, 58 + px * 0.6f, 44 + py * 0.6f, 2.6f, 2.6f * blinkOpen(), 0.8f);
            line(c, 37, 38.5f, 45, 36, LINE, 1.4f);
            line(c, 63, 38.5f, 55, 36, LINE, 1.4f);
            if (sad) {
                path.reset();
                path.moveTo(39, 48);
                path.quadTo(37.3f, 51, 39, 52.3f);
                path.quadTo(40.7f, 51, 39, 48);
                path.close();
                fillPath(c, TEAR);
            }
        } else {
            float wide = 1f + 0.3f * puff; // 놀라면 눈이 동그래진다
            eye(c, 42 + px, 43 + py, 2.6f * wide, 3.4f * wide * blinkOpen(), 0.9f);
            eye(c, 58 + px, 43 + py, 2.6f * wide, 3.4f * wide * blinkOpen(), 0.9f);
        }

        // 볼은 좋아하면 조금 커진다
        float blush = 1f + happy * 0.25f;
        fillOval(c, 35, 50, 3.6f * blush, 2f * blush, PINK);
        fillOval(c, 65, 50, 3.6f * blush, 2f * blush, PINK);

        path.reset();
        path.moveTo(48.5f, 48);
        path.lineTo(51.5f, 48);
        path.lineTo(50, 50);
        path.close();
        fillPath(c, PINK);

        if (licking() && Math.sin((time - groomStart) * 16) > -0.3) {
            // 그루밍: 혀를 날름 내밀어 앞발을 핥는다
            fillOval(c, 51.5f, 55.4f, 1.9f, 2.3f, PINK);
            strokeOval(c, 51.5f, 55.4f, 1.9f, 2.3f, 1.1f);
        } else if (mouth > 0.15f) {
            fillOval(c, 50, 53.6f, 2.2f, 2.4f * mouth, MOUTH);
            strokeOval(c, 50, 53.6f, 2.2f, 2.4f * mouth, 1.2f);
        } else if (down) {
            path.reset();
            path.moveTo(46.5f, 54.5f);
            path.quadTo(50, 51.5f, 53.5f, 54.5f);
            strokePath(c, LINE, 1.3f);
        } else {
            path.reset();
            path.moveTo(46.5f, 52);
            path.quadTo(48.5f, 54, 50, 51.5f);
            path.quadTo(51.5f, 54, 53.5f, 52);
            strokePath(c, LINE, 1.3f);
        }
    }

    private void eye(Canvas c, float x, float y, float rx, float ry, float shine) {
        fillOval(c, x, y, rx, Math.max(0.35f, ry), LINE);
        if (ry > 1.2f) fillCircle(c, x + 0.9f, y - 1.3f * ry / 3.4f, shine, SHINE);
    }

    // 1 은 뜬 눈, 0.1 은 감은 눈. 깜빡이는 0.16초 동안 감았다가 다시 뜬다.
    private float blinkOpen() {
        if (blinkStart < 0) return 1f;
        float k = (time - blinkStart) / 0.16f;
        return 0.1f + 0.9f * Math.abs(1f - 2f * k);
    }

    // 머리 꾸미기. 머리와 같이 기울고 오르내린다(머리를 그리는 변환 안에서 부른다).
    private void drawHeadOutfit(Canvas c) {
        switch (wearHead) {
            case "ribbon":
                c.save();
                c.rotate(18f, 64f, 25f);
                ItemArt.draw(c, "ribbon", 64, 25, 20, 1.3f);
                c.restore();
                break;
            case "strawhat":
                ItemArt.draw(c, "strawhat", 50, 18, 48, 1.4f);
                break;
            case "beanie":
                ItemArt.draw(c, "beanie", 50, 21, 42, 1.4f);
                break;
        }
    }

    private void drawGlasses(Canvas c) {
        strokeCircle(c, 42, 43, 6.2f, 1.8f);
        strokeCircle(c, 58, 43, 6.2f, 1.8f);
        line(c, 48.2f, 43, 51.8f, 43, LINE, 1.8f);
    }

    private void drawCap(Canvas c) {
        oval.set(40, 19, 60, 26);
        fillPaint.setColor(NAVY);
        c.drawRect(oval, fillPaint);
        strokePaint.setColor(LINE);
        strokePaint.setStrokeWidth(1.4f);
        c.drawRect(oval, strokePaint);
        path.reset();
        path.moveTo(28, 19);
        path.lineTo(50, 10);
        path.lineTo(72, 19);
        path.lineTo(50, 28);
        path.close();
        fillPath(c, NAVY);
        strokePath(c, LINE, 1.4f);
        // 술은 고개를 기울여도 아래로 늘어진다
        path.reset();
        path.moveTo(50, 19);
        path.lineTo(68, 21);
        path.lineTo(69 - tilt * 0.15f, 31);
        strokePath(c, GOLD, 1.6f);
        fillCircle(c, 69 - tilt * 0.15f, 32, 1.8f, GOLD);
    }

    private void drawBook(Canvas c) {
        oval.set(37, 70, 63, 87);
        fillPaint.setColor(MINT);
        c.drawRoundRect(oval, 1.5f, 1.5f, fillPaint);
        strokePaint.setColor(LINE);
        strokePaint.setStrokeWidth(1.5f);
        c.drawRoundRect(oval, 1.5f, 1.5f, strokePaint);
        path.reset();
        path.moveTo(50, 70);
        path.lineTo(50, 87);
        for (float y : new float[]{75, 79}) {
            path.moveTo(41, y);
            path.lineTo(47, y);
            path.moveTo(53, y);
            path.lineTo(59, y);
        }
        strokePath(c, LINE, 1.2f);
    }

    private void drawSuit(Canvas c) {
        fillOval(c, 50, 75.5f, 23, 19, NAVY);
        strokeOval(c, 50, 75.5f, 23, 19, 1.6f);
        path.reset();
        path.moveTo(43, 57.5f);
        path.lineTo(57, 57.5f);
        path.lineTo(50, 77);
        path.close();
        fillPath(c, SHIRT);
        path.reset();
        path.moveTo(48.8f, 59);
        path.lineTo(51.2f, 59);
        path.lineTo(52.5f, 70);
        path.lineTo(50, 74);
        path.lineTo(47.5f, 70);
        path.close();
        fillPath(c, TIE);
        fillCircle(c, 50, 81, 1.2f, GOLD);
        fillCircle(c, 50, 86, 1.2f, GOLD);
    }

    // ---------------- 그리기 도우미 ----------------

    private void fillOval(Canvas c, float cx, float cy, float rx, float ry, int color) {
        oval.set(cx - rx, cy - ry, cx + rx, cy + ry);
        fillPaint.setColor(color);
        c.drawOval(oval, fillPaint);
    }

    private void strokeOval(Canvas c, float cx, float cy, float rx, float ry, float width) {
        oval.set(cx - rx, cy - ry, cx + rx, cy + ry);
        strokePaint.setColor(LINE);
        strokePaint.setStrokeWidth(width);
        c.drawOval(oval, strokePaint);
    }

    private void fillCircle(Canvas c, float cx, float cy, float r, int color) {
        fillPaint.setColor(color);
        c.drawCircle(cx, cy, r, fillPaint);
    }

    private void strokeCircle(Canvas c, float cx, float cy, float r, float width) {
        strokePaint.setColor(LINE);
        strokePaint.setStrokeWidth(width);
        c.drawCircle(cx, cy, r, strokePaint);
    }

    private void line(Canvas c, float x1, float y1, float x2, float y2, int color, float width) {
        strokePaint.setColor(color);
        strokePaint.setStrokeWidth(width);
        c.drawLine(x1, y1, x2, y2, strokePaint);
    }

    private void fillPath(Canvas c, int color) {
        fillPaint.setColor(color);
        c.drawPath(path, fillPaint);
    }

    private void strokePath(Canvas c, int color, float width) {
        strokePaint.setColor(color);
        strokePaint.setStrokeWidth(width);
        c.drawPath(path, strokePaint);
    }

    // ---------------- 손가락 ----------------

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        // 화면 좌표를 냥이 좌표(0~100)로 바꾼다
        float size = Math.min(getWidth(), getHeight());
        float x = (e.getX() - (getWidth() - size) / 2f) * 100f / size;
        float y = (e.getY() - (getHeight() - size) / 2f) * 100f / size;

        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // 퀴즈 화면처럼 스크롤 안에 있어도 쓰다듬는 손가락을 스크롤에 뺏기지 않게 한다
                getParent().requestDisallowInterceptTouchEvent(true);
                touching = true;
                petNotified = false;
                petDistance = 0f;
                moveDistance = 0f;
                lastX = x;
                lastY = y;
                lookAt(x, y);
                return true;
            case MotionEvent.ACTION_MOVE:
                float step = (float) Math.hypot(x - lastX, y - lastY);
                moveDistance += step;
                if (onHead(x, y)) petDistance += step;
                if (petDistance > 45f) { // 한 번 스치는 것 말고 몇 번 문질러야 쓰다듬기로 본다
                    happyTarget = 1f;
                    sulkUntil = -1f; // 쓰다듬어 주면 시무룩이 풀린다
                    if (!petNotified && listener != null) listener.onPet();
                    petNotified = true;
                }
                lookAt(x, y);
                lastX = x;
                lastY = y;
                return true;
            case MotionEvent.ACTION_UP:
                if (moveDistance < 6f) {
                    tapped(x, y);
                    performClick();
                }
                release();
                return true;
            case MotionEvent.ACTION_CANCEL:
                release();
                return true;
        }
        return super.onTouchEvent(e);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private void release() {
        touching = false;
        happyTarget = 0f;
        lookTargetX = 0f;
        lookTargetY = 0f;
        nextGlance = time + 1.5f;
    }

    private void tapped(float x, float y) {
        if (onHead(x, y)) {
            // 머리를 톡: 고개를 갸우뚱하고 귀를 움찔
            tiltTarget = random.nextBoolean() ? 12f : -12f;
            tiltUntil = time + 0.7f;
            twitchStart = time;
            twitchLeft = tiltTarget < 0;
            waveUntil = time + 0.9f;
        } else if (onBody(x, y)) {
            // 몸을 톡: 찌그러졌다 튕기고 두 손을 번쩍 들며 "냥" 하고 입을 벌린다
            squashSpeed = 7f;
            mouth = 1f;
            startleUntil = time + 0.35f;
            if (listener != null) listener.onPoke();
        }
    }

    private void lookAt(float x, float y) {
        lookTargetX = Math.max(-1f, Math.min(1f, (x - 50f) / 25f));
        lookTargetY = Math.max(-1f, Math.min(1f, (y - 43f) / 25f));
    }

    private static boolean onHead(float x, float y) {
        return Math.hypot(x - 50f, y - 42f) < 23f;
    }

    private static boolean onBody(float x, float y) {
        float dx = (x - 50f) / 22f, dy = (y - 75f) / 18f;
        return dx * dx + dy * dy <= 1f || (y > 86f && y < 97f && x > 35f && x < 65f);
    }
}
