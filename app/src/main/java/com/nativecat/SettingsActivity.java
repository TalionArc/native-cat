package com.nativecat;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.time.LocalDate;

/**
 * 설정: 시험 날짜, 냥이 목소리, 배고픔 알림, 처음부터 다시. 담당: 팀원 A
 * 고른 값은 GameState 에 저장한다. 배고픔 알림은 켜고 끄는 값만 저장하고, 알림을 보내는 일은 다음 카드(C)에서 한다.
 */
public class SettingsActivity extends AppCompatActivity {

    private GameState state;
    private TextView textExamDate;
    private MaterialSwitch switchVoice, switchAlarm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.settings), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        state = GameState.get(this);
        textExamDate = findViewById(R.id.textExamDate);
        switchVoice = findViewById(R.id.switchVoice);
        switchAlarm = findViewById(R.id.switchAlarm);

        findViewById(R.id.buttonExam).setOnClickListener(v -> pickExamDate());
        switchVoice.setOnCheckedChangeListener((button, checked) -> state.setVoiceOn(checked));
        switchAlarm.setOnCheckedChangeListener((button, checked) -> state.setAlarmOn(checked));
        findViewById(R.id.buttonReset).setOnClickListener(v -> confirmReset());
        show();
    }

    private void show() {
        int days = state.daysLeft();
        String dday = days > 0 ? "D-" + days : days == 0 ? "D-day" : "시험 끝";
        textExamDate.setText(state.examDate + " (" + dday + ")");
        switchVoice.setChecked(state.voiceOn);
        switchAlarm.setChecked(state.alarmOn);
    }

    private void pickExamDate() {
        LocalDate date = state.examDate;
        new DatePickerDialog(this, (picker, year, month, day) -> {
            state.setExamDate(LocalDate.of(year, month + 1, day)); // DatePicker 의 month 는 0부터 센다.
            show();
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth()).show();
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle("처음부터 다시")
                .setMessage("외운 단어, 오답 노트, 냥이 도감이 모두 지워져요. 처음부터 할까요?")
                .setPositiveButton("지우기", (dialog, which) -> {
                    state.reset();
                    state = GameState.get(this);
                    show();
                    Toast.makeText(this, "아기냥부터 다시 시작해요", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("취소", null)
                .show();
    }
}
