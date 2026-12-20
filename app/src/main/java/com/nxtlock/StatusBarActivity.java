package com.nxtlock;

import android.content.ContentResolver;
import android.provider.Settings;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Módulo de la barra de estado: oculta íconos mediante la lista negra del sistema. */
public class StatusBarActivity extends BaseActivity {

    private static final String KEY = "icon_blacklist";

    private static final String[][] SLOTS = {
            {"wifi", "Wi-Fi"},
            {"mobile", "Señal móvil"},
            {"bluetooth", "Bluetooth"},
            {"alarm_clock", "Alarma"},
            {"volume", "Volumen / vibración"},
            {"zen", "No molestar"},
            {"rotate", "Bloqueo de rotación"},
            {"hotspot", "Zona Wi-Fi"},
            {"nfc", "NFC"},
            {"cast", "Transmitir"},
            {"data_saver", "Ahorro de datos"},
            {"airplane", "Modo avión"},
            {"headset", "Auriculares"},
            {"battery", "Batería"},
            {"clock", "Reloj"},
            {"location", "Ubicación"},
            {"vpn", "VPN"},
            {"ethernet", "Ethernet"},
            {"sync_active", "Sincronización"},
            {"speakerphone", "Altavoz"},
            {"mute", "Micrófono silenciado"},
            {"ime", "Selector de teclado"},
            {"managed_profile", "Perfil de trabajo"},
            {"no_sim", "Sin SIM"},
            {"call_strength", "Señal de llamada"},
    };

    @Override
    protected String screenTitle() {
        return "Barra de estado";
    }

    @Override
    protected void build(LinearLayout root) {
        boolean missing = needSecure(root);
        ContentResolver cr = getContentResolver();

        LinearLayout c = card(root, "Íconos a ocultar");
        c.addView(hint("Activa un interruptor para ocultar ese ícono. Es un ajuste de Android "
                + "estándar; si tu versión de TCL UI usa su propia barra de estado, algunos "
                + "íconos pueden no obedecer."));

        List<String> hidden = new ArrayList<>();
        String current = Settings.Secure.getString(cr, KEY);
        if (current != null && !current.isEmpty()) {
            hidden.addAll(Arrays.asList(current.split(",")));
        }

        for (String[] slot : SLOTS) {
            String id = slot[0];
            c.addView(toggle("Ocultar: " + slot[1], hidden.contains(id), (b, checked) -> {
                if (missing) {
                    toast("Falta el permiso por ADB");
                    return;
                }
                List<String> now = new ArrayList<>();
                String cur = Settings.Secure.getString(cr, KEY);
                if (cur != null && !cur.isEmpty()) {
                    now.addAll(Arrays.asList(cur.split(",")));
                }
                now.remove(id);
                if (checked) {
                    now.add(id);
                }
                try {
                    Settings.Secure.putString(cr, KEY, String.join(",", now));
                } catch (SecurityException e) {
                    toast("Falta el permiso por ADB");
                }
            }));
        }

        LinearLayout style = card(root, "Estilo de la barra");
        style.addView(settingToggle("Mostrar el porcentaje de batería", Sys.SYSTEM,
                "status_bar_show_battery_percent", 1, 0, 0));
        style.addView(settingToggle("Mostrar segundos en el reloj", Sys.SECURE,
                "clock_seconds", 1, 0, 0));
        style.addView(hint("Son ajustes de Android estándar; la TCL UI puede ignorar alguno. "
                + "El porcentaje de batería también se activa desde Ajustes → Batería."));
        if (!canWriteSettings()) {
            style.addView(button("Conceder permiso de ajustes del sistema", () ->
                    startActivity(new android.content.Intent(
                            Settings.ACTION_MANAGE_WRITE_SETTINGS,
                            android.net.Uri.parse("package:" + getPackageName())))));
        }

        LinearLayout reset = card(root, "Restablecer");
        reset.addView(button("Mostrar todos los íconos", () -> {
            if (missing) {
                toast("Falta el permiso por ADB");
                return;
            }
            try {
                Settings.Secure.putString(cr, KEY, "");
                rebuild();
            } catch (SecurityException e) {
                toast("Falta el permiso por ADB");
            }
        }));
    }
}
