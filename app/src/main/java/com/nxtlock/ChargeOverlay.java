package com.nxtlock;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;

/** Animación a pantalla completa que se reproduce al conectar el cargador. */
public final class ChargeOverlay {

    public static final String K_ON = "ch_on";
    public static final String K_STYLE = "ch_style";
    public static final String K_COLOR = "ch_color";
    public static final String K_DUR = "ch_dur";
    public static final String K_PCT = "ch_pct";

    public static final String[] STYLES = {"Anillo de carga", "Ondas", "Brillo en los bordes",
            "Rayo"};

    private final Context ctx;
    private final WindowManager wm;
    private final Prefs prefs;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private AnimView view;

    public ChargeOverlay(Context ctx, WindowManager wm, Prefs prefs) {
        this.ctx = ctx;
        this.wm = wm;
        this.prefs = prefs;
    }

    public static int batteryLevel(Context c) {
        Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b == null) {
            return 0;
        }
        int lvl = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
        int scale = Math.max(1, b.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
        return lvl * 100 / scale;
    }

    /** Reproduce la animación; con force=true ignora el interruptor (vista previa). */
    public void play(boolean force) {
        if (!force && !prefs.b(K_ON, false)) {
            return;
        }
        stop();
        int dur = Math.max(2, Math.min(10, prefs.i(K_DUR, 4))) * 1000;
        view = new AnimView(ctx, prefs.i(K_STYLE, 0), prefs.i(K_COLOR, 0xFF2ECC71),
                prefs.b(K_PCT, true), batteryLevel(ctx), dur);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        lp.setTitle("NXTLock-charge");
        try {
            wm.addView(view, lp);
            view.start();
            handler.postDelayed(this::stop, dur + 300L);
        } catch (Exception e) {
            view = null;
        }
    }

    public void stop() {
        handler.removeCallbacksAndMessages(null);
        if (view != null) {
            view.cancel();
            try {
                wm.removeView(view);
            } catch (Exception ignored) {
                // Ya no estaba.
            }
            view = null;
        }
    }

    static final class AnimView extends View {
        private final int style;
        private final int color;
        private final boolean showPct;
        private final int level;
        private final long dur;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        private float t;

        AnimView(Context c, int style, int color, boolean showPct, int level, long dur) {
            super(c);
            this.style = style;
            this.color = color;
            this.showPct = showPct;
            this.level = level;
            this.dur = dur;
        }

        void start() {
            anim.setDuration(dur);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(a -> {
                t = (float) a.getAnimatedValue();
                invalidate();
            });
            anim.start();
        }

        void cancel() {
            anim.cancel();
        }

        private float fade() {
            // Entra en el primer 15 % y sale en el último 25 %.
            float in = Math.min(1f, t / 0.15f);
            float out = Math.min(1f, (1f - t) / 0.25f);
            return Math.max(0f, Math.min(in, out));
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float cx = w / 2f;
            float cy = h / 2f;
            float f = fade();
            float d = getResources().getDisplayMetrics().density;
            c.drawColor((int) (f * 150) << 24);
            p.setColor(color);
            switch (style) {
                case 1:
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(4 * d);
                    for (int i = 0; i < 4; i++) {
                        float k = (t * 2f + i * 0.25f) % 1f;
                        p.setAlpha((int) (255 * (1f - k) * f));
                        c.drawCircle(cx, cy, k * Math.max(w, h) * 0.6f, p);
                    }
                    p.setStyle(Paint.Style.FILL);
                    p.setAlpha((int) (255 * f));
                    bolt(c, cx, cy, 36 * d);
                    break;
                case 2:
                    float pulse = 0.55f + 0.45f * (float) Math.sin(t * Math.PI * 6);
                    float g = 64 * d * pulse;
                    int col = (color & 0x00FFFFFF) | ((int) (200 * f) << 24);
                    int none = color & 0x00FFFFFF;
                    p.setStyle(Paint.Style.FILL);
                    p.setShader(new LinearGradient(0, 0, g, 0, col, none, Shader.TileMode.CLAMP));
                    c.drawRect(0, 0, g, h, p);
                    p.setShader(new LinearGradient(w, 0, w - g, 0, col, none,
                            Shader.TileMode.CLAMP));
                    c.drawRect(w - g, 0, w, h, p);
                    p.setShader(new LinearGradient(0, 0, 0, g, col, none, Shader.TileMode.CLAMP));
                    c.drawRect(0, 0, w, g, p);
                    p.setShader(new LinearGradient(0, h, 0, h - g, col, none,
                            Shader.TileMode.CLAMP));
                    c.drawRect(0, h - g, w, h, p);
                    p.setShader(null);
                    p.setAlpha(255);
                    break;
                case 3:
                    p.setStyle(Paint.Style.FILL);
                    p.setAlpha((int) (255 * f));
                    float s = (60 + 18 * (float) Math.sin(t * Math.PI * 4)) * d;
                    bolt(c, cx, cy, s);
                    break;
                default:
                    float r = 84 * d;
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(10 * d);
                    p.setStrokeCap(Paint.Cap.ROUND);
                    p.setAlpha((int) (60 * f));
                    c.drawCircle(cx, cy, r, p);
                    p.setAlpha((int) (255 * f));
                    float sweep = 360f * level / 100f * Math.min(1f, t / 0.5f);
                    c.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), -90, sweep, false, p);
                    p.setStyle(Paint.Style.FILL);
                    bolt(c, cx, cy - 6 * d, 22 * d);
                    break;
            }
            if (showPct) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                p.setAlpha((int) (255 * f));
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(28 * d);
                p.setFakeBoldText(true);
                float ty = style == 0 ? cy + 54 * d : cy + 110 * d;
                c.drawText(level + "%", cx, ty, p);
                p.setFakeBoldText(false);
            }
            p.setColor(color);
        }

        private void bolt(Canvas c, float cx, float cy, float s) {
            Path b = new Path();
            b.moveTo(cx + 0.15f * s, cy - s);
            b.lineTo(cx - 0.55f * s, cy + 0.1f * s);
            b.lineTo(cx - 0.05f * s, cy + 0.1f * s);
            b.lineTo(cx - 0.2f * s, cy + s);
            b.lineTo(cx + 0.55f * s, cy - 0.15f * s);
            b.lineTo(cx + 0.05f * s, cy - 0.15f * s);
            b.close();
            c.drawPath(b, p);
        }
    }
}
