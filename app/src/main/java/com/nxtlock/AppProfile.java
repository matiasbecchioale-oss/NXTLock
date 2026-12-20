package com.nxtlock;

/** Ajustes automáticos que se aplican mientras una app está en primer plano. */
public final class AppProfile {
    public static final int ROT_KEEP = 0;
    public static final int ROT_AUTO = 1;
    public static final int ROT_PORTRAIT = 2;
    public static final int ROT_LANDSCAPE = 3;

    public boolean keepAwake;
    public int rotation = ROT_KEEP;
    public boolean disableGestures;
    /** 0 = sin cambios; otro valor = porcentaje de brillo. */
    public int brightness;
    /** -1 = sin cambios; 0..100 = porcentaje del volumen multimedia. */
    public int mediaVolume = -1;

    public boolean isEmpty() {
        return !keepAwake && rotation == ROT_KEEP && !disableGestures && brightness == 0
                && mediaVolume < 0;
    }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        if (keepAwake) {
            add(sb, "Pantalla activa");
        }
        switch (rotation) {
            case ROT_AUTO:
                add(sb, "Rotación automática");
                break;
            case ROT_PORTRAIT:
                add(sb, "Siempre vertical");
                break;
            case ROT_LANDSCAPE:
                add(sb, "Siempre horizontal");
                break;
            default:
                break;
        }
        if (disableGestures) {
            add(sb, "Gestos desactivados");
        }
        if (brightness > 0) {
            add(sb, "Brillo " + brightness + "%");
        }
        if (mediaVolume == 0) {
            add(sb, "Multimedia silenciado");
        } else if (mediaVolume > 0) {
            add(sb, "Volumen " + mediaVolume + "%");
        }
        return sb.length() == 0 ? "Sin cambios" : sb.toString();
    }

    private static void add(StringBuilder sb, String s) {
        if (sb.length() > 0) {
            sb.append(" · ");
        }
        sb.append(s);
    }
}
