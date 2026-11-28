package com.nativecat;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;

/**
 * 짧은 효과음. 지금은 젤리 도장의 "뽕" 하나다. 담당: 팀원 A (C 제안 ①)
 *
 * SoundPool 에 미리 올려 두었다가 바로 튼다. 폰이 무음이나 진동 모드면 내지 않는다(수업 중에 갑자기 소리 나지 않게).
 * 소리 파일 res/raw/stamp_pop.wav 는 받은 파일이 아니라 A의 PC NativeCatVoice/scripts/make_pop.py 로 합성한 것이다.
 * 화면이 끝날 때(onDestroy) release 를 부른다.
 */
final class Sfx {

    private final SoundPool pool;
    private final AudioManager audio;
    private final int pop;
    private volatile boolean ready; // 소리를 다 올렸는지(올리기는 따로 끝난다)

    Sfx(Context context) {
        audio = context.getSystemService(AudioManager.class);
        pool = new SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        pool.setOnLoadCompleteListener((p, id, status) -> ready = status == 0);
        pop = pool.load(context, R.raw.stamp_pop, 1);
    }

    /** 도장이 찍힐 때 "뽕" */
    void pop() {
        if (!ready || (audio != null && audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL)) return;
        pool.play(pop, 1f, 1f, 1, 0, 1f);
    }

    void release() {
        pool.release();
    }
}
