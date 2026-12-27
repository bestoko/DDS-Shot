package io.github.bestoko.ddsshot;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;

// The only exported operation accepts a Binder from UID 0. No caller gets a handle back.
public final class RootBridge extends ContentProvider {
  static volatile IMirror remote;

  static IMirror current() {
    IMirror m = remote;
    return m != null && m.asBinder().isBinderAlive() ? m : null;
  }

  @Override
  public Bundle call(String method, String arg, Bundle data) {
    if (Binder.getCallingUid() != 0 || !"attach".equals(method)) throw new SecurityException();
    IBinder b = data.getBinder("mirror");
    try {
      b.linkToDeath(
          () -> {
            if (remote != null && remote.asBinder() == b) {
              remote = null;
              AiKeyService s = AiKeyService.active;
              if (s != null) s.work.post(s::retry);
            }
          },
          0);
    } catch (RemoteException e) {
      return null;
    }
    remote = IMirror.Stub.asInterface(b);
    AiKeyService s = AiKeyService.active;
    if (s != null)
      s.work.post(
          () -> {
            if (s.mirror != remote) {
              s.retry();
              s.connect();
            }
          });
    Bundle result = new Bundle();
    result.putBinder("lifetime", new Binder());
    return result;
  }

  public static void main(String[] args) throws Exception {
    Looper.prepareMainLooper();
    Class<?> type = Class.forName("android.app.ActivityThread");
    Object thread = type.getMethod("systemMain").invoke(null);
    Context ctx = (Context) type.getMethod("getSystemContext").invoke(thread);
    String authority = "io.github.bestoko.ddsshot.enhanced";
    android.content.pm.ProviderInfo provider =
        ctx.getPackageManager().resolveContentProvider(authority, 0);
    if (provider == null
        || !provider.packageName.equals("io.github.bestoko.ddsshot.enhanced")
        || !provider.applicationInfo.sourceDir.equals(System.getenv("CLASSPATH")))
      throw new SecurityException();
    MirrorService service = new MirrorService();
    Bundle data = new Bundle();
    data.putBinder("mirror", service);
    Class<?> amType = Class.forName("android.app.IActivityManager");
    Object am = Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
    IBinder token = new Binder();
    Object holder =
        amType
            .getMethod(
                "getContentProviderExternal", String.class, int.class, IBinder.class, String.class)
            .invoke(am, authority, 0, token, authority);
    if (holder == null) throw new IllegalStateException("provider unavailable");
    Bundle reply;
    try {
      Object target = holder.getClass().getField("provider").get(holder);
      AttributionSource caller = new AttributionSource.Builder(0).setPackageName("android").build();
      reply =
          (Bundle)
              Class.forName("android.content.IContentProvider")
                  .getMethod(
                      "call",
                      AttributionSource.class,
                      String.class,
                      String.class,
                      String.class,
                      Bundle.class)
                  .invoke(target, caller, authority, "attach", null, data);
    } finally {
      amType
          .getMethod("removeContentProviderExternal", String.class, IBinder.class)
          .invoke(am, authority, token);
    }
    IBinder lifetime = reply.getBinder("lifetime");
    lifetime.linkToDeath(service::destroy, 0);
    android.util.Log.i("DDSShot", "KernelSU connected");
    Looper.loop();
    java.lang.ref.Reference.reachabilityFence(lifetime);
  }

  public boolean onCreate() {
    return true;
  }

  public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order) {
    return null;
  }

  public String getType(Uri uri) {
    return null;
  }

  public Uri insert(Uri uri, ContentValues values) {
    throw new UnsupportedOperationException();
  }

  public int delete(Uri uri, String selection, String[] args) {
    throw new UnsupportedOperationException();
  }

  public int update(Uri uri, ContentValues values, String selection, String[] args) {
    throw new UnsupportedOperationException();
  }
}
