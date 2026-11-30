package com.nativecat;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * 짧은 효과음. 담당: 팀원 A (C 제안 ①의 도장 소리에서 시작)
 *
 * 앱 전체에서 하나만 만들어(Sfx.get) SoundPool 에 미리 올려 두었다가 바로 튼다.
 * 폰이 무음이나 진동 모드면 내지 않는다(수업 중에 갑자기 소리 나지 않게). 크기는 설정의 "효과음"(GameState.sfxVolume)을 따른다.
 * 한 소리에 파일이 여럿이면 그중 하나를 무작위로 고른다(바로 전에 낸 것은 빼고).
 * 소리 파일(res/raw):
 *  - stamp_pop.wav: 젤리 도장의 "뽕". 받은 파일이 아니라 A의 PC NativeCatVoice/scripts/make_pop.py 로 합성한 것이다.
 *  - sfx_purr, sfx_meow, sfx_startle_1~4: 위키미디어 공용의 고양이 소리(퍼블릭 도메인, CC0)를 잘라 크기를 맞춘 것.
 *  - sfx_correct_1~4, sfx_wrong_1~4, sfx_coin, sfx_evolve_start, sfx_evolve_done_1~2: Kenney 효과음 묶음(CC0).
 *  출처는 설정 맨 아래 크레딧과 README 에 적었다.
 */
final class Sfx {

    // 소리 이름. RAW 의 같은 자리에 그 소리의 파일들이 있다.
    static final int POP = 0, PURR = 1, MEOW = 2, STARTLE = 3, CORRECT = 4, WRONG = 5, COIN = 6,
            EVOLVE_START = 7, EVOLVE_DONE = 8;
    private static final int[][] RAW = {
            {R.raw.stamp_pop},
            {R.raw.sfx_purr},
            {R.raw.sfx_meow},
            {R.raw.sfx_startle_1, R.raw.sfx_startle_2, R.raw.sfx_startle_3, R.raw.sfx_startle_4},
            {R.raw.sfx_correct_1, R.raw.sfx_correct_2, R.raw.sfx_correct_3, R.raw.sfx_correct_4},
            {R.raw.sfx_wrong_1, R.raw.sfx_wrong_2, R.raw.sfx_wrong_3, R.raw.sfx_wrong_4},
            {R.raw.sfx_coin},
            {R.raw.sfx_evolve_start},
            {R.raw.sfx_evolve_done_1, R.raw.sfx_evolve_done_2},
    };
    private static final long PURR_MILLIS = 8700; // 골골 한 번의 길이(sfx_purr). 그동안 또 쓰다듬어도 겹쳐 틀지 않는다
    private static final long FADE_MILLIS = 400;  // 골골을 끝낼 때 줄이는 시간

    @SuppressLint("StaticFieldLeak") // 앱 전체 Context(getApplicationContext)만 쥐어서 화면이 새지 않는다
    private static Sfx instance;

    static synchronized Sfx get(Context context) {
        if (instance == null) instance = new Sfx(context.getApplicationContext());
        return instance;
    }

    private final Context context;
    private final SoundPool pool;
    private final AudioManager audio;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final int[][] ids = new int[RAW.length][];
    private final int[] lastPick = new int[RAW.length];
    private final Set<Integer> loaded = new HashSet<>(); // 다 올린 소리(올리기는 따로 끝난다)
    private int purrStream;     // 지금 골골거리는 소리(없으면 0)
    private long purrUntil;     // 이때까지는 골골이 이어진다
    private float purrVolume;
    private final Runnable purrFade = this::fadePurrStep;
    private final Runnable purrStop = this::stopPurr; // 짧게 쓸 때 걸어 두는 끝내기(새 골골을 틀면 지운다)
    private int purrFadeStep = -1;

