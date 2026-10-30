package com.nativecat;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;
import android.widget.Toast;

import java.util.Locale;

/**
 * 냥이 목소리. 영어 단어를 원어민 발음으로 읽는다. 담당: 팀원 A
 *
 * 안드로이드 기본 TextToSpeech 를 쓴다. 준비(onInit)는 따로 끝나기 때문에 그 전에 들어온 말은 하나만 기억해 뒀다가 말한다.
 * 말을 시작하고 끝낼 때 Listener 를 불러서 CatView 의 입을 움직이게 한다.
 * 화면이 끝날 때(onDestroy) 꼭 shutdown 을 부른다.
 */
public class CatVoice implements TextToSpeech.OnInitListener {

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

    public CatVoice(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
        tts = new TextToSpeech(context, this);
    }

    @Override
    public void onInit(int status) {
        int result = status == TextToSpeech.SUCCESS ? tts.setLanguage(Locale.US) : TextToSpeech.LANG_NOT_SUPPORTED;
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w("CatVoice", "영어 음성을 쓸 수 없음: status=" + status + ", result=" + result);
            if (!warned) {
                warned = true;
                Toast.makeText(context, "영어 음성이 없어서 냥이가 말을 못 해요. 설정의 텍스트 음성 변환에서 영어 음성을 받아 주세요.",
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        tts.setSpeechRate(0.9f); // 외우기 좋게 조금 천천히
        tts.setPitch(1.2f);      // 냥이라서 조금 높게
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            // 이 세 메서드는 화면 스레드가 아닌 곳에서 불리므로 main 으로 넘긴다.
            @Override
            public void onStart(String utteranceId) {
                main.post(() -> listener.onTalking(true));
            }

            @Override
            public void onDone(String utteranceId) {
                main.post(() -> listener.onTalking(false));
            }

            @Override
            public void onStop(String utteranceId, boolean interrupted) { // 새 말에 끊겼을 때
                main.post(() -> listener.onTalking(false));
            }

            @Override
            public void onError(String utteranceId) {
                main.post(() -> listener.onTalking(false));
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
        if (!ready) {
            pending = text;
            return;
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "cat");
    }

    public void shutdown() {
        tts.stop();
        tts.shutdown();
    }
}
