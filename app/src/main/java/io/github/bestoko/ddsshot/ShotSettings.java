package io.github.bestoko.ddsshot;

import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.*;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.tabs.TabLayout;
import rikka.shizuku.Shizuku;

public class ShotSettings extends AppCompatActivity {
  final Updater updater = new Updater(this);

  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request == Updater.PERMISSION) updater.resumeInstall();
  }

  void about(LinearLayout l) {
    LinearLayout row = box(0);
    l.addView(row);
    ImageView logo = new ImageView(this);
    logo.setImageResource(R.drawable.icon);
    row.addView(logo, d(52), d(52));
    LinearLayout app = box(1);
    app.setPadding(d(14), 0, 0, 0);
    weight(row, app);
    app.addView(text("DDS Shot", 21, ink));
    app.addView(text(tr("当前版本 ", "Version ") + updater.version(), 14, hint));
    MaterialButton check = new MaterialButton(this);
    row.addView(check);
    TextView info = text("", 14, hint);
    info.setPadding(0, d(8), 0, d(4));
    l.addView(info);
    check.setText("Enhanced");
    check.setEnabled(false);
    LinearLayout author = card();
    LinearLayout line = box(0);
    author.addView(line);
    ImageView avatar = new ImageView(this);
    avatar.setImageResource(R.drawable.toko_avatar);
    avatar.setOutlineProvider(
        new ViewOutlineProvider() {
          public void getOutline(View v, Outline o) {
            o.setOval(0, 0, v.getWidth(), v.getHeight());
          }
        });
    avatar.setClipToOutline(true);
    line.addView(avatar, d(52), d(52));
    LinearLayout name = box(1);
    name.setPadding(d(14), 0, 0, 0);
    weight(line, name);
    name.addView(text(tr("作者", "Author"), 13, hint));
    name.addView(text("Toko  ·  @bestoko", 17, ink));
    line.setOnClickListener(v -> browse("https://github.com/bestoko"));
    note(author, tr("应用仓库", "Repository"));
    TextView link = text(Updater.REPO, 16, accent);
    link.setPadding(0, 0, 0, d(8));
    link.setOnClickListener(v -> browse(Updater.REPO));
    link.setTextIsSelectable(true);
    author.addView(link);
  }

  void browse(String url) {
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
    } catch (ActivityNotFoundException e) {
      Feedback.show(this, tr("未安装浏览器", "No browser available"), Toast.LENGTH_SHORT);
    }
  }

  SharedPreferences p;
  LinearLayout body;
  TextView status;
  ScrollView scroll;
  int page;
  boolean zh, dark;
  int ink, hint, accent, surface;

  String tr(String a, String b) {
    return zh ? a : b;
  }

  int d(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  LinearLayout box(int orientation) {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(orientation);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  TextView text(String s, int size, int color) {
    TextView v = new TextView(this);
    v.setText(s);
    v.setTextSize(size);
    v.setTextColor(color);
    return v;
  }

  void weight(LinearLayout l, View v) {
    l.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
  }

  LinearLayout card() {
    MaterialCardView c = new MaterialCardView(this);
    c.setRadius(d(18));
    c.setCardBackgroundColor(surface);
    c.setCardElevation(0);
    c.setStrokeWidth(0);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.bottomMargin = d(10);
    body.addView(c, lp);
    LinearLayout l = box(1);
    l.setPadding(d(18), d(8), d(18), d(8));
    c.addView(l);
    return l;
  }

  void note(LinearLayout l, String s) {
    TextView v = text(s, 13, hint);
    v.setPadding(0, d(4), 0, d(6));
    l.addView(v);
  }

  void toggle(LinearLayout l, String label, String key, boolean def, boolean service) {
    MaterialSwitch v = new MaterialSwitch(this);
    v.setText(label);
    v.setTextSize(16);
    v.setTextColor(ink);
    v.setChecked(p.getBoolean(key, def));
    l.addView(v, -1, d(48));
    v.setOnCheckedChangeListener(
        (b, on) -> {
          if ("replay".equals(key) && on && !p.getBoolean("ai_key", false)) {
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(tr("启用 AI 键快捷操作？", "Enable AI key shortcuts?"))
                .setMessage(
                    tr(
                        "短按截图，长按 2 秒保存最近 30 秒。可在全局设置里更改。",
                        "Tap to capture, hold for 2 seconds to save a replay. Customize in"
                            + " Global."))
                .setPositiveButton(
                    tr("启用", "Enable"),
                    (dlg, k) -> {
                      p.edit().putBoolean("ai_key", true).apply();
                      sync();
                    })
                .setNegativeButton(tr("只用屏幕按钮", "On-screen only"), null)
                .show();
          }
          p.edit().putBoolean(key, on).apply();
          if (service) sync();
          refresh();
        });
  }

  void choice(LinearLayout l, String title, String key, int def, String[] labels) {
    LinearLayout row = box(0);
    l.addView(row, -1, d(54));
    TextView label = text(title, 15, ink);
    row.addView(label, d(108), -2);
    MaterialButtonToggleGroup group = new MaterialButtonToggleGroup(this);
    group.setSingleSelection(true);
    group.setSelectionRequired(true);
    weight(row, group);
    for (int i = 0; i < labels.length; i++) {
      MaterialButton b =
          new MaterialButton(
              this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
      b.setId(View.generateViewId());
      b.setText(labels[i]);
      b.setAllCaps(false);
      b.setTextSize(14);
      b.setMinWidth(0);
      b.setMinimumWidth(0);
      b.setPadding(d(2), 0, d(2), 0);
      b.setMaxLines(1);
      b.setStrokeColor(android.content.res.ColorStateList.valueOf(hint));
      boolean checked = p.getInt(key, def) == i;
      b.setBackgroundTintList(
          android.content.res.ColorStateList.valueOf(checked ? accent : surface));
      b.setTextColor(checked ? (dark ? 0xff00382f : Color.WHITE) : ink);
      group.addView(b, new LinearLayout.LayoutParams(0, d(50), 1));
      if (checked) group.check(b.getId());
      int index = i;
      b.setOnClickListener(
          v -> {
            if (index == p.getInt(key, def)) return;
            p.edit().putInt(key, index).apply();
            if (key.startsWith("v") && p.getBoolean("replay", false)) sync();
            refresh();
          });
    }
  }

  void sync() {
    if (AiKeyService.wanted(p)) {
      if (Build.VERSION.SDK_INT >= 33
          && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != 0)
        requestPermissions(new String[] {android.Manifest.permission.POST_NOTIFICATIONS}, 12);
      if (RootBridge.current() == null
          && Shizuku.pingBinder()
          && Shizuku.checkSelfPermission() != 0) {
        Shizuku.requestPermission(1);
        return;
      }
      if (RootBridge.current() == null && !Shizuku.pingBinder())
        Feedback.show(this, getString(R.string.start), Toast.LENGTH_SHORT);
    }
    AiKeyService.sync(this);
  }

  void refresh() {
    body.post(
        () -> {
          int y = scroll.getScrollY();
          render();
          scroll.post(() -> scroll.scrollTo(0, y));
        });
  }

  void render() {
    body.removeAllViews();
    LinearLayout l = card();
    if (page == 3) {
      about(l);
      return;
    }
    if (page == 0) {
      choice(l, tr("保存画面", "Screens"), "mode", 0, getResources().getStringArray(R.array.modes));
      if (p.getInt("mode", 0) == 0) {
        toggle(l, getString(R.string.frame), "frame", true, false);
        if (p.getBoolean("frame", true))
          choice(l, tr("外壳颜色", "Shell"), "color", 0, getResources().getStringArray(R.array.colors));
      }
      LinearLayout a = card();
      toggle(a, getString(R.string.capture_sound), "capture_sound", true, false);
      toggle(
          a,
          tr("按键截图成功提示 · 可能延迟连拍", "Hotkey success toast · may slow bursts"),
          "shot_toast",
          false,
          false);
      note(a, tr("原图以 PNG 保存到 Pictures/DDSShot。", "PNG images are saved in Pictures/DDSShot."));
    } else if (page == 1) {
      toggle(l, tr("即时回录 · 最近 30 秒", "Instant replay · 30 seconds"), "replay", false, true);
      toggle(l, tr("静止画面降低提交频率", "Reduce idle frames"), "idle", true, true);
      toggle(
          l,
          tr("原始画面直通编码 · 单屏或分开", "Direct raw encoding · Single or separate"),
          "direct",
          false,
          true);
      toggle(l, tr("仅回录白名单游戏", "Only buffer selected games"), "games_only", false, true);
      if (p.getBoolean("games_only", false)) {
        Button games = new Button(this);
        games.setText(tr("编辑游戏包名", "Edit game packages"));
        l.addView(games);
        games.setOnClickListener(
            v -> {
              EditText edit = new EditText(this);
              edit.setText(p.getString("games", "dev.igawa6.edenduo"));
              new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                  .setTitle(tr("游戏包名，逗号分隔", "Game packages, comma separated"))
                  .setView(edit)
                  .setPositiveButton(
                      android.R.string.ok,
                      (d, i) -> {
                        p.edit().putString("games", edit.getText().toString()).apply();
                        sync();
                      })
                  .setNegativeButton(android.R.string.cancel, null)
                  .show();
            });
        note(
            l,
            tr(
                "约每 1.5 秒检查前台应用，切换时可能录到其他画面。",
                "Checks every 1.5 s. Transitions may capture other apps."));
      }
      toggle(l, tr("录制游戏和媒体声音", "Record game and media audio"), "game_audio", true, true);
      toggle(l, tr("回放保存成功提示音", "Replay confirmation sound"), "replay_chime", true, false);
      note(
          l,
          tr(
              "回录持续编码，锁屏暂停。内声另需音频编码，提示音只在保存后播放。切换画面、画质或内声会清空缓存。",
              "Replay pauses on lock. Audio adds encoding work. The chime plays on save. Layout,"
                  + " quality or audio changes reset the buffer."));
      LinearLayout quality = card();
      choice(
          quality,
          tr("画质优化", "Quality"),
          "vquality",
          1,
          zh
              ? new String[] {"原始画面", "自适应", "增强"}
              : new String[] {"Original", "Adaptive", "Enhanced"});
      String[] help =
          zh
              ? new String[] {
                "无滤镜或游戏掉帧时选用。跳过滤波，GPU 开销最低，密集网格可能有彩纹。",
                "日常推荐。自动减轻 LCD 横竖彩纹和扫描线干扰，GPU 开销适中。",
                "适合斜纹、点阵或较强的 CRT 扫描线。GPU 开销最高，细小纹理可能变柔。"
              }
              : new String[] {
                "Best for clean sources or dropped frames. Lowest GPU use. Grids may show color"
                    + " bands.",
                "Default for LCD grids and scanlines. Reduces color bands with moderate GPU use.",
                "Targets diagonals, dot masks and strong scanlines. Highest GPU cost. Fine detail"
                    + " may soften."
              };
      note(quality, help[p.getInt("vquality", 1)]);
      LinearLayout a = card();
      choice(
          a,
          tr("保存画面", "Screens"),
          "video",
          0,
          zh
              ? new String[] {"仅上屏", "仅下屏", "双屏分开", "双屏拼接"}
              : new String[] {"Upper", "Lower", "Separate", "Stacked"});
      int layout = p.getInt("video", 0);
      String[] modes =
          zh
              ? new String[] {
                "只录上屏，适合单屏游戏。只需一路编码，负载较低。",
                "只录下屏，适合触控操作。分辨率较小，负载较低。",
                "保留两屏原始尺寸，便于剪辑。两路同时编码，占用更多内存和存储。",
                "上下屏合为一个视频，便于分享。需要 GPU 合成，负载高于单屏。"
              }
              : new String[] {
                "Upper screen for single-screen games. One encoder keeps overhead low.",
                "Lower screen for touch controls. Smaller frames keep overhead low.",
                "Two native-size files for editing. Two encoders use more memory and storage.",
                "One stacked video for sharing. GPU composition adds work compared with one screen."
              };
      note(a, modes[layout]);
      if (layout == 3) {
        toggle(a, tr("带壳拼接", "Add shell"), "vframe", false, true);
        if (p.getBoolean("vframe", false))
          toggle(
              a,
              tr("保存时加壳 · 导出较慢，二次编码", "Frame on export · slower, re-encodes"),
              "defer",
              false,
              true);
        note(
            a,
            p.getBoolean("vframe", false)
                ? tr(
                    "带壳输出 2048 × 2160，编码负载较高。游戏掉帧时可关闭。",
                    "Framed output is 2048 × 2160. Turn it off to reduce encoder load.")
                : tr(
                    "无壳输出 1200 × 1440，减少合成和编码开销。",
                    "Plain 1200 × 1440 video needs less GPU and encoder work."));
        if (p.getBoolean("vframe", false))
          choice(
              a, tr("外壳颜色", "Shell"), "vcolor", 0, getResources().getStringArray(R.array.colors));
      }
      LinearLayout row = box(0);
      a.addView(row);
      weight(row, text("MP4  ·  Movies/DDSShot", 13, hint));
      MaterialButton save = new MaterialButton(this);
      save.setText(tr("保存回放", "Save replay"));
      save.setAllCaps(false);
      save.setEnabled(p.getBoolean("replay", false));
      save.setOnClickListener(
          v -> {
            if (AiKeyService.active != null) AiKeyService.active.save();
            else sync();
          });
      row.addView(save);
    } else {
      toggle(l, tr("AI 键快捷操作", "AI key shortcuts"), "ai_key", false, true);
      toggle(l, tr("防止游戏失焦", "Keep game focused"), "focus", true, true);
      note(
          l,
          tr(
              "仅在 AI 键绑定 DDS Shot 时暂停原厂启动动作，关闭后恢复。",
              "Temporarily suppress the stock DDS Shot launch while shortcuts are active."));
      toggle(
          l,
          tr("极速截图 · 短按截图且长按无操作时生效", "Instant shot · Tap capture + Hold off"),
          "instant",
          false,
          false);
      String[] actions =
          zh ? new String[] {"截图", "保存回放", "无操作"} : new String[] {"Screenshot", "Replay", "Off"};
      choice(l, tr("短按", "Tap"), "short", 0, actions);
      choice(l, tr("长按", "Hold"), "long", 1, actions);
      LinearLayout a = card();
      LinearLayout row = box(0);
      a.addView(row);

      TextView label = text(tr("长按时长", "Hold duration"), 16, ink);
      row.addView(label, d(108), -2);
      NumberPicker wheel = new NumberPicker(this);
      wheel.setMinValue(1);
      wheel.setMaxValue(5);
      wheel.setWrapSelectorWheel(false);
      wheel.setDisplayedValues(
          zh
              ? new String[] {"1 秒", "2 秒", "3 秒", "4 秒", "5 秒"}
              : new String[] {"1 s", "2 s", "3 s", "4 s", "5 s"});
      wheel.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
      wheel.setContentDescription(label.getText());
      wheel.setTextSize(d(17));
      wheel.setTextColor(ink);
      wheel.setValue(AiKeyService.seconds(p));
      wheel.setOnValueChangedListener(
          (w, old, n) -> p.edit().putInt("threshold", n * 1000).apply());
      row.addView(wheel, d(104), d(108));
      weight(row, new Space(this));
      MaterialButton reset =
          new MaterialButton(
              this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
      reset.setText(tr("恢复默认设置", "Restore defaults"));
      reset.setAllCaps(false);
      reset.setTextColor(accent);
      reset.setOnClickListener(v -> confirmReset());
      row.addView(reset);
      note(
          a,
          tr(
              "请保留原厂 AI 键为 F12 或启动 DDS Shot。保存回放需先在「录屏」开启即时回录。",
              "Keep F12 or launch DDS Shot. Enable buffering in Video before saving a replay."));
    }
  }

  void language(String tag) {
    androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
        androidx.core.os.LocaleListCompat.forLanguageTags(tag));
  }

  void confirmReset() {
    new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
        .setTitle(tr("恢复默认设置？", "Restore defaults?"))
        .setMessage(
            tr(
                "将关闭即时回录和 AI 键快捷操作，清空未保存的回放，语言恢复为跟随系统。已保存的截图和录像会保留。",
                "This turns off replay and AI shortcuts, clears unsaved footage and uses the system"
                    + " language. Saved photos and videos are kept."))
        .setNegativeButton(tr("取消", "Cancel"), null)
        .setPositiveButton(
            tr("恢复默认设置", "Restore defaults"),
            (dialog, which) -> {
              p.edit().clear().apply();
              AiKeyService.sync(this);
              language("");
              refresh();
            })
        .show();
  }

  final Shizuku.OnRequestPermissionResultListener permission =
      (id, result) -> {
        if (result == 0) AiKeyService.sync(this);
      };
  final Runnable update =
      new Runnable() {
        public void run() {
          boolean ok =
              RootBridge.current() != null
                  || Shizuku.pingBinder() && Shizuku.checkSelfPermission() == 0;
          long t = AiKeyService.since;
          status.setText(
              (RootBridge.current() != null ? "KSU · " : "")
                  + (!ok
                      ? tr("连接 Shizuku", "Connect Shizuku")
                      : t != 0
                          ? tr("已缓存 ", "Buffer ")
                              + Math.min(30, (SystemClock.uptimeMillis() - t) / 1000)
                              + " / 30 s"
                          : AiKeyService.status.isEmpty()
                              ? tr("Shizuku 已连接", "Shizuku ready")
                              : AiKeyService.status));
          status.postDelayed(this, 500);
        }
      };

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    p = getSharedPreferences("prefs", 0);
    zh = getResources().getConfiguration().getLocales().get(0).getLanguage().equals("zh");
    dark = (getResources().getConfiguration().uiMode & 48) == 32;
    ink = dark ? 0xffe6efed : 0xff162e2b;
    hint = dark ? 0xffacbfbb : 0xff506762;
    accent = dark ? 0xff76deca : 0xff006b5d;
    surface = dark ? 0xff202e30 : Color.WHITE;
    LinearLayout root = box(1);
    root.setBackgroundColor(dark ? 0xff10191b : 0xffeff6f4);
    LinearLayout header = box(0);
    header.setPadding(d(26), 0, d(26), 0);
    root.addView(header, -1, d(58));
    TextView title = text(getString(R.string.settings), 23, ink);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    weight(header, title);
    status = text("", 14, accent);
    status.setGravity(Gravity.CENTER);
    status.setOnClickListener(
        v -> {
          if (RootBridge.current() == null && !Shizuku.pingBinder())
            Feedback.show(this, getString(R.string.start), Toast.LENGTH_SHORT);
          else if (RootBridge.current() == null && Shizuku.checkSelfPermission() != 0)
            Shizuku.requestPermission(1);
          else if (AiKeyService.since == 0) sync();
        });
    status.setMaxWidth(d(275));
    status.setMaxLines(2);
    header.addView(status, -2, d(48));
    MaterialButton lang =
        new MaterialButton(
            this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
    lang.setAllCaps(false);
    lang.setText(tr("English", "中文"));
    lang.setTextSize(14);
    lang.setTextColor(accent);
    lang.setOnClickListener(v -> language(zh ? "en" : "zh-CN"));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, d(50));
    lp.leftMargin = d(16);
    header.addView(lang, lp);
    TabLayout tabs = new TabLayout(this);
    tabs.setBackgroundColor(Color.TRANSPARENT);
    tabs.setTabTextColors(hint, accent);
    tabs.setSelectedTabIndicatorColor(accent);
    for (String s :
        zh
            ? new String[] {"截图", "录屏", "全局设置", "关于"}
            : new String[] {"Screenshot", "Video", "Global", "About"})
      tabs.addTab(tabs.newTab().setText(s));
    root.addView(tabs, -1, d(46));
    scroll = new ScrollView(this);
    body = box(1);
    body.setPadding(d(22), d(12), d(22), d(12));
    scroll.addView(body);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    setContentView(root);
    tabs.addOnTabSelectedListener(
        new TabLayout.OnTabSelectedListener() {
          public void onTabSelected(TabLayout.Tab t) {
            page = t.getPosition();
            render();
            scroll.scrollTo(0, 0);
          }

          public void onTabUnselected(TabLayout.Tab t) {}

          public void onTabReselected(TabLayout.Tab t) {}
        });
    page = b == null ? 0 : b.getInt("page");
    tabs.selectTab(tabs.getTabAt(page));
    render();
    Shizuku.addRequestPermissionResultListener(permission);
    if (AiKeyService.active != null && AiKeyService.wanted(p))
      AiKeyService.active.refreshLanguage();
    if (AiKeyService.wanted(p) && AiKeyService.active == null) sync();
  }

  protected void onSaveInstanceState(Bundle b) {
    super.onSaveInstanceState(b);
    b.putInt("page", page);
  }

  protected void onResume() {
    super.onResume();
    status.post(update);
  }

  protected void onPause() {
    status.removeCallbacks(update);
    super.onPause();
  }

  protected void onDestroy() {
    Shizuku.removeRequestPermissionResultListener(permission);
    updater.close();
    super.onDestroy();
  }
}
