package com.nxtlock;

import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Módulos de personalización de la interfaz: ajustes rápidos, íconos, reloj, carga y arranque. */
final class PagesCustom {

    private static final int[] PALETTE = {0xFFFFFFFF, 0xFF000000, 0xFF1E7BFF, 0xFF2ECC71,
            0xFFFFC107, 0xFFFF5A5F, 0xFFBE4BDB, 0xFF00BCD4, 0xFFFF9800};

    private PagesCustom() {
    }

    // ------------------------------------------------------------------ Ajustes rápidos

    private static final String[][] TILES = {
            {"internet", "Internet"}, {"wifi", "Wi-Fi"}, {"cell", "Datos móviles"},
            {"bt", "Bluetooth"}, {"dnd", "No molestar"}, {"flashlight", "Linterna"},
            {"rotation", "Rotación automática"}, {"battery", "Ahorro de batería"},
            {"airplane", "Modo avión"}, {"location", "Ubicación"}, {"hotspot", "Zona Wi-Fi"},
            {"inversion", "Invertir colores"}, {"saver", "Ahorro de datos"},
            {"dark", "Modo oscuro"}, {"cast", "Transmitir"}, {"night", "Luz nocturna"},
            {"alarm", "Alarma"}, {"colorcorrection", "Corrección de color"}, {"nfc", "NFC"},
            {"reduce_brightness", "Atenuación extra"}, {"controls", "Controles de casa"},
            {"wallet", "Cartera"}, {"qr_code_scanner", "Escáner QR"},
            {"onehanded", "Modo a una mano"}, {"screenrecord", "Grabar pantalla"},
            {"custom(com.nxtlock/.tiles.GesturesTile)", "NXTLock: Gestos"},
            {"custom(com.nxtlock/.tiles.TorchTile)", "NXTLock: Linterna"},
            {"custom(com.nxtlock/.tiles.AwakeTile)", "NXTLock: Pantalla activa"},
    };

    private static final String DEFAULT_TILES = "internet,bt,flashlight,dnd,alarm,airplane,controls,"
            + "wallet,rotation,battery,cast,screenrecord,night,dark";

    private static String tileName(String spec) {
        for (String[] t : TILES) {
            if (t[0].equals(spec)) {
                return t[1];
            }
        }
        return spec;
    }

    /** Guarda un ajuste seguro: directo si hay permiso, si no por Shizuku. */
    private static void putSecure(BaseActivity a, String key, String value, Runnable done) {
        if (Sys.putString(a, Sys.SECURE, key, value)) {
            done.run();
        } else if (ShizukuHelper.ready()) {
            a.sh("settings put secure " + key + " " + ShizukuHelper.q(value), r -> done.run());
        } else {
            a.toast("Falta el permiso por ADB o Shizuku");
        }
    }

