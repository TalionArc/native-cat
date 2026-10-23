# HANDOFF

## 목표
- "원어민 냥이"(Java 안드로이드 영단어 육성 앱)로 중간발표(11/3·11/5)에서 레이아웃과 필수 기능을 실제 화면으로 보여 준다. 지금은 뼈대와 움직이는 냥이(`CatView`, 냥이 방·퀴즈 화면)까지 됐다.
- 이 파일은 팀원 A(화면·캐릭터) 작업을 이어받기 위한 것이다. 작업 규칙은 `README.md`, 화면·클래스·정해진 방향은 `docs/설계.md`, B·C 카드는 `docs/cards/`에 있다.

## 완료
- e25f53a: 앱 뼈대, 카드 B-1~5·C-1~5, JUnit 테스트
- ac87954·27889d4: 팀원별 브랜치, Actions 빌드 확인
- c688d20: 냥이 방 그림을 PNG에서 `CatView`로 바꿈. 터치 반응과 밥 먹기가 있고 앞발은 레이맨식이다. 자세한 건 설계.md "그림"에 있다.
- PR #11·#12를 main에 합쳤다(a83b80c). 이슈 담당은 #1~#5가 B, #6~#10이 C이고, 마일스톤 "중간발표"의 마감은 10/27이다.
- 57ebb30: `docs/설계.md`에 CatView와 "정해진 방향"(C 제안 ①~⑥ 중 채택·보류)을 적었다.
- 퀴즈 화면 냥이도 `CatView`로 바꿨다(a-ui).
  - 정답이면 `eat()`, 오답이면 새로 만든 `sulk()`(시무룩: 고개 떨굼, 귀 처짐, 바닥 보기, 두 손 콕콕, 약 2.6초, 쓰다듬으면 풀림)를 부른다.
  - 안 쓰게 된 단계별·표정 PNG 7개와 `CatLook.imageFor`를 뺐다. 앱 아이콘 `cat_head.png`만 남았다.

## 남은 일
1. 퀴즈 화면 CatView(a-ui)를 사용자가 로컬(에뮬레이터·실기기)에서 확인하면 PR로 main에 합친다.
   - 끝난 기준: PR의 Actions `build`가 초록이고, 사용자가 화면을 확인한다.
2. 채택된 ①②③④의 연출을 CatView에 넣고, 로직 카드를 만든다.
   - ① 젤리 도장은 `drawPaw`의 발바닥 그림을 다시 쓴다. ② 발음 반응은 `SpeechRecognizer`, ③ 기울기·흔들기는 `SensorManager`, ④ 우다다는 Canvas로 한다.
   - 어느 카드를 B·C에게 줄지는 사용자가 정한다.
3. 코인·상점·저장 방식을 사용자와 팀이 정하면 설계.md와 카드를 늘린다.
4. TTS(원어민 발음)를 넣고, 말할 때 입이 움직이게 한다.
5. B·C가 PR을 올리면 Actions가 초록인지 확인하고 merge commit으로 합친다. 10/23 기준 b-word·c-growth에는 새 커밋이 없다.

## 검증
- Actions `build`(assembleDebug, ubuntu-24.04): PR #12와 main a83b80c 모두 success(10/17)
- 로컬: assembleDebug 성공.
  - 단위 테스트는 B·C가 아직 가짜 구현이라 45개 중 28개가 실패하는 게 정상이다.
  - 정답 구현으로는 전부 통과하는 걸 10/14에 확인했다.
- CatView는 에뮬레이터(Android 37, x86_64)에서 터치 반응을 녹화해 확인했고, 약 60fps였다. 실기기는 미검증이다.
- 퀴즈 화면 CatView(10/23, 클라우드):
  - `assembleDebug` 성공. 단위 테스트는 45개 중 28개 실패로 전과 같다.
  - 저장소 밖 임시 사본에서 Robolectric(그림 그리기 모드)으로 다섯 단계의 시무룩·밥 먹기 모습과 퀴즈 화면(문제, 오답, 정답)을 그림으로 뽑아 확인했다.
  - 에뮬레이터·실기기에서 움직임과 터치는 아직 확인하지 않았다.

## 주의
- Java만 쓴다(Kotlin·Flutter·웹 불가). 팀원이 읽을 수 있게 교재 수준에서 크게 벗어나지 않는다.
- `word/`·`growth/`는 B·C 몫이다. 1인 커밋 10건 이상이 평가 조건이고, 사용자 계획은 "구현은 팀원 수준에 맞춰 나눠 준다"이다. 그래서 A가 대신 구현하지 않고, 막히면 카드와 예제를 더 쉽게 고친다.
- main 보호 규칙:
  - PR이 필수이고 `build` 검사를 통과해야 한다.
  - merge commit만 쓴다. squash·rebase는 꺼 뒀다(팀원 커밋 수 보존).
  - A 자신의 PR은 사용자 뜻에 따라 `gh pr merge --merge --admin`으로 바로 합칠 수 있다.
- 저장소는 비공개다. 공개 전환은 사용자만 정한다. 커밋·PR·문서에는 팀원을 B·C로만 쓰고 실명이나 개인정보는 쓰지 않는다.
- 커밋·푸시는 사용자가 시킬 때만 한다. 커밋 메시지는 한국어 제목 한 줄에, 필요하면 `-` 목록을 붙인다.
- 클라우드 세션:
  - 에뮬레이터가 없다. 화면 확인은 사용자가 로컬에서 한다.
  - 환경 네트워크에 `dl.google.com`을 허용해 두었다. 세션마다 Android SDK(cmdline-tools, `platforms;android-37.0`, `build-tools;37.0.0`)를 새로 받아야 `assembleDebug`와 단위 테스트를 돌릴 수 있다.
  - Maven Central이 429(Too Many Requests)를 자주 돌려준다. `~/.gradle/init.d/`에 Maven Central을 구글 미러(`maven-central.storage-download.googleapis.com/maven2`)로 돌리는 init 스크립트를 두고 빌드한다. 저장소 설정은 바꾸지 않는다.
  - git 작성자 기본값이 Claude다. 커밋 전에 `Talion <89442338+TalionArc@users.noreply.github.com>`으로 바꾼다(A 커밋 수에 잡히게).
  - `gh`가 없어서 GitHub 도구로 PR을 만들고 합친다. `--admin`이 없으니 `build`가 초록이 된 뒤 merge commit으로 합친다.
- 캐릭터 규칙:
  - 꼬리는 몸에 붙어 말려 올라간다. 학사냥은 안경이 없다(사용자가 안경을 싫어함).
  - 목표는 마이 토킹 톰처럼 자연스럽게 움직이는 더 귀여운 냥이다.
  - ⑤·⑥은 보류다. 배고픔 알림도 순하게 한다.
- 철자 입력칸은 `textVisiblePassword|textNoSuggestions`를 유지한다. 바꾸면 키보드 자동완성이 정답을 보여 준다.

## 작성
- Claude Code (Opus 5.5), 2026-10-23 KST
