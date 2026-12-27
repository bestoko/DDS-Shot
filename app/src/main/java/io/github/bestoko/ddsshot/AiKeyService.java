package io.github.bestoko.ddsshot;

import android.app.*;
import android.content.*;
import android.os.*;
import android.util.Log;
import android.widget.Toast;
import java.io.*;
import rikka.shizuku.Shizuku;

public final class AiKeyService extends Service {
  static volatile AiKeyService active;
  static volatile String status = "";
  static volatile long since;
  static volatile long lastKey;
  static volatile boolean held;
  static final String TAG = "DDSShot";
  SharedPreferences prefs;
  final Handler ui = new Handler(Looper.getMainLooper());
  HandlerThread thread;
  Handler work, keys;
  HandlerThread input;
  volatile IMirror mirror;
  Replay replay;
  Shizuku.UserServiceArgs args;
  boolean bound, listening;
  volatile boolean closed;
  volatile int generation;
  long down, next, begin;
  int frame;
  int threshold;
  boolean fired;

  static int seconds(SharedPreferences p) {
    return Math.max(1, Math.min(5, Math.round(p.getInt("threshold", 2000) / 1000f)));
  }

  void refreshLanguage() {
    work.post(
        () -> {
          if (closed) return;
          if (mirror == null) report(tr("等待 Shizuku 授权", "Waiting for Shizuku"));
          else if (locked()) report(tr("锁屏暂停", "Paused while locked"));
          else if (replay != null)
            report(
                replay.audioReady()
                    ? tr("正在回录最近 30 秒 · 游戏声音", "Buffering 30 seconds · Game audio")
                    : tr("正在回录最近 30 秒 · 无声", "Buffering 30 seconds · Silent"));
          else if (listening && !prefs.getBoolean("replay", false))
            report(tr("AI 键已就绪", "AI key ready"));
          else report(tr("启动失败，请检查双屏和 Shizuku", "Check displays and Shizuku"));
        });
  }

  static boolean wanted(SharedPreferences p) {
    return p.getBoolean("ai_key", false) || p.getBoolean("replay", false);
  }

  static void sync(Context c) {
    Intent i = new Intent(c, AiKeyService.class);
    if (wanted(c.getSharedPreferences("prefs", 0))) c.startForegroundService(i);
    else c.stopService(i);
  }

  public static final class Start extends BroadcastReceiver {
    public void onReceive(Context c, Intent i) {
      if (wanted(c.getSharedPreferences("prefs", 0))) sync(c);
    }
  }

  static boolean keyLaunch() {
    return held || SystemClock.uptimeMillis() - lastKey < 1200;
  }

  void toast(String s) {
    Feedback.show(this, s, Toast.LENGTH_SHORT);
  }

  String tr(String zh, String en) {
    return androidx.appcompat.app.AppCompatDelegate.getApplicationLocales().isEmpty()
        ? (getResources().getConfiguration().getLocales().get(0).getLanguage().equals("zh")
            ? zh
            : en)
        : (androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
                .get(0)
                .getLanguage()
                .equals("zh")
            ? zh
            : en);
  }

  void report(String s) {
    if (s.equals(status)) return;
    status = s;
    Log.i(TAG, s);
    PendingIntent settings =
        PendingIntent.getActivity(
            this, 0, new Intent(this, Main.Settings.class), PendingIntent.FLAG_IMMUTABLE);
    Notification n =
        new Notification.Builder(this, "ai-key")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("DDS Shot")
            .setContentText(s)
            .setContentIntent(settings)
            .setOngoing(true)
            .build();
    if (!closed) startForeground(12, n);
  }

  boolean locked() {
    return !getSystemService(PowerManager.class).isInteractive()
        || getSystemService(KeyguardManager.class).isKeyguardLocked();
  }

