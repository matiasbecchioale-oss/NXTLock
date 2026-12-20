package com.nxtlock;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Display;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.EnumSet;

/**
 * Detecta los gestos de borde leyendo el panel táctil directamente ({@code getevent}, vía
 * Shizuku). No hay ventanas encima de la pantalla, así que nada bloquea a las apps; a cambio,
 * la app de detrás también recibe esos toques.
 */
public final class RawTouchDetector {

    private static final int SLOTS = 10;

    public static volatile String status = "Detenido";
    public static volatile boolean running;

    private final Context ctx;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final EdgeGestureEngine[] engines = new EdgeGestureEngine[4];
    private final EnumSet<EdgeStripView.Kind>[] kinds;
    private final Prefs prefs;
    private volatile boolean stop;
    private Process proc;
    private Thread thread;

    private final int[] zone = new int[SLOTS];
    private final float[] lastX = new float[SLOTS];
    private final float[] lastY = new float[SLOTS];

    public RawTouchDetector(Context ctx, Prefs prefs, EdgeStripView.Listener l,
                            EnumSet<EdgeStripView.Kind>[] kinds) {
        this.ctx = ctx;
        this.prefs = prefs;
        this.kinds = kinds;
        for (EdgeStripView.Edge e : EdgeStripView.Edge.values()) {
            EdgeGestureEngine g = new EdgeGestureEngine(ctx, e, l);
            g.setEnabledKinds(kinds[e.ordinal()]);
            g.setPassThrough(false);
            engines[e.ordinal()] = g;
        }
        java.util.Arrays.fill(zone, -2);
    }

    public void start() {
        stop = false;
        thread = new Thread(this::loop, "nxtlock-raw");
        thread.start();
    }

    public void stop() {
        stop = true;
        running = false;
        status = "Detenido";
        if (proc != null) {
            try {
                proc.destroy();
            } catch (Exception ignored) {
                // Ya había terminado.
            }
        }
        main.removeCallbacksAndMessages(null);
        for (EdgeGestureEngine e : engines) {
            e.release();
        }
    }

    // ------------------------------------------------------------------ lectura

    private void loop() {
        status = "Buscando el panel táctil…";
        ShizukuHelper.Result info = ShizukuHelper.exec("getevent -pl");
        String dev = null;
        int maxX = 0;
        int maxY = 0;
        String curDev = null;
        int cx = 0;
        int cy = 0;
        boolean direct = false;
        for (String line : (info.out == null ? "" : info.out).split("\n")) {
            String t = line.trim();
            if (t.startsWith("add device")) {
                if (curDev != null && direct && cx > 0 && cy > 0 && dev == null) {
                    dev = curDev;
                    maxX = cx;
                    maxY = cy;
                }
                curDev = t.substring(t.indexOf(':') + 1).trim();
                cx = 0;
                cy = 0;
                direct = false;
            } else if (t.contains("INPUT_PROP_DIRECT")) {
                direct = true;
            } else if (t.contains("ABS_MT_POSITION_X")) {
                cx = parseMax(t);
            } else if (t.contains("ABS_MT_POSITION_Y")) {
                cy = parseMax(t);
            }
        }
        if (dev == null && curDev != null && direct && cx > 0 && cy > 0) {
            dev = curDev;
            maxX = cx;
            maxY = cy;
        }
        if (dev == null) {
            status = "No se encontró el panel táctil";
            return;
        }
        try {
            proc = ShizukuHelper.spawn("getevent -l " + dev);
            running = true;
            status = "Activo: " + dev;
            readStream(maxX, maxY);
        } catch (Throwable e) {
            status = "Error: " + e;
        }
        running = false;
        if (!stop) {
            status = "Se detuvo la lectura";
        }
    }

