# HANDOFF

## 목표
- "원어민 냥이"(Java 안드로이드 영단어 육성 앱)를 11/30까지 완성하고 12/1(화) 최종발표를 한다. 범위와 수치는 `docs/설계.md`에 있다.
- 이 파일은 팀원 A(화면, 캐릭터, 전체 연결) 작업을 이어받기 위한 것이다. 작업 규칙과 카드 표는 `docs/팀작업.md`, B, C 카드는 `docs/cards/`에 있다.

## 완료
- main(PR #12~#24): 냥이 방, 퀴즈, 상점, 배부름, 놀이, 발음 파일, 가로 화면, 캣타워, 3D 냥이와 도감, 냥이 방 배경 여섯 개와 움직임, 진화 연출.
- B, C 카드: B-6, B-7은 PR #25, C-6~C-15는 PR #26. 출석 도장판, "뽕" 소리, 목소리 고르기(여자 F1, 남자 M1)는 PR #27. 11-30 새벽 B-8, B-9, B-14(단어 300개)는 PR #38 `5a76dda`, B-10~B-13(오답 노트, 단어장 거르기, 단어장 화면)은 PR #41 `f51b36a`. 카드는 모두 main에 있다.
- 냥이 말투(PR #29 `7d4b9b9`, PR #30, 가출 말은 PR #46): 기분 좋을 때와 무난할 때, 가출은 냥체, 배고픔과 삐짐(알림 포함)은 냥 없이. 자세한 규칙은 `docs/설계.md` 기분 표 아래와 `CatLook` 주석.
- 11-29 밤 완성도 검토(소넷 7관점 + 반박, 지적 78건 중 77건 남음): 보고서는 `C:\Users\MICO\Desktop\CodexProject\native_cat_final_20261126\완성도검토_20261129`(덱 git 밖, 커밋 안 함). A 몫 1~9를 차례로 고쳐 main에 합쳤다.
  - 1번 정답 표시 #31, 2번 철자 힌트 #32, 3번 창 글자색 #33, 4번 노는 법과 첫 말풍선 #34, 5번 결과 목표 줄 #35, 6번 코인 부족 띠 #36, 7번 틀린 단어 5개 #37, 8번 알림 막힘 #39, 9번 작은 마감 #40
- 가출 기분(PR #46, 11-30 사용자 결정): 대사를 "퀴즈 풀어서 달래 주면 짐 풀겠다냥…"으로 바꾸고, 냥이 옆에 짐 보따리 그림을 놓았다(`ItemArt`의 bundle, `MainActivity.showBundle`). 먹거나 퀴즈를 맞히면 작아지며 사라진다.
- README를 앱 소개로 새로 쓰고(캡처 12장 `docs/images/`), 팀 규칙은 `docs/팀작업.md`로 옮기고, `docs/설계.md`의 낡은 줄을 맞췄다(PR #42 `392b216`).
- 1인 커밋(합치기 제외): A 137건, B 21건, C 16건으로 모두 10건을 넘겼다.
- 시연용 작업 폴더 `C:\Users\MICO\AndroidStudioProjects\NativeCat-demo`(브랜치 없음): B 카드가 다 들어와서 main `392b216`과 같다(대체본 커밋은 이제 쓰지 않는다). bc-temp와 NativeCat-tmpC는 옛 대체본이니 지우지 않고 둔다(푸시하지 않음).
- 발표 자료(덱 git `C:\Users\MICO\Desktop\CodexProject\native_cat_final_20261126`, `e735b88`): 11-30 새벽에 대본(`발표내용.md`)과 슬라이드(`build.py`)의 낡은 글을 고치고 화면 캡처 24장을 새 빌드로 다시 찍었다. 11-30 낮에 시연 영상을 앱이 낸 소리로 다시 찍어 덱 16번에 넣었다(`video\native_cat_demo_20261130.mp4`, 3분 6초). 덱은 `원어민냥이_최종발표_초안.pptx`(23MB), 다시 만들기는 `build.py` → `video\add_video.ps1` → 렌더링(`render\`).

## 남은 일
1. 사용자 결정(아래 "결정 대기")을 받아 처리한다.
2. 발표 자료 마무리
   - 영상 소리는 앱이 낸 소리 그대로다. 진화의 "Wow!"만 녹화기가 조각 둘을 놓쳐 같은 파일로 바꿔 넣었다. 퀴즈 4~7번(39초)은 잘라 냈다.
   - 영상의 따라 말하기(2:28)는 남자 목소리 발음 파일을 마이크 입력으로 넣어 찍은 성공 장면이다(슬라이드와 대본에 적었다). 사람이 말하는 장면을 폰으로 찍게 되면 이 장면만 바꾼다.
   - 14번의 알림 캡처(`images/c_notify.png`)는 에뮬레이터에서 새로 찍었다. 실기기 증거로 쓰려면 폰에서 다시 찍는다.
   - 발표자, 이름, 커밋 수, 소감, 사용자가 채울 자리는 그대로 ○○○.
3. 실기기 확인(아직 안 봄): 3D 냥이(그려지는지, 끊김, 안 되면 2D로), 따라 말하기(음성 인식), 발음 파일 소리, 알림이 뜨는지, 도장 "뽕" 소리, 효과음과 배경 음악. 시연 전 점검표는 `발표내용.md` 끝에 있다.
   - 발음 파일 음질("앱에서 음질이 박살난다"): 11-30 낮에 에뮬레이터 탓으로 확인했다. 앱이 낸 소리를 원본 파일과 표본 단위로 대조하니, 에뮬레이터가 PC 소리 장치(dsound)로 내보낼 때만 0.7ms 빈 조각이 초당 6~10번 끼고, 파일로 내보내게(`QEMU_AUDIO_DRV=wav`) 켜면 원본과 같았다. 파일(24kHz)과 앱은 멀쩡하다. 11-30 사용자 결정으로 24kHz 파일을 그대로 쓴다.
4. 공개 전 정리: 사용자가 앱과 자료를 눈으로 다 확인한 뒤 "마지막 커밋"이라고 말하면(11-30) `HANDOFF.md`(개인 PC 경로, 작업 기록)와 `docs/교신/`을 어떻게 할지 정해 그 커밋에서 한다. 먼저 하지 않는다.
5. 1인 커밋 스크린샷, 저장소 공개 전환은 사용자가 한다(Contributors에 셋이 다 보이는 것은 사용자가 확인했다).

### 결정 대기
- 정답 연출 시안(`QuizActivity.BITE_ON_CORRECT`, 지금 한 입 먹기).
- 저장소 공개 전환 시점과 `docs/교신/`, `HANDOFF.md` 처리(사용자가 "마지막 커밋"이라고 할 때).
- B 대체본(`bc-temp`)을 쓸지 더는 정할 것이 없다(B 카드가 모두 들어왔다). 단어 뜻은 사전과 대조하지 않았다.

## 검증
- 11-30 01:40 KST main `392b216`: 단위 테스트 138개 모두 통과, `assembleDebug` 성공, GitHub Actions build 통과. 시연용 = main(차이 0).
- 1~9번을 에뮬레이터에서 하나씩 확인한 내용은 앞 판 HANDOFF(git `e8c469c`)에 있다.
- 11-30 13:10 KST PR #46(`748d472`): 단위 테스트 138개 통과, assembleDebug, lab 컴파일, lintDebug 성공. 에뮬레이터에서 세로와 가로, 3D와 2D, 배경 여섯 가지, 물건이 있는 방을 봤고, 사료를 먹이거나 퀴즈 한 문제를 맞히면 보따리가 사라지는 것을 녹화로 봤다. 삐짐에서는 보따리가 없다.
- 같은 때 시계를 옮겨 HungerWorker를 실제로 돌렸다: 14:14에 가출 알림이 뜨고 누르면 냥이 방, 다음 날 08:10에 다시 뜨고, 같은 날 두 번째와 밤 23:30에는 안 보낸다. 저장값과 시계는 되돌렸다.
- B 화면(단어장 300개, 토익 거르기, 오답 노트)은 합치기 전 시험 빌드에서 에뮬레이터로 봤다.
- 그 전 검증(배경, 움직임, 3D, 캣타워, 냥체, 도장판 등)은 앞 판 HANDOFF(git `f5e9be2`)에 자세히 있다.
- 미검증: 실기기 전부(발음 파일의 실제 소리 포함).

## 주의
- Java만 쓴다. `word/`, `growth/`, 단어 파일, B 화면 둘은 B, C 몫이다. A의 대체본은 `bc-temp`에만 두고 main과 b-word, c-growth에 올리지 않는다. 1인 커밋(합치기 제외)은 11-30 새벽 기준 A 137건, B 21건, C 16건으로 모두 10건을 넘겼다.
- main은 PR 필수, `build` 통과, merge commit만이다. 11-28 저녁부터 사용자 "이제 막바지니까 바로바로 main에 합쳐주셈"에 따라 작업 단위마다 a-ui를 푸시하고 PR로 바로 합친다(묻지 않는다). B, C가 올린 커밋이 있으면 그 전에 먼저 PR로 합친다.
- GitHub 자동 합치기는 꺼져 있어 CI 통과를 보고 직접 합친다. 앱의 PR 상태 표시는 CI가 끝난 뒤에도 한동안 "대기"로 남을 수 있다(11-28).
- 냥이 대사는 `CatLook` 주석의 말투 규칙(반말, 기분 좋을 때와 무난할 때와 가출은 냥체, 배고픔과 삐짐은 냥 없이)을 따르고, 앱 안내 글은 해요체다. C 파일 `growth/AutoFeedHint.java` 주석의 "괜찮아요"는 C 몫이라 그대로 뒀다(단추는 "나중에").
- 3D 냥이
  - 테두리는 뒷면 부풀리기라 삼각형 감는 방향이 틀리면 테두리가 도형을 덮는다. 두 셰이더에 같은 이름의 uniform을 두지 않는다(정밀도가 달라 링크 실패).
  - 그림자는 미리 곱한 알파로 반투명하게 섞는다(TextureView가 투명 배경이라).
  - `onSurfaceTextureDestroyed`는 false를 돌려주고 GL 스레드가 정리 뒤 `SurfaceTexture`를 놓는다. UI 스레드에서 GL 스레드를 기다리게 바꾸지 말 것.
  - 화면 쪽은 냥이 동작을 `CatActor`로, 옮기기와 `postDelayed`는 `View`로 부른다.
- 에뮬레이터 요령
  - 우다다 중과 진화 빛살이 도는 동안에는 uiautomator dump가 실패한다. 3D 화면에서도 몇 초씩 걸릴 때가 있어, 녹화 스크립트는 퀴즈 말고는 미리 잰 좌표로 누른다.
  - 녹화에 터치 점이 보이려면 `adb emu event mouse x y 0 1`(떼기는 끝이 0)로 누른다. `input tap`은 점이 안 보이고, `sendevent`는 SELinux가 막는다.
  - 마우스 이벤트는 부하가 걸리면 가끔 빠진다. `adb shell getevent -l /dev/input/event2`로 눌림과 떼기를 세어 빠지면 다시 보낸다(record.py의 `Touches`).
  - 녹화 webm은 소리 패킷에 빈틈이 있다. `aresample=async=1`로 메우면 발음 가운데가 끊기고 그냥 풀면 소리가 앞당겨진다. 덱 git `video\retime_audio.py`로 소리 덩어리를 첫 패킷 시각에 놓는다.
  - 소리를 깨끗이 녹화하려면 `QEMU_AUDIO_DRV=wav`로 켠다(방법과 마이크 파일 넣기는 덱 git `video\record.py`, `mic_feed.py` 머리말). 이 방식으로 켠 채 gRPC `injectAudio`를 부르면 에뮬레이터가 꺼진다.
  - 에뮬레이터가 죽은 다음에는 오류 보고 동의 창에서 멈추니 `-crash-report-mode never`를 붙여 켠다.
  - 퀴즈 화면은 밖으로 안 열려 냥이 방 버튼으로 들어간다. lab 동작 모음은 `adb shell am start -n com.nativecat.lab/com.nativecat.lab.Cat3DActionsActivity`
  - 배부름 시험: debug 빌드는 `run-as com.nativecat`로 `shared_prefs/native_cat.xml`의 `fullness`, `fullnessAt`을 바꾼 뒤 앱을 다시 켠다.
  - 1시간 확인 작업 시험: `cmd alarm set-timezone Asia/Seoul`, `cmd alarm set-time <ms>`로 시계를 옮기고(그 전에 `auto_time 0`) `cmd jobscheduler run -f -n androidx.work.systemjobscheduler com.nativecat <번호>`(번호는 dumpsys jobscheduler, 돌 때마다 바뀐다). 끝나면 시계를 되돌리고 앱 폴더 `no_backup`의 `androidx.work.workdb` 세 파일을 지워 예약을 새로 건다.
  - 가로 시험은 앱이 앞에 뜬 뒤 `settings put system user_rotation 1`(끝나면 0). 가상 센서가 세로값이라 냥이가 굴러간다. `adb emu sensor set acceleration 9.81:0:0`이면 가로에서 기울기가 0이다(끝나면 `0:9.81:0`).
  - 확인 도구(`drive.py`, `cropsheet.py`, `solvequiz.py`)는 세션 scratchpad에 있어 지워질 수 있다.
- 출석 도장판과 소리
  - `Sfx`는 `QuizActivity`에서만 만들고 `onDestroy`에서 놓는다. 소리를 바꾸려면 A의 PC `NativeCatVoice\scripts\make_pop.py`를 고쳐 다시 만들고 `res/raw/stamp_pop.wav`에 넣는다.
  - 도장판은 날짜를 `LocalDate.now()`(폰 시간대)로 센다. 에뮬레이터는 UTC라 한국 시각과 날짜가 다를 수 있다.
  - 발음 파일 단어가 바뀌면 `voice/f1`, `voice/m1` 두 폴더에 다 넣는다(한쪽만 있으면 그 세트에서만 TTS로 읽는다).
- 배경 그림(`backdrop/`)
  - 배경 클래스는 상태를 두지 않는다(냥이 방 그림과 상점 작은 그림이 다른 스레드에서 동시에 그릴 수 있다). Paint, Path 는 draw 안 지역 변수, 무작위는 고정 씨앗.
  - 배경에 냥이 그림자를 그려 넣지 않는다. 3D 냥이가 자기 그림자를 그리고, 냥이는 굴러가거나 캣타워에 올라가며 움직인다.
  - 미리 보기는 lab 앱이 그린다. `Backdrop`, `Stage`를 고치면 lab 앱을 다시 빌드해 깔아야 미리 보기도 바뀐다. 배경 클래스 자체는 수신기가 보낸 dex 쪽을 먼저 찾아서 다시 깔지 않아도 된다.
  - 미리 보기는 배경 클래스를 다른 클래스 로더로 올려서, 배경 클래스가 부르는 `Motion.rand` 같은 것은 public 이어야 한다.
  - 움직임 층(`Motion`)은 배경 클래스와 반대로 UI 스레드 전용이고 필드(Paint, Path, 배열)를 가진다. 그리는 동안 새 객체를 만들지 않는다.
  - `BeachBackdrop.Sea`의 `Random(7)`은 원래 순서(물결 줄 조각, 거품 줄 조각, 잔물결, 모래알)대로 쓴다. 순서를 바꾸면 움직임을 끈 그림이 달라진다. 물결보다 앞에 있어야 하는 소품(파라솔, 야자나무, 요트, 횃불 받침)은 배경의 그리는 함수로 작은 그림을 만들어 움직임 층이 붙인다.
  - `SpaceBackdrop`의 땅은 처음부터 마지막 별 점의 알파가 붓에 남은 채 그려져 왔다. 정리하다 이것을 빼면 땅 색이 조금 진해진다(`4cbcdbb`는 그대로 둠).
  - Git Bash 의 `sed -i`는 CRLF 파일을 LF로 바꾼다. 줄끝이 다른 파일은 Edit로 고친다(저장소는 `core.autocrlf=true`라 커밋에는 상관없음).
- 캐릭터: 꼬리는 몸에 붙어 말려 올라가고, 학사냥은 안경이 없다. 철자 입력칸은 `textVisiblePassword|textNoSuggestions`를 유지한다.
- 발음 파일 다시 만들기는 A의 PC `C:\Users\MICO\Desktop\CodexProject\NativeCatVoice`(README)에서 한다.

## 작성
- Claude Code (Opus 5.5), 2026-11-30 13:20 KST (새벽까지 PR #31~#44: B 카드 전부, 완성도 검토 1~9, README, 발표 자료. 낮에 시연 영상을 앱 소리로 다시 찍음 덱 `e735b88`, 가출 대사와 짐 보따리 PR #46. 남은 것은 사용자의 전체 확인과 실기기 확인, 공개 전 정리)
