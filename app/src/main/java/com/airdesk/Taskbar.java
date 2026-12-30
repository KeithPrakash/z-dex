package com.airdesk;

import android.app.ActivityOptions;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.os.*;
import android.view.*;
import android.widget.*;

class Taskbar {
  static View overlay;
  static WindowManager manager;

  static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

  static LinearLayout build(Context c, int display, Runnable exit) {
    LinearLayout bar = new LinearLayout(c);
    bar.setBackgroundColor(Color.rgb(28, 29, 33));
    bar.setGravity(Gravity.CENTER_VERTICAL);
    fill(c, bar, display, exit);
    return bar;
  }

  static void fill(Context c, LinearLayout bar, int display, Runnable exit) {
    bar.removeAllViews();
    bar.addView(button(c, "Exit", v -> exit.run()));
    bar.addView(button(c, "Apps", v -> {
      ActivityOptions o = ActivityOptions.makeBasic();
      o.setLaunchDisplayId(display);
      c.startActivity(new Intent(c, DesktopActivity.class).putExtra("drawer", true)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), o.toBundle());
    }));
    LinearLayout pinned = new LinearLayout(c);
    for (ResolveInfo r : Apps.all(c)) {
      if (!Apps.pins(c, "bar").contains(Apps.id(r))) continue;
      ImageButton b = new ImageButton(c);
      b.setImageDrawable(r.loadIcon(c.getPackageManager()));
      b.setScaleType(ImageView.ScaleType.FIT_CENTER);
      b.setBackgroundColor(Color.TRANSPARENT);
      b.setContentDescription(r.loadLabel(c.getPackageManager()));
      b.setOnClickListener(v -> Apps.open(c, r, display));
      Runnable changed = () -> fill(c, bar, display, exit);
      b.setOnLongClickListener(v -> { Apps.menu(c, v, r, changed); return true; });
      b.setOnContextClickListener(v -> { Apps.menu(c, v, r, changed); return true; });
      pinned.addView(b, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
    }
    bar.addView(pinned, new LinearLayout.LayoutParams(0, -2, 1));
    TextView battery = new TextView(c);
    battery.setTextColor(Color.WHITE);
    battery.setPadding(dp(c, 8), 0, dp(c, 8), 0);
    Handler h = new Handler(Looper.getMainLooper());
    Runnable tick = new Runnable() {
      public void run() {
        battery.setText(c.getSystemService(BatteryManager.class)
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + "%");
        if (battery.isAttachedToWindow()) h.postDelayed(this, 30000);
      }
    };
    tick.run();
    battery.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      public void onViewAttachedToWindow(View v) { h.post(tick); }
      public void onViewDetachedFromWindow(View v) { h.removeCallbacks(tick); }
    });
    bar.addView(battery);
    TextClock clock = new TextClock(c);
    clock.setTextColor(Color.WHITE); clock.setTextSize(16);
    clock.setPadding(dp(c, 8), 0, dp(c, 16), 0);
    bar.addView(clock);
  }

  static Button button(Context c, String text, View.OnClickListener l) {
    Button b = new Button(c);
    b.setText(text); b.setTextColor(Color.WHITE);
    b.setBackgroundColor(Color.TRANSPARENT); b.setOnClickListener(l);
    return b;
  }

  static void show(Context app, Display display, Runnable exit) {
    hide();
    Context c = app.createDisplayContext(display)
        .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null);
    c.setTheme(android.R.style.Theme_Material_NoActionBar);
    manager = c.getSystemService(WindowManager.class);
    WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, dp(c, 56),
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, -3);
    p.gravity = Gravity.BOTTOM;
    overlay = build(c, display.getDisplayId(), () -> { hide(); exit.run(); });
    manager.addView(overlay, p);
  }

  static void hide() {
    if (overlay != null) {
      try { manager.removeView(overlay); } catch (Exception ignored) { }
      overlay = null;
    }
  }
}