    static void qs(BaseActivity a, LinearLayout root) {
        if (!a.canWriteSecure() && !ShizukuHelper.ready()) {
            a.needSecure(root);
        }
        String cur = Sys.getString(a, Sys.SECURE, "sysui_qs_tiles");
        if (cur == null || cur.isEmpty() || cur.equals("default")) {
            cur = DEFAULT_TILES;
        }
        final List<String> tiles = new ArrayList<>();
        for (String t : splitSpecs(cur)) {
            tiles.add(t);
        }

        LinearLayout c = a.card(root, "Mosaicos del panel");
        c.addView(a.hint("Ordena, quita o agrega mosaicos. Los primeros aparecen en el panel "
                + "rápido. Si TCL UI usa su propia lista, el cambio puede no verse."));
        for (int i = 0; i < tiles.size(); i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = a.text((i + 1) + ".  " + tileName(tiles.get(i)), 15, false, 0xFF1B1F23);
            row.addView(name, new LinearLayout.LayoutParams(0, BaseActivity.WRAP, 1f));
            row.addView(iconBtn(a, R.drawable.ic_ui_up, () -> {
                if (idx > 0) {
                    Collections.swap(tiles, idx, idx - 1);
                    saveTiles(a, tiles);
                }
            }));
            row.addView(iconBtn(a, R.drawable.ic_ui_down, () -> {
                if (idx < tiles.size() - 1) {
                    Collections.swap(tiles, idx, idx + 1);
                    saveTiles(a, tiles);
                }
            }));
            row.addView(iconBtn(a, R.drawable.ic_ui_cross, () -> {
                tiles.remove(idx);
                saveTiles(a, tiles);
            }));
            c.addView(row);
        }
        c.addView(a.button("Agregar un mosaico", () -> {
            final List<String[]> free = new ArrayList<>();
            for (String[] t : TILES) {
                if (!tiles.contains(t[0])) {
                    free.add(t);
                }
            }
            String[] names = new String[free.size()];
            for (int i = 0; i < names.length; i++) {
                names[i] = free.get(i)[1];
            }
            a.choose("Agregar", names, -1, w -> {
                tiles.add(free.get(w)[0]);
                saveTiles(a, tiles);
            });
        }));
        c.addView(a.button("Restablecer la lista de fábrica", () ->
                putSecure(a, "sysui_qs_tiles", "default", a::rebuild)));

        LinearLayout q = a.card(root, "Panel rápido (parte superior)");
        q.addView(a.slider("Mosaicos visibles al deslizar una vez", 2, 8,
                Sys.getInt(a, Sys.SECURE, "sysui_qqs_count", 4), "", v ->
                        putSecure(a, "sysui_qqs_count", String.valueOf(v), () -> { })));
        q.addView(a.hint("Para agregar los mosaicos de NXTLock también puedes usar el lápiz de "
                + "editar del panel de TCL UI."));
    }

