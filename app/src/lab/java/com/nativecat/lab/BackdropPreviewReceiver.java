package com.nativecat.lab;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;

import com.nativecat.backdrop.Backdrop;
import com.nativecat.backdrop.Stage;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;

import dalvik.system.DexClassLoader;

/**
 * 배경 시안 미리 보기(lab 빌드 전용). 앱을 다시 빌드하지 않고 배경 코드를 폰에서 바로 그려 본다.
 * 컴퓨터에서 배경 클래스 하나를 dex 로 만들어 앱 바깥 파일 칸(getExternalFilesDir("preview"))에 올리고 이 수신기를 부르면,
 * 그 클래스를 불러 실제 안드로이드 Canvas 로 그린 PNG 를 같은 칸에 남긴다. 결과는 am broadcast 의 data 로 돌려준다.
 *
 * adb shell am broadcast -f 0x20 -n com.nativecat.lab/com.nativecat.lab.BackdropPreviewReceiver
 *     --es dex 파일.dex --es cls com.nativecat.backdrop.ModernBackdrop --es out 이름
 *     --es specs "portrait,1080,1920,2.625,540,1077,656,0,0;thumb,168,168,0,0,0,0,0,1"
 * specs 한 칸: 이름,w,h,u,catX,feetY,catH,wide(0/1),thumb(0/1). thumb 이 1이면 Stage.thumb(w)를 쓴다.
 */
public class BackdropPreviewReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        File dir = context.getExternalFilesDir("preview");
        String out = intent.getStringExtra("out");
        StringBuilder report = new StringBuilder();
        File code = null;
        try {
            File src = new File(dir, intent.getStringExtra("dex"));
            // 안드로이드 14부터는 불러올 dex 가 읽기 전용이어야 한다
            code = new File(context.getCodeCacheDir(), "preview_" + SystemClock.elapsedRealtimeNanos() + ".dex");
            copy(src, code);
            if (!code.setReadOnly()) throw new IllegalStateException("dex 를 읽기 전용으로 못 바꿈");
            String cls = intent.getStringExtra("cls");
            DexClassLoader loader = new ThemeLoader(code.getPath(), context.getClassLoader(), cls);
            Backdrop backdrop = (Backdrop) loader.loadClass(cls).getDeclaredConstructor().newInstance();
            for (String spec : intent.getStringExtra("specs").split(";")) {
                String[] f = spec.split(",");
                int w = Integer.parseInt(f[1]), h = Integer.parseInt(f[2]);
                Stage stage = "1".equals(f[8]) ? Stage.thumb(w)
                        : new Stage(w, h, Float.parseFloat(f[3]), Float.parseFloat(f[4]), Float.parseFloat(f[5]),
                        Float.parseFloat(f[6]), "1".equals(f[7]), false);
                Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                long start = SystemClock.uptimeMillis();
                backdrop.draw(new Canvas(bm), stage);
                long took = SystemClock.uptimeMillis() - start;
                try (OutputStream os = new FileOutputStream(new File(dir, out + "_" + f[0] + ".png"))) {
                    bm.compress(Bitmap.CompressFormat.PNG, 100, os);
                }
                report.append(f[0]).append(' ').append(took).append("ms; ");
            }
            report.append("dark top ").append(backdrop.darkTop()).append(", dark bottom ").append(backdrop.darkBottom())
                    .append(", base #").append(Integer.toHexString(backdrop.baseColor()));
            setResultData("ok " + report);
        } catch (Throwable e) {
            StringWriter trace = new StringWriter();
            e.printStackTrace(new PrintWriter(trace));
            try (OutputStream os = new FileOutputStream(new File(dir, out + ".err"))) {
                os.write(trace.toString().getBytes("UTF-8"));
            } catch (Exception ignored) {
                // 오류 파일을 못 써도 결과 글에는 남긴다
            }
            setResultData("error " + e);
        } finally {
            if (code != null) {
                //noinspection ResultOfMethodCallIgnored
                code.delete();
            }
        }
    }

    /**
     * 보낸 배경 클래스(와 그 안쪽 클래스)만 dex 에서 먼저 찾는다. 보통 클래스 로더는 부모(이 앱) 것을 먼저 써서,
     * 앱에 이미 들어 있는 배경을 고쳐 보내면 옛 그림이 나온다. Backdrop, Stage 같은 나머지는 앱 것을 쓴다.
     */
    private static final class ThemeLoader extends DexClassLoader {
        private final String target;

        ThemeLoader(String dexPath, ClassLoader parent, String target) {
            super(dexPath, null, null, parent);
            this.target = target;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.equals(target) && !name.startsWith(target + "$")) return super.loadClass(name, resolve);
            synchronized (this) {
                Class<?> c = findLoadedClass(name);
                if (c != null) return c;
                try {
                    return findClass(name);
                } catch (ClassNotFoundException e) {
                    return super.loadClass(name, resolve);
                }
            }
        }
    }

    private static void copy(File from, File to) throws Exception {
        try (InputStream in = new FileInputStream(from); OutputStream os = new FileOutputStream(to)) {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
        }
    }
}
