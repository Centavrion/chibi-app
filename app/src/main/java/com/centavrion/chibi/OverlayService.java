package com.centavrion.chibi;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.ImageDecoder;
import android.graphics.PixelFormat;
import android.graphics.drawable.AnimatedImageDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class OverlayService extends Service {
    private WindowManager wm;
    private final List<View> views = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    static Drawable load(Context c, String name, int targetH) throws IOException {
        return ImageDecoder.decodeDrawable(
                ImageDecoder.createSource(c.getAssets(), name),
                (decoder, info, src) -> {
                    int w = info.getSize().getWidth();
                    int h = info.getSize().getHeight();
                    if (h > targetH) {
                        decoder.setTargetSize(Math.max(1, w * targetH / h), targetH);
                    }
                });
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void startAsForeground() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(
                "chibi", "Chibi", NotificationManager.IMPORTANCE_LOW));
        PendingIntent pi = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "chibi")
                .setSmallIcon(android.R.drawable.star_on)
                .setContentTitle("Chibi працює")
                .setContentText("Натисни, щоб відкрити список")
                .setContentIntent(pi)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startAsForeground();
        if (intent != null) {
            String action = intent.getAction();
            if ("ADD".equals(action)) {
                addChibi(intent.getStringExtra("name"));
            } else if ("CLEAR".equals(action)) {
                clearAll();
            }
        }
        if (views.isEmpty()) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private void addChibi(String name) {
        if (name == null || !Settings.canDrawOverlays(this)) return;
        float dens = getResources().getDisplayMetrics().density;
        int hPx = (int) (150 * dens);
        Drawable d;
        try {
            d = load(this, name, hPx);
        } catch (IOException e) {
            return;
        }
        int iw = Math.max(1, d.getIntrinsicWidth());
        int ih = Math.max(1, d.getIntrinsicHeight());
        int wPx = Math.max(1, hPx * iw / ih);

        final ImageView v = new ImageView(this);
        v.setImageDrawable(d);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (d instanceof AnimatedImageDrawable) {
            AnimatedImageDrawable a = (AnimatedImageDrawable) d;
            a.setRepeatCount(AnimatedImageDrawable.REPEAT_INFINITE);
            a.start();
        }

        final WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                wPx, hPx,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = (int) (50 * dens + views.size() * 40 * dens);
        lp.y = (int) (200 * dens);

        v.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY;
            float touchX, touchY;
            boolean moved;
            final Runnable remove = () -> removeChibi(v);

            @Override
            public boolean onTouch(View view, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = lp.x;
                        startY = lp.y;
                        touchX = e.getRawX();
                        touchY = e.getRawY();
                        moved = false;
                        handler.postDelayed(remove, 900);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - touchX;
                        float dy = e.getRawY() - touchY;
                        if (Math.abs(dx) > 15 || Math.abs(dy) > 15) {
                            moved = true;
                            handler.removeCallbacks(remove);
                        }
                        if (moved) {
                            lp.x = startX + (int) dx;
                            lp.y = startY + (int) dy;
                            wm.updateViewLayout(v, lp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        handler.removeCallbacks(remove);
                        return true;
                }
                return true;
            }
        });

        wm.addView(v, lp);
        views.add(v);
    }

    private void removeChibi(View v) {
        try {
            wm.removeView(v);
        } catch (Exception e) {
            // вже прибрано
        }
        views.remove(v);
        if (views.isEmpty()) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
        }
    }

    private void clearAll() {
        handler.removeCallbacksAndMessages(null);
        for (View v : new ArrayList<>(views)) {
            try {
                wm.removeView(v);
            } catch (Exception e) {
                // вже прибрано
            }
        }
        views.clear();
    }

    @Override
    public void onDestroy() {
        clearAll();
        super.onDestroy();
    }
    }
