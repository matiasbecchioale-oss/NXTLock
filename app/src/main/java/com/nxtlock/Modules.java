package com.nxtlock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Registro de todos los módulos que aparecen en el menú principal. */
public final class Modules {

    public static final class M {
        public final String id;
        public final int icon;
        /** 0 = módulo normal, 1 = súper módulo (requiere Shizuku). */
        public final int group;
        public final int color;
        public final String title;
        public final String subtitle;
        /** Actividad propia del módulo; null = se muestra con ModuleActivity. */
        public final Class<?> cls;

        M(String id, int icon, int color, String title, String subtitle, Class<?> cls, int group) {
            this.id = id;
            this.icon = icon;
            this.group = group;
            this.color = color;
            this.title = title;
            this.subtitle = subtitle;
            this.cls = cls;
        }
    }

    public static final List<M> ALL;

    static {
        List<M> l = new ArrayList<>();
        l.add(new M("gestures", R.drawable.ic_m_gestures, 0xFFFFB020, "Gestos",
                Gesture.countTouchAndSensor() + " gestos en bordes y sensores",
                GesturesActivity.class, 0));
        l.add(new M("panel", R.drawable.ic_m_panel, 0xFF34C759, "Panel de apps",
                "Panel lateral con tus apps favoritas", PanelActivity.class, 0));
        l.add(new M("profiles", R.drawable.ic_m_profiles, 0xFFFF5A5F, "Perfiles por app",
                "Pantalla activa, rotación y gestos", ProfilesActivity.class, 0));
        l.add(new M("display", R.drawable.ic_m_display, 0xFF4DA8F5, "Pantalla",
                "Brillo, texto, tiempo, rotación", DisplayActivity.class, 0));
        l.add(new M("animations", R.drawable.ic_m_animations, 0xFFFFC52E, "Animaciones",
                "Velocidad de ventanas y transiciones", AnimationsActivity.class, 0));
        l.add(new M("sound", R.drawable.ic_m_sound, 0xFF5E5CE6, "Sonido y vibración",
                "Volúmenes, toques y vibración táctil", SoundActivity.class, 0));
        l.add(new M("statusbar", R.drawable.ic_m_statusbar, 0xFFFF9500, "Barra de estado",
                "Configuración y estilo de la barra", StatusBarActivity.class, 0));
        l.add(new M("extra", R.drawable.ic_m_extra, 0xFF8E99A8, "Ajustes extra",
                "Configuraciones adicionales de UI", null, 0));
        l.add(new M("buttons", R.drawable.ic_m_buttons, 0xFF7950F2, "Botones",
                "Acciones en los botones de volumen", null, 0));
        l.add(new M("routines", R.drawable.ic_m_routines, 0xFF12B886, "Rutinas",
                "Acciones automáticas por eventos", null, 0));
        l.add(new M("vision", R.drawable.ic_m_vision, 0xFFE64980, "Color y visión",
                "Grises, luz nocturna, contraste", null, 0));
        l.add(new M("lock", R.drawable.ic_m_lock, 0xFF3B5BDB, "Bloqueo y privacidad",
                "Pantalla de bloqueo y despertar", null, 0));
        l.add(new M("notifications", R.drawable.ic_m_notifications, 0xFFFA5252, "Notificaciones",
                "Globos, avisos y accesos", null, 0));
        l.add(new M("network", R.drawable.ic_m_network, 0xFF15AABF, "Conectividad",
                "DNS privado, Wi-Fi y redes", null, 0));
        l.add(new M("windows", R.drawable.ic_m_windows, 0xFF20C997, "Multitarea y dev",
                "Ventanas libres y depuración", null, 0));
        l.add(new M("appearance", R.drawable.ic_m_appearance, 0xFFBE4BDB, "Apariencia",
                "Modo oscuro, fondos y launcher", null, 0));
        l.add(new M("performance", R.drawable.ic_m_performance, 0xFFF76707, "Rendimiento",
                "RAM, almacenamiento y modos", null, 0));
        l.add(new M("battery", R.drawable.ic_m_battery, 0xFF40C057, "Batería",
                "Estado, ahorro y carga", null, 0));
        l.add(new M("tools", R.drawable.ic_m_tools, 0xFF495057, "Herramientas",
                "Linterna, SOS, pruebas de pantalla", null, 0));
        l.add(new M("touch", R.drawable.ic_m_touch, 0xFF748FFC, "Toque y entrada",
                "Pulsación larga, puntero, teclado", null, 0));
        l.add(new M("dnd", R.drawable.ic_m_dnd, 0xFF845EF7, "No molestar",
                "Silencia interrupciones al instante", null, 0));
        l.add(new M("apps", R.drawable.ic_m_apps, 0xFF0CA678, "Gestor de apps",
                "Abrir, info, desinstalar y más", null, 0));
        l.add(new M("info", R.drawable.ic_m_info, 0xFF339AF0, "Info del teléfono",
                "Modelo, pantalla, sensores", null, 0));
        l.add(new M("qs", R.drawable.ic_m_qs, 0xFF4C6EF5, "Ajustes rápidos",
                "Edita y ordena los mosaicos del panel", null, 0));
        l.add(new M("statusicons", R.drawable.ic_m_statusicons, 0xFF0CA8C7, "Iconos de barra",
                "Estilo de Wi-Fi, señal y batería", null, 0));
        l.add(new M("clock", R.drawable.ic_m_clock, 0xFFF59F00, "Reloj y fuentes",
                "Fuente, tamaño y color del reloj", null, 0));
        l.add(new M("charge", R.drawable.ic_m_charge, 0xFF2F9E44, "Animación de carga",
                "Efecto al conectar el cargador", null, 0));
        l.add(new M("boot", R.drawable.ic_m_boot, 0xFFD6336C, "Animación de arranque",
                "Instala tu bootanimation.zip", null, 0));
        l.add(new M("system", R.drawable.ic_m_system, 0xFF868E96, "Sistema",
                "Permisos, atajos y copia de seguridad", SystemActivity.class, 0));
        // ---- Súper módulos (Shizuku) ----
        l.add(new M("shizuku", R.drawable.ic_m_shizuku, 0xFF1C7ED6, "Centro Shizuku",
                "Estado, permisos y activación automática", null, 1));
        l.add(new M("rawtouch", R.drawable.ic_m_rawtouch, 0xFFE8590C, "Gestos sin franjas",
                "Bordes sin bloquear lo que hay detrás", null, 1));
        l.add(new M("terminal", R.drawable.ic_m_terminal, 0xFF343A40, "Terminal",
                "Ejecuta comandos de shell", null, 1));
        l.add(new M("debloat", R.drawable.ic_m_debloat, 0xFFC92A2A, "Apps avanzadas",
                "Desactivar, desinstalar, limpiar datos", null, 1));
        l.add(new M("density", R.drawable.ic_m_density, 0xFF7048E8, "Resolución y DPI",
                "Tamaño y densidad de pantalla", null, 1));
        l.add(new M("overlays", R.drawable.ic_m_overlays, 0xFF9C36B5, "Overlays del sistema",
                "Temas, fuentes e íconos instalados", null, 1));
        l.add(new M("editor", R.drawable.ic_m_editor, 0xFF1098AD, "Editor de ajustes",
                "Ver y editar system, secure y global", null, 1));
        l.add(new M("perfpro", R.drawable.ic_m_perfpro, 0xFFF08C00, "Rendimiento pro",
                "Compilar apps, limpiar caché y procesos", null, 1));
        l.add(new M("screenrec", R.drawable.ic_m_screenrec, 0xFFE03131, "Captura y grabación",
                "Pantalla sin límites de tiempo", null, 1));
        ALL = Collections.unmodifiableList(l);
    }

    private Modules() {
    }

    public static M find(String id) {
        for (M m : ALL) {
            if (m.id.equals(id)) {
                return m;
            }
        }
        return ALL.get(0);
    }
}
