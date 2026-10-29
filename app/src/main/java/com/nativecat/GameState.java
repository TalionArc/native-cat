package com.nativecat;

import android.content.Context;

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
 * 지금은 메모리에만 있어서 앱을 끄면 처음으로 돌아간다. 저장은 나중 카드에서 붙인다.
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

    private final Set<String> learned = new HashSet<>(); // 한 번이라도 맞힌 단어(영어)
    private LocalDate today = LocalDate.now();
    private int todayCorrect;       // 오늘 맞힌 횟수 (같은 단어를 또 맞혀도 센다)
    private int learnedBeforeToday; // 오늘이 시작될 때 외운 단어 수. 오늘 목표는 이걸로 정해서 하루 동안 바뀌지 않는다.

    private GameState(Context context) {
        words = WordBook.load(context);
    }

    public int learnedCount() {
        return learned.size();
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
        return learnedCount() - learnedBeforeToday;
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
    }

    /** 오답: 오답 노트에 넣는다. */
    public void markWrong(Word word) {
        wrongNote.add(word);
    }

    // 날짜가 바뀌면 오늘 맞힌 수를 0으로 되돌리고, 오늘 목표의 기준을 다시 잡는다.
    private void rollDay() {
        LocalDate now = LocalDate.now();
        if (!now.equals(today)) {
            today = now;
            todayCorrect = 0;
            learnedBeforeToday = learnedCount();
        }
    }
}
