package com.nxtlock;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Panel lateral con tus apps favoritas, estilo «Edge panel». Se abre con un gesto. */
public class PanelOverlay {

    private final Context ctx;
    private final WindowManager wm;
    private final Prefs prefs;
    private FrameLayout root;

    public PanelOverlay(Context ctx, WindowManager wm, Prefs prefs) {
        this.ctx = ctx;
        this.wm = wm;
        this.prefs = prefs;
    }

    public boolean isShowing() {
        return root != null;
    }

    public void toggle() {
        if (isShowing()) {
            hide();
        } else {
            show();
        }
    }

    public void show() {
        if (root != null) {
            return;
        }
        float d = ctx.getResources().getDisplayMetrics().density;
        PackageManager pm = ctx.getPackageManager();
        List<String> apps = prefs.panelApps();
        boolean right = prefs.panelRight();

        root = new FrameLayout(ctx);
        root.setBackgroundColor(0x66000000);
        root.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                hide();
            }
            return true;
        });

        LinearLayout column = new LinearLayout(ctx);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(Math.round(10 * d), Math.round(14 * d), Math.round(10 * d),
                Math.round(14 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF2FFFFFF);
        float r = 24 * d;
        bg.setCornerRadii(right
                ? new float[] {r, r, 0, 0, 0, 0, r, r}
                : new float[] {0, 0, r, r, r, r, 0, 0});
        column.setBackground(bg);
        column.setOnTouchListener((v, e) -> true);

        int added = 0;
        for (String pkg : apps) {
            Intent launch = pm.getLaunchIntentForPackage(pkg);
            if (launch == null) {
                continue;
            }
            column.addView(appItem(pkg, launch, pm, d));
            added++;
        }
        if (added == 0) {
            TextView empty = new TextView(ctx);
            empty.setText("Sin apps.\nElígelas en\nNXTLock → Panel");
            empty.setTextColor(0xFF5F6B76);
            empty.setTextSize(12);
            empty.setGravity(Gravity.CENTER);
            column.addView(empty);
        }

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                (right ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        root.addView(column, lp);

        WindowManager.LayoutParams wlp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        try {
            wm.addView(root, wlp);
        } catch (Exception e) {
            root = null;
        }
    }

    private View appItem(String pkg, Intent launch, PackageManager pm, float d) {
        LinearLayout item = new LinearLayout(ctx);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = Math.round(6 * d);
        item.setPadding(pad, pad, pad, pad);

        ImageView icon = new ImageView(ctx);
        try {
            Drawable dr = pm.getApplicationIcon(pkg);
            icon.setImageDrawable(dr);
        } catch (PackageManager.NameNotFoundException ignored) {
            // Sin ícono.
        }
        item.addView(icon, new LinearLayout.LayoutParams(Math.round(46 * d), Math.round(46 * d)));

        TextView label = new TextView(ctx);
        String name = pkg;
        try {
            name = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException ignored) {
            // Usa el nombre del paquete.
        }
        label.setText(name);
        label.setTextSize(10);
        label.setTextColor(0xFF1B1F23);
        label.setSingleLine(true);
        label.setMaxWidth(Math.round(64 * d));
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setGravity(Gravity.CENTER);
        item.addView(label);

        item.setOnClickListener(v -> {
            hide();
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                ctx.startActivity(launch);
            } catch (Exception ignored) {
                // No se pudo abrir.
            }
        });
        return item;
    }

    public void hide() {
        if (root == null) {
            return;
        }
        try {
            wm.removeView(root);
        } catch (Exception ignored) {
            // Ya no estaba.
        }
        root = null;
    }
}
