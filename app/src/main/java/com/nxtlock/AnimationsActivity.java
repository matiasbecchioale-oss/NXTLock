package com.nxtlock;

import android.content.ContentResolver;
import android.provider.Settings;
import android.widget.LinearLayout;

import java.util.Locale;

/** Módulo de animaciones: velocidad de ventanas, transiciones y animadores del sistema. */
public class AnimationsActivity extends BaseActivity {

    private static final float[] SCALES = {0f, 0.25f, 0.5f, 0.75f, 1f, 1.5f, 2f, 3f};

    @Override
    protected String screenTitle() {
        return "Animaciones";
    }

    @Override
    protected void build(LinearLayout root) {
        boolean missing = needSecure(root);
        ContentResolver cr = getContentResolver();

        LinearLayout c = card(root, "Velocidad de animaciones");
        c.addView(hint("0 = sin animaciones (el sistema se siente instantáneo). 0.5× = el doble "
                + "de rápido. 1× = normal."));
        c.addView(scaleSlider("Animación de ventanas", Settings.Global.WINDOW_ANIMATION_SCALE,
                cr, missing));
        c.addView(scaleSlider("Animación de transiciones",
                Settings.Global.TRANSITION_ANIMATION_SCALE, cr, missing));
        c.addView(scaleSlider("Duración del animador", Settings.Global.ANIMATOR_DURATION_SCALE,
                cr, missing));

        LinearLayout presets = card(root, "Ajustes rápidos");
        presets.addView(button("Sin animaciones", () -> applyAll(0f, missing)));
        presets.addView(button("Rápido (0.5×)", () -> applyAll(0.5f, missing)));
        presets.addView(button("Normal (1×)", () -> applyAll(1f, missing)));
        presets.addView(hint("Estos tres valores son los mismos que las «Opciones de "
                + "desarrollador» de Android, así que funcionan igual en TCL UI."));

        LinearLayout fx = card(root, "Efectos visuales");
        fx.addView(settingToggle("Desactivar el desenfoque de ventanas", Sys.GLOBAL,
                "disable_window_blurs", 1, 0, 0));
        fx.addView(settingToggle("Mostrar los toques en pantalla", Sys.SYSTEM, "show_touches",
                1, 0, 0));
        fx.addView(hint("Desactivar el desenfoque suele hacer el sistema más fluido en "
                + "teléfonos de gama media."));
    }

    private android.view.View scaleSlider(String title, String key, ContentResolver cr,
                                          boolean missing) {
        float current = Settings.Global.getFloat(cr, key, 1f);
        int idx = 4;
        float best = Float.MAX_VALUE;
        for (int i = 0; i < SCALES.length; i++) {
            float d = Math.abs(SCALES[i] - current);
            if (d < best) {
                best = d;
                idx = i;
            }
        }
        return slider(title + " (actual ×" + String.format(Locale.US, "%.2f", current) + ")", 0,
                SCALES.length - 1, idx, "", v -> {
                    if (missing) {
                        toast("Falta el permiso por ADB");
                        return;
                    }
                    write(key, SCALES[v]);
                });
    }

    private void write(String key, float value) {
        try {
            Settings.Global.putFloat(getContentResolver(), key, value);
        } catch (SecurityException e) {
            toast("Falta el permiso por ADB");
        }
    }

    private void applyAll(float value, boolean missing) {
        if (missing) {
            toast("Falta el permiso por ADB");
            return;
        }
        write(Settings.Global.WINDOW_ANIMATION_SCALE, value);
        write(Settings.Global.TRANSITION_ANIMATION_SCALE, value);
        write(Settings.Global.ANIMATOR_DURATION_SCALE, value);
        rebuild();
    }
}
