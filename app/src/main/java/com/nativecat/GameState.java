package com.nativecat;

import android.content.Context;
import android.content.SharedPreferences;

import com.nativecat.backdrop.Backdrops;
import com.nativecat.growth.AutoFeedHint;
import com.nativecat.growth.Fullness;
import com.nativecat.growth.GrowthRules;
import com.nativecat.growth.HungerRules;
import com.nativecat.growth.ItemSave;
import com.nativecat.growth.NotifyRules;
import com.nativecat.growth.ShopRules;
import com.nativecat.growth.StudyPlan;
import com.nativecat.word.Word;
import com.nativecat.word.WordBook;
import com.nativecat.word.WrongNote;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 앱 전체 상태. 담당: 팀원 A
 * 바뀔 때마다 SharedPreferences(교재 13주 데이터 저장)에 저장하고, 앱을 다시 켜면 불러온다.
 */
public class GameState {

    // 배부름과 코인 (설계.md "임시 수치")
    public static final int CORRECT_FULLNESS = 3;  // 정답 하나
    public static final int FOOD_FULLNESS = 40;    // 사료 하나
    public static final int SNACK_FULLNESS = 10;   // 간식 하나
    public static final int START_FULLNESS = 50;   // 처음 시작(가득 차 있으면 첫 사료를 안 먹어서 반쯤 채워 둔다)
    public static final int START_COINS = BuildConfig.START_COINS; // 20. 개발자 시험용(dev 빌드)만 10000 (app/build.gradle.kts)
    public static final int START_FOOD = 2;
    public static final int TOWER_WORDS_PER_FLOOR = 50; // 캣타워는 외운 단어 50개마다 한 층 높아진다
    public static final int TOWER_MAX_FLOORS = 6;
    public static final int AUTO_FEED_AT = 20;     // 자동 먹기는 이 값 이하에서 먹는다

    // 사료나 간식을 준 결과
    public static final int ATE = 0;             // 먹었다
    public static final int BOUGHT_AND_ATE = 1;  // 봉지가 비어서 코인으로 사서 먹었다
    public static final int FULL = 2;            // 배불러서 안 먹는다(사료는 그대로)
    public static final int NO_COINS = 3;        // 봉지도 비고 코인도 모자란다
    public static final int NONE = 4;            // 줄 것이 없거나 할 일이 없다

    // 상점에서 산 결과
    public static final int BOUGHT = 0;
    public static final int NOT_ENOUGH = 1;      // 코인이 모자란다
    public static final int HAVE_IT = 2;         // 한 번만 사는 물건을 이미 가졌다

    private static GameState instance;

    // 1시간마다 배고픔을 확인하는 HungerWorker 가 다른 스레드에서 같은 상태를 쓴다.
    // 그래서 get 과 상태를 읽고 바꾸는 메서드를 모두 synchronized 로 둔다(한 번에 한 스레드만).
    public static synchronized GameState get(Context context) {
        if (instance == null) {
            instance = new GameState(context.getApplicationContext());
        }
        return instance;
    }

    public final List<Word> words;                       // 단어장 전체
    public final WrongNote wrongNote = new WrongNote();  // 틀린 단어
    public LocalDate examDate = LocalDate.now().plusDays(30);
    public boolean voiceOn = true;     // 냥이 목소리 (설정)
    public String voiceSet = CatVoice.SET_F1; // 냥이 목소리 세트: f1 여자, m1 남자 (설정)
    public boolean alarmOn = true;     // 배고픔 알림 (설정). 기본으로 켜 둔다.
    public boolean autoFeedOn = false; // 자동 먹기 (설정). 기본은 꺼짐.
    public boolean autoBuyOn = false;  // 자동 먹기 때 봉지가 비면 코인으로 사 먹기 (설정). 기본은 꺼짐.
    public boolean cat3dOn = true;     // 냥이 방의 3D 냥이 (설정). 폰이 3D 를 못 그리면 저절로 지금 냥이(2D)로 나온다.
    public boolean backdropMotionOn = true; // 냥이 방 배경 움직임(내리는 눈, 날리는 꽃잎, 반짝이는 별) (설정)
    public int sfxVolume = SoundLevel.SFX_DEFAULT; // 효과음 크기 0~100 (설정)
    public int bgmVolume = SoundLevel.BGM_DEFAULT; // 배경 음악 크기 0~100 (설정). 0이면 틀지 않는다.
    public String wearHead = "";       // 입은 머리 꾸미기 id (없으면 "")
    public String wearNeck = "";       // 입은 목 꾸미기 id
    private String backdrop = Backdrops.DEFAULT; // 냥이 방에 깐 배경 id

