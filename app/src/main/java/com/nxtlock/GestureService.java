package com.nxtlock;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import java.util.EnumSet;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.ComponentCallbacks;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.content.ContentResolver;
import android.media.AudioManager;
import android.provider.Settings;
import java.util.Objects;
import android.view.accessibility.AccessibilityEvent;

/**
 * Servicio de accesibilidad de NXTLock: franjas táctiles en los bordes, sensores, panel de apps,
 * perfiles por app (pantalla activa, rotación, gestos) y ejecución de acciones.
 */
public class GestureService extends AccessibilityService
        implements EdgeStripView.Listener, SensorGestureDetector.Callback,
        SharedPreferences.OnSharedPreferenceChangeListener {

    private static final String TAG = "NXTLock";

    private static final int STRIP_FLAGS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;

    private Prefs prefs;
    private ActionRunner runner;
    private WindowManager windowManager;
    private SensorGestureDetector sensors;
    private KeyguardManager keyguard;
    private Vibrator vibrator;
    private PanelOverlay panel;
    private AudioManager audio;

    private static GestureService instance;

    // Botones de volumen
    private boolean upDown;
    private boolean downDown;
    private boolean comboFired;
    private boolean upLongFired;
    private boolean downLongFired;

    // Efectos de perfil
    private String appliedPkg;
    private int savedBrightness = -1;
    private int savedBrightnessMode;

    private final Runnable upLong = new Runnable() {
        @Override
        public void run() {
            if (upDown && !comboFired) {
                upLongFired = true;
                fireGesture(Gesture.VOL_UP_LONG);
            }
        }
    };

    private final Runnable downLong = new Runnable() {
        @Override
        public void run() {
            if (downDown && !comboFired) {
                downLongFired = true;
                fireGesture(Gesture.VOL_DOWN_LONG);
            }
        }
    };

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final EdgeStripView[] strips = new EdgeStripView[4];
    private final WindowManager.LayoutParams[] stripLp = new WindowManager.LayoutParams[4];
    private RawTouchDetector rawDetector;
    private boolean replaying;
    private ClockOverlay clock;
    private StatusIconsOverlay statusIcons;
    private ChargeOverlay charge;
    private View stateView;

    private boolean screenOn = true;
    private boolean leftDown;
    private boolean rightDown;
    private boolean squeezeFired;
    private String foregroundPkg;

    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            refresh();
        }
    };

    private final Runnable squeezeRunnable = new Runnable() {
        @Override
        public void run() {
            if (leftDown && rightDown && !squeezeFired) {
                squeezeFired = true;
                EdgeStripView l = strips[EdgeStripView.Edge.LEFT.ordinal()];
                EdgeStripView r = strips[EdgeStripView.Edge.RIGHT.ordinal()];
                if (l != null) {
                    l.cancelCurrent();
                }
                if (r != null) {
                    r.cancelCurrent();
                }
                fireGesture(Gesture.SQUEEZE);
            }
        }
    };

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (Intent.ACTION_POWER_CONNECTED.equals(action)) {
                runRoutine(Routine.POWER_ON);
                if (charge != null) {
                    charge.play(false);
                }
                return;
            } else if (Intent.ACTION_POWER_DISCONNECTED.equals(action)) {
                runRoutine(Routine.POWER_OFF);
                return;
            } else if (Intent.ACTION_BATTERY_LOW.equals(action)) {
                runRoutine(Routine.BATTERY_LOW);
                return;
            } else if (AudioManager.ACTION_HEADSET_PLUG.equals(action)) {
                // El sistema reenvía el último estado al registrarse: se ignora.
                if (!isInitialStickyBroadcast()) {
                    runRoutine(intent.getIntExtra("state", 0) == 1
                            ? Routine.HEADSET_IN : Routine.HEADSET_OUT);
                }
                return;
            } else if (Intent.ACTION_SCREEN_ON.equals(action)) {
                screenOn = true;
            } else if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                screenOn = false;
            } else if (Intent.ACTION_USER_PRESENT.equals(action)) {
                runRoutine(Routine.UNLOCK);
            }
            refresh();
        }
    };

    private final ComponentCallbacks configCallbacks = new ComponentCallbacks() {
        @Override
        public void onConfigurationChanged(Configuration newConfig) {
            handler.removeCallbacks(refreshRunnable);
            handler.postDelayed(refreshRunnable, 300);
        }

        @Override
        public void onLowMemory() {
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        prefs = new Prefs(this);
        runner = new ActionRunner(this);
        sensors = new SensorGestureDetector(this, this);
        windowManager = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        keyguard = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        panel = new PanelOverlay(this, windowManager, prefs);
        clock = new ClockOverlay(this, windowManager, prefs);
        statusIcons = new StatusIconsOverlay(this, windowManager, prefs);
        charge = new ChargeOverlay(this, windowManager, prefs);
        audio = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        instance = this;

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        screenOn = pm == null || pm.isInteractive();

        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_USER_PRESENT);
        filter.addAction(Intent.ACTION_POWER_CONNECTED);
        filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
        filter.addAction(Intent.ACTION_BATTERY_LOW);
        filter.addAction(AudioManager.ACTION_HEADSET_PLUG);
        registerReceiver(stateReceiver, filter);

        prefs.raw().registerOnSharedPreferenceChangeListener(this);
        registerComponentCallbacks(configCallbacks);
        refresh();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                || event.getPackageName() == null || prefs == null) {
            return;
        }
        String pkg = event.getPackageName().toString();
        // Las ventanas del sistema y las nuestras no cuentan como «app en primer plano».
        if (pkg.equals(getPackageName()) || pkg.equals("com.android.systemui")
                || pkg.contains("inputmethod") || pkg.contains("keyboard")) {
            return;
        }
        if (!pkg.equals(foregroundPkg)) {
            foregroundPkg = pkg;
            handler.removeCallbacks(refreshRunnable);
            handler.postDelayed(refreshRunnable, 150);
        }
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public boolean onUnbind(Intent intent) {
        shutdown();
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        shutdown();
        super.onDestroy();
    }

    private void shutdown() {
        instance = null;
        handler.removeCallbacksAndMessages(null);
        if (prefs != null) {
            prefs.raw().unregisterOnSharedPreferenceChangeListener(this);
        }
        try {
            unregisterReceiver(stateReceiver);
        } catch (Exception ignored) {
            // Ya estaba desregistrado.
        }
        try {
            unregisterComponentCallbacks(configCallbacks);
        } catch (Exception ignored) {
            // Ya estaba desregistrado.
        }
        removeStrips();
        removeStateView();
        if (clock != null) {
            clock.hide();
            statusIcons.hide();
            charge.stop();
        }
        if (panel != null) {
            panel.hide();
        }
        if (sensors != null) {
            sensors.stop();
        }
        if (runner != null) {
            runner.release();
        }
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        handler.removeCallbacks(refreshRunnable);
        handler.postDelayed(refreshRunnable, 200);
    }

    // ------------------------------------------------------------------ botones, rutinas y perfiles

    /** Servicio en ejecución, o null si está desactivado. */
    public static GestureService get() {
        return instance;
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        if (prefs == null || !prefs.master()) {
            return false;
        }
        int code = event.getKeyCode();
        boolean isUp = code == KeyEvent.KEYCODE_VOLUME_UP;
        if (!isUp && code != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return false;
        }
        boolean upSet = isAssigned(Gesture.VOL_UP_LONG);
        boolean downSet = isAssigned(Gesture.VOL_DOWN_LONG);
        boolean bothSet = isAssigned(Gesture.VOL_BOTH);
        if (!upSet && !downSet && !bothSet) {
            return false;
        }

        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getRepeatCount() > 0) {
                return true;
            }
            if (isUp) {
                upDown = true;
            } else {
                downDown = true;
            }
            if (upDown && downDown && bothSet) {
                handler.removeCallbacks(upLong);
                handler.removeCallbacks(downLong);
                comboFired = true;
                fireGesture(Gesture.VOL_BOTH);
                return true;
            }
            if (isUp ? upSet : downSet) {
                handler.postDelayed(isUp ? upLong : downLong,
                        ViewConfiguration.getLongPressTimeout());
            }
            return true;
        }

        if (event.getAction() == KeyEvent.ACTION_UP) {
            handler.removeCallbacks(isUp ? upLong : downLong);
            boolean consumed = comboFired || (isUp ? upLongFired : downLongFired);
            if (isUp) {
                upDown = false;
                upLongFired = false;
            } else {
                downDown = false;
                downLongFired = false;
            }
            if (!upDown && !downDown) {
                comboFired = false;
            }
            if (!consumed && audio != null) {
                // Pulsación corta: se hace el cambio de volumen normal.
                audio.adjustSuggestedStreamVolume(
                        isUp ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER,
                        AudioManager.USE_DEFAULT_STREAM_TYPE, AudioManager.FLAG_SHOW_UI);
            }
            return true;
        }
        return true;
    }

    private void runRoutine(Routine r) {
        if (prefs == null || !prefs.master()) {
            return;
        }
        ActionType a = prefs.getActionByKey(r.key(), ActionType.NONE);
        if (a == ActionType.NONE) {
            return;
        }
        runner.run(a, prefs.getAppByKey(r.key()));
    }

    /** Brillo y volumen multimedia propios de la app que pasa a primer plano. */
    private void applyProfileEffects(AppProfile profile) {
        try {
            if (Settings.System.canWrite(this)) {
                ContentResolver cr = getContentResolver();
                if (profile != null && profile.brightness > 0) {
                    if (savedBrightness == -1) {
                        savedBrightness = Settings.System.getInt(cr,
                                Settings.System.SCREEN_BRIGHTNESS, 128);
                        savedBrightnessMode = Settings.System.getInt(cr,
                                Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
                    }
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS,
                            Math.max(5, Math.min(255, profile.brightness * 255 / 100)));
                } else if (savedBrightness != -1) {
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, savedBrightness);
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                            savedBrightnessMode);
                    savedBrightness = -1;
                }
            }
            if (profile != null && profile.mediaVolume >= 0 && audio != null) {
                int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                audio.setStreamVolume(AudioManager.STREAM_MUSIC,
                        Math.round(max * profile.mediaVolume / 100f), 0);
            }
        } catch (Exception e) {
            Log.e(TAG, "No se pudo aplicar el perfil", e);
        }
    }

    // ------------------------------------------------------------------ API para ActionRunner

    public void showPanel() {
        if (panel != null) {
            panel.toggle();
        }
    }

    public void toggleKeepAwake() {
        prefs.raw().edit().putBoolean(Prefs.K_AWAKE, !prefs.awake()).apply();
    }

    // ------------------------------------------------------------------ construcción

    private AppProfile currentProfile() {
        return foregroundPkg == null ? null : prefs.getProfile(foregroundPkg);
    }

    private void refresh() {
        if (prefs == null || windowManager == null) {
            return;
        }
        removeStrips();
        sensors.stop();
        resetSqueezeState();
        updateStateView();
        clock.apply(screenOn);
        statusIcons.apply(screenOn);

        AppProfile profile = currentProfile();
        if (!Objects.equals(appliedPkg, foregroundPkg)) {
            appliedPkg = foregroundPkg;
            applyProfileEffects(profile);
        }
        boolean gesturesBlocked = profile != null && profile.disableGestures;
        if (!prefs.master() || !screenOn || gesturesBlocked) {
            return;
        }
        if (!keyguard.isKeyguardLocked()) {
            if (prefs.rawTouch() && ShizukuHelper.ready()) {
                startRaw();
            } else {
                buildStrips();
            }
        }
        startSensors();
    }

    /**
     * Una ventana invisible de 1 px mantiene la pantalla encendida y/o fuerza la orientación según
     * los ajustes globales y el perfil de la app en primer plano.
     */
    private void updateStateView() {
        AppProfile profile = currentProfile();
        boolean awake = prefs.awake() || (profile != null && profile.keepAwake);
        int orientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
        if (profile != null) {
            switch (profile.rotation) {
                case AppProfile.ROT_AUTO:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR;
                    break;
                case AppProfile.ROT_PORTRAIT:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
                    break;
                case AppProfile.ROT_LANDSCAPE:
                    orientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE;
                    break;
                default:
                    break;
            }
        }
        removeStateView();
        if (!awake && orientation == ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
            return;
        }
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        if (awake) {
            flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        }
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                1, 1, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, flags,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.screenOrientation = orientation;
        lp.setTitle("NXTLock-state");
        View v = new View(this);
        try {
            windowManager.addView(v, lp);
            stateView = v;
        } catch (Exception e) {
            Log.e(TAG, "No se pudo crear la ventana de estado", e);
        }
    }

    private void removeStateView() {
        if (stateView == null) {
            return;
        }
        try {
            windowManager.removeView(stateView);
        } catch (Exception ignored) {
            // Ya no estaba.
        }
        stateView = null;
    }

    private void resetSqueezeState() {
        leftDown = false;
        rightDown = false;
        squeezeFired = false;
        handler.removeCallbacks(squeezeRunnable);
        handler.removeCallbacks(upLong);
        handler.removeCallbacks(downLong);
        upDown = false;
        downDown = false;
        comboFired = false;
        upLongFired = false;
        downLongFired = false;
    }

    private boolean isAssigned(Gesture g) {
        return prefs.getAction(g) != ActionType.NONE;
    }

    /** Gestos asignados para un borde. */
    private EnumSet<EdgeStripView.Kind> enabledKinds(EdgeStripView.Edge edge) {
        EnumSet<EdgeStripView.Kind> set = EnumSet.noneOf(EdgeStripView.Kind.class);
        for (EdgeStripView.Kind k : EdgeStripView.Kind.values()) {
            Gesture g = map(edge, k);
            if (g != null && isAssigned(g)) {
                set.add(k);
            }
        }
        if ((edge == EdgeStripView.Edge.LEFT || edge == EdgeStripView.Edge.RIGHT)
                && isAssigned(Gesture.SQUEEZE)) {
            set.add(EdgeStripView.Kind.LONG_PRESS);
        }
        return set;
    }

    @SuppressWarnings("unchecked")
    private void startRaw() {
        EnumSet<EdgeStripView.Kind>[] kinds = new EnumSet[4];
        boolean any = false;
        for (EdgeStripView.Edge e : EdgeStripView.Edge.values()) {
            kinds[e.ordinal()] = enabledKinds(e);
            any |= !kinds[e.ordinal()].isEmpty();
        }
        if (!any) {
            return;
        }
        rawDetector = new RawTouchDetector(this, prefs, this, kinds);
        rawDetector.start();
    }

    private void buildStrips() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int thick = Math.round(prefs.width() * dm.density);
        int margin = Math.round(prefs.margin() * dm.density);
        boolean visible = prefs.showStrips();
        float len = prefs.stripLen() / 100f;
        int pos = prefs.stripPos();
        boolean pass = prefs.passThrough();

        for (EdgeStripView.Edge edge : EdgeStripView.Edge.values()) {
            EnumSet<EdgeStripView.Kind> kinds = enabledKinds(edge);
            if (kinds.isEmpty()) {
                continue;
            }
            EdgeStripView view = new EdgeStripView(this, edge, this, visible, kinds, pass);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    thick, thick,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    STRIP_FLAGS,
                    PixelFormat.TRANSLUCENT);
            int vGrav = pos == 0 ? Gravity.TOP : pos == 2 ? Gravity.BOTTOM
                    : Gravity.CENTER_VERTICAL;
            int hGrav = pos == 0 ? Gravity.LEFT : pos == 2 ? Gravity.RIGHT
                    : Gravity.CENTER_HORIZONTAL;
            switch (edge) {
                case LEFT:
                    lp.width = thick;
                    lp.height = Math.round(dm.heightPixels * len);
                    lp.gravity = Gravity.LEFT | vGrav;
                    lp.x = margin;
                    break;
                case RIGHT:
                    lp.width = thick;
                    lp.height = Math.round(dm.heightPixels * len);
                    lp.gravity = Gravity.RIGHT | vGrav;
                    lp.x = margin;
                    break;
                case TOP:
                    lp.width = Math.round(dm.widthPixels * len);
                    lp.height = thick;
                    lp.gravity = Gravity.TOP | hGrav;
                    lp.y = margin;
                    break;
                case BOTTOM:
                default:
                    lp.width = Math.round(dm.widthPixels * len);
                    lp.height = thick;
                    lp.gravity = Gravity.BOTTOM | hGrav;
                    lp.y = margin;
                    break;
            }
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            lp.setTitle("NXTLock-" + edge.name());
            try {
                windowManager.addView(view, lp);
                strips[edge.ordinal()] = view;
                stripLp[edge.ordinal()] = lp;
            } catch (Exception e) {
                Log.e(TAG, "No se pudo crear la franja " + edge, e);
            }
        }
    }

    /** Vuelve las franjas transparentes al toque (o las restaura) para reenviar un gesto. */
    private void setStripsTouchable(boolean touchable) {
        for (int i = 0; i < strips.length; i++) {
            if (strips[i] == null || stripLp[i] == null) {
                continue;
            }
            if (touchable) {
                stripLp[i].flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            } else {
                stripLp[i].flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            }
            try {
                windowManager.updateViewLayout(strips[i], stripLp[i]);
            } catch (Exception ignored) {
                // La franja ya no existe.
            }
        }
    }

    @Override
    public void onEdgeUnhandled(EdgeStripView.Edge edge, float[] xs, float[] ys, int n,
                                long durationMs) {
        if (replaying || n <= 0 || !prefs.passThrough()) {
            return;
        }
        replaying = true;
        setStripsTouchable(false);
        final long dur = Math.max(40, Math.min(durationMs, 9000));
        final Path path = new Path();
        path.moveTo(xs[0], ys[0]);
        float moved = Math.abs(xs[n - 1] - xs[0]) + Math.abs(ys[n - 1] - ys[0]);
        if (n > 1 && moved > 4f) {
            for (int i = 1; i < n; i++) {
                path.lineTo(xs[i], ys[i]);
            }
        }
        final Runnable restore = new Runnable() {
            @Override
            public void run() {
                if (replaying) {
                    replaying = false;
                    setStripsTouchable(true);
                }
            }
        };
        handler.postDelayed(() -> {
            try {
                GestureDescription g = new GestureDescription.Builder()
                        .addStroke(new GestureDescription.StrokeDescription(path, 0, dur))
                        .build();
                boolean ok = dispatchGesture(g, new GestureResultCallback() {
                    @Override
                    public void onCompleted(GestureDescription d) {
                        handler.post(restore);
                    }

                    @Override
                    public void onCancelled(GestureDescription d) {
                        handler.post(restore);
                    }
                }, null);
                if (!ok) {
                    restore.run();
                }
            } catch (Exception e) {
                restore.run();
            }
        }, 40);
        handler.postDelayed(restore, dur + 1500);
    }

    /** Reproduce la animación de carga (vista previa desde la app). */
    public void previewCharge() {
        if (charge != null) {
            charge.play(true);
        }
    }

    private void removeStrips() {
        if (rawDetector != null) {
            rawDetector.stop();
            rawDetector = null;
        }
        replaying = false;
        for (int i = 0; i < strips.length; i++) {
            EdgeStripView v = strips[i];
            if (v == null) {
                continue;
            }
            v.release();
            try {
                windowManager.removeView(v);
            } catch (Exception ignored) {
                // La vista ya no estaba en pantalla.
            }
            strips[i] = null;
        }
    }

    private void startSensors() {
        sensors.start(
                isAssigned(Gesture.SHAKE),
                isAssigned(Gesture.FLIP_DOWN),
                isAssigned(Gesture.TWIST),
                isAssigned(Gesture.WAVE),
                isAssigned(Gesture.DOUBLE_WAVE),
                prefs.sensitivity());
    }

    // ------------------------------------------------------------------ gestos

    @Override
    public void onEdgeDown(EdgeStripView.Edge edge) {
        if (edge == EdgeStripView.Edge.LEFT) {
            leftDown = true;
        } else if (edge == EdgeStripView.Edge.RIGHT) {
            rightDown = true;
        } else {
            return;
        }
        if (leftDown && rightDown && isAssigned(Gesture.SQUEEZE)) {
            handler.postDelayed(squeezeRunnable, 300);
        }
    }

    @Override
    public void onEdgeUp(EdgeStripView.Edge edge) {
        if (edge == EdgeStripView.Edge.LEFT) {
            leftDown = false;
        } else if (edge == EdgeStripView.Edge.RIGHT) {
            rightDown = false;
        } else {
            return;
        }
        if (!(leftDown && rightDown)) {
            handler.removeCallbacks(squeezeRunnable);
        }
        if (!leftDown && !rightDown) {
            squeezeFired = false;
        }
    }

    @Override
    public void onEdgeGesture(EdgeStripView.Edge edge, EdgeStripView.Kind kind) {
        if (squeezeFired) {
            return;
        }
        boolean otherDown = (edge == EdgeStripView.Edge.LEFT && rightDown)
                || (edge == EdgeStripView.Edge.RIGHT && leftDown);
        if (otherDown && kind == EdgeStripView.Kind.LONG_PRESS && isAssigned(Gesture.SQUEEZE)) {
            return;
        }
        Gesture g = map(edge, kind);
        if (g != null) {
            fireGesture(g);
        }
    }

    @Override
    public void onSensorGesture(Gesture gesture) {
        fireGesture(gesture);
    }

    private void fireGesture(Gesture gesture) {
        if (!prefs.master()) {
            return;
        }
        ActionType action = prefs.getAction(gesture);
        if (action == ActionType.NONE) {
            return;
        }
        if (prefs.vibrate()) {
            vibrate();
        }
        runner.run(action, prefs.getApp(gesture));
    }

    private void vibrate() {
        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }

    private static Gesture map(EdgeStripView.Edge edge, EdgeStripView.Kind kind) {
        switch (edge) {
            case LEFT:
                switch (kind) {
                    case SWIPE_UP:
                        return Gesture.LEFT_SWIPE_UP;
                    case SWIPE_DOWN:
                        return Gesture.LEFT_SWIPE_DOWN;
                    case SWIPE_RIGHT:
                        return Gesture.LEFT_SWIPE_IN;
                    case DOUBLE_TAP:
                        return Gesture.LEFT_DOUBLE_TAP;
                    case LONG_PRESS:
                        return Gesture.LEFT_LONG_PRESS;
                    default:
                        return null;
                }
            case RIGHT:
                switch (kind) {
                    case SWIPE_UP:
                        return Gesture.RIGHT_SWIPE_UP;
                    case SWIPE_DOWN:
                        return Gesture.RIGHT_SWIPE_DOWN;
                    case SWIPE_LEFT:
                        return Gesture.RIGHT_SWIPE_IN;
                    case DOUBLE_TAP:
                        return Gesture.RIGHT_DOUBLE_TAP;
                    case LONG_PRESS:
                        return Gesture.RIGHT_LONG_PRESS;
                    default:
                        return null;
                }
            case TOP:
                switch (kind) {
                    case SWIPE_LEFT:
                        return Gesture.TOP_SWIPE_LEFT;
                    case SWIPE_RIGHT:
                        return Gesture.TOP_SWIPE_RIGHT;
                    case DOUBLE_TAP:
                        return Gesture.TOP_DOUBLE_TAP;
                    case LONG_PRESS:
                        return Gesture.TOP_LONG_PRESS;
                    default:
                        return null;
                }
            case BOTTOM:
                switch (kind) {
                    case SWIPE_LEFT:
                        return Gesture.BOTTOM_SWIPE_LEFT;
                    case SWIPE_RIGHT:
                        return Gesture.BOTTOM_SWIPE_RIGHT;
                    case DOUBLE_TAP:
                        return Gesture.BOTTOM_DOUBLE_TAP;
                    case LONG_PRESS:
                        return Gesture.BOTTOM_LONG_PRESS;
                    default:
                        return null;
                }
            default:
                return null;
        }
    }
}
