package io.github.bestoko.ddsshot;

import static android.opengl.EGL14.*;
import static android.opengl.GLES20.*;

import android.content.*;
import android.graphics.*;
import android.media.*;
import android.net.Uri;
import android.opengl.*;
import android.os.*;
import android.provider.MediaStore;
import android.view.Surface;
import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

// All EGL objects and sample queues belong to the render thread. Exports retain
// immutable compressed packets, never raw frames or references to codec buffers.
final class Replay implements AutoCloseable {
  final Context ctx;
  final IMirror remote;
  final Handler handler;
  final ArrayList<Feed> feeds = new ArrayList<>();
  final ArrayList<Output> outputs = new ArrayList<>();
  static final AtomicBoolean exporting = new AtomicBoolean();
  EGLDisplay display;
  EGLConfig config;
  EGLContext context;
  EGLSurface base;
  int external, flat, shell;
  final float[] identity = new float[16];
  final FloatBuffer quad =
      ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
  final int mode, quality;
  final boolean frame;
  final boolean sound;
  AudioBuffer audio;

  boolean audioReady() {
    return audio != null && audio.running;
  }

  final int color;

  Replay(Context c, IMirror r, Handler h, SharedPreferences p) {
    ctx = c;
    remote = r;
    handler = h;
    mode = p.getInt("video", 0);
    quality = p.getInt("vquality", 1);
    frame = mode == 3 && p.getBoolean("vframe", false);
    sound = p.getBoolean("game_audio", true);
    color = p.getInt("vcolor", 0);
  }

  void start() throws Exception {
    android.opengl.Matrix.setIdentityM(identity, 0);
    quad.put(new float[] {-1, -1, 1, -1, -1, 1, 1, 1}).position(0);
    display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    eglInitialize(display, new int[2], 0, new int[2], 0);
    EGLConfig[] configs = new EGLConfig[1];
    if (!eglChooseConfig(
            display,
            new int[] {
              EGL_RENDERABLE_TYPE,
              4,
              EGL_SURFACE_TYPE,
              5,
              EGL_RED_SIZE,
              8,
              EGL_GREEN_SIZE,
              8,
              EGL_BLUE_SIZE,
              8,
              0x3142,
              1,
              EGL_NONE
            },
            0,
            configs,
            0,
            1,
            new int[1],
            0)
        || configs[0] == null) throw new IOException("EGL config");
    config = configs[0];
    context =
        eglCreateContext(
            display,
            config,
            EGL_NO_CONTEXT,
            new int[] {EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE},
            0);
    base =
        eglCreatePbufferSurface(
            display, config, new int[] {EGL_WIDTH, 1, EGL_HEIGHT, 1, EGL_NONE}, 0);
    current(base);
    external = program(true);
    flat = program(false);
    if (frame) {
      Bitmap blank = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
      Bitmap bitmap = Main.compose(ctx, blank, blank, color);
      shell = texture(GL_TEXTURE_2D);
      GLUtils.texImage2D(GL_TEXTURE_2D, 0, bitmap, 0);
      bitmap.recycle();
      blank.recycle();
    }
    if (mode != 1) feeds.add(new Feed(1200));
    if (mode != 0) feeds.add(new Feed(960));
    if (sound) {
      try {
        ParcelFileDescriptor fd = remote.audio();
        if (fd != null) audio = new AudioBuffer(fd);
      } catch (Exception e) {
        android.util.Log.e("DDSShot", "audio", e);
      }
    }
    if (mode == 3) new Output(frame ? 2048 : 1200, frame ? 2160 : 1440, "dual");
    else for (Feed f : feeds) new Output(f.w, 720, f.w == 1200 ? "top" : "bottom");
  }

  void current(EGLSurface s) {
    if (!eglMakeCurrent(display, s, s, context))
      throw new IllegalStateException("EGL " + eglGetError());
  }

  int shader(int type, String src) {
    int id = glCreateShader(type);
    glShaderSource(id, src);
    glCompileShader(id);
    int[] ok = new int[1];
    glGetShaderiv(id, GL_COMPILE_STATUS, ok, 0);
    if (ok[0] == 0) throw new IllegalStateException(glGetShaderInfoLog(id));
    return id;
  }

