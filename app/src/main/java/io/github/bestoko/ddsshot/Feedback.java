package io.github.bestoko.ddsshot;

import android.content.Context;
import android.os.*;
import android.widget.Toast;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

// SystemUI can start a queued toast while dismissing the previous one,
// then ignore cancellation of the newly started toast. Never queue two there.
final class Feedback {
  private static final Handler ui = new Handler(Looper.getMainLooper());
  private static final int EXIT_MS = 480;
  private static Toast current;
  private static Runnable queued;
  private static long clearAt;
  private static boolean pressing, grabbing;

  static void show(Context c, String text, int length) {
    Context app = c.getApplicationContext();
    ui.post(
        () -> {
          if (pressing || grabbing) return;
          clear();
          queued =
              () -> {
                queued = null;
                if (pressing || grabbing) return;
                Toast toast = Toast.makeText(app, text, length);
                current = toast;
                toast.addCallback(
                    new Toast.Callback() {
                      @Override
                      public void onToastHidden() {
                        if (current == toast) {
                          current = null;
                          clearAt = SystemClock.uptimeMillis() + EXIT_MS;
                        }
                      }
                    });
                // Rate-limited toasts may never receive a callback.
                ui.postDelayed(
                    () -> {
                      if (current == toast) current = null;
                    },
                    9000);
                toast.show();
              };
          ui.postAtTime(queued, clearAt);
        });
  }

  private static void clear() {
    if (queued != null) {
      ui.removeCallbacks(queued);
      queued = null;
    }
    if (current == null) return;
    current.cancel();
    current = null;
    clearAt = SystemClock.uptimeMillis() + EXIT_MS;
  }

  static void down() {
    ui.post(
        () -> {
          pressing = true;
          clear();
        });
  }

  static void release() {
    ui.post(() -> pressing = false);
  }

  static void beforeShot() throws Exception {
    CompletableFuture<Long> fence = new CompletableFuture<>();
    ui.post(
        () -> {
          grabbing = true;
          clear();
          fence.complete(clearAt);
        });
    long wait = fence.get(2, TimeUnit.SECONDS) - SystemClock.uptimeMillis();
    if (wait > 0) SystemClock.sleep(wait);
  }

  static void afterShot() {
    ui.post(() -> grabbing = false);
  }
}
