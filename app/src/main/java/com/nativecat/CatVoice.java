package com.nativecat;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;
import android.widget.Toast;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 냥이 목소리. 영어 단어를 원어민 발음으로 읽는다. 담당: 팀원 A
 *
 * 미리 만든 발음 파일(assets/voice/세트/단어.ogg)이 있으면 그 파일을 틀고(MediaPlayer), 없으면 안드로이드 기본 TextToSpeech 로 읽는다.
 * 세트는 설정에서 고른다: f1(여자 목소리, 기본)과 m1(남자 목소리). 둘 다 Supertonic 3 로 만든 같은 301개 단어다.
 * TextToSpeech 로 읽는 말(발음 파일이 없는 말)은 세트와 상관없이 폰 기본 영어 목소리다.
 * TextToSpeech 준비(onInit)는 따로 끝나기 때문에 그 전에 들어온 말은 하나만 기억해 뒀다가 말한다.
 * 말을 시작하고 끝낼 때 Listener 를 불러서 CatView 의 입을 움직이게 한다.
 * 화면이 끝날 때(onDestroy) 꼭 shutdown 을 부른다.
 */
public class CatVoice implements TextToSpeech.OnInitListener {

    /** 발음 파일 세트: 여자 목소리(Supertonic 3 F1), 남자 목소리(Supertonic 3 M1) */
    public static final String SET_F1 = "f1", SET_M1 = "m1";

    private static final String VOICE_DIR = "voice"; // assets 안 발음 파일 폴더(세트마다 하위 폴더)
    private static final Map<String, Set<String>> clips = new HashMap<>(); // 세트별로 있는 발음 파일 이름(처음 쓸 때 한 번 읽는다)

    public interface Listener {
        void onTalking(boolean talking); // 말을 시작하면 true, 끝나거나 끊기면 false
    }

    private static boolean warned; // 영어 음성이 없다는 안내는 앱을 켤 때마다 한 번만

    private final Context context;
    private final TextToSpeech tts;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean ready;
    private String pending;
    private MediaPlayer player; // 발음 파일을 트는 중이면 여기 있다

    public CatVoice(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
        tts = new TextToSpeech(context, this);
    }

    // 말을 시작하고 끝낼 때. 말하는 동안 배경 음악을 줄이고(Bgm), 화면에 알려 입을 움직이게 한다.
    private void talking(boolean on) {
        Bgm.get(context).duck(on);
        listener.onTalking(on);
    }

    @Override
    public void onInit(int status) {
        int result = status == TextToSpeech.SUCCESS ? tts.setLanguage(Locale.US) : TextToSpeech.LANG_NOT_SUPPORTED;
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w("CatVoice", "영어 음성을 쓸 수 없음: status=" + status + ", result=" + result);
            if (!warned) {
                warned = true;
                Toast.makeText(context, "영어 음성이 없어요. 기기 설정에서 받아 주세요.",
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        tts.setSpeechRate(0.9f); // 외우기 좋게 조금 천천히
        tts.setPitch(1.2f);      // 냥이라서 조금 높게
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            // 이 메서드들은 화면 스레드가 아닌 곳에서 불리므로 main 으로 넘긴다.
            // 발음 파일을 트는 중이면 그 전에 끊긴 TTS 의 늦은 알림이므로 버린다(파일 쪽이 따로 알린다).
            @Override
            public void onStart(String utteranceId) {
                main.post(() -> {
                    if (player == null) talking(true);
                });
            }

            @Override
            public void onDone(String utteranceId) {
                main.post(() -> {
                    if (player == null) talking(false);
                });
            }

            @Override
            public void onStop(String utteranceId, boolean interrupted) { // 새 말에 끊겼을 때
                main.post(() -> {
                    if (player == null) talking(false);
                });
            }

            @Override
            public void onError(String utteranceId) {
                main.post(() -> {
                    if (player == null) talking(false);
                });
            }
        });
        ready = true;
        if (pending != null) {
            speak(pending);
            pending = null;
        }
    }

    /** 영어 단어나 문장을 읽는다. 읽고 있던 말은 끊는다. 설정에서 목소리를 껐으면 읽지 않는다. */
    public void speak(String text) {
        if (!GameState.get(context).voiceOn) return;
        stopClip();
        String clip = clipFor(text);
        if (clip != null && playClip(clip)) {
            pending = null; // TTS 준비 전에 맡겨 둔 옛 말은 버린다(가장 나중 말만 한다)
            return;
        }
        if (!ready) {
            pending = text;
            return;
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cat");
    }

    public void shutdown() {
        stopClip();
        tts.stop();
        tts.shutdown();
    }

    // "Wow!" 나 "apple" 같은 말을 파일 이름(wow.ogg, apple.ogg)으로 바꿔서, 고른 세트에 그 파일이 있으면 돌려준다.
    private String clipFor(String text) {
        String set = GameState.get(context).voiceSet;
        String key = text.toLowerCase(Locale.US).replaceAll("[^a-z]", "") + ".ogg";
        Set<String> names;
        synchronized (CatVoice.class) {
            names = clips.get(set);
            if (names == null) {
                try {
                    String[] list = context.getAssets().list(VOICE_DIR + "/" + set);
                    names = new HashSet<>(Arrays.asList(list == null ? new String[0] : list));
                } catch (IOException e) {
                    names = new HashSet<>();
                }
                clips.put(set, names);
            }
        }
        return names.contains(key) ? VOICE_DIR + "/" + set + "/" + key : null;
    }

    // 발음 파일을 튼다. 못 틀면 false (그때는 TextToSpeech 로 읽는다).
    private boolean playClip(String path) {
        if (ready) tts.stop(); // TextToSpeech 로 읽던 말은 끊는다
        MediaPlayer mp = new MediaPlayer();
        try (AssetFileDescriptor fd = context.getAssets().openFd(path)) {
            mp.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            mp.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            mp.prepare();
        } catch (IOException | RuntimeException e) {
            Log.w("CatVoice", "발음 파일을 못 틀어서 TTS 로 읽음: " + path, e);
            mp.release();
            return false;
        }
        mp.setOnCompletionListener(done -> {
            if (player == done) {
                player = null;
                talking(false);
            }
            done.release();
        });
        player = mp;
        mp.start();
        talking(true);
        return true;
    }

    // 틀던 발음 파일을 멈춘다. 끊긴 것도 말이 끝난 것으로 알린다(TextToSpeech 의 onStop 과 같게).
    private void stopClip() {
        if (player == null) return;
        MediaPlayer mp = player;
        player = null;
        mp.release();
        talking(false);
    }
}
