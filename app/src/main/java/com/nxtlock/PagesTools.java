package com.nxtlock;

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Display;
import android.widget.EditText;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Páginas de módulos con herramientas, estado y automatización. */
final class PagesTools {

    private PagesTools() {
    }

    // ------------------------------------------------------------------ Botones

    static void buttons(BaseActivity a, LinearLayout root) {
        LinearLayout intro = a.card(root, null);
        intro.addView(a.hint("Asigna acciones a los botones de volumen. La pulsación corta sigue "
                + "cambiando el volumen con normalidad; solo la pulsación larga o apretar los "
                + "dos botones a la vez ejecutan la acción. Requiere el servicio de "
                + "accesibilidad activo."));
        if (!a.isServiceEnabled()) {
            intro.addView(a.text("El servicio está desactivado: los botones no funcionarán.", 13,
                    true, BaseActivity.BAD));
        }
        LinearLayout c = a.card(root, "Botones de volumen");
        for (Gesture g : Gesture.values()) {
            if (g.group == Gesture.Group.BUTTONS) {
                c.addView(a.actionRow(g.label, g.name(), Prefs.defaultFor(g)));
            }
        }
        c.addView(a.hint("Ideas: pulsación larga en Subir volumen = Pista siguiente; en Bajar "
                + "volumen = Pista anterior; los dos a la vez = Linterna."));
    }

    // ------------------------------------------------------------------ Rutinas

    static void routines(BaseActivity a, LinearLayout root) {
        LinearLayout intro = a.card(root, null);
        intro.addView(a.hint("Una rutina ejecuta una acción sola cuando ocurre algo en el "
                + "teléfono. Elige qué debe pasar en cada caso. Requiere el servicio de "
                + "accesibilidad activo."));
        if (!a.isServiceEnabled()) {
            intro.addView(a.text("El servicio está desactivado: las rutinas no se ejecutarán.",
                    13, true, BaseActivity.BAD));
        }
        LinearLayout c = a.card(root, "Cuando…");
        for (Routine r : Routine.values()) {
            c.addView(a.actionRow(r.label, r.key(), ActionType.NONE));
        }
        c.addView(a.hint("Ejemplos: al conectar el cargador → Pantalla siempre encendida; al "
                + "conectar auriculares → Abrir música; al desbloquear → Abrir una app."));
    }

    // ------------------------------------------------------------------ Rendimiento

