package com.nativecat;

import android.Manifest;
import android.animation.ValueAnimator;
import android.app.DatePickerDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.nativecat.growth.HungerNotifier;

import java.time.LocalDate;

/**
 * 설정: 시험 날짜, 냥이 목소리(여자, 남자), 3D 냥이, 배경 움직임, 배고픔 알림, 알아서 먹기, 처음부터 다시. 담당: 팀원 A
 * 고른 값은 GameState 에 저장한다. 배고픔 알림은 켜고 끄는 값만 저장하고,
 * 알림을 보낼지 정하는 일(C-13)과 띄우는 일(C-14)은 C 카드에서 한다.
 * "알림 미리 보기"는 C-14가 만든 알림을 바로 띄워 본다.
 */
public class SettingsActivity extends AppCompatActivity {

    private static final int REQUEST_NOTIFY = 1;

    private GameState state;
    private TextView textExamDate, textMotionInfo;
    private MaterialSwitch switchVoice, switchCat3d, switchMotion, switchAlarm, switchAutoFeed, switchAutoBuy;
    private MaterialButtonToggleGroup groupVoiceSet;
    private View groupAutoBuy;
    private CatVoice preview; // 목소리를 고르면 들려준다(처음 고를 때 만든다)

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
        groupVoiceSet = findViewById(R.id.groupVoiceSet);
        switchCat3d = findViewById(R.id.switchCat3d);
        switchMotion = findViewById(R.id.switchMotion);
        textMotionInfo = findViewById(R.id.textMotionInfo);
        switchAlarm = findViewById(R.id.switchAlarm);
        switchAutoFeed = findViewById(R.id.switchAutoFeed);
        switchAutoBuy = findViewById(R.id.switchAutoBuy);
        groupAutoBuy = findViewById(R.id.groupAutoBuy);

        findViewById(R.id.buttonExam).setOnClickListener(v -> pickExamDate());
        switchVoice.setOnCheckedChangeListener((button, checked) -> {
            state.setVoiceOn(checked);
            showVoiceSet();
        });
        groupVoiceSet.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            String set = checkedId == R.id.buttonVoiceM1 ? CatVoice.SET_M1 : CatVoice.SET_F1;
            if (set.equals(state.voiceSet)) return; // 화면에 맞춰 표시만 바꿀 때는 저장하지도 들려주지도 않는다
            state.setVoiceSet(set);
            if (preview == null) preview = new CatVoice(this, talking -> { });
            preview.speak("apple");
        });
        switchCat3d.setOnCheckedChangeListener((button, checked) -> {
            if (checked == (state.cat3dOn && Cat3DView.usable(this))) return; // 화면에 맞춰 표시만 바꿀 때는 저장하지 않는다
            if (checked) Cat3DView.clearBroken(this); // 전에 그리다 실패한 기록이 있어도 다시 해 본다
            state.setCat3dOn(checked);
        });
        switchMotion.setOnCheckedChangeListener((button, checked) -> state.setBackdropMotionOn(checked));
        switchAlarm.setOnCheckedChangeListener((button, checked) -> state.setAlarmOn(checked));
        switchAutoFeed.setOnCheckedChangeListener((button, checked) -> {
            state.setAutoFeedOn(checked);
            showAutoBuy();
        });
        switchAutoBuy.setOnCheckedChangeListener((button, checked) -> state.setAutoBuyOn(checked));
        findViewById(R.id.buttonAlarmPreview).setOnClickListener(v -> previewAlarm());
        findViewById(R.id.buttonReset).setOnClickListener(v -> confirmReset());
        show();
    }

    // 배고픔 알림을 바로 띄워 본다. 안드로이드 13부터는 처음 한 번 알림 권한을 묻는다.
    private void previewAlarm() {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                   != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFY);
            return;
        }
        HungerNotifier.show(this, CatLook.speechFor(1));
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_NOTIFY) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            HungerNotifier.show(this, CatLook.speechFor(1));
        } else {
            Toast.makeText(this, "알림을 허용해야 냥이가 부를 수 있어요", Toast.LENGTH_SHORT).show();
        }
    }

    private void show() {
        int days = state.daysLeft();
        String dday = days > 0 ? "D-" + days : days == 0 ? "D-day" : "시험 끝";
        textExamDate.setText(state.examDate + " (" + dday + ")");
        switchVoice.setChecked(state.voiceOn);
        groupVoiceSet.check(CatVoice.SET_M1.equals(state.voiceSet) ? R.id.buttonVoiceM1 : R.id.buttonVoiceF1);
        showVoiceSet();
        switchCat3d.setChecked(state.cat3dOn && Cat3DView.usable(this));
        switchMotion.setChecked(state.backdropMotionOn);
        // 폰 설정에서 애니메이션을 껐으면(접근성 "애니메이션 삭제" 등) 켜 두어도 멈춰 있다고 알려 준다
        textMotionInfo.setText(ValueAnimator.areAnimatorsEnabled()
                ? R.string.settings_motion_info : R.string.settings_motion_info_off);
        switchAlarm.setChecked(state.alarmOn);
        switchAutoFeed.setChecked(state.autoFeedOn);
        switchAutoBuy.setChecked(state.autoBuyOn);
        showAutoBuy();
    }

    // 목소리는 냥이 목소리를 켰을 때만 고를 수 있다. 꺼져 있으면 흐리게 둔다.
    private void showVoiceSet() {
        boolean on = state.voiceOn;
        for (int i = 0; i < groupVoiceSet.getChildCount(); i++) groupVoiceSet.getChildAt(i).setEnabled(on);
        groupVoiceSet.setAlpha(on ? 1f : 0.45f);
    }

    @Override
    protected void onDestroy() {
        if (preview != null) preview.shutdown();
        super.onDestroy();
    }

    // 코인으로 사 먹기는 알아서 먹기를 켰을 때만 고를 수 있다. 꺼져 있으면 흐리게 둔다.
    private void showAutoBuy() {
        boolean on = state.autoFeedOn;
        switchAutoBuy.setEnabled(on);
        groupAutoBuy.setAlpha(on ? 1f : 0.45f);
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
                .setMessage("외운 단어, 오답 노트, 도감, 출석 도장, 코인과 물건이 모두 지워져요.")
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
