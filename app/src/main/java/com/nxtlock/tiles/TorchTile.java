package com.nxtlock.tiles;

import android.content.Context;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Mosaico de ajustes rápidos: linterna. */
public class TorchTile extends TileService {

    private CameraManager camera;
    private String torchId;
    private boolean torchOn;
    private boolean registered;

    private final CameraManager.TorchCallback callback = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeChanged(String cameraId, boolean enabled) {
            if (cameraId.equals(torchId)) {
                torchOn = enabled;
                refresh();
            }
        }
    };

    @Override
    public void onStartListening() {
        camera = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
        findTorch();
        if (camera != null && !registered) {
            camera.registerTorchCallback(callback, new Handler(Looper.getMainLooper()));
            registered = true;
        }
        refresh();
    }

    @Override
    public void onStopListening() {
        if (camera != null && registered) {
            camera.unregisterTorchCallback(callback);
            registered = false;
        }
    }

    @Override
    public void onClick() {
        if (camera == null || torchId == null) {
            return;
        }
        try {
            camera.setTorchMode(torchId, !torchOn);
        } catch (Exception ignored) {
            // La cámara está en uso.
        }
    }

    private void findTorch() {
        if (camera == null || torchId != null) {
            return;
        }
        try {
            for (String id : camera.getCameraIdList()) {
                CameraCharacteristics cc = camera.getCameraCharacteristics(id);
                Boolean flash = cc.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = cc.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(flash) && facing != null
                        && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    torchId = id;
                    return;
                }
            }
        } catch (Exception ignored) {
            // Sin linterna.
        }
    }

    private void refresh() {
        Tile t = getQsTile();
        if (t == null) {
            return;
        }
        t.setState(torchId == null ? Tile.STATE_UNAVAILABLE
                : torchOn ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }
}
