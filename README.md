# 원어민 냥이

영단어를 외울수록 고양이가 자라서 원어민이 되는 캐릭터 육성형 영단어 앱이다. AI기반 모바일 프로그래밍 8조의 텀 프로젝트로, Java와 Android Studio로 만들었다.

| 냥이 방 | 뜻 고르기 | 철자 쓰기 | 퀴즈 결과 |
|:---:|:---:|:---:|:---:|
| <img src="docs/images/room.jpg" width="200" alt="냥이 방"> | <img src="docs/images/quiz.jpg" width="200" alt="뜻 고르기에서 틀린 답을 고른 화면"> | <img src="docs/images/spelling.jpg" width="200" alt="철자 쓰기와 첫 글자 힌트"> | <img src="docs/images/done.jpg" width="200" alt="젤리 도장과 퀴즈 결과"> |

| 상점 | 냥이 도감 | 출석 도장판 |
|:---:|:---:|:---:|
| <img src="docs/images/shop.jpg" width="200" alt="상점"> | <img src="docs/images/collection.jpg" width="200" alt="냥이 도감"> | <img src="docs/images/stamps.jpg" width="200" alt="출석 도장판"> |

<details>
<summary>상점에서 사는 냥이 방 배경(벚꽃 봄날, 여름 바닷가, 눈 오는 겨울, 중세 판타지, 별빛 우주)</summary>

<img src="docs/images/bg_sakura.jpg" width="150" alt="벚꽃 봄날"> <img src="docs/images/bg_beach.jpg" width="150" alt="여름 바닷가"> <img src="docs/images/bg_snow.jpg" width="150" alt="눈 오는 겨울"> <img src="docs/images/bg_castle.jpg" width="150" alt="중세 판타지"> <img src="docs/images/bg_space.jpg" width="150" alt="별빛 우주">

</details>

## 기능

퀴즈를 풀면 냥이가 밥(배부름)과 코인을 받고, 외운 단어가 쌓이면 진화한다. 시간이 지나면 배가 고파져서 날마다 조금씩 풀게 된다.

- 퀴즈는 뜻 고르기 두 문제마다 철자 쓰기 한 문제가 나오고, 한 판의 문제 수는 시험 날짜까지 남은 단어를 남은 날로 나눈 오늘 목표다. 세 번 연달아 맞히면 냥이가 우다다 뛰어다니고 코인이 두 배가 된다.
- 틀린 단어는 오답 노트에 모였다가 다음 판에 먼저 나온다. 다 풀면 냥이 앞발이 젤리 도장을 찍고, 그날 처음 다 풀었으면 출석 도장판에도 찍힌다.
- 냥이 방의 냥이는 OpenGL ES로 그린 3D이고, 3D를 못 그리는 폰에서는 Canvas로 그린 2D로 나온다. 머리를 쓰다듬으면 골골거리거나 외운 단어를 하나 읽어 주고, 사료 봉지와 간식은 손가락으로 냥이 입까지 끌어다 준다. 폰을 기울이면 데굴데굴 굴러가고 흔들면 놀란다. 마이크 단추를 누르면 냥이가 읽은 단어를 따라 말하는 놀이가 된다.
- 외운 단어가 쌓이면 아기냥에서 안경냥, 책벌레냥, 학사냥, 원어민냥으로 진화하고, 만난 단계는 냥이 도감에 모인다. 배부름은 시간이 지나면 줄어서, 배가 고프면 알림이 오고 오래 굶기면 삐지다가 짐 보따리를 싼다.
- 상점에서는 코인으로 사료, 간식, 실뭉치, 캣타워, 꾸미기, 움직이는 냥이 방 배경을 산다. 설정에서는 시험 날짜, 냥이 목소리, 효과음과 배경 음악 크기를 고르고, "알아서 먹기"를 켜 두면 배가 많이 고플 때 냥이가 가진 사료를 하나 먹는다.
- 쓰다듬기, 톡 누르기, 퀴즈 정답과 오답, 상점 구매, 진화 때 효과음이 나고, 카페 분위기 음악 네 곡이 무작위로 흐른다(방금 들은 두 곡은 빼고 고른다). 폰이 무음이나 진동 모드여도 미디어 볼륨으로 소리를 낸다. 출처는 아래 크레딧과 앱 설정 맨 아래에 있다.

진화 기준, 배부름 구간, 상점 값 같은 수치는 [docs/설계.md](docs/설계.md)에 모아 두었다.

## 교재 내용과 쓴 곳

