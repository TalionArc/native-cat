package com.nativecat.growth;

import android.content.Context;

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
        // TODO(C-14): 카드의 예제대로 알림을 띄운다. 지금은 아무 일도 하지 않는다.
    }
}
