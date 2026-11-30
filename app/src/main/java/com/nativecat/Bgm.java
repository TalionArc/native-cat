package com.nativecat;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.Random;

/**
 * 배경 음악. 담당: 팀원 A
 * 앱 화면이 하나라도 떠 있는 동안 카페 분위기 음악 네 곡을 이어 튼다. 다음 곡은 BgmShuffle 이 고른다(최근 두 곡은 빼고 무작위).
 *  - 크기는 설정의 "배경 음악"(GameState.bgmVolume)을 따른다. 곡마다 원래 크기가 달라서 곡별로 맞춘다(TRACK_GAIN).
 *  - 냥이가 단어를 읽는 동안(CatVoice 가 duck 을 부른다)은 작게 줄이고, 따라 말하기로 듣는 동안(hold)은 멈춘다.
 *  - 폰이 무음이나 진동 모드면 틀지 않는다(효과음과 같은 규칙). 전화나 다른 음악 앱이 소리를 가져가면 멈춘다.
 *  - 앱을 나가면 0.7초 뒤 줄여서 멈추고, 돌아오면 멈춘 자리부터 이어 튼다. 화면을 옮기는 사이에는 끊기지 않는다.
 * 화면이 뜨고 지는 것은 NativeCatApp 이 attach 로 알려 준다. 모든 메서드는 화면 스레드에서 부른다.
 * 곡과 저작자는 설정 맨 아래 크레딧과 README 에 적었다.
 */
final class Bgm {

    private static final int[] TRACKS = {R.raw.bgm_when_i_was_a_boy, R.raw.bgm_colorful_flowers,
            R.raw.bgm_afternoon_nap, R.raw.bgm_still_awake};
    // 곡마다 원래 크기가 -11.9, -10.7, -18.2, -17.7 LUFS 라서 가장 작은 곡에 맞춰 줄인다
    private static final float[] TRACK_GAIN = {0.48f, 0.42f, 1f, 0.94f};
    private static final float DUCK = 0.35f;           // 단어를 읽는 동안 이만큼으로 줄인다(약 -9dB)
    private static final long LEAVE_MILLIS = 700;      // 앱 화면이 모두 사라진 뒤 이만큼 지나면 멈춘다
    private static final long DUCK_MAX_MILLIS = 8000;  // 읽기가 끝났다는 알림을 놓쳐도 이만큼 뒤엔 다시 키운다
    private static final long FADE_STEP_MILLIS = 30;   // 크기를 바꿀 때 이 간격으로 조금씩 옮긴다(0.4초쯤 걸린다)
    private static final AudioAttributes ATTRS = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build();

    @SuppressLint("StaticFieldLeak") // 앱 전체 Context(getApplicationContext)만 쥐어서 화면이 새지 않는다
    private static Bgm instance;

    static synchronized Bgm get(Context context) {
        if (instance == null) instance = new Bgm(context.getApplicationContext());
        return instance;
    }

    private final Context context;
    private final AudioManager audio;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final BgmShuffle shuffle = new BgmShuffle(TRACKS.length, new Random());
    private final AudioFocusRequest focusRequest;
    private MediaPlayer player;
    private int track;
    private int resumed;             // 지금 떠 있는(onResume ~ onPause) 앱 화면 수
    private boolean foreground;      // 앱 화면이 보이는 중
    private boolean held;            // 따라 말하기로 듣는 중(멈춘다)
    private boolean ducked;          // 냥이가 단어를 읽는 중(줄인다)
    private boolean hasFocus;        // 안드로이드에서 소리를 낼 차례(오디오 포커스)를 받았는지
    private boolean focusLost;       // 다른 앱이 음악을 틀었다. 앱을 나갔다 들어올 때까지 멈춘다
    private boolean pausedByOthers;  // 전화처럼 잠깐 소리를 빼앗겼다. 돌려받으면 다시 튼다
    private boolean duckedByOthers;  // 다른 앱이 잠깐 작게 해 달라고 했다
    private float volume, target;    // 지금 크기와 가려는 크기(0~1)
    private boolean fading;
    private int previewPercent = -1; // 설정에서 끄는 동안의 크기(저장 전). -1 이면 저장된 값을 쓴다

    private Bgm(Context context) {
        this.context = context;
        audio = context.getSystemService(AudioManager.class);
        focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(ATTRS)
                .setOnAudioFocusChangeListener(this::onFocusChange, main)
                .build();
    }

    /** 앱이 시작할 때 한 번 부른다. 앱 화면이 뜨고 지는 것과 무음 모드가 바뀌는 것을 지켜본다. */
    void attach(Application app) {
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityResumed(@NonNull Activity activity) {
                resumed++;
                main.removeCallbacks(leave);
                foreground = true;
                update();
            }

            @Override
            public void onActivityPaused(@NonNull Activity activity) {
                resumed = Math.max(0, resumed - 1);
                if (resumed == 0) { // 다른 화면이 곧 뜨면(화면을 옮기는 중이면) 멈추지 않는다
                    main.removeCallbacks(leave);
                    main.postDelayed(leave, LEAVE_MILLIS);
                }
            }

            @Override
            public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle state) {
            }