| 교재 | 앱에서 쓴 곳 |
|---|---|
| 9주 파일 처리 | `res/raw/words_basic.txt`, `words_toeic.txt`를 한 줄씩 읽어 단어장을 만든다(`word/WordBook`, `word/WordParser`). 발음 파일은 `assets/voice/`에서 읽는다(`CatVoice`). |
| 10주 그래픽과 이미지 | 냥이, 진화 연출, 젤리 도장, 캣타워, 출석 도장판을 `Canvas`로 직접 그린다(`CatView`, `EvolveView`, `StampView`, `CatTowerView`, `StampBoardView`). |
| 11주 액티비티와 인텐트 | 냥이 방에서 퀴즈, 상점, 냥이 도감, 설정, 단어장, 오답 노트 화면을 `Intent`로 연다. 배고픔 알림을 누르면 `PendingIntent`로 냥이 방이 열린다. |
| 12주 어댑터 뷰 | 상점과 냥이 도감은 `GridView`에 `BaseAdapter`로 칸을 채운다(`ShopActivity`, `CollectionActivity`). |
| 13주 데이터 저장 | 외운 단어, 오답 노트, 코인, 배부름, 가진 물건, 출석 도장, 설정을 `SharedPreferences`에 저장해서 앱을 꺼도 남는다(`GameState`, `growth/ItemSave`). |

교재 밖에서 쓴 것은 다음과 같다.

- 3D 냥이와 캣타워는 OpenGL ES 2.0으로 그린다(`Cat3DView`, `Mesh3D`, `Tower3D`).
- 기울이기와 흔들기는 가속도 센서(`RoomTilt`), 따라 말하기는 `SpeechRecognizer`, 사료 끌어다 주기는 드래그 앤 드롭이다.
- 단어 발음 파일은 로컬 음성 합성(Supertonic 3)으로 미리 만들어 `MediaPlayer`로 틀고, 파일이 없는 말은 `TextToSpeech`로 읽는다. 효과음은 `SoundPool`(`Sfx`), 배경 음악은 `MediaPlayer`(`Bgm`)로 튼다.
- 배고픔 알림은 `WorkManager`로 1시간마다 확인한다.

## 실행

Android Studio에서 이 저장소를 열고(Clone Repository) Gradle Sync가 끝나면 Run을 누른다. 안드로이드 8.0(API 26) 이상에서 돈다.

- 만든 환경은 Android Studio 2026.1.4, AGP 9.4.1, Gradle 9.6.0이다.
- 단어와 성장 규칙의 단위 테스트는 `app/src/test/`에 있다.
- `app/src/lab`은 3D 냥이 동작과 배경을 미리 보는 시험용 앱이라 일반 빌드에는 들어가지 않는다.
- `./gradlew assembleDev`로 만들면 코인 10000개로 시작하는 개발자 시험용 앱("냥이 시험용", `com.nativecat.dev`)이 시연용 앱과 따로 깔린다.

## 팀과 담당

| 팀원 | GitHub | 맡은 일 | 코드 |
|---|---|---|---|
| A | [TalionArc](https://github.com/TalionArc) | 화면, 캐릭터, 애니메이션, 전체 연결 | `app/src/main/java/com/nativecat/` 바로 아래, `res/` |
| B | [kyungmin2401506](https://github.com/kyungmin2401506) | 단어 읽기, 퀴즈 문제와 채점, 오답 노트, 퀴즈 점수, 단어장과 오답 노트 화면 | `word/` |
| C | [cyscys617-ux](https://github.com/cyscys617-ux) | 진화 규칙, D-day와 하루 분량, 배부름과 기분, 코인과 상점 규칙, 아이템 저장, 배고픔 알림 | `growth/` |

작업 규칙, 브랜치, 작업 카드는 [docs/팀작업.md](docs/팀작업.md)에, 설계와 일정은 [docs/설계.md](docs/설계.md)에 있다.

## 크레딧

배경 음악(`res/raw/bgm_*.ogg`, 앱에 넣으려고 OGG로만 바꿨다)

| 곡 | 저작자 | 라이선스 |
|---|---|---|
| When I Was A Boy, Colorful Flowers | Tokyo Music Walker ([SoundCloud](https://soundcloud.com/user-356546060)) | [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/) |
| Afternoon Nap, Still Awake | Ghostrifter Official ([SoundCloud](https://soundcloud.com/ghostrifter-official)) | [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/) |

효과음(`res/raw/sfx_*.ogg`, 잘라서 크기만 맞췄다)

| 소리 | 출처 | 라이선스 |
|---|---|---|
| 골골 | 위키미디어 공용 "Whiskers' purr.ogg", Adam Cuerden | 퍼블릭 도메인 |
| 야옹(톡 누르기, 간식) | 위키미디어 공용 "Maullido de gata hembra joven.ogg", George Miquilena | CC0 |
| 놀란 야옹(흔들기) | 위키미디어 공용 "Meow of a pleading cat.oga", Heismark | 퍼블릭 도메인 |
| 정답, 오답, 동전, 진화 | [Kenney](https://kenney.nl) Interface Sounds, RPG Audio, Music Jingles | [CC0](https://creativecommons.org/publicdomain/zero/1.0/) |
| 도장 "뽕" | 팀원 A가 합성(`stamp_pop.wav`) | |
