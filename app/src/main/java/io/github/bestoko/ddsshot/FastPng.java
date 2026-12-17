package io.github.bestoko.ddsshot;

import android.graphics.Bitmap;
import java.io.*;
import java.nio.*;
import java.util.zip.*;

/** Stream straight-alpha RGBA PNG. Prefer fast lossless compression for the hotkey path. */
final class FastPng {
  private static void chunk(DataOutputStream out, int type, byte[] bytes, int length)
      throws IOException {
    CRC32 crc = new CRC32();
    for (int i = 24; i >= 0; i -= 8) crc.update(type >>> i);
    crc.update(bytes, 0, length);
    out.writeInt(length);
    out.writeInt(type);
    out.write(bytes, 0, length);
    out.writeInt((int) crc.getValue());
  }

  static void write(Bitmap bitmap, OutputStream stream) throws IOException {
    int w = bitmap.getWidth(), h = bitmap.getHeight();
    DataOutputStream out = new DataOutputStream(stream);
    out.writeLong(0x89504e470d0a1a0aL);
    byte[] header = ByteBuffer.allocate(13).putInt(w).putInt(h).put((byte) 8).put((byte) 6).array();
    chunk(out, 0x49484452, header, 13);
    chunk(out, 0x73524742, new byte[] {0}, 1);
    int[] pixels = new int[w * 32];
    int[] previous = w == 2048 ? new int[w] : null;
    byte[] raw = new byte[(w * 4 + 1) * 32];
    ByteBuffer rows = ByteBuffer.wrap(raw);
    byte[] compressed = new byte[65536];
    Deflater zip = new Deflater(Deflater.BEST_SPEED);
    try {
      for (int y = 0; y < h; y += 32) {
        int count = Math.min(32, h - y);
        bitmap.getPixels(pixels, 0, w, 0, y, w, count);
        rows.clear();
        for (int row = 0; row < count; row++) {
          // The mostly static shell compresses better with the PNG Up predictor.
          rows.put((byte) (previous == null ? 0 : 2));
          for (int x = 0; x < w; x++) {
            int idx = row * w + x, c = pixels[idx];
            if (previous != null) {
              int above = previous[x];
              previous[x] = c;
              int rb = ((c & 0x00ff00ff) | 0x01000100) - (above & 0x00ff00ff);
              int ag = (((c >>> 8) & 0x00ff00ff) | 0x01000100) - ((above >>> 8) & 0x00ff00ff);
              c = (rb & 0x00ff00ff) | ((ag & 0x00ff00ff) << 8);
            }
            pixels[idx] = Integer.rotateLeft(c, 8);
          }
          rows.asIntBuffer().put(pixels, row * w, w);
          rows.position(rows.position() + w * 4);
        }
        zip.setInput(raw, 0, rows.position());
        if (y + count == h) zip.finish();
        while (!zip.needsInput() || (y + count == h && !zip.finished())) {
          int n = zip.deflate(compressed);
          if (n > 0) chunk(out, 0x49444154, compressed, n);
        }
      }
    } finally {
      zip.end();
    }
    chunk(out, 0x49454e44, new byte[0], 0);
  }
}
