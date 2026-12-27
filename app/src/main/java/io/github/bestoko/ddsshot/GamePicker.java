package io.github.bestoko.ddsshot;

import android.app.Dialog;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.Drawable;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class GamePicker {
  private final ShotSettings host;
  private final ArrayList<Entry> entries = new ArrayList<>();
  private final Set<String> chosen = new HashSet<>();
  private final Set<String> changes;
  private final String legacy;
  private final Dialog dialog;
  private final LinearLayout rows;
  private final TextView counter;
  private final EditText search;

  static boolean allowed(SharedPreferences p, String id) {
    return EmulatorPackages.allowed(
        id, p.getStringSet("game_overrides", null), p.getString("games", null));
  }

  static final class Entry {
    String name, id;
    Drawable icon;
    boolean recommended;

    Entry(ResolveInfo info, PackageManager pm) {
      id = info.activityInfo.packageName;
      name = info.loadLabel(pm).toString();
      recommended = EmulatorPackages.recommended(id);
      // Small launcher-density icons avoid loading full game artwork.
      icon = info.loadIcon(pm);
    }
  }

  GamePicker(ShotSettings h) {
    host = h;
    legacy = h.p.getString("games", null);
    changes = new HashSet<>(h.p.getStringSet("game_overrides", Collections.emptySet()));
    dialog = new Dialog(h, android.R.style.Theme_Material_Light_NoActionBar);
    dialog.setTitle(h.tr("回录白名单", "Replay apps"));
    LinearLayout pane = h.box(1);
    pane.setBackgroundColor(h.surface);
    pane.setPadding(h.d(14), 0, h.d(14), 0);
    LinearLayout header = h.box(0);
    pane.addView(header, -1, h.d(54));
    counter = h.text(h.tr("正在读取应用…", "Loading apps…"), 17, h.ink);
    h.weight(header, counter);
    Button reset = action(header, h.tr("恢复推荐", "Reset"));
    Button cancel = action(header, h.tr("取消", "Cancel"));
    Button save = action(header, h.tr("保存", "Save"));
    save.setEnabled(false);
    reset.setEnabled(false);
    cancel.setOnClickListener(v -> dialog.dismiss());
    search = new EditText(h);
    search.setSingleLine(true);
    search.setTextColor(h.ink);
    search.setHintTextColor(h.hint);
    search.setTextSize(15);
    search.setHint(h.tr("搜索应用名称或包名", "Search apps or packages"));
    pane.addView(search, -1, h.d(46));
    ScrollView scroll = new ScrollView(h);
    rows = h.box(1);
    scroll.addView(rows);
    pane.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    dialog.setContentView(pane);
    dialog
        .getWindow()
        .setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    dialog.show();
    new Thread(
            () -> {
              PackageManager pm = h.getPackageManager();
              Set<String> seen = new HashSet<>();
              for (ResolveInfo info :
                  pm.queryIntentActivities(
                      new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
                String id = info.activityInfo.packageName;
                if (!seen.add(id)
                    || id.equals(h.getPackageName())
                    || id.equals("io.github.bestoko.ddsshot")) continue;
                try {
                  entries.add(new Entry(info, pm));
                } catch (RuntimeException ignored) {
                }
              }
              h.runOnUiThread(
                  () -> {
                    if (h.isDestroyed() || !dialog.isShowing()) return;
                    for (Entry e : entries) if (allowed(h.p, e.id)) chosen.add(e.id);
                    entries.sort(
                        Comparator.comparingInt(
                                (Entry e) -> chosen.contains(e.id) ? 0 : e.recommended ? 1 : 2)
                            .thenComparing(e -> e.name, String.CASE_INSENSITIVE_ORDER)
                            .thenComparing(e -> e.id));
                    save.setEnabled(!entries.isEmpty());
                    reset.setEnabled(!entries.isEmpty());
                    save.setOnClickListener(
                        v -> {
                          SharedPreferences.Editor editor = h.p.edit();
                          if (legacy != null && !useDefaults) {
                            Set<String> ids =
                                new TreeSet<>(Arrays.asList(legacy.trim().split("[,，\\s]+")));
                            for (Entry e : entries) ids.remove(e.id);
                            ids.addAll(chosen);
                            editor.putString("games", TextUtils.join(",", ids));
                          } else {
                            for (Entry e : entries) {
                              if (e.recommended != chosen.contains(e.id)) changes.add(e.id);
                              else changes.remove(e.id);
                            }
                            editor.remove("games").putStringSet("game_overrides", changes);
                          }
                          editor.apply();
                          dialog.dismiss();
                          h.sync();
                          h.refresh();
                        });
                    reset.setOnClickListener(
                        v -> {
                          changes.clear();
                          chosen.clear();
                          for (Entry e : entries) if (e.recommended) chosen.add(e.id);
                          useDefaults = true;
                          search.setText("");
                          render();
                        });
                    search.addTextChangedListener(
                        new TextWatcher() {
                          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

                          public void afterTextChanged(Editable s) {}

                          public void onTextChanged(CharSequence s, int a, int b, int c) {
                            render();
                          }
                        });
                    render();
                  });
            },
            "DDS-apps")
        .start();
  }

  boolean useDefaults;

  Button action(LinearLayout row, String name) {
    Button b = new Button(host);
    b.setAllCaps(false);
    b.setText(name);
    b.setTextColor(host.accent);
    b.setBackgroundColor(0);
    row.addView(b);
    return b;
  }

  void count() {
    counter.setText(host.tr("已选 ", "Selected ") + chosen.size() + " / " + entries.size());
  }

  void render() {
    count();
    rows.removeAllViews();
    String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
    for (Entry e : entries) {
      if (!(e.name + " " + e.id).toLowerCase(Locale.ROOT).contains(q)) continue;
      LinearLayout row = host.box(0);
      ImageView icon = new ImageView(host);
      icon.setImageDrawable(e.icon);
      row.addView(icon, host.d(36), host.d(36));
      LinearLayout labels = host.box(1);
      labels.setPadding(host.d(12), 0, host.d(6), 0);
      TextView title = host.text(e.name, 16, host.ink);
      title.setSingleLine();
      title.setEllipsize(TextUtils.TruncateAt.END);
      labels.addView(title);
      TextView pkg = host.text(e.id, 12, host.hint);
      pkg.setSingleLine();
      pkg.setEllipsize(TextUtils.TruncateAt.MIDDLE);
      labels.addView(pkg);
      host.weight(row, labels);
      if (e.recommended) row.addView(host.text(host.tr("推荐", "Suggested"), 13, host.accent));
      CheckBox check = new CheckBox(host);
      check.setChecked(chosen.contains(e.id));
      check.setButtonTintList(android.content.res.ColorStateList.valueOf(host.accent));
      check.setContentDescription(e.name + " " + e.id);
      check.setOnCheckedChangeListener(
          (b, on) -> {
            if (on) chosen.add(e.id);
            else chosen.remove(e.id);
            count();
          });
      row.addView(check);
      row.setOnClickListener(v -> check.toggle());
      rows.addView(row, -1, host.d(60));
    }
    if (rows.getChildCount() == 0)
      rows.addView(host.text(host.tr("无匹配应用", "No matching apps"), 15, host.hint));
  }
}