    private final SharedPreferences prefs;
    private final Set<String> learned = new HashSet<>(); // 한 번이라도 맞힌 단어(영어)
    private LocalDate today = LocalDate.now();
    private int todayCorrect;       // 오늘 맞힌 횟수 (같은 단어를 또 맞혀도 센다)
    private int learnedBeforeToday; // 오늘이 시작될 때 외운 단어 수. 오늘 목표는 이걸로 정해서 하루 동안 바뀌지 않는다.
    private int bestStage;          // 진화 연출까지 본 가장 높은 단계. 냥이 도감은 여기까지 열린다.
    private int demoBonus;          // 시연용으로 더한 단어 수. 저장하지 않아서 앱을 다시 켜면 사라진다.
    private int demoBestStage;      // 시연 중에 진화 연출을 본 가장 높은 단계. 이것도 저장하지 않는다.
    private boolean discarded;      // "처음부터 다시"로 버린 상태

    private int fullnessSaved = START_FULLNESS;                // 마지막으로 저장한 배부름
    private long fullnessSavedAt = System.currentTimeMillis(); // 그 값을 저장한 시각. 지금 배부름은 지난 시간으로 계산한다(C-6).
    private int coins = START_COINS;
    private final Map<String, Integer> items = new LinkedHashMap<>(); // 가진 물건: 이름 → 개수
    private final List<LocalDate> lowDays = new ArrayList<>(); // 배부름이 AUTO_FEED_AT 이하였던 날
    private LocalDate hintDeclined;  // 자동 먹기 안내에 "나중에"를 누른 날
    private LocalDate lastNotified;  // 배고픔 알림을 마지막으로 보낸 날
    private boolean notifyAsked;     // 알림 권한을 이미 물어봤는지
    private boolean welcomed;        // 처음 켰을 때 안내 말풍선을 보여 줬는지
    private final StampBook stamps = new StampBook(); // 출석 도장판: 퀴즈를 다 푼 날(C 제안 ①)

    private GameState(Context context) {
        words = WordBook.load(context);
        prefs = context.getSharedPreferences("native_cat", Context.MODE_PRIVATE);
        items.put("food", START_FOOD);
        load();
        // 처음 켠 날이나 코인이 생기기 전의 저장이면 시작 값(배부름 50과 그 시각)을 바로 저장해 둔다.
        // 안 그러면 앱을 다시 켤 때마다 배부름이 50에서 새로 시작한다.
        if (!prefs.contains("fullnessAt")) save();
    }

    public synchronized int learnedCount() {
        return learned.size() + demoBonus;
    }

    /** 캣타워 층 수. 안 샀으면 0, 샀으면 1층부터 외운 단어에 따라 TOWER_MAX_FLOORS 층까지 */
    public synchronized int towerFloors() {
        if (count("cattower") == 0) return 0;
        return Math.min(TOWER_MAX_FLOORS, 1 + learnedCount() / TOWER_WORDS_PER_FLOOR);
    }

    public synchronized boolean isLearned(Word word) {
        return learned.contains(word.english);
    }

