package com.airdesk;

import android.app.*;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Display;
import android.widget.*;

public class MainActivity extends Activity {
  TextView out;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL); l.setPadding(40, 160, 40, 40);
    Button cast = new Button(this); cast.setText("1. Connect wireless display");
    Button allow = new Button(this); allow.setText("2. Allow taskbar over apps");
    Button open = new Button(this); open.setText("3. Open desktop");
    out = new TextView(this); out.setTextSize(16); out.setTextIsSelectable(true);
    l.addView(cast); l.addView(allow); l.addView(open); l.addView(out);
    setContentView(l);
    cast.setOnClickListener(v -> {
      try { startActivity(new Intent(Settings.ACTION_CAST_SETTINGS)); }
      catch (Exception e) { out.setText("Open Cast from your phone's Settings. " + e); }
    });
    allow.setOnClickListener(v -> startActivity(new Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        android.net.Uri.parse("package:" + getPackageName()))));
    open.setOnClickListener(v -> start());
  }

  void start() {
    for (Display d : getSystemService(DisplayManager.class).getDisplays()) {
      if (d.getDisplayId() == Display.DEFAULT_DISPLAY) continue;
      try {
        ActivityOptions o = ActivityOptions.makeBasic();
        o.setLaunchDisplayId(d.getDisplayId());
        startActivity(new Intent(this, DesktopActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), o.toBundle());
        out.setText("Sent to " + d.getName());
      } catch (Exception e) { out.setText("Blocked on " + d.getName() + ": " + e); }
      return;
    }
    out.setText("No external display found. Connect one first.");
  }
}
