package com.nxtlock;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Súper módulos: funciones que necesitan Shizuku (shell con permisos de ADB o root). */
final class PagesShizuku {

    private static final String[] PROTECTED = {
            "android", "com.android.systemui", "com.android.settings", "com.android.phone",
            "com.android.providers.settings", "com.android.providers.contacts",
            "com.android.providers.telephony", "com.android.providers.media",
            "com.android.providers.media.module", "com.android.packageinstaller",
            "com.google.android.packageinstaller", "com.android.shell", "com.android.server.telecom",
            "com.nxtlock", "moe.shizuku.privileged.api", "com.android.inputmethod.latin",
            "com.google.android.gms", "com.android.bluetooth", "com.android.nfc",
            "com.android.permissioncontroller", "com.google.android.permissioncontroller",
            "com.android.networkstack", "com.android.networkstack.inprocess",
            "com.android.vending"};

    private PagesShizuku() {
    }

    // ------------------------------------------------------------------ Centro Shizuku

    static void center(BaseActivity a, LinearLayout root) {
        LinearLayout st = a.card(root, "Estado de Shizuku");
        boolean installed = installed(a);
        st.addView(a.infoRow("App Shizuku instalada", installed ? "Sí" : "No"));
        st.addView(a.infoRow("En marcha", ShizukuHelper.available() ? "Sí" : "No"));
        st.addView(a.infoRow("Permiso para NXTLock", ShizukuHelper.granted() ? "Concedido" : "Falta"));
        if (ShizukuHelper.available()) {
            st.addView(a.infoRow("Modo", ShizukuHelper.uid() == 0 ? "root" : "ADB (shell)"));
        }
        st.addView(a.hint(ShizukuHelper.statusText()));
        if (!installed) {
            st.addView(a.button("Descargar Shizuku  ↗", () -> web(a, "https://shizuku.rikka.app/download/")));
        } else {
            st.addView(a.button("Abrir Shizuku  ↗", () -> {
                Intent i = a.getPackageManager().getLaunchIntentForPackage(ShizukuHelper.PKG);
                if (i != null) {
                    a.startActivity(i);
                }
            }));
        }
        if (ShizukuHelper.available() && !ShizukuHelper.granted()) {
            st.addView(a.button("Conceder permiso a NXTLock", () -> {
                ShizukuHelper.requestPermission();
                a.toast("Acepta el aviso de Shizuku y vuelve aquí");
            }));
        }

        if (!ShizukuHelper.ready()) {
            LinearLayout how = a.card(root, "Cómo activarlo");
            how.addView(a.hint("1. Instala la app Shizuku.\n2. Actívala con depuración inalámbrica "
                    + "(Android 11 o superior, sin PC) o con un comando ADB desde una PC.\n"
                    + "3. Vuelve a NXTLock y concede el permiso.\n\nShizuku se detiene al reiniciar "
                    + "el teléfono; hay que iniciarlo de nuevo."));
            return;
        }

        LinearLayout adv = a.card(root, "Permisos avanzados");
        adv.addView(a.infoRow("Ajustes seguros (ADB)", a.canWriteSecure() ? "Concedido" : "Falta"));
        adv.addView(a.infoRow("Ajustes del sistema", a.canWriteSettings() ? "Concedido" : "Falta"));
        adv.addView(a.infoRow("Servicio de accesibilidad", a.isServiceEnabled() ? "Activo" : "Apagado"));
        adv.addView(a.hint("Con un toque NXTLock se concede el permiso de ajustes seguros, el de "
                + "ajustes del sistema y se activa a sí mismo el servicio de accesibilidad (sin "
                + "pasar por el interruptor gris de «ajustes restringidos»)."));
        adv.addView(a.button("Conceder todo y activar el servicio", () ->
                ShizukuHelper.grantAdvanced(a.getPackageName(), r -> {
                    a.toast(r.ok() ? "Listo" : "Algo falló: " + r.text());
                    a.rebuild();
                })));
        adv.addView(a.button("Conceder lectura de señal móvil", () ->
                a.sh("pm grant " + a.getPackageName() + " android.permission.READ_PHONE_STATE",
                        r -> a.toast(r.ok() ? "Concedido" : r.text()))));

        LinearLayout test = a.card(root, "Prueba rápida");
        test.addView(a.button("Ejecutar «id»", () -> a.sh("id", r -> a.showText("id", r.text()))));
        test.addView(a.button("Modelo y versión del sistema", () -> a.sh(
                "getprop ro.product.model; getprop ro.build.version.release; "
                        + "getprop ro.build.version.sdk; getprop ro.build.display.id",
                r -> a.showText("Sistema", r.text()))));

        LinearLayout mods = a.card(root, "Súper módulos");
        mods.addView(a.hint("Desde el menú principal tienes: Gestos sin franjas, Terminal, Apps "
                + "avanzadas, Resolución y DPI, Overlays del sistema, Editor de ajustes, "
                + "Rendimiento pro y Captura y grabación."));
    }

