package com.nativecat.lab;

import android.content.Context;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.ViewConfiguration;

import com.nativecat.Mesh3D;

import java.util.Arrays;
import java.util.Random;

import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLDisplay;
import javax.microedition.khronos.opengles.GL10;

/**
 * 시안 2: 코드로 만든 3D 냥이. 구, 원뿔, 관을 겹쳐 지금 냥이(CatView)와 같은 모양, 같은 색으로 만든다. lab 빌드에만 들어간다. 담당: 팀원 A
 * 옆으로 끌면 돌아가고, 머리를 문지르면 좋아하고, 몸을 누르면 깡충 뛴다. 먹기, 뛰기, 기뻐하기, 구르기, 단계, 캣타워는 버튼으로 부른다.
 * 캣타워가 있으면 누를 때 판을 지그재그로 밟고 꼭대기까지 올라가 6초 쉬다 내려온다(올라가면 2D 처럼 작아진다).
 * 냥이 상태는 GL 스레드에서만 바꾼다. 화면 쪽(UI 스레드)은 queueEvent 로 넘긴다.
 * 좌표: y 가 위, 냥이는 +z(카메라 쪽)를 본다, 바닥이 y=0. CatView 그림 좌표 (x, y)는 대략 ((x-50)/50, (95-y)/50) 에 놓인다.
 */
public class Cat3DView extends GLSurfaceView implements GLSurfaceView.Renderer {

    private static final String TAG = "Cat3DView";

    // CatView, ItemArt 와 같은 색
    private static final int FUR = 0xFFF4B37A, LINE = 0xFF4A3B32, STRIPE = 0xFFD98A4E, PINK = 0xFFF7A8A0,
            BELLY = 0xFFFFF1E2, SHINE = 0xFFFFFFFF, NAVY = 0xFF2F3A56, GOLD = 0xFFF2C14E, MINT = 0xFF9EDFC8,
            SHIRT = 0xFFFFFFFF, TIE = 0xFFE4572E, MOUTH = 0xFFC9655B, KIBBLE = 0xFFD98A4E, HEART = 0xFFF26D7D,
            DUST = 0xFFD9C4A8, CREAM = 0xFFFFF6E9, SHADOW = 0xFFEADBC5, WOOD = 0xFFD9A47A, SISAL = 0xFFEBD3A6,
            SISAL_DARK = 0xFFC9A574, PEACH = 0xFFF7C59F, YARN = 0xFFF49AC1;

    // 머리 타원체 반지름(가로, 세로, 앞뒤)
    private static final float HA = 0.43f, HB = 0.40f, HC = 0.39f;
    private static final float OUTLINE = 0.016f, HEAD_PULL = 0.22f;

    private static final float HOP = 0.42f, EAT = 3.6f, ROLL = 0.9f, HEARTS = 1.4f;

    // 캣타워: 가운데 밧줄 기둥에 판을 좌우로 엇갈려 쌓는다. 냥이는 판의 바깥쪽(위 판에 안 가리는 쪽)을 밟는다.
    // 작아진 냥이 키(약 0.72)가 같은 쪽 두 층 위 판 밑(2 x FLOOR_H - PLATE)보다 낮아야 판이 몸을 뚫지 않는다.
    private static final int MAX_FLOORS = 6;
    private static final float TOWER_X = 1.25f, TOWER_Z = -0.2f, BASE_H = 0.08f, FLOOR_H = 0.45f, PLATE = 0.07f,
            STAGGER = 0.22f, PLATFORM_R = 0.42f, POST_R = 0.09f, TOWER_SCALE = 0.42f, CLIMB_HOP = 0.36f,
            DOWN_HOP = 0.24f, TOWER_STAY = 6f;
    private static final int GROUND = 0, CLIMBING = 1, ON_TOP = 2, DESCENDING = 3;
    private static final float CUSHION = 0.08f; // 꼭대기 방석 윗면 높이(판 윗면에서)

    private static final String VERTEX =
            "uniform mat4 uViewProj;\n" +
            "uniform mat4 uModel;\n" +
            "uniform mat4 uNormal;\n" +
            "uniform vec3 uEye;\n" +
            "uniform float uOutline;\n" +
            "uniform float uPull;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec3 aNormal;\n" +
            "varying vec3 vNormal;\n" +
            "varying vec3 vView;\n" +
            "void main() {\n" +
            "  vec4 w = uModel * vec4(aPos, 1.0);\n" +
            "  vec3 n = normalize((uNormal * vec4(aNormal, 0.0)).xyz);\n" +
            // 테두리: 법선 쪽으로 부풀리고, 머리는 눈 쪽으로 당겨서 몸 앞에도 선이 보이게 한다(당겨도 화면 위치는 그대로다)
            "  w.xyz += n * uOutline;\n" +
            "  w.xyz += normalize(uEye - w.xyz) * uPull;\n" +
            "  vNormal = n;\n" +
            "  vView = uEye - w.xyz;\n" +
            "  gl_Position = uViewProj * w;\n" +
            "}\n";

    private static final String FRAGMENT =
            "precision mediump float;\n" +
            "uniform vec3 uColor;\n" +
            "uniform float uShade;\n" +
            "uniform vec3 uLight;\n" +
            // 카메라 위치는 정점 셰이더만 받는다(두 셰이더에 같은 uniform 을 다른 정밀도로 두면 링크가 실패하는 기기가 있다)
            "varying vec3 vNormal;\n" +
            "varying vec3 vView;\n" +
            "void main() {\n" +
            "  if (uShade < 0.5) { gl_FragColor = vec4(uColor, 1.0); return; }\n" +
            "  vec3 n = normalize(vNormal);\n" +
            // 그림처럼 밝은 면과 그늘 두 칸으로 나누고 가장자리를 살짝 밝힌다
            "  float lit = mix(0.80, 1.0, smoothstep(-0.05, 0.3, dot(n, uLight)));\n" +
            "  float rim = pow(1.0 - max(dot(n, normalize(vView)), 0.0), 3.0);\n" +
            "  gl_FragColor = vec4(min(uColor * lit + vec3(0.09) * rim, vec3(1.0)), 1.0);\n" +
            "}\n";

    // ---------------- 화면 쪽(UI 스레드) ----------------

    private boolean runningUi;
    private final int touchSlop;
    private float downX, downY, lastX;
    private int pointer = -1; // 따라가는 손가락. 그 손가락을 떼면 남은 손가락으로 바꾼다
    private boolean onHead, onBody, onTower, moved;
    private VelocityTracker velocity;

    // GL 스레드가 장면마다 적어 두는 머리, 몸, 캣타워의 화면 위치(누른 곳 가리기용). 캣타워가 없으면 towerL 이 -1.
    private volatile float headX = -1, headY, headR, bodyX = -1, bodyY, bodyR;
    private volatile float towerL = -1, towerT, towerR, towerB;
    // 위 설명 글, 아래(세로 화면)나 오른쪽(가로 화면) 버튼이 가리는 크기(px). 카메라는 남은 보이는 칸에 장면을 맞춘다.
    private volatile float insetTop, insetBottom, insetRight;

    // ---------------- GL 스레드 ----------------

    private int program, aPos, aNormal, uViewProj, uModel, uNormal, uEye, uOutline, uPull, uColor, uShade, uLight;
    private Mesh3D sphere, cone, disc, torus, bowl, band, puck, heart, heartLine, board, boardLine, book, bookLine,
            tail, mouth, bridge, tassel, toyString;
    private Mesh3D[] stripes, happyEyes;
    private final float[] proj = new float[16], shift = new float[16], shifted = new float[16], view = new float[16], viewProj = new float[16];
    private final float[] eye = new float[3], light = new float[3];
    private final float[] tmp = new float[16], normalM = new float[16], vec = new float[4], out = new float[4];
    private final float[][] pool = new float[160][16];
    private int poolTop;
    private float viewWidth = 1, viewHeight = 1, focal = 1, cam;
    private final Random random = new Random();

