package com.nativecat;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nativecat.word.AnswerChecker;
import com.nativecat.word.Question;
import com.nativecat.word.QuizMaker;
import com.nativecat.word.Word;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 퀴즈 화면. 뜻 고르기 두 문제 다음 철자 쓰기 한 문제를 되풀이한다.
 * 담당: 팀원 A (문제 만들기와 채점 규칙은 팀원 B의 word 폴더)
 */
public class QuizActivity extends AppCompatActivity {

    private GameState state;
    private CatVoice voice;
    private final Random random = new Random();
    private List<Word> quizWords;
    private int index;
    private int correctCount;
    private boolean answered;
    private Question question; // 지금 문제가 뜻 고르기일 때만 쓴다.

    private ScrollView scrollQuiz;
    private TextView textProgress, textPrompt, textHint, textResult;
    private CatView catView;
    private View groupChoices, groupSpelling;
    private final Button[] choiceButtons = new Button[4];
    private EditText editSpelling;
    private Button buttonCheck, buttonNext;
    private View groupDone;
    private StampView stampView;
    private TextView textDone;
    private Button buttonDone;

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
        textPrompt = findViewById(R.id.textPrompt);
        textHint = findViewById(R.id.textHint);
        textResult = findViewById(R.id.textResult);
        catView = findViewById(R.id.catView);
        groupChoices = findViewById(R.id.groupChoices);
        groupSpelling = findViewById(R.id.groupSpelling);
        editSpelling = findViewById(R.id.editSpelling);
        buttonCheck = findViewById(R.id.buttonCheck);
        buttonNext = findViewById(R.id.buttonNext);
        groupDone = findViewById(R.id.groupDone);
        stampView = findViewById(R.id.stampView);
        textDone = findViewById(R.id.textDone);
        buttonDone = findViewById(R.id.buttonDone);

        int[] choiceIds = {R.id.choice0, R.id.choice1, R.id.choice2, R.id.choice3};
        for (int i = 0; i < choiceButtons.length; i++) {
            final int picked = i;
            choiceButtons[i] = findViewById(choiceIds[i]);
            choiceButtons[i].setOnClickListener(v -> checkChoice(picked));
        }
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
        voice = new CatVoice(this, talking -> catView.setTalking(talking));
        // 뜻 고르기 문제에서는 영어 단어를 누르면 냥이가 다시 읽어 준다
        textPrompt.setOnClickListener(v -> {
            if (question != null && index < quizWords.size()) voice.speak(quizWords.get(index).english);
        });

        quizWords = pickWords();
        showQuestion();
    }

    @Override
    protected void onDestroy() {
        voice.shutdown();
        super.onDestroy();
    }

    // 틀린 단어를 먼저, 그다음 아직 안 외운 단어, 마지막으로 외운 단어 순서로 고른다.
    private List<Word> pickWords() {
        int count = Math.max(5, Math.min(state.dailyGoal(), 20));
        List<Word> picked = new ArrayList<>(state.wrongNote.all());
        List<Word> fresh = new ArrayList<>();
        List<Word> done = new ArrayList<>();
        for (Word word : state.words) {
            if (picked.contains(word)) continue;
            if (state.isLearned(word)) done.add(word);
            else fresh.add(word);
        }
        Collections.shuffle(fresh, random);
        Collections.shuffle(done, random);
        picked.addAll(fresh);
        picked.addAll(done);
        List<Word> result = new ArrayList<>(picked.subList(0, Math.min(count, picked.size())));
        Collections.shuffle(result, random);
        return result;
    }

    private void showQuestion() {
        if (index >= quizWords.size()) {
            showSummary();
            return;
        }
        Word word = quizWords.get(index);
        answered = false;
        textProgress.setText((index + 1) + " / " + quizWords.size());
        catView.setStage(state.shownStage()); // 새 단계는 냥이 방에서 진화 연출을 본 뒤에 보여 준다
        textResult.setText("");
        buttonNext.setVisibility(View.GONE);

        if (index % 3 == 2) { // 세 문제마다 한 번은 철자 쓰기
            question = null;
            textPrompt.setText(word.meaning);
            textHint.setText("영어로 써 보세요");
            groupChoices.setVisibility(View.GONE);
            groupSpelling.setVisibility(View.VISIBLE);
            editSpelling.setText("");
            editSpelling.setEnabled(true);
            buttonCheck.setEnabled(true);
            editSpelling.requestFocus();
        } else {
            question = QuizMaker.makeMeaningQuestion(state.words, word, random);
            textPrompt.setText(word.english);
            textHint.setText("뜻을 골라 보세요 · 단어를 누르면 다시 읽어 줘요");
            groupSpelling.setVisibility(View.GONE);
            groupChoices.setVisibility(View.VISIBLE);
            for (int i = 0; i < choiceButtons.length; i++) {
                if (i < question.choices.size()) {
                    choiceButtons[i].setText(question.choices.get(i));
                    choiceButtons[i].setEnabled(true);
                    choiceButtons[i].setVisibility(View.VISIBLE);
                } else {
                    choiceButtons[i].setVisibility(View.GONE);
                }
            }
            voice.speak(word.english); // 철자 쓰기 문제는 읽으면 답이 되므로 뜻 고르기 문제만 먼저 읽는다
        }
    }

    private void checkChoice(int picked) {
        if (answered) return;
        finishAnswer(picked == question.answerIndex, question.choices.get(question.answerIndex));
    }

    private void checkSpelling() {
        if (answered) return;
        Word word = quizWords.get(index);
        finishAnswer(AnswerChecker.isCorrectSpelling(editSpelling.getText().toString(), word), word.english);
    }

    private void finishAnswer(boolean correct, String rightAnswer) {
        answered = true;
        Word word = quizWords.get(index);
        for (Button button : choiceButtons) button.setEnabled(false);
        editSpelling.setEnabled(false);
        buttonCheck.setEnabled(false);
        hideKeyboard();

        if (correct) {
            state.markCorrect(word);
            correctCount++;
            catView.eat();
            textResult.setText("정답! 냠냠, 냥이가 밥을 먹었어요");
        } else {
            state.markWrong(word);
            catView.sulk();
            textResult.setText("아쉬워요. 정답은 " + rightAnswer + "\n오답 노트에 넣어 둘게요");
        }
        if (question == null) voice.speak(word.english); // 철자 쓰기 문제는 답을 낸 뒤 정답 발음을 들려준다
        buttonNext.setText(index + 1 < quizWords.size() ? "다음 문제" : "결과 보기");
        buttonNext.setVisibility(View.VISIBLE);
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
        // 다 풀면 냥이 앞발이 젤리 도장을 꾹 찍어 주고, 그다음 결과를 보여 준다.
        textDone.setText("젤리 도장 꾹!\n" + quizWords.size() + "문제 중 " + correctCount + "개 맞혔어요");
        groupDone.setVisibility(View.VISIBLE);
        stampView.stamp(() -> {
            textDone.setVisibility(View.VISIBLE);
            buttonDone.setVisibility(View.VISIBLE);
        });
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        imm.hideSoftInputFromWindow(editSpelling.getWindowToken(), 0);
    }
}
