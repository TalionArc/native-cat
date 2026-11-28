package com.nativecat.growth;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.nativecat.MainActivity;
import com.nativecat.R;

/**
 * [C-14] 배고픔 알림을 휴대폰 알림 창에 띄운다. 담당: 팀원 C
 * growth 폴더에서 이 클래스만 순수 자바가 아니라 안드로이드 코드다.
 * 언제 부를지(1시간마다 확인, 알림 권한 묻기)는 팀원 A가 맡는다.
 * 설정 화면의 "알림 미리 보기" 버튼이 이 메서드를 부른다.
 */
public class HungerNotifier {

    public static final String CHANNEL_ID = "hunger";
    public static final int NOTIFICATION_ID = 1;

    public static void show(Context context, String text) {
        // 안드로이드 13 이상에서 알림 권한이 없으면 종료한다.
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

// 배고픔 알림을 표시할 채널을 등록한다.
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "냥이 배고픔", NotificationManager.IMPORTANCE_DEFAULT);
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);

// 알림을 누르면 MainActivity가 열리도록 설정한다.
        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent open = PendingIntent.getActivity(
                context, 0, intent, PendingIntent.FLAG_IMMUTABLE);

// 아이콘, 제목, 본문, 탭 동작을 설정한다.
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_paw)
                .setContentTitle("원어민 냥이")
                .setContentText(text)
                .setContentIntent(open)
                .setAutoCancel(true);

// 만든 알림을 표시한다.
        manager.notify(NOTIFICATION_ID, builder.build());

    }
}