    /** 외운 단어들 (단어장 순서) */
    public synchronized List<Word> learnedWords() {
        List<Word> result = new ArrayList<>();
        for (Word word : words) {
            if (isLearned(word)) result.add(word);
        }
        return result;
    }

    /** 0~4. 규칙이 범위를 벗어난 값을 줘도 화면이 죽지 않게 잘라 둔다. */
    public synchronized int stage() {
        int stage = GrowthRules.stageFor(learnedCount());
        return Math.max(0, Math.min(GrowthRules.STAGE_START.length - 1, stage));
    }

    /** 화면에 보여 줄 단계. 새 단계는 진화 연출을 본 뒤에 보여 준다. */
    public synchronized int shownStage() {
        return Math.min(stage(), bestStage());
    }

    public synchronized int bestStage() {
        return Math.max(bestStage, demoBestStage);
    }

    /** 진화 연출을 다 보면 부른다. 시연 중에 본 진화는 저장하지 않아서 앱을 다시 켜면 시연 전으로 돌아간다. */
    public synchronized void markEvolved(int stage) {
        if (demoBonus > 0) {
            demoBestStage = Math.max(demoBestStage, stage);
            return;
        }
        bestStage = Math.max(bestStage, stage);
        save();
    }

    /** 시연용: 다음 단계가 시작되는 단어 수까지 외운 것으로 친다(저장하지 않음). */
    public synchronized void demoNextStage() {
        int next = Math.min(stage() + 1, GrowthRules.STAGE_START.length - 1);
        demoBonus += Math.max(0, GrowthRules.STAGE_START[next] - learnedCount());
    }

    public synchronized int wordsToNextStage() {
        return Math.max(0, GrowthRules.wordsToNextStage(learnedCount()));
    }

    /** 0~3. 배부름으로 정한다(C-8). */
    public synchronized int mood() {
        int mood = HungerRules.moodForFullness(fullness(), minutesAtZero());
        return Math.max(0, Math.min(HungerRules.MOOD_NAMES.length - 1, mood));
    }

    // ---------------- 배부름 ----------------

    /** 지금 배부름 0~100. 저장한 값에서 그 뒤로 지난 시간만큼 줄어든다(C-6). */
    public synchronized int fullness() {
        int value = Fullness.current(fullnessSaved, minutesSinceSaved());
        return Math.max(0, Math.min(Fullness.MAX, value));
    }

    private void setFullness(int value) {
        long now = System.currentTimeMillis();
        long period = Fullness.MINUTES_PER_POINT * 60L * 1000;
        long rest = Math.max(0, now - fullnessSavedAt) % period; // 아직 1이 줄지 않은 시간
        fullnessSaved = Math.max(0, Math.min(Fullness.MAX, value));
        // 자주 먹여도 줄어드는 속도가 그대로이게 덜 지난 시간은 이어서 센다. 가득 차면 새로 센다.
        fullnessSavedAt = fullnessSaved >= Fullness.MAX ? now : now - rest;
    }

    private long minutesSinceSaved() {
        return Math.max(0, (System.currentTimeMillis() - fullnessSavedAt) / (60L * 1000));
    }

    // 배부름이 0이 된 뒤로 지난 분. 저장한 값이 다 줄어드는 데 걸린 시간을 뺀다.
    private long minutesAtZero() {
        if (fullness() > 0) return 0;
        return Math.max(0, minutesSinceSaved() - (long) fullnessSaved * Fullness.MINUTES_PER_POINT);
    }

    /** 사료 하나를 준다. 봉지가 비었으면 코인으로 하나 사서 준다. 결과는 ATE, BOUGHT_AND_ATE, FULL, NO_COINS. */
    public synchronized int feed() {
        if (fullness() >= Fullness.MAX) return FULL;
        int result = ATE;
        int price = ShopItem.find("food").price;
        if (count("food") > 0) {
            take("food");
        } else if (ShopRules.canBuy(coins, price)) {
            coins = ShopRules.pay(coins, price);
            result = BOUGHT_AND_ATE;
        } else {
            return NO_COINS;
        }
        setFullness(Fullness.add(fullness(), FOOD_FULLNESS));
        save();
        return result;
    }

