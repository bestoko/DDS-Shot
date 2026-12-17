package io.github.bestoko.ddsshot;

import android.media.*;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import java.io.*;
import java.util.*;

final class AudioBuffer implements AutoCloseable {
  private final ArrayDeque<Replay.Sample> queue = new ArrayDeque<>();
  private final DataInputStream in;
  private MediaFormat format;
  private volatile boolean closed;
  volatile boolean running = true;

  AudioBuffer(ParcelFileDescriptor fd) {
    in =
        new DataInputStream(
            new BufferedInputStream(new ParcelFileDescriptor.AutoCloseInputStream(fd)));
    new Thread(this::encode, "DDS-AAC").start();
  }

  private void encode() {
    MediaCodec codec = null;
    try {
      MediaFormat fmt = MediaFormat.createAudioFormat("audio/mp4a-latm", 48000, 2);
      fmt.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
      fmt.setInteger(MediaFormat.KEY_BIT_RATE, 160000);
      codec = MediaCodec.createEncoderByType("audio/mp4a-latm");
      codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
      codec.start();
      MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
      byte[] pcm = new byte[4096];
      long anchor = 0, index = 0;
      while (!closed) {
        int i = codec.dequeueInputBuffer(10000);
        if (i >= 0) {
          long t = in.readLong();
          in.readFully(pcm);
          long predicted = anchor + index * 1024000000L / 48000;
          if (index == 0 || t - predicted > 120000) {
            anchor = t;
            index = 0;
            predicted = t;
          }
          codec.getInputBuffer(i).put(pcm);
          codec.queueInputBuffer(i, 0, pcm.length, predicted, 0);
          index++;
        }
        for (; ; ) {
          int out = codec.dequeueOutputBuffer(info, 0);
          if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
            synchronized (this) {
              format = codec.getOutputFormat();
            }
            Log.i("DDSShot", "AAC stereo ready");
            continue;
          }
          if (out < 0) break;
          if (info.size > 0 && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
            Replay.Sample sample = new Replay.Sample(info, codec.getOutputBuffer(out));
            synchronized (this) {
              queue.add(sample);
              while (queue.size() > 1550) queue.remove();
            }
          }
          codec.releaseOutputBuffer(out, false);
        }
      }
    } catch (Exception e) {
      if (!closed) Log.e("DDSShot", "AAC", e);
    } finally {
      running = false;
      close();
      if (codec != null) codec.release();
    }
  }

  static class Clip {
    final MediaFormat fmt;
    final List<Replay.Sample> samples = new ArrayList<>();

    Clip(MediaFormat f) {
      fmt = f;
    }
  }

  synchronized Clip slice(long start, long end) {
    if (!running || format == null) return null;
    Clip clip = new Clip(format);
    for (Replay.Sample s : queue) if (s.us >= start && s.us < end) clip.samples.add(s);
    Log.i(
        "DDSShot",
        "video="
            + start
            + ".."
            + end
            + " AAC frames="
            + clip.samples.size()
            + " last="
            + (queue.isEmpty() ? 0 : queue.getLast().us));
    return clip.samples.isEmpty() ? null : clip;
  }

  public void close() {
    closed = true;
    try {
      in.close();
    } catch (IOException ignored) {
    }
  }
}
