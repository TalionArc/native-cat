package com.nativecat;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.nativecat.word.AnswerChecker;
import com.nativecat.word.Question;
import com.nativecat.word.QuizMaker;
import com.nativecat.word.QuizScore;
import com.nativecat.word.Word;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 퀴즈 화면. 뜻 고르기 두 문제 다음 철자 쓰기 한 문제를 되풀이한다.
 * 담당: 팀원 A (문제 만들기와 채점 규칙은 팀원 B의 word 폴더)
 */
public class QuizActivity extends AppCompatActivity {

    // 맞혔을 때 연출 시안 두 가지. true 면 "한 입 먹고 코인이 톡", false 면 "코인만 떠오름"(냥이는 기뻐서 폴짝).
    // 사용자가 시안을 보고 고른다(설계.md "아직 정하지 않은 것").
    private static final boolean BITE_ON_CORRECT = true;

    private static final int REQUEST_NOTIFY = 2;
    // 한 판에 내는 틀린 단어 수의 상한. 틀린 단어가 쌓여도 새 단어가 나오게 한다(나머지는 다음 판에).
    private static final int MAX_WRONG_PER_QUIZ = 5;

    private GameState state;
    private final QuizScore score = new QuizScore(); // 이번 판의 연속 정답(우다다)과 번 코인 (B-7, B-8)
    private CatVoice voice;
    private final Random random = new Random();
    private List<Word> quizWords;
    private final ArrayList<String> reviewWords = new ArrayList<>(); // 이번 판에 오답 노트에서 다시 낸 단어(영어)
    private int index;
    private int correctCount;
    private boolean answered;
    private final ArrayList<Boolean> history = new ArrayList<>(); // 이번 판 답 기록. 화면을 돌린 뒤 QuizScore 를 다시 센다.
    private boolean restoring; // 화면을 돌린 뒤 되살리는 중(단어를 다시 읽지 않는다)
    private boolean stampedNow; // 이번 퀴즈로 출석 도장판의 오늘 칸에 처음 찍었는지
    private Sfx sfx;           // 도장의 "뽕", 정답음, 오답음
    private Question question; // 지금 문제가 뜻 고르기일 때만 쓴다.
    private int picked = -1;   // 뜻 고르기에서 고른 보기 번호(답을 낸 뒤 색을 칠할 때 쓴다). 철자 쓰기면 -1
    private ColorStateList choiceTint, choiceText; // 보기 버튼의 원래 색. 다음 문제에서 되돌린다.

