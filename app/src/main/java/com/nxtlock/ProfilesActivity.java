package com.nxtlock;

import android.app.AlertDialog;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Switch;

import java.util.Map;

/** Perfiles por app: ajustes que se aplican solo mientras esa app está abierta. */
public class ProfilesActivity extends BaseActivity {

    private static final String[] ROTATIONS = {
            "Sin cambios", "Rotación automática", "Siempre vertical", "Siempre horizontal"};
    private static final String[] BRIGHTNESS = {
            "Sin cambios", "20 %", "50 %", "80 %", "100 %"};
    private static final int[] BRIGHTNESS_VALUES = {0, 20, 50, 80, 100};
    private static final String[] VOLUME = {
            "Sin cambios", "Silenciado", "25 %", "50 %", "75 %", "100 %"};
    private static final int[] VOLUME_VALUES = {-1, 0, 25, 50, 75, 100};

    @Override
    protected String screenTitle() {
        return "Perfiles por app";
    }

    @Override
    protected void build(LinearLayout root) {
        LinearLayout intro = card(root, null);
        intro.addView(hint("Elige una app y define qué pasa mientras está abierta: pantalla "
                + "encendida, rotación forzada, gestos desactivados (útil en juegos), brillo "
                + "propio y volumen multimedia. El brillo vuelve a su valor al salir de la "
                + "app. Requiere el servicio de accesibilidad activo."));
        if (!isServiceEnabled()) {
            intro.addView(text("El servicio está desactivado: los perfiles no se aplicarán.", 13,
                    true, BAD));
        }
        if (!canWriteSettings()) {
            intro.addView(hint("Para el brillo por app concede el permiso «Modificar ajustes "
                    + "del sistema» desde el módulo Pantalla."));
        }
        intro.addView(button("Agregar app", () -> pickApp(this::edit)));

        Map<String, AppProfile> all = prefs.profiles();
        LinearLayout list = card(root, "Perfiles (" + all.size() + ")");
        if (all.isEmpty()) {
            list.addView(hint("Todavía no hay perfiles."));
        }
        for (Map.Entry<String, AppProfile> e : all.entrySet()) {
            String pkg = e.getKey();
            list.addView(menuRow(R.drawable.ic_m_profiles, 0xFFFF5A5F, appLabel(pkg), e.getValue().summary(), () -> edit(pkg)));
        }
    }

    private int indexOf(int[] values, int v) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == v) {
                return i;
            }
        }
        return 0;
    }

    private Spinner spinner(String[] items, int selected) {
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                items));
        s.setSelection(selected);
        return s;
    }

    private void edit(String pkg) {
        AppProfile existing = prefs.getProfile(pkg);
        final AppProfile p = existing != null ? existing : new AppProfile();

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), 0);

        Switch awake = toggle("Mantener la pantalla encendida", p.keepAwake, (b, c) -> { });
        Switch noGestures = toggle("Desactivar los gestos de NXTLock", p.disableGestures,
                (b, c) -> { });
        box.addView(awake);
        box.addView(noGestures);

        box.addView(text("Rotación de pantalla", 14, false, TEXT), margins(0, 10, 0, 0));
        Spinner rot = spinner(ROTATIONS, p.rotation);
        box.addView(rot);

        box.addView(text("Brillo", 14, false, TEXT), margins(0, 10, 0, 0));
        Spinner bright = spinner(BRIGHTNESS, indexOf(BRIGHTNESS_VALUES, p.brightness));
        box.addView(bright);

        box.addView(text("Volumen multimedia al abrir", 14, false, TEXT), margins(0, 10, 0, 0));
        Spinner vol = spinner(VOLUME, indexOf(VOLUME_VALUES, p.mediaVolume));
        box.addView(vol);

        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(appLabel(pkg))
                .setView(box)
                .setPositiveButton("Guardar", (d, w) -> {
                    p.keepAwake = awake.isChecked();
                    p.disableGestures = noGestures.isChecked();
                    p.rotation = rot.getSelectedItemPosition();
                    p.brightness = BRIGHTNESS_VALUES[bright.getSelectedItemPosition()];
                    p.mediaVolume = VOLUME_VALUES[vol.getSelectedItemPosition()];
                    prefs.saveProfile(pkg, p);
                    rebuild();
                })
                .setNegativeButton("Cancelar", null);
        if (existing != null) {
            b.setNeutralButton("Eliminar", (d, w) -> {
                prefs.saveProfile(pkg, null);
                rebuild();
            });
        }
        b.show();
    }
}
