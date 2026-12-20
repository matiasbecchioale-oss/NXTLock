package com.nxtlock;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.PixelFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextClock;

/** Reloj propio dibujado sobre la barra de estado, con fuente, tamaño y color a elección. */
public final class ClockOverlay {

    public static final String K_ON = "clock_on";
    public static final String K_POS = "clock_pos";
    public static final String K_FONT = "clock_font";
    public static final String K_SIZE = "clock_size";
    public static final String K_COLOR = "clock_color";
    public static final String K_BOLD = "clock_bold";
    public static final String K_FMT = "clock_fmt";
    public static final String K_DATE = "clock_date";
    public static final String K_HIDE = "clock_hide_orig";
    public static final String K_OFFSET = "clock_offset";

    private final Context ctx;
    private final WindowManager wm;
    private final Prefs prefs;
    private TextClock view;

    public ClockOverlay(Context ctx, WindowManager wm, Prefs prefs) {
        this.ctx = ctx;
        this.wm = wm;
        this.prefs = prefs;
    }

    public static int statusBarHeight(Context c) {
        Resources r = c.getResources();
        int id = r.getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? r.getDimensionPixelSize(id)
                : Math.round(28 * r.getDisplayMetrics().density);
    }

    public static String pattern(int fmt, boolean date) {
        String time;
        switch (fmt) {
            case 1:
                time = "h:mm a";
                break;
            case 2:
                time = "HH:mm:ss";
                break;
            case 3:
                time = "h:mm:ss a";
                break;
            default:
                time = "HH:mm";
                break;
        }
        return date ? "EEE d MMM  " + time : time;
    }

    public void apply(boolean visible) {
        hide();
        if (!visible || !prefs.b(K_ON, false)) {
            return;
        }
        float density = ctx.getResources().getDisplayMetrics().density;
        TextClock t = new TextClock(ctx);
        String p = pattern(prefs.i(K_FMT, 0), prefs.b(K_DATE, false));
        t.setFormat24Hour(p);
        t.setFormat12Hour(p);
        boolean bold = prefs.b(K_BOLD, false);
        t.setTypeface(FontStore.load(ctx, prefs.s(K_FONT, "sans-serif"), bold));
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, prefs.i(K_SIZE, 15));
        t.setTextColor(prefs.i(K_COLOR, 0xFFFFFFFF));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setIncludeFontPadding(false);
        t.setPadding(Math.round(8 * density), 0, Math.round(8 * density), 0);
        t.setShadowLayer(3f, 0, 0, 0x88000000);

        int pos = prefs.i(K_POS, 0);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, statusBarHeight(ctx),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | (pos == 1 ? Gravity.CENTER_HORIZONTAL
                : pos == 2 ? Gravity.RIGHT : Gravity.LEFT);
        lp.x = Math.round(prefs.i(K_OFFSET, 12) * density);
        lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        lp.setTitle("NXTLock-clock");
        try {
            wm.addView(t, lp);
            view = t;
        } catch (Exception ignored) {
            view = null;
        }
    }

    public void hide() {
        if (view != null) {
            try {
                wm.removeView(view);
            } catch (Exception ignored) {
                // Ya no estaba.
            }
            view = null;
        }
    }
}
