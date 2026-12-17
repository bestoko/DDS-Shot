package io.github.bestoko.ddsshot;

import android.content.Context;
import android.media.*;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import java.io.*;
import java.lang.reflect.Method;

// Shizuku process only. Duplicate eligible playback; do not redirect the speaker or open a mic.
final class GameAudio implements AutoCloseable {
  private Object policy;
  private AudioRecord record;
  private volatile boolean stopping;

  private static Class<?> type(String name) throws Exception {
    return Class.forName("android.media.audiopolicy." + name);
  }

  private static Object build(Object builder) throws Exception {
    return builder.getClass().getMethod("build").invoke(builder);
  }

  private static Object policyCall(String method, Object policy) throws Exception {
    Method m = AudioManager.class.getDeclaredMethod(method, type("AudioPolicy"));
    m.setAccessible(true);
    return m.invoke(null, policy);
  }

  ParcelFileDescriptor start() throws Exception {
    Class<?> activity = Class.forName("android.app.ActivityThread");
    Object thread = activity.getMethod("currentActivityThread").invoke(null);
    if (thread == null) thread = activity.getMethod("systemMain").invoke(null);
    Context ctx = (Context) activity.getMethod("getSystemContext").invoke(thread);
    Class<?> rule = type("AudioMixingRule"), mix = type("AudioMix");
    Object rb = type("AudioMixingRule$Builder").getConstructor().newInstance();
    rb.getClass()
        .getMethod("setTargetMixRole", int.class)
        .invoke(rb, rule.getField("MIX_ROLE_PLAYERS").getInt(null));
    for (int usage :
        new int[] {
          AudioAttributes.USAGE_GAME, AudioAttributes.USAGE_MEDIA, AudioAttributes.USAGE_UNKNOWN
        }) {
      rb.getClass()
          .getMethod("addMixRule", int.class, Object.class)
          .invoke(
              rb,
              rule.getField("RULE_MATCH_ATTRIBUTE_USAGE").getInt(null),
              new AudioAttributes.Builder().setUsage(usage).build());
    }
    AudioFormat format =
        new AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(48000)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build();
    Object mb = type("AudioMix$Builder").getConstructor(rule).newInstance(build(rb));
    mb.getClass().getMethod("setFormat", AudioFormat.class).invoke(mb, format);
    mb.getClass()
        .getMethod("setRouteFlags", int.class)
        .invoke(mb, mix.getField("ROUTE_FLAG_LOOP_BACK_RENDER").getInt(null));
    Object route = build(mb);
    Object pb = type("AudioPolicy$Builder").getConstructor(Context.class).newInstance(ctx);
    pb.getClass().getMethod("addMix", mix).invoke(pb, route);
    Object ap = build(pb);
    if ((int) policyCall("registerAudioPolicyStatic", ap) != 0)
      throw new IOException("Audio route unavailable");
    policy = ap;
    if (android.os.Process.myUid() == 2000 && android.os.Build.VERSION.SDK_INT >= 31) {
      // The Shizuku-hosted process runs as shell, but its application package belongs to the
      // caller.
      Context shell =
          new android.content.ContextWrapper(ctx) {
            @Override
            public String getOpPackageName() {
              return "com.android.shell";
            }

            @Override
            public String getPackageName() {
              return "com.android.shell";
            }

            @Override
            public android.content.AttributionSource getAttributionSource() {
              return new android.content.AttributionSource.Builder(android.os.Process.myUid())
                  .setPackageName(getOpPackageName())
                  .build();
            }
          };
      AudioAttributes.Builder attr = new AudioAttributes.Builder();
      attr.getClass().getMethod("setInternalCapturePreset", int.class).invoke(attr, 8);
      attr.getClass()
          .getMethod("addTag", String.class)
          .invoke(attr, "addr=" + mix.getMethod("getRegistration").invoke(route));
      AudioRecord.Builder builder =
          new AudioRecord.Builder()
              .setContext(shell)
              .setAudioFormat(
                  new AudioFormat.Builder(format)
                      .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
                      .build())
              .setBufferSizeInBytes(32768);
      builder
          .getClass()
          .getMethod("setAudioAttributes", AudioAttributes.class)
          .invoke(builder, attr.build());
      record = builder.build();
    } else
      record =
          (AudioRecord) ap.getClass().getMethod("createAudioRecordSink", mix).invoke(ap, route);
    if (record == null || record.getState() != AudioRecord.STATE_INITIALIZED)
      throw new IOException("Audio sink unavailable");
    record.startRecording();
    if (record.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING)
      throw new IOException("Playback unavailable");
    ParcelFileDescriptor[] pair = ParcelFileDescriptor.createPipe();
    AudioRecord source = record;
    new Thread(
            () -> {
              try (DataOutputStream out =
                  new DataOutputStream(new ParcelFileDescriptor.AutoCloseOutputStream(pair[1]))) {
                byte[] block = new byte[4096];
                while (!stopping) {
                  int n = 0;
                  while (n < block.length) {
                    int read = source.read(block, n, block.length - n);
                    if (read <= 0) throw new IOException("Audio read " + read);
                    n += read;
                  }
                  out.writeLong(System.nanoTime() / 1000 - 21333);
                  out.write(block);
                }
              } catch (Exception e) {
                if (!stopping) Log.w("DDSShot", "Audio pipe", e);
              } finally {
                close();
              }
            },
            "DDS-playback")
        .start();
    return pair[0];
  }

  public synchronized void close() {
    stopping = true;
    if (record != null) {
      try {
        record.stop();
      } catch (Exception ignored) {
      }
      record.release();
      record = null;
    }
    if (policy != null) {
      try {
        policyCall("unregisterAudioPolicyAsyncStatic", policy);
      } catch (Exception e) {
        Log.w("DDSShot", "Audio release", e);
      }
      policy = null;
    }
  }
}
