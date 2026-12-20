package com.nxtlock;

/** Todos los gestos disponibles y el grupo en el que aparecen. */
public enum Gesture {
    // Borde izquierdo
    LEFT_SWIPE_UP("Deslizar hacia arriba", Group.LEFT),
    LEFT_SWIPE_DOWN("Deslizar hacia abajo", Group.LEFT),
    LEFT_SWIPE_IN("Deslizar hacia adentro", Group.LEFT),
    LEFT_DOUBLE_TAP("Doble toque", Group.LEFT),
    LEFT_LONG_PRESS("Mantener presionado", Group.LEFT),

    // Borde derecho
    RIGHT_SWIPE_UP("Deslizar hacia arriba", Group.RIGHT),
    RIGHT_SWIPE_DOWN("Deslizar hacia abajo", Group.RIGHT),
    RIGHT_SWIPE_IN("Deslizar hacia adentro", Group.RIGHT),
    RIGHT_DOUBLE_TAP("Doble toque", Group.RIGHT),
    RIGHT_LONG_PRESS("Mantener presionado", Group.RIGHT),

    // Borde superior
    TOP_SWIPE_LEFT("Deslizar a la izquierda", Group.TOP),
    TOP_SWIPE_RIGHT("Deslizar a la derecha", Group.TOP),
    TOP_DOUBLE_TAP("Doble toque", Group.TOP),
    TOP_LONG_PRESS("Mantener presionado", Group.TOP),

    // Borde inferior
    BOTTOM_SWIPE_LEFT("Deslizar a la izquierda", Group.BOTTOM),
    BOTTOM_SWIPE_RIGHT("Deslizar a la derecha", Group.BOTTOM),
    BOTTOM_DOUBLE_TAP("Doble toque", Group.BOTTOM),
    BOTTOM_LONG_PRESS("Mantener presionado", Group.BOTTOM),

    // Combinado
    SQUEEZE("Mantener presionados ambos lados a la vez", Group.BOTH),

    // Sensores
    SHAKE("Sacudir el teléfono", Group.SENSOR),
    TWIST("Giro rápido de muñeca", Group.SENSOR),
    FLIP_DOWN("Poner el teléfono boca abajo", Group.SENSOR),
    WAVE("Pasar la mano por el sensor de proximidad", Group.SENSOR),
    DOUBLE_WAVE("Pasar la mano dos veces por el sensor", Group.SENSOR),

    // Botones de volumen (módulo «Botones»)
    VOL_UP_LONG("Mantener presionado Subir volumen", Group.BUTTONS),
    VOL_DOWN_LONG("Mantener presionado Bajar volumen", Group.BUTTONS),
    VOL_BOTH("Subir y bajar volumen a la vez", Group.BUTTONS);

    public enum Group {
        LEFT("Borde izquierdo"),
        RIGHT("Borde derecho"),
        TOP("Borde superior"),
        BOTTOM("Borde inferior"),
        BOTH("Ambos bordes"),
        SENSOR("Sensores de movimiento"),
        BUTTONS("Botones de volumen");

        public final String title;

        Group(String title) {
            this.title = title;
        }
    }

    public final String label;
    public final Group group;

    Gesture(String label, Group group) {
        this.label = label;
        this.group = group;
    }

    /** Cantidad de gestos de pantalla y sensores (sin los botones). */
    public static int countTouchAndSensor() {
        int n = 0;
        for (Gesture g : values()) {
            if (g.group != Group.BUTTONS) {
                n++;
            }
        }
        return n;
    }
}
