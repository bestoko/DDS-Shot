package io.github.bestoko.ddsshot;

import android.hardware.display.*;
import android.os.ParcelFileDescriptor;
import android.view.Surface;
import java.io.*;
import java.util.*;
import java.util.regex.*;

// This service is separate from one-shot captures. Never expose arbitrary shell commands.
public final class MirrorService extends IMirror.Stub {
  private final List<VirtualDisplay> outputs = new ArrayList<>();
  private java.lang.Process reader;
  private final CaptureService shots = new CaptureService();

  public MirrorService() {
    shots.warmUp();
  }

  public ParcelFileDescriptor pixels(int width, boolean raw) {
    return shots.pixels(width, raw);
  }

  private volatile boolean legacy;

  public android.graphics.Bitmap snapshot(int width) {
    if (width != 1200 && width != 960) throw new IllegalArgumentException();
    if (legacy || android.os.Build.VERSION.SDK_INT < 34) return null;
    long token = android.os.Binder.clearCallingIdentity();
    try {
      Class<?> sc = Class.forName("android.window.ScreenCapture");
      Object listener = sc.getMethod("createSyncCaptureListener").invoke(null);
      Object wm =
          Class.forName("android.view.WindowManagerGlobal")
              .getMethod("getWindowManagerService")
              .invoke(null);
      Class.forName("android.view.IWindowManager")
          .getMethod(
              "captureDisplay",
              int.class,
              Class.forName("android.window.ScreenCapture$CaptureArgs"),
              Class.forName("android.window.ScreenCapture$ScreenCaptureListener"))
          .invoke(wm, width == 1200 ? 0 : 2, null, listener);
      Object shot =
          Class.forName("android.window.ScreenCapture$SynchronousScreenCaptureListener")
              .getMethod("getBuffer")
              .invoke(listener);
      if (shot == null) return null;
      android.graphics.Bitmap bitmap =
          (android.graphics.Bitmap)
              Class.forName("android.window.ScreenCapture$ScreenshotHardwareBuffer")
                  .getMethod("asBitmap")
                  .invoke(shot);
      if (bitmap != null && (bitmap.getWidth() != width || bitmap.getHeight() != 720)) {
        bitmap.recycle();
        return null;
      }
      return bitmap;
    } catch (Exception | LinkageError e) {
      legacy = true;
      android.util.Log.w("DDSShot", "Using screencap fallback", e);
      return null;
    } finally {
      android.os.Binder.restoreCallingIdentity(token);
    }
  }

  public int uid() {
    return android.os.Process.myUid();
  }

  // Only suppress a stock launch of this app. Never replace another assigned app.
  private Boolean focus;

  private String setting(String op, String table, String key, String... value) throws Exception {
    List<String> cmd = new ArrayList<>(Arrays.asList("/system/bin/settings", op, table, key));
    Collections.addAll(cmd, value);
    Process proc = new ProcessBuilder(cmd).start();
    try (BufferedReader in = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
      String result = in.readLine();
      if (proc.waitFor() != 0) throw new IOException("settings failed");
      return result == null ? "" : result;
    } finally {
      proc.destroy();
    }
  }

  public synchronized void focusMode(boolean enable) {
    if (Boolean.valueOf(enable).equals(focus) || !"RG DDS".equals(android.os.Build.MODEL)) return;
    try {
      String mode = setting("get", "system", "KEY_AI_MODEL");
      boolean ours =
          Arrays.asList("io.github.bestoko.ddsshot", "io.github.bestoko.ddsshot.enhanced")
              .contains(setting("get", "system", "KEY_AI_APP"));
      if (enable && ours && "2".equals(mode)) {
        setting("put", "global", "dds_shot_restore_ai", "2");
        setting("put", "system", "KEY_AI_MODEL", "1");
      } else if (!enable && "2".equals(setting("get", "global", "dds_shot_restore_ai"))) {
        if (ours && "1".equals(mode)) setting("put", "system", "KEY_AI_MODEL", "2");
        setting("delete", "global", "dds_shot_restore_ai");
      }
      focus = enable;
    } catch (Exception e) {
      android.util.Log.w("DDSShot", "AI mapping", e);
    }
  }