    private static int parseMax(String line) {
        int i = line.indexOf("max ");
        if (i < 0) {
            return 0;
        }
        int j = i + 4;
        int k = j;
        while (k < line.length() && Character.isDigit(line.charAt(k))) {
            k++;
        }
        try {
            return Integer.parseInt(line.substring(j, k));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void readStream(int maxX, int maxY) throws Exception {
        final float[] x = new float[SLOTS];
        final float[] y = new float[SLOTS];
        final boolean[] active = new boolean[SLOTS];
        int slot = 0;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
            String line;
            while (!stop && (line = r.readLine()) != null) {
                String[] tok = line.trim().split("\\s+");
                if (tok.length < 3) {
                    continue;
                }
                String code = tok[tok.length - 2];
                String val = tok[tok.length - 1];
                switch (code) {
                    case "ABS_MT_SLOT":
                        slot = Math.max(0, Math.min(SLOTS - 1, hex(val)));
                        break;
                    case "ABS_MT_TRACKING_ID":
                        active[slot] = hex(val) != -1;
                        break;
                    case "ABS_MT_POSITION_X":
                        x[slot] = hex(val) / (float) maxX;
                        break;
                    case "ABS_MT_POSITION_Y":
                        y[slot] = hex(val) / (float) maxY;
                        break;
                    case "SYN_REPORT":
                        final float[] fx = x.clone();
                        final float[] fy = y.clone();
                        final boolean[] fa = active.clone();
                        final long t = SystemClock.uptimeMillis();
                        main.post(() -> process(fx, fy, fa, t));
                        break;
                    default:
                        break;
                }
            }
        }
    }

    private static int hex(String s) {
        try {
            return (int) Long.parseLong(s, 16);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ proceso (hilo principal)

    private void process(float[] fx, float[] fy, boolean[] active, long t) {
        if (stop) {
            return;
        }
        DisplayManager dm = (DisplayManager) ctx.getSystemService(Context.DISPLAY_SERVICE);
        Display d = dm.getDisplay(Display.DEFAULT_DISPLAY);
        DisplayMetrics m = new DisplayMetrics();
        d.getRealMetrics(m);
        int rot = d.getRotation();
        float w = m.widthPixels;
        float h = m.heightPixels;
        for (int s = 0; s < SLOTS; s++) {
            float sx;
            float sy;
            switch (rot) {
                case 1:
                    sx = fy[s] * w;
                    sy = (1f - fx[s]) * h;
                    break;
                case 2:
                    sx = (1f - fx[s]) * w;
                    sy = (1f - fy[s]) * h;
                    break;
                case 3:
                    sx = (1f - fy[s]) * w;
                    sy = fx[s] * h;
                    break;
                default:
                    sx = fx[s] * w;
                    sy = fy[s] * h;
                    break;
            }
            if (active[s]) {
                if (zone[s] == -2) {
                    zone[s] = classify(sx, sy, w, h, m.density);
                    if (zone[s] >= 0) {
                        engines[zone[s]].down(sx, sy, t);
                    }
                } else if (zone[s] >= 0) {
                    engines[zone[s]].move(sx, sy);
                }
                lastX[s] = sx;
                lastY[s] = sy;
            } else if (zone[s] != -2) {
                if (zone[s] >= 0) {
                    engines[zone[s]].up(lastX[s], lastY[s], t);
                }
                zone[s] = -2;
            }
        }
    }

    private int classify(float x, float y, float w, float h, float density) {
        float thick = (prefs.width() + prefs.margin()) * density;
        float len = prefs.stripLen() / 100f;
        int pos = prefs.stripPos();
        float vr = h * len;
        float vs = pos == 0 ? 0 : pos == 1 ? (h - vr) / 2f : h - vr;
        float hr = w * len;
        float hs = pos == 0 ? 0 : pos == 1 ? (w - hr) / 2f : w - hr;
        if (x < thick && y >= vs && y <= vs + vr && !kinds[0].isEmpty()) {
            return EdgeStripView.Edge.LEFT.ordinal();
        }
        if (x > w - thick && y >= vs && y <= vs + vr && !kinds[1].isEmpty()) {
            return EdgeStripView.Edge.RIGHT.ordinal();
        }
        if (y < thick && x >= hs && x <= hs + hr && !kinds[2].isEmpty()) {
            return EdgeStripView.Edge.TOP.ordinal();
        }
        if (y > h - thick && x >= hs && x <= hs + hr && !kinds[3].isEmpty()) {
            return EdgeStripView.Edge.BOTTOM.ordinal();
        }
        return -1;
    }
}