    /** 간식 하나를 준다. 결과는 ATE, FULL, NONE(간식이 없음). */
    public synchronized int giveSnack() {
        if (count("snack") == 0) return NONE;
        if (fullness() >= Fullness.MAX) return FULL;
        take("snack");
        setFullness(Fullness.add(fullness(), SNACK_FULLNESS));
        save();
        return ATE;
    }

    /**
     * 자동 먹기가 켜져 있고 배부름이 AUTO_FEED_AT 이하면 사료 하나를 먹는다. 안 먹었으면 NONE.
     * 봉지가 비었으면 "코인으로 사 먹기"(autoBuyOn)를 켰을 때만 코인으로 산다. 1시간 확인 작업이 앱을 꺼 둔 동안에도 부른다.
     */
    public synchronized int autoFeedIfNeeded() {
        if (!autoFeedOn || fullness() > AUTO_FEED_AT) return NONE;
        if (count("food") == 0 && !autoBuyOn) return NONE;
        return feed();
    }

    /** 배부름이 AUTO_FEED_AT 이하면 오늘을 "배고팠던 날"로 적는다. 자동 먹기 안내(C-15)에 쓴다. */
    public synchronized void noteLowDay() {
        if (fullness() > AUTO_FEED_AT) return;
        LocalDate today = LocalDate.now();
        if (lowDays.contains(today)) return;
        lowDays.add(today);
        lowDays.removeIf(day -> day.isBefore(today.minusDays(14))); // 오래된 날은 버린다
        save();
    }

    /** 퀴즈를 다 풀면 출석 도장판의 오늘 칸에 도장을 찍는다(C 제안 ①). 오늘 처음이면 true. */
    public synchronized boolean stampToday() {
        boolean first = stamps.add(LocalDate.now());
        if (first) save();
        return first;
    }

    /** 출석 도장판(그리기용 사본) */
    public synchronized StampBook stamps() {
        return new StampBook(stamps);
    }

    /** 자동 먹기를 알려 줄 때인지 (C-15). 이미 켰으면 묻지 않는다. */
    public synchronized boolean shouldSuggestAutoFeed() {
        return !autoFeedOn && AutoFeedHint.shouldSuggest(new ArrayList<>(lowDays), LocalDate.now(), hintDeclined);
    }

    public synchronized void declineAutoFeedHint() {
        hintDeclined = LocalDate.now();
        save();
    }

    public synchronized void setAutoFeedOn(boolean on) {
        autoFeedOn = on;
        save();
    }

    public synchronized void setAutoBuyOn(boolean on) {
        autoBuyOn = on;
        save();
    }

    // ---------------- 코인과 물건 ----------------

    public synchronized int coins() {
        return coins;
    }

    /** 퀴즈에서 번 코인을 더한다. 코인은 공부로만 번다. */
    public synchronized void addCoins(int amount) {
        if (amount <= 0) return;
        coins += amount;
        save();
    }

    public synchronized int count(String id) {
        Integer n = items.get(id);
        return n == null ? 0 : n;
    }

    private void take(String id) {
        int n = count(id) - 1;
        if (n > 0) items.put(id, n);
        else items.remove(id);
    }

    /** 상점에서 산다(C-10). 결과는 BOUGHT, NOT_ENOUGH, HAVE_IT. 꾸미기는 사자마자 입고, 배경은 사자마자 깐다. */
    public synchronized int buy(ShopItem item) {
        if (owns(item)) return HAVE_IT;
        if (!ShopRules.canBuy(coins, item.price)) return NOT_ENOUGH;
        coins = ShopRules.pay(coins, item.price);
        items.put(item.gives, count(item.gives) + item.amount);
        if (item.isDeco()) putOn(item);
        if (item.kind == ShopItem.BACKDROP) backdrop = item.id;
        save();
        return BOUGHT;
    }

