package com.nativecat;

import android.opengl.GLES20;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

/**
 * 3D 냥이(Cat3DView, lab 시안 2)가 쓰는 도형 하나(꼭짓점마다 위치 xyz + 법선 xyz). 담당: 팀원 A
 * 삼각형은 밖에서 볼 때 반시계 방향으로 감는다. 테두리는 앞면을 버리고 법선 쪽으로 부풀린 뒷면으로 그리므로 감는 방향이 틀리면 테두리가 도형을 덮는다.
 */
public final class Mesh3D {

    private static final int STRIDE = 6 * 4;

    private float[] data;
    private final short[] index;
    private final boolean dynamic;
    private int vbo, ibo;   // GL 버퍼 이름. 0 이면 아직 GPU 에 안 올렸다
    private boolean dirty = true;
    private FloatBuffer fb; // 꼭짓점을 GPU 로 넘길 때 쓰는 버퍼(매 장면 바뀌는 꼬리는 이것을 다시 쓴다)

    private Mesh3D(float[] data, short[] index, boolean dynamic) {
        this.data = data;
        this.index = index;
        this.dynamic = dynamic;
    }

    /** 꼴이 매 장면 바뀌는 도형(꼬리)은 꼭짓점만 바꿔 넣는다. 꼭짓점 수는 같아야 한다. */
    public void update(float[] newData) {
        data = newData;
        dirty = true;
    }

    /** GL 화면이 새로 만들어지면 예전 버퍼 이름은 쓸모가 없다. 다음 그리기 때 다시 올린다. */
    public void forget() {
        vbo = 0;
        ibo = 0;
        dirty = true;
    }

