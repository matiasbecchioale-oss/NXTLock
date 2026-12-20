package com.nxtlock;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

/** Pantalla completa de un solo color: toca para cambiar y buscar píxeles muertos. */
public class ScreenTestActivity extends Activity {

    private static final int[] COLORS = {
            0xFF000000, 0xFFFFFFFF, 0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFF808080};
    private static final String[] NAMES = {
            "Negro", "Blanco", "Rojo", "Verde", "Azul", "Gris"};

    private int index;
    private TextView view;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        view = new TextView(this);
        view.setGravity(android.view.Gravity.CENTER);
        view.setTextSize(14);
        view.setOnClickListener(v -> next());
        setContentView(view);
        apply();
        Toast.makeText(this, "Toca para cambiar de color. Atrás para salir.",
                Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideBars();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideBars();
        }
    }

    @SuppressWarnings("deprecation")
    private void hideBars() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    private void next() {
        index++;
        if (index >= COLORS.length) {
            finish();
            return;
        }
        apply();
    }

    private void apply() {
        int c = COLORS[index];
        view.setBackgroundColor(c);
        view.setText(NAMES[index]);
        boolean light = index == 1 || index == 5;
        view.setTextColor(light ? 0xFF000000 : 0xFFFFFFFF);
    }
}