    /** 한 번만 사는 물건을 가졌는지. 기본 배경은 처음부터 가진다. */
    public synchronized boolean owns(ShopItem item) {
        if (item.kind == ShopItem.BACKDROP && item.id.equals(Backdrops.DEFAULT)) return true;
        return item.isKeep() && count(item.gives) > 0;
    }

    /** 냥이 방에 깐 배경 id. 가진 배경이 아니면(저장이 망가졌거나 처음부터 다시) 기본 배경이다. */
    public synchronized String backdrop() {
        ShopItem item = ShopItem.find(backdrop);
        return item != null && item.kind == ShopItem.BACKDROP && owns(item) ? backdrop : Backdrops.DEFAULT;
    }

    /** 가진 배경을 냥이 방에 깐다 */
    public synchronized void useBackdrop(ShopItem item) {
        if (item.kind != ShopItem.BACKDROP || !owns(item)) return;
        backdrop = item.id;
        save();
    }

    public synchronized boolean isWorn(ShopItem item) {
        return item.id.equals(item.kind == ShopItem.HEAD ? wearHead : wearNeck);
    }

    /** 가진 꾸미기를 입히거나 벗긴다. 머리에 하나, 목에 하나까지다. */
    public synchronized void toggleWear(ShopItem item) {
        if (!item.isDeco() || count(item.id) == 0) return;
        if (isWorn(item)) {
            if (item.kind == ShopItem.HEAD) wearHead = "";
            else wearNeck = "";
        } else {
            putOn(item);
        }
        save();
    }

    private void putOn(ShopItem item) {
        if (item.kind == ShopItem.HEAD) wearHead = item.id;
        else wearNeck = item.id;
    }

    // ---------------- 알림 ----------------

    /** 지금 배고픔 알림을 보낼 때인지 (C-13) */
    public synchronized boolean shouldNotify(LocalDateTime now) {
        return NotifyRules.shouldNotify(alarmOn, fullness(), lastNotified, now);
    }

    public synchronized void markNotified(LocalDate day) {
        lastNotified = day;
        save();
    }

    public synchronized boolean notifyAsked() {
        return notifyAsked;
    }

    public synchronized void setNotifyAsked() {
        notifyAsked = true;
        save();
    }

    /** 처음 켠 사람인지. 안내 말풍선을 아직 안 봤고 외운 단어도 없을 때만 그렇다(예전부터 쓰던 사람에게는 띄우지 않는다). */
    public synchronized boolean needsWelcome() {
        return !welcomed && learnedCount() == 0;
    }

    public synchronized void setWelcomed() {
        welcomed = true;
        save();
    }

    public synchronized int daysLeft() {
        return StudyPlan.daysLeft(LocalDate.now(), examDate);
    }

    public synchronized int dailyGoal() {
        rollDay();
        return StudyPlan.dailyGoal(words.size() - learnedBeforeToday, daysLeft());
    }

    /** 오늘 새로 외운 단어 수 */
    public synchronized int learnedToday() {
        rollDay();
        return learned.size() - learnedBeforeToday;
    }

    public synchronized int todayCorrect() {
        rollDay();
        return todayCorrect;
    }

    /** 정답: 외운 단어에 넣고, 오답 노트에서 빼고, 배부름을 조금 채운다. 코인은 퀴즈 화면이 addCoins 로 더한다. */
    public synchronized void markCorrect(Word word) {
        rollDay();
        learned.add(word.english);
        wrongNote.remove(word);
        setFullness(Fullness.add(fullness(), CORRECT_FULLNESS));
        todayCorrect++;
        save();
    }

    /** 오답: 오답 노트에 넣는다. */
    public synchronized void markWrong(Word word) {
        wrongNote.add(word);
        save();
    }

