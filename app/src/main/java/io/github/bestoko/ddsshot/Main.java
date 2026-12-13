package io.github.bestoko.ddsshot;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;
import rikka.shizuku.Shizuku;

public class Main extends Activity {

  static final ExecutorService workers = Executors.newFixedThreadPool(3);
  static final java.util.concurrent.atomic.AtomicBoolean busy =
      new java.util.concurrent.atomic.AtomicBoolean();
  final Handler handler = new Handler(Looper.getMainLooper());
  boolean started;
  final Shizuku.OnRequestPermissionResultListener permission =
      (id, result) -> {
        if (result == 0) capture();
        else fail(getString(R.string.permission));
      };

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
    Shizuku.addRequestPermissionResultListener(permission);
    check(30);
  }

  void check(int retries) {
    if (isFinishing()) return;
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
    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    finish();
  }

  void capture() {
    if (started) return;
    started = true;
    if (!busy.compareAndSet(false, true)) {
      finish();
      return;
    }
    moveTaskToBack(true);
    SharedPreferences p = getSharedPreferences("prefs", 0);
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
        new Shizuku.UserServiceArgs(new ComponentName(this, CaptureService.class))
            .daemon(false)
            .processNameSuffix("capture")
            .version(3);
    workers.execute(
        () -> {
          String result;
          try {
            Shizuku.bindUserService(args, conn);
            Thread.sleep(550);
            ICapture service = ready.get(10, TimeUnit.SECONDS);
            Future<Bitmap> top = mode == 2 ? null : workers.submit(() -> shot(service, 1200));
            Future<Bitmap> bottom = mode == 1 ? null : workers.submit(() -> shot(service, 960));
            Bitmap a = top == null ? null : top.get(10, TimeUnit.SECONDS);
            Bitmap b = bottom == null ? null : bottom.get(10, TimeUnit.SECONDS);
            String prefix = "DDS_" + System.currentTimeMillis() + "_";
            if (a != null) save(a, prefix + "top");
            if (b != null) save(b, prefix + "bottom");
            if (frame)
              save(
                  compose(this, a, b, color),
                  prefix + getResources().getStringArray(R.array.colors)[color]);
            result = getString(R.string.saved, frame ? 3 : mode == 0 ? 2 : 1);
          } catch (Exception e) {
            android.util.Log.e("DDSShot", "capture", e);
            result = getString(R.string.error);
          }
          try {
            Shizuku.unbindUserService(args, conn, true);
          } catch (RuntimeException e) {
            android.util.Log.w("DDSShot", "Disconnect", e);
          }
          busy.set(false);
          String message = result;
          runOnUiThread(() -> fail(message));
        });
  }

  static Bitmap shot(ICapture service, int width) throws Exception {
    try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(service.capture(width))) {
      BitmapFactory.Options opts = new BitmapFactory.Options();
      opts.inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB);
      Bitmap b = BitmapFactory.decodeStream(in, null, opts);
      if (b == null || b.getWidth() != width || b.getHeight() != 720)
        throw new IOException("Unexpected display " + width);
      return b;
    }
  }

  void save(Bitmap image, String name) throws Exception {
    ContentResolver r = getContentResolver();
    ContentValues v = new ContentValues();
    v.put("_display_name", name + ".png");
    v.put("mime_type", "image/png");
    v.put("relative_path", "Pictures/DDSShot");
    v.put("is_pending", 1);
    android.net.Uri uri = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
    if (uri == null) throw new IOException();
    try {
      try (OutputStream out = r.openOutputStream(uri)) {
        if (!image.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException();
      }
      v.clear();
      v.put("is_pending", 0);
      r.update(uri, v, null, null);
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

  static Bitmap compose(Context ctx, Bitmap a, Bitmap b, int color) throws IOException {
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
    canvas.drawBitmap(a, 424, 235, paint);
    canvas.drawBitmap(b, 544, 1216, paint);
    return out;
  }

  public static class Settings extends Activity {
    SharedPreferences p;
    LinearLayout panel;

    RadioGroup choices(String[] labels, String key) {
      RadioGroup g = new RadioGroup(this);
      g.setOrientation(0);
      for (int i = 0; i < labels.length; i++) {
        RadioButton r = new RadioButton(this);
        r.setId(i + 100 + (key.equals("mode") ? 0 : 10));
        r.setText(labels[i]);
        r.setTextSize(17);
        g.addView(r, new RadioGroup.LayoutParams(0, 100, 1));
        if (i == p.getInt(key, 0)) r.setChecked(true);
      }
      panel.addView(g);
      return g;
    }

    protected void onCreate(Bundle state) {
      super.onCreate(state);
      p = getSharedPreferences("prefs", 0);
      panel = new LinearLayout(this);
      panel.setOrientation(1);
      panel.setPadding(68, 36, 68, 36);
      panel.setBackgroundColor(0xff132234);
      TextView title = new TextView(this);
      title.setText(getString(R.string.title));
      title.setTextColor(0xff6be4ca);
      title.setTextSize(24);
      panel.addView(title);
      RadioGroup modes = choices(getResources().getStringArray(R.array.modes), "mode");
      Switch frame = new Switch(this);
      frame.setText(getString(R.string.frame));
      frame.setTextSize(18);
      frame.setChecked(p.getBoolean("frame", true));
      panel.addView(frame, -1, 90);
      RadioGroup colors = choices(getResources().getStringArray(R.array.colors), "color");
      Runnable refresh =
          () -> {
            frame.setEnabled(modes.getCheckedRadioButtonId() == 100);
            for (int i = 0; i < 3; i++)
              colors.getChildAt(i).setEnabled(frame.isEnabled() && frame.isChecked());
          };
      modes.setOnCheckedChangeListener(
          (g, id) -> {
            p.edit().putInt("mode", id - 100).apply();
            refresh.run();
          });
      frame.setOnCheckedChangeListener(
          (g, on) -> {
            p.edit().putBoolean("frame", on).apply();
            refresh.run();
          });
      colors.setOnCheckedChangeListener((g, id) -> p.edit().putInt("color", id - 110).apply());
      refresh.run();
      TextView note = new TextView(this);
      note.setText(getString(R.string.note));
      note.setTextSize(15);
      note.setPadding(0, 24, 0, 24);
      panel.addView(note);
      Button done = new Button(this);
      done.setText(getString(R.string.done));
      done.setOnClickListener(v -> finish());
      panel.addView(done);
      ScrollView scroll = new ScrollView(this);
      scroll.addView(panel);
      setContentView(scroll);
    }
  }
}