    // ------------------------------------------------------------------ Gestos sin franjas

    static void rawTouch(BaseActivity a, LinearLayout root) {
        LinearLayout info = a.card(root, "El problema de las franjas");
        info.addView(a.hint("Las franjas de los bordes son ventanas invisibles: lo que queda debajo "
                + "no recibe esos toques. NXTLock ya reenvía a la app de detrás los toques que no "
                + "son un gesto asignado, pero un deslizamiento asignado sí se queda con el toque. "
                + "Con Shizuku se puede leer el panel táctil directamente: no hay ninguna ventana "
                + "encima y las apps funcionan con total normalidad."));

        LinearLayout raw = a.card(root, "Modo sin franjas");
        if (a.needShizuku(raw)) {
            // El aviso ya muestra cómo activar Shizuku.
        } else {
            raw.addView(a.toggle("Leer el panel táctil con Shizuku", a.prefs.rawTouch(),
                    (b, c) -> a.prefs.putB(Prefs.K_RAW, c)));
            raw.addView(a.infoRow("Estado", RawTouchDetector.status));
            raw.addView(a.hint("En este modo la app de detrás también recibe los toques del borde "
                    + "(por ejemplo, un deslizamiento hacia arriba también mueve la lista). Por eso "
                    + "conviene dejar los gestos de borde solo donde no estorben. Necesita el "
                    + "servicio de accesibilidad activo y que Shizuku esté en marcha."));
            raw.addView(a.button("Actualizar estado", a::rebuild));
        }

        LinearLayout strips = a.card(root, "Franjas (modo normal)");
        strips.addView(a.prefToggle("Reenviar a la app de detrás los toques sin gesto",
                Prefs.K_PASS, true));
        strips.addView(a.prefSlider("Grosor", Prefs.K_WIDTH, 6, 48, 16, " dp"));
        strips.addView(a.prefSlider("Largo de la franja", Prefs.K_STRIP_LEN, 20, 100, 60, " %"));
        strips.addView(a.prefChoice("Posición", Prefs.K_STRIP_POS,
                new String[] {"Arriba / izquierda", "Centro", "Abajo / derecha"}, 1));
        strips.addView(a.prefToggle("Mostrar las franjas (para ajustarlas)", Prefs.K_SHOW, false));
        strips.addView(a.hint("Una franja más corta y delgada deja más pantalla libre. Reenviar toques "
                + "funciona con taps y deslizamientos; un arrastre largo se reproduce al soltar."));
    }

    // ------------------------------------------------------------------ Terminal

    private static final String[][] QUICK = {
            {"Batería", "dumpsys battery"},
            {"Apps de usuario", "pm list packages -3"},
            {"Memoria", "cat /proc/meminfo | head -8"},
            {"Almacenamiento", "df -h /data"},
            {"Procesador", "cat /proc/cpuinfo | tail -12"},
            {"Propiedades", "getprop | head -60"},
            {"Pantalla", "wm size; wm density"},
            {"Red", "ip addr show wlan0"},
    };

