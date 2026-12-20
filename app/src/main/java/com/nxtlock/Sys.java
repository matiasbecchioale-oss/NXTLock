package com.nxtlock;

import android.content.ContentResolver;
import android.content.Context;
import android.provider.Settings;

/**
 * Lectura y escritura tolerante a fallos de los ajustes del sistema. Las escrituras devuelven
 * false si falta el permiso o si el sistema no admite ese ajuste.
 */
public final class Sys {
    public static final int SYSTEM = 0;
    public static final int SECURE = 1;
    public static final int GLOBAL = 2;

    private Sys() {
    }

    public static int getInt(Context c, int scope, String key, int def) {
        ContentResolver cr = c.getContentResolver();
        try {
            switch (scope) {
                case SYSTEM:
                    return Settings.System.getInt(cr, key, def);
                case SECURE:
                    return Settings.Secure.getInt(cr, key, def);
                default:
                    return Settings.Global.getInt(cr, key, def);
            }
        } catch (Exception e) {
            return def;
        }
    }

    public static boolean putInt(Context c, int scope, String key, int value) {
        ContentResolver cr = c.getContentResolver();
        try {
            switch (scope) {
                case SYSTEM:
                    return Settings.System.putInt(cr, key, value);
                case SECURE:
                    return Settings.Secure.putInt(cr, key, value);
                default:
                    return Settings.Global.putInt(cr, key, value);
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static float getFloat(Context c, int scope, String key, float def) {
        ContentResolver cr = c.getContentResolver();
        try {
            switch (scope) {
                case SYSTEM:
                    return Settings.System.getFloat(cr, key, def);
                case SECURE:
                    return Settings.Secure.getFloat(cr, key, def);
                default:
                    return Settings.Global.getFloat(cr, key, def);
            }
        } catch (Exception e) {
            return def;
        }
    }

    public static boolean putFloat(Context c, int scope, String key, float value) {
        ContentResolver cr = c.getContentResolver();
        try {
            switch (scope) {
                case SYSTEM:
                    return Settings.System.putFloat(cr, key, value);
                case SECURE:
                    return Settings.Secure.putFloat(cr, key, value);
                default:
                    return Settings.Global.putFloat(cr, key, value);
            }
        } catch (Exception e) {
            return false;
        }
    }

    public static String getString(Context c, int scope, String key) {
        ContentResolver cr = c.getContentResolver();
        try {
            switch (scope) {
                case SYSTEM:
                    return Settings.System.getString(cr, key);
                case SECURE:
                    return Settings.Secure.getString(cr, key);
                default:
                    return Settings.Global.getString(cr, key);
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean putString(Context c, int scope, String key, String value) {
        ContentResolver cr = c.getContentResolver();
        try {
            switch (scope) {
                case SYSTEM:
                    return Settings.System.putString(cr, key, value);
                case SECURE:
                    return Settings.Secure.putString(cr, key, value);
                default:
                    return Settings.Global.putString(cr, key, value);
            }
        } catch (Exception e) {
            return false;
        }
    }

    /** Muestra u oculta un ícono de la barra de estado con la lista negra del sistema. */
    public static boolean setIconHidden(Context c, String slot, boolean hide) {
        String cur = getString(c, SECURE, "icon_blacklist");
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        if (cur != null && !cur.isEmpty()) {
            for (String p : cur.split(",")) {
                if (!p.isEmpty()) {
                    set.add(p);
                }
            }
        }
        if (hide) {
            set.add(slot);
        } else {
            set.remove(slot);
        }
        return putString(c, SECURE, "icon_blacklist", String.join(",", set));
    }
}