  final BroadcastReceiver screen =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          work.post(() -> configure());
        }
      };

  public void onCreate() {
    super.onCreate();
    prefs = getSharedPreferences("prefs", 0);
    getSystemService(NotificationManager.class)
        .createNotificationChannel(
            new NotificationChannel("ai-key", "DDS Shot", NotificationManager.IMPORTANCE_LOW));
    thread = new HandlerThread("DDS-render");
    thread.start();
    input = new HandlerThread("DDS-hotkey");
    input.start();
    keys = new Handler(input.getLooper());
    work = new Handler(thread.getLooper());
    IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
    filter.addAction(Intent.ACTION_USER_PRESENT);
    filter.addAction(Intent.ACTION_SCREEN_ON);
    registerReceiver(screen, filter);
    args =
        new Shizuku.UserServiceArgs(new ComponentName(this, MirrorService.class))
            .daemon(false)
            .processNameSuffix("mirror")
            .version(25);
    active = this;
  }

  public int onStartCommand(Intent i, int flags, int id) {
    if (status.isEmpty()) report(tr("正在连接截图服务", "Connecting to capture service"));
    work.post(this::connect);
    return START_STICKY;
  }

  final ServiceConnection connection =
      new ServiceConnection() {
        public void onServiceConnected(ComponentName n, IBinder b) {
          work.post(
              () -> {
                if (closed || !bound) return;
                work.removeCallbacks(bindTimeout);
                mirror = IMirror.Stub.asInterface(b);
                configure();
              });
        }

        public void onServiceDisconnected(ComponentName n) {
          work.post(
              () -> {
                if (bound) retry();
              });
        }
      };
  final Runnable bindTimeout =
      () -> {
        if (mirror == null && bound) retry();
      };
  final Runnable reconnect = () -> connect();

  void connect() {
    work.removeCallbacks(reconnect);
    if (closed) return;
    if (mirror != null) {
      configure();
      return;
    }
    try {
      IMirror root = RootBridge.current();
      if (root != null) {
        mirror = root;
        configure();
        return;
      }
      if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != 0) {
        retry();
        return;
      }
      if (!bound) {
        bound = true;
        Shizuku.bindUserService(args, connection);
        work.postDelayed(bindTimeout, 12000);
      }
    } catch (Exception e) {
      Log.e(TAG, "bind", e);
      retry();
    }
  }

  void retry() {
    if (closed) return;
    work.removeCallbacks(bindTimeout);
    work.removeCallbacks(foregroundCheck);
    stopCapture();
    generation++;
    listening = false;
    if (mirror != null)
      try {
        mirror.stopKeys();
      } catch (Exception ignored) {
      }
    if (bound)
      try {
        Shizuku.unbindUserService(args, connection, true);
      } catch (Exception ignored) {
      }
    mirror = null;
    bound = false;
    report(tr("等待 Shizuku 授权", "Waiting for Shizuku"));
    work.removeCallbacks(reconnect);
    work.postDelayed(reconnect, 5000);
  }

  void stopCapture() {
    since = 0;
    work.removeCallbacks(render);
    keys.post(
        () -> {
          keys.removeCallbacks(longPress);
          down = 0;
          Feedback.release();
          held = false;
        });
    if (replay != null) {
      replay.close();
      replay = null;
    }
  }

  final Runnable foregroundCheck = () -> configure();

  void configure() {
    work.removeCallbacks(foregroundCheck);
    if (closed || mirror == null) return;
    boolean allowed = true;
    if (prefs.getBoolean("replay", false) && prefs.getBoolean("games_only", false) && !locked()) {
      try {
        String top = mirror.foreground();
        allowed =
            !top.isEmpty()
                && java.util.Arrays.asList(
                        prefs.getString("games", "dev.igawa6.edenduo").trim().split("[,，\\s]+"))
                    .contains(top);
      } catch (Exception e) {
        allowed = false;
      }
      work.postDelayed(foregroundCheck, 1500);
    }
    boolean keep =
        allowed
            && replay != null
            && !locked()
            && prefs.getBoolean("replay", false)
            && replay.defer == (replay.frame && prefs.getBoolean("defer", false))
            && replay.direct
                == (replay.mode != 3 && replay.quality == 0 && prefs.getBoolean("direct", false))
            && replay.idle == prefs.getBoolean("idle", true)
            && replay.sound == prefs.getBoolean("game_audio", true)
            && replay.quality == prefs.getInt("vquality", 1)
            && replay.mode == prefs.getInt("video", 0)
            && (replay.mode != 3
                || (replay.frame == prefs.getBoolean("vframe", false)
                    && replay.color == prefs.getInt("vcolor", 0)));
    if (!keep && replay != null) stopCapture();
    if (!prefs.getBoolean("ai_key", false) && listening) {
      generation++;
      listening = false;
      Feedback.release();
      held = false;
      keys.post(
          () -> {
            down = 0;
            keys.removeCallbacks(longPress);
          });
      try {
        mirror.stopKeys();
      } catch (Exception ignored) {
      }
    }
    if (locked()) {
      report(tr("锁屏暂停", "Paused while locked"));
      return;
    }
    try {
      if (!listening && prefs.getBoolean("ai_key", false))
        Log.i(TAG, (bound ? "Shizuku" : "KernelSU") + " UID=" + mirror.uid());

      if (listening) mirror.focusMode(prefs.getBoolean("focus", true));
      if (prefs.getBoolean("ai_key", false) && !listening) {
        ParcelFileDescriptor fd = mirror.keys();
        mirror.focusMode(prefs.getBoolean("focus", true));
        int token = ++generation;
        listening = true;
        new Thread(
                () -> {
                  try (DataInputStream stream =
                      new DataInputStream(new ParcelFileDescriptor.AutoCloseInputStream(fd))) {
                    for (; ; ) {
                      long t = stream.readLong();
                      keys.post(
                          () -> {
                            if (token == generation && !closed) key(t);
                          });
                    }
                  } catch (Exception e) {
                    work.post(
                        () -> {
                          if (token == generation) retry();
                        });
                  }
                },
                "DDS-key")
            .start();
      }
      if (!allowed) {
        report(tr("等待白名单游戏", "Waiting for game"));
        return;
      }
      if (prefs.getBoolean("replay", false)) {
        if (!keep) {
          replay = new Replay(getApplicationContext(), mirror, work, prefs);
          replay.start();
          begin = next = SystemClock.uptimeMillis();
          frame = 0;
          work.post(render);
        }
        report(
            replay.audioReady()
                ? tr("正在回录最近 30 秒 · 游戏声音", "Buffering 30 seconds · Game audio")
                : tr("正在回录最近 30 秒 · 无声", "Buffering 30 seconds · Silent"));
      } else report(tr("AI 键已就绪", "AI key ready"));
    } catch (Exception e) {
      fail(e);
    }
  }

  void fail(Exception e) {
    Log.e(TAG, "setup", e);
    stopCapture();
    report(tr("启动失败，请检查双屏和 Shizuku", "Check displays and Shizuku"));
  }

  final Runnable render =
      new Runnable() {
        public void run() {
          if (replay == null || closed) return;
          try {
            replay.tick();
            long now = SystemClock.uptimeMillis();
            if (since == 0 && replay.ready()) since = now;
            if (since == 0 && now - begin > 5000) throw new IOException("No display");
            next = Math.max(next + (replay.direct ? 50 : (++frame % 3 == 0 ? 34 : 33)), now);
            work.postAtTime(this, next);
          } catch (Exception e) {
            fail(e);
          }
        }
      };
  final Runnable timeout =
      () -> {
        Feedback.release();
        held = false;
        down = 0;
      };
  final Runnable longPress =
      () -> {
        if (held && !fired && down != 0) {
          fired = true;
          dispatch(true);
        }
      };

  void key(long t) {
    if (!prefs.getBoolean("ai_key", false) || locked()) return;
    lastKey = SystemClock.uptimeMillis();
    if (t > 0) {
      keys.removeCallbacks(timeout);
      keys.postDelayed(timeout, 30000);
      Feedback.down();
      held = true;
      down = t;
      fired = false;
      threshold = seconds(prefs) * 1000;
      keys.removeCallbacks(longPress);
      if (prefs.getBoolean("instant", false)
          && prefs.getInt("short", 0) == 0
          && prefs.getInt("long", 1) == 2) {
        fired = true;
        dispatch(false);
      } else keys.postDelayed(longPress, Math.max(0, threshold - (SystemClock.uptimeMillis() - t)));
    } else {
      Feedback.release();
      held = false;
      keys.removeCallbacks(longPress);
      if (down != 0) {
        Log.i(TAG, "F12 " + (-t - down) + " ms");
        if (!fired) dispatch(-t - down >= threshold);
      }
      down = 0;
    }
  }

  void dispatch(boolean longer) {
    if (locked() || !prefs.getBoolean("ai_key", false)) return;
    Feedback.release();
    int action = prefs.getInt(longer ? "long" : "short", longer ? 1 : 0);
    Log.i(TAG, (longer ? "long" : "short") + " action=" + action);
    if (action == 0) Main.take(getApplicationContext(), false, this::toast);
    if (action == 1) save();
  }

  void save() {
    work.post(
        () -> {
          if (replay == null || since == 0) {
            toast(tr("请先开启回录并等待画面就绪", "Enable replay and wait for frames"));
            return;
          }
          if (Replay.exporting.get()) {
            toast(tr("正在保存", "Saving"));
            return;
          }
          toast(tr("正在生成回放…", "Generating replay…"));
          replay.save(
              (ok, hasAudio) ->
                  ui.post(
                      () -> {
                        String result =
                            ok
                                ? (!hasAudio
                                        ? tr("回放已保存（无声）", "Silent replay saved")
                                        : tr("✓ 回放保存成功", "✓ Replay saved"))
                                    + "  ·  Movies/DDSShot"
                                : tr("回放保存失败，请重试", "Could not save replay");
                        Feedback.show(this, result, Toast.LENGTH_LONG);
                        Log.i(TAG, result);
                        if (ok && prefs.getBoolean("replay_chime", true))
                          Main.playSuccess(getApplicationContext());
                      }));
        });
  }

  public IBinder onBind(Intent i) {
    return null;
  }

  public void onDestroy() {
    active = null;
    closed = true;
    status = "";
    unregisterReceiver(screen);
    work.post(
        () -> {
          generation++;
          stopCapture();
          if (mirror != null)
            try {
              mirror.stopKeys();
            } catch (Exception ignored) {
            }
          if (bound)
            try {
              Shizuku.unbindUserService(args, connection, true);
            } catch (Exception ignored) {
            }
          input.quitSafely();
          thread.quitSafely();
        });
    super.onDestroy();
  }
}