    static void terminal(BaseActivity a, LinearLayout root) {
        if (a.needShizuku(root)) {
            return;
        }
        LinearLayout c = a.card(root, "Terminal");
        c.addView(a.hint("Cada comando se ejecuta por separado con permisos de "
                + (ShizukuHelper.uid() == 0 ? "root." : "ADB (shell).")
                + " No hay sesión: cada línea es independiente."));
        final EditText in = a.input("Comando, por ejemplo: pm list packages", "", true);
        c.addView(in);
        final TextView out = a.text("", 12, false, 0xFF1B1F23);
        out.setTypeface(android.graphics.Typeface.MONOSPACE);
        out.setTextIsSelectable(true);
        out.setBackground(a.rounded(0xFFF0F2F5, 12));
        out.setPadding(a.dp(12), a.dp(10), a.dp(12), a.dp(10));
        c.addView(a.button("Ejecutar", () -> {
            String cmd = in.getText().toString().trim();
            if (cmd.isEmpty()) {
                return;
            }
            out.setText("Ejecutando…");
            a.sh(cmd, r -> out.setText(r.text()));
        }));
        c.addView(out, a.margins(0, 10, 0, 0));
        c.addView(a.button("Copiar salida", () -> a.copy("terminal", out.getText().toString())));

        LinearLayout q = a.card(root, "Comandos rápidos");
        for (String[] item : QUICK) {
            q.addView(a.button(item[0], () -> {
                in.setText(item[1]);
                out.setText("Ejecutando…");
                a.sh(item[1], r -> out.setText(r.text()));
            }));
        }
    }

    // ------------------------------------------------------------------ Apps avanzadas

    private static boolean showSystem;
    private static String appFilter = "";