    public synchronized void setExamDate(LocalDate date) {
        examDate = date;
        save();
    }

    public synchronized void setVoiceOn(boolean on) {
        voiceOn = on;
        save();
    }

    /** 냥이 목소리 세트(CatVoice.SET_F1, SET_M1). 모르는 값이면 여자 목소리로 둔다. */
    public synchronized void setVoiceSet(String set) {
        voiceSet = CatVoice.SET_M1.equals(set) ? CatVoice.SET_M1 : CatVoice.SET_F1;
        save();
    }

    public synchronized void setAlarmOn(boolean on) {
        alarmOn = on;
        save();
    }

    public synchronized void setCat3dOn(boolean on) {
        cat3dOn = on;
        save();
    }

    public synchronized void setBackdropMotionOn(boolean on) {
        backdropMotionOn = on;
        save();
    }

    public synchronized void setSfxVolume(int percent) {
        sfxVolume = SoundLevel.clamp(percent);
        save();
    }

    public synchronized void setBgmVolume(int percent) {
        bgmVolume = SoundLevel.clamp(percent);
        save();
    }

    /** 처음부터 다시: 저장한 것을 모두 지운다. 다음 get 부터 새 상태다. */
    public synchronized void reset() {
        discarded = true;
        prefs.edit().clear().apply();
        synchronized (GameState.class) {
            if (instance == this) instance = null;
        }
    }

    // 날짜가 바뀌면 오늘 맞힌 수를 0으로 되돌리고, 오늘 목표의 기준을 다시 잡는다.
    private void rollDay() {
        LocalDate now = LocalDate.now();
        if (!now.equals(today)) {
            today = now;
            todayCorrect = 0;
            learnedBeforeToday = learned.size();
            save();
        }
    }

    // ---------------- 저장과 불러오기 ----------------
    // 단어는 영어 철자로 저장한다. 오답 노트는 순서가 있어서 줄바꿈으로 이어 붙인다.
    // 가진 물건은 ItemSave(C-11, C-12)로 글자 하나로 바꿔 저장한다. 날짜 목록은 쉼표로 잇는다.

    private synchronized void save() {
        if (discarded) return; // 처음부터 다시 한 뒤에는 옛 상태를 저장하지 않는다
        StringBuilder wrong = new StringBuilder();
        for (Word word : wrongNote.all()) {
            if (wrong.length() > 0) wrong.append('\n');
            wrong.append(word.english);
        }
        prefs.edit()
                .putStringSet("learned", new HashSet<>(learned))
                .putString("wrong", wrong.toString())
                .putInt("fullness", fullnessSaved)
                .putLong("fullnessAt", fullnessSavedAt)
                .putInt("coins", coins)
                .putString("items", ItemSave.toText(items))
                .putString("wearHead", wearHead)
                .putString("wearNeck", wearNeck)
                .putString("backdrop", backdrop)
                .putBoolean("autoFeedOn", autoFeedOn)
                .putBoolean("autoBuyOn", autoBuyOn)
                .putString("lowDays", joinDays(lowDays))
                .putString("hintDeclined", hintDeclined == null ? "" : hintDeclined.toString())
                .putString("lastNotified", lastNotified == null ? "" : lastNotified.toString())
                .putBoolean("notifyAsked", notifyAsked)
                .putBoolean("welcomed", welcomed)
                .putString("examDate", examDate.toString())
                .putString("today", today.toString())
                .putInt("todayCorrect", todayCorrect)
                .putInt("learnedBeforeToday", learnedBeforeToday)
                .putInt("bestStage", bestStage)
                .putBoolean("voiceOn", voiceOn)
                .putString("voiceSet", voiceSet)
                .putBoolean("alarmOn", alarmOn)
                .putBoolean("cat3dOn", cat3dOn)
                .putBoolean("backdropMotion", backdropMotionOn)
                .putInt("sfxVolume", sfxVolume)
                .putInt("bgmVolume", bgmVolume)
                .putString("stampDays", stamps.toText())
                .apply();
    }

