package com.airdesk;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class DesktopActivity extends Activity {
  GridView desk, drawerGrid;
  LinearLayout drawer, bar;
  EditText search;
  List<ResolveInfo> all;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
        new int[]{Color.rgb(24, 40, 72), Color.rgb(52, 120, 246)}));
    FrameLayout middle = new FrameLayout(this);
    desk = grid();
    middle.addView(desk);
    drawer = new LinearLayout(this);
    drawer.setOrientation(LinearLayout.VERTICAL);
    drawer.setBackgroundColor(Color.argb(240, 16, 17, 20));
    search = new EditText(this);
    search.setHint("Search apps"); search.setSingleLine(true);
    search.setTextColor(Color.WHITE); search.setHintTextColor(Color.GRAY);
    search.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
      public void onTextChanged(CharSequence s, int a, int c, int d) { }
      public void afterTextChanged(Editable s) { refresh(); }
    });
    drawerGrid = grid();
    drawer.addView(search);
    drawer.addView(drawerGrid, new LinearLayout.LayoutParams(-1, 0, 1));
    drawer.setVisibility(View.GONE);
    middle.addView(drawer);
    root.addView(middle, new LinearLayout.LayoutParams(-1, 0, 1));
    Runnable exit = () -> { Taskbar.hide(); finishAndRemoveTask(); };
    boolean floating = Settings.canDrawOverlays(this);
    bar = Taskbar.build(this, getDisplay().getDisplayId(), exit);
    if (floating) {
      bar.setVisibility(View.INVISIBLE);
      Taskbar.show(getApplicationContext(), getDisplay(), exit);
    }
    root.addView(bar, new LinearLayout.LayoutParams(-1, Taskbar.dp(this, 56)));
    setContentView(root);
    handle(getIntent());
  }

  @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); handle(i); }

  @Override protected void onResume() { super.onResume(); all = Apps.all(this); refresh(); }

  void handle(Intent i) {
    if (i.getBooleanExtra("drawer", false)) {
      boolean show = drawer.getVisibility() != View.VISIBLE;
      drawer.setVisibility(show ? View.VISIBLE : View.GONE);
      if (show) search.requestFocus();
    }
  }

  @Override public boolean dispatchKeyEvent(KeyEvent e) {
    if (e.getKeyCode() == KeyEvent.KEYCODE_ESCAPE && drawer.getVisibility() == View.VISIBLE) {
      drawer.setVisibility(View.GONE);
      return true;
    }
    return super.dispatchKeyEvent(e);
  }

  GridView grid() {
    GridView g = new GridView(this);
    g.setNumColumns(GridView.AUTO_FIT);
    g.setColumnWidth(Taskbar.dp(this, 110));
    int p = Taskbar.dp(this, 16);
    g.setPadding(p, p, p, p);
    return g;
  }

  void refresh() {
    if (all == null) return;
    Set<String> pinned = Apps.pins(this, "desk");
    String q = search.getText().toString().toLowerCase();
    List<ResolveInfo> onDesk = new ArrayList<>(), found = new ArrayList<>();
    for (ResolveInfo r : all) {
      if (pinned.contains(Apps.id(r))) onDesk.add(r);
      if (r.loadLabel(getPackageManager()).toString().toLowerCase().contains(q)) found.add(r);
    }
    show(desk, onDesk);
    show(drawerGrid, found);
  }

  void changed() {
    refresh();
    Runnable exit = () -> { Taskbar.hide(); finishAndRemoveTask(); };
    Taskbar.fill(this, bar, getDisplay().getDisplayId(), exit);
    if (Settings.canDrawOverlays(this))
      Taskbar.show(getApplicationContext(), getDisplay(), exit);
  }

  void show(GridView g, List<ResolveInfo> list) {
    PackageManager pm = getPackageManager();
    g.setAdapter(new BaseAdapter() {
      public int getCount() { return list.size(); }
      public Object getItem(int i) { return list.get(i); }
      public long getItemId(int i) { return i; }
      public View getView(int i, View old, ViewGroup parent) {
        TextView t = old != null ? (TextView) old : new TextView(DesktopActivity.this);
        ResolveInfo r = list.get(i);
        Drawable icon = r.loadIcon(pm);
        int s = Taskbar.dp(DesktopActivity.this, 48);
        icon.setBounds(0, 0, s, s);
        t.setCompoundDrawables(null, icon, null, null);
        t.setText(r.loadLabel(pm));
        t.setTextColor(Color.WHITE); t.setGravity(Gravity.CENTER);
        t.setMaxLines(2); t.setPadding(0, s / 4, 0, s / 4);
        t.setOnClickListener(v -> {
          drawer.setVisibility(View.GONE);
          Apps.open(DesktopActivity.this, r, getDisplay().getDisplayId());
        });
        t.setOnLongClickListener(v -> {
          Apps.menu(DesktopActivity.this, v, r, () -> changed()); return true; });
        t.setOnContextClickListener(v -> {
          Apps.menu(DesktopActivity.this, v, r, () -> changed()); return true; });
        return t;
      }
    });
  }
}
