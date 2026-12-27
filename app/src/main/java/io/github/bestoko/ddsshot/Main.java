package io.github.bestoko.ddsshot;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;
import rikka.shizuku.Shizuku;

public class Main extends Activity {

  static final ExecutorService workers = Executors.newFixedThreadPool(4);
  static final java.util.concurrent.atomic.AtomicBoolean busy =
      new java.util.concurrent.atomic.AtomicBoolean();
  final Handler handler = new Handler(Looper.getMainLooper());
  boolean started;
  private static final String SOUND = "capture_sound";
  final Shizuku.OnRequestPermissionResultListener permission =
      (id, result) -> {
        if (result == 0) capture();
        else fail(getString(R.string.permission));
      };

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
    Shizuku.addRequestPermissionResultListener(permission);
    if (getSharedPreferences("prefs", 0).getBoolean("ai_key", false)
        && AiKeyService.active != null) {
      moveTaskToBack(true);
      handler.postDelayed(
          () -> {
            if (AiKeyService.keyLaunch()) {
              android.util.Log.i("DDSShot", "Skipped duplicate launcher");
              finish();
            } else check(30);
          },
          100);
    } else check(30);
  }

  void check(int retries) {
    if (isFinishing()) return;
    if (RootBridge.current() != null) {
      capture();
      return;
    }
    if (!Shizuku.pingBinder()) {
      if (retries > 0) handler.postDelayed(() -> check(retries - 1), 100);
      else fail(getString(R.string.start));
    } else if (Shizuku.checkSelfPermission() == 0) capture();
    else Shizuku.requestPermission(1);
  }

  protected void onDestroy() {
    handler.removeCallbacksAndMessages(null);
    Shizuku.removeRequestPermissionResultListener(permission);
    super.onDestroy();
  }

  void fail(String msg) {
    Feedback.show(this, msg, Toast.LENGTH_LONG);
    finish();
  }

  void capture() {
    if (started) return;
    started = true;
    if (!take(getApplicationContext(), true, this::fail)) {
      finish();
      return;
    }
    moveTaskToBack(true);
  }

  static boolean take(Context ctx, boolean launcher, java.util.function.Consumer<String> done) {
    if (!busy.compareAndSet(false, true)) return false;
    SharedPreferences p = ctx.getSharedPreferences("prefs", 0);
    int mode = p.getInt("mode", 0), color = p.getInt("color", 0);
    boolean frame = mode == 0 && p.getBoolean("frame", true);
    CompletableFuture<ICapture> ready = new CompletableFuture<>();
    ServiceConnection conn =
        new ServiceConnection() {
          public void onServiceConnected(ComponentName name, IBinder binder) {
            ready.complete(ICapture.Stub.asInterface(binder));
          }

          public void onServiceDisconnected(ComponentName name) {
            ready.completeExceptionally(new IOException("Service disconnected"));
          }
        };
    Shizuku.UserServiceArgs args =
        new Shizuku.UserServiceArgs(new ComponentName(ctx, CaptureService.class))
            .daemon(false)
            .processNameSuffix("capture")
            .version(4);
    AiKeyService active = AiKeyService.active;
    IMirror mirror = active == null ? RootBridge.current() : active.mirror;
    long start = SystemClock.elapsedRealtime();
    workers.execute(
        () -> {
          boolean success = false;
          boolean bound = false;
          try {
            Source source;
            if (mirror != null && mirror.asBinder().isBinderAlive()) {
              source = mirror::pixels;
            } else {
              Shizuku.bindUserService(args, conn);
              bound = true;
              ICapture service = ready.get(10, TimeUnit.SECONDS);
              source = service::pixels;
            }
            // Only a manually opened launcher needs time to leave the foreground.
            if (launcher)
              SystemClock.sleep(Math.max(0, 160 - (SystemClock.elapsedRealtime() - start)));
            Feedback.beforeShot();
            Future<Bitmap> top =
                mode == 2 ? null : workers.submit(() -> shot(source, mirror, 1200, start));
            Future<Bitmap> bottom =
                mode == 1 ? null : workers.submit(() -> shot(source, mirror, 960, start));
            Bitmap a = top == null ? null : top.get(10, TimeUnit.SECONDS);
            Bitmap b = bottom == null ? null : bottom.get(10, TimeUnit.SECONDS);
            Feedback.afterShot();
            long grabbed = SystemClock.elapsedRealtime();
            String prefix = "DDS_" + System.currentTimeMillis() + "_";
            java.util.List<Callable<Void>> writes = new java.util.ArrayList<>();
            if (a != null)
              writes.add(
                  () -> {
                    save(ctx, a, prefix + "top");
                    return null;
                  });
            if (b != null)
              writes.add(
                  () -> {
                    save(ctx, b, prefix + "bottom");
                    return null;
                  });
            if (frame)
              writes.add(
                  () -> {
                    Bitmap merged = compose(ctx, a, b, color);
                    try {
                      save(
                          ctx,
                          merged,
                          prefix + ctx.getResources().getStringArray(R.array.colors)[color]);
                    } finally {
                      merged.recycle();
                    }
                    return null;
                  });
            for (Future<Void> job : workers.invokeAll(writes)) job.get();
            if (a != null) a.recycle();
            if (b != null) b.recycle();
            success = true;
            android.util.Log.i(
                "DDSShot",
                "shot pixels="
                    + (grabbed - start)
                    + " total="
                    + (SystemClock.elapsedRealtime() - start)
                    + "ms "
                    + prefix);
          } catch (Exception e) {
            Feedback.afterShot();
            android.util.Log.e("DDSShot", "capture", e);
          }
          if (bound)
            try {
              Shizuku.unbindUserService(args, conn, true);
            } catch (RuntimeException e) {
              android.util.Log.w("DDSShot", "Disconnect", e);
            }
          busy.set(false);
          boolean saved = success;
          new Handler(Looper.getMainLooper())
              .post(
                  () -> {
                    // A visible success toast imposes a 480 ms dismissal fence on the next shot.
                    if (!saved || launcher || p.getBoolean("shot_toast", false))
                      done.accept(
                          saved
                              ? ctx.getString(R.string.saved, frame ? 3 : mode == 0 ? 2 : 1)
                              : ctx.getString(R.string.error));
                    if (saved && p.getBoolean(SOUND, true)) playSuccess(ctx);
                  });
        });
    return true;
  }

  static void playSuccess(Context ctx) {
    MediaPlayer player = null;
    try {
      AudioAttributes attrs =
          new AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_NONE)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build();
      // Mix a short cue without requesting audio focus or changing the game volume.
      player = MediaPlayer.create(ctx, R.raw.capture_ok, attrs, 0);
      if (player == null) return;
      player.setOnCompletionListener(MediaPlayer::release);
      player.setOnErrorListener(
          (mp, what, extra) -> {
            mp.release();
            return true;
          });
      player.start();
    } catch (RuntimeException ex) {
      if (player != null) player.release();
      android.util.Log.w("DDSShot", "Unable to play capture sound", ex);
    }
  }

  interface Source {
    ParcelFileDescriptor pixels(int width, boolean raw) throws RemoteException;
  }

  static Bitmap shot(Source service, IMirror mirror, int width, long start) throws Exception {
    if (mirror != null) {
      try {
        Bitmap hw = mirror.snapshot(width);
        if (hw != null)
          try {
            android.util.Log.i(
                "DDSShot",
                "shot " + width + " buffer=" + (SystemClock.elapsedRealtime() - start) + "ms");
            Bitmap pixels = hw.copy(Bitmap.Config.ARGB_8888, false);
            if (pixels != null) {
              if (pixels.getColorSpace() == null || pixels.getColorSpace().isSrgb()) return pixels;
              Bitmap srgb = Bitmap.createBitmap(width, 720, Bitmap.Config.ARGB_8888);
              new Canvas(srgb).drawBitmap(pixels, 0, 0, null);
              pixels.recycle();
              return srgb;
            }
          } finally {
            hw.recycle();
          }
      } catch (RemoteException | RuntimeException e) {
        android.util.Log.w("DDSShot", "Snapshot fallback", e);
      }
    }
    // Android screencap native header: width, height, pixel format, color space.
    // Accept only the known DDS sRGB RGBA layout; use platform PNG for other ROMs.
    try (DataInputStream in =
        new DataInputStream(
            new ParcelFileDescriptor.AutoCloseInputStream(service.pixels(width, true)))) {
      byte[] hdr = new byte[16];
      in.readFully(hdr);
      java.nio.ByteBuffer h = java.nio.ByteBuffer.wrap(hdr).order(java.nio.ByteOrder.LITTLE_ENDIAN);
      if (h.getInt() == width
          && h.getInt() == 720
          && h.getInt() == PixelFormat.RGBA_8888
          && h.getInt() == 2) {
        android.util.Log.i(
            "DDSShot",
            "shot " + width + " first bytes=" + (SystemClock.elapsedRealtime() - start) + "ms");
        byte[] pixels = new byte[width * 720 * 4];
        in.readFully(pixels);
        Bitmap b = Bitmap.createBitmap(width, 720, Bitmap.Config.ARGB_8888);
        b.copyPixelsFromBuffer(java.nio.ByteBuffer.wrap(pixels));
        return b;
      }
    } catch (IOException e) {
      android.util.Log.w("DDSShot", "Raw capture unavailable", e);
    }
    android.util.Log.i("DDSShot", "Using platform PNG");
    try (InputStream in =
        new ParcelFileDescriptor.AutoCloseInputStream(service.pixels(width, false))) {
      BitmapFactory.Options opts = new BitmapFactory.Options();
      opts.inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB);
      Bitmap b = BitmapFactory.decodeStream(in, null, opts);
      if (b == null || b.getWidth() != width || b.getHeight() != 720)
        throw new IOException("Unexpected display " + width);
      return b;
    }
  }

  static void save(Context ctx, Bitmap image, String name) throws Exception {
    ContentResolver r = ctx.getContentResolver();
    ContentValues v = new ContentValues();
    v.put("_display_name", name + ".png");
    v.put("mime_type", "image/png");
    v.put("relative_path", "Pictures/DDSShot");
    v.put("is_pending", 1);
    android.net.Uri uri = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
    if (uri == null) throw new IOException();
    try {
      try (OutputStream out = new BufferedOutputStream(r.openOutputStream(uri), 131072)) {
        FastPng.write(image, out);
      }
      v.clear();
      v.put("is_pending", 0);
      if (r.update(uri, v, null, null) != 1) throw new IOException("Could not publish screenshot");
    } catch (Exception e) {
      r.delete(uri, null, null);
      throw e;
    }
  }

  // Map the original button relief onto the shell without redrawing any symbols.
  static void drawKeys(
      Context ctx,
      Canvas canvas,
      int color,
      String asset,
      int neutral,
      float y,
      float srcX,
      float dstX,
      int count,
      float halfBar)
      throws IOException {
    Bitmap keys;
    try (InputStream in = ctx.getAssets().open(asset)) {
      keys = BitmapFactory.decodeStream(in);
    }
    int base = color == 0 ? 0xeaeaea : color == 1 ? 0x292a30 : 0x465985;
    float r = Color.red(base) / (float) neutral,
        g = Color.green(base) / (float) neutral,
        b = Color.blue(base) / (float) neutral;
    Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    paint.setColorFilter(
        new ColorMatrixColorFilter(
            new float[] {0, r, 0, 0, 0, 0, g, 0, 0, 0, 0, b, 0, 0, 0, 0, 0, 0, 1, 0}));
    BitmapShader texture = new BitmapShader(keys, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
    paint.setShader(texture);
    float cy = count == 1 ? 2027 : 1969;
    float scale = count == 1 ? 1.47f : 1.45f;
    for (int i = 0; i < count; i++) {
      float cx = dstX + i * 96;
      Matrix m = new Matrix();
      m.setScale(scale, scale);
      m.postTranslate(cx - (srcX + i * 68) * scale, cy - y * scale);
      texture.setLocalMatrix(m);
      // Cover the old rim, then feather only the outside of the new bevel.
      Paint backing = new Paint(Paint.ANTI_ALIAS_FLAG);
      backing.setColor(base);
      for (int d = 0; d < 6; d++) {
        float radius = 46 - d;
        backing.setAlpha(40 + d * 43);
        canvas.drawRoundRect(
            cx - halfBar - radius,
            cy - radius,
            cx + halfBar + radius,
            cy + radius,
            radius,
            radius,
            backing);
      }
      for (int d = 0; d <= 6; d++) {
        float radius = (count == 1 ? 44 : 42) - d;
        paint.setAlpha(d == 6 ? 255 : 25 + d * 18);
        canvas.drawRoundRect(
            cx - halfBar - radius,
            cy - radius,
            cx + halfBar + radius,
            cy + radius,
            radius,
            radius,
            paint);
      }
    }
  }

  // Only cache the empty shell. Never retain a game frame in the template.
  private static java.lang.ref.SoftReference<Bitmap> template =
      new java.lang.ref.SoftReference<>(null);
  private static int templateColor = -1;

  private static synchronized Bitmap copyShell(Context ctx, int color) throws IOException {
    Bitmap blank = template.get();
    if (blank == null || templateColor != color) {
      blank = renderShell(ctx, color);
      template = new java.lang.ref.SoftReference<>(blank);
      templateColor = color;
    }
    return blank.copy(Bitmap.Config.ARGB_8888, true);
  }

  static Bitmap compose(Context ctx, Bitmap a, Bitmap b, int color) throws IOException {
    Bitmap out = copyShell(ctx, color);
    Canvas canvas = new Canvas(out);
    canvas.drawBitmap(a, 424, 235, null);
    canvas.drawBitmap(b, 544, 1216, null);
    return out;
  }

  private static Bitmap renderShell(Context ctx, int color) throws IOException {
    Bitmap shell;
    try (InputStream in = ctx.getAssets().open("frame.png")) {
      shell = BitmapFactory.decodeStream(in);
    }
    if (color != 0) {
      int[] pixels = new int[shell.getWidth() * shell.getHeight()];
      shell.getPixels(pixels, 0, 1254, 0, 0, 1254, 1254);
      for (int i = 0; i < pixels.length; i++) {
        int x = i % 1254, y = i / 1254;
        if (x >= 898 && x <= 1047 && y >= 706 && y <= 856) {
          int dx = Math.abs(x - 973), dy = Math.abs(y - 781);
          if (Math.min(dx * dx + (dy - 46) * (dy - 46), dy * dy + (dx - 46) * (dx - 46)) < 625)
            continue;
        }
        int c = pixels[i], l = Color.green(c);
        float f = l / 234f;
        int shine = Math.max(0, l - 236) * 4;
        int base = color == 1 ? 0x292a30 : 0x465985;
        pixels[i] =
            Color.argb(
                Color.alpha(c),
                Math.min(255, (int) (Color.red(base) * f) + shine),
                Math.min(255, (int) (Color.green(base) * f) + shine),
                Math.min(255, (int) (Color.blue(base) * f) + shine));
      }
      shell = Bitmap.createBitmap(pixels, 1254, 1254, Bitmap.Config.ARGB_8888);
    }
    Bitmap out = Bitmap.createBitmap(2048, 2160, Bitmap.Config.ARGB_8888);
    Canvas canvas = new Canvas(out);
    Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    canvas.drawBitmap(shell, new Rect(111, 96, 1103, 1142), new Rect(0, 0, 2048, 2160), paint);
    // The supplied 96 x 82 detail has its key at (46.5,45). Mask out the blue surround.
    try (InputStream in = ctx.getAssets().open("key.png")) {
      Bitmap key = BitmapFactory.decodeStream(in);
      BitmapShader face = new BitmapShader(key, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
      Matrix placement = new Matrix();
      placement.setScale(1.52f, 1.52f);
      placement.postTranslate(1683 - 46.5f * 1.52f, 1216 - 45 * 1.52f);
      face.setLocalMatrix(placement);
      Paint button = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
      button.setShader(face);
      canvas.drawCircle(1683, 1216, 41, button);
    }
    drawKeys(ctx, canvas, color, "left.png", 60, 44, 50, 268, 2, 0);
    drawKeys(ctx, canvas, color, "center.png", 54, 38, 76, 1024, 1, 42);
    drawKeys(ctx, canvas, color, "right.png", 48, 41, 34, 1685, 2, 0);

    return out;
  }

  public static class Settings extends ShotSettings {}
}
