package com.nativecat;

/**
 * 냥이 그림이 화면 쪽에 내놓는 동작. 지금 냥이(CatView, 2D)와 3D 냥이(Cat3DView)가 같이 가진다. 담당: 팀원 A
 * 냥이 방은 이 이름으로만 냥이를 부른다. 그래서 설정에서 3D 를 끄거나 폰이 3D 를 못 그리면 CatView 로 바꿔 끼우기만 하면 된다.
 * 뜻과 걸리는 시간은 CatView 의 주석과 같다.
 */
public interface CatActor {

    void setStage(int stage);

    void setMood(int mood);

    void setSilhouette(int color);

    void setListener(CatView.Listener listener);

    void setTalking(boolean talking);

    void eat();

    void bite();

    void cheer();

    void refuse();

    void setOutfit(String head, String neck);

    void watch(float viewX, float viewY);

    void stopWatching();

    boolean isOnHead(float viewX, float viewY);

    void sulk();

    void setRunning(boolean running);

    void listen(boolean on);

    void groom();

    void puzzle();

    void startle();

    void rollOver();

    void playYarn();

    /**
     * 실뭉치가 냥이 그림에 들어오고 나가는 자리(이 뷰 안의 픽셀 x, y). 냥이 그림 속 실뭉치는 뷰 밖으로 나가면 잘려 보여서
     * 뷰 안에서만 움직이고, 방의 실뭉치 그림이 이 자리까지 굴러와 넘겨주고 놀이가 끝나면 여기서 넘겨받는다.
     */
    float[] yarnSpot();
}