  public String foreground() {
    long token = android.os.Binder.clearCallingIdentity();
    try {
      Object atm =
          Class.forName("android.app.ActivityTaskManager").getMethod("getService").invoke(null);
      Object task =
          Class.forName("android.app.IActivityTaskManager")
              .getMethod("getFocusedRootTaskInfo")
              .invoke(atm);
      android.app.TaskInfo t = (android.app.TaskInfo) task;
      return t.topActivity == null ? "" : t.topActivity.getPackageName();
    } catch (Exception e) {
      return "";
    } finally {
      android.os.Binder.restoreCallingIdentity(token);
    }
  }

  public synchronized void stopKeys() {
    focusMode(false);
    if (reader != null) reader.destroy();
    reader = null;
  }

  public synchronized void destroy() {
    focusMode(false);
    if (reader != null) reader.destroy();
    clear();
    System.exit(0);
  }

  private GameAudio source;

  public synchronized ParcelFileDescriptor audio() {
    if (source != null) source.close();
    source = new GameAudio();
    long token = android.os.Binder.clearCallingIdentity();
    try {
      return source.start();
    } catch (Throwable e) {
      android.util.Log.e("DDSShot", "Playback setup", e);
      source.close();
      source = null;
      return null;
    } finally {
      android.os.Binder.restoreCallingIdentity(token);
    }
  }

  public synchronized void clear() {
    if (source != null) {
      source.close();
      source = null;
    }
    for (VirtualDisplay vd : outputs) vd.release();
    outputs.clear();
  }

  public synchronized void mirror(int width, Surface surface) {
    try {
      if ((width != 1200 && width != 960) || outputs.size() >= 2)
        throw new IllegalArgumentException();
      int id = width == 1200 ? 0 : 2;
      VirtualDisplay vd =
          (VirtualDisplay)
              DisplayManager.class
                  .getMethod(
                      "createVirtualDisplay",
                      String.class,
                      int.class,
                      int.class,
                      int.class,
                      Surface.class)
                  .invoke(null, "DDS Shot " + width, width, 720, id, surface);
      if (vd == null) throw new IOException("No display");
      outputs.add(vd);
    } catch (Exception e) {
      android.util.Log.e("DDSShot", "mirror", e);
      throw new IllegalStateException(e.toString());
    } finally {
      if (surface != null) surface.release();
    }
  }

  public synchronized ParcelFileDescriptor keys() {
    try {
      if (reader != null) reader.destroy();
      java.lang.Process scan = new ProcessBuilder("/system/bin/getevent", "-pl").start();
      String path = null;
      try (BufferedReader r = new BufferedReader(new InputStreamReader(scan.getInputStream()))) {
        String candidate = null;
        for (String s; (s = r.readLine()) != null; ) {
          if (s.startsWith("add device")) candidate = s.substring(s.lastIndexOf(' ') + 1);
          if (s.contains("retrogame_joypad")) {
            path = candidate;
            break;
          }
        }
      } finally {
        scan.destroy();
      }
      if (path == null || !path.matches("/dev/input/event[0-9]+"))
        throw new IOException("No gamepad");
      java.lang.Process proc =
          reader = new ProcessBuilder("/system/bin/getevent", "-lt", path).start();
      ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
      new Thread(
              () -> {
                Pattern key = Pattern.compile("\\[\\s*(\\d+)\\.(\\d+)\\].*KEY_F12\\s+(DOWN|UP)");
                try (BufferedReader r =
                        new BufferedReader(new InputStreamReader(proc.getInputStream()));
                    DataOutputStream out =
                        new DataOutputStream(
                            new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]))) {
                  for (String s; (s = r.readLine()) != null; ) {
                    Matcher m = key.matcher(s);
                    if (!m.find()) continue;
                    long t =
                        Long.parseLong(m.group(1)) * 1000
                            + Integer.parseInt((m.group(2) + "000").substring(0, 3));
                    out.writeLong("DOWN".equals(m.group(3)) ? t : -t);
                  }
                } catch (IOException ignored) {
                } finally {
                  proc.destroy();
                }
              },
              "DDS-F12")
          .start();
      return pipe[0];
    } catch (IOException e) {
      throw new IllegalStateException(e.toString());
    }
  }
}
