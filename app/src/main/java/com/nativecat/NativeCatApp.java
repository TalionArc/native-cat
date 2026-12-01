package com.nativecat;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * 앱 전체에서 한 번만 할 일. 배경 음악(Bgm)이 앱 화면이 뜨고 지는 것을 지켜보게 하고, 폰이 다크 모드여도 밝은 화면으로 둔다.
 * 담당: 팀원 A
 */
public class NativeCatApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // 화면은 늘 밝은 색이다(themes.xml). 이렇게 정해 두지 않으면 폰이 다크 모드일 때 위쪽 시계와 배터리가
        // 흰색이 되어 크림 바탕에서 안 보인다.
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        Bgm.get(this).attach(this);
    }
}
