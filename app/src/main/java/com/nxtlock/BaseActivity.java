package com.nxtlock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.ContentValues;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Base de todas las pantallas: estilo visual, constructores de interfaz y permisos. */
public abstract class BaseActivity extends Activity {

    protected static final int BG = 0xFFF3F5F9;
    protected static final int BLUE = 0xFF1E7BFF;
    protected static final int TEXT = 0xFF1B1F23;
    protected static final int MUTED = 0xFF6B7280;
    protected static final int OK = 0xFF2E7D32;
    protected static final int BAD = 0xFFC62828;
    protected static final int GRAY_BTN = 0xFFF0F2F5;
    protected static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    protected static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    public static final String ADB_SECURE =
            "adb shell pm grant com.nxtlock android.permission.WRITE_SECURE_SETTINGS";

    protected Prefs prefs;
    protected float density;
    private LinearLayout content;

    /** Título de la pantalla; null para no mostrar cabecera estándar. */
    protected abstract String screenTitle();

    protected abstract void build(LinearLayout root);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        density = getResources().getDisplayMetrics().density;
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setClipToPadding(false);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setClipChildren(false);
        content.setPadding(dp(16), dp(16), dp(16), dp(32));
        scroll.addView(content, new ViewGroup.LayoutParams(MATCH, WRAP));
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        rebuild();
    }

    protected void rebuild() {
        content.removeAllViews();
        String title = screenTitle();
        if (title != null) {
            LinearLayout back = new LinearLayout(this);
            back.setOrientation(LinearLayout.HORIZONTAL);
            back.setGravity(Gravity.CENTER_VERTICAL);
            back.setPadding(0, dp(8), 0, dp(14));
            back.addView(icon(R.drawable.ic_ui_back, 28, TEXT));
            TextView t = text(title, 24, true, TEXT);
            t.setPadding(dp(6), 0, 0, 0);
            back.addView(t);
            back.setOnClickListener(v -> finish());
            content.addView(back);
        }
        build(content);
    }

    // ------------------------------------------------------------------ constructores de UI

    /** Icono vectorial (SVG) teñido con un color. */
    protected ImageView icon(int res, int sizeDp, int tint) {
        ImageView v = new ImageView(this);
        v.setImageResource(res);
        v.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return v;
    }

    protected Drawable tinted(int res, int tint) {
        Drawable d = getDrawable(res).mutate();
        d.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        d.setBounds(0, 0, dp(18), dp(18));
        return d;
    }

    protected int dp(int value) {
        return Math.round(value * density);
    }

    protected LinearLayout.LayoutParams margins(int l, int t, int r, int b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.setMargins(dp(l), dp(t), dp(r), dp(b));
        return lp;
    }

    protected GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(radiusDp));
        return bg;
    }

    protected TextView text(String s, float sp, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return t;
    }

    protected TextView hint(String s) {
        TextView t = text(s, 12, false, MUTED);
        t.setPadding(0, dp(6), 0, dp(4));
        return t;
    }

    /** Tarjeta blanca con sombra suave; si title no es null, lo muestra como encabezado. */
    protected LinearLayout card(LinearLayout parent, String title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(16));
        card.setBackground(rounded(0xFFFFFFFF, 20));
        card.setElevation(dp(2));
        parent.addView(card, margins(0, 0, 0, 12));
        if (title != null) {
            card.addView(text(title, 17, true, TEXT));
        }
        return card;
    }

    protected Switch toggle(String label, boolean checked,
                            CompoundButton.OnCheckedChangeListener listener) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextColor(TEXT);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        s.setPadding(0, dp(8), 0, dp(8));
        s.setChecked(checked);
        s.setOnCheckedChangeListener(listener);
        return s;
    }

    /** Botón gris redondeado de ancho completo. */
    protected Button button(String label, Runnable action) {
        Button b = new Button(this);
        b.setAllCaps(false);
        if (label.endsWith("  ↗")) {
            label = label.substring(0, label.length() - 3);
            b.setCompoundDrawables(null, null, tinted(R.drawable.ic_ui_external, MUTED), null);
            b.setCompoundDrawablePadding(dp(8));
        }
        b.setText(label);
        b.setTextColor(TEXT);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setStateListAnimator(null);
        b.setBackground(rounded(GRAY_BTN, 14));
        b.setMinHeight(dp(48));
        b.setLayoutParams(margins(0, 8, 0, 0));
        b.setOnClickListener(v -> action.run());
        return b;
    }

    /** Deslizador entero [min, max]; onSave se llama al soltar. */
    protected View slider(String title, int min, int max, int current, String unit,
                          IntConsumer onSave) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(10), 0, 0);

        final TextView label = text(title + ": " + current + unit, 14, false, TEXT);
        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(Math.max(0, Math.min(max - min, current - min)));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                label.setText(title + ": " + (progress + min) + unit);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                onSave.accept(seekBar.getProgress() + min);
            }
        });
        box.addView(label);
        box.addView(bar, new LinearLayout.LayoutParams(MATCH, WRAP));
        return box;
    }

    /** Fila tocable con título y descripción. */
    protected View menuRow(int iconRes, String title, String desc, Runnable onClick) {
        return menuRow(iconRes, 0xFF8E99A8, title, desc, onClick);
    }

    protected View menuRow(int iconRes, int color, String title, String desc, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        row.setOnClickListener(v -> onClick.run());

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN);
        icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        icon.setPadding(dp(10), dp(10), dp(10), dp(10));
        icon.setBackground(rounded(color, 12));
        row.addView(icon, new LinearLayout.LayoutParams(dp(44), dp(44)));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(12), 0, 0, 0);
        col.addView(text(title, 15, true, TEXT));
        col.addView(text(desc, 12, false, MUTED));
        row.addView(col, new LinearLayout.LayoutParams(0, WRAP, 1f));

        row.addView(icon(R.drawable.ic_ui_chevron, 20, MUTED));
        return row;
    }

    /** Fila «nombre … valor». */
    protected View infoRow(String name, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(6), 0, dp(6));
        row.addView(text(name, 14, false, MUTED), new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView v = text(value, 14, true, TEXT);
        v.setGravity(Gravity.END);
        row.addView(v, new LinearLayout.LayoutParams(0, WRAP, 1.3f));
        return row;
    }

    protected ProgressBar bar(int percent) {
        ProgressBar p = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        p.setMax(100);
        p.setProgress(Math.max(0, Math.min(100, percent)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, dp(8));
        lp.setMargins(0, dp(8), 0, dp(8));
        p.setLayoutParams(lp);
        return p;
    }

    protected void choose(String title, String[] items, int checked, IntConsumer onChoice) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setSingleChoiceItems(items, checked, (dialog, which) -> {
                    dialog.dismiss();
                    onChoice.accept(which);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    protected void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    protected void open(Class<?> cls) {
        startActivity(new Intent(this, cls));
    }

    protected void openSettings(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            toast("Esta pantalla no existe en tu sistema");
        }
    }

    /** Botón que abre una pantalla de ajustes del sistema. */
    protected Button shortcut(String label, String action) {
        return button(label + "  ↗", () -> openSettings(action));
    }

    protected static String fmt(long bytes) {
        if (bytes >= (1L << 30)) {
            return String.format(Locale.US, "%.1f GB", bytes / (double) (1L << 30));
        }
        if (bytes >= (1L << 20)) {
            return String.format(Locale.US, "%.0f MB", bytes / (double) (1L << 20));
        }
        return String.format(Locale.US, "%.0f KB", bytes / 1024.0);
    }

    // ------------------------------------------------------------------ ajustes del sistema (genéricos)

    protected String missingMessage(int scope) {
        return scope == Sys.SYSTEM
                ? "Falta el permiso de ajustes del sistema, o tu sistema no admite este ajuste"
                : "Falta el permiso por ADB, o tu sistema no admite este ajuste";
    }

    protected View settingToggle(String label, int scope, String key, int on, int off, int def) {
        boolean cur = Sys.getInt(this, scope, key, def) == on;
        return toggle(label, cur, (b, checked) -> {
            if (!Sys.putInt(this, scope, key, checked ? on : off)) {
                toast(missingMessage(scope));
            }
        });
    }

    protected View settingChoice(String label, int scope, String key, String[] names,
                                 int[] values, int def) {
        final Button b = button(label + ": " + nameFor(names, values,
                Sys.getInt(this, scope, key, def)), () -> { });
        b.setOnClickListener(v -> {
            int now = Sys.getInt(this, scope, key, def);
            int checked = 0;
            for (int i = 0; i < values.length; i++) {
                if (values[i] == now) {
                    checked = i;
                }
            }
            choose(label, names, checked, which -> {
                if (Sys.putInt(this, scope, key, values[which])) {
                    b.setText(label + ": " + names[which]);
                } else {
                    toast(missingMessage(scope));
                }
            });
        });
        return b;
    }

    private String nameFor(String[] names, int[] values, int v) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == v) {
                return names[i];
            }
        }
        return String.valueOf(v);
    }

    protected View settingSlider(String title, int scope, String key, int min, int max,
                                 int def, String unit) {
        return slider(title, min, max, Sys.getInt(this, scope, key, def), unit, v -> {
            if (!Sys.putInt(this, scope, key, v)) {
                toast(missingMessage(scope));
            }
        });
    }

    /** Selector de acción para una clave (gesto, botón o rutina). */
    protected View actionRow(String label, String key, ActionType def) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(10), 0, 0);
        row.addView(text(label, 14, false, TEXT));

        final Button b = button(actionLabel(key, def), () -> { });
        b.setOnClickListener(v -> {
            ActionType[] all = ActionType.values();
            String[] names = new String[all.length];
            int checked = 0;
            ActionType current = prefs.getActionByKey(key, def);
            for (int i = 0; i < all.length; i++) {
                names[i] = all[i].label;
                if (all[i] == current) {
                    checked = i;
                }
            }
            choose(label, names, checked, which -> {
                ActionType chosen = all[which];
                if (chosen == ActionType.OPEN_APP) {
                    pickApp(pkg -> {
                        prefs.setActionByKey(key, ActionType.OPEN_APP);
                        prefs.setAppByKey(key, pkg);
                        b.setText(actionLabel(key, def));
                    });
                } else {
                    prefs.setActionByKey(key, chosen);
                    b.setText(actionLabel(key, def));
                }
            });
        });
        row.addView(b);
        return row;
    }

    private String actionLabel(String key, ActionType def) {
        ActionType a = prefs.getActionByKey(key, def);
        if (a == ActionType.OPEN_APP) {
            String pkg = prefs.getAppByKey(key);
            return "Abrir: " + (pkg == null ? "(elige una app)" : appLabel(pkg));
        }
        return a.label;
    }

    // ------------------------------------------------------------------ apps

    protected String appLabel(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    protected void pickApp(Consumer<String> onPick) {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = pm.queryIntentActivities(main, 0);
        final List<String[]> apps = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo ri : found) {
            String pkg = ri.activityInfo.packageName;
            if (seen.add(pkg)) {
                apps.add(new String[] {ri.loadLabel(pm).toString(), pkg});
            }
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = apps.get(i)[0];
        }
        new AlertDialog.Builder(this)
                .setTitle("Elige la app")
                .setItems(names, (dialog, which) -> onPick.accept(apps.get(which)[1]))
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ------------------------------------------------------------------ permisos

    protected boolean isServiceEnabled() {
        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) {
            return false;
        }
        ComponentName me = new ComponentName(this, GestureService.class);
        for (String s : enabled.split(":")) {
            if (s.equalsIgnoreCase(me.flattenToString())
                    || s.equalsIgnoreCase(me.flattenToShortString())) {
                return true;
            }
        }
        return false;
    }

    protected boolean canWriteSettings() {
        return Settings.System.canWrite(this);
    }

    protected boolean canWriteSecure() {
        return checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                == PackageManager.PERMISSION_GRANTED;
    }

    protected void copy(String label, String value) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, value));
            toast("Copiado");
        }
    }

    /** Muestra los avisos de permisos que hagan falta en esta pantalla. */
    protected void pageNeeds(LinearLayout root, boolean system, boolean secure) {
        if (system) {
            needWriteSettings(root);
        }
        if (secure) {
            needSecure(root);
        }
    }

    protected boolean needWriteSettings(LinearLayout parent) {
        if (canWriteSettings()) {
            return false;
        }
        LinearLayout c = card(parent, "Permiso necesario");
        c.addView(hint("Para cambiar estos ajustes NXTLock necesita el permiso «Modificar "
                + "ajustes del sistema»."));
        c.addView(button("Conceder permiso", () -> startActivity(new Intent(
                Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName())))));
        return true;
    }

    protected boolean needSecure(LinearLayout parent) {
        if (canWriteSecure()) {
            return false;
        }
        LinearLayout c = card(parent, "Requiere un paso por ADB (una sola vez)");
        c.addView(hint("Android no permite que una app cambie estos ajustes por sí sola. Conecta "
                + "el teléfono a una PC con la depuración USB activada y ejecuta:"));
        TextView cmd = text(ADB_SECURE, 12, false, TEXT);
        cmd.setTypeface(Typeface.MONOSPACE);
        cmd.setTextIsSelectable(true);
        c.addView(cmd);
        c.addView(button("Copiar comando", () -> copy("adb", ADB_SECURE)));
        return true;
    }

    // ------------------------------------------------------------------ archivos y shell

    private static final int REQ_PICK = 4242;
    private Consumer<Uri> pickCallback;

    /** Abre el selector de archivos del sistema. */
    protected void pickFile(String mime, Consumer<Uri> cb) {
        pickCallback = cb;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType(mime);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, "Elige un archivo"), REQ_PICK);
        } catch (Exception e) {
            toast("No hay selector de archivos");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK && resultCode == RESULT_OK && data != null
                && data.getData() != null && pickCallback != null) {
            Consumer<Uri> cb = pickCallback;
            pickCallback = null;
            cb.accept(data.getData());
        }
    }

    /** Copia el contenido de un Uri a un archivo propio. */
    protected boolean copyUriTo(Uri uri, File dest) {
        try (InputStream in = getContentResolver().openInputStream(uri);
             OutputStream out = new java.io.FileOutputStream(dest)) {
            if (in == null) {
                return false;
            }
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Guarda un archivo en la carpeta Descargas (sin permisos de almacenamiento). */
    protected boolean saveToDownloads(File src, String name, String mime) {
        try {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Downloads.DISPLAY_NAME, name);
            cv.put(MediaStore.Downloads.MIME_TYPE, mime);
            cv.put(MediaStore.Downloads.RELATIVE_PATH, "Download");
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) {
                return false;
            }
            try (OutputStream out = getContentResolver().openOutputStream(uri);
                 java.io.FileInputStream in = new java.io.FileInputStream(src)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Ejecuta un comando de shell con Shizuku y entrega la salida en el hilo principal. */
    protected void sh(String cmd, Consumer<ShizukuHelper.Result> cb) {
        ShizukuHelper.run(cmd, cb);
    }

    protected void confirm(String title, String msg, Runnable yes) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(msg)
                .setPositiveButton("Aceptar", (d, w) -> yes.run())
                .setNegativeButton("Cancelar", null).show();
    }

    protected void showText(String title, String body) {
        TextView t = text(body, 12, false, TEXT);
        t.setTypeface(Typeface.MONOSPACE);
        t.setTextIsSelectable(true);
        t.setPadding(dp(20), dp(12), dp(20), dp(12));
        ScrollView sv = new ScrollView(this);
        sv.addView(t);
        new AlertDialog.Builder(this).setTitle(title).setView(sv)
                .setPositiveButton("Cerrar", null)
                .setNeutralButton("Copiar", (d, w) -> copy(title, body)).show();
    }

    /** Aviso de que se necesita Shizuku; devuelve true si ya está listo. */
    protected boolean needShizuku(LinearLayout parent) {
        if (ShizukuHelper.ready()) {
            return false;
        }
        LinearLayout c = card(parent, "Requiere Shizuku");
        c.addView(hint(ShizukuHelper.statusText()));
        c.addView(button("Abrir el Centro Shizuku", () -> {
            Intent i = new Intent(this, ModuleActivity.class);
            i.putExtra(ModuleActivity.EXTRA_ID, "shizuku");
            startActivity(i);
        }));
        return true;
    }

    /** Campo de texto con el estilo de la app. */
    protected EditText input(String hintText, String initial, boolean mono) {
        EditText e = new EditText(this);
        e.setHint(hintText);
        e.setText(initial);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setBackground(rounded(GRAY_BTN, 12));
        e.setPadding(dp(14), dp(10), dp(14), dp(10));
        e.setSingleLine(false);
        e.setLayoutParams(margins(0, 8, 0, 0));
        if (mono) {
            e.setTypeface(Typeface.MONOSPACE);
        }
        return e;
    }

    /** Botón de selección rápida de color. */
    protected View colorRow(String label, int current, int[] colors, IntConsumer onPick) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(10), 0, 0);
        box.addView(text(label, 14, false, TEXT));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(8), 0, 0);
        for (int c : colors) {
            View sw = new View(this);
            GradientDrawable g = rounded(c, 18);
            g.setStroke(dp(c == current ? 3 : 1), c == current ? BLUE : 0xFFB0B7C3);
            sw.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(36), dp(36));
            lp.setMargins(0, 0, dp(8), 0);
            sw.setOnClickListener(v -> {
                onPick.accept(c);
                rebuild();
            });
            row.addView(sw, lp);
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(row);
        box.addView(hs);
        return box;
    }

    /** Interruptor ligado a una preferencia booleana de NXTLock. */
    protected View prefToggle(String label, String key, boolean def) {
        return toggle(label, prefs.b(key, def), (b, c) -> prefs.putB(key, c));
    }

    protected View prefSlider(String title, String key, int min, int max, int def, String unit) {
        return slider(title, min, max, prefs.i(key, def), unit, v -> prefs.putI(key, v));
    }

    /** Botón de elección ligado a una preferencia entera. */
    protected View prefChoice(String label, String key, String[] names, int def) {
        int cur = Math.max(0, Math.min(names.length - 1, prefs.i(key, def)));
        final Button b = button(label + ": " + names[cur], () -> { });
        b.setOnClickListener(v -> choose(label, names,
                Math.max(0, Math.min(names.length - 1, prefs.i(key, def))), which -> {
                    prefs.putI(key, which);
                    b.setText(label + ": " + names[which]);
                }));
        return b;
    }
}