    public void draw(int aPos, int aNormal) {
        if (vbo == 0) {
            int[] ids = new int[2];
            GLES20.glGenBuffers(2, ids, 0);
            vbo = ids[0];
            ibo = ids[1];
            ShortBuffer sb = ByteBuffer.allocateDirect(index.length * 2).order(ByteOrder.nativeOrder()).asShortBuffer();
            sb.put(index).position(0);
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo);
            GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, index.length * 2, sb, GLES20.GL_STATIC_DRAW);
            dirty = true;
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        if (dirty) {
            if (fb == null || fb.capacity() != data.length) {
                fb = ByteBuffer.allocateDirect(data.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            }
            fb.clear();
            fb.put(data).position(0);
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.length * 4, fb,
                    dynamic ? GLES20.GL_DYNAMIC_DRAW : GLES20.GL_STATIC_DRAW);
            dirty = false;
        }
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE, 0);
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, STRIDE, 12);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, index.length, GLES20.GL_UNSIGNED_SHORT, 0);
    }

    // ---------------- 도형 만들기 ----------------

    /** 반지름 1, 가운데가 원점인 구. */
    public static Mesh3D sphere(int rings, int segments) {
        float[] r = new float[rings + 1], y = new float[rings + 1];
        for (int i = 0; i <= rings; i++) {
            double phi = Math.PI * i / rings;   // 아래 극에서 위 극으로
            r[i] = (float) Math.sin(phi);
            y[i] = (float) -Math.cos(phi);
        }
        return lathe(r, y, r, y, segments); // 구는 위치가 곧 법선이다
    }

    /**
     * 옆모습 선(r, y)을 y 축 둘레로 돌려 만든 도형. 선은 바깥 면을 아래에서 위로 따라가게 준다(안쪽 면이면 위에서 아래로).
     * nr, ny 가 null 이면 선의 기울기로 법선을 구한다.
     */
    public static Mesh3D lathe(float[] r, float[] y, float[] nr, float[] ny, int segments) {
        int n = r.length;
        if (nr == null) {
            nr = new float[n];
            ny = new float[n];
            for (int i = 0; i < n; i++) {
                int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
                float dr = r[b] - r[a], dy = y[b] - y[a];
                float len = (float) Math.sqrt(dr * dr + dy * dy);
                nr[i] = dy / len;
                ny[i] = -dr / len;
            }
        }
        int cols = segments + 1;
        float[] data = new float[n * cols * 6];
        int k = 0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < cols; j++) {
                double th = 2 * Math.PI * j / segments;
                float c = (float) Math.cos(th), s = (float) Math.sin(th);
                data[k++] = r[i] * c;
                data[k++] = y[i];
                data[k++] = r[i] * s;
                data[k++] = nr[i] * c;
                data[k++] = ny[i];
                data[k++] = nr[i] * s;
            }
        }
        short[] index = new short[(n - 1) * segments * 6];
        k = 0;
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < segments; j++) {
                short a = (short) (i * cols + j), b = (short) (a + 1), c = (short) (a + cols), d = (short) (c + 1);
                // 각도가 늘면 +z 쪽으로 돈다. 밖에서 보면 (a, c, b), (b, c, d) 가 반시계다
                index[k++] = a; index[k++] = c; index[k++] = b;
                index[k++] = b; index[k++] = c; index[k++] = d;
            }
        }
        return new Mesh3D(data, index, false);
    }

    /** 바닥 반지름 1, 높이 1, 끝이 살짝 둥근 원뿔(귀). 밑면은 머리에 묻히므로 막지 않는다. */
    public static Mesh3D cone(int segments) {
        float[] r = {1f, 0.86f, 0.62f, 0.36f, 0.14f, 0f};
        float[] y = {0f, 0.2f, 0.45f, 0.7f, 0.9f, 1f};
        return lathe(r, y, null, null, segments);
    }

    /** 위를 보는 반지름 1 원판(그림자). */
    public static Mesh3D disc(int segments) {
        return lathe(new float[]{1f, 0f}, new float[]{0f, 0f}, new float[]{0f, 0f}, new float[]{1f, 1f}, segments);
    }

    /** y 축 둘레 고리. 고리 반지름 1, 관 반지름 tube(안경테). */
    public static Mesh3D torus(float tube, int rings, int segments) {
        float[] r = new float[rings + 1], y = new float[rings + 1], nr = new float[rings + 1], ny = new float[rings + 1];
        for (int i = 0; i <= rings; i++) {
            double phi = -Math.PI + 2 * Math.PI * i / rings; // 안쪽에서 시작해 아래, 바깥, 위로 한 바퀴
            nr[i] = (float) Math.cos(phi);
            ny[i] = (float) Math.sin(phi);
            r[i] = 1f + tube * nr[i];
            y[i] = tube * ny[i];
        }
        return lathe(r, y, nr, ny, segments);
    }

    /** 사료 그릇. 바닥이 y=0, 바깥 반지름 1. */
    public static Mesh3D bowl(int segments) {
        float[] r = {0f, 0.6f, 0.86f, 1f, 1f, 0.9f, 0.8f, 0.55f, 0f};
        float[] y = {0f, 0f, 0.2f, 0.5f, 0.56f, 0.56f, 0.3f, 0.2f, 0.2f};
        return lathe(r, y, null, null, segments);
    }

    /** 모서리가 둥근 납작 원기둥(캣타워 받침, 판, 기둥). 바닥 y=0, 높이 1, 반지름 1. */
    public static Mesh3D puck(int segments) {
        float[] r = {0f, 0.97f, 1f, 1f, 0.97f, 0f};
        float[] y = {0f, 0f, 0.25f, 0.75f, 1f, 1f};
        return lathe(r, y, null, null, segments);
    }

    /** 옆면이 y 축과 나란한 원기둥(학사모 띠). 높이 1, 반지름 1, 위아래는 열려 있다. */
    public static Mesh3D band(int segments) {
        return lathe(new float[]{1f, 1f}, new float[]{0f, 1f}, new float[]{1f, 1f}, new float[]{0f, 0f}, segments);
    }

    /**
     * 반시계로 도는 볼록하거나 가운데에서 다 보이는 평면 모양(xy)을 z 쪽으로 depth 만큼 두께를 준 도형(하트, 학사모 판, 책).
     * 앞뒤 면은 cx, cy 를 가운데로 부채꼴로 나눈다.
     */
    public static Mesh3D extrude(float[] xy, float cx, float cy, float depth) {
        return extrude(xy, cx, cy, depth, true);
    }

    /** front 가 false 면 앞면을 빼고 만든다(테두리 껍데기: 앞면은 어차피 안 그리고, 오목한 곳에서 접힌 앞면이 도형을 가린다). */
    public static Mesh3D extrude(float[] xy, float cx, float cy, float depth, boolean front) {
        int n = xy.length / 2;
        float h = depth / 2f;
        // 앞면(가운데 + n), 뒷면(가운데 + n), 옆면(모서리마다 4)
        float[] data = new float[((n + 1) * 2 + n * 4) * 6];
        short[] index = new short[n * 3 * 2 + n * 6];
        int v = 0, k = 0;
        for (int side = 0; side < 2; side++) {
            float z = side == 0 ? h : -h, nz = side == 0 ? 1f : -1f;
            if (side == 0 && !front) z = -h; // 앞면 자리를 뒷면에 겹쳐 둔다(같은 자리라 앞을 보는 쪽은 버려진다)
            int base = v / 6;
            v = put(data, v, cx, cy, z, 0, 0, nz);
            for (int i = 0; i < n; i++) v = put(data, v, xy[2 * i], xy[2 * i + 1], z, 0, 0, nz);
            for (int i = 0; i < n; i++) {
                short c = (short) base, a = (short) (base + 1 + i), b = (short) (base + 1 + (i + 1) % n);
                index[k++] = c;
                if (side == 0) { index[k++] = a; index[k++] = b; } else { index[k++] = b; index[k++] = a; }
            }
        }
        for (int i = 0; i < n; i++) {
            float x0 = xy[2 * i], y0 = xy[2 * i + 1], x1 = xy[2 * ((i + 1) % n)], y1 = xy[2 * ((i + 1) % n) + 1];
            float dx = x1 - x0, dy = y1 - y0, len = (float) Math.sqrt(dx * dx + dy * dy);
            float nx = dy / len, ny = -dx / len; // 반시계 모양의 바깥쪽
            int base = v / 6;
            v = put(data, v, x0, y0, h, nx, ny, 0);  // 앞 i
            v = put(data, v, x1, y1, h, nx, ny, 0);  // 앞 i+1
            v = put(data, v, x0, y0, -h, nx, ny, 0); // 뒤 i
            v = put(data, v, x1, y1, -h, nx, ny, 0); // 뒤 i+1
            short fi = (short) base, fj = (short) (base + 1), bi = (short) (base + 2), bj = (short) (base + 3);
            index[k++] = bi; index[k++] = bj; index[k++] = fj;
            index[k++] = bi; index[k++] = fj; index[k++] = fi;
        }
        return new Mesh3D(data, index, false);
    }

    private static int put(float[] d, int v, float x, float y, float z, float nx, float ny, float nz) {
        d[v++] = x; d[v++] = y; d[v++] = z;
        d[v++] = nx; d[v++] = ny; d[v++] = nz;
        return v;
    }

    /**
     * 하트 모양(가로 약 2, 세로 약 2, 가운데가 원점). grow 가 0 보다 크면 그만큼 사방으로 키운 테두리용 하트다.
     * 납작한 도형은 면마다 법선이 달라 부풀리면 테두리가 끊기므로, 테두리는 이렇게 한 벌 크게 만들어 뒷면만 그린다.
     */
    public static Mesh3D heart(float depth, float grow) {
        int n = 40;
        float[] xy = new float[n * 2];
        for (int i = 0; i < n; i++) {
            double t = 2 * Math.PI * i / n;
            double x = 16 * Math.pow(Math.sin(t), 3);
            double y = 13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t);
            // 이 식은 t 가 늘면 시계 방향이라 x 를 뒤집어 반시계로 만든다
            xy[2 * i] = (float) (-x / 16.5);
            xy[2 * i + 1] = (float) (y / 16.5 + 0.1);
        }
        if (grow <= 0f) return extrude(xy, 0f, 0f, depth, true);
        float[] hull = offset(xy, grow);
        // 위쪽 홈은 틈이 아주 좁아서 홈 벽 꼭짓점이 가운데 선(x=0)을 넘어 반대편으로 밀린다. 넘어간 것은 가운데 선에 세운다.
        for (int i = 0; i < n; i++) {
            if (xy[2 * i] != 0f && Math.signum(hull[2 * i]) != Math.signum(xy[2 * i])) hull[2 * i] = 0f;
        }
        return extrude(hull, 0f, 0f, depth + 2f * grow, false);
    }

    // 반시계 모양의 꼭짓점을 이웃 두 변의 바깥쪽 평균 방향으로 d 만큼 민다
    private static float[] offset(float[] xy, float d) {
        int n = xy.length / 2;
        float[] out = new float[xy.length];
        for (int i = 0; i < n; i++) {
            int a = (i + n - 1) % n, b = (i + 1) % n;
            float e1x = xy[2 * i] - xy[2 * a], e1y = xy[2 * i + 1] - xy[2 * a + 1];
            float e2x = xy[2 * b] - xy[2 * i], e2y = xy[2 * b + 1] - xy[2 * i + 1];
            float l1 = (float) Math.hypot(e1x, e1y), l2 = (float) Math.hypot(e2x, e2y);
            float nx = e1y / l1 + e2y / l2, ny = -e1x / l1 - e2x / l2;
            float len = (float) Math.hypot(nx, ny);
            if (len < 1e-5f) { nx = e2y / l2; ny = -e2x / l2; len = 1f; }
            out[2 * i] = xy[2 * i] + nx / len * d;
            out[2 * i + 1] = xy[2 * i + 1] + ny / len * d;
        }
        return out;
    }

    /** 가로 w, 세로 h 직사각형 판(가운데가 원점). */
    public static Mesh3D box(float w, float h, float depth) {
        float x = w / 2f, y = h / 2f;
        return extrude(new float[]{-x, -y, x, -y, x, y, -x, y}, 0f, 0f, depth);
    }

    // ---------------- 관(꼬리, 입, 줄무늬) ----------------

    /** 점 count 개를 잇는 관. 꼴이 매번 바뀌면 tubeData 로 꼭짓점만 다시 만든다. 양 끝은 반구로 막는다. */
    public static Mesh3D tube(float[] points, float[] radii, int sides, boolean dynamic) {
        int count = points.length / 3;
        int rings = count + 2 * CAP;
        short[] index = new short[(rings - 1) * sides * 6];
        int cols = sides + 1, k = 0;
        for (int i = 0; i < rings - 1; i++) {
            for (int j = 0; j < sides; j++) {
                short a = (short) (i * cols + j), b = (short) (a + 1), c = (short) (a + cols), d = (short) (c + 1);
                // 고리를 도는 방향이 B = T x N 쪽이라 lathe 와 반대로 감는다
                index[k++] = a; index[k++] = b; index[k++] = c;
                index[k++] = b; index[k++] = d; index[k++] = c;
            }
        }
        return new Mesh3D(tubeData(points, radii, sides), index, dynamic);
    }

    private static final int CAP = 3; // 끝 반구를 이루는 고리 수

    public static float[] tubeData(float[] p, float[] radii, int sides) {
        int count = p.length / 3;
        int rings = count + 2 * CAP, cols = sides + 1;
        float[] data = new float[rings * cols * 6];
        // 점마다 진행 방향 T 와, 비틀리지 않게 앞 고리에서 이어 받는 N
        float[] t = new float[count * 3], nn = new float[count * 3];
        for (int i = 0; i < count; i++) {
            int a = Math.max(0, i - 1), b = Math.min(count - 1, i + 1);
            float tx = p[3 * b] - p[3 * a], ty = p[3 * b + 1] - p[3 * a + 1], tz = p[3 * b + 2] - p[3 * a + 2];
            float len = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            t[3 * i] = tx / len; t[3 * i + 1] = ty / len; t[3 * i + 2] = tz / len;
        }
        // 처음 N: T 와 가장 덜 나란한 축에서 T 성분을 뺀다
        float[] up = Math.abs(t[1]) < 0.9f ? new float[]{0, 1, 0} : new float[]{1, 0, 0};
        float[] prev = orthoNormal(up, t, 0);
        for (int i = 0; i < count; i++) {
            float[] n = orthoNormal(prev, t, 3 * i);
            nn[3 * i] = n[0]; nn[3 * i + 1] = n[1]; nn[3 * i + 2] = n[2];
            prev = n;
        }
        int v = 0;
        for (int ring = 0; ring < rings; ring++) {
            int i;
            float along, scale, tilt; // 끝 반구: 점에서 T 쪽으로 밀고, 반지름을 줄이고, 법선을 T 쪽으로 기울인다
            if (ring < CAP) {
                i = 0;
                double beta = -Math.PI / 2 * (CAP - ring) / CAP;
                along = (float) Math.sin(beta);
                scale = (float) Math.cos(beta);
                tilt = along;
            } else if (ring >= CAP + count) {
                i = count - 1;
                double beta = Math.PI / 2 * (ring - CAP - count + 1) / CAP;
                along = (float) Math.sin(beta);
                scale = (float) Math.cos(beta);
                tilt = along;
            } else {
                i = ring - CAP;
                along = 0f;
                scale = 1f;
                tilt = 0f;
            }
            float r = radii[i];
            float tx = t[3 * i], ty = t[3 * i + 1], tz = t[3 * i + 2];
            float nx = nn[3 * i], ny = nn[3 * i + 1], nz = nn[3 * i + 2];
            float bx = ty * nz - tz * ny, by = tz * nx - tx * nz, bz = tx * ny - ty * nx; // B = T x N
            float cx = p[3 * i] + tx * r * along, cy = p[3 * i + 1] + ty * r * along, cz = p[3 * i + 2] + tz * r * along;
            for (int j = 0; j <= sides; j++) {
                double a = 2 * Math.PI * j / sides;
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                float ox = ca * nx + sa * bx, oy = ca * ny + sa * by, oz = ca * nz + sa * bz;
                data[v++] = cx + ox * r * scale;
                data[v++] = cy + oy * r * scale;
                data[v++] = cz + oz * r * scale;
                data[v++] = ox * scale + tx * tilt;
                data[v++] = oy * scale + ty * tilt;
                data[v++] = oz * scale + tz * tilt;
            }
        }
        return data;
    }

    // v 에서 t[o..o+2] 성분을 빼고 길이를 1 로
    private static float[] orthoNormal(float[] v, float[] t, int o) {
        float d = v[0] * t[o] + v[1] * t[o + 1] + v[2] * t[o + 2];
        float x = v[0] - d * t[o], y = v[1] - d * t[o + 1], z = v[2] - d * t[o + 2];
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        if (len < 1e-5f) return new float[]{1, 0, 0};
        return new float[]{x / len, y / len, z / len};
    }
}
