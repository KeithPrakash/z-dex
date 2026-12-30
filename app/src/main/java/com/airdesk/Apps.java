package com.airdesk;

import android.app.ActivityOptions;
import android.content.*;
import android.content.pm.*;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Shared app list, pins, launching and menu. */
class Apps {
  static int opened;

  static List<ResolveInfo> all(Context c) {
    PackageManager pm = c.getPackageManager();
    List<ResolveInfo> a = pm.queryIntentActivities(
        new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
    a.sort(Comparator.comparing(r -> r.loadLabel(pm).toString().toLowerCase()));
    return a;
  }

  static String id(ResolveInfo r) {
    return new ComponentName(r.activityInfo.packageName, r.activityInfo.name).flattenToString();
  }

  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("pins", 0); }

  static Set<String> pins(Context c, String where) {
    return new HashSet<>(prefs(c).getStringSet(where, new HashSet<>()));
  }

  static void toggle(Context c, String where, String id) {
    Set<String> s = pins(c, where);
    if (!s.remove(id)) s.add(id);
    prefs(c).edit().putStringSet(where, s).apply();
  }

  static void open(Context c, ResolveInfo r, int display) {
    Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        .setClassName(r.activityInfo.packageName, r.activityInfo.name)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
    ActivityOptions o = ActivityOptions.makeBasic();
    o.setLaunchDisplayId(display);
    Display d = c.getSystemService(DisplayManager.class).getDisplay(display);
    if (d == null) return;
    android.util.DisplayMetrics m = new android.util.DisplayMetrics();
    d.getRealMetrics(m);
    int step = (opened++ % 5) * Math.round(32 * m.density);
    o.setLaunchBounds(new Rect(m.widthPixels / 8 + step, m.heightPixels / 10 + step,
        m.widthPixels * 5 / 8 + step, m.heightPixels * 7 / 10 + step));
    try { c.startActivity(i, o.toBundle()); }
    catch (Exception e) { Toast.makeText(c, "Blocked: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
  }

  static void menu(Context c, View anchor, ResolveInfo r, Runnable changed) {
    String id = id(r), pkg = r.activityInfo.packageName;
    PopupMenu p = new PopupMenu(c, anchor);
    Menu m = p.getMenu();
    m.add(0, 1, 0, "Open");
    m.add(0, 2, 0, pins(c, "bar").contains(id) ? "Unpin from taskbar" : "Pin to taskbar");
    m.add(0, 3, 0, pins(c, "desk").contains(id) ? "Remove from desktop" : "Add to desktop");
    m.add(0, 4, 0, "App info");
    m.add(0, 5, 0, "Uninstall");
    p.setOnMenuItemClickListener(it -> {
      int display = anchor.getDisplay().getDisplayId();
      if (it.getItemId() == 1) open(c, r, display);
      else if (it.getItemId() == 2) toggle(c, "bar", id);
      else if (it.getItemId() == 3) toggle(c, "desk", id);
      else {
        Intent i = new Intent(it.getItemId() == 4
            ? android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            : Intent.ACTION_DELETE, Uri.parse("package:" + pkg))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        ActivityOptions o = ActivityOptions.makeBasic();
        o.setLaunchDisplayId(display);
        try { c.startActivity(i, o.toBundle()); }
        catch (Exception e) { Toast.makeText(c, e.getMessage(), Toast.LENGTH_LONG).show(); }
      }
      changed.run();
      return true;
    });
    p.show();
  }
}