    static void performance(BaseActivity a, LinearLayout root) {
        ActivityManager am = (ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        if (am != null) {
            am.getMemoryInfo(mi);
        }
        long totalRam = mi.totalMem;
        long freeRam = mi.availMem;
        int ramPct = totalRam == 0 ? 0 : (int) (100 * (totalRam - freeRam) / totalRam);

        LinearLayout ram = a.card(root, "Memoria RAM");
        ram.addView(a.text(fmtUsed(totalRam - freeRam, totalRam, ramPct), 14, false,
                BaseActivity.TEXT));
        ram.addView(a.bar(ramPct));
        ram.addView(a.button("Limpiar RAM (cerrar apps en segundo plano)", () -> {
            if (am == null) {
                return;
            }
            try {
                for (ApplicationInfo ai : a.getPackageManager().getInstalledApplications(0)) {
                    if (!ai.packageName.equals(a.getPackageName())) {
                        am.killBackgroundProcesses(ai.packageName);
                    }
                }
                a.toast("Memoria liberada");
                a.rebuild();
            } catch (Exception e) {
                a.toast("No se pudo limpiar la memoria");
            }
        }));
        ram.addView(a.hint("Android recrea las apps cuando las necesita, así que limpiar la RAM "
                + "no siempre acelera el teléfono; úsalo cuando se sienta lento."));

        StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
        long total = sf.getTotalBytes();
        long free = sf.getAvailableBytes();
        int storagePct = total == 0 ? 0 : (int) (100 * (total - free) / total);
        LinearLayout st = a.card(root, "Almacenamiento");
        st.addView(a.text(fmtUsed(total - free, total, storagePct), 14, false,
                BaseActivity.TEXT));
        st.addView(a.bar(storagePct));
        st.addView(a.shortcut("Almacenamiento", Settings.ACTION_INTERNAL_STORAGE_SETTINGS));

        LinearLayout hw = a.card(root, "Procesador y pantalla");
        hw.addView(a.infoRow("Núcleos del procesador",
                String.valueOf(Runtime.getRuntime().availableProcessors())));
        Display d = a.getWindowManager().getDefaultDisplay();
        hw.addView(a.infoRow("Frecuencia de la pantalla",
                String.format(Locale.US, "%.0f Hz", d.getRefreshRate())));
        hw.addView(a.infoRow("Arquitectura", android.os.Build.SUPPORTED_ABIS.length > 0
                ? android.os.Build.SUPPORTED_ABIS[0] : "?"));

        LinearLayout modes = a.card(root, "Modos de rendimiento");
        modes.addView(a.hint("Cambian las animaciones y el desenfoque del sistema. Necesitan el "
                + "permiso por ADB."));
        modes.addView(a.button("Modo rendimiento (animaciones 0.5× y sin desenfoque)",
                () -> setPerformance(a, 0.5f, 1)));
        modes.addView(a.button("Modo ahorro de efectos (sin animaciones)",
                () -> setPerformance(a, 0f, 1)));
        modes.addView(a.button("Modo normal", () -> setPerformance(a, 1f, 0)));

        LinearLayout s = a.card(root, "Accesos");
        s.addView(a.shortcut("Optimización de batería por app",
                Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        s.addView(a.shortcut("Opciones de desarrollador",
                Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
    }

    private static String fmtUsed(long used, long total, int pct) {
        return "Usado: " + BaseActivity.fmt(used) + " de " + BaseActivity.fmt(total) + " ("
                + pct + "%)";
    }

    private static void setPerformance(BaseActivity a, float scale, int blurOff) {
        boolean ok = Sys.putFloat(a, Sys.GLOBAL, "window_animation_scale", scale)
                && Sys.putFloat(a, Sys.GLOBAL, "transition_animation_scale", scale)
                && Sys.putFloat(a, Sys.GLOBAL, "animator_duration_scale", scale);
        Sys.putInt(a, Sys.GLOBAL, "disable_window_blurs", blurOff);
        a.toast(ok ? "Listo" : a.missingMessage(Sys.GLOBAL));
    }

    // ------------------------------------------------------------------ Batería

    static void battery(BaseActivity a, LinearLayout root) {
        a.pageNeeds(root, false, true);

        Intent bi = a.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        BatteryManager bm = (BatteryManager) a.getSystemService(Context.BATTERY_SERVICE);

        LinearLayout st = a.card(root, "Estado");
        if (bi != null) {
            int level = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = bi.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int pct = scale > 0 ? level * 100 / scale : level;
            st.addView(a.text(pct + " %", 30, true, BaseActivity.TEXT));
            st.addView(a.bar(pct));
            st.addView(a.infoRow("Estado", statusName(bi.getIntExtra(
                    BatteryManager.EXTRA_STATUS, 0))));
            st.addView(a.infoRow("Conectado a", pluggedName(bi.getIntExtra(
                    BatteryManager.EXTRA_PLUGGED, 0))));
            st.addView(a.infoRow("Salud", healthName(bi.getIntExtra(
                    BatteryManager.EXTRA_HEALTH, 0))));
            st.addView(a.infoRow("Temperatura", String.format(Locale.US, "%.1f °C",
                    bi.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f)));
            st.addView(a.infoRow("Voltaje", bi.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
                    + " mV"));
            String tech = bi.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY);
            st.addView(a.infoRow("Tecnología", tech == null ? "?" : tech));
        }
        if (bm != null) {
            int current = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
            if (current != 0 && current != Integer.MIN_VALUE) {
                st.addView(a.infoRow("Corriente", Math.abs(current) / 1000 + " mA"));
            }
            long counter = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
            if (counter > 0) {
                st.addView(a.infoRow("Carga actual", counter / 1000 + " mAh"));
            }
            long remain = bm.computeChargeTimeRemaining();
            if (remain > 0) {
                st.addView(a.infoRow("Carga completa en", remain / 60000 + " min"));
            }
        }
        st.addView(a.button("Actualizar", a::rebuild));

        LinearLayout saver = a.card(root, "Ahorro de batería");
        saver.addView(a.settingToggle("Ahorro de batería", Sys.GLOBAL, "low_power", 1, 0, 0));
        saver.addView(a.settingSlider("Activar automáticamente al", Sys.GLOBAL,
                "low_power_trigger_level", 0, 75, 15, " %"));
        saver.addView(a.hint("0 % = no activarlo automáticamente."));
        saver.addView(a.settingToggle("Mostrar porcentaje en la barra de estado", Sys.SYSTEM,
                "status_bar_show_battery_percent", 1, 0, 0));

        LinearLayout charge = a.card(root, "Carga");
        charge.addView(a.settingChoice("Pantalla encendida al cargar", Sys.GLOBAL,
                "stay_on_while_plugged_in",
                new String[] {"Nunca", "Con cargador", "Cargador y USB", "Todas las fuentes"},
                new int[] {0, 1, 3, 7}, 0));
        charge.addView(a.shortcut("Ajustes de ahorro de batería",
                Settings.ACTION_BATTERY_SAVER_SETTINGS));
        charge.addView(a.shortcut("Optimización de batería por app",
                Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
    }

    private static String statusName(int s) {
        switch (s) {
            case BatteryManager.BATTERY_STATUS_CHARGING:
                return "Cargando";
            case BatteryManager.BATTERY_STATUS_DISCHARGING:
                return "Descargando";
            case BatteryManager.BATTERY_STATUS_FULL:
                return "Completa";
            case BatteryManager.BATTERY_STATUS_NOT_CHARGING:
                return "Sin cargar";
            default:
                return "Desconocido";
        }
    }

    private static String pluggedName(int p) {
        switch (p) {
            case BatteryManager.BATTERY_PLUGGED_AC:
                return "Cargador";
            case BatteryManager.BATTERY_PLUGGED_USB:
                return "USB";
            case BatteryManager.BATTERY_PLUGGED_WIRELESS:
                return "Inalámbrico";
            default:
                return "Nada";
        }
    }

    private static String healthName(int h) {
        switch (h) {
            case BatteryManager.BATTERY_HEALTH_GOOD:
                return "Buena";
            case BatteryManager.BATTERY_HEALTH_OVERHEAT:
                return "Sobrecalentada";
            case BatteryManager.BATTERY_HEALTH_DEAD:
                return "Dañada";
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE:
                return "Sobrevoltaje";
            case BatteryManager.BATTERY_HEALTH_COLD:
                return "Fría";
            default:
                return "Desconocida";
        }
    }

    // ------------------------------------------------------------------ Herramientas

    static void tools(BaseActivity a, LinearLayout root) {
        final TorchHelper torch = new TorchHelper(a);

        LinearLayout t = a.card(root, "Linterna");
        if (!torch.available()) {
            t.addView(a.hint("Este teléfono no tiene linterna disponible."));
        } else {
            t.addView(a.button(torch.isOn() ? "Apagar la linterna" : "Encender la linterna", () -> {
                torch.stopSos();
                torch.set(!torch.isOn(), torch.maxStrength());
                a.rebuild();
            }));
            if (torch.supportsStrength()) {
                t.addView(a.slider("Intensidad", 1, torch.maxStrength(), torch.maxStrength(), "",
                        v -> torch.set(true, v)));
            } else {
                t.addView(a.hint("Tu teléfono no permite regular la intensidad de la linterna."));
            }
            t.addView(a.button(torch.isSosRunning() ? "Detener SOS" : "Señal SOS", () -> {
                if (torch.isSosRunning()) {
                    torch.stopSos();
                } else {
                    torch.startSos();
                }
                a.rebuild();
            }));
        }

        LinearLayout v = a.card(root, "Vibración");
        v.addView(a.button("Corta", () -> vibrate(a, new long[] {0, 60})));
        v.addView(a.button("Doble", () -> vibrate(a, new long[] {0, 80, 90, 80})));
        v.addView(a.button("Larga", () -> vibrate(a, new long[] {0, 600})));
        v.addView(a.button("Latido", () -> vibrate(a, new long[] {0, 90, 70, 90, 400, 90, 70, 90})));
        v.addView(a.button("SOS", () -> vibrate(a, new long[] {0, 120, 120, 120, 120, 120, 300,
                350, 120, 350, 120, 350, 300, 120, 120, 120, 120, 120})));

        LinearLayout tests = a.card(root, "Pruebas");
        tests.addView(a.button("Prueba de pantalla (píxeles muertos)  ↗",
                () -> a.open(ScreenTestActivity.class)));
        tests.addView(a.button("Prueba de multitoque  ↗", () -> a.open(TouchTestActivity.class)));
        tests.addView(a.button("Probador de sensores  ↗", () -> a.open(SensorsActivity.class)));
    }

    private static void vibrate(BaseActivity a, long[] pattern) {
        Vibrator vib = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE);
        if (vib == null || !vib.hasVibrator()) {
            a.toast("Este teléfono no vibra");
            return;
        }
        vib.vibrate(VibrationEffect.createWaveform(pattern, -1));
    }

    // ------------------------------------------------------------------ Gestor de apps

    static void apps(BaseActivity a, LinearLayout root) {
        LinearLayout top = a.card(root, null);
        top.addView(a.toggle("Mostrar también apps del sistema",
                a.prefs.raw().getBoolean(Prefs.K_APPS_SYSTEM, false), (b, c) -> {
                    a.prefs.raw().edit().putBoolean(Prefs.K_APPS_SYSTEM, c).apply();
                    a.rebuild();
                }));
        final EditText search = new EditText(a);
        search.setHint("Buscar app…");
        search.setSingleLine(true);
        top.addView(search);

        final boolean system = a.prefs.raw().getBoolean(Prefs.K_APPS_SYSTEM, false);
        final PackageManager pm = a.getPackageManager();
        final List<String[]> all = new ArrayList<>();
        for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
            boolean isSystem = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            if (isSystem && !system) {
                continue;
            }
            if (isSystem && pm.getLaunchIntentForPackage(ai.packageName) == null) {
                continue;
            }
            all.add(new String[] {pm.getApplicationLabel(ai).toString(), ai.packageName});
        }
        Collections.sort(all, (x, y) -> x[0].compareToIgnoreCase(y[0]));

        final LinearLayout listCard = a.card(root, all.size() + " apps");
        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        listCard.addView(list);
        renderApps(a, list, all, "");
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                renderApps(a, list, all, s.toString());
            }
        });
    }

    private static void renderApps(BaseActivity a, LinearLayout list, List<String[]> all,
                                   String filter) {
        list.removeAllViews();
        String f = filter.toLowerCase(Locale.getDefault()).trim();
        int shown = 0;
        for (String[] app : all) {
            if (!f.isEmpty() && !app[0].toLowerCase(Locale.getDefault()).contains(f)
                    && !app[1].toLowerCase(Locale.getDefault()).contains(f)) {
                continue;
            }
            list.addView(a.menuRow(R.drawable.ic_m_apps, 0xFF0CA678, app[0], app[1], () -> appDialog(a, app[0], app[1])));
            if (++shown >= 150) {
                list.addView(a.hint("Hay más resultados: escribe en el buscador para filtrar."));
                break;
            }
        }
        if (shown == 0) {
            list.addView(a.hint("Sin resultados."));
        }
    }

    private static void appDialog(BaseActivity a, String label, String pkg) {
        final String[] items = {"Abrir", "Información de la app", "Desinstalar",
                "Agregar al panel de apps", "Copiar nombre del paquete"};
        new AlertDialog.Builder(a)
                .setTitle(label)
                .setItems(items, (d, which) -> {
                    switch (which) {
                        case 0:
                            Intent launch = a.getPackageManager().getLaunchIntentForPackage(pkg);
                            if (launch == null) {
                                a.toast("Esta app no tiene pantalla para abrir");
                            } else {
                                a.startActivity(launch);
                            }
                            break;
                        case 1:
                            a.startActivity(new Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + pkg)));
                            break;
                        case 2:
                            a.startActivity(new Intent(Intent.ACTION_DELETE,
                                    Uri.parse("package:" + pkg)));
                            break;
                        case 3:
                            List<String> panel = a.prefs.panelApps();
                            if (panel.contains(pkg)) {
                                a.toast("Ya está en el panel");
                            } else if (panel.size() >= Prefs.PANEL_MAX_APPS) {
                                a.toast("El panel está lleno");
                            } else {
                                panel.add(pkg);
                                a.prefs.setPanelApps(panel);
                                a.toast("Agregada al panel");
                            }
                            break;
                        default:
                            a.copy("paquete", pkg);
                            break;
                    }
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