    private ScrollView scrollQuiz;
    private LinearProgressIndicator progressQuiz;
    private TextView textProgress, textPrompt, textHint, textResult;
    private CatActor catView;   // 3D 냥이나 지금 냥이
    private View groupChoices, groupSpelling;
    private final Button[] choiceButtons = new Button[4];
    private EditText editSpelling;
    private Button buttonCheck, buttonNext;
    private View groupDone;
    private StampView stampView;
    private TextView textDone, textCoinPop, textFeed;
    private Button buttonDone, buttonFeed;
    private CatActor doneCat;
    private View doneCatView;   // 같은 냥이를 뷰로 다룰 때(보이기, 흐려지기)
    private View groupQuizCat;     // 냥이와 코인 틀. 우다다 중에는 좌우로 뛰어다닌다(④).
    private ValueAnimator udadaRun;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_quiz);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.quiz), (v, insets) -> {
            // 키보드가 올라오면 그만큼 비켜 준다.
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            // 화면이 줄면 ScrollView 는 입력칸까지만 보여 줘서 그 아래 "확인" 버튼이 가려진다.
            // 철자 쓰기 중이면 화면이 다시 그려진 뒤(post) 맨 아래로 내려서 버튼까지 보이게 한다.
            if (insets.isVisible(WindowInsetsCompat.Type.ime()) && groupSpelling.getVisibility() == View.VISIBLE) {
                scrollQuiz.post(() -> scrollQuiz.smoothScrollTo(0, scrollQuiz.getChildAt(0).getHeight()));
            }
            return insets;
        });

        state = GameState.get(this);
        scrollQuiz = findViewById(R.id.scrollQuiz);
        textProgress = findViewById(R.id.textProgress);
        progressQuiz = findViewById(R.id.progressQuiz);
        textPrompt = findViewById(R.id.textPrompt);
        textHint = findViewById(R.id.textHint);
        textResult = findViewById(R.id.textResult);
        catView = Cat3DView.swapIn(findViewById(R.id.catView), state.cat3dOn, this::recreate);
        groupChoices = findViewById(R.id.groupChoices);
        groupSpelling = findViewById(R.id.groupSpelling);
        editSpelling = findViewById(R.id.editSpelling);
        buttonCheck = findViewById(R.id.buttonCheck);
        buttonNext = findViewById(R.id.buttonNext);
        groupDone = findViewById(R.id.groupDone);
        stampView = findViewById(R.id.stampView);
        sfx = Sfx.get(this);
        stampView.setOnBurst(sfx::pop);
        textDone = findViewById(R.id.textDone);
        buttonDone = findViewById(R.id.buttonDone);
        buttonFeed = findViewById(R.id.buttonFeed);
        textCoinPop = findViewById(R.id.textCoinPop);
        textFeed = findViewById(R.id.textFeed);
        doneCat = Cat3DView.swapIn(findViewById(R.id.doneCat), state.cat3dOn, this::recreate);
        doneCatView = (View) doneCat;
        groupQuizCat = findViewById(R.id.groupQuizCat);
        textCoinPop.setCompoundDrawablesRelativeWithIntrinsicBounds(ItemArt.icon(this, "coin", 16), null, null, null);

        int[] choiceIds = {R.id.choice0, R.id.choice1, R.id.choice2, R.id.choice3};
        for (int i = 0; i < choiceButtons.length; i++) {
            final int choice = i;
            choiceButtons[i] = findViewById(choiceIds[i]);
            choiceButtons[i].setOnClickListener(v -> checkChoice(choice));
        }
        choiceTint = choiceButtons[0].getBackgroundTintList();
        choiceText = choiceButtons[0].getTextColors();
        buttonCheck.setOnClickListener(v -> checkSpelling());
        editSpelling.setOnEditorActionListener((v, actionId, event) -> {
            checkSpelling();
            return true;
        });
        buttonNext.setOnClickListener(v -> {
            index++;
            showQuestion();
        });
        buttonDone.setOnClickListener(v -> finish());
        buttonFeed.setOnClickListener(v -> feedAfterQuiz());
        voice = new CatVoice(this, talking -> catView.setTalking(talking));
        // 뜻 고르기 문제에서는 영어 단어를 누르면 냥이가 다시 읽어 준다
        textPrompt.setOnClickListener(v -> {
            if (question != null && index < quizWords.size()) voice.speak(quizWords.get(index).english);
        });

        if (savedInstanceState == null) {
            quizWords = pickWords();
            showQuestion();
        } else {
            restore(savedInstanceState); // 화면을 돌렸으면 풀던 퀴즈를 이어서 푼다
        }
    }

    // 화면을 돌리면 화면이 새로 만들어진다. 푸는 중인 퀴즈(단어, 몇 번째, 답 기록, 지금 문제의 보기와 결과)를 넘긴다.
    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        ArrayList<String> english = new ArrayList<>();
        for (Word word : quizWords) english.add(word.english);
        out.putStringArrayList("words", english);
        out.putStringArrayList("review", reviewWords);
        out.putInt("index", index);
        out.putInt("correct", correctCount);
        boolean[] answers = new boolean[history.size()];
        for (int i = 0; i < answers.length; i++) answers[i] = history.get(i);
        out.putBooleanArray("history", answers);
        out.putBoolean("answered", answered);
        out.putInt("picked", picked);
        out.putBoolean("stampedNow", stampedNow);
        out.putCharSequence("result", textResult.getText());
        if (question != null) {
            out.putStringArrayList("choices", new ArrayList<>(question.choices));
            out.putInt("answerIndex", question.answerIndex);
        }
    }

    private void restore(Bundle in) {
        Map<String, Word> byEnglish = new HashMap<>();
        for (Word word : state.words) byEnglish.put(word.english, word);
        quizWords = new ArrayList<>();
        ArrayList<String> english = in.getStringArrayList("words");
        if (english != null) {
            for (String e : english) {
                Word word = byEnglish.get(e);
                if (word != null) quizWords.add(word);
            }
        }
        ArrayList<String> review = in.getStringArrayList("review");
        if (review != null) reviewWords.addAll(review);
        index = Math.min(in.getInt("index"), quizWords.size());
        correctCount = in.getInt("correct");
        stampedNow = in.getBoolean("stampedNow");
        boolean[] answers = in.getBooleanArray("history");
        if (answers != null) {
            for (boolean correct : answers) { // 코인과 연속 정답을 같은 순서로 다시 센다(코인은 이미 지갑에 있다)
                history.add(correct);
                score.record(correct);
            }
        }
        restoring = true;
        showQuestion();
        restoring = false;
        if (index >= quizWords.size()) return; // 다 풀었으면 showQuestion 이 결과 화면을 띄웠다
        ArrayList<String> choices = in.getStringArrayList("choices");
        if (question != null && choices != null) { // 보기 순서를 돌리기 전과 같게
            question = new Question(question.word, choices, in.getInt("answerIndex"));
            showChoices();
        }
        picked = in.getInt("picked", -1);
        if (in.getBoolean("answered")) lockAnswer(in.getCharSequence("result"));
        if (score.isUdada()) groupQuizCat.post(this::startUdada); // 우다다 중이었으면 화면이 그려진 뒤 다시 뛴다
    }

    @Override
    protected void onDestroy() {
        if (udadaRun != null) udadaRun.cancel();
        voice.shutdown();
        super.onDestroy();
    }

    // 틀린 단어(오래된 것부터, 한 판에 최대 5개이고 문제 수의 절반까지) → 아직 안 외운 기본 단어
    // → 아직 안 외운 토익 단어 → 외운 단어 → 남은 틀린 단어 순서로 고른다.
    private List<Word> pickWords() {
        int count = Math.max(5, Math.min(state.dailyGoal(), 20));
        List<Word> wrong = state.wrongNote.all();
        int firstWrong = Math.min(wrong.size(), Math.min(MAX_WRONG_PER_QUIZ, (count + 1) / 2));
        List<Word> picked = new ArrayList<>(wrong.subList(0, firstWrong));
        List<Word> laterWrong = new ArrayList<>(wrong.subList(firstWrong, wrong.size())); // 새 단어가 모자랄 때만 쓴다
        List<Word> basic = new ArrayList<>();
        List<Word> toeic = new ArrayList<>();
        List<Word> done = new ArrayList<>();
        for (Word word : state.words) {
            if (wrong.contains(word)) continue;
            if (state.isLearned(word)) done.add(word);
            else if (Word.TOEIC.equals(word.group)) toeic.add(word);
            else basic.add(word);
        }
        Collections.shuffle(basic, random);
        Collections.shuffle(toeic, random);
        Collections.shuffle(done, random);
        picked.addAll(basic);
        picked.addAll(toeic);
        picked.addAll(done);
        picked.addAll(laterWrong);
        List<Word> result = new ArrayList<>(picked.subList(0, Math.min(count, picked.size())));
        reviewWords.clear();
        for (Word word : result) if (wrong.contains(word)) reviewWords.add(word.english);
        Collections.shuffle(result, random);
        return result;
    }

    private void showQuestion() {
        if (index >= quizWords.size()) {
            showSummary();
            return;
        }
        Word word = quizWords.get(index);
        boolean review = reviewWords.contains(word.english);
        answered = false;
        textProgress.setText((index + 1) + " / " + quizWords.size());
        progressQuiz.setMax(quizWords.size());
        progressQuiz.setProgressCompat(index + 1, !restoring);
        catView.setStage(state.shownStage()); // 새 단계는 냥이 방에서 진화 연출을 본 뒤에 보여 준다
        textResult.setText("");
        buttonNext.setVisibility(View.GONE);

        if (index % 3 == 2) { // 세 문제마다 한 번은 철자 쓰기
            question = null;
            textPrompt.setText(word.meaning);
            textHint.setText(withReviewTag(review, spellingHint(word.english)));
            groupChoices.setVisibility(View.GONE);
            groupSpelling.setVisibility(View.VISIBLE);
            editSpelling.setText("");
            editSpelling.setEnabled(true);
            buttonCheck.setEnabled(true);
            editSpelling.requestFocus();
        } else {
            question = QuizMaker.makeMeaningQuestion(state.words, word, random);
            textPrompt.setText(word.english);
            textHint.setText(withReviewTag(review, "뜻을 골라 주세요"));
            groupSpelling.setVisibility(View.GONE);
            groupChoices.setVisibility(View.VISIBLE);
            showChoices();
            // 철자 쓰기 문제는 읽으면 답이 되므로 뜻 고르기 문제만 먼저 읽는다. 화면을 돌려 되살릴 때는 다시 읽지 않는다.
            if (!restoring) voice.speak(word.english);
        }
    }

    // 오답 노트에서 다시 낸 단어면 안내 위에 "지난번에 틀린 단어예요"를 진한 주황으로 붙인다(복습이 언제 일어나는지 보이게).
    private CharSequence withReviewTag(boolean review, CharSequence hint) {
        if (!review) return hint;
        SpannableStringBuilder text = new SpannableStringBuilder("지난번에 틀린 단어예요");
        text.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.peach_dark)), 0, text.length(),
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.setSpan(new StyleSpan(Typeface.BOLD), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text.append('\n').append(hint);
    }

    // 철자 쓰기 힌트. 처음 보는 단어도 풀 수 있게 첫 글자와 글자 수를 보여 준다.
    // memory 면 첫 줄 "m _ _ _ _ _"(크게, 고정폭 글꼴), 둘째 줄 "영어 6글자로 써 주세요".
    private static CharSequence spellingHint(String english) {
        StringBuilder blanks = new StringBuilder();
        int letters = 0;
        for (int i = 0; i < english.length(); i++) {
            char c = english.charAt(i);
            if (Character.isLetter(c)) letters++;
            if (i > 0) blanks.append(' ');
            blanks.append(i == 0 || !Character.isLetter(c) ? c : '_');
        }
        SpannableStringBuilder hint = new SpannableStringBuilder(blanks);
        int end = hint.length();
        hint.setSpan(new RelativeSizeSpan(1.5f), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        hint.setSpan(new StyleSpan(Typeface.BOLD), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        hint.setSpan(new TypefaceSpan("monospace"), 0, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        hint.append("\n영어 ").append(String.valueOf(letters)).append("글자로 써 주세요");
        return hint;
    }

    private void showChoices() {
        for (int i = 0; i < choiceButtons.length; i++) {
            if (i < question.choices.size()) {
                choiceButtons[i].setText(question.choices.get(i));
                choiceButtons[i].setBackgroundTintList(choiceTint); // 앞 문제에서 칠한 색을 되돌린다
                choiceButtons[i].setTextColor(choiceText);
                choiceButtons[i].setEnabled(true);
                choiceButtons[i].setVisibility(View.VISIBLE);
            } else {
                choiceButtons[i].setVisibility(View.GONE);
            }
        }
    }

    private void checkChoice(int choice) {
        if (answered) return;
        picked = choice;
        finishAnswer(choice == question.answerIndex, question.choices.get(question.answerIndex));
    }

    private void checkSpelling() {
        if (answered) return;
        if (editSpelling.getText().toString().trim().isEmpty()) { // 아무것도 안 쓰고 내면 오답으로 치지 않고 칸만 흔든다
            ObjectAnimator.ofFloat(editSpelling, View.TRANSLATION_X, 0f, 18f, -18f, 12f, -12f, 6f, 0f)
                    .setDuration(350).start();
            return;
        }
        picked = -1;
        Word word = quizWords.get(index);
        finishAnswer(AnswerChecker.isCorrectSpelling(editSpelling.getText().toString(), word), word.english);
    }

    private void finishAnswer(boolean correct, String rightAnswer) {
        Word word = quizWords.get(index);
        hideKeyboard();

        // 코인은 QuizScore 가 센다(정답 2, 오답 1, 우다다 중 정답 4). 늘어난 만큼 가진 코인에 더한다.
        int before = score.coins();
        score.record(correct);
        history.add(correct);
        int earned = Math.max(0, score.coins() - before);
        state.addCoins(earned);

        if (correct) {
            state.markCorrect(word);
            correctCount++;
            if (score.isUdada()) {
                startUdada(); // 연속 정답이면 우다다: 먹는 대신 뛰어다닌다. 틀릴 때까지 이어진다.
            } else if (BITE_ON_CORRECT) {
                catView.bite();
            } else {
                catView.cheer();
            }
            lockAnswer(score.isUdada() ? "우다다! 정답이에요!" : "정답이에요! 잘했어요.");
            sfx.play(Sfx.CORRECT, 1f, score.isUdada() ? 1.12f : 1f); // 정답음 네 가지 중 하나, 우다다 중이면 조금 높게
        } else {
            state.markWrong(word);
            stopUdada();
            catView.sulk();
            lockAnswer("아쉬워요! 다음엔 맞힐 수 있어요.\n정답: " + rightAnswer);
            sfx.play(Sfx.WRONG); // 오답음 네 가지 중 하나
        }
        popCoins(earned);
        // 철자 쓰기 문제는 답을 낸 뒤 정답 발음을 들려준다. 정답음, 오답음과 겹치지 않게 조금 뒤에 읽는다.
        if (question == null) {
            textResult.postDelayed(() -> {
                if (!isFinishing() && !isDestroyed()) voice.speak(word.english);
            }, 350);
        }
    }

    // 답을 낸 뒤의 모습: 보기와 입력을 막고 결과와 다음 버튼을 보인다. 화면을 돌려 되살릴 때도 쓴다.
    private void lockAnswer(CharSequence result) {
        answered = true;
        for (Button button : choiceButtons) button.setEnabled(false);
        if (question != null) markChoices();
        editSpelling.setEnabled(false);
        buttonCheck.setEnabled(false);
        boolean correct = !history.isEmpty() && history.get(history.size() - 1); // 방금 낸 답
        textResult.setTextColor(ContextCompat.getColor(this, correct ? R.color.right_text : R.color.wrong_text));
        textResult.setText(result);
        buttonNext.setText(index + 1 < quizWords.size() ? "다음 문제" : "결과 보기");
        buttonNext.setVisibility(View.VISIBLE);
    }

    // 정답 보기는 연두, 고른 오답 보기는 분홍으로 칠하고 나머지는 꺼진 회색 그대로 둔다.
    // 색을 잘 못 가리는 사람도 알아보게 글 앞에 ✓, ✗ 를 붙인다. 꺼진 버튼이라 글자색도 직접 정한다.
    private void markChoices() {
        int ink = ContextCompat.getColor(this, R.color.ink);
        int right = question.answerIndex;
        choiceButtons[right].setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.right_bg)));
        choiceButtons[right].setTextColor(ink);
        choiceButtons[right].setText("✓ " + question.choices.get(right));
        if (picked >= 0 && picked != right && picked < question.choices.size()) {
            choiceButtons[picked].setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.wrong_bg)));
            choiceButtons[picked].setTextColor(ink);
            choiceButtons[picked].setText("✗ " + question.choices.get(picked));
        }
    }

    private void showSummary() {
        if (quizWords.isEmpty()) {
            new AlertDialog.Builder(this)
                    .setTitle("오늘의 퀴즈 끝")
                    .setMessage("풀 단어가 없어요. 단어장을 확인해 주세요.")
                    .setCancelable(false)
                    .setPositiveButton("냥이한테 가기", (dialog, which) -> finish())
                    .show();
            return;
        }
        stopUdada();
        // 다 풀면 냥이 앞발이 젤리 도장을 꾹 찍어 주고, 그다음 결과를 보여 준다.
        // 그날 처음 다 풀었으면 출석 도장판의 오늘 칸에도 찍힌다(화면을 돌려 다시 띄울 때는 찍었던 그대로).
        if (!restoring) stampedNow = state.stampToday();
        String attend = "";
        if (stampedNow) {
            int streak = state.stamps().streak(LocalDate.now());
            attend = streak >= 2 ? "\n출석 도장판에 찍었어요 (" + streak + "일 연속)" : "\n출석 도장판에 찍었어요";
        }
        // 냥이 방 위 칩의 "오늘 N / M단어"와 같은 수를 결과에도 보여 준다(새로 맞힌 단어 수와 오늘 목표).
        int learnedToday = state.learnedToday();
        int goal = state.dailyGoal();
        String goalLine = goal <= 0 ? ""
                : learnedToday >= goal ? "\n오늘 목표 달성! (" + learnedToday + " / " + goal + "단어)"
                : "\n오늘 목표 " + learnedToday + " / " + goal + "단어";
        textDone.setText("젤리 도장 꾹!\n" + quizWords.size() + "문제 중 " + correctCount + "개 맞혔어요\n코인 +"
                + score.coins() + "개" + goalLine + attend);
        groupDone.setVisibility(View.VISIBLE);
        Runnable reveal = () -> {
            textDone.setVisibility(View.VISIBLE);
            buttonFeed.setVisibility(View.VISIBLE);
            buttonDone.setVisibility(View.VISIBLE);
            askNotifyPermission();
        };
        if (restoring) { // 화면을 돌려 다시 띄울 때는 도장을 다시 찍지 않는다("뽕" 소리도 안 낸다)
            stampView.showStamped();
            reveal.run();
        } else {
            stampView.stamp(reveal);
        }
    }

    // 퀴즈 끝 화면에서 바로 사료 하나를 준다. 도장 자리에 냥이가 나와서 먹는다.
    private void feedAfterQuiz() {
        int result = state.feed();
        doneCat.setStage(state.shownStage());
        doneCat.setMood(state.mood());
        doneCat.setOutfit(state.wearHead, state.wearNeck);
        if (doneCatView.getVisibility() != View.VISIBLE) {
            stampView.animate().alpha(0f).setDuration(300).start();
            doneCatView.setAlpha(0f);
            doneCatView.setVisibility(View.VISIBLE);
            doneCatView.animate().alpha(1f).setDuration(300).start();
        }
        if (result == GameState.ATE || result == GameState.BOUGHT_AND_ATE) {
            doneCat.eat();
            if (result == GameState.BOUGHT_AND_ATE) sfx.play(Sfx.COIN);
            else sfx.purr(0.9f, 3000);
            // 먹는 동안(약 2.8초)은 버튼을 잠가서 빨리 두 번 눌러 사료가 두 번 나가지 않게 한다
            buttonFeed.setEnabled(false);
            buttonFeed.postDelayed(() -> buttonFeed.setEnabled(true), 2800);
            String bought = result == GameState.BOUGHT_AND_ATE
                    ? "코인 " + ShopItem.find("food").price + "개로 사서 줬어요. " : "";
            textFeed.setText(bought + "냠냠! 배부름 " + state.fullness());
        } else if (result == GameState.FULL) {
            doneCat.refuse();
            textFeed.setText("배불러서 안 먹는대요");
        } else {
            textFeed.setText("사료도 코인도 모자라요");
        }
    }

    // 우다다(④): 냥이와 코인 틀을 화면 폭 안에서 좌우로 오가게 한다. 냥이는 옮겨지는 쪽을 보고 달린다.
    private void startUdada() {
        if (udadaRun != null) return;
        View row = (View) groupQuizCat.getParent();
        float range = (row.getWidth() - row.getPaddingLeft() - row.getPaddingRight() - groupQuizCat.getWidth()) / 2f;
        if (range <= 0f) return;
        catView.setRunning(true);
        udadaRun = ValueAnimator.ofFloat(0f, (float) (2 * Math.PI));
        udadaRun.setDuration(2600);
        udadaRun.setRepeatCount(ValueAnimator.INFINITE);
        udadaRun.setInterpolator(new LinearInterpolator());
        udadaRun.addUpdateListener(a -> groupQuizCat.setTranslationX(range * (float) Math.sin((float) a.getAnimatedValue())));
        udadaRun.start();
    }

    private void stopUdada() {
        if (udadaRun == null) return;
        udadaRun.cancel();
        udadaRun = null;
        catView.setRunning(false);
        groupQuizCat.animate().translationX(0f).setDuration(350).start(); // 제자리로 돌아온다
    }

    // 받은 코인이 냥이 옆에서 톡 떠올랐다가 사라진다.
    private void popCoins(int amount) {
        if (amount <= 0) return;
        float up = -28 * getResources().getDisplayMetrics().density;
        textCoinPop.setText("+" + amount);
        textCoinPop.animate().cancel();
        textCoinPop.setVisibility(View.VISIBLE);
        textCoinPop.setAlpha(1f);
        textCoinPop.setTranslationY(0f);
        textCoinPop.setScaleX(0.5f);
        textCoinPop.setScaleY(0.5f);
        textCoinPop.animate().translationY(up).scaleX(1f).scaleY(1f)
                .setStartDelay(BITE_ON_CORRECT ? 500 : 0) // 한 입 먹는 시안이면 먹은 뒤에 톡
                .setDuration(450).setInterpolator(new OvershootInterpolator(2.5f))
                .withEndAction(() -> textCoinPop.animate().alpha(0f)
                        .setStartDelay(600).setDuration(300).start())
                .start();
    }

    // 알림 권한은 앱을 처음 켤 때가 아니라 첫 퀴즈를 끝낸 뒤 한 번만 묻는다(안드로이드 13부터).
    private void askNotifyPermission() {
        if (state.notifyAsked()) return;
        state.setNotifyAsked();
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                   != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFY);
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(editSpelling.getWindowToken(), 0);
    }
}
