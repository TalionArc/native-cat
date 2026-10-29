package com.nativecat;

import android.content.Context;
import android.content.SharedPreferences;

import com.nativecat.growth.GrowthRules;
import com.nativecat.growth.HungerRules;
import com.nativecat.growth.StudyPlan;
import com.nativecat.word.Word;
import com.nativecat.word.WordBook;
import com.nativecat.word.WrongNote;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 앱 전체 상태. 담당: 팀원 A
 * 바뀔 때마다 SharedPreferences(교재 13주 데이터 저장)에 저장하고, 앱을 다시 켜면 불러온다.
 */
public class GameState {

    private static GameState instance;

    public static GameState get(Context context) {
        if (instance == null) {
            instance = new GameState(context.getApplicationContext());
        }
        return instance;
    }

    public final List<Word> words;                       // 단어장 전체
    public final WrongNote wrongNote = new WrongNote();  // 틀린 단어
    public long lastFedMillis = System.currentTimeMillis();
    public LocalDate examDate = LocalDate.now().plusDays(30);
    public boolean voiceOn = true;   // 냥이 목소리 (설정)
    public boolean alarmOn = false;  // 배고픔 알림 (설정). 켜는 사람만 받는다.

    private final SharedPreferences prefs;
    private final Set<String> learned = new HashSet<>(); // 한 번이라도 맞힌 단어(영어)
    private LocalDate today = LocalDate.now();
    private int todayCorrect;       // 오늘 맞힌 횟수 (같은 단어를 또 맞혀도 센다)
    private int learnedBeforeToday; // 오늘이 시작될 때 외운 단어 수. 오늘 목표는 이걸로 정해서 하루 동안 바뀌지 않는다.
    private int bestStage;          // 진화 연출까지 본 가장 높은 단계. 냥이 도감은 여기까지 열린다.
    private int demoBonus;          // 시연용으로 더한 단어 수. 저장하지 않아서 앱을 다시 켜면 사라진다.
    private int demoBestStage;      // 시연 중에 진화 연출을 본 가장 높은 단계. 이것도 저장하지 않는다.

    private GameState(Context context) {
        words = WordBook.load(context);
        prefs = context.getSharedPreferences("native_cat", Context.MODE_PRIVATE);
        load();
    }

    public int learnedCount() {
        return learned.size() + demoBonus;
    }

    public boolean isLearned(Word word) {
        return learned.contains(word.english);
    }

    /** 외운 단어들 (단어장 순서) */
    public List<Word> learnedWords() {
        List<Word> result = new ArrayList<>();
        for (Word word : words) {
            if (isLearned(word)) result.add(word);
        }
        return result;
    }

    /** 0~4. 규칙이 범위를 벗어난 값을 줘도 화면이 죽지 않게 잘라 둔다. */
    public int stage() {
        int stage = GrowthRules.stageFor(learnedCount());
        return Math.max(0, Math.min(GrowthRules.STAGE_START.length - 1, stage));
    }

    /** 화면에 보여 줄 단계. 새 단계는 진화 연출을 본 뒤에 보여 준다. */
    public int shownStage() {
        return Math.min(stage(), bestStage());
    }

    public int bestStage() {
        return Math.max(bestStage, demoBestStage);
    }

    /** 진화 연출을 다 보면 부른다. 시연 중에 본 진화는 저장하지 않아서 앱을 다시 켜면 시연 전으로 돌아간다. */
    public void markEvolved(int stage) {
        if (demoBonus > 0) {
            demoBestStage = Math.max(demoBestStage, stage);
            return;
        }
        bestStage = Math.max(bestStage, stage);
        save();
    }

    /** 시연용: 다음 단계가 시작되는 단어 수까지 외운 것으로 친다(저장하지 않음). */
    public void demoNextStage() {
        int next = Math.min(stage() + 1, GrowthRules.STAGE_START.length - 1);
        demoBonus += Math.max(0, GrowthRules.STAGE_START[next] - learnedCount());
    }

    public int wordsToNextStage() {
        return Math.max(0, GrowthRules.wordsToNextStage(learnedCount()));
    }

    /** 0~3 */
    public int mood() {
        long hours = (System.currentTimeMillis() - lastFedMillis) / (60L * 60 * 1000);
        int mood = HungerRules.moodFor(hours);
        return Math.max(0, Math.min(HungerRules.MOOD_NAMES.length - 1, mood));
    }

    public int daysLeft() {
        return StudyPlan.daysLeft(LocalDate.now(), examDate);
    }

    public int dailyGoal() {
        rollDay();
        return StudyPlan.dailyGoal(words.size() - learnedBeforeToday, daysLeft());
    }

    /** 오늘 새로 외운 단어 수 */
    public int learnedToday() {
        rollDay();
        return learned.size() - learnedBeforeToday;
    }

    public int todayCorrect() {
        rollDay();
        return todayCorrect;
    }

    /** 정답: 외운 단어에 넣고, 오답 노트에서 빼고, 밥을 먹인다. */
    public void markCorrect(Word word) {
        rollDay();
        learned.add(word.english);
        wrongNote.remove(word);
        lastFedMillis = System.currentTimeMillis();
        todayCorrect++;
        save();
    }

    /** 오답: 오답 노트에 넣는다. */
    public void markWrong(Word word) {
        wrongNote.add(word);
        save();
    }

    public void setExamDate(LocalDate date) {
        examDate = date;
        save();
    }

    public void setVoiceOn(boolean on) {
        voiceOn = on;
        save();
    }

    public void setAlarmOn(boolean on) {
        alarmOn = on;
        save();
    }

    /** 처음부터 다시: 저장한 것을 모두 지운다. 다음 get 부터 새 상태다. */
    public void reset() {
        prefs.edit().clear().apply();
        instance = null;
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

    private void save() {
        StringBuilder wrong = new StringBuilder();
        for (Word word : wrongNote.all()) {
            if (wrong.length() > 0) wrong.append('\n');
            wrong.append(word.english);
        }
        prefs.edit()
                .putStringSet("learned", new HashSet<>(learned))
                .putString("wrong", wrong.toString())
                .putLong("lastFed", lastFedMillis)
                .putString("examDate", examDate.toString())
                .putString("today", today.toString())
                .putInt("todayCorrect", todayCorrect)
                .putInt("learnedBeforeToday", learnedBeforeToday)
                .putInt("bestStage", bestStage)
                .putBoolean("voiceOn", voiceOn)
                .putBoolean("alarmOn", alarmOn)
                .apply();
    }

    private void load() {
        if (!prefs.contains("today")) return; // 처음 켠 날
        learned.addAll(prefs.getStringSet("learned", new HashSet<>()));
        for (String english : prefs.getString("wrong", "").split("\n")) {
            Word word = find(english);
            if (word != null) wrongNote.add(word);
        }
        lastFedMillis = prefs.getLong("lastFed", lastFedMillis);
        examDate = LocalDate.parse(prefs.getString("examDate", examDate.toString()));
        today = LocalDate.parse(prefs.getString("today", today.toString()));
        todayCorrect = prefs.getInt("todayCorrect", 0);
        learnedBeforeToday = prefs.getInt("learnedBeforeToday", 0);
        bestStage = prefs.getInt("bestStage", 0);
        voiceOn = prefs.getBoolean("voiceOn", true);
        alarmOn = prefs.getBoolean("alarmOn", false);
    }

    private Word find(String english) {
        for (Word word : words) {
            if (word.english.equals(english)) return word;
        }
        return null;
    }
}
