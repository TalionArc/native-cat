package com.nativecat;

import android.graphics.Bitmap;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.opengl.Matrix;
import android.util.Log;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * 3D 캣타워 그림. 냥이 방의 CatTowerView 가 쓴다. 담당: 팀원 A
 * - 3D 냥이(Cat3DView)와 같은 셰이더, 같은 빛으로 그린다(밝은 면과 그늘 두 칸, 법선 쪽으로 부풀린 뒷면 테두리).
 * - 캣타워는 움직이지 않으니 GL 스레드를 계속 두지 않는다. 화면 밖 EGL 판(pbuffer)에 몇 배 크게 한 번 그려 읽어 오고,
 *   칸마다 평균 내 줄인 그림(Bitmap)을 돌려준다. 그래서 4배 안티에일리어싱이 없는 폰에서도 테두리가 매끈하다.
 * - 살짝 위(15도)에서 내려다본 직교 투영이라 판 윗면이 타원으로 보인다. 단위는 dp, 받침 바닥 가운데가 원점이다.
 * - 층 높이는 2D 그림(ItemArt.drawTower)처럼 가장 높은(TOWER_MAX_FLOORS) 캣타워가 뷰 높이에 꼭 차게 정한다.
 */
final class Tower3D {

    private static final String TAG = "Tower3D";

    // ItemArt 캣타워와 같은 색
    private static final int LINE = 0xFF4A3B32, WOOD = 0xFFD9A47A, SISAL = 0xFFEBD3A6, SISAL_DARK = 0xFFC9A574,
            MINT = 0xFF9EDFC8, PEACH = 0xFFF7C59F, CREAM = 0xFFFFF6E9, YARN = 0xFFF49AC1, YARN_DARK = 0xFFD9709E;

    private static final float TILT = 15f; // 내려다보는 각도(도). 3D 냥이 카메라가 바닥을 보는 각도와 비슷하다
    private static final float SIN = (float) Math.sin(Math.toRadians(TILT)), COS = (float) Math.cos(Math.toRadians(TILT));
    private static final float PAD = 2f, OUTLINE = 1.8f; // dp. 테두리 굵기는 2D 그림의 선 굵기와 같다
    private static final float CUSHION_SINK = 1.2f;      // 방석이 판에 묻히는 깊이
    private static final int MAX_SUPER = 4;              // 몇 배 크게 그려 줄일지(EGL 판 크기 한도 안에서)
    private static final long MAX_PIXELS = 4_000_000L;   // 크게 그린 판의 점 수 한도(읽어 오는 동안 이것의 8배 바이트를 쓴다)

    private Tower3D(Layout layout, int floors) {
        this.l = layout;
        this.floors = Math.max(1, Math.min(GameState.TOWER_MAX_FLOORS, floors));
    }

    /** 크기(dp)와 층 높이. 그리기와 topY 가 같이 쓴다. */
    private static final class Layout {
        final float width, height;
        final float baseR, baseH, plateR, plateH, postR, postX, postZ, cushionR, cushionH, shadowX, shadowZ;
        final float floor;  // 한 층 높이
        final float bottom; // 뷰 아래 끝의 화면 높이(원점 기준)

        Layout(int widthPx, int heightPx, float density) {
            width = widthPx / density;
            height = heightPx / density;
            float half = width / 2f;
            baseR = half - PAD - OUTLINE - 1f;
            baseH = 0.1f * width;
            plateR = baseR - 1.5f;
            plateH = 0.085f * width;
            postR = 0.1f * width;
            postX = 0.14f * width;
            postZ = -0.05f * width;
            cushionR = 0.35f * width;
            cushionH = 0.075f * width;
            shadowX = half - 0.6f;
            shadowZ = baseR + 11f; // 받침 테두리 앞으로 조금 나오게
            // 받침 앞 아래 끝(또는 그림자)부터 맨 위 방석 테두리까지가 가장 높은 캣타워일 때 뷰에 꼭 차게 한다
            float below = Math.max(baseR * SIN + OUTLINE, shadowZ * SIN) + 0.5f;
            float cushionUp = (cushionH - CUSHION_SINK) * COS
                    + (float) Math.hypot(cushionH * COS, cushionR * SIN) + OUTLINE + 0.5f;
            float rise = (height - 2f * PAD - below - cushionUp) / COS - baseH;
            floor = Math.max(plateH + 4f, rise / GameState.TOWER_MAX_FLOORS);
            bottom = -(below + PAD);
        }

        float plateTop(int k) {
            return baseH + (k + 1) * floor;
        }

        float cushionCenter(int floors) {
            return plateTop(floors - 1) + cushionH - CUSHION_SINK;
        }
    }

