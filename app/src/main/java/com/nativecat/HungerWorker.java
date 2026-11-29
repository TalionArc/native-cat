package com.nativecat;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.nativecat.growth.HungerNotifier;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 1시간마다 냥이 배를 확인한다. 담당: 팀원 A
 * 앱을 꺼 둬도 안드로이드가 WorkManager 로 불러 준다.
 * 자동 먹기가 켜져 있으면 알아서 먹고, 알림을 보낼 때면(C-13) 휴대폰 알림을 띄운다(C-14).
 */
public class HungerWorker extends Worker {

    private static final String NAME = "hunger-check";

    public HungerWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    /** 1시간마다 부르게 예약한다. 이미 예약돼 있으면 그대로 둔다. */
    public static void schedule(Context context) {
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(HungerWorker.class, 1, TimeUnit.HOURS).build();
        WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        GameState state = GameState.get(context);
        state.noteLowDay();
        state.autoFeedIfNeeded();
        LocalDateTime now = LocalDateTime.now();
        // 알림이 막혀 있으면(권한 거절, 설정 앱에서 끔) 보내지 못하니 보낸 날로 적지 않는다.
        // 나중에 알림을 켜면 그날 안에 다시 부를 수 있다.
        if (state.shouldNotify(now) && NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            // 기분이 아직 "배부름"이어도 알림은 배고프다는 말로 보낸다
            HungerNotifier.show(context, CatLook.speechFor(Math.max(1, state.mood())));
            state.markNotified(now.toLocalDate());
        }
        return Result.success();
    }
}
