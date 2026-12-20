package com.nxtlock;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.telephony.TelephonyManager;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;

/**
 * Íconos propios de Wi-Fi, señal móvil y batería dibujados sobre la barra de estado con varios
 * estilos. Se pueden ocultar los originales con la lista negra del sistema.
 */
public final class StatusIconsOverlay {

    public static final String K_ON = "ic_on";
    public static final String K_STYLE = "ic_style";
    public static final String K_COLOR = "ic_color";
    public static final String K_WIFI = "ic_wifi";
    public static final String K_SIGNAL = "ic_signal";
    public static final String K_BATT = "ic_batt";
    public static final String K_OFFSET = "ic_offset";
    public static final String K_HIDE = "ic_hide_orig";
    public static final String K_SIZE = "ic_size";

    public static final String[] STYLES = {"Barras", "Puntos", "Arcos y anillo", "Sólido"};

    private final Context ctx;
    private final WindowManager wm;
    private final Prefs prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout row;
    private IconView wifi;
    private IconView signal;
    private IconView battery;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            update();
            handler.postDelayed(this, 3000);
        }
    };

    public StatusIconsOverlay(Context ctx, WindowManager wm, Prefs prefs) {
        this.ctx = ctx;
        this.wm = wm;
        this.prefs = prefs;
    }

    public void apply(boolean visible) {
        hide();
        if (!visible || !prefs.b(K_ON, false)) {
            return;
        }
        float d = ctx.getResources().getDisplayMetrics().density;
        int style = prefs.i(K_STYLE, 0);
        int color = prefs.i(K_COLOR, 0xFFFFFFFF);
        int size = Math.round(prefs.i(K_SIZE, 16) * d);

        row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Math.round(6 * d), 0, Math.round(6 * d), 0);
        if (prefs.b(K_WIFI, true)) {
            wifi = new IconView(ctx, IconView.WIFI, style, color);
            row.addView(wifi, new LinearLayout.LayoutParams(size, size));
            space(d);
        }
        if (prefs.b(K_SIGNAL, true)) {
            signal = new IconView(ctx, IconView.SIGNAL, style, color);
            row.addView(signal, new LinearLayout.LayoutParams(size, size));
            space(d);
        }
        if (prefs.b(K_BATT, true)) {
            battery = new IconView(ctx, IconView.BATTERY, style, color);
            row.addView(battery, new LinearLayout.LayoutParams(Math.round(size * 1.5f), size));
        }

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, ClockOverlay.statusBarHeight(ctx),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.RIGHT;
        lp.x = Math.round(prefs.i(K_OFFSET, 12) * d);
        lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        lp.setTitle("NXTLock-icons");
        try {
            wm.addView(row, lp);
            handler.post(tick);
        } catch (Exception e) {
            row = null;
        }
    }

    private void space(float d) {
        row.addView(new View(ctx), new LinearLayout.LayoutParams(Math.round(6 * d), 1));
    }

    public void hide() {
        handler.removeCallbacks(tick);
        if (row != null) {
            try {
                wm.removeView(row);
            } catch (Exception ignored) {
                // Ya no estaba.
            }
        }
        row = null;
        wifi = null;
        signal = null;
        battery = null;
    }

    private void update() {
        ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(
                Context.CONNECTIVITY_SERVICE);
        boolean onWifi = false;
        boolean onCell = false;
        if (cm != null) {
            Network n = cm.getActiveNetwork();
            NetworkCapabilities nc = n == null ? null : cm.getNetworkCapabilities(n);
            if (nc != null) {
                onWifi = nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
                onCell = nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
            }
        }
        if (wifi != null) {
            int level = -1;
            WifiManager wm2 = (WifiManager) ctx.getApplicationContext().getSystemService(
                    Context.WIFI_SERVICE);
            try {
                WifiInfo info = wm2 == null ? null : wm2.getConnectionInfo();
                if (info != null && onWifi) {
                    level = WifiManager.calculateSignalLevel(info.getRssi(), 5);
                }
            } catch (Exception ignored) {
                level = onWifi ? 3 : -1;
            }
            wifi.set(level, false);
        }
        if (signal != null) {
            int level = -1;
            try {
                TelephonyManager tm = (TelephonyManager) ctx.getSystemService(
                        Context.TELEPHONY_SERVICE);
                if (tm != null && tm.getSignalStrength() != null) {
                    level = tm.getSignalStrength().getLevel();
                    if (level == 0) {
                        level = 1;
                    } else {
                        level = Math.min(4, level);
                    }
                }
            } catch (Exception e) {
                level = onCell ? 3 : 2;
            }
            if (ctx.checkSelfPermission("android.permission.READ_PHONE_STATE")
                    != PackageManager.PERMISSION_GRANTED) {
                level = 3;
            }
            signal.set(level, false);
        }
        if (battery != null) {
            Intent b = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (b != null) {
                int lvl = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
                int scale = Math.max(1, b.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
                int st = b.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                boolean charging = st == BatteryManager.BATTERY_STATUS_CHARGING
                        || st == BatteryManager.BATTERY_STATUS_FULL;
                battery.set(lvl * 100 / scale, charging);
            }
        }
    }

    /** Vista que dibuja un ícono de estado según tipo y estilo. */
    static final class IconView extends View {
        static final int WIFI = 0;
        static final int SIGNAL = 1;
        static final int BATTERY = 2;

        private final int type;
        private final int style;
        private final int color;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int level = 3;
        private boolean charging;

        IconView(Context c, int type, int style, int color) {
            super(c);
            this.type = type;
            this.style = style;
            this.color = color;
        }

        void set(int level, boolean charging) {
            this.level = level;
            this.charging = charging;
            invalidate();
        }

        private int alpha(boolean on) {
            return on ? 255 : 70;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            p.setColor(color);
            p.setStrokeCap(Paint.Cap.ROUND);
            switch (type) {
                case BATTERY:
                    drawBattery(c, w, h);
                    break;
                case WIFI:
                    drawWifi(c, w, h);
                    break;
                default:
                    drawBars(c, w, h);
                    break;
            }
        }

        private void drawBars(Canvas c, float w, float h) {
            if (level < 0) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(h * 0.12f);
                c.drawLine(w * 0.2f, h * 0.2f, w * 0.8f, h * 0.8f, p);
                return;
            }
            if (style == 1) {
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 4; i++) {
                    p.setAlpha(alpha(i < level));
                    c.drawCircle(w * (0.14f + i * 0.24f), h * 0.5f, h * 0.1f, p);
                }
            } else if (style == 3) {
                p.setStyle(Paint.Style.FILL);
                Path t = new Path();
                t.moveTo(w * 0.1f, h * 0.85f);
                t.lineTo(w * 0.9f, h * 0.85f);
                t.lineTo(w * 0.9f, h * 0.15f);
                t.close();
                p.setAlpha(70);
                c.drawPath(t, p);
                p.setAlpha(255);
                c.save();
                c.clipRect(0, 0, w * (0.1f + 0.8f * level / 4f), h);
                c.drawPath(t, p);
                c.restore();
            } else {
                p.setStyle(Paint.Style.FILL);
                float bw = w * 0.16f;
                for (int i = 0; i < 4; i++) {
                    p.setAlpha(alpha(i < level));
                    float bh = h * (0.3f + 0.17f * i);
                    float x = w * (0.08f + i * 0.23f);
                    c.drawRoundRect(new RectF(x, h * 0.9f - bh, x + bw, h * 0.9f), bw / 2, bw / 2, p);
                }
            }
            p.setAlpha(255);
        }

        private void drawWifi(Canvas c, float w, float h) {
            if (level < 0) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(h * 0.12f);
                p.setAlpha(120);
                c.drawLine(w * 0.2f, h * 0.2f, w * 0.8f, h * 0.8f, p);
                p.setAlpha(255);
                return;
            }
            if (style == 2) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(h * 0.1f);
                float cx = w / 2f;
                float cy = h * 0.88f;
                for (int i = 1; i <= 3; i++) {
                    p.setAlpha(alpha(level >= i + 1));
                    float r = h * 0.28f * i;
                    c.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), 225, 90, false, p);
                }
                p.setStyle(Paint.Style.FILL);
                p.setAlpha(alpha(level >= 1));
                c.drawCircle(cx, cy, h * 0.07f, p);
            } else if (style == 3) {
                p.setStyle(Paint.Style.FILL);
                Path t = new Path();
                t.moveTo(w * 0.5f, h * 0.9f);
                t.lineTo(w * 0.05f, h * 0.3f);
                t.quadTo(w * 0.5f, h * -0.05f, w * 0.95f, h * 0.3f);
                t.close();
                p.setAlpha(70);
                c.drawPath(t, p);
                p.setAlpha(255);
                c.save();
                c.clipRect(0, h * (1f - level / 4f), w, h);
                c.drawPath(t, p);
                c.restore();
            } else {
                drawBars(c, w, h);
            }
            p.setAlpha(255);
        }

        private void drawBattery(Canvas c, float w, float h) {
            float pct = Math.max(0, Math.min(100, level)) / 100f;
            if (style == 3) {
                p.setStyle(Paint.Style.FILL);
                p.setTextSize(h * 0.85f);
                p.setTextAlign(Paint.Align.CENTER);
                c.drawText(level + "%", w / 2f, h * 0.76f, p);
                return;
            }
            if (style == 2) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(h * 0.12f);
                float cx = w / 2f;
                float cy = h / 2f;
                float r = h * 0.38f;
                p.setAlpha(70);
                c.drawCircle(cx, cy, r, p);
                p.setAlpha(255);
                c.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), -90, 360 * pct, false, p);
                return;
            }
            float bodyW = w * 0.9f;
            float top = h * 0.25f;
            float bot = h * 0.75f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(h * 0.07f);
            if (style == 1) {
                p.setAlpha(255);
                c.drawRoundRect(new RectF(w * 0.05f, top, bodyW, bot), h * 0.25f, h * 0.25f, p);
                p.setStyle(Paint.Style.FILL);
                float in = h * 0.1f;
                c.drawRoundRect(new RectF(w * 0.05f + in, top + in,
                        w * 0.05f + in + (bodyW - w * 0.05f - 2 * in) * pct, bot - in),
                        h * 0.15f, h * 0.15f, p);
            } else {
                c.drawRect(new RectF(w * 0.05f, top, bodyW, bot), p);
                p.setStyle(Paint.Style.FILL);
                c.drawRect(new RectF(bodyW, h * 0.4f, w * 0.97f, h * 0.6f), p);
                float in = h * 0.08f;
                float full = bodyW - w * 0.05f - 2 * in;
                c.drawRect(new RectF(w * 0.05f + in, top + in, w * 0.05f + in + full * pct,
                        bot - in), p);
            }
            if (charging) {
                p.setColor(0xFF000000);
                p.setAlpha(190);
                Path bolt = new Path();
                float cx = w * 0.45f;
                bolt.moveTo(cx + h * 0.08f, h * 0.28f);
                bolt.lineTo(cx - h * 0.12f, h * 0.52f);
                bolt.lineTo(cx, h * 0.52f);
                bolt.lineTo(cx - h * 0.08f, h * 0.72f);
                bolt.lineTo(cx + h * 0.14f, h * 0.47f);
                bolt.lineTo(cx + h * 0.02f, h * 0.47f);
                bolt.close();
                c.drawPath(bolt, p);
                p.setColor(color);
                p.setAlpha(255);
            }
        }
    }
}