    /**
     * 냥이가 올라가 앉는 자리(뷰 좌표 y, px): 화면에 보이는 맨 위 방석 타원의 가운데 높이.
     * 내려다보면 방석 꼭대기 점은 타원 뒤쪽에 보여서, 거기에 발을 두면 냥이 그림자가 방석 뒤로 삐져나온다.
     */
    static float topY(int widthPx, int heightPx, float density, int floors) {
        Layout l = new Layout(widthPx, heightPx, density);
        int f = Math.max(1, Math.min(GameState.TOWER_MAX_FLOORS, floors));
        float screen = l.cushionCenter(f) * COS; // 원점 기준 화면 높이(dp)
        return (l.height - (screen - l.bottom)) * density;
    }

    /**
     * 캣타워 그림(미리 곱한 알파). 3D 로 그리지 못하면 null 이고, 부르는 쪽이 2D 로 그린다.
     * EGL 문맥이 없는 백그라운드 스레드에서 부른다(UI 스레드는 기다리게 되므로 안 된다).
     */
    static Bitmap render(int widthPx, int heightPx, float density, int floors) {
        if (widthPx <= 0 || heightPx <= 0) return null;
        EGLDisplay display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        int[] version = new int[2];
        if (display == EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(display, version, 0, version, 1)) {
            Log.w(TAG, "EGL 시작 실패");
            return null;
        }
        EGLContext context = EGL14.EGL_NO_CONTEXT;
        EGLSurface surface = EGL14.EGL_NO_SURFACE;
        try {
            EGLConfig config = pickConfig(display, 24);
            if (config == null) config = pickConfig(display, 16);
            if (config == null) {
                Log.w(TAG, "화면 밖 EGL 판 설정이 없음");
                return null;
            }
            context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT,
                    new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE}, 0);
            if (context == EGL14.EGL_NO_CONTEXT) return null;
            // 크게 그릴수록 테두리가 매끈하다. 판을 못 만들면 배수를 낮춘다.
            int scale = maxScale(display, config, widthPx, heightPx);
            for (; scale >= 1; scale--) {
                surface = EGL14.eglCreatePbufferSurface(display, config,
                        new int[]{EGL14.EGL_WIDTH, widthPx * scale, EGL14.EGL_HEIGHT, heightPx * scale, EGL14.EGL_NONE}, 0);
                if (surface == EGL14.EGL_NO_SURFACE) continue;
                if (EGL14.eglMakeCurrent(display, surface, surface, context)) break;
                EGL14.eglDestroySurface(display, surface);
                surface = EGL14.EGL_NO_SURFACE;
            }
            if (surface == EGL14.EGL_NO_SURFACE) {
                Log.w(TAG, "화면 밖 EGL 판을 못 만듦: " + EGL14.eglGetError());
                return null;
            }
            int sw = widthPx * scale, sh = heightPx * scale;
            new Tower3D(new Layout(widthPx, heightPx, density), floors).draw(sw, sh);
            return readBack(sw, sh, scale, widthPx, heightPx);
        } catch (RuntimeException e) {
            Log.e(TAG, "3D 캣타워를 그리지 못함", e);
            return null;
        } finally {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
            if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface);
            if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context);
            EGL14.eglReleaseThread();
            EGL14.eglTerminate(display);
        }
    }

    private static EGLConfig pickConfig(EGLDisplay display, int depth) {
        int[] attribs = {EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, depth, EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_NONE};
        EGLConfig[] configs = new EGLConfig[1];
        int[] num = new int[1];
        if (EGL14.eglChooseConfig(display, attribs, 0, configs, 0, 1, num, 0) && num[0] > 0) return configs[0];
        return null;
    }

    // EGL 판 크기 한도 안에서 가장 큰 배수(1 ~ MAX_SUPER)
    private static int maxScale(EGLDisplay display, EGLConfig config, int w, int h) {
        int maxW = configValue(display, config, EGL14.EGL_MAX_PBUFFER_WIDTH, 2048);
        int maxH = configValue(display, config, EGL14.EGL_MAX_PBUFFER_HEIGHT, 2048);
        long maxPixels = Math.min(MAX_PIXELS, configValue(display, config, EGL14.EGL_MAX_PBUFFER_PIXELS, Integer.MAX_VALUE));
        for (int s = MAX_SUPER; s > 1; s--) {
            if (w * s <= maxW && h * s <= maxH && (long) w * s * h * s <= maxPixels) return s;
        }
        return 1;
    }

    private static int configValue(EGLDisplay display, EGLConfig config, int attribute, int unknown) {
        int[] v = new int[1];
        return EGL14.eglGetConfigAttrib(display, config, attribute, v, 0) && v[0] > 0 ? v[0] : unknown;
    }

    // 크게 그린 판을 읽어 scale x scale 칸마다 평균 내 줄인다. GL 은 아래 줄부터 읽히므로 위아래를 뒤집는다.
    private static Bitmap readBack(int sw, int sh, int scale, int w, int h) {
        ByteBuffer buffer = ByteBuffer.allocateDirect(sw * sh * 4).order(ByteOrder.nativeOrder());
        GLES20.glReadPixels(0, 0, sw, sh, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buffer);
        int error = GLES20.glGetError();
        if (error != GLES20.GL_NO_ERROR) throw new IllegalStateException("판 읽기 실패: " + error);
        byte[] src = new byte[sw * sh * 4];
        buffer.position(0);
        buffer.get(src);
        byte[] dst = new byte[w * h * 4];
        int n = scale * scale;
        boolean drawn = false;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int r = 0, g = 0, b = 0, a = 0;
                for (int j = 0; j < scale; j++) {
                    int o = ((sh - 1 - (y * scale + j)) * sw + x * scale) * 4;
                    for (int i = 0; i < scale; i++, o += 4) {
                        r += src[o] & 0xFF;
                        g += src[o + 1] & 0xFF;
                        b += src[o + 2] & 0xFF;
                        a += src[o + 3] & 0xFF;
                    }
                }
                int d = (y * w + x) * 4;
                dst[d] = (byte) ((r + n / 2) / n);
                dst[d + 1] = (byte) ((g + n / 2) / n);
                dst[d + 2] = (byte) ((b + n / 2) / n);
                dst[d + 3] = (byte) ((a + n / 2) / n);
                if (a > 0) drawn = true;
            }
        }
        // 드라이버가 말없이 아무것도 안 그렸으면(다 투명) 2D 로 돌린다
        if (!drawn) throw new IllegalStateException("빈 그림");
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        bitmap.copyPixelsFromBuffer(ByteBuffer.wrap(dst));
        return bitmap;
    }

    // ---------------- 그리기 (EGL 문맥이 걸린 스레드) ----------------

    private final Layout l;
    private final int floors;
    private int aPos, aNormal, uModel, uNormal, uOutline, uPull, uColor, uShade, uAlpha;
    private Mesh3D wide, puck, band, sphere, torus, disc;
    private final float[] root = new float[16], tmp = new float[16], normalM = new float[16];
    private final float[][] pool = new float[8][16];

    private void draw(int sw, int sh) {
        int program = Cat3DView.buildProgram();
        aPos = GLES20.glGetAttribLocation(program, "aPos");
        aNormal = GLES20.glGetAttribLocation(program, "aNormal");
        uModel = GLES20.glGetUniformLocation(program, "uModel");
        uNormal = GLES20.glGetUniformLocation(program, "uNormal");
        uOutline = GLES20.glGetUniformLocation(program, "uOutline");
        uPull = GLES20.glGetUniformLocation(program, "uPull");
        uColor = GLES20.glGetUniformLocation(program, "uColor");
        uShade = GLES20.glGetUniformLocation(program, "uShade");
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha");
        wide = Mesh3D.puck(64); // 받침과 판은 커서 둘레를 잘게 나눈다
        puck = Mesh3D.puck(32);
        band = Mesh3D.band(32); // 기둥: 위아래 끝이 판에 묻히니 옆면만(둥근 모서리 그늘이 띠로 보이지 않게)
        sphere = Mesh3D.sphere(20, 40);
        torus = Mesh3D.torus(0.1f, 8, 24);
        disc = Mesh3D.disc(48);

        GLES20.glViewport(0, 0, sw, sh);
        GLES20.glClearColor(0f, 0f, 0f, 0f); // 투명: 냥이 방 바닥이 비친다
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glEnable(GLES20.GL_CULL_FACE);
        GLES20.glFrontFace(GLES20.GL_CCW);
        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glEnableVertexAttribArray(aNormal);

        // 직교 투영. 장면을 X 축으로 TILT 만큼 돌려 둔 틀(root)이 곧 눈 좌표라 빛과 카메라도 눈 좌표로 준다.
        float[] proj = new float[16];
        Matrix.orthoM(proj, 0, -l.width / 2f, l.width / 2f, l.bottom, l.bottom + l.height, -400f, 400f);
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "uViewProj"), 1, false, proj, 0);
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uEye"), 0f, 0f, 10000f); // 가장자리 밝히기용 보는 쪽
        float lx = -0.45f, ly = 0.85f, lz = 0.6f, len = (float) Math.sqrt(lx * lx + ly * ly + lz * lz); // Cat3DView 와 같은 빛
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uLight"), lx / len, ly / len, lz / len);
        GLES20.glUniform1f(uAlpha, 1f);
        Matrix.setIdentityM(root, 0);
        Matrix.rotateM(root, 0, TILT, 1f, 0f, 0f);

        drawShadow();
        float[] m = at(0f, 0f, 0f);
        Matrix.scaleM(m, 0, l.baseR, l.baseH, l.baseR);
        drawPart(wide, m, WOOD, true, OUTLINE); // 받침
        for (int k = 0; k < floors; k++) {
            float under = k == 0 ? l.baseH : l.plateTop(k - 1); // 아래 판(또는 받침) 윗면
            float plateBottom = l.plateTop(k) - l.plateH;
            drawPost(k % 2 == 0 ? -l.postX : l.postX, under, plateBottom);
            m = at(0f, plateBottom, 0f);
            Matrix.scaleM(m, 0, l.plateR, l.plateH, l.plateR);
            drawPart(wide, m, k % 2 == 0 ? MINT : PEACH, true, OUTLINE); // 판: 위로 갈수록 색을 번갈아
        }
        m = at(0f, l.cushionCenter(floors), 0f);
        Matrix.scaleM(m, 0, l.cushionR, l.cushionH, l.cushionR);
        drawPart(sphere, m, CREAM, true, OUTLINE); // 맨 위 방석
        if (floors >= 2) drawToy();
        GLES20.glFinish();
    }

    // 바닥 그림자: 받침보다 조금 넓은 옅은 타원(3D 냥이 그림자와 같은 진하기)
    private void drawShadow() {
        float[] m = at(0f, 0.2f, 0f);
        Matrix.scaleM(m, 0, l.shadowX, 1f, l.shadowZ);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA); // 미리 곱한 알파
        GLES20.glDepthMask(false);
        GLES20.glUniform1f(uAlpha, 0.16f);
        drawPart(disc, m, LINE, false, 0f);
        GLES20.glUniform1f(uAlpha, 1f);
        GLES20.glDepthMask(true);
        GLES20.glDisable(GLES20.GL_BLEND);
    }

    // 밧줄을 감은 기둥(층마다 왼쪽, 오른쪽을 번갈아). 위아래 끝은 판에 조금 묻는다.
    private void drawPost(float x, float under, float plateBottom) {
        float[] m = at(x, under - 0.5f, l.postZ);
        Matrix.scaleM(m, 0, l.postR, plateBottom - under + 1f, l.postR);
        drawPart(band, m, SISAL, true, OUTLINE);
        float step = Math.max(3f, 0.13f * l.floor), ring = l.postR + 0.35f;
        for (float y = under + step * 0.6f; y < plateBottom - step * 0.4f; y += step) {
            m = at(x, y, l.postZ);
            Matrix.scaleM(m, 0, ring, ring, ring);
            drawPart(torus, m, SISAL_DARK, true, 0f);
        }
    }

    // 첫 판 앞쪽 오른편에 매달린 털방울 장난감(작은 실뭉치)
    private void drawToy() {
        float x = 0.52f * l.plateR, z = 0.5f * l.plateR, top = l.plateTop(0) - l.plateH;
        float string = 0.32f * l.floor, ball = 0.085f * l.width;
        float[] m = at(x, top - string, z);
        Matrix.scaleM(m, 0, 0.45f, string + 0.5f, 0.45f);
        drawPart(puck, m, LINE, false, 0f);
        float cy = top - string - ball * 0.9f;
        m = at(x, cy, z);
        Matrix.scaleM(m, 0, ball, ball, ball);
        drawPart(sphere, m, YARN, true, OUTLINE * 0.8f);
        float[][] turns = {{25f, 1f, 0f, 0f}, {-40f, 0f, 0f, 1f}};
        for (float[] t : turns) {
            m = at(x, cy, z);
            Matrix.rotateM(m, 0, t[0], t[1], t[2], t[3]);
            Matrix.scaleM(m, 0, ball * 0.98f, ball * 0.98f, ball * 0.98f);
            drawPart(torus, m, YARN_DARK, true, 0f);
        }
    }

    // root 를 베껴 (x, y, z)로 옮긴 행렬(그릴 때마다 바로 쓰고 버리므로 몇 칸을 돌려 쓴다)
    private int poolNext;

    private float[] at(float x, float y, float z) {
        float[] m = pool[poolNext++ % pool.length];
        System.arraycopy(root, 0, m, 0, 16);
        Matrix.translateM(m, 0, x, y, z);
        return m;
    }

    private void drawPart(Mesh3D mesh, float[] model, int color, boolean lit, float outline) {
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
            GLES20.glUniform3f(uColor, r(LINE), g(LINE), b(LINE));
            GLES20.glUniform1f(uShade, 0f);
            mesh.draw(aPos, aNormal);
        }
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
}
