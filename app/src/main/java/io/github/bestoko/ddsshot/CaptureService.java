package io.github.bestoko.ddsshot;

import android.os.ParcelFileDescriptor;
import java.io.*;
import java.util.regex.*;

// Only two fixed resolutions are accepted across the privileged Binder boundary.
public final class CaptureService extends ICapture.Stub {
  public void destroy() {
    System.exit(0);
  }

  private final java.util.Map<Integer, String> displays = new java.util.HashMap<>();

  private synchronized String display(int width) throws IOException {
    if (displays.containsKey(width)) return displays.get(width);
    Pattern info = Pattern.compile("uniqueId=\"local:(\\d+)\".*?\\b(\\d+) x (\\d+),");
    Process p = new ProcessBuilder("/system/bin/dumpsys", "display").start();
    try (BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
      String line;
      while ((line = reader.readLine()) != null) {
        if (!line.contains("DisplayDeviceInfo{")) continue;
        Matcher m = info.matcher(line);
        if (!m.find()) continue;
        int w = Integer.parseInt(m.group(2)), h = Integer.parseInt(m.group(3));
        if (Math.min(w, h) == 720) displays.putIfAbsent(Math.max(w, h), m.group(1));
        if (displays.containsKey(960) && displays.containsKey(1200)) break;
      }
    } finally {
      p.destroy();
    }
    if (displays.containsKey(width)) return displays.get(width);
    throw new IOException("Missing display: " + width);
  }

  void warmUp() {
    new Thread(
            () -> {
              try {
                display(1200);
              } catch (IOException ignored) {
              }
            },
            "DDS-displays")
        .start();
  }

  public ParcelFileDescriptor capture(int width) {
    return pixels(width, false);
  }

  public ParcelFileDescriptor pixels(int width, boolean raw) {
    if (width != 960 && width != 1200) throw new IllegalArgumentException();
    try {
      String id = display(width);
      ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
      new Thread(
              () -> {
                try (OutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])) {
                  Process p =
                      (raw
                              ? new ProcessBuilder("/system/bin/screencap", "-d", id)
                              : new ProcessBuilder("/system/bin/screencap", "-p", "-d", id))
                          .start();
                  try (InputStream in = p.getInputStream()) {
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                  } finally {
                    p.destroy();
                  }
                } catch (IOException e) {
                  android.util.Log.e("DDSShot", "Capture failed", e);
                }
              })
          .start();
      return pipe[0];
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }
}
