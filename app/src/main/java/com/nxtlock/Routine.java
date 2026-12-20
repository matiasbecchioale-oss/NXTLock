package com.nxtlock;

/** Eventos del sistema que pueden disparar una acción automática. */
public enum Routine {
    POWER_ON("Al conectar el cargador"),
    POWER_OFF("Al desconectar el cargador"),
    HEADSET_IN("Al conectar auriculares con cable"),
    HEADSET_OUT("Al desconectar auriculares con cable"),
    BATTERY_LOW("Cuando la batería esté baja"),
    UNLOCK("Al desbloquear el teléfono");

    public final String label;

    Routine(String label) {
        this.label = label;
    }

    public String key() {
        return "R_" + name();
    }
}
