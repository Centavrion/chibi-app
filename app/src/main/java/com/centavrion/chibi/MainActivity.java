package com.centavrion.chibi;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(new ChibiView(this));
    }

    static class Chibi {
        float x, y, vx, vy, r, phase;
        int color;
        long nextTurn;
    }

    static class ChibiView extends View {
        final List<Chibi> chibis = new ArrayList<>();
        final Random rnd = new Random();
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Chibi held;
        float offX, offY;
        boolean ready = false;

        ChibiView(Context c) {
            super(c);
            setBackgroundColor(Color.rgb(30, 30, 46));
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            if (ready) return;
            ready = true;
            int[] colors = {
                Color.rgb(255, 170, 200), Color.rgb(160, 210, 255),
                Color.rgb(190, 240, 170), Color.rgb(255, 220, 140),
                Color.rgb(210, 180, 255)
            };
            float r = Math.min(w, h) / 9f;
            for (int i = 0; i < colors.length; i++) {
                Chibi c = new Chibi();
                c.r = r;
                c.color = colors[i];
                c.x = r + rnd.nextFloat() * (w - 2 * r);
                c.y = r + rnd.nextFloat() * (h - 2 * r);
                c.phase = rnd.nextFloat() * 6f;
                newDirection(c);
                chibis.add(c);
            }
        }

        void newDirection(Chibi c) {
            double a = rnd.nextDouble() * Math.PI * 2;
            float speed = 1.5f + rnd.nextFloat() * 2.5f;
            c.vx = (float) Math.cos(a) * speed;
            c.vy = (float) Math.sin(a) * speed;
            if (rnd.nextInt(4) == 0) { c.vx = 0; c.vy = 0; }
            c.nextTurn = System.currentTimeMillis() + 1000 + rnd.nextInt(2500);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            long now = System.currentTimeMillis();
            int w = getWidth(), h = getHeight();
            for (Chibi c : chibis) {
                if (c != held) {
                    if (now > c.nextTurn) newDirection(c);
                    c.x += c.vx;
                    c.y += c.vy;
                    if (c.x < c.r) { c.x = c.r; c.vx = Math.abs(c.vx); }
                    if (c.x > w - c.r) { c.x = w - c.r; c.vx = -Math.abs(c.vx); }
                    if (c.y < c.r) { c.y = c.r; c.vy = Math.abs(c.vy); }
                    if (c.y > h - c.r) { c.y = h - c.r; c.vy = -Math.abs(c.vy); }
                }
                drawChibi(canvas, c, now, c == held);
            }
            postInvalidateOnAnimation();
        }

        void drawChibi(Canvas cv, Chibi c, long now, boolean lifted) {
            float r = c.r;
            float bounce = (float) Math.sin(now / 150.0 + c.phase) * r * 0.06f;
            float cy = c.y + bounce - (lifted ? r * 0.3f : 0f);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(60, 0, 0, 0));
            cv.drawOval(new RectF(c.x - r * 0.8f, c.y + r * 0.85f,
                    c.x + r * 0.8f, c.y + r * 1.05f), paint);
            paint.setColor(c.color);
            cv.drawCircle(c.x, cy, r, paint);
            float ex = r * 0.38f;
            float ey = cy - r * 0.05f;
            paint.setColor(Color.WHITE);
            cv.drawCircle(c.x - ex, ey, r * 0.22f, paint);
            cv.drawCircle(c.x + ex, ey, r * 0.22f, paint);
            float look = Math.max(-1f, Math.min(1f, c.vx)) * r * 0.06f;
            paint.setColor(Color.rgb(40, 40, 60));
            cv.drawCircle(c.x - ex + look, ey, r * 0.12f, paint);
            cv.drawCircle(c.x + ex + look, ey, r * 0.12f, paint);
            paint.setColor(Color.argb(120, 255, 90, 120));
            cv.drawCircle(c.x - r * 0.62f, cy + r * 0.3f, r * 0.12f, paint);
            cv.drawCircle(c.x + r * 0.62f, cy + r * 0.3f, r * 0.12f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r * 0.06f);
            paint.setColor(Color.rgb(40, 40, 60));
            cv.drawArc(new RectF(c.x - r * 0.15f, cy + r * 0.15f,
                    c.x + r * 0.15f, cy + r * 0.45f), 20, 140, false, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX(), y = e.getY();
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    for (int i = chibis.size() - 1; i >= 0; i--) {
                        Chibi c = chibis.get(i);
                        float dx = x - c.x, dy = y - c.y;
                        if (dx * dx + dy * dy < c.r * c.r * 1.5f) {
                            held = c;
                            offX = c.x - x;
                            offY = c.y - y;
                            chibis.remove(i);
                            chibis.add(c);
                            break;
                        }
                    }
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (held != null) {
                        held.x = x + offX;
                        held.y = y + offY;
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (held != null) {
                        newDirection(held);
                        held = null;
                    }
                    return true;
            }
            return true;
        }
    }
}
