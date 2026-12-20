package com.nxtlock;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.provider.Settings;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.LinearLayout;

/** Páginas de módulos basadas en ajustes del sistema. */
final class PagesSettings {

    private PagesSettings() {
    }

    // ------------------------------------------------------------------ Ajustes extra

    static void extra(BaseActivity a, LinearLayout root) {
        a.pageNeeds(root, true, true);

        LinearLayout ui = a.card(root, "Interfaz");
        ui.addView(a.settingToggle("Mostrar toques en pantalla", Sys.SYSTEM, "show_touches",
                1, 0, 0));
        ui.addView(a.settingToggle("Mostrar la ubicación del puntero", Sys.SYSTEM,
                "pointer_location", 1, 0, 0));
        ui.addView(a.settingToggle("Ver contraseña mientras se escribe", Sys.SYSTEM,
                "show_password", 1, 0, 1));
        ui.addView(a.settingToggle("Vibrar también cuando suena el teléfono", Sys.SYSTEM,
                "vibrate_when_ringing", 1, 0, 0));
        ui.addView(a.settingToggle("Desactivar el desenfoque de ventanas", Sys.GLOBAL,
                "disable_window_blurs", 1, 0, 0));
        ui.addView(a.settingChoice("Navegación del sistema", Sys.SECURE, "navigation_mode",
                new String[] {"3 botones", "2 botones", "Gestos"}, new int[] {0, 1, 2}, 2));
        ui.addView(a.hint("La navegación del sistema depende de la TCL UI; si no cambia, usa "
                + "Ajustes → Sistema → Navegación."));

        LinearLayout charging = a.card(root, "Carga");
        charging.addView(a.settingToggle("Sonido al conectar el cargador", Sys.GLOBAL,
                "charging_sounds_enabled", 1, 0, 1));
        charging.addView(a.settingToggle("Vibrar al conectar el cargador", Sys.GLOBAL,
                "charging_vibration_enabled", 1, 0, 1));
        charging.addView(a.settingChoice("Pantalla encendida al cargar", Sys.GLOBAL,
                "stay_on_while_plugged_in",
                new String[] {"Nunca", "Con cargador", "Cargador y USB", "Todas las fuentes"},
                new int[] {0, 1, 3, 7}, 0));

        LinearLayout size = a.card(root, "Tamaño de pantalla (por ADB)");
        size.addView(a.hint("Android no permite que una app cambie la densidad por sí sola. "
                + "Con el teléfono conectado a una PC puedes usar estos comandos:"));
        size.addView(a.button("Copiar: densidad 400 (más grande el contenido)",
                () -> a.copy("adb", "adb shell wm density 400")));
        size.addView(a.button("Copiar: densidad 480 (más pequeño el contenido)",
                () -> a.copy("adb", "adb shell wm density 480")));
        size.addView(a.button("Copiar: restablecer densidad",
                () -> a.copy("adb", "adb shell wm density reset")));
        size.addView(a.button("Copiar: restablecer tamaño de pantalla",
                () -> a.copy("adb", "adb shell wm size reset")));
    }

    // ------------------------------------------------------------------ Color y visión