    private long lastNanos;
    private float time;
    private int stage;
    private float yaw, yawVel, lastTouch = -10f;
    private boolean dragging, petting, running;
    private float run, happy, happyUntil, squash, tailPhase;
    private float blinkStart = -1, nextBlink = 2f, twitchStart = -1, nextTwitch = 5f;
    private boolean twitchLeft;
    private float hopStart = -1, nextHopAt = -1, eatStart = -1, rollStart = -1, heartStart = -10f;
    private int rollDir = 1;
    private float lookX, lookY, lookTargetX, lookTargetY;
    private boolean fingerLook;

    private int floors, towerState = GROUND;
    private boolean eatAfterLanding, downOnArrival;
    private float[] path = new float[0];
    private float pathStart, hopTime, onTopSince;
    private float catX, catY, catZ, catScale = 1f, climbYaw;

    public Cat3DView(Context context) {
        this(context, null);
    }

    public Cat3DView(Context context, AttributeSet attrs) {
        super(context, attrs);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setEGLContextClientVersion(2);
        setEGLConfigChooser(new ConfigChooser());
        setPreserveEGLContextOnPause(true);
        setRenderer(this);
        setRenderMode(RENDERMODE_CONTINUOUSLY);
    }

    // ---------------- 버튼에서 부르는 것 ----------------

    public void setStage(int stage) {
        queueEvent(() -> this.stage = stage);
    }

    /** 캣타워 층수(0 이면 치운다). 냥이가 탑 위에 있는데 바뀌면 바로 바닥으로 내려놓는다. */
    public void setFloors(int floors) {
        int f = Math.max(0, Math.min(MAX_FLOORS, floors));
        queueEvent(() -> {
            if (f == this.floors) return;
            this.floors = f;
            if (time == 0f) cam = f > 0 ? 1f : 0f;
            if (towerState != GROUND) {
                land(0f, 0f, 0f);
                climbYaw = 0f;
            }
        });
    }

    /** 다른 화면 요소가 위, 아래, 오른쪽을 덮는 크기(px). 냥이와 캣타워를 남은 칸에 보이게 맞춘다. */
    public void setInsets(float top, float bottom, float right) {
        insetTop = Math.max(0f, top);
        insetBottom = Math.max(0f, bottom);
        insetRight = Math.max(0f, right);
    }

    public boolean isRunning() {
        return runningUi;
    }

    /** 탑 위에서 누르면 내려와서 뛴다(오르내리는 동안은 뛰지 않는다). */
    public void setRunning(boolean on) {
        runningUi = on;
        queueEvent(() -> {
            running = on;
            if (on) {
                eatStart = -1;
                eatAfterLanding = false;
                if (towerState == CLIMBING) downOnArrival = true;
                leaveTower();
            } else if (towerState == CLIMBING && !eatAfterLanding) {
                downOnArrival = false;
            }
        });
    }

    /** 탑 위에서 누르면 내려와서 먹는다. */
    public void eat() {
        runningUi = false;
        queueEvent(() -> {
            running = false;
            if (leaveTower()) {
                eatAfterLanding = true;
                if (towerState == CLIMBING) downOnArrival = true;
                return;
            }
            if (eatStart < 0) eatStart = time;
        });
    }

    public void cheer() {
        queueEvent(() -> {
            if (towerState == CLIMBING || towerState == DESCENDING) return;
            startHop();
            nextHopAt = time + HOP + 0.08f;
            happyUntil = time + 2.2f;
            heartStart = time;
        });
    }

    public void roll() {
        queueEvent(() -> {
            if (leaveTower() || rollStart >= 0 || hopStart >= 0) return;
            eatStart = -1; // 2D 처럼 구르면 먹기를 그만둔다
            rollStart = time;
            rollDir = -rollDir;
            happyUntil = time + ROLL + 0.8f;
            heartStart = time + ROLL * 0.8f; // 뒹군 뒤에 하트
        });
    }

    // 탑 위나 오르내리는 중이면 내려오기만 하고 true(버튼 동작은 바닥에서만 한다)
    private boolean leaveTower() {
        if (towerState == ON_TOP) startDescent();
        return towerState != GROUND;
    }

