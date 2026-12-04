       package com.centavrion.chibi;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildScreen();
    }

    TextView label(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(0xFFFFFFFF);
        return t;
    }

    void send(String action, String name) {
        Intent i = new Intent(this, OverlayService.class);
        i.setAction(action);
        if (name != null) i.putExtra("name", name);
        startForegroundService(i);
    }

    void buildScreen() {
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * d);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(0xFF1E1E2E);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, pad, pad, pad);
        sv.addView(col);
        col.addView(label("Chibi", 28));

        if (!Settings.canDrawOverlays(this)) {
            col.addView(label("Спочатку дозволь показувати персонажів поверх інших програм:", 16));
            Button grant = new Button(this);
            grant.setText("Дозволити");
            grant.setOnClickListener(v -> startActivity(new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()))));
            col.addView(grant);
        }

        String[] files;
        try {
            files = getAssets().list("");
        } catch (java.io.IOException e) {
            files = new String[0];
        }
        int count = 0;
        for (String f : files) {
            String low = f.toLowerCase();
            if (!(low.endsWith(".gif") || low.endsWith(".webp"))) continue;
            count++;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, pad / 2, 0, pad / 2);
            ImageView pic = new ImageView(this);
            pic.setScaleType(ImageView.ScaleType.FIT_CENTER);
            try {
                Drawable dr = OverlayService.load(this, f, 200);
                pic.setImageDrawable(dr);
            } catch (Exception e) {
                // без прев'ю
            }
            row.addView(pic, new LinearLayout.LayoutParams((int) (96 * d), (int) (96 * d)));
            Button b = new Button(this);
            b.setText(f);
            b.setOnClickListener(v -> send("ADD", f));
            row.addView(b);
            col.addView(row);
        }
        if (count == 0) {
            col.addView(label("Персонажів немає. Додай .gif у папку app/src/main/assets", 16));
        }

        Button clear = new Button(this);
        clear.setText("Прибрати всіх");
        clear.setOnClickListener(v -> send("CLEAR", null));
        col.addView(clear);

        setContentView(sv);
    }
}
