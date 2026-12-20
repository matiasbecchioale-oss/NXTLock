package com.nxtlock;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.app.ActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Path;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.widget.Toast;

/** Ejecuta las acciones asignadas a gestos, botones y rutinas. */
public class ActionRunner {

    private final GestureService svc;
    private final Context ctx;
    private final AudioManager audio;
    private final CameraManager camera;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String torchId;
    private boolean torchOn;

    public ActionRunner(GestureService service) {
        this.svc = service;
        this.ctx = service;
        this.audio = (AudioManager) service.getSystemService(Context.AUDIO_SERVICE);
        this.camera = (CameraManager) service.getSystemService(Context.CAMERA_SERVICE);
        initTorch();
    }

    public void release() {
        handler.removeCallbacksAndMessages(null);
    }

    private void initTorch() {
        if (camera == null) {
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
                    break;
                }
            }
            camera.registerTorchCallback(new CameraManager.TorchCallback() {
                @Override
                public void onTorchModeChanged(String cameraId, boolean enabled) {
                    if (cameraId.equals(torchId)) {
                        torchOn = enabled;
                    }
                }
            }, handler);
        } catch (Exception ignored) {
            // Sin linterna disponible.
        }
    }

    public void run(ActionType action, String packageName) {
        switch (action) {
            case BACK:
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
                break;
            case HOME:
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
                break;
            case RECENTS:
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS);
                break;
            case NOTIFICATIONS:
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
                break;
            case QUICK_SETTINGS:
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS);
                break;
            case LOCK_SCREEN:
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN);
                break;
            case SCREENSHOT:
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT);
                break;
            case POWER_MENU:
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG);
                break;
            case SPLIT_SCREEN:
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN);
                break;
            case TORCH:
                toggleTorch();
                break;
            case CAMERA:
                startIntent(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
                break;
            case PLAY_PAUSE:
                mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
                break;
            case NEXT_TRACK:
                mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT);
                break;
            case PREV_TRACK:
                mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS);
                break;
            case VOLUME_UP:
                adjustVolume(AudioManager.ADJUST_RAISE);
                break;
            case VOLUME_DOWN:
                adjustVolume(AudioManager.ADJUST_LOWER);
                break;
            case MUTE_MEDIA:
                adjustVolume(AudioManager.ADJUST_TOGGLE_MUTE);
                break;
            case TOGGLE_VIBRATE:
                toggleRinger();
                break;
            case BRIGHTNESS_UP:
                changeBrightness(35);
                break;
            case BRIGHTNESS_DOWN:
                changeBrightness(-35);
                break;
            case SCROLL_UP:
                scroll(true);
                break;
            case SCROLL_DOWN:
                scroll(false);
                break;
            case ASSISTANT:
                openAssistant();
                break;
            case DIALER:
                startIntent(new Intent(Intent.ACTION_DIAL));
                break;
            case OPEN_PANEL:
                svc.showPanel();
                break;
            case TOGGLE_KEEP_AWAKE:
                svc.toggleKeepAwake();
                break;
            case TOGGLE_AUTOROTATE:
                toggleAutoRotate();
                break;
            case TOGGLE_GRAYSCALE:
                toggleGrayscale();
                break;
            case TOGGLE_NIGHT_LIGHT:
                toggleSecure("night_display_activated", 1, 0, "Luz nocturna");
                break;
            case TOGGLE_INVERT:
                toggleSecure("accessibility_display_inversion_enabled", 1, 0, "Colores invertidos");
                break;
            case TOGGLE_DARK_MODE:
                toggleDarkMode();
                break;
            case CLEAN_RAM:
                cleanRam();
                break;
            case INTERNET_PANEL:
                startIntent(new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY));
                break;
            case VOLUME_PANEL:
                startIntent(new Intent(Settings.Panel.ACTION_VOLUME));
                break;
            case OPEN_NXTLOCK:
                openApp(ctx.getPackageName());
                break;
            case OPEN_SETTINGS:
                startIntent(new Intent(Settings.ACTION_SETTINGS));
                break;
            case OPEN_BROWSER:
                openCategory(Intent.CATEGORY_APP_BROWSER);
                break;
            case OPEN_MESSAGES:
                openCategory(Intent.CATEGORY_APP_MESSAGING);
                break;
            case OPEN_CALCULATOR:
                openCategory(Intent.CATEGORY_APP_CALCULATOR);
                break;
            case OPEN_GALLERY:
                openCategory(Intent.CATEGORY_APP_GALLERY);
                break;
            case OPEN_MAPS:
                openCategory(Intent.CATEGORY_APP_MAPS);
                break;
            case OPEN_CALENDAR:
                openCategory(Intent.CATEGORY_APP_CALENDAR);
                break;
            case OPEN_MUSIC:
                openCategory(Intent.CATEGORY_APP_MUSIC);
                break;
            case OPEN_EMAIL:
                openCategory(Intent.CATEGORY_APP_EMAIL);
                break;
            case OPEN_APP:
                openApp(packageName);
                break;
            default:
                break;
        }
    }

    private boolean startIntent(Intent intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            ctx.startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void toast(String text) {
        Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show();
    }

    /** Devuelve true (y abre la pantalla de permiso) si falta el permiso de ajustes del sistema. */
    private boolean missingWriteSettings() {
        if (Settings.System.canWrite(ctx)) {
            return false;
        }
        toast("Concede el permiso de ajustes del sistema a NXTLock");
        startIntent(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:" + ctx.getPackageName())));
        return true;
    }

    private boolean missingSecure() {
        if (ctx.checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                == PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        toast("Falta el permiso por ADB (mira Sistema en NXTLock)");
        return true;
    }

    private void toggleTorch() {
        if (torchId == null || camera == null) {
            toast("Este teléfono no tiene linterna disponible");
            return;
        }
        try {
            camera.setTorchMode(torchId, !torchOn);
            torchOn = !torchOn;
        } catch (Exception e) {
            toast("No se pudo usar la linterna");
        }
    }

    private void mediaKey(int keyCode) {
        if (audio == null) {
            return;
        }
        long t = SystemClock.uptimeMillis();
        audio.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, keyCode, 0));
        audio.dispatchMediaKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, keyCode, 0));
    }

    private void adjustVolume(int direction) {
        if (audio == null) {
            return;
        }
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI);
    }

    private void toggleRinger() {
        if (audio == null) {
            return;
        }
        boolean wasNormal = audio.getRingerMode() == AudioManager.RINGER_MODE_NORMAL;
        try {
            audio.setRingerMode(wasNormal
                    ? AudioManager.RINGER_MODE_VIBRATE
                    : AudioManager.RINGER_MODE_NORMAL);
            toast(wasNormal ? "Modo vibración" : "Sonido activado");
        } catch (SecurityException e) {
            toast("No se puede cambiar el modo mientras No molestar está activo");
        }
    }

    private void changeBrightness(int delta) {
        if (missingWriteSettings()) {
            return;
        }
        try {
            ContentResolver cr = ctx.getContentResolver();
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            int current = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128);
            int next = Math.max(5, Math.min(255, current + delta));
            Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, next);
        } catch (Exception e) {
            toast("No se pudo cambiar el brillo");
        }
    }

    private void toggleAutoRotate() {
        if (missingWriteSettings()) {
            return;
        }
        try {
            ContentResolver cr = ctx.getContentResolver();
            int current = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1);
            Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION,
                    current == 1 ? 0 : 1);
            toast(current == 1 ? "Rotación bloqueada" : "Rotación automática");
        } catch (Exception e) {
            toast("No se pudo cambiar la rotación");
        }
    }

    private void toggleSecure(String key, int on, int off, String name) {
        if (missingSecure()) {
            return;
        }
        boolean isOn = Sys.getInt(ctx, Sys.SECURE, key, off) == on;
        if (Sys.putInt(ctx, Sys.SECURE, key, isOn ? off : on)) {
            toast(name + (isOn ? ": desactivado" : ": activado"));
        } else {
            toast("Tu sistema no admite este ajuste");
        }
    }

    private void toggleGrayscale() {
        if (missingSecure()) {
            return;
        }
        boolean enabled = Sys.getInt(ctx, Sys.SECURE,
                "accessibility_display_daltonizer_enabled", 0) == 1;
        boolean gray = enabled
                && Sys.getInt(ctx, Sys.SECURE, "accessibility_display_daltonizer", -1) == 0;
        if (gray) {
            Sys.putInt(ctx, Sys.SECURE, "accessibility_display_daltonizer_enabled", 0);
            toast("Escala de grises: desactivada");
        } else {
            Sys.putInt(ctx, Sys.SECURE, "accessibility_display_daltonizer", 0);
            Sys.putInt(ctx, Sys.SECURE, "accessibility_display_daltonizer_enabled", 1);
            toast("Escala de grises: activada");
        }
    }

    private void toggleDarkMode() {
        if (missingSecure()) {
            return;
        }
        boolean dark = Sys.getInt(ctx, Sys.SECURE, "ui_night_mode", 0) == 2;
        Sys.putInt(ctx, Sys.SECURE, "ui_night_mode", dark ? 1 : 2);
        toast(dark ? "Modo claro" : "Modo oscuro");
    }

    private void cleanRam() {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        if (am == null) {
            return;
        }
        int closed = 0;
        try {
            for (ApplicationInfo ai : ctx.getPackageManager().getInstalledApplications(0)) {
                if (!ai.packageName.equals(ctx.getPackageName())) {
                    am.killBackgroundProcesses(ai.packageName);
                    closed++;
                }
            }
            toast("Memoria liberada (" + closed + " apps revisadas)");
        } catch (Exception e) {
            toast("No se pudo limpiar la memoria");
        }
    }

    /** up = true: ver contenido anterior (el dedo baja); false: ver contenido siguiente. */
    private void scroll(boolean up) {
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        float x = dm.widthPixels / 2f;
        float from = dm.heightPixels * (up ? 0.35f : 0.65f);
        float to = dm.heightPixels * (up ? 0.65f : 0.35f);
        Path path = new Path();
        path.moveTo(x, from);
        path.lineTo(x, to);
        GestureDescription.Builder builder = new GestureDescription.Builder();
        builder.addStroke(new GestureDescription.StrokeDescription(path, 0, 220));
        svc.dispatchGesture(builder.build(), null, null);
    }

    private void openAssistant() {
        if (!startIntent(new Intent(Intent.ACTION_VOICE_COMMAND))) {
            if (!startIntent(new Intent(Intent.ACTION_ASSIST))) {
                toast("No hay un asistente de voz disponible");
            }
        }
    }

    private void openCategory(String category) {
        Intent i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category);
        if (!startIntent(i)) {
            toast("No hay una app instalada para esto");
        }
    }

    private void openApp(String packageName) {
        if (packageName == null) {
            toast("Elige una app para esta acción");
            return;
        }
        Intent launch = ctx.getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch == null || !startIntent(launch)) {
            toast("No se pudo abrir la app");
        }
    }
}
