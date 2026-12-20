package com.nxtlock;

import android.app.Activity;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Muestra en vivo las lecturas de los sensores principales. */
public class SensorsActivity extends Activity implements SensorEventListener {

    private SensorManager sm;
    private TextView tv;
    private final Map<String, String> values = new TreeMap<>();
    private long lastDraw;

    private static final int[] TYPES = {
            Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_GYROSCOPE, Sensor.TYPE_MAGNETIC_FIELD,
            Sensor.TYPE_LIGHT, Sensor.TYPE_PROXIMITY, Sensor.TYPE_PRESSURE, Sensor.TYPE_GRAVITY,
            Sensor.TYPE_LINEAR_ACCELERATION, Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_AMBIENT_TEMPERATURE, Sensor.TYPE_RELATIVE_HUMIDITY};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        float d = getResources().getDisplayMetrics().density;
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFFF3F5F9);
        tv = new TextView(this);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(13);
        tv.setTextColor(0xFF1B1F23);
        int pad = Math.round(16 * d);
        tv.setPadding(pad, pad, pad, pad);
        tv.setText("Mueve el teléfono, tapa el sensor de proximidad o cambia la luz…");
        sv.addView(tv);
        setContentView(sv);
        sm = (SensorManager) getSystemService(SENSOR_SERVICE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sm == null) {
            return;
        }
        for (int type : TYPES) {
            Sensor s = sm.getDefaultSensor(type);
            if (s != null) {
                sm.registerListener(this, s, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sm != null) {
            sm.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(3, e.values.length); i++) {
            if (i > 0) {
                sb.append("  ");
            }
            sb.append(String.format(Locale.US, "%8.2f", e.values[i]));
        }
        values.put(e.sensor.getName(), sb.toString());
        long now = SystemClock.elapsedRealtime();
        if (now - lastDraw < 120) {
            return;
        }
        lastDraw = now;
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, String> en : values.entrySet()) {
            out.append(en.getKey()).append('\n').append("  ").append(en.getValue()).append("\n\n");
        }
        tv.setText(out.toString());
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }
}
