package com.nxtlock;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Acceso a toda la configuración guardada de NXTLock. */
public final class Prefs {
    public static final String NAME = "nxtlock_prefs";
    public static final String K_MASTER = "master";
    public static final String K_SENS = "sensitivity";
    public static final String K_WIDTH = "strip_width";
    public static final String K_MARGIN = "strip_margin";
    public static final String K_VIBRATE = "vibrate";
    public static final String K_SHOW = "show_strips";
    public static final String K_AWAKE = "keep_awake";
    public static final String K_PANEL_RIGHT = "panel_right";
    public static final String K_PANEL_APPS = "panel_apps";
    public static final String K_PROFILES = "profiles";
    public static final String K_APPS_SYSTEM = "apps_show_system";

    public static final String K_STRIP_LEN = "strip_len";
    public static final String K_STRIP_POS = "strip_pos";
    public static final String K_PASS = "strip_pass";
    public static final String K_RAW = "raw_touch";

    public static final int PANEL_MAX_APPS = 8;

    private final SharedPreferences sp;

    public Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public SharedPreferences raw() {
        return sp;
    }

    // ------------------------------------------------------------------ generales

    public boolean master() {
        return sp.getBoolean(K_MASTER, true);
    }

    public boolean vibrate() {
        return sp.getBoolean(K_VIBRATE, true);
    }

    public boolean showStrips() {
        return sp.getBoolean(K_SHOW, false);
    }

    /** Mantener la pantalla encendida (global). */
    public boolean awake() {
        return sp.getBoolean(K_AWAKE, false);
    }

    /** 1..10 */
    public int sensitivity() {
        return sp.getInt(K_SENS, 6);
    }

    /** Grosor de las franjas en dp. */
    public int width() {
        return sp.getInt(K_WIDTH, 16);
    }

    /** Separación respecto al borde de la pantalla en dp. */
    public int margin() {
        return sp.getInt(K_MARGIN, 0);
    }

    /** Largo de las franjas como % del borde (20..100). */
    public int stripLen() {
        return sp.getInt(K_STRIP_LEN, 60);
    }

    /** 0 = inicio, 1 = centro, 2 = final. */
    public int stripPos() {
        return sp.getInt(K_STRIP_POS, 1);
    }

    /** Reenviar a la app de detrás los toques que no son gestos. */
    public boolean passThrough() {
        return sp.getBoolean(K_PASS, true);
    }

    /** Modo sin franjas (lectura directa del panel táctil con Shizuku). */
    public boolean rawTouch() {
        return sp.getBoolean(K_RAW, false);
    }

    // ------------------------------------------------------------------ acceso genérico

    public int i(String key, int def) {
        return sp.getInt(key, def);
    }

    public boolean b(String key, boolean def) {
        return sp.getBoolean(key, def);
    }

    public String s(String key, String def) {
        return sp.getString(key, def);
    }

    public void putI(String key, int v) {
        sp.edit().putInt(key, v).apply();
    }

    public void putB(String key, boolean v) {
        sp.edit().putBoolean(key, v).apply();
    }

    public void putS(String key, String v) {
        sp.edit().putString(key, v).apply();
    }

    // ------------------------------------------------------------------ acciones (gestos, botones, rutinas)

    public ActionType getActionByKey(String key, ActionType def) {
        String v = sp.getString("act_" + key, null);
        if (v == null) {
            return def;
        }
        try {
            return ActionType.valueOf(v);
        } catch (IllegalArgumentException e) {
            return ActionType.NONE;
        }
    }

    public void setActionByKey(String key, ActionType a) {
        sp.edit().putString("act_" + key, a.name()).apply();
    }

    public String getAppByKey(String key) {
        return sp.getString("app_" + key, null);
    }

    public void setAppByKey(String key, String pkg) {
        sp.edit().putString("app_" + key, pkg).apply();
    }

    public ActionType getAction(Gesture g) {
        return getActionByKey(g.name(), defaultFor(g));
    }

    public String getApp(Gesture g) {
        return getAppByKey(g.name());
    }

    // ------------------------------------------------------------------ panel de apps

    public boolean panelRight() {
        return sp.getBoolean(K_PANEL_RIGHT, true);
    }