    static void debloat(BaseActivity a, LinearLayout root) {
        if (a.needShizuku(root)) {
            return;
        }
        LinearLayout top = a.card(root, "Apps del sistema y de usuario");
        top.addView(a.hint("Desactivar una app de sistema es reversible; desinstalar para el usuario 0 "
                + "también (se puede reinstalar desde aquí). Las apps críticas están protegidas."));
        top.addView(a.toggle("Mostrar apps del sistema", showSystem, (b, c) -> {
            showSystem = c;
            a.rebuild();
        }));
        EditText search = a.input("Buscar por nombre o paquete", appFilter, false);
        search.setSingleLine(true);
        search.setOnEditorActionListener((v, id, e) -> {
            appFilter = v.getText().toString().trim().toLowerCase(Locale.ROOT);
            a.rebuild();
            return true;
        });
        top.addView(search);
        top.addView(a.button("Buscar", () -> {
            appFilter = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            a.rebuild();
        }));

        PackageManager pm = a.getPackageManager();
        List<ApplicationInfo> all = pm.getInstalledApplications(
                PackageManager.MATCH_DISABLED_COMPONENTS | PackageManager.MATCH_UNINSTALLED_PACKAGES);
        final List<String[]> rows = new ArrayList<>();
        for (ApplicationInfo ai : all) {
            boolean sys = (ai.flags & (ApplicationInfo.FLAG_SYSTEM
                    | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
            if (sys && !showSystem) {
                continue;
            }
            String label = String.valueOf(pm.getApplicationLabel(ai));
            if (!appFilter.isEmpty() && !label.toLowerCase(Locale.ROOT).contains(appFilter)
                    && !ai.packageName.contains(appFilter)) {
                continue;
            }
            String state = !ai.enabled ? "Desactivada" : sys ? "Sistema" : "Usuario";
            rows.add(new String[] {label, ai.packageName, state});
        }
        Collections.sort(rows, (x, y) -> x[0].compareToIgnoreCase(y[0]));

        LinearLayout list = a.card(root, rows.size() + " apps"
                + (rows.size() > 120 ? " (se muestran 120, usa el buscador)" : ""));
        int n = 0;
        for (String[] r : rows) {
            if (n++ >= 120) {
                break;
            }
            list.addView(a.menuRow(R.drawable.ic_m_debloat, 0xFFC92A2A, r[0],
                    r[1] + "  -  " + r[2], () -> appActions(a, r[0], r[1])));
        }
    }

    private static boolean isProtected(String pkg) {
        for (String p : PROTECTED) {
            if (p.equals(pkg)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isDefaultLauncher(BaseActivity a, String pkg) {
        Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        android.content.pm.ResolveInfo ri = a.getPackageManager().resolveActivity(home,
                PackageManager.MATCH_DEFAULT_ONLY);
        return ri != null && ri.activityInfo != null && pkg.equals(ri.activityInfo.packageName);
    }

    private static void appActions(BaseActivity a, String label, String pkg) {
        boolean prot = isProtected(pkg) || isDefaultLauncher(a, pkg);
        String[] items = {"Detener (forzar cierre)", "Desactivar", "Activar",
                "Desinstalar para el usuario 0", "Reinstalar (si fue desinstalada)",
                "Borrar datos", "Abrir información de la app"};
        a.choose(label + (prot ? "  [protegida]" : ""), items, -1, which -> {
            String q = ShizukuHelper.q(pkg);
            switch (which) {
                case 0:
                    a.sh("am force-stop " + q, r -> a.toast(r.ok() ? "Detenida" : r.text()));
                    break;
                case 1:
                    if (prot) {
                        a.toast("Esta app está protegida");
                        return;
                    }
                    a.confirm("Desactivar " + label, "Se puede volver a activar desde aquí.", () ->
                            a.sh("pm disable-user --user 0 " + q, r -> {
                                a.toast(r.text());
                                a.rebuild();
                            }));
                    break;
                case 2:
                    a.sh("pm enable " + q, r -> {
                        a.toast(r.text());
                        a.rebuild();
                    });
                    break;
                case 3:
                    if (prot) {
                        a.toast("Esta app está protegida");
                        return;
                    }
                    a.confirm("Desinstalar " + label, "Se quita solo para el usuario 0 y se puede "
                            + "reinstalar desde aquí. Si dudas, usa «Desactivar».", () ->
                            a.sh("pm uninstall -k --user 0 " + q, r -> {
                                a.toast(r.text());
                                a.rebuild();
                            }));
                    break;
                case 4:
                    a.sh("cmd package install-existing --user 0 " + q, r -> {
                        a.toast(r.text());
                        a.rebuild();
                    });
                    break;
                case 5:
                    if (prot) {
                        a.toast("Esta app está protegida");
                        return;
                    }
                    a.confirm("Borrar datos de " + label, "Se perderán sus datos y ajustes.", () ->
                            a.sh("pm clear " + q, r -> a.toast(r.text())));
                    break;
                default:
                    a.startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:" + pkg)));
                    break;
            }
        });
    }

    // ------------------------------------------------------------------ Resolución y DPI

    private static final String KEEP = "/data/local/tmp/nxt_keep";

    static void density(BaseActivity a, LinearLayout root) {
        if (a.needShizuku(root)) {
            return;
        }
        LinearLayout cur = a.card(root, "Valores actuales");
        final TextView info = a.text("Leyendo…", 14, false, 0xFF1B1F23);
        cur.addView(info);
        a.sh("wm size; wm density", r -> info.setText(r.text()));
        cur.addView(a.hint("Cada cambio tiene una cuenta atrás de 15 segundos: si no lo confirmas, "
                + "vuelve solo al valor anterior (incluso si no ves bien la pantalla)."));

        LinearLayout d = a.card(root, "Densidad (DPI)");
        int[] presets = {320, 360, 400, 420, 440, 480, 520};
        for (int p : presets) {
            d.addView(a.button(p + " dpi", () -> apply(a, "density", String.valueOf(p))));
        }
        final EditText dpi = a.input("DPI personalizado (120 a 800)", "", false);
        dpi.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        d.addView(dpi);
        d.addView(a.button("Aplicar DPI personalizado", () -> {
            String v = dpi.getText().toString().trim();
            try {
                int n = Integer.parseInt(v);
                if (n < 120 || n > 800) {
                    a.toast("Usa un valor entre 120 y 800");
                    return;
                }
                apply(a, "density", String.valueOf(n));
            } catch (NumberFormatException e) {
                a.toast("Número inválido");
            }
        }));
        d.addView(a.button("Restablecer densidad", () ->
                a.sh("wm density reset", r -> a.toast("Restablecida"))));

        LinearLayout s = a.card(root, "Resolución");
        final EditText size = a.input("Ancho x alto, por ejemplo 1080x2400", "", false);
        s.addView(size);
        s.addView(a.button("Aplicar resolución", () -> {
            String v = size.getText().toString().trim();
            if (!v.matches("\\d{3,4}x\\d{3,4}")) {
                a.toast("Formato: 1080x2400");
                return;
            }
            apply(a, "size", v);
        }));
        s.addView(a.button("Restablecer resolución", () ->
                a.sh("wm size reset", r -> a.toast("Restablecida"))));
    }

    private static void apply(BaseActivity a, String what, String value) {
        // El revertir corre en el propio shell, así vuelve aunque la app deje de responder.
        String back = what.equals("density") ? "wm density reset" : "wm size reset";
        String cmd = "rm -f " + KEEP + "; wm " + what + " " + value
                + "; nohup sh -c 'sleep 16; [ -f " + KEEP + " ] || " + back
                + "' >/dev/null 2>&1 &";
        a.sh(cmd, r -> {
            final android.app.AlertDialog[] dlg = new android.app.AlertDialog[1];
            final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
            final int[] left = {15};
            dlg[0] = new android.app.AlertDialog.Builder(a)
                    .setTitle("¿Mantener este cambio?")
                    .setMessage("Se revierte en 15 s")
                    .setCancelable(false)
                    .setPositiveButton("Mantener", (x, y) -> {
                        h.removeCallbacksAndMessages(null);
                        ShizukuHelper.run("touch " + KEEP, null);
                    })
                    .setNegativeButton("Revertir", (x, y) -> {
                        h.removeCallbacksAndMessages(null);
                        ShizukuHelper.run(back, null);
                    }).create();
            dlg[0].show();
            h.postDelayed(new Runnable() {
                @Override
                public void run() {
                    left[0]--;
                    if (left[0] <= 0) {
                        try {
                            dlg[0].dismiss();
                        } catch (Exception ignored) {
                            // Ya estaba cerrado.
                        }
                        ShizukuHelper.run(back, null);
                        return;
                    }
                    dlg[0].setMessage("Se revierte en " + left[0] + " s");
                    h.postDelayed(this, 1000);
                }
            }, 1000);
        });
    }

    // ------------------------------------------------------------------ Overlays del sistema

    private static String overlayFilter = "";
    private static int overlayCat;
    private static final String[] CATS = {"Todos", "Fuentes", "Íconos", "Formas", "Colores",
            "Navegación"};
    private static final String[][] CAT_KEYS = {{""}, {"font"}, {"icon", "wifi", "signal", "mobile",
            "battery"}, {"shape"}, {"color", "accent", "theme"}, {"navbar", "nav", "gesture"}};

    static void overlays(BaseActivity a, LinearLayout root) {
        if (a.needShizuku(root)) {
            return;
        }
        LinearLayout top = a.card(root, "Overlays (RRO) instalados");
        top.addView(a.hint("Los overlays son temas que el fabricante o tú instalaste: fuentes, "
                + "íconos de Wi-Fi y señal, formas, colores. NXTLock no incluye paquetes propios; "
                + "aquí puedes activar, cambiar y desactivar los que ya tengas en el teléfono "
                + "(por ejemplo, de una ROM, de TCL o instalados desde otra app). Si no hay "
                + "ninguno de una categoría, tu teléfono no la ofrece."));
        top.addView(a.button("Categoría: " + CATS[overlayCat], () ->
                a.choose("Categoría", CATS, overlayCat, w -> {
                    overlayCat = w;
                    a.rebuild();
                })));
        EditText search = a.input("Buscar", overlayFilter, false);
        search.setSingleLine(true);
        top.addView(search);
        top.addView(a.button("Buscar", () -> {
            overlayFilter = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            a.rebuild();
        }));
        final LinearLayout list = a.card(root, "Cargando…");
        a.sh("cmd overlay list", r -> {
            list.removeAllViews();
            List<String[]> items = new ArrayList<>();
            String target = "";
            for (String line : r.out.split("\n")) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("---")) {
                    continue;
                }
                if (t.startsWith("[x]") || t.startsWith("[ ]")) {
                    items.add(new String[] {t.substring(3).trim(), target, t.startsWith("[x]") ? "1" : "0"});
                } else if (!line.startsWith(" ") && !line.startsWith("\t")) {
                    target = t;
                }
            }
            int shown = 0;
            list.addView(a.text(items.size() + " overlays en total", 17, true, 0xFF1B1F23));
            for (String[] it : items) {
                String low = it[0].toLowerCase(Locale.ROOT);
                if (!overlayFilter.isEmpty() && !low.contains(overlayFilter)) {
                    continue;
                }
                boolean match = false;
                for (String k : CAT_KEYS[overlayCat]) {
                    if (low.contains(k)) {
                        match = true;
                        break;
                    }
                }
                if (!match || shown >= 150) {
                    continue;
                }
                shown++;
                final String pkg = it[0];
                list.addView(a.toggle(pkg + "\n(" + it[1] + ")", it[2].equals("1"), (b, c) ->
                        a.sh("cmd overlay " + (c ? "enable" : "disable") + " --user 0 "
                                + ShizukuHelper.q(pkg), rr -> {
                            if (!rr.ok()) {
                                a.toast(rr.text());
                            }
                        })));
            }
            if (shown == 0) {
                list.addView(a.hint("No hay overlays con ese filtro."));
            }
        });
    }

    // ------------------------------------------------------------------ Editor de ajustes

    private static String edNs = "secure";
    private static String edFilter = "";

    static void editor(BaseActivity a, LinearLayout root) {
        if (a.needShizuku(root)) {
            return;
        }
        LinearLayout top = a.card(root, "Editor de ajustes");
        top.addView(a.hint("Cambiar ajustes al azar puede dejar el teléfono inestable. Anota el valor "
                + "original antes de editar."));
        top.addView(a.button("Tabla: " + edNs, () -> a.choose("Tabla",
                new String[] {"system", "secure", "global"},
                edNs.equals("system") ? 0 : edNs.equals("secure") ? 1 : 2, w -> {
                    edNs = new String[] {"system", "secure", "global"}[w];
                    a.rebuild();
                })));
        EditText search = a.input("Filtrar por nombre", edFilter, false);
        search.setSingleLine(true);
        top.addView(search);
        top.addView(a.button("Buscar", () -> {
            edFilter = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            a.rebuild();
        }));
        top.addView(a.button("Agregar o cambiar un ajuste", () -> editDialog(a, "", "")));

        final LinearLayout list = a.card(root, "Cargando…");
        a.sh("settings list " + edNs, r -> {
            list.removeAllViews();
            List<String> lines = new ArrayList<>();
            for (String l : r.out.split("\n")) {
                int eq = l.indexOf('=');
                if (eq > 0 && (edFilter.isEmpty() || l.substring(0, eq).toLowerCase(Locale.ROOT)
                        .contains(edFilter))) {
                    lines.add(l);
                }
            }
            list.addView(a.text(lines.size() + " ajustes" + (lines.size() > 150
                    ? " (se muestran 150)" : ""), 17, true, 0xFF1B1F23));
            int n = 0;
            for (String l : lines) {
                if (n++ >= 150) {
                    break;
                }
                int eq = l.indexOf('=');
                final String k = l.substring(0, eq);
                final String v = l.substring(eq + 1);
                String shown = v.length() > 90 ? v.substring(0, 90) + "…" : v;
                list.addView(a.menuRow(R.drawable.ic_m_editor, 0xFF1098AD, k, shown,
                        () -> editDialog(a, k, v)));
            }
        });
    }

    private static void editDialog(BaseActivity a, String key, String value) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(a.dp(20), a.dp(8), a.dp(20), 0);
        final EditText k = a.input("Nombre", key, true);
        final EditText v = a.input("Valor", value, true);
        box.addView(k);
        box.addView(v);
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(a)
                .setTitle("Tabla " + edNs).setView(box)
                .setPositiveButton("Guardar", (d, w) -> {
                    String kk = k.getText().toString().trim();
                    if (kk.isEmpty()) {
                        return;
                    }
                    a.sh("settings put " + edNs + " " + ShizukuHelper.q(kk) + " "
                            + ShizukuHelper.q(v.getText().toString()), r -> {
                        a.toast(r.ok() ? "Guardado" : r.text());
                        a.rebuild();
                    });
                })
                .setNegativeButton("Cancelar", null);
        if (!key.isEmpty()) {
            b.setNeutralButton("Borrar", (d, w) -> a.confirm("Borrar " + key,
                    "Se elimina de la tabla " + edNs + ".", () ->
                            a.sh("settings delete " + edNs + " " + ShizukuHelper.q(key), r -> {
                                a.toast(r.ok() ? "Borrado" : r.text());
                                a.rebuild();
                            })));
        }
        b.show();
    }

    // ------------------------------------------------------------------ Rendimiento pro

    static void perf(BaseActivity a, LinearLayout root) {
        if (a.needShizuku(root)) {
            return;
        }
        LinearLayout c = a.card(root, "Compilación de apps (ART)");
        c.addView(a.hint("Compilar las apps puede abrirlas más rápido, pero tarda varios minutos y "
                + "consume batería. Mantén el teléfono cargando."));
        c.addView(a.button("Compilar todas (speed-profile)", () -> run(a,
                "cmd package compile -m speed-profile -a", true)));
        c.addView(a.button("Compilar todas (speed, más espacio)", () -> run(a,
                "cmd package compile -m speed -a", true)));
        c.addView(a.button("Revertir compilación (verify)", () -> run(a,
                "cmd package compile --reset -a", true)));

        LinearLayout m = a.card(root, "Memoria y almacenamiento");
        m.addView(a.button("Vaciar cachés de todas las apps", () -> run(a,
                "pm trim-caches 999G", false)));
        m.addView(a.button("Cerrar procesos en segundo plano", () -> run(a, "am kill-all", false)));
        m.addView(a.button("Mantenimiento de almacenamiento (fstrim)", () -> run(a,
                "sm fstrim", true)));
        m.addView(a.button("Ver memoria libre", () -> run(a,
                "cat /proc/meminfo | head -6", false)));

        LinearLayout g = a.card(root, "Animaciones y rendimiento gráfico");
        g.addView(a.button("Renderizador: ver el actual", () -> run(a,
                "getprop debug.hwui.renderer; getprop ro.hwui.use_vulkan", false)));
        g.addView(a.button("Forzar 4x MSAA (reinicia apps)", () -> run(a,
                "setprop debug.egl.force_msaa true", false)));
        g.addView(a.button("Quitar el 4x MSAA", () -> run(a,
                "setprop debug.egl.force_msaa false", false)));
    }

    private static void run(BaseActivity a, String cmd, boolean slow) {
        if (slow) {
            a.toast("Puede tardar; espera el resultado");
        }
        a.sh(cmd, r -> a.showText("Resultado", r.text()));
    }

    // ------------------------------------------------------------------ Captura y grabación

    private static Process recProc;
    private static String recFile;

    static void screenRec(BaseActivity a, LinearLayout root) {
        if (a.needShizuku(root)) {
            return;
        }
        LinearLayout s = a.card(root, "Captura de pantalla");
        s.addView(a.hint("Se guardan en Imágenes/NXTLock."));
        s.addView(a.button("Hacer captura ahora", () -> {
            String name = "NXTLock_" + stamp() + ".png";
            a.sh("mkdir -p /sdcard/Pictures/NXTLock; screencap -p /sdcard/Pictures/NXTLock/"
                    + name + "; am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d "
                    + "file:///sdcard/Pictures/NXTLock/" + name + " >/dev/null",
                    r -> a.toast(r.ok() ? "Guardada: " + name : r.text()));
        }));

        LinearLayout v = a.card(root, "Grabación de pantalla");
        v.addView(a.hint("Sin el límite de 3 minutos de la grabadora estándar. Se guardan en "
                + "Películas/NXTLock. No graba audio."));
        boolean rec = recProc != null;
        v.addView(a.infoRow("Estado", rec ? "Grabando: " + recFile : "Detenida"));
        if (!rec) {
            v.addView(a.prefChoice("Calidad", "rec_quality",
                    new String[] {"Baja (4 Mbps)", "Media (8 Mbps)", "Alta (16 Mbps)"}, 1));
            v.addView(a.prefChoice("Límite", "rec_limit",
                    new String[] {"3 minutos", "10 minutos", "30 minutos"}, 1));
            v.addView(a.button("Empezar a grabar", () -> {
                int q = a.prefs.i("rec_quality", 1);
                int l = a.prefs.i("rec_limit", 1);
                String rate = q == 0 ? "4000000" : q == 1 ? "8000000" : "16000000";
                int secs = l == 0 ? 180 : l == 1 ? 600 : 1800;
                recFile = "NXTLock_" + stamp() + ".mp4";
                String cmd = "mkdir -p /sdcard/Movies/NXTLock; exec screenrecord --bit-rate " + rate
                        + " --time-limit " + secs + " /sdcard/Movies/NXTLock/" + recFile;
                try {
                    recProc = ShizukuHelper.spawn(cmd);
                    a.toast("Grabando…");
                } catch (Exception e) {
                    a.toast("No se pudo iniciar: " + e);
                }
                a.rebuild();
            }));
        } else {
            v.addView(a.button("Detener y guardar", () -> {
                a.sh("pkill -2 screenrecord || kill -2 $(pidof screenrecord)", r -> {
                    try {
                        recProc.destroy();
                    } catch (Exception ignored) {
                        // Ya había terminado.
                    }
                    recProc = null;
                    a.toast("Guardada en Películas/NXTLock");
                    a.rebuild();
                });
            }));
        }
        v.addView(a.button("Borrar grabaciones y capturas de NXTLock", () ->
                a.confirm("Borrar", "Se eliminan los archivos creados por este módulo.", () ->
                        a.sh("rm -rf /sdcard/Movies/NXTLock /sdcard/Pictures/NXTLock",
                                r -> a.toast("Borrados")))));
    }

    private static String stamp() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
    }

    // ------------------------------------------------------------------ utilidades

    private static boolean installed(BaseActivity a) {
        try {
            a.getPackageManager().getPackageInfo(ShizukuHelper.PKG, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static void web(BaseActivity a, String url) {
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            a.toast("No hay navegador");
        }
    }
}
