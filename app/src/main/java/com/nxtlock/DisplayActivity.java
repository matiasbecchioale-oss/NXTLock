package com.nxtlock;

import android.content.ContentResolver;
import android.provider.Settings;
import android.widget.LinearLayout;

/** Módulo de pantalla: brillo, tamaño de texto, tiempo de apagado y rotación. */
public class DisplayActivity extends BaseActivity {

    private static final String[] TIMEOUT_LABELS = {
            "15 segundos", "30 segundos", "1 minuto", "2 minutos", "5 minutos", "10 minutos",
            "30 minutos"};
    private static final int[] TIMEOUT_MS = {
            15_000, 30_000, 60_000, 120_000, 300_000, 600_000, 1_800_000};

    @Override
    protected String screenTitle() {
        return "Pantalla";
    }

    @Override
    protected void build(LinearLayout root) {
        needWriteSettings(root);
        boolean canWrite = canWriteSettings();
        ContentResolver cr = getContentResolver();

        LinearLayout bright = card(root, "Brillo");
        int mode = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
        bright.addView(toggle("Brillo automático",
                mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC, (b, checked) -> {
                    if (!canWrite) {
                        toast("Falta el permiso de ajustes del sistema");
                        return;
                    }
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, checked
                            ? Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                            : Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                }));
        int level = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128);
        bright.addView(slider("Nivel de brillo", 5, 255, level, "", v -> {
            if (!canWrite) {
                toast("Falta el permiso de ajustes del sistema");
                return;
            }
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, v);
        }));

        LinearLayout text = card(root, "Texto");
        float scale = Settings.System.getFloat(cr, Settings.System.FONT_SCALE, 1f);
        int step = Math.max(0, Math.min(9, Math.round((scale - 0.85f) / 0.05f)));
        text.addView(slider("Tamaño de letra (×" + String.format(java.util.Locale.US, "%.2f",
                scale) + " actual)", 0, 9, step, "", v -> {
            if (!canWrite) {
                toast("Falta el permiso de ajustes del sistema");
                return;
            }
            Settings.System.putFloat(cr, Settings.System.FONT_SCALE, 0.85f + 0.05f * v);
        }));
        text.addView(hint("Pasos de 0 (×0.85) a 9 (×1.30). 3 equivale a la escala normal ×1.00."));

        LinearLayout screen = card(root, "Pantalla encendida");
        int timeout = Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 60_000);
        int checked = 0;
        for (int i = 0; i < TIMEOUT_MS.length; i++) {
            if (TIMEOUT_MS[i] == timeout) {
                checked = i;
            }
        }
        final int checkedFinal = checked;
        screen.addView(button("Se apaga a los: " + describeTimeout(timeout), () -> {
            if (!canWrite) {
                toast("Falta el permiso de ajustes del sistema");
                return;
            }
            choose("Apagar la pantalla a los…", TIMEOUT_LABELS, checkedFinal, which -> {
                Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT,
                        TIMEOUT_MS[which]);
                rebuild();
            });
        }));
        screen.addView(toggle("Mantener siempre encendida (global)", prefs.awake(),
                (b, c) -> prefs.raw().edit().putBoolean(Prefs.K_AWAKE, c).apply()));
        screen.addView(hint("«Mantener siempre encendida» necesita el servicio de accesibilidad "
                + "activo. También puedes hacerlo solo en ciertas apps desde Perfiles por app."));

        LinearLayout rot = card(root, "Rotación");
        int auto = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1);
        rot.addView(toggle("Rotación automática", auto == 1, (b, c) -> {
            if (!canWrite) {
                toast("Falta el permiso de ajustes del sistema");
                return;
            }
            Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, c ? 1 : 0);
        }));

        LinearLayout hz = card(root, "Frecuencia de actualización");
        hz.addView(hint("Ajustes estándar de Android. Si la TCL UI usa su propio selector, "
                + "cámbiala también en Ajustes → Pantalla."));
        final String[] hzNames = {"Estándar (60 Hz)", "Alta (90 Hz)", "Máxima (120 Hz)"};
        final float[] hzValues = {60f, 90f, 120f};
        float peak = Sys.getFloat(this, Sys.SYSTEM, "peak_refresh_rate", 120f);
        int hzIdx = 2;
        for (int i = 0; i < hzValues.length; i++) {
            if (Math.abs(hzValues[i] - peak) < 1f) {
                hzIdx = i;
            }
        }
        final int hzIdxFinal = hzIdx;
        final android.widget.Button hzBtn = button("Frecuencia: " + hzNames[hzIdx], () -> { });
        hzBtn.setOnClickListener(v -> choose("Frecuencia de actualización", hzNames, hzIdxFinal,
                which -> {
                    boolean ok = Sys.putFloat(this, Sys.SYSTEM, "peak_refresh_rate",
                            hzValues[which])
                            && Sys.putFloat(this, Sys.SYSTEM, "min_refresh_rate",
                            which == 0 ? 60f : 60f);
                    if (ok) {
                        hzBtn.setText("Frecuencia: " + hzNames[which]);
                    } else {
                        toast(missingMessage(Sys.SYSTEM));
                    }
                }));
        hz.addView(hzBtn);

        LinearLayout saver = card(root, "Protector de pantalla");
        saver.addView(settingToggle("Activar el protector de pantalla", Sys.SECURE,
                "screensaver_enabled", 1, 0, 0));
        saver.addView(settingToggle("Al cargar", Sys.SECURE, "screensaver_activate_on_sleep",
                1, 0, 0));
        saver.addView(settingToggle("Al colocarlo en una base", Sys.SECURE,
                "screensaver_activate_on_dock", 1, 0, 0));
        saver.addView(hint("Estos tres ajustes requieren el permiso por ADB."));
        needSecure(saver);

        LinearLayout charging = card(root, "Al cargar");
        charging.addView(settingChoice("Pantalla encendida mientras carga", Sys.GLOBAL,
                "stay_on_while_plugged_in",
                new String[] {"Nunca", "Con cargador", "Cargador y USB", "Todas las fuentes"},
                new int[] {0, 1, 3, 7}, 0));

        LinearLayout more = card(root, "Más opciones de pantalla");
        more.addView(button("Abrir ajustes de pantalla de TCL",
                () -> openSettings(Settings.ACTION_DISPLAY_SETTINGS)));
    }

    private String describeTimeout(int ms) {
        for (int i = 0; i < TIMEOUT_MS.length; i++) {
            if (TIMEOUT_MS[i] == ms) {
                return TIMEOUT_LABELS[i];
            }
        }
        return (ms / 1000) + " segundos";
    }
}