    static void vision(BaseActivity a, LinearLayout root) {
        a.pageNeeds(root, false, true);

        LinearLayout color = a.card(root, "Color");
        final String[] names = {"Desactivada", "Escala de grises", "Deuteranomalía (rojo-verde)",
                "Protanomalía (rojo-verde)", "Tritanomalía (azul-amarillo)"};
        final int[] modes = {-1, 0, 12, 11, 13};
        boolean enabled = Sys.getInt(a, Sys.SECURE, "accessibility_display_daltonizer_enabled",
                0) == 1;
        int mode = Sys.getInt(a, Sys.SECURE, "accessibility_display_daltonizer", -1);
        int idx = 0;
        if (enabled) {
            for (int i = 1; i < modes.length; i++) {
                if (modes[i] == mode) {
                    idx = i;
                }
            }
        }
        final Button corr = a.button("Corrección de color: " + names[idx], () -> { });
        final int idxFinal = idx;
        corr.setOnClickListener(v -> a.choose("Corrección de color", names, idxFinal,
                which -> {
                    boolean ok;
                    if (which == 0) {
                        ok = Sys.putInt(a, Sys.SECURE,
                                "accessibility_display_daltonizer_enabled", 0);
                    } else {
                        ok = Sys.putInt(a, Sys.SECURE, "accessibility_display_daltonizer",
                                modes[which])
                                && Sys.putInt(a, Sys.SECURE,
                                "accessibility_display_daltonizer_enabled", 1);
                    }
                    if (ok) {
                        corr.setText("Corrección de color: " + names[which]);
                    } else {
                        a.toast(a.missingMessage(Sys.SECURE));
                    }
                }));
        color.addView(corr);
        color.addView(a.settingToggle("Invertir colores", Sys.SECURE,
                "accessibility_display_inversion_enabled", 1, 0, 0));
        color.addView(a.settingToggle("Texto de alto contraste", Sys.SECURE,
                "high_text_contrast_enabled", 1, 0, 0));
        color.addView(a.settingToggle("Texto en negrita", Sys.SECURE, "font_weight_adjustment",
                300, 0, 0));
        color.addView(a.settingToggle("Ampliar con triple toque", Sys.SECURE,
                "accessibility_display_magnification_enabled", 1, 0, 0));

        LinearLayout dim = a.card(root, "Atenuación extra");
        dim.addView(a.settingToggle("Atenuar la pantalla más allá del mínimo", Sys.SECURE,
                "reduce_bright_colors_activated", 1, 0, 0));
        dim.addView(a.settingSlider("Intensidad de la atenuación", Sys.SECURE,
                "reduce_bright_colors_level", 0, 100, 50, " %"));

        LinearLayout night = a.card(root, "Luz nocturna");
        night.addView(a.settingToggle("Luz nocturna", Sys.SECURE, "night_display_activated",
                1, 0, 0));
        night.addView(a.settingChoice("Programación", Sys.SECURE, "night_display_auto_mode",
                new String[] {"Desactivada", "Horario personalizado", "Atardecer a amanecer"},
                new int[] {0, 1, 2}, 0));
        night.addView(a.settingSlider("Temperatura de color (K)", Sys.SECURE,
                "night_display_color_temperature", 2600, 4000, 2850, " K"));
        night.addView(a.hint("Menos Kelvin = pantalla más cálida."));
    }

    // ------------------------------------------------------------------ Bloqueo y privacidad

    static void lock(BaseActivity a, LinearLayout root) {
        a.pageNeeds(root, true, true);

        LinearLayout lock = a.card(root, "Pantalla de bloqueo");
        lock.addView(a.settingToggle("Mostrar notificaciones en el bloqueo", Sys.SECURE,
                "lock_screen_show_notifications", 1, 0, 1));
        lock.addView(a.settingToggle("Mostrar el contenido de las notificaciones", Sys.SECURE,
                "lock_screen_allow_private_notifications", 1, 0, 1));
        lock.addView(a.settingToggle("Sonido al bloquear y desbloquear", Sys.SYSTEM,
                "lockscreen_sounds_enabled", 1, 0, 1));
        lock.addView(a.settingChoice("Bloquear tras apagarse la pantalla", Sys.SECURE,
                "lock_screen_lock_after_timeout",
                new String[] {"Al instante", "5 segundos", "15 segundos", "30 segundos",
                        "1 minuto", "5 minutos", "30 minutos"},
                new int[] {0, 5000, 15000, 30000, 60000, 300000, 1800000}, 5000));
        lock.addView(a.button("Bloquear la pantalla ahora", () -> {
            GestureService s = GestureService.get();
            if (s == null) {
                a.toast("Activa primero el servicio de accesibilidad");
            } else {
                s.performGlobalAction(android.accessibilityservice.AccessibilityService
                        .GLOBAL_ACTION_LOCK_SCREEN);
            }
        }));

        LinearLayout wake = a.card(root, "Despertar la pantalla");
        wake.addView(a.settingToggle("Doble toque para despertar", Sys.SECURE,
                "double_tap_to_wake", 1, 0, 0));
        wake.addView(a.settingToggle("Levantar para despertar", Sys.SECURE,
                "wake_gesture_enabled", 1, 0, 0));
        wake.addView(a.settingToggle("Pantalla ambiental al levantar", Sys.SECURE,
                "doze_pulse_on_pick_up", 1, 0, 0));
        wake.addView(a.settingToggle("Pantalla ambiental al doble toque", Sys.SECURE,
                "doze_pulse_on_double_tap", 1, 0, 0));
        wake.addView(a.settingToggle("Pantalla ambiental siempre activa", Sys.SECURE,
                "doze_always_on", 1, 0, 0));
        wake.addView(a.hint("Estos ajustes son los de Android estándar; si tu TCL UI usa los "
                + "suyos, algunos pueden no tener efecto."));

        LinearLayout priv = a.card(root, "Seguridad y privacidad");
        priv.addView(a.shortcut("Seguridad", Settings.ACTION_SECURITY_SETTINGS));
        priv.addView(a.shortcut("Privacidad", Settings.ACTION_PRIVACY_SETTINGS));
        priv.addView(a.shortcut("Ubicación", Settings.ACTION_LOCATION_SOURCE_SETTINGS));
    }

