package com.nxtlock;

import android.app.ActivityManager;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.util.DisplayMetrics;
import android.view.Display;
import android.widget.LinearLayout;

import java.util.List;
import java.util.Locale;

/** Módulo de información del teléfono. */
final class PagesInfo {

    private PagesInfo() {
    }

    static void info(BaseActivity a, LinearLayout root) {
        final StringBuilder report = new StringBuilder();

        LinearLayout dev = a.card(root, "Dispositivo");
        row(a, dev, report, "Marca", Build.BRAND);
        row(a, dev, report, "Modelo", Build.MODEL);
        row(a, dev, report, "Nombre en clave", Build.DEVICE);
        row(a, dev, report, "Fabricante", Build.MANUFACTURER);
        row(a, dev, report, "Hardware", Build.HARDWARE);
        if (Build.VERSION.SDK_INT >= 31) {
            row(a, dev, report, "Procesador", Build.SOC_MODEL);
        }
        row(a, dev, report, "Arquitectura", Build.SUPPORTED_ABIS.length > 0
                ? Build.SUPPORTED_ABIS[0] : "?");

        LinearLayout sw = a.card(root, "Software");
        row(a, sw, report, "Android", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT
                + ")");
        row(a, sw, report, "Parche de seguridad", Build.VERSION.SECURITY_PATCH);
        row(a, sw, report, "Versión del sistema", Build.DISPLAY);
        row(a, sw, report, "Tipo de compilación", Build.TYPE);

        ActivityManager am = (ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        if (am != null) {
            am.getMemoryInfo(mi);
        }
        StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
        LinearLayout mem = a.card(root, "Memoria");
        row(a, mem, report, "RAM total", BaseActivity.fmt(mi.totalMem));
        row(a, mem, report, "RAM disponible", BaseActivity.fmt(mi.availMem));
        row(a, mem, report, "Almacenamiento total", BaseActivity.fmt(sf.getTotalBytes()));
        row(a, mem, report, "Almacenamiento libre", BaseActivity.fmt(sf.getAvailableBytes()));
        row(a, mem, report, "Núcleos", String.valueOf(Runtime.getRuntime().availableProcessors()));

        DisplayMetrics dm = new DisplayMetrics();
        Display d = a.getWindowManager().getDefaultDisplay();
        d.getRealMetrics(dm);
        LinearLayout scr = a.card(root, "Pantalla");
        row(a, scr, report, "Resolución", dm.widthPixels + " × " + dm.heightPixels + " px");
        row(a, scr, report, "Densidad", dm.densityDpi + " dpi (×"
                + String.format(Locale.US, "%.2f", dm.density) + ")");
        row(a, scr, report, "Tamaño en dp", Math.round(dm.widthPixels / dm.density) + " × "
                + Math.round(dm.heightPixels / dm.density));
        row(a, scr, report, "Frecuencia", String.format(Locale.US, "%.0f Hz", d.getRefreshRate()));

        SensorManager sm = (SensorManager) a.getSystemService(Context.SENSOR_SERVICE);
        LinearLayout sen = a.card(root, "Sensores");
        if (sm != null) {
            List<Sensor> all = sm.getSensorList(Sensor.TYPE_ALL);
            sen.addView(a.infoRow("Cantidad", String.valueOf(all.size())));
            report.append("Sensores: ").append(all.size()).append('\n');
            for (Sensor s : all) {
                sen.addView(a.text("• " + s.getName(), 12, false, BaseActivity.MUTED));
            }
        }
        sen.addView(a.button("Probador de sensores  ↗", () -> a.open(SensorsActivity.class)));

        LinearLayout share = a.card(root, null);
        share.addView(a.button("Copiar toda la información",
                () -> a.copy("Info NXTLock", report.toString())));
    }

    private static void row(BaseActivity a, LinearLayout card, StringBuilder report,
                            String name, String value) {
        String v = value == null || value.isEmpty() ? "?" : value;
        card.addView(a.infoRow(name, v));
        report.append(name).append(": ").append(v).append('\n');
    }
}
