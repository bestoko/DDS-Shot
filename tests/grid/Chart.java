package io.github.bestoko.ddstestgrid;

import android.app.Activity;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;

// Fixed neutral and moving regions with independent spatial frequencies.
// Draw at native resolution; no assets, permissions or filesystem access.
public final class Chart extends Activity {
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    getWindow().getDecorView().setSystemUiVisibility(5894);
    setContentView(
        new View(this) {
          final Bitmap base = makeChart();
          final Paint paint = new Paint();

          protected void onDraw(Canvas c) {
            c.drawBitmap(base, 0, 0, paint);
            for (int i = 0; i < 6; i++) {
              int x = i % 3 * 400, y = i / 3 * 360;
              int phase = (int) (android.os.SystemClock.uptimeMillis() / 16 % 280);
              paint.setColor(0xff152438);
              c.drawRect(x + 30, y + 290, x + 370, y + 345, paint);
              paint.setColor(0xfffae4aa);
              c.drawRect(x + 32 + phase, y + 296, x + 85 + phase, y + 340, paint);
            }
            postInvalidateOnAnimation();
          }
        });
  }

  static Bitmap makeChart() {
    int[] pixels = new int[1200 * 720];
    String[] labels = {
      "Clean / edges", "LCD RGB", "Horizontal RGB", "CRT scanlines", "Diagonal mask", "Dot matrix"
    };
    for (int y = 0; y < 720; y++)
      for (int x = 0; x < 1200; x++) {
        int i = x / 400 + 3 * (y / 360), u = x % 400, v = y % 360;
        int r = 105, g = 130, b = 150;
        if (u < 18 || u > 381 || v < 50 || v > 280) {
          r = 18;
          g = 34;
          b = 43;
        } else if (i == 0) {
          if (u >= 210) {
            r = 212;
            g = 193;
            b = 112;
          }
          if (u > 70 && u < 170 && u % 14 == 0) r = g = b = 235;
        } else if (i == 3) {
          int m = v % 2 == 0 ? 38 : -38;
          r += m;
          g += m;
          b += m;
        } else {
          double phase =
              2
                  * Math.PI
                  * (i == 1
                      ? u * 85. / 320
                      : i == 2 ? v * 51. / 192 : i == 4 ? (u + v) * .1875 : u * .375);
          double gain = i == 5 ? 54 * Math.cos(v * Math.PI * .75) : 43;
          r += Math.round(gain * Math.cos(phase));
          g += Math.round(gain * Math.cos(phase + 2 * Math.PI / 3));
          b += Math.round(gain * Math.cos(phase - 2 * Math.PI / 3));
        }
        pixels[y * 1200 + x] = Color.rgb(r, g, b);
      }
    Bitmap pic = Bitmap.createBitmap(1200, 720, Bitmap.Config.ARGB_8888);
    pic.setPixels(pixels, 0, 1200, 0, 0, 1200, 720);
    Canvas canvas = new Canvas(pic);
    Paint p = new Paint(1);
    p.setTextSize(23);
    p.setColor(Color.WHITE);
    for (int i = 0; i < 6; i++) canvas.drawText(labels[i], i % 3 * 400 + 26, i / 3 * 360 + 34, p);
    return pic;
  }
}