  // Compile a separate shader per mode. The raw and shell paths only sample once.
  // For each axis compare the two outer colors against the local oscillation.
  // A monotone step or isolated bright stroke should not be treated as a grid.
  // Choose the dominant correction instead of adding overlapping axis responses.
  static String fragment(boolean oes, int quality) {
    if (!oes || quality == 0) return "void main(){gl_FragColor=texture2D(tex,uv);}";
    boolean strong = quality == 2;
    return "uniform vec2 dx,dy;"
        + "const vec3 Y=vec3(.299,.587,.114);"
        + "vec3 chroma(vec3 c){return c-vec3(dot(c,Y));}"
        + "const float strength="
        + (strong ? "0.86" : "0.38")
        + ";"
        + "vec3 filterAxis(vec3 c,vec2 stepUV){"
        + "vec3 l=texture2D(tex,uv-stepUV).rgb,r=texture2D(tex,uv+stepUV).rgb;"
        + "vec3 a=texture2D(tex,uv-2.*stepUV).rgb,b=texture2D(tex,uv+2.*stepUV).rgb;"
        + "vec3 mid=.5*(l+r),outer=.5*(a+b);"
        + "vec3 delta=c-(outer+c+2.*mid)*.25;"
        + "float wave=length(chroma(c-outer))+length(chroma(l-r))+length(chroma(mid-outer));"
        + "float edge=length(chroma(a-b));"
        + "float k=smoothstep(.008,.042,wave)*(1.-smoothstep(.25,"
        + (strong ? "1.45" : ".90")
        + ",edge/(wave+.001)));"
        + "float y=dot(delta,Y),detail=abs(dot(l-r,Y))+abs(dot(mid-outer,Y));"
        + "float span=abs(dot(a-b,Y));"
        + "float repeatY=smoothstep(.009,.045,detail)*(1.-smoothstep(.24,.85,span/(detail+.001)));"
        + "float keepEdge=1.-smoothstep(.10,.32,abs(y));"
        + "return k*chroma(delta)+vec3(y*repeatY*keepEdge*strength);}"
        + "vec3 stronger(vec3 a,vec3 b){return dot(a,a)>dot(b,b)?a:b;}"
        + "void main(){vec3 c=texture2D(tex,uv).rgb;"
        + "vec3 d=stronger(filterAxis(c,dx),filterAxis(c,dy));"
        + (strong ? "d=stronger(d,stronger(filterAxis(c,dx+dy),filterAxis(c,dx-dy)));" : "")
        + "gl_FragColor=vec4(c-d,1.);}";
  }

  int program(boolean oes) {
    int p = glCreateProgram();
    int v =
        shader(
            GL_VERTEX_SHADER,
            "attribute vec2 a;uniform mat4 m;varying highp vec2 uv;void"
                + " main(){gl_Position=vec4(a,0.,1.);uv=(m*vec4(a.x*.5+.5,"
                + (oes ? "a.y*.5+.5" : ".5-a.y*.5")
                + ",0.,1.)).xy;}");
    int f =
        shader(
            GL_FRAGMENT_SHADER,
            (oes ? "#extension GL_OES_EGL_image_external : require\n" : "")
                + "precision highp float;varying highp vec2 uv;uniform "
                + (oes ? "samplerExternalOES" : "sampler2D")
                + " tex;"
                + fragment(oes, quality));
    glAttachShader(p, v);
    glAttachShader(p, f);
    glBindAttribLocation(p, 0, "a");
    glLinkProgram(p);
    glDeleteShader(v);
    glDeleteShader(f);
    int[] ok = new int[1];
    glGetProgramiv(p, GL_LINK_STATUS, ok, 0);
    if (ok[0] == 0) throw new IllegalStateException(glGetProgramInfoLog(p));
    return p;
  }

