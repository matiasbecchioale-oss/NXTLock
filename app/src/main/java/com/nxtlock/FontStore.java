package com.nxtlock;

import android.content.Context;
import android.graphics.Typeface;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Fuentes disponibles para el reloj: familias del sistema y archivos .ttf/.otf importados. */
public final class FontStore {

    public static final String[] FAMILIES = {
            "sans-serif", "sans-serif-light", "sans-serif-thin", "sans-serif-medium",
            "sans-serif-black", "sans-serif-condensed", "serif", "serif-monospace",
            "monospace", "cursive", "casual"};

    public static final String[] NAMES = {
            "Normal", "Ligera", "Fina", "Media", "Negra", "Condensada", "Serif",
            "Serif monoespaciada", "Monoespaciada", "Cursiva", "Casual"};

    public static final String CUSTOM = "custom:";

    private FontStore() {
    }

    public static File dir(Context c) {
        File d = new File(c.getFilesDir(), "fonts");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static List<String> custom(Context c) {
        List<String> out = new ArrayList<>();
        File[] files = dir(c).listFiles();
        if (files != null) {
            for (File f : files) {
                String n = f.getName().toLowerCase();
                if (n.endsWith(".ttf") || n.endsWith(".otf")) {
                    out.add(f.getName());
                }
            }
        }
        java.util.Collections.sort(out);
        return out;
    }

    /** key = nombre de familia o «custom:archivo.ttf». */
    public static Typeface load(Context c, String key, boolean bold) {
        if (key != null && key.startsWith(CUSTOM)) {
            File f = new File(dir(c), key.substring(CUSTOM.length()));
            if (f.exists()) {
                try {
                    Typeface t = Typeface.createFromFile(f);
                    return bold ? Typeface.create(t, Typeface.BOLD) : t;
                } catch (Exception ignored) {
                    // Archivo de fuente inválido: se usa la fuente por defecto.
                }
            }
            key = "sans-serif";
        }
        return Typeface.create(key == null ? "sans-serif" : key,
                bold ? Typeface.BOLD : Typeface.NORMAL);
    }

    public static String label(String key) {
        if (key != null && key.startsWith(CUSTOM)) {
            return key.substring(CUSTOM.length());
        }
        for (int i = 0; i < FAMILIES.length; i++) {
            if (FAMILIES[i].equals(key)) {
                return NAMES[i];
            }
        }
        return NAMES[0];
    }
}
