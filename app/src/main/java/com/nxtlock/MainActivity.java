package com.nxtlock;

import android.content.Intent;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Menú principal de NXTLock: estado del servicio y cuadrícula de módulos. */
public class MainActivity extends BaseActivity {

    @Override
    protected String screenTitle() {
        return null;
    }

    @Override
    protected void build(LinearLayout root) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.nxtlock_logo);
        header.addView(logo, new LinearLayout.LayoutParams(dp(68), dp(68)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(16), 0, 0, 0);
        titles.addView(text("NXTLock", 32, true, TEXT));
        titles.addView(text("Personaliza tu TCL UI", 15, false, MUTED));
        header.addView(titles);
        root.addView(header, margins(4, 8, 0, 18));

        buildStatusCard(root);

        section(root, "Módulos", 0);
        section(root, "Súper módulos", 1);
        buildShizukuPill(root);

        root.addView(hint("Para agregar los mosaicos «Gestos», «Linterna» y «Pantalla activa», "
                + "abre el panel de ajustes rápidos, toca el lápiz de editar y arrástralos."),
                margins(6, 8, 6, 0));
    }

    private void section(LinearLayout root, String title, int group) {
        if (group == 0) {
            root.addView(text(title, 20, true, TEXT), margins(6, 8, 0, 10));
        }
        List<Modules.M> all = new java.util.ArrayList<>();
        for (Modules.M m : Modules.ALL) {
            if (m.group == group) {
                all.add(m);
            }
        }
        if (group == 1) {
            sectionPending = all;
            return;
        }
        addGrid(root, all);
    }

    private List<Modules.M> sectionPending;

    private void addGrid(LinearLayout root, List<Modules.M> all) {
        for (int i = 0; i < all.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setClipChildren(false);
            row.addView(moduleCard(all.get(i)), cellParams());
            if (i + 1 < all.size()) {
                row.addView(moduleCard(all.get(i + 1)), cellParams());
            } else {
                row.addView(new View(this), cellParams());
            }
            root.addView(row, margins(0, 0, 0, 0));
        }
    }

    private void buildShizukuPill(LinearLayout root) {
        // Se dibuja después de los módulos normales y antes de los súper módulos.
        root.addView(text("Súper módulos", 20, true, TEXT), margins(6, 16, 0, 6));
        boolean ready = ShizukuHelper.ready();
        TextView pill = text(ShizukuHelper.shortStatus(), 13, true, ready ? OK : MUTED);
        pill.setCompoundDrawables(tinted(R.drawable.ic_m_shizuku, ready ? OK : MUTED), null, null,
                null);
        pill.setCompoundDrawablePadding(dp(8));
        pill.setBackground(rounded(ready ? 0xFFE6F4EA : 0xFFE9ECEF, 16));
        pill.setPadding(dp(14), dp(7), dp(14), dp(7));
        LinearLayout.LayoutParams lp = margins(6, 0, 0, 8);
        lp.width = WRAP;
        root.addView(pill, lp);
        pill.setOnClickListener(v -> {
            Intent i = new Intent(this, ModuleActivity.class);
            i.putExtra(ModuleActivity.EXTRA_ID, "shizuku");
            startActivity(i);
        });
        addGrid(root, sectionPending);
    }

    private LinearLayout.LayoutParams cellParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        lp.setMargins(dp(6), dp(6), dp(6), dp(6));
        return lp;
    }

    private void buildStatusCard(LinearLayout root) {
        LinearLayout status = card(root, null);
        boolean on = isServiceEnabled();

        TextView pill = text(on ? "Servicio activo" : "Servicio desactivado", 14, true,
                on ? OK : BAD);
        pill.setCompoundDrawables(tinted(R.drawable.ic_ui_dot, on ? OK : BAD), null, null, null);
        pill.setCompoundDrawablePadding(dp(6));
        pill.setBackground(rounded(on ? 0xFFE6F4EA : 0xFFFDE8E8, 16));
        pill.setPadding(dp(14), dp(7), dp(14), dp(7));
        status.addView(pill, new LinearLayout.LayoutParams(WRAP, WRAP));

        if (!on) {
            status.addView(hint("Activa «NXTLock» en Accesibilidad para usar gestos, panel, "
                    + "perfiles, botones y rutinas. En Android 13 o superior, si el interruptor "
                    + "aparece gris: Ajustes → Apps → NXTLock → menú de tres puntos → «Permitir "
                    + "ajustes restringidos»."));
        }

        TextView access = text(on ? "Ajustes de accesibilidad" : "Activar el servicio",
                16, true, TEXT);
        access.setCompoundDrawables(null, null, tinted(R.drawable.ic_ui_external, MUTED), null);
        access.setCompoundDrawablePadding(dp(8));
        access.setGravity(Gravity.CENTER);
        access.setBackground(rounded(GRAY_BTN, 14));
        access.setPadding(dp(12), dp(14), dp(12), dp(14));
        access.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        status.addView(access, margins(0, 12, 0, 4));

        status.addView(toggle("NXTLock activado", prefs.master(),
                (b, checked) -> prefs.raw().edit().putBoolean(Prefs.K_MASTER, checked).apply()));
    }

    private View moduleCard(Modules.M m) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(12), dp(14));
        card.setBackground(rounded(0xFFFFFFFF, 20));
        card.setElevation(dp(3));
        card.setMinimumHeight(dp(124));

        ImageView icon = new ImageView(this);
        icon.setImageResource(m.icon);
        icon.setColorFilter(0xFFFFFFFF, android.graphics.PorterDuff.Mode.SRC_IN);
        icon.setPadding(dp(11), dp(11), dp(11), dp(11));
        icon.setBackground(rounded(m.color, 14));
        card.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));

        TextView title = text(m.title, 16, true, TEXT);
        title.setPadding(0, dp(12), 0, 0);
        card.addView(title);

        LinearLayout sub = new LinearLayout(this);
        sub.setOrientation(LinearLayout.HORIZONTAL);
        sub.setGravity(Gravity.CENTER_VERTICAL);
        sub.addView(text(m.subtitle, 12, false, MUTED), new LinearLayout.LayoutParams(0, WRAP, 1f));
        sub.addView(icon(R.drawable.ic_ui_chevron, 18, MUTED));
        card.addView(sub);

        card.setOnClickListener(v -> {
            if (m.cls != null) {
                open(m.cls);
            } else {
                Intent i = new Intent(this, ModuleActivity.class);
                i.putExtra(ModuleActivity.EXTRA_ID, m.id);
                startActivity(i);
            }
        });
        return card;
    }
}