    // ------------------------------------------------------------------ Notificaciones

    static void notifications(BaseActivity a, LinearLayout root) {
        a.pageNeeds(root, false, true);

        LinearLayout c = a.card(root, "Avisos");
        c.addView(a.settingToggle("Puntos en los íconos de las apps", Sys.SECURE,
                "notification_badging", 1, 0, 1));
        c.addView(a.settingToggle("Notificaciones emergentes (heads-up)", Sys.GLOBAL,
                "heads_up_notifications_enabled", 1, 0, 1));
        c.addView(a.settingToggle("Globos de conversación", Sys.GLOBAL, "notification_bubbles",
                1, 0, 1));
        c.addView(a.settingToggle("Historial de notificaciones", Sys.SECURE,
                "notification_history_enabled", 1, 0, 0));
        c.addView(a.settingToggle("Luz de notificaciones (si el teléfono la tiene)",
                Sys.SYSTEM, "notification_light_pulse", 1, 0, 0));

        LinearLayout s = a.card(root, "Accesos");
        s.addView(a.button("Notificaciones de NXTLock  ↗", () -> {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
            try {
                a.startActivity(i);
            } catch (Exception e) {
                a.toast("Esta pantalla no existe en tu sistema");
            }
        }));
        s.addView(a.shortcut("Acceso a No molestar",
                Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        s.addView(a.shortcut("Apps con acceso a notificaciones",
                Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        s.addView(a.shortcut("Aplicaciones", Settings.ACTION_APPLICATION_SETTINGS));
    }

    // ------------------------------------------------------------------ Conectividad

    static void network(BaseActivity a, LinearLayout root) {
        a.pageNeeds(root, false, true);

        LinearLayout state = a.card(root, "Estado");
        state.addView(a.infoRow("Conexión actual", currentNetwork(a)));

        LinearLayout dns = a.card(root, "DNS privado");
        final String[] names = {"Automático", "Desactivado", "AdGuard (bloquea anuncios)",
                "Cloudflare", "Google", "Quad9 (seguridad)"};
        final String[] modes = {"opportunistic", "off", "hostname", "hostname", "hostname",
                "hostname"};
        final String[] hosts = {null, null, "dns.adguard-dns.com", "one.one.one.one",
                "dns.google", "dns.quad9.net"};
        String mode = Sys.getString(a, Sys.GLOBAL, "private_dns_mode");
        String host = Sys.getString(a, Sys.GLOBAL, "private_dns_specifier");
        int idx = 0;
        if ("off".equals(mode)) {
            idx = 1;
        } else if ("hostname".equals(mode)) {
            for (int i = 2; i < hosts.length; i++) {
                if (hosts[i].equals(host)) {
                    idx = i;
                }
            }
        }
        final Button dnsBtn = a.button("Servidor: " + names[idx]
                + ("hostname".equals(mode) && idx == 0 ? " (" + host + ")" : ""), () -> { });
        final int idxFinal = idx;
        dnsBtn.setOnClickListener(v -> a.choose("DNS privado", names, idxFinal, which -> {
            boolean ok = true;
            if (hosts[which] != null) {
                ok = Sys.putString(a, Sys.GLOBAL, "private_dns_specifier", hosts[which]);
            }
            ok = ok && Sys.putString(a, Sys.GLOBAL, "private_dns_mode", modes[which]);
            if (ok) {
                dnsBtn.setText("Servidor: " + names[which]);
            } else {
                a.toast(a.missingMessage(Sys.GLOBAL));
            }
        }));
        dns.addView(dnsBtn);
        dns.addView(a.hint("El DNS privado cifra las consultas de nombres de dominio. Con "
                + "AdGuard se bloquean muchos anuncios y rastreadores en todo el sistema."));

        LinearLayout wifi = a.card(root, "Wi-Fi y datos");
        wifi.addView(a.settingToggle("Datos móviles siempre activos junto al Wi-Fi", Sys.GLOBAL,
                "mobile_data_always_on", 1, 0, 0));
        wifi.addView(a.settingToggle("Buscar Wi-Fi aunque esté apagado", Sys.GLOBAL,
                "wifi_scan_always_enabled", 1, 0, 0));
        wifi.addView(a.settingToggle("Buscar Bluetooth aunque esté apagado", Sys.GLOBAL,
                "ble_scan_always_enabled", 1, 0, 0));
        wifi.addView(a.settingToggle("Avisar de redes Wi-Fi abiertas", Sys.GLOBAL,
                "wifi_networks_available_notification_on", 1, 0, 1));

        LinearLayout s = a.card(root, "Accesos");
        s.addView(a.shortcut("Wi-Fi", Settings.ACTION_WIFI_SETTINGS));
        s.addView(a.shortcut("Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS));
        s.addView(a.shortcut("NFC", Settings.ACTION_NFC_SETTINGS));
        s.addView(a.shortcut("Redes móviles", Settings.ACTION_DATA_ROAMING_SETTINGS));
        s.addView(a.shortcut("Modo avión", Settings.ACTION_AIRPLANE_MODE_SETTINGS));
        s.addView(a.shortcut("Zona Wi-Fi y anclaje", "android.settings.TETHER_SETTINGS"));
        s.addView(a.shortcut("VPN", "android.settings.VPN_SETTINGS"));
        s.addView(a.shortcut("Uso de datos", "android.settings.DATA_USAGE_SETTINGS"));
    }

    private static String currentNetwork(BaseActivity a) {
        try {
            ConnectivityManager cm = (ConnectivityManager) a.getSystemService(
                    Context.CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            if (n == null) {
                return "Sin conexión";
            }
            NetworkCapabilities nc = cm.getNetworkCapabilities(n);
            if (nc == null) {
                return "Sin conexión";
            }
            if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                return "Wi-Fi";
            }
            if (nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                return "Datos móviles";
            }
            if (nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                return "Ethernet";
            }
            if (nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
                return "VPN";
            }
            return "Conectado";
        } catch (Exception e) {
            return "Desconocido";
        }
    }

    // ------------------------------------------------------------------ Multitarea y desarrollo

    static void windows(BaseActivity a, LinearLayout root) {
        a.pageNeeds(root, true, true);

        LinearLayout multi = a.card(root, "Ventanas");
        multi.addView(a.settingToggle("Forzar que todas las apps se puedan redimensionar",
                Sys.GLOBAL, "force_resizable_activities", 1, 0, 0));
        multi.addView(a.settingToggle("Permitir ventanas libres (freeform)", Sys.GLOBAL,
                "enable_freeform_support", 1, 0, 0));
        multi.addView(a.settingToggle("No conservar actividades (libera memoria)", Sys.GLOBAL,
                "always_finish_activities", 1, 0, 0));
        multi.addView(a.hint("Los cambios en ventanas suelen requerir reiniciar el teléfono."));
        multi.addView(a.button("Pantalla dividida (si hay una app abierta)", () -> {
            GestureService s = GestureService.get();
            if (s == null) {
                a.toast("Activa primero el servicio de accesibilidad");
            } else {
                s.performGlobalAction(android.accessibilityservice.AccessibilityService
                        .GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN);
            }
        }));

        LinearLayout dev = a.card(root, "Desarrollo");
        dev.addView(a.settingToggle("Mostrar opciones de desarrollador", Sys.GLOBAL,
                "development_settings_enabled", 1, 0, 0));
        dev.addView(a.settingToggle("Depuración USB", Sys.GLOBAL, "adb_enabled", 1, 0, 0));
        dev.addView(a.settingToggle("Depuración inalámbrica", Sys.GLOBAL, "adb_wifi_enabled",
                1, 0, 0));
        dev.addView(a.settingToggle("Mostrar toques en pantalla", Sys.SYSTEM, "show_touches",
                1, 0, 0));
        dev.addView(a.settingToggle("Ubicación del puntero", Sys.SYSTEM, "pointer_location",
                1, 0, 0));
        dev.addView(a.shortcut("Opciones de desarrollador",
                Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
    }

    // ------------------------------------------------------------------ Apariencia

    static void appearance(BaseActivity a, LinearLayout root) {
        a.pageNeeds(root, false, true);

        LinearLayout theme = a.card(root, "Tema");
        theme.addView(a.settingChoice("Modo", Sys.SECURE, "ui_night_mode",
                new String[] {"Automático", "Claro", "Oscuro"}, new int[] {0, 1, 2}, 0));
        theme.addView(a.hint("Cambia el modo claro u oscuro de todo el sistema."));

        LinearLayout look = a.card(root, "Fondos y estilo");
        look.addView(a.button("Elegir fondo de pantalla  ↗", () -> {
            try {
                a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER),
                        "Fondo de pantalla"));
            } catch (Exception e) {
                a.toast("No se pudo abrir el selector de fondos");
            }
        }));
        look.addView(a.shortcut("Pantalla y estilo", Settings.ACTION_DISPLAY_SETTINGS));
        look.addView(a.shortcut("Cambiar de launcher", Settings.ACTION_HOME_SETTINGS));
        look.addView(a.shortcut("Idioma", Settings.ACTION_LOCALE_SETTINGS));
        look.addView(a.hint("El tema, los íconos y el launcher propios de TCL UI se cambian "
                + "desde la app «Temas» o «Fondos» del fabricante; NXTLock no puede "
                + "modificarlos."));
    }

    // ------------------------------------------------------------------ Toque y entrada

    static void touch(BaseActivity a, LinearLayout root) {
        a.pageNeeds(root, true, true);

        LinearLayout t = a.card(root, "Toque");
        t.addView(a.settingChoice("Retraso de la pulsación larga", Sys.SECURE,
                "long_press_timeout",
                new String[] {"Muy corto (250 ms)", "Corto (400 ms)", "Medio (500 ms)",
                        "Largo (750 ms)", "Muy largo (1 s)"},
                new int[] {250, 400, 500, 750, 1000}, 400));
        t.addView(a.settingChoice("Retraso de toques múltiples", Sys.SECURE,
                "multi_press_timeout",
                new String[] {"Corto (200 ms)", "Normal (300 ms)", "Largo (500 ms)"},
                new int[] {200, 300, 500}, 300));

        LinearLayout p = a.card(root, "Puntero y teclado");
        p.addView(a.settingSlider("Velocidad del puntero (mouse)", Sys.SYSTEM,
                "pointer_speed", -7, 7, 0, ""));
        p.addView(a.settingToggle("Teclado en pantalla con teclado físico", Sys.SECURE,
                "show_ime_with_hard_keyboard", 1, 0, 0));
        p.addView(a.button("Elegir teclado  ↗", () -> {
            InputMethodManager imm = (InputMethodManager) a.getSystemService(
                    Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showInputMethodPicker();
            }
        }));
        p.addView(a.shortcut("Ajustes de teclados", Settings.ACTION_INPUT_METHOD_SETTINGS));
        p.addView(a.shortcut("Teclado físico", Settings.ACTION_HARD_KEYBOARD_SETTINGS));
        p.addView(a.shortcut("Diccionario personal", Settings.ACTION_USER_DICTIONARY_SETTINGS));
        p.addView(a.button("Probar el multitoque  ↗", () -> a.open(TouchTestActivity.class)));
    }

    // ------------------------------------------------------------------ No molestar

    static void dnd(BaseActivity a, LinearLayout root) {
        NotificationManager nm = (NotificationManager) a.getSystemService(
                Context.NOTIFICATION_SERVICE);
        boolean granted = nm != null && nm.isNotificationPolicyAccessGranted();
        if (!granted) {
            LinearLayout need = a.card(root, "Permiso necesario");
            need.addView(a.hint("Para activar «No molestar» desde NXTLock, concede el acceso a "
                    + "No molestar."));
            need.addView(a.shortcut("Conceder acceso",
                    Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        }

        final String[] names = {"Permitir todo", "Solo prioritarias", "Solo alarmas",
                "Silencio total"};
        final int[] filters = {NotificationManager.INTERRUPTION_FILTER_ALL,
                NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                NotificationManager.INTERRUPTION_FILTER_ALARMS,
                NotificationManager.INTERRUPTION_FILTER_NONE};
        int current = granted ? nm.getCurrentInterruptionFilter() : 0;

        LinearLayout c = a.card(root, "Modo actual");
        for (int i = 0; i < names.length; i++) {
            final int f = filters[i];
            String label = names[i];
            android.widget.Button nb = a.button(label, () -> {
                if (!granted) {
                    a.toast("Falta el acceso a No molestar");
                    return;
                }
                nm.setInterruptionFilter(f);
                a.rebuild();
            });
            if (current == f) {
                nb.setCompoundDrawables(a.tinted(R.drawable.ic_ui_check, 0xFF2E7D32), null, null,
                        null);
                nb.setCompoundDrawablePadding(a.dp(8));
            }
            c.addView(nb);
        }
        c.addView(a.hint("Tip: asigna «Alternar sonido / vibración» o la acción de este módulo "
                + "a un gesto."));

        LinearLayout s = a.card(root, "Más opciones");
        s.addView(a.shortcut("Ajustes de No molestar", "android.settings.ZEN_MODE_SETTINGS"));
        s.addView(a.shortcut("Sonido", Settings.ACTION_SOUND_SETTINGS));
    }
}