    public List<String> panelApps() {
        List<String> list = new ArrayList<>();
        String s = sp.getString(K_PANEL_APPS, "");
        if (s != null && !s.isEmpty()) {
            for (String p : s.split(",")) {
                if (!p.isEmpty()) {
                    list.add(p);
                }
            }
        }
        return list;
    }

    public void setPanelApps(List<String> apps) {
        sp.edit().putString(K_PANEL_APPS, String.join(",", apps)).apply();
    }

    // ------------------------------------------------------------------ perfiles por app

    public Map<String, AppProfile> profiles() {
        Map<String, AppProfile> map = new LinkedHashMap<>();
        String s = sp.getString(K_PROFILES, "{}");
        try {
            JSONObject all = new JSONObject(s);
            Iterator<String> keys = all.keys();
            while (keys.hasNext()) {
                String pkg = keys.next();
                JSONObject j = all.getJSONObject(pkg);
                AppProfile p = new AppProfile();
                p.keepAwake = j.optBoolean("awake", false);
                p.rotation = j.optInt("rot", AppProfile.ROT_KEEP);
                p.disableGestures = j.optBoolean("nog", false);
                p.brightness = j.optInt("br", 0);
                p.mediaVolume = j.optInt("vol", -1);
                map.put(pkg, p);
            }
        } catch (JSONException ignored) {
            // Datos corruptos: se ignoran.
        }
        return map;
    }

    public AppProfile getProfile(String pkg) {
        return profiles().get(pkg);
    }

    /** Guarda el perfil; si es null o está vacío, se elimina. */
    public void saveProfile(String pkg, AppProfile profile) {
        Map<String, AppProfile> map = profiles();
        if (profile == null || profile.isEmpty()) {
            map.remove(pkg);
        } else {
            map.put(pkg, profile);
        }
        try {
            JSONObject all = new JSONObject();
            for (Map.Entry<String, AppProfile> e : map.entrySet()) {
                AppProfile p = e.getValue();
                JSONObject j = new JSONObject();
                j.put("awake", p.keepAwake);
                j.put("rot", p.rotation);
                j.put("nog", p.disableGestures);
                j.put("br", p.brightness);
                j.put("vol", p.mediaVolume);
                all.put(e.getKey(), j);
            }
            sp.edit().putString(K_PROFILES, all.toString()).apply();
        } catch (JSONException ignored) {
            // No debería ocurrir con estos tipos.
        }
    }

    // ------------------------------------------------------------------ valores por defecto

    public static ActionType defaultFor(Gesture g) {
        switch (g) {
            case LEFT_SWIPE_UP:
                return ActionType.VOLUME_UP;
            case LEFT_SWIPE_DOWN:
                return ActionType.VOLUME_DOWN;
            case LEFT_DOUBLE_TAP:
                return ActionType.SCREENSHOT;
            case RIGHT_SWIPE_UP:
                return ActionType.BRIGHTNESS_UP;
            case RIGHT_SWIPE_DOWN:
                return ActionType.BRIGHTNESS_DOWN;
            case RIGHT_DOUBLE_TAP:
                return ActionType.LOCK_SCREEN;
            case RIGHT_LONG_PRESS:
                return ActionType.OPEN_PANEL;
            case TOP_SWIPE_LEFT:
                return ActionType.PREV_TRACK;
            case TOP_SWIPE_RIGHT:
                return ActionType.NEXT_TRACK;
            case TOP_DOUBLE_TAP:
                return ActionType.PLAY_PAUSE;
            case TOP_LONG_PRESS:
                return ActionType.QUICK_SETTINGS;
            case BOTTOM_SWIPE_LEFT:
                return ActionType.SCROLL_DOWN;
            case BOTTOM_SWIPE_RIGHT:
                return ActionType.SCROLL_UP;
            case BOTTOM_DOUBLE_TAP:
                return ActionType.RECENTS;
            case BOTTOM_LONG_PRESS:
                return ActionType.ASSISTANT;
            case SQUEEZE:
                return ActionType.POWER_MENU;
            case SHAKE:
                return ActionType.TORCH;
            case TWIST:
                return ActionType.CAMERA;
            case FLIP_DOWN:
                return ActionType.TOGGLE_VIBRATE;
            default:
                return ActionType.NONE;
        }
    }
}