    // ---------------- 손가락 ----------------

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int index = Math.max(0, e.findPointerIndex(pointer));
        float x = e.getX(index), y = e.getY(index);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                pointer = e.getPointerId(0);
                x = e.getX(0);
                y = e.getY(0);
                pressAt(x, y);
                if (velocity == null) velocity = VelocityTracker.obtain();
                velocity.clear();
                velocity.addMovement(e);
                float lx = lookOf(x, headX, headR), ly = -lookOf(y, headY, headR);
                queueEvent(() -> {
                    lastTouch = time;
                    fingerLook = true;
                    lookTargetX = lx;
                    lookTargetY = ly;
                });
                return true;
            }
            case MotionEvent.ACTION_POINTER_DOWN:
                if (velocity != null) velocity.addMovement(e);
                return true; // 두 번째 손가락은 무시하고 처음 손가락만 따라간다
            case MotionEvent.ACTION_POINTER_UP: {
                if (velocity != null) velocity.addMovement(e);
                int up = e.getActionIndex();
                if (e.getPointerId(up) == pointer) {
                    int keep = up == 0 ? 1 : 0;
                    pointer = e.getPointerId(keep);
                    pressAt(e.getX(keep), e.getY(keep)); // 남은 손가락 자리에서 다시 재야 확 돌거나 엉뚱한 탭이 되지 않는다
                }
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                if (e.findPointerIndex(pointer) < 0) return true;
                if (velocity != null) velocity.addMovement(e);
                if (!moved && Math.hypot(x - downX, y - downY) > touchSlop) moved = true;
                float dx = x - lastX;
                lastX = x;
                float lx = lookOf(x, headX, headR), ly = -lookOf(y, headY, headR);
                boolean pet = onHead && moved, spin = !onHead && moved;
                queueEvent(() -> {
                    lastTouch = time;
                    lookTargetX = lx;
                    lookTargetY = ly;
                    if (pet) {
                        if (!petting && time - heartStart > HEARTS) heartStart = time;
                        petting = true;
                        happyUntil = time + 0.6f;
                    }
                    if (spin) {
                        dragging = true;
                        yaw += dx * 0.45f;
                        yawVel = 0;
                    }
                });
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                boolean cancel = e.getActionMasked() == MotionEvent.ACTION_CANCEL;
                float fling = 0;
                if (velocity != null) {
                    velocity.addMovement(e);
                    velocity.computeCurrentVelocity(1000);
                    fling = cancel ? 0f : velocity.getXVelocity(pointer) * 0.45f;
                    velocity.recycle();
                    velocity = null;
                }
                boolean tap = !cancel && !moved;
                boolean tapHead = tap && onHead, tapBody = tap && onBody, tapTower = tap && onTower, spun = !cancel && moved && !onHead;
                pointer = -1;
                float flingDeg = fling;
                queueEvent(() -> {
                    lastTouch = time;
                    fingerLook = false;
                    petting = false;
                    dragging = false;
                    if (spun) yawVel = Math.max(-900f, Math.min(900f, flingDeg));
                    if (towerState == ON_TOP && (tapHead || tapBody)) {
                        startDescent(); // 2D 처럼 탑 위 냥이를 누르면 내려온다
                        return;
                    }
                    if (tapHead) {
                        happyUntil = time + 1.0f;
                        twitchStart = time;
                        twitchLeft = random.nextBoolean();
                    }
                    if (tapBody && towerState == GROUND) startHop();
                    if (tapTower) startClimb();
                });
                if (tapHead || tapBody || tapTower) performClick();
                return true;
            }
        }
        return super.onTouchEvent(e);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    // 누른 자리를 기억하고 머리, 몸, 캣타워 가운데 어디를 눌렀는지 정한다(장면마다 적어 둔 화면 위치로)
    private void pressAt(float x, float y) {
        downX = x;
        downY = y;
        lastX = x;
        moved = false;
        onHead = headX >= 0 && Math.hypot(x - headX, y - headY) < headR * 1.1f;
        onBody = !onHead && bodyX >= 0 && Math.hypot(x - bodyX, y - bodyY) < bodyR * 1.15f;
        onTower = !onHead && !onBody && towerL >= 0 && x >= towerL && x <= towerR && y >= towerT && y <= towerB;
    }

    // 머리에서 손가락까지를 -1 ~ 1 로(머리 지름 세 개쯤이면 끝까지 본다)
    private static float lookOf(float p, float center, float r) {
        if (center < 0 || r <= 0) return 0f;
        return Math.max(-1f, Math.min(1f, (p - center) / (r * 3f)));
    }

    // ---------------- GL ----------------

    @Override
    public void onSurfaceCreated(GL10 unused, EGLConfig config) {
        program = buildProgram();
        aPos = GLES20.glGetAttribLocation(program, "aPos");
        aNormal = GLES20.glGetAttribLocation(program, "aNormal");
        uViewProj = GLES20.glGetUniformLocation(program, "uViewProj");
        uModel = GLES20.glGetUniformLocation(program, "uModel");
        uNormal = GLES20.glGetUniformLocation(program, "uNormal");
        uEye = GLES20.glGetUniformLocation(program, "uEye");
        uOutline = GLES20.glGetUniformLocation(program, "uOutline");
        uPull = GLES20.glGetUniformLocation(program, "uPull");
        uColor = GLES20.glGetUniformLocation(program, "uColor");
        uShade = GLES20.glGetUniformLocation(program, "uShade");
        uLight = GLES20.glGetUniformLocation(program, "uLight");
        buildMeshes(); // 화면이 새로 생기면 버퍼도 새로 올린다

        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_CULL_FACE);
        GLES20.glFrontFace(GLES20.GL_CCW);
        float lx = -0.45f, ly = 0.85f, lz = 0.6f, len = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        light[0] = lx / len;
        light[1] = ly / len;
        light[2] = lz / len;
        lastNanos = 0;
    }

    @Override
    public void onSurfaceChanged(GL10 unused, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        viewWidth = width;
        viewHeight = Math.max(1, height);
    }

    // 캣타워가 있으면(cam → 1) 탑 꼭대기까지 들어오게 카메라를 물린다. 세로로 긴 화면에서는 폭이 들어가게 시야를 넓힌다.
    // 크기는 가린 곳을 뺀 보이는 칸(safe)에 맞추고, 그 칸 가운데에 오게 투영을 민다.
    private void updateCamera() {
        float safe = Math.max(viewHeight * 0.4f, viewHeight - insetTop - insetBottom);
        float safeW = Math.max(viewWidth * 0.4f, viewWidth - insetRight);
        float aspectSafe = safeW / safe;
        float top = BASE_H + Math.max(1, floors) * FLOOR_H + 0.95f;
        float tx = 0.6f * cam, ty = 0.82f + (Math.max(0.82f, top / 2f) - 0.82f) * cam;
        float halfSolo = Math.max(1.12f, 0.95f / aspectSafe), halfTower = Math.max(halfSolo, Math.max(top / 2f + 0.15f, 1.3f / aspectSafe)); // 낮은 탑이어도 바닥 냥이가 잘리지 않게
        float halfH = (halfSolo + (halfTower - halfSolo) * cam) * viewHeight / safe;
        eye[0] = tx;
        eye[1] = ty + 0.43f;
        eye[2] = 4.8f;
        float dist = (float) Math.sqrt(0.43f * 0.43f + 4.8f * 4.8f);
        float fov = (float) Math.toDegrees(2 * Math.atan(halfH / dist));
        Matrix.perspectiveM(proj, 0, fov, viewWidth / viewHeight, 1f, 20f);
        Matrix.setIdentityM(shift, 0);
        shift[12] = safeW / viewWidth - 1f;                         // 보이는 칸 가운데의 가로 위치(-1 ~ 1)
        shift[13] = 1f - 2f * (insetTop + safe / 2f) / viewHeight; // 보이는 칸 가운데의 높이(-1 ~ 1)
        Matrix.multiplyMM(shifted, 0, shift, 0, proj, 0);
        Matrix.setLookAtM(view, 0, eye[0], eye[1], eye[2], tx, ty, 0f, 0f, 1f, 0f);
        Matrix.multiplyMM(viewProj, 0, shifted, 0, view, 0);
        focal = (viewHeight / 2f) / (float) Math.tan(Math.toRadians(fov / 2));
    }

    @Override
    public void onDrawFrame(GL10 unused) {
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0f : Math.min(0.05f, (now - lastNanos) / 1e9f);
        lastNanos = now;
        time += dt;
        step(dt);
        updateCamera();

        GLES20.glClearColor(r(CREAM), g(CREAM), b(CREAM), 1f);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glEnableVertexAttribArray(aNormal);
        GLES20.glUniformMatrix4fv(uViewProj, 1, false, viewProj, 0);
        GLES20.glUniform3f(uEye, eye[0], eye[1], eye[2]);
        GLES20.glUniform3f(uLight, light[0], light[1], light[2]);
        poolTop = 0;
        drawScene();
    }

    // ---------------- 움직임 ----------------

    private void step(float dt) {
        cam = approach(cam, floors > 0 ? 1f : 0f, dt, 4f);
        run = approach(run, running && towerState == GROUND ? 1f : 0f, dt, 5f);
        tailPhase += dt * (float) (2 * Math.PI / 2.4) * (1f + 2.5f * run);

        if (blinkStart >= 0 && time - blinkStart > 0.16f) blinkStart = -1;
        if (time > nextBlink) {
            blinkStart = time;
            nextBlink = time + 2.5f + random.nextFloat() * 3f;
        }
        if (twitchStart >= 0 && time - twitchStart > 0.3f) twitchStart = -1;
        if (time > nextTwitch) {
            twitchStart = time;
            twitchLeft = random.nextBoolean();
            nextTwitch = time + 4f + random.nextFloat() * 5f;
        }

        happy = approach(happy, petting || time < happyUntil ? 1f : 0f, dt, 7f);
        squash = approach(squash, 0f, dt, 9f);
        if (nextHopAt >= 0 && time >= nextHopAt) {
            nextHopAt = -1;
            startHop();
        }
        if (hopStart >= 0 && time - hopStart > HOP) {
            hopStart = -1;
            squash = 0.55f; // 내려앉으며 납작
        }
        if (eatStart >= 0 && time - eatStart > EAT) eatStart = -1;
        if (rollStart >= 0 && time - rollStart > ROLL) rollStart = -1;
        stepTower(dt);

        // 돌리기: 끄는 동안은 손가락대로, 놓으면 미끄러지다 서고, 잠시 뒤 앞을 본다. 달리면 오른쪽 앞을 본다.
        if (!dragging) {
            yaw += yawVel * dt;
            yawVel *= (float) Math.exp(-3.5 * dt);
            if (running && towerState == GROUND) {
                float target = Math.round((yaw - 65f) / 360f) * 360f + 65f; // 오른쪽으로 달리되 얼굴이 보이게 비스듬히
                yaw = approach(yaw, target, dt, 6f);
                yawVel = 0;
            } else if (time - lastTouch > 2.5f && Math.abs(yawVel) < 30f) {
                yaw = approach(yaw, Math.round(yaw / 360f) * 360f, dt, 2.5f);
            }
        }

        // 손가락이 없으면 천천히 두리번거린다
        if (!fingerLook) {
            lookTargetX = 0.35f * (float) Math.sin(time * 0.5);
            lookTargetY = 0.18f * (float) Math.sin(time * 0.37);
        }
        lookX = approach(lookX, lookTargetX, dt, 6f);
        lookY = approach(lookY, lookTargetY, dt, 6f);
    }

    private void startHop() {
        if (hopStart >= 0 || rollStart >= 0 || towerState != GROUND) return;
        hopStart = time;
    }

    private static float approach(float x, float target, float dt, float rate) {
        return target + (x - target) * (float) Math.exp(-rate * dt);
    }

    private float blinkOpen() {
        if (blinkStart < 0) return 1f;
        float k = (time - blinkStart) / 0.16f;
        return 0.1f + 0.9f * Math.abs(1f - 2f * k);
    }

    // ---------------- 캣타워 오르내리기 ----------------

    private static float platformX(int k) {
        return TOWER_X + (k % 2 == 0 ? -STAGGER : STAGGER);
    }

    private static float platformTop(int k) {
        return BASE_H + (k + 1) * FLOOR_H;
    }

    // 바닥에서 꼭대기까지 밟는 자리. 중간 판은 바깥쪽 끝, 꼭대기는 방석 가운데.
    private float[] climbPath() {
        float[] p = new float[(floors + 1) * 3];
        for (int k = 0; k < floors; k++) {
            boolean top = k == floors - 1;
            p[3 * (k + 1)] = platformX(k) + (top ? 0f : (k % 2 == 0 ? -0.2f : 0.2f));
            p[3 * (k + 1) + 1] = platformTop(k) + (top ? CUSHION : 0f);
            p[3 * (k + 1) + 2] = TOWER_Z + (top ? 0f : 0.12f);
        }
        return p;
    }

    private void startClimb() {
        if (floors == 0 || towerState != GROUND || rollStart >= 0 || hopStart >= 0) return;
        eatStart = -1;
        eatAfterLanding = false;
        downOnArrival = false;
        path = climbPath();
        towerState = CLIMBING;
        pathStart = time;
        hopTime = CLIMB_HOP;
    }

    private void startDescent() {
        if (towerState != ON_TOP) return;
        float[] up = climbPath();
        int n = up.length / 3;
        path = new float[up.length];
        for (int i = 0; i < n; i++) System.arraycopy(up, 3 * (n - 1 - i), path, 3 * i, 3);
        towerState = DESCENDING;
        pathStart = time;
        hopTime = DOWN_HOP;
    }

    private void land(float x, float y, float z) {
        catX = x;
        catY = y;
        catZ = z;
        if (y <= 0f) {
            towerState = GROUND;
            catScale = 1f;
            if (eatAfterLanding) eatStart = time;
            eatAfterLanding = false;
        } else {
            towerState = ON_TOP;
            catScale = TOWER_SCALE;
            onTopSince = time;
            happyUntil = time + 1.2f;
            heartStart = time;
            if (downOnArrival) startDescent(); // 오르는 중에 먹기나 뛰기를 눌렀으면 바로 내려온다
            downOnArrival = false;
        }
    }

    private void stepTower(float dt) {
        if (towerState == ON_TOP && time - onTopSince > TOWER_STAY) startDescent();
        if (towerState != CLIMBING && towerState != DESCENDING) {
            climbYaw = approach(climbYaw, 0f, dt, 6f);
            return;
        }
        int points = path.length / 3;
        float e = time - pathStart;
        int seg = (int) (e / hopTime);
        if (seg >= points - 1) {
            land(path[3 * (points - 1)], path[3 * (points - 1) + 1], path[3 * (points - 1) + 2]);
            return;
        }
        float t = (e - seg * hopTime) / hopTime;
        int a = 3 * seg, b = 3 * (seg + 1);
        float x0 = path[a], y0 = path[a + 1], z0 = path[a + 2], x1 = path[b], y1 = path[b + 1], z1 = path[b + 2];
        catX = x0 + (x1 - x0) * t;
        // 판을 뚫지 않게 탑 앞쪽으로 둥글게 돌아서 뛴다
        catZ = z0 + (z1 - z0) * t + 0.6f * (float) Math.sin(Math.PI * t);
        catY = y0 + (y1 - y0) * t + (towerState == CLIMBING ? 0.13f : 0.1f) * (float) Math.sin(Math.PI * t);
        // 처음 한 번 뛸 때 작아지고, 내려올 때는 마지막 한 번에 커진다
        if (towerState == CLIMBING) catScale = 1f + (TOWER_SCALE - 1f) * smooth(e / hopTime);
        else if (seg == points - 2) catScale = TOWER_SCALE + (1f - TOWER_SCALE) * smooth(t);
        // 뛰는 쪽으로 고개(몸)를 조금 돌린다
        climbYaw = approach(climbYaw, Math.max(-35f, Math.min(35f, (x1 - x0) * 90f)), dt, 10f);
    }

    // 냥이 발밑 높이(그림자 놓을 곳): 냥이 아래 있는 판 가운데 가장 높은 것, 없으면 바닥
    private float supportY() {
        float best = 0f;
        for (int k = 0; k < floors; k++) {
            float dx = catX - platformX(k), dz = catZ - TOWER_Z, top = platformTop(k) + (k == floors - 1 ? CUSHION : 0f);
            if (dx * dx + dz * dz < PLATFORM_R * PLATFORM_R && top <= catY + 0.01f && top > best) best = top;
        }
        return best;
    }

    // ---------------- 그리기 ----------------

    private void drawScene() {
        float[] root = pool(null);
        if (floors > 0) drawTower(root);
        else towerL = -1;

        float hop = 0f, stretch = 0f;
        if (hopStart >= 0) {
            float k = (time - hopStart) / HOP;
            hop = 0.24f * (float) Math.sin(Math.PI * k);
            stretch = 0.12f * (1f - k); // 뛰어오를 때 길쭉
        }
        float bob = Math.abs((float) Math.sin(time * 13)) * 0.07f * run;
        float rollY = 0f, rollAngle = 0f, shrink = 0f;
        if (rollStart >= 0) {
            float k = (time - rollStart) / ROLL;
            float arc = (float) Math.sin(k * Math.PI);
            rollY = 0.14f * arc;
            rollAngle = rollDir * 360f * (1f - (float) Math.cos(k * Math.PI)) / 2f;
            shrink = 0.12f * arc;
        }
        float lift = (hop + bob + rollY) * catScale;

        // 그림자: 발밑 판이나 바닥에. 높이 뜰수록 작아진다
        float support = supportY();
        float[] m = pool(root);
        Matrix.translateM(m, 0, catX, support + 0.003f, catZ + 0.05f * catScale);
        float sh = (1f - Math.min(0.5f, (catY + lift - support) * 1.4f / catScale)) * catScale;
        Matrix.scaleM(m, 0, 0.62f * sh, 1f, 0.48f * sh);
        drawPart(disc, m, SHADOW, false, 0f, 0f);

        // 냥이가 선 자리 틀(돌기만 한다): 그릇, 흙먼지
        float[] ground = pool(root);
        Matrix.translateM(ground, 0, catX, catY, catZ);
        Matrix.rotateM(ground, 0, yaw, 0f, 1f, 0f);
        Matrix.scaleM(ground, 0, catScale, catScale, catScale);
        if (eatStart >= 0) drawBowl(ground);
        if (run > 0.05f) drawDust(ground);

        float[] cat = pool(root);
        Matrix.translateM(cat, 0, catX, catY + lift, catZ);
        Matrix.rotateM(cat, 0, yaw + climbYaw, 0f, 1f, 0f);
        Matrix.scaleM(cat, 0, catScale, catScale, catScale);
        if (rollAngle != 0f) {
            Matrix.translateM(cat, 0, 0f, 0.62f, 0f);
            Matrix.rotateM(cat, 0, rollAngle, 0f, 0f, 1f);
            Matrix.scaleM(cat, 0, 1f - shrink, 1f - shrink, 1f - shrink);
            Matrix.translateM(cat, 0, 0f, -0.62f, 0f);
        }
        if (run > 0.01f) Matrix.rotateM(cat, 0, 8f * run, 1f, 0f, 0f); // 앞(+z)으로 기운다
        float sq = squash - stretch;
        Matrix.scaleM(cat, 0, 1f + 0.10f * sq, 1f - 0.14f * sq, 1f + 0.10f * sq);

        // 숨쉬기: 발바닥 높이를 기준으로 몸이 부풀었다 줄었다(3.2초에 한 번)
        float breath = (float) Math.sin(time * 2 * Math.PI / 3.2);
        float sy = 1f + 0.022f * breath, sx = 1f - 0.012f * breath;
        float[] torso = pool(cat);
        Matrix.translateM(torso, 0, 0f, 0.06f, 0f);
        Matrix.scaleM(torso, 0, sx, sy, sx);
        Matrix.translateM(torso, 0, 0f, -0.06f, 0f);

        drawTail(torso);
        m = pool(torso);
        Matrix.translateM(m, 0, 0f, 0.40f, 0f);
        Matrix.scaleM(m, 0, 0.44f, 0.36f, 0.34f);
        drawPart(sphere, m, stage == 4 ? NAVY : FUR, true, OUTLINE, 0f);
        float[] bc = project(m[12], m[13], m[14]);
        bodyX = bc[0];
        bodyY = bc[1];
        bodyR = 0.44f * catScale * focal / Math.max(0.1f, bc[2]);
        if (stage == 4) drawSuit(torso);
        else ellipsoid(torso, 0f, 0.31f, 0.21f, 0.22f, 0.19f, 0.15f, BELLY, true, 0f); // 배가 몸 겉면을 비스듬히 뚫고 나와야 가장자리가 고르다
        if (stage == 2) drawBook(torso);
        drawFeet(cat);
        drawPaws(torso);

        drawHead(cat, sy);
        drawHearts(root, lift);
    }

    private void drawTower(float[] root) {
        float[] m = pool(root);
        Matrix.translateM(m, 0, TOWER_X, 0f, TOWER_Z);
        Matrix.scaleM(m, 0, 0.6f, BASE_H, 0.5f);
        drawPart(puck, m, WOOD, true, OUTLINE, 0f); // 받침
        for (int k = 0; k < floors; k++) {
            float top = platformTop(k), bottom = k == 0 ? BASE_H : platformTop(k - 1);
            // 밧줄을 감은 기둥(가운데)
            m = pool(root);
            Matrix.translateM(m, 0, TOWER_X, bottom, TOWER_Z);
            Matrix.scaleM(m, 0, POST_R, top - PLATE - bottom, POST_R);
            drawPart(puck, m, SISAL, true, OUTLINE, 0f);
            for (float y = bottom + 0.05f; y < top - PLATE - 0.02f; y += 0.075f) {
                float[] ring = pool(root);
                Matrix.translateM(ring, 0, TOWER_X, y, TOWER_Z);
                Matrix.scaleM(ring, 0, POST_R + 0.004f, POST_R + 0.004f, POST_R + 0.004f);
                drawPart(torus, ring, SISAL_DARK, true, 0f, 0f);
            }
            // 판: 위로 갈수록 색을 번갈아
            m = pool(root);
            Matrix.translateM(m, 0, platformX(k), top - PLATE, TOWER_Z);
            Matrix.scaleM(m, 0, PLATFORM_R, PLATE, PLATFORM_R);
            drawPart(puck, m, k % 2 == 0 ? MINT : PEACH, true, OUTLINE, 0f);
        }
        // 맨 위 방석
        ellipsoid(root, platformX(floors - 1), platformTop(floors - 1) + CUSHION - 0.06f, TOWER_Z, 0.3f, 0.06f, 0.3f, CREAM, true, OUTLINE);
        // 첫 판 바깥쪽에 매달린 털방울 장난감
        if (floors >= 2) {
            float hx = platformX(0) - 0.3f, hy = platformTop(0) - PLATE;
            m = pool(root);
            Matrix.translateM(m, 0, hx, hy, TOWER_Z + 0.15f);
            float swing = 8f * (float) Math.sin(time * 2.2);
            Matrix.rotateM(m, 0, swing, 0f, 0f, 1f);
            drawPart(toyString, m, LINE, false, 0f, 0f);
            ellipsoid(m, 0f, -0.2f, 0f, 0.06f, 0.06f, 0.06f, YARN, true, OUTLINE);
        }
        // 누를 자리(화면 좌표): 받침 아래 왼쪽과 꼭대기 오른쪽을 비춰 본다
        float[] lo = project(TOWER_X - STAGGER - PLATFORM_R, 0f, TOWER_Z);
        float[] hi = project(TOWER_X + STAGGER + PLATFORM_R, platformTop(floors - 1) + 0.1f, TOWER_Z);
        towerT = hi[1];
        towerR = hi[0];
        towerB = lo[1];
        towerL = lo[0];
    }

    private void drawTail(float[] torso) {
        float s = (float) Math.sin(tailPhase);
        float[] c = {
                0.10f, 0.12f, -0.24f,
                0.40f, 0.08f, -0.42f,
                0.62f + 0.03f * s, 0.36f, -0.40f,
                0.50f + 0.14f * s, 0.74f - 0.03f * Math.abs(s), -0.30f + 0.06f * s};
        // 달리면 꼬리가 뒤로 눕는다
        float[] runTip = {0.12f + 0.05f * s, 0.55f, -0.78f};
        for (int i = 0; i < 3; i++) c[9 + i] += (runTip[i] - c[9 + i]) * run;
        c[6] += (0.30f - c[6]) * run;
        int n = 16;
        float[] p = new float[n * 3], radii = new float[n];
        for (int i = 0; i < n; i++) {
            float t = i / (n - 1f), u = 1f - t;
            float b0 = u * u * u, b1 = 3 * u * u * t, b2 = 3 * u * t * t, b3 = t * t * t;
            for (int k = 0; k < 3; k++) p[3 * i + k] = b0 * c[k] + b1 * c[3 + k] + b2 * c[6 + k] + b3 * c[9 + k];
            radii[i] = 0.066f - 0.008f * t;
        }
        tail.update(Mesh3D.tubeData(p, radii, 10));
        drawPart(tail, torso, FUR, true, OUTLINE, 0f);
    }

    private void drawFeet(float[] cat) {
        for (int j = 0; j < 2; j++) {
            float step = run > 0.01f ? (float) Math.sin(time * 13 + j * Math.PI) : 0f;
            float x = j == 0 ? -0.16f : 0.16f;
            float z = 0.2f + step * 0.09f * run, y = 0.065f + Math.max(0f, step) * 0.05f * run;
            ellipsoid(cat, x, y, z, 0.12f, 0.07f, 0.13f, BELLY, true, OUTLINE);
        }
    }

    private void drawPaws(float[] torso) {
        for (int j = 0; j < 2; j++) {
            float step = run > 0.01f ? (float) Math.sin(time * 13 + j * Math.PI) : 0f;
            float x = j == 0 ? -0.42f : 0.42f;
            ellipsoid(torso, x, 0.44f, 0.12f - step * 0.07f * run, 0.09f, 0.076f, 0.09f, FUR, true, OUTLINE);
        }
    }

    private void drawSuit(float[] torso) {
        ellipsoid(torso, 0f, 0.56f, 0.21f, 0.14f, 0.17f, 0.12f, SHIRT, true, 0f);
        ellipsoid(torso, 0f, 0.50f, 0.305f, 0.035f, 0.10f, 0.03f, TIE, true, 0f);
        ellipsoid(torso, 0f, 0.61f, 0.285f, 0.03f, 0.03f, 0.03f, TIE, true, 0f);
        ellipsoid(torso, 0f, 0.28f, 0.325f, 0.02f, 0.02f, 0.02f, GOLD, true, 0f);
        ellipsoid(torso, 0f, 0.18f, 0.275f, 0.02f, 0.02f, 0.02f, GOLD, true, 0f);
    }

    private void drawBook(float[] torso) {
        float[] m = pool(torso);
        Matrix.translateM(m, 0, 0f, 0.36f, 0.38f);
        Matrix.rotateM(m, 0, -12f, 1f, 0f, 0f);
        drawPart(book, m, MINT, true, 0f, 0f);
        drawHull(bookLine, m);
        float[] spine = pool(m);
        Matrix.translateM(spine, 0, 0f, 0f, 0.027f);
        Matrix.scaleM(spine, 0, 0.008f, 0.165f, 0.004f); // 책 높이(0.34)의 절반
        drawPart(sphere, spine, LINE, false, 0f, 0f);
    }

    private void drawBowl(float[] ground) {
        float e = time - eatStart;
        float grow = Math.max(0.02f, Math.min(1f, Math.min(e, EAT - e) / 0.25f));
        float[] m = pool(ground);
        Matrix.translateM(m, 0, 0f, 0f, 0.68f);
        Matrix.scaleM(m, 0, 0.30f * grow, 0.30f * grow, 0.30f * grow);
        drawPart(bowl, m, MINT, true, OUTLINE * grow, 0f); // 작을 때 테두리만 남지 않게
        // 0.6초마다 한 알씩 먹는다
        int left = Math.max(0, Math.min(5, 5 - (int) ((e - 0.5f) / 0.6f)));
        float[][] spots = {{-0.36f, 0.44f, 0.05f}, {0.34f, 0.44f, -0.08f}, {-0.12f, 0.47f, 0.28f}, {0.16f, 0.47f, 0.26f}, {0.02f, 0.5f, -0.24f}};
        for (int i = 0; i < left; i++) {
            float[] k = pool(m);
            Matrix.translateM(k, 0, spots[i][0], spots[i][1], spots[i][2]);
            Matrix.scaleM(k, 0, 0.17f, 0.15f, 0.17f);
            drawPart(sphere, k, KIBBLE, true, 0f, 0f);
        }
    }

    private void drawDust(float[] ground) {
        float flow = (time * 3f) % 1f;
        for (int k = 0; k < 3; k++) {
            float t = (flow + k / 3f) % 1f;
            float r = (0.035f + 0.05f * t) * (1f - t) * run;
            if (r < 0.004f) continue;
            float x = (k - 1) * 0.12f;
            ellipsoid(ground, x, 0.05f + 0.1f * t, -0.35f - 0.45f * t, r, r, r, DUST, true, 0f);
        }
    }

    private void drawHead(float[] cat, float breathY) {
        float down = 0f, munch = 0f;
        if (eatStart >= 0) {
            float e = time - eatStart;
            down = smooth(e / 0.35f) * smooth((EAT - e) / 0.35f);
            munch = (float) Math.sin(time * 14) * down;
        }
        float[] head = pool(cat);
        Matrix.translateM(head, 0, 0f, 0.64f + (breathY - 1f) * 0.52f, 0.02f); // 목. 몸이 부풀면 머리도 올라간다
        Matrix.rotateM(head, 0, lookX * 16f, 0f, 1f, 0f);
        Matrix.rotateM(head, 0, -lookY * 9f + 24f * down + 4f * munch, 1f, 0f, 0f);
        Matrix.rotateM(head, 0, -lookX * 5f, 0f, 0f, 1f);
        Matrix.translateM(head, 0, 0f, 0.42f, 0.04f);

        float[] m = pool(head);
        Matrix.scaleM(m, 0, HA, HB, HC);
        drawPart(sphere, m, FUR, true, OUTLINE, HEAD_PULL * catScale);
        float[] hc = project(head[12], head[13], head[14]);
        headX = hc[0];
        headY = hc[1];
        headR = HA * catScale * focal / Math.max(0.1f, hc[2]);

        for (Mesh3D s : stripes) drawPart(s, head, STRIPE, true, 0f, 0f);
        drawEars(head);
        drawFace(head, down);
        if (stage == 1 || stage == 2) drawGlasses(head);
        if (stage == 3) drawCap(head);
    }

    private void drawEars(float[] head) {
        float twitch = twitchStart >= 0 ? (float) Math.sin((time - twitchStart) / 0.3f * Math.PI) * 14f : 0f;
        float flat = happy * 14f; // 쓰다듬으면 귀가 옆으로 눕는다
        for (int j = 0; j < 2; j++) {
            float side = j == 0 ? -1f : 1f;
            float angle = 18f + flat + ((j == 0) == twitchLeft ? twitch : 0f);
            float[] base = pool(head);
            Matrix.translateM(base, 0, side * 0.25f, 0.28f, -0.03f);
            Matrix.rotateM(base, 0, -side * angle, 0f, 0f, 1f);
            Matrix.rotateM(base, 0, -8f, 1f, 0f, 0f);
            float[] m = pool(base);
            Matrix.scaleM(m, 0, 0.15f, 0.36f, 0.075f);
            drawPart(cone, m, FUR, true, OUTLINE, 0f);
            float[] inner = pool(base);
            Matrix.translateM(inner, 0, 0f, 0.02f, 0.034f);
            Matrix.scaleM(inner, 0, 0.09f, 0.26f, 0.046f);
            drawPart(cone, inner, PINK, true, 0f, 0f);
        }
    }

    private void drawFace(float[] head, float eating) {
        if (happy > 0.5f) {
            for (Mesh3D h : happyEyes) drawPart(h, head, LINE, false, 0f, 0f);
        } else {
            float open = blinkOpen();
            for (int j = 0; j < 2; j++) {
                float u = (j == 0 ? -0.38f : 0.38f) + lookX * 0.06f, v = -0.05f + lookY * 0.05f;
                float[] p = onHead(u, v, 0f);
                float[] m = along(head, p);
                // 앞뒤로는 얇게: 옆에서 볼 때 머리 윤곽 밖으로 튀어나오지 않게
                Matrix.scaleM(m, 0, 0.054f, Math.max(0.006f, 0.07f * open), 0.016f);
                drawPart(sphere, m, LINE, false, 0f, 0f);
                if (open > 0.4f) {
                    float[] q = onHead(u + 0.045f, v + 0.07f, 0.012f);
                    float[] s = along(head, q);
                    Matrix.scaleM(s, 0, 0.017f, 0.017f, 0.008f);
                    drawPart(sphere, s, SHINE, false, 0f, 0f);
                }
            }
        }
        // 볼은 좋아하면 조금 커진다
        float blush = 1f + happy * 0.25f;
        for (int j = 0; j < 2; j++) {
            float[] m = along(head, onHead(j == 0 ? -0.71f : 0.71f, -0.38f, 0f));
            Matrix.scaleM(m, 0, 0.075f * blush, 0.042f * blush, 0.012f);
            drawPart(sphere, m, PINK, true, 0f, 0f);
        }
        float[] nose = along(head, onHead(0f, -0.333f, 0.004f));
        Matrix.scaleM(nose, 0, 0.036f, 0.024f, 0.022f);
        drawPart(sphere, nose, PINK, true, 0f, 0f);

        if (eating > 0.3f && Math.sin(time * 14) > -0.2) {
            // 오물오물: 입을 벌렸다 다문다
            float[] m = along(head, onHead(0f, -0.55f, 0f));
            Matrix.scaleM(m, 0, 0.042f, 0.046f, 0.016f);
            drawPart(sphere, m, MOUTH, false, 0f, 0f);
        } else {
            drawPart(mouth, head, LINE, false, 0f, 0f);
        }
    }

    private void drawGlasses(float[] head) {
        for (int j = 0; j < 2; j++) {
            float[] m = along(head, onHead(j == 0 ? -0.38f : 0.38f, -0.05f, 0.035f));
            Matrix.rotateM(m, 0, 90f, 1f, 0f, 0f); // 고리를 얼굴 쪽으로 세운다
            Matrix.scaleM(m, 0, 0.125f, 0.125f, 0.125f);
            drawPart(torus, m, LINE, false, 0f, 0f);
        }
        drawPart(bridge, head, LINE, false, 0f, 0f);
    }

    private void drawCap(float[] head) {
        float[] tilt = pool(head);
        Matrix.translateM(tilt, 0, 0f, 0.31f, -0.02f);
        Matrix.rotateM(tilt, 0, -10f, 1f, 0f, 0f);
        float[] m = pool(tilt);
        Matrix.scaleM(m, 0, 0.24f, 0.13f, 0.24f);
        drawPart(band, m, NAVY, true, OUTLINE, 0f);
        m = pool(tilt);
        Matrix.translateM(m, 0, 0f, 0.13f, 0f);
        Matrix.rotateM(m, 0, 45f, 0f, 1f, 0f);
        Matrix.rotateM(m, 0, -90f, 1f, 0f, 0f); // 판을 눕힌다
        drawPart(board, m, NAVY, true, 0f, 0f);
        drawHull(boardLine, m);
        // 술: 판 가운데에서 오른쪽 모서리로, 거기서 아래로
        ellipsoid(tilt, 0f, 0.16f, 0f, 0.03f, 0.015f, 0.03f, GOLD, true, 0f);
        drawPart(tassel, tilt, GOLD, true, 0f, 0f);
        ellipsoid(tilt, 0.455f, -0.07f, 0.02f, 0.032f, 0.04f, 0.032f, GOLD, true, 0f);
    }

    private void drawHearts(float[] root, float lift) {
        float k = (time - heartStart) / HEARTS;
        if (k < 0f || k > 1f) return;
        for (int j = 0; j < 2; j++) {
            float kk = Math.max(0f, Math.min(1f, k * 1.15f - j * 0.15f));
            if (kk <= 0f || kk >= 1f) continue;
            float s = 0.12f * catScale * (float) Math.sin(Math.PI * kk);
            float[] m = pool(root);
            Matrix.translateM(m, 0, catX + (j == 0 ? -0.5f : 0.55f) * catScale,
                    catY + lift + (1.3f + 0.55f * kk) * catScale, catZ + 0.15f * catScale);
            Matrix.rotateM(m, 0, (float) Math.sin(time * 3 + j) * 35f, 0f, 1f, 0f);
            Matrix.rotateM(m, 0, j == 0 ? 12f : -12f, 0f, 0f, 1f);
            Matrix.scaleM(m, 0, s, s, s);
            drawPart(heart, m, HEART, true, 0f, 0f);
            drawHull(heartLine, m);
        }
    }

    private static float smooth(float k) {
        k = Math.max(0f, Math.min(1f, k));
        return k * k * (3f - 2f * k);
    }

    // ---------------- 그리기 도우미 ----------------

    private void ellipsoid(float[] parent, float x, float y, float z, float rx, float ry, float rz, int color, boolean lit, float outline) {
        float[] m = pool(parent);
        Matrix.translateM(m, 0, x, y, z);
        Matrix.scaleM(m, 0, rx, ry, rz);
        drawPart(sphere, m, color, lit, outline, 0f);
    }

    // 머리 위 한 점(onHead 결과)으로 옮기고, 그 자리의 바깥쪽이 +z 가 되게 돌린 틀
    private float[] along(float[] head, float[] p) {
        float[] m = pool(head);
        Matrix.translateM(m, 0, p[0], p[1], p[2]);
        Matrix.rotateM(m, 0, (float) Math.toDegrees(Math.atan2(p[3], p[5])), 0f, 1f, 0f);
        Matrix.rotateM(m, 0, (float) -Math.toDegrees(Math.asin(Math.max(-1f, Math.min(1f, p[4])))), 1f, 0f, 0f);
        return m;
    }

    /**
     * 머리 타원체 앞쪽 겉면의 한 점과 그 자리 법선 {x, y, z, nx, ny, nz}. u, v 는 CatView 머리 그림 좌표를 머리 반지름(21)으로 나눈 값이다
     * (오른쪽, 위가 +). lift 만큼 겉면 밖으로 띄운다.
     */
    private static float[] onHead(float u, float v, float lift) {
        float w = (float) Math.sqrt(Math.max(0.02f, 1f - u * u - v * v));
        float x = u * HA, y = v * HB, z = w * HC;
        float nx = x / (HA * HA), ny = y / (HB * HB), nz = z / (HC * HC);
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= len;
        ny /= len;
        nz /= len;
        return new float[]{x + nx * lift, y + ny * lift, z + nz * lift, nx, ny, nz};
    }

    private static float[] onHead2d(float x2d, float y2d, float lift) {
        return onHead((x2d - 50f) / 21f, (42f - y2d) / 21f, lift);
    }

    // CatView 머리 그림 위의 2차 곡선들(q: x0 y0 cx cy x1 y1 [cx cy x1 y1 ...])을 머리 겉면에 붙인 점들
    private static float[] faceCurve(float[] q, int n, float lift) {
        int curves = (q.length - 2) / 4;
        float[] out = new float[(curves * (n - 1) + 1) * 3];
        int o = 0;
        for (int c = 0; c < curves; c++) {
            float x0 = q[4 * c], y0 = q[4 * c + 1], cx = q[4 * c + 2], cy = q[4 * c + 3], x1 = q[4 * c + 4], y1 = q[4 * c + 5];
            for (int i = c == 0 ? 0 : 1; i < n; i++) {
                float t = i / (n - 1f), u = 1f - t;
                float x = u * u * x0 + 2 * u * t * cx + t * t * x1, y = u * u * y0 + 2 * u * t * cy + t * t * y1;
                float[] p = onHead2d(x, y, lift);
                out[o++] = p[0];
                out[o++] = p[1];
                out[o++] = p[2];
            }
        }
        return out;
    }

    private static float[] same(int n, float r) {
        float[] a = new float[n];
        Arrays.fill(a, r);
        return a;
    }

    private void buildMeshes() {
        sphere = Mesh3D.sphere(24, 36);
        cone = Mesh3D.cone(16);
        disc = Mesh3D.disc(28);
        torus = Mesh3D.torus(0.1f, 10, 24);
        bowl = Mesh3D.bowl(24);
        band = Mesh3D.band(24);
        puck = Mesh3D.puck(24);
        heart = Mesh3D.heart(0.5f, 0f);
        heartLine = Mesh3D.heart(0.5f, 0.13f); // 하트는 0.12 배로 그리므로 테두리가 약 0.016
        board = Mesh3D.box(0.64f, 0.64f, 0.035f);
        boardLine = Mesh3D.box(0.64f + 2 * OUTLINE, 0.64f + 2 * OUTLINE, 0.035f + 2 * OUTLINE);
        book = Mesh3D.box(0.5f, 0.34f, 0.05f);
        bookLine = Mesh3D.box(0.5f + 2 * OUTLINE, 0.34f + 2 * OUTLINE, 0.05f + 2 * OUTLINE);
        float[] tailInit = new float[16 * 3];
        for (int i = 0; i < 16; i++) tailInit[3 * i + 1] = i * 0.05f;
        tail = Mesh3D.tube(tailInit, same(16, 0.06f), 10, true);
        float[] tp = {0f, 0.155f, 0f, 0.22f, 0.157f, 0f, 0.44f, 0.155f, 0f, 0.45f, 0.05f, 0.01f, 0.455f, -0.04f, 0.02f};
        tassel = Mesh3D.tube(tp, same(5, 0.012f), 6, false);
        toyString = Mesh3D.tube(new float[]{0f, 0f, 0f, 0f, -0.07f, 0f, 0f, -0.15f, 0f}, same(3, 0.006f), 5, false);

        // 이마 줄무늬 셋: CatView 의 (44,23)-(45,29), (50,21.5)-(50,28), (56,23)-(55,29)
        float[][] lines = {{44, 23, 45, 29}, {50, 21.5f, 50, 28}, {56, 23, 55, 29}};
        stripes = new Mesh3D[3];
        for (int i = 0; i < 3; i++) {
            float[] l = lines[i];
            float[] q = {l[0], l[1], (l[0] + l[2]) / 2, (l[1] + l[3]) / 2, l[2], l[3]};
            float[] p = faceCurve(q, 5, 0.004f);
            stripes[i] = Mesh3D.tube(p, same(p.length / 3, 0.02f), 6, false);
        }
        // 입: w 모양
        float[] mq = {46.5f, 52, 48.5f, 54, 50, 51.5f, 51.5f, 54, 53.5f, 52};
        float[] mp = faceCurve(mq, 7, 0.004f);
        mouth = Mesh3D.tube(mp, same(mp.length / 3, 0.011f), 6, false);
        // 좋아서 감은 ^^ 눈
        happyEyes = new Mesh3D[2];
        float[][] hq = {{39, 44, 42, 40, 45, 44}, {55, 44, 58, 40, 61, 44}};
        for (int i = 0; i < 2; i++) {
            float[] p = faceCurve(hq[i], 8, 0.008f);
            happyEyes[i] = Mesh3D.tube(p, same(p.length / 3, 0.014f), 6, false);
        }
        // 안경 코받침
        float[] bp = faceCurve(new float[]{47.8f, 43, 50, 42.6f, 52.2f, 43}, 5, 0.035f);
        bridge = Mesh3D.tube(bp, same(bp.length / 3, 0.0125f), 6, false);
    }

    // 장면마다 다시 쓰는 행렬 칸. parent 를 베껴서 준다(null 이면 단위 행렬).
    private float[] pool(float[] parent) {
        if (poolTop >= pool.length) {
            Log.w(TAG, "matrix pool exhausted");
            poolTop = pool.length - 1;
        }
        float[] m = pool[poolTop++];
        if (parent == null) Matrix.setIdentityM(m, 0);
        else System.arraycopy(parent, 0, m, 0, 16);
        return m;
    }

    // 세계 좌표 한 점이 화면 어디에 오는지 {x, y, 깊이}
    private float[] project(float x, float y, float z) {
        vec[0] = x;
        vec[1] = y;
        vec[2] = z;
        vec[3] = 1f;
        Matrix.multiplyMV(out, 0, viewProj, 0, vec, 0);
        float w = out[3];
        return new float[]{(out[0] / w + 1f) / 2f * viewWidth, (1f - out[1] / w) / 2f * viewHeight, w};
    }

    private void drawPart(Mesh3D mesh, float[] model, int color, boolean lit, float outline, float pull) {
        if (!Matrix.invertM(tmp, 0, model, 0)) return;
        Matrix.transposeM(normalM, 0, tmp, 0);
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0);
        GLES20.glUniformMatrix4fv(uNormal, 1, false, normalM, 0);

        GLES20.glCullFace(GLES20.GL_BACK);
        GLES20.glUniform1f(uOutline, 0f);
        GLES20.glUniform1f(uPull, 0f);
        GLES20.glUniform3f(uColor, r(color), g(color), b(color));
        GLES20.glUniform1f(uShade, lit ? 1f : 0f);
        mesh.draw(aPos, aNormal);

        if (outline > 0f) {
            // 테두리: 앞면을 버리고 부풀린 뒷면만 그린다
            GLES20.glCullFace(GLES20.GL_FRONT);
            GLES20.glUniform1f(uOutline, outline);
            GLES20.glUniform1f(uPull, pull);
            GLES20.glUniform3f(uColor, r(LINE), g(LINE), b(LINE));
            GLES20.glUniform1f(uShade, 0f);
            mesh.draw(aPos, aNormal);
        }
    }

    // 따로 만든 테두리용 껍데기(한 벌 큰 도형)의 뒷면만 테두리 색으로
    private void drawHull(Mesh3D hull, float[] model) {
        if (!Matrix.invertM(tmp, 0, model, 0)) return;
        Matrix.transposeM(normalM, 0, tmp, 0);
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0);
        GLES20.glUniformMatrix4fv(uNormal, 1, false, normalM, 0);
        GLES20.glCullFace(GLES20.GL_FRONT);
        GLES20.glUniform1f(uOutline, 0f);
        GLES20.glUniform1f(uPull, 0f);
        GLES20.glUniform3f(uColor, r(LINE), g(LINE), b(LINE));
        GLES20.glUniform1f(uShade, 0f);
        hull.draw(aPos, aNormal);
    }

    private static float r(int c) {
        return ((c >> 16) & 0xFF) / 255f;
    }

    private static float g(int c) {
        return ((c >> 8) & 0xFF) / 255f;
    }

    private static float b(int c) {
        return (c & 0xFF) / 255f;
    }

    private static int buildProgram() {
        int vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX), fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT);
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, vs);
        GLES20.glAttachShader(p, fs);
        GLES20.glLinkProgram(p);
        int[] ok = new int[1];
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0);
        // 실패하면 빈 화면으로 조용히 넘어가지 않고 이유를 남기고 멈춘다(시안 빌드라 바로 알아차리는 편이 낫다)
        if (ok[0] == 0) throw new IllegalStateException("셰이더 연결 실패: " + GLES20.glGetProgramInfoLog(p));
        return p;
    }

    private static int compile(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new IllegalStateException("셰이더 컴파일 실패: " + GLES20.glGetShaderInfoLog(s));
        return s;
    }

    /** 테두리가 덜 깨지게 4배 안티에일리어싱을 먼저 찾고, 안 되면 보통 화면으로. */
    private static final class ConfigChooser implements EGLConfigChooser {
        private static final int ES2 = 4; // EGL_OPENGL_ES2_BIT

        @Override
        public EGLConfig chooseConfig(EGL10 egl, EGLDisplay display) {
            int[][] tries = {
                    attribs(24, 4), attribs(16, 4), attribs(24, 0), attribs(16, 0),
                    {EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, ES2, EGL10.EGL_NONE}};
            EGLConfig[] configs = new EGLConfig[1];
            int[] num = new int[1];
            for (int[] a : tries) {
                if (egl.eglChooseConfig(display, a, configs, 1, num) && num[0] > 0) return configs[0];
            }
            throw new IllegalStateException("no EGL config");
        }

        private static int[] attribs(int depth, int samples) {
            if (samples > 0) {
                return new int[]{EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8,
                        EGL10.EGL_DEPTH_SIZE, depth, EGL10.EGL_RENDERABLE_TYPE, ES2,
                        EGL10.EGL_SAMPLE_BUFFERS, 1, EGL10.EGL_SAMPLES, samples, EGL10.EGL_NONE};
            }
            return new int[]{EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_DEPTH_SIZE, depth, EGL10.EGL_RENDERABLE_TYPE, ES2, EGL10.EGL_NONE};
        }
    }
}
