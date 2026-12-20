package com.nxtlock;

import android.widget.LinearLayout;

import java.util.List;

/** Módulo del panel lateral de apps. */
public class PanelActivity extends BaseActivity {

    @Override
    protected String screenTitle() {
        return "Panel de apps";
    }

    @Override
    protected void build(LinearLayout root) {
        LinearLayout c = card(root, "Panel lateral");
        c.addView(hint("Se abre con el gesto «Abrir el panel de apps». Por defecto está asignado "
                + "a mantener presionado el borde derecho."));
        c.addView(toggle("Mostrar en el lado derecho", prefs.panelRight(),
                (b, checked) -> prefs.raw().edit().putBoolean(Prefs.K_PANEL_RIGHT, checked)
                        .apply()));

        List<String> apps = prefs.panelApps();
        LinearLayout list = card(root, "Apps del panel (" + apps.size() + "/"
                + Prefs.PANEL_MAX_APPS + ")");
        if (apps.isEmpty()) {
            list.addView(hint("Todavía no elegiste ninguna app."));
        }
        for (String pkg : apps) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, dp(6), 0, dp(6));
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.addView(text(appLabel(pkg), 15, false, TEXT),
                    new LinearLayout.LayoutParams(0, WRAP, 1f));
            row.addView(button("Quitar", () -> {
                List<String> now = prefs.panelApps();
                now.remove(pkg);
                prefs.setPanelApps(now);
                rebuild();
            }), new LinearLayout.LayoutParams(WRAP, WRAP));
            list.addView(row);
        }
        if (apps.size() < Prefs.PANEL_MAX_APPS) {
            list.addView(button("Agregar app", () -> pickApp(pkg -> {
                List<String> now = prefs.panelApps();
                if (!now.contains(pkg)) {
                    now.add(pkg);
                    prefs.setPanelApps(now);
                }
                rebuild();
            })));
        }
    }
}
