package com.nativecat;

import android.app.Application;

/** 앱 전체에서 한 번만 할 일. 지금은 배경 음악(Bgm)이 앱 화면이 뜨고 지는 것을 지켜보게 한다. 담당: 팀원 A */
public class NativeCatApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        Bgm.get(this).attach(this);
    }
}
