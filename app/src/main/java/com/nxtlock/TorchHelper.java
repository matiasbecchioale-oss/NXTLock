package com.nxtlock;

import android.content.Context;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

/** Linterna con intensidad (Android 13+) y señal SOS. */
public final class TorchHelper {

    // Código morse de S O S en milisegundos, alternando encendido / apagado.
    private static final int[] SOS = {
            200, 200, 200, 200, 200, 600,
            600, 200, 600, 200, 600, 600,
            200, 200, 200, 200, 200, 1400};

    private static boolean on;
    private static boolean sosRunning;
    private static int sosStep;

    private final CameraManager cm;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String id;
    private int maxStrength = 1;

    public TorchHelper(Context c) {
        cm = (CameraManager) c.getSystemService(Context.CAMERA_SERVICE);
        if (cm == null) {
            return;
        }
        try {
            for (String cid : cm.getCameraIdList()) {
                CameraCharacteristics cc = cm.getCameraCharacteristics(cid);
                Boolean flash = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(flash) && facing != null
                        && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    id = cid;
                    if (Build.VERSION.SDK_INT >= 33) {
                        Integer max = cc.get(
                                CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);
                        if (max != null && max > 1) {
                            maxStrength = max;
                        }
                    }
                    break;
                }
            }
        } catch (Exception ignored) {
            // Sin linterna.
        }
    }

    public boolean available() {
        return id != null;
    }

    public boolean supportsStrength() {
        return maxStrength > 1;
    }

    public int maxStrength() {
        return maxStrength;
    }

    public boolean isOn() {
        return on;
    }

    public boolean isSosRunning() {
        return sosRunning;
    }

    /** Enciende con la intensidad dada (1..max) o apaga. */
    public boolean set(boolean enable, int strength) {
        if (id == null) {
            return false;
        }
        try {
            if (enable && supportsStrength() && Build.VERSION.SDK_INT >= 33) {
                cm.turnOnTorchWithStrengthLevel(id, Math.max(1, Math.min(maxStrength, strength)));
            } else {
                cm.setTorchMode(id, enable);
            }
            on = enable;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void startSos() {
        if (id == null || sosRunning) {
            return;
        }
        sosRunning = true;
        sosStep = 0;
        stepSos();
    }

    public void stopSos() {
        sosRunning = false;
        handler.removeCallbacksAndMessages(null);
        set(false, 1);
    }

    private void stepSos() {
        if (!sosRunning) {
            return;
        }
        boolean turnOn = sosStep % 2 == 0;
        set(turnOn, maxStrength);
        int delay = SOS[sosStep % SOS.length];
        sosStep = (sosStep + 1) % SOS.length;
        handler.postDelayed(this::stepSos, delay);
    }
}