    private Sfx(Context context) {
        this.context = context;
        audio = context.getSystemService(AudioManager.class);
        pool = new SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        pool.setOnLoadCompleteListener((p, id, status) -> {
            if (status == 0) {
                synchronized (loaded) {
                    loaded.add(id);
                }
            }
        });
        for (int s = 0; s < RAW.length; s++) {
            ids[s] = new int[RAW[s].length];
            for (int k = 0; k < RAW[s].length; k++) ids[s][k] = pool.load(context, RAW[s][k], 1);
            lastPick[s] = -1;
        }
    }

    /** 도장이 찍힐 때 "뽕" */
    void pop() {
        play(POP);
    }

    void play(int sound) {
        play(sound, 1f, 1f);
    }

    /** level 은 이 소리만 줄이는 비율(0~1), rate 는 빠르기와 음 높이(0.5~2, 1이 그대로). 낸 소리 번호를 돌려준다(못 내면 0). */
    int play(int sound, float level, float rate) {
        float volume = volume(level);
        if (volume <= 0f) return 0;
        int id = pick(sound);
        synchronized (loaded) {
            if (!loaded.contains(id)) return 0;
        }
        return pool.play(id, volume, volume, 1, 0, rate);
    }

    /**
     * 골골거린다. 이미 골골거리는 중이면 새로 틀지 않는다(쓰다듬기를 이어 가도 겹치지 않게).
     * maxMillis 가 0보다 크면 그만큼 뒤에 부드럽게 줄여 끝낸다(밥 먹을 때처럼 짧게 쓸 때).
     */
    void purr(float level, long maxMillis) {
        long now = SystemClock.uptimeMillis();
        if (purrStream != 0 && now < purrUntil && purrFadeStep < 0) return;
        main.removeCallbacks(purrFade);
        main.removeCallbacks(purrStop);
        if (purrStream != 0) pool.stop(purrStream); // 줄이던 골골이 있으면 바로 끝내고 새로 튼다
        purrFadeStep = -1;
        purrVolume = volume(level);
        purrStream = play(PURR, level, 1f);
        if (purrStream == 0) return;
        purrUntil = now + PURR_MILLIS;
        if (maxMillis > 0 && maxMillis < PURR_MILLIS) main.postDelayed(purrStop, maxMillis);
    }

    /** 골골을 부드럽게 줄여 끝낸다(냥이 방을 나갈 때, 짧게 쓸 때). */
    void stopPurr() {
        if (purrStream == 0 || purrFadeStep >= 0) return;
        purrFadeStep = 0;
        main.post(purrFade);
    }

    private void fadePurrStep() {
        int steps = 8;
        if (purrStream == 0) return;
        purrFadeStep++;
        if (purrFadeStep >= steps) {
            pool.stop(purrStream);
            purrStream = 0;
            purrUntil = 0;
            purrFadeStep = -1;
            return;
        }
        float v = purrVolume * (1f - (float) purrFadeStep / steps);
        pool.setVolume(purrStream, v, v);
        main.postDelayed(purrFade, FADE_MILLIS / steps);
    }

    // 설정 크기와 무음 모드를 따른 실제 크기. 0이면 내지 않는다.
    private float volume(float level) {
        if (!soundAllowed(audio)) return 0f;
        return level * SoundLevel.gain(GameState.get(context).sfxVolume);
    }

    // 소리 파일 하나를 고른다. 여럿이면 바로 전에 고른 것은 뺀다.
    private int pick(int sound) {
        int[] options = ids[sound];
        if (options.length == 1) return options[0];
        int last = lastPick[sound];
        int k = last < 0 ? random.nextInt(options.length) : random.nextInt(options.length - 1);
        if (last >= 0 && k >= last) k++;
        lastPick[sound] = k;
        return options[k];
    }

    /** 폰이 무음이나 진동 모드가 아니면 true. 배경 음악도 같은 규칙을 쓴다. */
    static boolean soundAllowed(AudioManager audio) {
        return audio == null || audio.getRingerMode() == AudioManager.RINGER_MODE_NORMAL;
    }
}
