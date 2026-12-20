package com.nxtlock;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/** Detecta gestos de movimiento: sacudir, giro de muñeca, boca abajo y pasar la mano. */
public class SensorGestureDetector implements SensorEventListener {

    public interface Callback {
        void onSensorGesture(Gesture gesture);
    }

    private final SensorManager sm;
    private final Callback callback;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private boolean wantShake;
    private boolean wantFlip;
    private boolean wantTwist;
    private boolean wantWave;
    private boolean wantDoubleWave;

    private float shakeThreshold = 2.4f;   // en g
    private float twistThreshold = 4.6f;   // en rad/s
    private float proximityMax = 5f;

    // Sacudir
    private int shakeCount;
    private long firstShakePeak;
    private long lastShakePeak;
    private long lastShakeFire;

    // Boca abajo
    private boolean flipArmed;
    private long faceUpTime;
    private long lastFlipFire;

    // Giro de muñeca
    private int twistDir;
    private long twistTime;
    private long lastTwistFire;

    // Mano sobre el sensor de proximidad
    private boolean isNear;
    private long nearTime;
    private boolean wavePending;

    private final Runnable singleWave = new Runnable() {
        @Override
        public void run() {
            wavePending = false;
            if (wantWave) {
                callback.onSensorGesture(Gesture.WAVE);
            }
        }
    };

    public SensorGestureDetector(Context ctx, Callback callback) {
        this.sm = (SensorManager) ctx.getSystemService(Context.SENSOR_SERVICE);
        this.callback = callback;
    }

    /** sens: 1 (poco sensible) a 10 (muy sensible). */
    public void start(boolean shake, boolean flip, boolean twist, boolean wave, boolean doubleWave,
                      int sens) {
        stop();
        wantShake = shake;
        wantFlip = flip;
        wantTwist = twist;
        wantWave = wave;
        wantDoubleWave = doubleWave;
        shakeThreshold = 3.4f - 0.16f * sens;
        twistThreshold = 7.0f - 0.4f * sens;
        if (sm == null) {
            return;
        }

        if (shake || flip) {
            Sensor acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (acc != null) {
                sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_GAME);
            }
        }
        if (twist) {
            Sensor gyro = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
            if (gyro != null) {
                sm.registerListener(this, gyro, SensorManager.SENSOR_DELAY_GAME);
            }
        }
        if (wave || doubleWave) {
            Sensor prox = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY);
            if (prox != null) {
                proximityMax = prox.getMaximumRange();
                sm.registerListener(this, prox, SensorManager.SENSOR_DELAY_NORMAL);
            }
        }
    }

    public void stop() {
        if (sm != null) {
            sm.unregisterListener(this);
        }
        handler.removeCallbacksAndMessages(null);
        shakeCount = 0;
        flipArmed = false;
        twistDir = 0;
        isNear = false;
        wavePending = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        switch (event.sensor.getType()) {
            case Sensor.TYPE_ACCELEROMETER:
                onAccelerometer(event.values);
                break;
            case Sensor.TYPE_GYROSCOPE:
                onGyroscope(event.values);
                break;
            case Sensor.TYPE_PROXIMITY:
                onProximity(event.values[0]);
                break;
            default:
                break;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void onAccelerometer(float[] v) {
        long now = SystemClock.elapsedRealtime();

        if (wantShake) {
            float g = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                    / SensorManager.GRAVITY_EARTH;
            if (g > shakeThreshold && now - lastShakePeak > 120) {
                if (shakeCount > 0 && now - firstShakePeak > 1200) {
                    shakeCount = 0;
                }
                if (shakeCount == 0) {
                    firstShakePeak = now;
                }
                shakeCount++;
                lastShakePeak = now;
                if (shakeCount >= 3 && now - lastShakeFire > 1500) {
                    lastShakeFire = now;
                    shakeCount = 0;
                    callback.onSensorGesture(Gesture.SHAKE);
                }
            }
        }

        if (wantFlip) {
            float z = v[2];
            if (z > 6f) {
                faceUpTime = now;
                flipArmed = true;
            } else if (z < -7f && flipArmed && now - faceUpTime < 1500
                    && now - lastFlipFire > 1500) {
                flipArmed = false;
                lastFlipFire = now;
                callback.onSensorGesture(Gesture.FLIP_DOWN);
            }
        }
    }

    private void onGyroscope(float[] v) {
        // Giro alrededor del eje largo del teléfono: ida y vuelta rápida.
        float gy = v[1];
        if (Math.abs(gy) <= twistThreshold) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        int dir = gy > 0 ? 1 : -1;
        if (twistDir != 0 && dir != twistDir && now - twistTime < 600
                && now - lastTwistFire > 1500) {
            lastTwistFire = now;
            twistDir = 0;
            callback.onSensorGesture(Gesture.TWIST);
        } else {
            twistDir = dir;
            twistTime = now;
        }
    }

    private void onProximity(float value) {
        long now = SystemClock.elapsedRealtime();
        boolean near = value < Math.min(proximityMax, 5f);
        if (near) {
            if (!isNear) {
                isNear = true;
                nearTime = now;
            }
        } else if (isNear) {
            isNear = false;
            if (now - nearTime < 700) {
                onWave();
            }
        }
    }

    private void onWave() {
        if (!wantDoubleWave) {
            if (wantWave) {
                callback.onSensorGesture(Gesture.WAVE);
            }
            return;
        }
        if (wavePending) {
            handler.removeCallbacks(singleWave);
            wavePending = false;
            callback.onSensorGesture(Gesture.DOUBLE_WAVE);
        } else {
            wavePending = true;
            handler.postDelayed(singleWave, 900);
        }
    }
}
