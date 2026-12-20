package com.nxtlock;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;

import java.util.EnumSet;

/**
 * Franja táctil invisible que se coloca sobre un borde de la pantalla. Delega el
 * reconocimiento de gestos en {@link EdgeGestureEngine}.
 */
public class EdgeStripView extends View {

    public enum Edge { LEFT, RIGHT, TOP, BOTTOM }

    public enum Kind { SWIPE_UP, SWIPE_DOWN, SWIPE_LEFT, SWIPE_RIGHT, DOUBLE_TAP, LONG_PRESS }

    public interface Listener {
        void onEdgeGesture(Edge edge, Kind kind);

        void onEdgeDown(Edge edge);

        void onEdgeUp(Edge edge);

        /** Toque sin gesto asignado: la ruta (coordenadas de pantalla) puede reenviarse. */
        void onEdgeUnhandled(Edge edge, float[] xs, float[] ys, int n, long durationMs);
    }

    private final EdgeGestureEngine engine;

    public EdgeStripView(Context ctx, Edge edge, Listener listener, boolean visible,
                         EnumSet<Kind> enabled, boolean passThrough) {
        super(ctx);
        engine = new EdgeGestureEngine(ctx, edge, listener);
        engine.setEnabledKinds(enabled);
        engine.setPassThrough(passThrough);
        setBackgroundColor(visible ? 0x6600BFA5 : 0x00000000);
    }

    /** Anula el gesto en curso (por ejemplo cuando se detectó un gesto combinado). */
    public void cancelCurrent() {
        engine.cancelCurrent();
    }

    public void release() {
        engine.release();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                engine.down(e.getRawX(), e.getRawY(), e.getEventTime());
                return true;
            case MotionEvent.ACTION_MOVE:
                engine.move(e.getRawX(), e.getRawY());
                return true;
            case MotionEvent.ACTION_UP:
                engine.up(e.getRawX(), e.getRawY(), e.getEventTime());
                return true;
            case MotionEvent.ACTION_CANCEL:
                engine.cancel();
                return true;
            default:
                return true;
        }
    }
}