    private void load() {
        if (!prefs.contains("today")) return; // 처음 켠 날
        learned.addAll(prefs.getStringSet("learned", new HashSet<>()));
        for (String english : prefs.getString("wrong", "").split("\n")) {
            Word word = find(english);
            if (word != null) wrongNote.add(word);
        }
        examDate = LocalDate.parse(prefs.getString("examDate", examDate.toString()));
        today = LocalDate.parse(prefs.getString("today", today.toString()));
        todayCorrect = prefs.getInt("todayCorrect", 0);
        learnedBeforeToday = prefs.getInt("learnedBeforeToday", 0);
        bestStage = prefs.getInt("bestStage", 0);
        voiceOn = prefs.getBoolean("voiceOn", true);
        voiceSet = CatVoice.SET_M1.equals(prefs.getString("voiceSet", "")) ? CatVoice.SET_M1 : CatVoice.SET_F1;
        cat3dOn = prefs.getBoolean("cat3dOn", true);
        backdropMotionOn = prefs.getBoolean("backdropMotion", true);
        sfxVolume = SoundLevel.clamp(prefs.getInt("sfxVolume", SoundLevel.SFX_DEFAULT));
        bgmVolume = SoundLevel.clamp(prefs.getInt("bgmVolume", SoundLevel.BGM_DEFAULT));
        stamps.addAll(StampBook.fromText(prefs.getString("stampDays", "")));
        // 코인이 생기기 전에 저장한 것이면 배부름, 코인, 사료는 처음 값 그대로 둔다.
        // 배고픔 알림도 그때는 "준비 중"이라 늘 꺼진 채 저장됐으니 새 기본값(켜짐)을 쓴다.
        if (!prefs.contains("coins")) return;
        alarmOn = prefs.getBoolean("alarmOn", true);
        fullnessSaved = prefs.getInt("fullness", START_FULLNESS);
        fullnessSavedAt = prefs.getLong("fullnessAt", fullnessSavedAt);
        coins = prefs.getInt("coins", START_COINS);
        items.clear();
        items.putAll(ItemSave.fromText(prefs.getString("items", "")));
        wearHead = prefs.getString("wearHead", "");
        wearNeck = prefs.getString("wearNeck", "");
        backdrop = prefs.getString("backdrop", Backdrops.DEFAULT);
        autoFeedOn = prefs.getBoolean("autoFeedOn", false);
        autoBuyOn = prefs.getBoolean("autoBuyOn", false);
        lowDays.addAll(parseDays(prefs.getString("lowDays", "")));
        List<LocalDate> declined = parseDays(prefs.getString("hintDeclined", ""));
        hintDeclined = declined.isEmpty() ? null : declined.get(0);
        List<LocalDate> notified = parseDays(prefs.getString("lastNotified", ""));
        lastNotified = notified.isEmpty() ? null : notified.get(0);
        notifyAsked = prefs.getBoolean("notifyAsked", false);
        welcomed = prefs.getBoolean("welcomed", false);
    }

    private static String joinDays(List<LocalDate> days) {
        StringBuilder text = new StringBuilder();
        for (LocalDate day : days) {
            if (text.length() > 0) text.append(',');
            text.append(day);
        }
        return text.toString();
    }

    // 망가진 날짜는 건너뛴다(앱이 죽지 않게).
    private static List<LocalDate> parseDays(String text) {
        List<LocalDate> days = new ArrayList<>();
        for (String part : text.split(",")) {
            try {
                if (!part.trim().isEmpty()) days.add(LocalDate.parse(part.trim()));
            } catch (RuntimeException e) {
                // 건너뜀
            }
        }
        return days;
    }

    private Word find(String english) {
        for (Word word : words) {
            if (word.english.equals(english)) return word;
        }
        return null;
    }
}
