package com.nxtlock;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Vista previa a pantalla completa de un bootanimation.zip. Tocar la pantalla la cierra. */
public class BootPreviewActivity extends Activity {

    private volatile boolean stop;
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ImageView iv = new ImageView(this);
        iv.setBackgroundColor(0xFF000000);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setOnClickListener(v -> finish());
        setContentView(iv);
        iv.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        final String path = getIntent().getStringExtra("path");
        new Thread(() -> play(iv, new File(path)), "nxtlock-bootpreview").start();
    }

    @Override
    protected void onDestroy() {
        stop = true;
        super.onDestroy();
    }

    private static final class Part {
        int loops;
        int pause;
        String dir;
        List<String> frames = new ArrayList<>();
    }

    private void play(ImageView iv, File file) {
        try (ZipFile z = new ZipFile(file)) {
            ZipEntry desc = z.getEntry("desc.txt");
            if (desc == null) {
                return;
            }
            int fps = 30;
            List<Part> parts = new ArrayList<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(
                    z.getInputStream(desc)))) {
                String line;
                boolean first = true;
                while ((line = r.readLine()) != null) {
                    String[] t = line.trim().split("\\s+");
                    if (t[0].isEmpty()) {
                        continue;
                    }
                    if (first) {
                        first = false;
                        if (t.length >= 3) {
                            fps = Math.max(1, Math.min(120, Integer.parseInt(t[2])));
                        }
                    } else if ((t[0].equals("p") || t[0].equals("c")) && t.length >= 4) {
                        Part p = new Part();
                        p.loops = Integer.parseInt(t[1]);
                        p.pause = Integer.parseInt(t[2]);
                        p.dir = t[3];
                        parts.add(p);
                    }
                }
            }
            Enumeration<? extends ZipEntry> en = z.entries();
            while (en.hasMoreElements()) {
                String n = en.nextElement().getName();
                for (Part p : parts) {
                    if (n.startsWith(p.dir + "/") && (n.endsWith(".png") || n.endsWith(".jpg"))) {
                        p.frames.add(n);
                    }
                }
            }
            long frameMs = 1000L / fps;
            boolean forever = false;
            for (Part p : parts) {
                Collections.sort(p.frames);
                forever |= p.loops == 0;
            }
            int round = 0;
            do {
                for (Part p : parts) {
                    int loops = p.loops == 0 ? 1 : p.loops;
                    for (int l = 0; l < loops && !stop; l++) {
                        for (String f : p.frames) {
                            if (stop) {
                                return;
                            }
                            long t0 = System.currentTimeMillis();
                            Bitmap bmp;
                            try (java.io.InputStream in = z.getInputStream(z.getEntry(f))) {
                                bmp = BitmapFactory.decodeStream(in);
                            }
                            if (bmp != null) {
                                main.post(() -> iv.setImageBitmap(bmp));
                            }
                            long wait = frameMs - (System.currentTimeMillis() - t0);
                            if (wait > 0) {
                                Thread.sleep(wait);
                            }
                        }
                        if (p.pause > 0) {
                            Thread.sleep(p.pause * frameMs);
                        }
                    }
                }
                round++;
            } while (forever && !stop && round < 50);
        } catch (Exception ignored) {
            // La vista previa simplemente se detiene.
        }
    }
}
