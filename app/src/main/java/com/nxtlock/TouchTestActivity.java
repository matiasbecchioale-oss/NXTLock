package com.nxtlock;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;

/** Dibuja un círculo por cada dedo apoyado: prueba de multitoque. */
public class TouchTestActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(new TouchView(this));
    }

    private static final class TouchView extends View {
        private static final int[] COLORS = {
                0xFFFF5A5F, 0xFF34C759, 0xFF4DA8F5, 0xFFFFB020, 0xFF7950F2,
                0xFF12B886, 0xFFE64980, 0xFFF76707, 0xFF339AF0, 0xFFBE4BDB};

        private final Paint circle = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] xs = new float[10];
        private final float[] ys = new float[10];
        private final boolean[] down = new boolean[10];
        private int maxSeen;

        TouchView(Context c) {
            super(c);
            setBackgroundColor(0xFF101418);
            label.setColor(Color.WHITE);
            label.setTextSize(48f);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            for (int i = 0; i < down.length; i++) {
                down[i] = false;
            }
            int action = e.getActionMasked();
            boolean lifting = action == MotionEvent.ACTION_UP
                    || action == MotionEvent.ACTION_CANCEL;
            if (!lifting) {
                int n = Math.min(e.getPointerCount(), down.length);
                for (int i = 0; i < n; i++) {
                    if (action == MotionEvent.ACTION_POINTER_UP && i == e.getActionIndex()) {
                        continue;
                    }
                    xs[i] = e.getX(i);
                    ys[i] = e.getY(i);
                    down[i] = true;
                }
            }
            int count = 0;
            for (boolean b : down) {
                if (b) {
                    count++;
                }
            }
            maxSeen = Math.max(maxSeen, count);
            invalidate();
            return true;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int count = 0;
            for (int i = 0; i < down.length; i++) {
                if (down[i]) {
                    count++;
                    circle.setColor(COLORS[i % COLORS.length]);
                    canvas.drawCircle(xs[i], ys[i], 90f, circle);
                }
            }
            canvas.drawText("Dedos: " + count + "   Máximo: " + maxSeen, 40f, 120f, label);
        }
    }
}
