package com.nativecat;

import android.Manifest;
import android.animation.ValueAnimator;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;
import com.nativecat.growth.HungerNotifier;

import java.time.LocalDate;

/**
 * 설정: 시험 날짜, 냥이 목소리(여자, 남자), 소리(효과음, 배경 음악 크기), 3D 냥이, 배경 움직임, 배고픔 알림,
 * 알아서 먹기, 처음부터 다시, 맨 아래 크레딧(음악과 효과음 출처). 담당: 팀원 A
 * 고른 값은 GameState 에 저장한다. 배고픔 알림은 켜고 끄는 값만 저장하고,
 * 알림을 보낼지 정하는 일(C-13)과 띄우는 일(C-14)은 C 카드에서 한다.
 * "알림 미리 보기"는 C-14가 만든 알림을 바로 띄워 본다.
 */
public class SettingsActivity extends AppCompatActivity {

    private static final int REQUEST_NOTIFY = 1;        // 알림 미리 보기에서 물었을 때
    private static final int REQUEST_NOTIFY_SWITCH = 2; // 배고픔 알림 스위치를 켜면서 물었을 때

    private GameState state;
    private TextView textExamDate, textMotionInfo;
    private MaterialSwitch switchVoice, switchCat3d, switchMotion, switchAlarm, switchAutoFeed, switchAutoBuy;
    private MaterialButtonToggleGroup groupVoiceSet;
    private View groupAutoBuy;
    private CatVoice preview; // 목소리를 고르면 들려준다(처음 고를 때 만든다)
    private Slider sliderSfx, sliderBgm;
    private boolean draggingSfx, draggingBgm; // 끄는 중에는 저장하지 않고 놓을 때 저장한다

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.settings), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            // 아래 여백은 스크롤 안쪽 내용에 줘서 내비게이션 바 뒤까지 스크롤되고, 끝까지 내리면 마지막 줄이 바 위에 온다
            v.setPadding(bars.left, bars.top, bars.right, 0);
            View content = ((ViewGroup) v).getChildAt(0);
            int pad = Math.round(24 * getResources().getDisplayMetrics().density); // 레이아웃의 24dp
            content.setPadding(pad, pad, pad, pad + bars.bottom);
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
        switchAlarm.setOnCheckedChangeListener((button, checked) -> {
            if (checked == alarmShownOn()) return; // 화면에 맞춰 표시만 바꿀 때는 저장하지 않는다
            state.setAlarmOn(checked);
            if (checked && !notificationsAllowed()) askNotify(REQUEST_NOTIFY_SWITCH); // 알림이 막혀 있으면 허락부터
        });
        switchAutoFeed.setOnCheckedChangeListener((button, checked) -> {
            state.setAutoFeedOn(checked);
            showAutoBuy();
        });
        switchAutoBuy.setOnCheckedChangeListener((button, checked) -> state.setAutoBuyOn(checked));
        findViewById(R.id.buttonAlarmPreview).setOnClickListener(v -> previewAlarm());
        findViewById(R.id.buttonReset).setOnClickListener(v -> confirmReset());
        setUpSound();
        show();
    }

    // 소리 크기. 효과음은 손을 떼면 그 크기로 야옹 소리를 한 번 들려주고, 배경 음악은 끄는 동안 바로 바뀌어 들린다.
    // 손으로 끌 때는 놓을 때 한 번만 저장하고, 키보드나 화면 읽기 기능으로 바꿀 때는 바로 저장한다.
    private void setUpSound() {
        sliderSfx = findViewById(R.id.sliderSfx);
        sliderBgm = findViewById(R.id.sliderBgm);
        sliderSfx.addOnChangeListener((slider, value, fromUser) -> {
            if (fromUser && !draggingSfx) saveSfx(value);
        });
        sliderSfx.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) {
                draggingSfx = true;
            }

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                draggingSfx = false;
                saveSfx(slider.getValue());
            }
        });
        sliderBgm.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser) return;
            if (draggingBgm) Bgm.get(this).preview(Math.round(value));
            else saveBgm(value);
        });
        sliderBgm.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(@NonNull Slider slider) {
                draggingBgm = true;
            }

            @Override
            public void onStopTrackingTouch(@NonNull Slider slider) {
                draggingBgm = false;
                saveBgm(slider.getValue());
            }
        });
    }

    private void saveSfx(float value) {
        state.setSfxVolume(Math.round(value));
        Sfx.get(this).play(Sfx.MEOW); // 고른 크기로 한 번 들려준다
    }

    private void saveBgm(float value) {
        state.setBgmVolume(Math.round(value));
        Bgm.get(this).endPreview();
    }

    // 배고픔 알림을 바로 띄워 본다. 알림이 막혀 있으면 허락부터 받는다.
    private void previewAlarm() {
        if (!notificationsAllowed()) {
            askNotify(REQUEST_NOTIFY);
            return;
        }
        HungerNotifier.show(this, CatLook.speechFor(1));
    }

    // 알림을 보낼 수 있는지(안드로이드 13부터의 알림 권한과, 설정 앱에서 앱 알림을 껐는지 둘 다 본다)
    private boolean notificationsAllowed() {
        return NotificationManagerCompat.from(this).areNotificationsEnabled();
    }

    // 배고픔 알림 스위치는 알림을 실제로 보낼 수 있을 때만 켜진 것으로 보인다
    private boolean alarmShownOn() {
        return state.alarmOn && notificationsAllowed();
    }

    // 권한을 아직 물을 수 있으면 묻고, 권한은 있는데 알림이 꺼져 있으면 바로 설정 앱으로 가는 창을 띄운다.
    // 두 번 거절하면 안드로이드가 권한 창을 더 띄우지 않아 바로 거절로 돌아오고, 그때도 설정 앱 창이 뜬다.
    private void askNotify(int requestCode) {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                   != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, requestCode);
        } else {
            offerNotificationSettings();
        }
    }

    private void offerNotificationSettings() {
        new AlertDialog.Builder(this)
                .setTitle("알림이 꺼져 있어요")
                .setMessage("냥이가 배고플 때 부르려면 휴대폰 설정에서 원어민 냥이 알림을 켜 주세요.")
                .setPositiveButton("설정 열기", (dialog, which) -> startActivity(
                        new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName())))
                .setNegativeButton("나중에", null)
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_NOTIFY && requestCode != REQUEST_NOTIFY_SWITCH) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (requestCode == REQUEST_NOTIFY) HungerNotifier.show(this, CatLook.speechFor(1));
        } else {
            offerNotificationSettings();
        }
        show(); // 스위치를 알림을 보낼 수 있는지에 맞춘다
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (switchAlarm != null) show(); // 설정 앱에서 알림을 켜고 돌아오면 스위치를 다시 맞춘다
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
        switchAlarm.setChecked(alarmShownOn());
        switchAutoFeed.setChecked(state.autoFeedOn);
        switchAutoBuy.setChecked(state.autoBuyOn);
        showAutoBuy();
        sliderSfx.setValue(Math.round(state.sfxVolume / 5f) * 5); // 칸이 5씩이라 그 배수로 맞춘다
        sliderBgm.setValue(Math.round(state.bgmVolume / 5f) * 5);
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
