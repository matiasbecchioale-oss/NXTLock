package com.nxtlock;

import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.widget.LinearLayout;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Map;

/** Módulo de sistema: estado de permisos, atajos a ajustes y copia de seguridad. */
public class SystemActivity extends BaseActivity {

    @Override
    protected String screenTitle() {
        return "Sistema";
    }

    @Override
    protected void build(LinearLayout root) {
        NotificationManager nm = (NotificationManager) getSystemService(
                Context.NOTIFICATION_SERVICE);

        LinearLayout perms = card(root, "Estado de permisos");
        perms.addView(permRow("Servicio de accesibilidad", isServiceEnabled()));
        perms.addView(permRow("Modificar ajustes del sistema", canWriteSettings()));
        perms.addView(permRow("Ajustes seguros (ADB)", canWriteSecure()));
        perms.addView(permRow("Acceso a No molestar",
                nm != null && nm.isNotificationPolicyAccessGranted()));
        perms.addView(button("Servicio de accesibilidad", () ->
                openSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        perms.addView(button("Permiso de ajustes del sistema", () ->
                startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        android.net.Uri.parse("package:" + getPackageName())))));
        if (!canWriteSecure()) {
            perms.addView(hint("Comando ADB para Animaciones y Barra de estado:"));
            perms.addView(button("Copiar comando ADB", () -> copy("adb", ADB_SECURE)));
        }

        LinearLayout shortcuts = card(root, "Atajos a ajustes de TCL");
        String[][] items = {
                {"Pantalla", Settings.ACTION_DISPLAY_SETTINGS},
                {"Sonido", Settings.ACTION_SOUND_SETTINGS},
                {"Batería y ahorro", Settings.ACTION_BATTERY_SAVER_SETTINGS},
                {"Aplicaciones", Settings.ACTION_APPLICATION_SETTINGS},
                {"Apps predeterminadas", Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS},
                {"Wi-Fi", Settings.ACTION_WIFI_SETTINGS},
                {"Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS},
                {"NFC", Settings.ACTION_NFC_SETTINGS},
                {"Idioma", Settings.ACTION_LOCALE_SETTINGS},
                {"Fecha y hora", Settings.ACTION_DATE_SETTINGS},
                {"Información del teléfono", Settings.ACTION_DEVICE_INFO_SETTINGS},
                {"Opciones de desarrollador", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS},
        };
        for (String[] it : items) {
            String action = it[1];
            shortcuts.addView(button(it[0], () -> openSettings(action)));
        }

        LinearLayout backup = card(root, "Copia de seguridad");
        backup.addView(hint("Copia toda la configuración de NXTLock al portapapeles como texto "
                + "para guardarla, o restáurala desde el texto copiado."));
        backup.addView(button("Copiar configuración", this::exportConfig));
        backup.addView(button("Restaurar desde el portapapeles", this::importConfig));
        backup.addView(button("Restablecer todo a valores por defecto", () -> {
            prefs.raw().edit().clear().apply();
            toast("Configuración restablecida");
            rebuild();
        }));

        LinearLayout about = card(root, "Acerca de");
        about.addView(text("NXTLock 4.0", 15, true, TEXT));
        about.addView(hint("Pensado para el TCL K70 Power y la TCL UI. Usa funciones "
                + "públicas de Android y, opcionalmente, Shizuku para los súper módulos."));
    }

    private android.view.View permRow(String name, boolean ok) {
        android.widget.TextView t = text(name, 14, false, ok ? OK : BAD);
        t.setCompoundDrawables(tinted(ok ? R.drawable.ic_ui_check : R.drawable.ic_ui_cross,
                ok ? OK : BAD), null, null, null);
        t.setCompoundDrawablePadding(dp(8));
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private void exportConfig() {
        try {
            JSONObject j = new JSONObject();
            for (Map.Entry<String, ?> e : prefs.raw().getAll().entrySet()) {
                j.put(e.getKey(), e.getValue());
            }
            copy("NXTLock", j.toString());
        } catch (JSONException e) {
            toast("No se pudo exportar");
        }
    }

    private void importConfig() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData data = cm == null ? null : cm.getPrimaryClip();
        if (data == null || data.getItemCount() == 0 || data.getItemAt(0).getText() == null) {
            toast("El portapapeles está vacío");
            return;
        }
        try {
            JSONObject j = new JSONObject(data.getItemAt(0).getText().toString());
            android.content.SharedPreferences.Editor ed = prefs.raw().edit();
            java.util.Iterator<String> keys = j.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                Object v = j.get(k);
                if (v instanceof Boolean) {
                    ed.putBoolean(k, (Boolean) v);
                } else if (v instanceof Integer) {
                    ed.putInt(k, (Integer) v);
                } else if (v instanceof String) {
                    ed.putString(k, (String) v);
                }
            }
            ed.apply();
            toast("Configuración restaurada");
            rebuild();
        } catch (JSONException e) {
            toast("El texto copiado no es una configuración de NXTLock");
        }
    }
}