  int texture(int target) {
    int[] id = new int[1];
    glGenTextures(1, id, 0);
    glBindTexture(target, id[0]);
    glTexParameteri(target, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(target, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexParameteri(target, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
    glTexParameteri(target, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    return id[0];
  }

  final class Feed {
    int w, id;
    SurfaceTexture st;
    float[] matrix = new float[16];
    boolean dirty, ready;

    Feed(int width) throws Exception {
      w = width;
      id = texture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES);
      st = new SurfaceTexture(id);
      st.setDefaultBufferSize(w, 720);
      st.setOnFrameAvailableListener(s -> dirty = true, handler);
      Surface surface = new Surface(st);
      try {
        remote.mirror(w, surface);
      } catch (Exception e) {
        st.release();
        throw e;
      } finally {
        surface.release();
      }
    }

    void update() {
      if (dirty) {
        dirty = false;
        st.updateTexImage();
        st.getTransformMatrix(matrix);
        ready = true;
      }
    }
  }

  void draw(Feed f, int x, int y, int w, int h) {
    if (f != null && !f.ready) return;
    int p = f == null ? flat : external;
    glViewport(x, y, w, h);
    glUseProgram(p);
    glBindTexture(
        f == null ? GL_TEXTURE_2D : GLES11Ext.GL_TEXTURE_EXTERNAL_OES, f == null ? shell : f.id);
    if (f != null && quality != 0) {
      glUniform2f(glGetUniformLocation(p, "dx"), f.matrix[0] / w, f.matrix[1] / w);
      glUniform2f(glGetUniformLocation(p, "dy"), f.matrix[4] / h, f.matrix[5] / h);
    }
    glUniformMatrix4fv(glGetUniformLocation(p, "m"), 1, false, f == null ? identity : f.matrix, 0);
    glEnableVertexAttribArray(0);
    glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, quad);
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
  }

  static final class Sample {
    final long us;
    final int flags;
    final byte[] bytes;

    Sample(MediaCodec.BufferInfo info, ByteBuffer buf) {
      us = info.presentationTimeUs;
      flags = info.flags;
      bytes = new byte[info.size];
      buf.get(bytes);
    }

    boolean key() {
      return (flags & MediaCodec.BUFFER_FLAG_KEY_FRAME) != 0;
    }
  }

  final class Output {
    MediaCodec codec;
    Surface input;
    EGLSurface target;
    MediaFormat format;
    final String name;
    final int w, h;
    final ArrayDeque<Sample> queue = new ArrayDeque<>();
    final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
    long bytes;

    Output(int width, int height, String suffix) throws Exception {
      w = width;
      h = height;
      name = suffix;
      outputs.add(this);
      MediaFormat fmt = MediaFormat.createVideoFormat("video/avc", w, h);
      fmt.setInteger(
          MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
      fmt.setInteger(MediaFormat.KEY_FRAME_RATE, 30);
      fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
      fmt.setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0);
      fmt.setInteger(MediaFormat.KEY_BIT_RATE, h > 720 ? 14000000 : w == 1200 ? 8000000 : 6000000);
      codec = MediaCodec.createEncoderByType("video/avc");
      codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
      input = codec.createInputSurface();
      codec.start();
      target = eglCreateWindowSurface(display, config, input, new int[] {EGL_NONE}, 0);
      android.util.Log.i("DDSShot", codec.getName() + " " + w + "x" + h);
    }

    void drain() {
      for (; ; ) {
        int i = codec.dequeueOutputBuffer(info, 0);
        if (i == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
          format = codec.getOutputFormat();
          continue;
        }
        if (i < 0) return;
        try {
          if (info.size == 0 || (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) continue;
          Sample s = new Sample(info, codec.getOutputBuffer(i));
          queue.add(s);
          bytes += s.bytes.length;
          while (!queue.isEmpty() && (s.us - queue.getFirst().us > 32000000L || bytes > 64000000))
            bytes -= queue.remove().bytes.length;
        } finally {
          codec.releaseOutputBuffer(i, false);
        }
      }
    }

    Runnable snapshot(String prefix, boolean[] hasAudio) {
      if (queue.isEmpty() || format == null) return null;
      long cutoff = queue.getLast().us - 30000000L;
      Sample first = null;
      for (Sample s : queue)
        if (s.key()) {
          if (first != null && s.us > cutoff) break;
          first = s;
        }
      if (first == null) return null;
      ArrayList<Sample> list = new ArrayList<>();
      for (Sample s : queue) if (s.us >= first.us) list.add(s);
      MediaFormat fmt = format;
      AudioBuffer.Clip clip =
          audio == null ? null : audio.slice(first.us, queue.getLast().us + 33333);
      hasAudio[0] &= clip != null;
      return () -> write(ctx, prefix + name, fmt, list, clip);
    }
  }

  void tick() {
    current(base);
    for (Feed f : feeds) {
      f.update();
      if (!f.ready) return;
    }
    long t = System.nanoTime();
    for (int i = 0; i < outputs.size(); i++) {
      Output o = outputs.get(i);
      o.drain();
      current(o.target);
      glClearColor(.035f, .045f, .065f, 1);
      glClear(GL_COLOR_BUFFER_BIT);
      if (mode != 3) draw(feeds.get(i), 0, 0, o.w, o.h);
      else if (frame) {
        draw(null, 0, 0, o.w, o.h);
        draw(feeds.get(0), 424, 1205, 1200, 720);
        draw(feeds.get(1), 544, 224, 960, 720);
      } else {
        draw(feeds.get(0), 0, 720, 1200, 720);
        draw(feeds.get(1), 120, 0, 960, 720);
      }
      EGLExt.eglPresentationTimeANDROID(display, o.target, t);
      if (!eglSwapBuffers(display, o.target)) throw new IllegalStateException("swap");
    }
  }

  void save(java.util.function.BiConsumer<Boolean, Boolean> done) {
    boolean[] hasAudio = {true};
    String prefix = "DDS_" + System.currentTimeMillis() + "_";
    ArrayList<Runnable> jobs = new ArrayList<>();
    for (Output o : outputs) {
      Runnable job = o.snapshot(prefix, hasAudio);
      if (job == null) {
        done.accept(false, false);
        return;
      }
      jobs.add(job);
    }
    if (!exporting.compareAndSet(false, true)) return;
    new Thread(
            () -> {
              boolean ok = false;
              try {
                for (Runnable r : jobs) r.run();
                ok = true;
              } catch (Exception e) {
                android.util.Log.e("DDSShot", "export", e);
              } finally {
                exporting.set(false);
                done.accept(ok, hasAudio[0]);
              }
            },
            "DDS-export")
        .start();
  }

  static void write(
      Context ctx, String name, MediaFormat fmt, List<Sample> list, AudioBuffer.Clip clip) {
    ContentResolver r = ctx.getContentResolver();
    ContentValues v = new ContentValues();
    v.put("_display_name", name + ".mp4");
    v.put("mime_type", "video/mp4");
    v.put("relative_path", "Movies/DDSShot");
    v.put("is_pending", 1);
    Uri u = Objects.requireNonNull(r.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v));
    try {
      try (ParcelFileDescriptor fd = r.openFileDescriptor(u, "rw")) {
        MediaMuxer m =
            new MediaMuxer(fd.getFileDescriptor(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        try {
          int track = m.addTrack(fmt);
          int audioTrack = clip == null ? -1 : m.addTrack(clip.fmt);
          m.start();
          MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
          int pos = 0;
          for (Sample s : list) {
            while (clip != null
                && pos < clip.samples.size()
                && clip.samples.get(pos).us < s.us + 33333) {
              Sample a = clip.samples.get(pos++);
              info.set(0, a.bytes.length, a.us - list.get(0).us, a.flags);
              m.writeSampleData(audioTrack, ByteBuffer.wrap(a.bytes), info);
            }
            info.set(0, s.bytes.length, s.us - list.get(0).us, s.flags);
            m.writeSampleData(track, ByteBuffer.wrap(s.bytes), info);
          }
          m.stop();
        } finally {
          m.release();
        }
      }
      v.clear();
      v.put("is_pending", 0);
      if (r.update(u, v, null, null) != 1) throw new IOException();
      android.util.Log.i("DDSShot", "saved " + name + " frames=" + list.size());
    } catch (Exception e) {
      r.delete(u, null, null);
      throw new IllegalStateException(e);
    }
  }

  public void close() {
    try {
      remote.clear();
    } catch (Exception ignored) {
    }
    if (audio != null) audio.close();
    for (Feed f : feeds) f.st.release();
    if (display != null) eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    for (Output o : outputs) {
      if (o.target != null) eglDestroySurface(display, o.target);
      if (o.input != null) o.input.release();
      if (o.codec != null) o.codec.release();
    }
    if (base != null) eglDestroySurface(display, base);
    if (context != null) eglDestroyContext(display, context);
    if (display != null) {
      eglReleaseThread();
      eglTerminate(display);
    }
  }
}