    /** Separa por comas sin romper «custom(paquete/clase)». */
    private static List<String> splitSpecs(String csv) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        StringBuilder sb = new StringBuilder();
        for (char ch : csv.toCharArray()) {
            if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
            }
            if (ch == ',' && depth == 0) {
                if (sb.length() > 0) {
                    out.add(sb.toString().trim());
                }
                sb.setLength(0);
            } else {
                sb.append(ch);
            }
        }
        if (sb.length() > 0) {
            out.add(sb.toString().trim());
        }
        return out;
    }

    private static void saveTiles(BaseActivity a, List<String> tiles) {
        putSecure(a, "sysui_qs_tiles", String.join(",", tiles), a::rebuild);
    }

    private static ImageView iconBtn(BaseActivity a, int res, Runnable r) {
        ImageView v = a.icon(res, 22, 0xFF6B7280);
        v.setPadding(a.dp(9), a.dp(9), a.dp(9), a.dp(9));
        v.setLayoutParams(new LinearLayout.LayoutParams(a.dp(40), a.dp(40)));
        v.setOnClickListener(x -> r.run());
        return v;
    }

    // ------------------------------------------------------------------ Íconos de la barra

    static void statusIcons(BaseActivity a, LinearLayout root) {
        LinearLayout pv = a.card(root, "Vista previa");
        int style = a.prefs.i(StatusIconsOverlay.K_STYLE, 0);
        int color = a.prefs.i(StatusIconsOverlay.K_COLOR, 0xFFFFFFFF);
        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        bar.setBackground(a.rounded(0xFF1B1F23, 12));
        bar.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
        StatusIconsOverlay.IconView w = new StatusIconsOverlay.IconView(a,
                StatusIconsOverlay.IconView.WIFI, style, color);
        w.set(3, false);
        StatusIconsOverlay.IconView s = new StatusIconsOverlay.IconView(a,
                StatusIconsOverlay.IconView.SIGNAL, style, color);
        s.set(3, false);
        StatusIconsOverlay.IconView b = new StatusIconsOverlay.IconView(a,
                StatusIconsOverlay.IconView.BATTERY, style, color);
        b.set(72, false);
        int sz = a.dp(a.prefs.i(StatusIconsOverlay.K_SIZE, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.setMargins(a.dp(4), 0, a.dp(4), 0);
        bar.addView(w, lp);
        bar.addView(s, lp);
        bar.addView(b, new LinearLayout.LayoutParams(Math.round(sz * 1.5f), sz));
        pv.addView(bar, a.margins(0, 10, 0, 0));

        LinearLayout c = a.card(root, "Íconos propios");
        c.addView(a.hint("NXTLock dibuja sus propios íconos de Wi-Fi, señal y batería sobre la barra "
                + "de estado, con el estilo que elijas. Necesita el servicio de accesibilidad "
                + "activo. Para que no se vean duplicados, oculta los originales abajo."));
        c.addView(a.prefToggle("Activar íconos propios", StatusIconsOverlay.K_ON, false));
        c.addView(a.prefChoice("Estilo", StatusIconsOverlay.K_STYLE,
                StatusIconsOverlay.STYLES, 0));
        c.addView(a.colorRow("Color", color, PALETTE, v ->
                a.prefs.putI(StatusIconsOverlay.K_COLOR, v)));
        c.addView(a.prefSlider("Tamaño", StatusIconsOverlay.K_SIZE, 12, 28, 16, " dp"));
        c.addView(a.prefSlider("Distancia al borde derecho", StatusIconsOverlay.K_OFFSET, 0, 120,
                12, " dp"));
        c.addView(a.prefToggle("Mostrar Wi-Fi", StatusIconsOverlay.K_WIFI, true));
        c.addView(a.prefToggle("Mostrar señal móvil", StatusIconsOverlay.K_SIGNAL, true));
        c.addView(a.prefToggle("Mostrar batería", StatusIconsOverlay.K_BATT, true));
        if (!ShizukuHelper.ready() && !a.canWriteSecure()) {
            c.addView(a.hint("La señal móvil real necesita el permiso de lectura del estado del "
                    + "teléfono (se concede desde el Centro Shizuku); sin él se muestra fija."));
        }

        LinearLayout h = a.card(root, "Ocultar los íconos originales");
        if (!a.canWriteSecure()) {
            a.needSecure(h);
        }
        h.addView(hideToggle(a, "Ocultar el Wi-Fi original", "wifi"));
        h.addView(hideToggle(a, "Ocultar la señal móvil original", "mobile"));
        h.addView(hideToggle(a, "Ocultar la batería original", "battery"));

        LinearLayout p = a.card(root, "Paquetes de íconos del sistema");
        p.addView(a.hint("Con Shizuku puedes activar paquetes de íconos de Wi-Fi y señal que ya "
                + "tenga tu teléfono (overlays)."));
        p.addView(a.button("Abrir Overlays del sistema", () -> openModule(a, "overlays")));
    }

    private static android.view.View hideToggle(BaseActivity a, String label, String slot) {
        String cur = Sys.getString(a, Sys.SECURE, "icon_blacklist");
        boolean on = cur != null && java.util.Arrays.asList(cur.split(",")).contains(slot);
        return a.toggle(label, on, (b, c) -> {
            if (!Sys.setIconHidden(a, slot, c)) {
                a.toast("Falta el permiso por ADB");
            }
        });
    }

    private static void openModule(BaseActivity a, String id) {
        android.content.Intent i = new android.content.Intent(a, ModuleActivity.class);
        i.putExtra(ModuleActivity.EXTRA_ID, id);
        a.startActivity(i);
    }

    // ------------------------------------------------------------------ Reloj y fuentes

    private static final String[] FORMATS = {"24 horas", "12 horas", "24 horas con segundos",
            "12 horas con segundos"};

    static void clock(BaseActivity a, LinearLayout root) {
        String font = a.prefs.s(ClockOverlay.K_FONT, "sans-serif");
        boolean bold = a.prefs.b(ClockOverlay.K_BOLD, false);

        LinearLayout pv = a.card(root, "Vista previa");
        TextClock t = new TextClock(a);
        String pat = ClockOverlay.pattern(a.prefs.i(ClockOverlay.K_FMT, 0),
                a.prefs.b(ClockOverlay.K_DATE, false));
        t.setFormat24Hour(pat);
        t.setFormat12Hour(pat);
        t.setTypeface(FontStore.load(a, font, bold));
        t.setTextSize(a.prefs.i(ClockOverlay.K_SIZE, 15));
        t.setTextColor(a.prefs.i(ClockOverlay.K_COLOR, 0xFFFFFFFF));
        t.setGravity(Gravity.CENTER);
        t.setBackground(a.rounded(0xFF1B1F23, 12));
        t.setPadding(a.dp(12), a.dp(14), a.dp(12), a.dp(14));
        pv.addView(t, a.margins(0, 10, 0, 0));

        LinearLayout c = a.card(root, "Reloj de la barra de estado");
        c.addView(a.hint("NXTLock dibuja su propio reloj sobre la barra de estado. Necesita el "
                + "servicio de accesibilidad activo."));
        c.addView(a.prefToggle("Activar reloj propio", ClockOverlay.K_ON, false));
        c.addView(a.prefChoice("Posición", ClockOverlay.K_POS,
                new String[] {"Izquierda", "Centro", "Derecha"}, 0));
        c.addView(a.prefSlider("Distancia al borde", ClockOverlay.K_OFFSET, 0, 160, 12, " dp"));
        c.addView(a.prefChoice("Formato", ClockOverlay.K_FMT, FORMATS, 0));
        c.addView(a.prefToggle("Mostrar el día y la fecha", ClockOverlay.K_DATE, false));
        c.addView(a.prefSlider("Tamaño", ClockOverlay.K_SIZE, 10, 32, 15, " sp"));
        c.addView(a.prefToggle("Negrita", ClockOverlay.K_BOLD, false));
        c.addView(a.colorRow("Color", a.prefs.i(ClockOverlay.K_COLOR, 0xFFFFFFFF), PALETTE, v ->
                a.prefs.putI(ClockOverlay.K_COLOR, v)));
        String cur = Sys.getString(a, Sys.SECURE, "icon_blacklist");
        boolean hidden = cur != null && java.util.Arrays.asList(cur.split(",")).contains("clock");
        c.addView(a.toggle("Ocultar el reloj original", hidden, (b, on) -> {
            if (!Sys.setIconHidden(a, "clock", on)) {
                a.toast("Falta el permiso por ADB");
            }
        }));

        LinearLayout f = a.card(root, "Fuente");
        f.addView(a.infoRow("Fuente actual", FontStore.label(font)));
        f.addView(a.button("Elegir fuente", () -> chooseFont(a)));
        f.addView(a.button("Importar un archivo .ttf o .otf", () -> importFont(a)));
        if (!FontStore.custom(a).isEmpty()) {
            f.addView(a.button("Borrar las fuentes importadas", () -> {
                File[] fs = FontStore.dir(a).listFiles();
                if (fs != null) {
                    for (File x : fs) {
                        x.delete();
                    }
                }
                if (font.startsWith(FontStore.CUSTOM)) {
                    a.prefs.putS(ClockOverlay.K_FONT, "sans-serif");
                }
                a.rebuild();
            }));
        }
        f.addView(a.hint("Esta fuente se aplica al reloj propio de NXTLock. Cambiar la fuente de todo "
                + "el sistema requiere un overlay de fuentes."));
        f.addView(a.button("Fuentes del sistema (Overlays)", () -> openModule(a, "overlays")));
    }

    private static void chooseFont(BaseActivity a) {
        List<String> custom = FontStore.custom(a);
        final List<String> keys = new ArrayList<>();
        final List<String> names = new ArrayList<>();
        for (int i = 0; i < FontStore.FAMILIES.length; i++) {
            keys.add(FontStore.FAMILIES[i]);
            names.add(FontStore.NAMES[i]);
        }
        for (String c : custom) {
            keys.add(FontStore.CUSTOM + c);
            names.add(c);
        }
        String cur = a.prefs.s(ClockOverlay.K_FONT, "sans-serif");
        a.choose("Fuente", names.toArray(new String[0]), keys.indexOf(cur), w -> {
            a.prefs.putS(ClockOverlay.K_FONT, keys.get(w));
            a.rebuild();
        });
    }

    private static void importFont(BaseActivity a) {
        a.pickFile("*/*", uri -> {
            String name = displayName(a, uri);
            String low = name.toLowerCase();
            if (!low.endsWith(".ttf") && !low.endsWith(".otf")) {
                a.toast("Elige un archivo .ttf o .otf");
                return;
            }
            File dest = new File(FontStore.dir(a), name.replaceAll("[^A-Za-z0-9._-]", "_"));
            if (!a.copyUriTo(uri, dest)) {
                a.toast("No se pudo copiar la fuente");
                return;
            }
            try {
                Typeface.createFromFile(dest);
            } catch (Exception e) {
                dest.delete();
                a.toast("El archivo no es una fuente válida");
                return;
            }
            a.prefs.putS(ClockOverlay.K_FONT, FontStore.CUSTOM + dest.getName());
            a.toast("Fuente importada");
            a.rebuild();
        });
    }

    private static String displayName(BaseActivity a, Uri uri) {
        try (Cursor c = a.getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) {
                    return c.getString(i);
                }
            }
        } catch (Exception ignored) {
            // Se usa el último tramo de la ruta.
        }
        String p = uri.getLastPathSegment();
        return p == null ? "fuente.ttf" : p.substring(p.lastIndexOf('/') + 1);
    }

    // ------------------------------------------------------------------ Animación de carga

    static void charge(BaseActivity a, LinearLayout root) {
        LinearLayout c = a.card(root, "Al conectar el cargador");
        c.addView(a.hint("Se reproduce una animación sobre la pantalla cuando conectas el cargador. "
                + "Necesita el servicio de accesibilidad activo. Sobre la pantalla de bloqueo puede "
                + "no mostrarse en algunos teléfonos."));
        c.addView(a.prefToggle("Activar la animación", ChargeOverlay.K_ON, false));
        c.addView(a.prefChoice("Estilo", ChargeOverlay.K_STYLE, ChargeOverlay.STYLES, 0));
        c.addView(a.colorRow("Color", a.prefs.i(ChargeOverlay.K_COLOR, 0xFF2ECC71), PALETTE, v ->
                a.prefs.putI(ChargeOverlay.K_COLOR, v)));
        c.addView(a.prefSlider("Duración", ChargeOverlay.K_DUR, 2, 10, 4, " s"));
        c.addView(a.prefToggle("Mostrar el porcentaje", ChargeOverlay.K_PCT, true));
        c.addView(a.button("Probar la animación", () -> {
            GestureService s = GestureService.get();
            if (s == null) {
                a.toast("Activa primero el servicio de accesibilidad");
            } else {
                s.previewCharge();
            }
        }));
    }

    // ------------------------------------------------------------------ Animación de arranque

    static File bootFile(BaseActivity a) {
        File dir = a.getExternalFilesDir(null);
        return new File(dir, "bootanimation.zip");
    }

    static void boot(BaseActivity a, LinearLayout root) {
        File f = bootFile(a);
        LinearLayout c = a.card(root, "Tu animación");
        c.addView(a.hint("Elige un archivo bootanimation.zip. NXTLock revisa que tenga la estructura "
                + "correcta (desc.txt y carpetas de cuadros) y lo puede mostrar en una vista previa."));
        if (f.exists()) {
            String[] info = inspect(f);
            c.addView(a.infoRow("Archivo", "bootanimation.zip (" + a.fmt(f.length()) + ")"));
            c.addView(a.infoRow("Contenido", info[0]));
            if (info[1] != null) {
                c.addView(a.text(info[1], 13, true, 0xFFC62828));
            }
        } else {
            c.addView(a.infoRow("Archivo", "Ninguno elegido"));
        }
        c.addView(a.button("Elegir bootanimation.zip", () -> a.pickFile("*/*", uri -> {
            if (a.copyUriTo(uri, f)) {
                a.rebuild();
            } else {
                a.toast("No se pudo copiar el archivo");
            }
        })));
        if (f.exists()) {
            c.addView(a.button("Vista previa", () -> {
                android.content.Intent i = new android.content.Intent(a, BootPreviewActivity.class);
                i.putExtra("path", f.getAbsolutePath());
                a.startActivity(i);
            }));
        }

        LinearLayout in = a.card(root, "Instalar");
        in.addView(a.hint("Opción 1, con Shizuku: se copia a /data/local/bootanimation.zip. Sólo "
                + "funciona si la ROM lee ese archivo al arrancar; muchas ROMs de fábrica lo "
                + "ignoran y se verá la animación original. Opción 2: exportar un módulo Magisk "
                + "(necesita root), que sí reemplaza la animación del sistema."));
        if (ShizukuHelper.ready() && f.exists()) {
            in.addView(a.button("Instalar con Shizuku", () -> a.sh("cp " + ShizukuHelper.q(
                    f.getAbsolutePath()) + " /data/local/bootanimation.zip && chmod 644 "
                    + "/data/local/bootanimation.zip && ls -l /data/local/bootanimation.zip",
                    r -> a.showText("Instalación", r.text()))));
        } else if (!ShizukuHelper.ready()) {
            in.addView(a.hint("Para instalar con Shizuku, inícialo desde el Centro Shizuku."));
        }
        if (f.exists()) {
            in.addView(a.button("Exportar módulo Magisk a Descargas", () -> {
                File out = new File(a.getCacheDir(), "NXTLock_bootanimation_magisk.zip");
                if (magisk(f, out) && a.saveToDownloads(out, "NXTLock_bootanimation_magisk.zip",
                        "application/zip")) {
                    a.toast("Guardado en Descargas");
                } else {
                    a.toast("No se pudo exportar");
                }
            }));
        }
        if (ShizukuHelper.ready()) {
            in.addView(a.button("Quitar la animación instalada", () ->
                    a.sh("rm -f /data/local/bootanimation.zip", r -> a.toast("Quitada"))));
        }

        LinearLayout logo = a.card(root, "Logo de arranque (boot logo)");
        logo.addView(a.hint("El logo estático que aparece al encender el teléfono está en una "
                + "partición del bootloader (logo/splash). Una app no puede cambiarla, ni siquiera "
                + "con Shizuku: hay que reescribir esa partición desde fastboot o con root, y un "
                + "error puede dejar el teléfono sin arrancar. Por eso NXTLock no lo hace."));
    }

    private static String[] inspect(File zip) {
        try (ZipFile z = new ZipFile(zip)) {
            ZipEntry desc = z.getEntry("desc.txt");
            if (desc == null) {
                return new String[] {"Sin desc.txt", "Falta desc.txt: no es una animación válida"};
            }
            String first = null;
            try (java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(z.getInputStream(desc)))) {
                String line;
                while ((line = r.readLine()) != null) {
                    if (!line.trim().isEmpty()) {
                        first = line.trim();
                        break;
                    }
                }
            }
            int frames = 0;
            Enumeration<? extends ZipEntry> en = z.entries();
            while (en.hasMoreElements()) {
                String n = en.nextElement().getName().toLowerCase();
                if (n.endsWith(".png") || n.endsWith(".jpg")) {
                    frames++;
                }
            }
            String[] p = first == null ? new String[0] : first.split("\\s+");
            if (p.length < 3) {
                return new String[] {frames + " cuadros", "La primera línea de desc.txt debe ser "
                        + "«ancho alto fps»"};
            }
            return new String[] {p[0] + "x" + p[1] + ", " + p[2] + " fps, " + frames + " cuadros",
                    frames == 0 ? "No hay cuadros PNG o JPG" : null};
        } catch (Exception e) {
            return new String[] {"No se pudo leer", "El archivo no es un .zip válido"};
        }
    }

    private static boolean magisk(File anim, File out) {
        try (ZipOutputStream z = new ZipOutputStream(new java.io.FileOutputStream(out))) {
            String prop = "id=nxtlock_bootanimation\nname=NXTLock animación de arranque\n"
                    + "version=1.0\nversionCode=1\nauthor=NXTLock\n"
                    + "description=Reemplaza la animación de arranque del sistema.\n";
            z.putNextEntry(new ZipEntry("module.prop"));
            z.write(prop.getBytes("UTF-8"));
            z.closeEntry();
            z.putNextEntry(new ZipEntry("system/media/bootanimation.zip"));
            try (FileInputStream in = new FileInputStream(anim)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    z.write(buf, 0, n);
                }
            }
            z.closeEntry();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
