package com.nxtlock;

/** Acciones que se pueden asignar a un gesto, botón o rutina. */
public enum ActionType {
    NONE("Sin acción"),
    BACK("Atrás"),
    HOME("Inicio"),
    RECENTS("Apps recientes"),
    NOTIFICATIONS("Abrir notificaciones"),
    QUICK_SETTINGS("Abrir ajustes rápidos"),
    LOCK_SCREEN("Bloquear pantalla"),
    SCREENSHOT("Captura de pantalla"),
    POWER_MENU("Menú de apagado"),
    SPLIT_SCREEN("Pantalla dividida"),
    TORCH("Linterna (encender / apagar)"),
    CAMERA("Abrir la cámara"),
    PLAY_PAUSE("Reproducir / pausar"),
    NEXT_TRACK("Pista siguiente"),
    PREV_TRACK("Pista anterior"),
    VOLUME_UP("Subir volumen"),
    VOLUME_DOWN("Bajar volumen"),
    MUTE_MEDIA("Silenciar multimedia (alternar)"),
    TOGGLE_VIBRATE("Alternar sonido / vibración"),
    BRIGHTNESS_UP("Subir brillo"),
    BRIGHTNESS_DOWN("Bajar brillo"),
    SCROLL_UP("Subir en la página"),
    SCROLL_DOWN("Bajar en la página"),
    ASSISTANT("Asistente de voz"),
    DIALER("Abrir el teléfono"),
    OPEN_PANEL("Abrir el panel de apps"),
    TOGGLE_KEEP_AWAKE("Pantalla siempre encendida (alternar)"),
    TOGGLE_AUTOROTATE("Rotación automática (alternar)"),
    TOGGLE_GRAYSCALE("Escala de grises (alternar) *"),
    TOGGLE_NIGHT_LIGHT("Luz nocturna (alternar) *"),
    TOGGLE_INVERT("Invertir colores (alternar) *"),
    TOGGLE_DARK_MODE("Modo oscuro (alternar) *"),
    CLEAN_RAM("Limpiar memoria RAM"),
    INTERNET_PANEL("Panel de Internet (Wi-Fi y datos)"),
    VOLUME_PANEL("Panel de volumen"),
    OPEN_NXTLOCK("Abrir NXTLock"),
    OPEN_SETTINGS("Abrir Ajustes"),
    OPEN_BROWSER("Abrir el navegador"),
    OPEN_MESSAGES("Abrir mensajes"),
    OPEN_CALCULATOR("Abrir la calculadora"),
    OPEN_GALLERY("Abrir la galería"),
    OPEN_MAPS("Abrir mapas"),
    OPEN_CALENDAR("Abrir el calendario"),
    OPEN_MUSIC("Abrir música"),
    OPEN_EMAIL("Abrir el correo"),
    OPEN_APP("Abrir una app…");

    public final String label;

    ActionType(String label) {
        this.label = label;
    }
}
