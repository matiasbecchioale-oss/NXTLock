package com.nxtlock;

import android.widget.LinearLayout;

/** Módulo de gestos: ajustes generales y acción de cada gesto. */
public class GesturesActivity extends BaseActivity {

    @Override
    protected String screenTitle() {
        return "Gestos";
    }

    @Override
    protected void build(LinearLayout root) {
        if (!isServiceEnabled()) {
            LinearLayout warn = card(root, null);
            warn.addView(text("El servicio de accesibilidad está desactivado: los gestos no "
                    + "funcionarán hasta que lo actives desde el menú principal.", 13, true, BAD));
        }

        LinearLayout general = card(root, "Ajustes de gestos");
        general.addView(toggle("Vibrar al detectar un gesto", prefs.vibrate(),
                (b, c) -> prefs.raw().edit().putBoolean(Prefs.K_VIBRATE, c).apply()));
        general.addView(toggle("Mostrar las franjas táctiles (para ubicarlas)", prefs.showStrips(),
                (b, c) -> prefs.raw().edit().putBoolean(Prefs.K_SHOW, c).apply()));
        general.addView(slider("Sensibilidad de los sensores", 1, 10, prefs.sensitivity(), "",
                v -> prefs.raw().edit().putInt(Prefs.K_SENS, v).apply()));
        general.addView(slider("Grosor de las franjas", 8, 48, prefs.width(), " dp",
                v -> prefs.raw().edit().putInt(Prefs.K_WIDTH, v).apply()));
        general.addView(slider("Separación del borde de la pantalla", 0, 80, prefs.margin(),
                " dp", v -> prefs.raw().edit().putInt(Prefs.K_MARGIN, v).apply()));
        general.addView(button("Largo, posición y modo sin franjas  ↗", () -> {
            android.content.Intent i = new android.content.Intent(this, ModuleActivity.class);
            i.putExtra(ModuleActivity.EXTRA_ID, "rawtouch");
            startActivity(i);
        }));
        general.addView(hint("Si el borde choca con el gesto «Atrás» de Android, aumenta la "
                + "separación o usa la navegación con 3 botones. Las acciones marcadas con * "
                + "necesitan el permiso por ADB (mira el módulo Sistema)."));

        for (Gesture.Group group : Gesture.Group.values()) {
            if (group == Gesture.Group.BUTTONS) {
                continue;
            }
            LinearLayout card = card(root, group.title);
            for (Gesture g : Gesture.values()) {
                if (g.group == group) {
                    card.addView(actionRow(g.label, g.name(), Prefs.defaultFor(g)));
                }
            }
        }
    }
}
