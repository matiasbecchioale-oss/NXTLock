package com.nxtlock;

import android.os.Handler;
import android.os.Looper;
import android.view.ViewConfiguration;

import java.util.EnumSet;

/**
 * Reconoce los gestos de un borde (deslizar, doble toque, pulsación larga) a partir de eventos
 * de toque en coordenadas de pantalla. Lo usan tanto las franjas táctiles como el modo
 * «sin franjas» (lectura directa del panel táctil con Shizuku).
 *
 * <p>Si un toque no corresponde a ningún gesto asignado, se avisa con
 * {@link EdgeStripView.Listener#onEdgeUnhandled} para poder reenviárselo a la app de detrás.
 */
public final class EdgeGestureEngine {

    private static final int CAP = 96;

    private final EdgeStripView.Edge edge;
    private final EdgeStripView.Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final float slop;
    private final float swipeMin;
    private final float tapSlop;
    private final long doubleTapMs;
    private final long longPressMs;

    private EnumSet<EdgeStripView.Kind> enabled = EnumSet.allOf(EdgeStripView.Kind.class);
    private boolean passThrough = true;

    private boolean tracking;
    private boolean consumed;
    private float downX;
    private float downY;
    private long downTime;
    private float lastTapX;
    private float lastTapY;
    private long lastTapUp;

    private final float[] xs = new float[CAP];
    private final float[] ys = new float[CAP];
    private int count;

    private float pendX;
    private float pendY;
    private boolean pendingTap;

    private final Runnable longPress = new Runnable() {
        @Override
        public void run() {
            if (tracking && !consumed) {
                consumed = true;
                listener.onEdgeGesture(edge, EdgeStripView.Kind.LONG_PRESS);
            }
        }
    };

    private final Runnable flushTap = new Runnable() {
        @Override
        public void run() {
            if (pendingTap) {
                pendingTap = false;
                lastTapUp = 0;
                emitUnhandled(new float[] {pendX}, new float[] {pendY}, 1, 40);
            }
        }
    };

    public EdgeGestureEngine(android.content.Context ctx, EdgeStripView.Edge edge,
                             EdgeStripView.Listener listener) {
        this.edge = edge;
        this.listener = listener;
        ViewConfiguration vc = ViewConfiguration.get(ctx);
        float density = ctx.getResources().getDisplayMetrics().density;
        slop = vc.getScaledTouchSlop();
        swipeMin = 40f * density;
        tapSlop = 48f * density;
        doubleTapMs = ViewConfiguration.getDoubleTapTimeout();
        longPressMs = ViewConfiguration.getLongPressTimeout();
    }

    public void setEnabledKinds(EnumSet<EdgeStripView.Kind> kinds) {
        enabled = kinds;
    }

    public void setPassThrough(boolean on) {
        passThrough = on;
    }

    public void cancelCurrent() {
        consumed = true;
        handler.removeCallbacks(longPress);
    }

    public void release() {
        handler.removeCallbacksAndMessages(null);
        tracking = false;
        pendingTap = false;
    }

    public void down(float x, float y, long time) {
        // Un segundo toque cerca del primero cancela el reenvío pendiente del primero.
        tracking = true;
        consumed = false;
        downX = x;
        downY = y;
        downTime = time;
        count = 0;
        add(x, y);
        listener.onEdgeDown(edge);
        if (enabled.contains(EdgeStripView.Kind.LONG_PRESS)) {
            handler.postDelayed(longPress, longPressMs);
        }
    }

    public void move(float x, float y) {
        if (!tracking) {
            return;
        }
        add(x, y);
        if (!consumed && (Math.abs(x - downX) > slop || Math.abs(y - downY) > slop)) {
            handler.removeCallbacks(longPress);
        }
    }

    public void up(float x, float y, long time) {
        handler.removeCallbacks(longPress);
        if (!tracking) {
            return;
        }
        add(x, y);
        tracking = false;
        if (!consumed) {
            finish(x, y, time);
        }
        listener.onEdgeUp(edge);
    }

    public void cancel() {
        handler.removeCallbacks(longPress);
        tracking = false;
        listener.onEdgeUp(edge);
    }

    private void add(float x, float y) {
        if (count < CAP) {
            xs[count] = x;
            ys[count] = y;
            count++;
        } else {
            xs[CAP - 1] = x;
            ys[CAP - 1] = y;
        }
    }

    private void finish(float x, float y, long time) {
        float dx = x - downX;
        float dy = y - downY;
        float adx = Math.abs(dx);
        float ady = Math.abs(dy);
        long dur = Math.max(1, time - downTime);

        if (Math.max(adx, ady) >= swipeMin) {
            lastTapUp = 0;
            EdgeStripView.Kind kind;
            if (adx > ady) {
                kind = dx > 0 ? EdgeStripView.Kind.SWIPE_RIGHT : EdgeStripView.Kind.SWIPE_LEFT;
            } else {
                kind = dy > 0 ? EdgeStripView.Kind.SWIPE_DOWN : EdgeStripView.Kind.SWIPE_UP;
            }
            if (enabled.contains(kind)) {
                listener.onEdgeGesture(edge, kind);
            } else {
                emitUnhandled(copy(xs), copy(ys), count, dur);
            }
            return;
        }

        if (adx <= slop * 2 && ady <= slop * 2 && dur < longPressMs) {
            boolean dbl = enabled.contains(EdgeStripView.Kind.DOUBLE_TAP);
            if (!dbl) {
                emitUnhandled(new float[] {downX}, new float[] {downY}, 1, 40);
                return;
            }
            boolean isDouble = lastTapUp > 0 && time - lastTapUp <= doubleTapMs
                    && Math.abs(downX - lastTapX) <= tapSlop
                    && Math.abs(downY - lastTapY) <= tapSlop;
            if (isDouble) {
                lastTapUp = 0;
                pendingTap = false;
                handler.removeCallbacks(flushTap);
                listener.onEdgeGesture(edge, EdgeStripView.Kind.DOUBLE_TAP);
            } else {
                lastTapUp = time;
                lastTapX = downX;
                lastTapY = downY;
                pendX = downX;
                pendY = downY;
                pendingTap = true;
                handler.removeCallbacks(flushTap);
                handler.postDelayed(flushTap, doubleTapMs + 40);
            }
            return;
        }

        // Movimiento corto o pulsación larga sin gesto asignado.
        emitUnhandled(copy(xs), copy(ys), count, dur);
    }

    private float[] copy(float[] a) {
        float[] c = new float[count];
        System.arraycopy(a, 0, c, 0, count);
        return c;
    }

    private void emitUnhandled(float[] px, float[] py, int n, long durationMs) {
        if (passThrough && n > 0) {
            listener.onEdgeUnhandled(edge, px, py, n, durationMs);
        }
    }
}