            @Override
            public void onActivityStarted(@NonNull Activity activity) {
            }

            @Override
            public void onActivityStopped(@NonNull Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle state) {
            }

            @Override
            public void onActivityDestroyed(@NonNull Activity activity) {
            }
        });
        ContextCompat.registerReceiver(context, new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent intent) {
                update(); // 무음이나 진동으로 바꾸면 멈추고, 소리 모드로 돌리면 다시 튼다
            }
        }, new IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    private final Runnable leave = () -> {
        if (resumed > 0) return;
        foreground = false;
        focusLost = false; // 다른 앱에 소리를 빼앗겼어도 다음에 들어오면 다시 튼다
        update();
    };
    private final Runnable unduck = () -> duck(false);

    /** 냥이가 말하는 동안 작게 줄인다(CatVoice). */
    void duck(boolean on) {
        main.removeCallbacks(unduck);
        if (on) main.postDelayed(unduck, DUCK_MAX_MILLIS);
        if (ducked == on) return;
        ducked = on;
        update();
    }

    /** 따라 말하기로 듣는 동안 멈춘다(마이크에 음악이 들어가지 않게). */
    void hold(boolean on) {
        if (held == on) return;
        held = on;
        update();
    }

    /** 설정에서 크기를 끄는 동안 저장하지 않고 바로 들려준다. 놓으면 endPreview. */
    void preview(int percent) {
        previewPercent = SoundLevel.clamp(percent);
        update();
    }

    void endPreview() {
        previewPercent = -1;
        update();
    }

    /** 지금 틀어야 하는지 다시 보고 크기를 맞춘다. */
    void update() {
        boolean want = foreground && !held && !focusLost && !pausedByOthers && level() > 0f
                && Sfx.soundAllowed(audio);
        if (want && !hasFocus) {
            hasFocus = audio == null
                    || audio.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
            want = hasFocus;
        }
        if (want && player == null) open(shuffle.next());
        if (want && player != null && !player.isPlaying()) {
            player.setVolume(volume, volume);
            player.start();
        }
        target = want && player != null
                ? level() * TRACK_GAIN[track] * (ducked || duckedByOthers ? DUCK : 1f) : 0f;
        if (!fading) {
            fading = true;
            main.post(fade);
        }
    }

    // 크기를 가려는 크기 쪽으로 조금씩 옮긴다. 0에 닿으면 멈춘다.
    private final Runnable fade = new Runnable() {
        @Override
        public void run() {
            if (player == null) {
                fading = false;
                return;
            }
            float diff = target - volume;
            volume = Math.abs(diff) < 0.003f ? target : volume + diff * 0.25f;
            player.setVolume(volume, volume);
            if (volume != target) {
                main.postDelayed(this, FADE_STEP_MILLIS);
                return;
            }
            fading = false;
            if (target == 0f) pauseNow();
        }
    };

    private void pauseNow() {
        if (player != null && player.isPlaying()) player.pause();
        if (hasFocus && !pausedByOthers && audio != null) { // 잠깐 빼앗긴 것이면 돌려받으려고 쥐고 있는다
            audio.abandonAudioFocusRequest(focusRequest);
            hasFocus = false;
        }
    }

    private float level() {
        return SoundLevel.gain(previewPercent >= 0 ? previewPercent : GameState.get(context).bgmVolume);
    }

    private void open(int index) {
        release();
        int session = audio != null ? audio.generateAudioSessionId() : 0;
        MediaPlayer mp = MediaPlayer.create(context, TRACKS[index], ATTRS, session);
        if (mp == null) {
            Log.w("Bgm", "배경 음악을 못 열었음: " + index);
            return;
        }
        track = index;
        mp.setOnCompletionListener(done -> {
            if (done != player) return;
            open(shuffle.next()); // 곡이 끝나면 다음 곡(최근 두 곡은 빼고)
            update();
        });
        mp.setOnErrorListener((p, what, extra) -> {
            Log.w("Bgm", "배경 음악 오류: " + what + ", " + extra);
            if (p == player) release();
            return true;
        });
        player = mp;
    }

    private void release() {
        if (player == null) return;
        player.release();
        player = null;
    }

    private void onFocusChange(int change) {
        switch (change) {
            case AudioManager.AUDIOFOCUS_GAIN:
                hasFocus = true;
                pausedByOthers = false;
                duckedByOthers = false;
                break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                pausedByOthers = true;
                break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                duckedByOthers = true;
                break;
            case AudioManager.AUDIOFOCUS_LOSS:
                hasFocus = false;
                focusLost = true;
                pausedByOthers = false;
                duckedByOthers = false;
                break;
            default:
                return;
        }
        update();
    }
}
