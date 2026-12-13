package io.github.bestoko.ddsshot;

import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.Toast;
import rikka.shizuku.Shizuku;

/** Handle only the system short-press event. No Activity steals the game's focus. */
public final class AiKeyService extends Service {
  private static final String ACTION = "com.anbernic.ai";
  private static final String CHANNEL = "ai-key";

  public static final class Start extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
      if (ctx.getSharedPreferences("prefs", 0).getBoolean("ai_key", false))
        ctx.startForegroundService(new Intent(ctx, AiKeyService.class));
    }
  }

  private final BroadcastReceiver key = new BroadcastReceiver() {
    @Override public void onReceive(Context ctx, Intent intent) {
      if (!ACTION.equals(intent.getAction()) || !intent.getBooleanExtra("isShortPress", false)) return;
      if (((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked()) return;
      if (!Shizuku.pingBinder()) {
        toast(getString(R.string.start));
      } else if (Shizuku.checkSelfPermission() != 0) {
        toast(getString(R.string.permission));
      } else {
        Main.take(getApplicationContext(), false, AiKeyService.this::toast);
      }
    }
  };

  private void toast(String msg) {
    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
  }

  @Override public void onCreate() {
    super.onCreate();
    NotificationManager nm = getSystemService(NotificationManager.class);
    nm.createNotificationChannel(new NotificationChannel(
        CHANNEL, getString(R.string.ai_key), NotificationManager.IMPORTANCE_LOW));
    PendingIntent settings = PendingIntent.getActivity(this, 0, new Intent(this, Main.Settings.class),
        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    startForeground(12, new Notification.Builder(this, CHANNEL)
        .setSmallIcon(android.R.drawable.ic_menu_camera)
        .setContentTitle(getString(R.string.app_name))
        .setContentText(getString(R.string.ai_key))
        .setContentIntent(settings).setOngoing(true).build());
    // The firmware broadcast is not protected. Require a system-only sender permission.
    registerReceiver(key, new IntentFilter(ACTION), "android.permission.MANAGE_ACTIVITY_TASKS",
        null, Build.VERSION.SDK_INT >= 33 ? Context.RECEIVER_EXPORTED : 0);
  }

  @Override public int onStartCommand(Intent intent, int flags, int id) {
    if (!getSharedPreferences("prefs", 0).getBoolean("ai_key", false)) {
      stopSelf();
      return START_NOT_STICKY;
    }
    return START_STICKY;
  }

  @Override public IBinder onBind(Intent intent) { return null; }

  @Override public void onDestroy() {
    unregisterReceiver(key);
    super.onDestroy();
  }
}
