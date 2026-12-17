package io.github.bestoko.ddsshot;

import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import androidx.core.content.FileProvider;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Updater {
  static final String REPO = "https://github.com/bestoko/DDS-Shot";
  static final int PERMISSION = 827;
  private final ShotSettings a;
  private final Handler main = new Handler(Looper.getMainLooper());
  private Button button;
  private TextView status;
  private String message;
  private File pending;
  private volatile int generation;
  private boolean busy;

  Updater(ShotSettings a) {
    this.a = a;
  }

  private String t(String zh, String en) {
    return a.tr(zh, en);
  }

  private PackageInfo current() {
    try {
      return a.getPackageManager()
          .getPackageInfo(a.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
    } catch (PackageManager.NameNotFoundException e) {
      throw new IllegalStateException(e);
    }
  }

  String version() {
    return current().versionName;
  }

  void bind(Button b, TextView s) {
    button = b;
    status = s;
    b.setOnClickListener(v -> run(null));
    paint();
  }

  private void paint() {
    button.setEnabled(!busy);
    button.setText(t("检查更新", "Check for updates"));
    status.setText(
        message == null
            ? t("手动检查 GitHub 最新正式版。", "Check GitHub for the latest stable release.")
            : message);
  }

  void close() {
    generation++;
    main.removeCallbacksAndMessages(null);
  }

  private void finish(int id, String msg, Runnable action) {
    if (id != generation || a.isFinishing() || a.isDestroyed()) return;
    generation++;
    main.removeCallbacksAndMessages(null);
    busy = false;
    message = msg;
    paint();
    if (action != null && a.page == 3) action.run();
  }

  private void run(JSONObject asset) {
    if (busy) return;
    int id = ++generation;
    boolean check = asset == null;
    busy = true;
    message =
        check
            ? t("正在检查更新…", "Checking for updates…")
            : t("正在下载并校验安装包…", "Downloading and verifying APK…");
    paint();
    String timeout =
        check
            ? t("检查超时，请重试", "Update check timed out. Try again.")
            : t("下载超时，请重试", "Download timed out. Try again.");
    main.postDelayed(() -> finish(id, timeout, null), check ? 15000 : 180000);
    new Thread(
            () -> {
              String error;
              try {
                if (check) check(id);
                else download(id, asset);
                return;
              } catch (SocketTimeoutException e) {
                error = timeout;
              } catch (UnknownHostException e) {
                error = t("无法连接 GitHub，请检查网络", "Cannot reach GitHub. Check your connection.");
              } catch (Problem e) {
                error = e.getMessage();
              } catch (JSONException | IllegalArgumentException e) {
                error = t("无法解析 GitHub 发布信息", "Invalid GitHub release data");
              } catch (Exception e) {
                error =
                    t("请求失败，请重试 · ", "Request failed. Try again · ") + e.getClass().getSimpleName();
              }
              String msg = error;
              main.post(() -> finish(id, msg, null));
            },
            "DDS-update")
        .start();
  }

  private static class Problem extends IOException {
    Problem(String s) {
      super(s);
    }
  }

  private void fetch(int id, String url, OutputStream out, long limit, boolean api)
      throws Exception {
    for (int i = 0; i < 6; i++) {
      URL u = new URL(url);
      String host = u.getHost();
      if (!"https".equals(u.getProtocol())
          || !(host.equals("api.github.com")
              || host.equals("github.com")
              || host.endsWith(".githubusercontent.com")))
        throw new Problem(t("下载地址不可信", "Untrusted URL"));
      HttpsURLConnection c = (HttpsURLConnection) u.openConnection();
      try {
        c.setConnectTimeout(8000);
        c.setReadTimeout(10000);
        c.setUseCaches(false);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("User-Agent", "DDS-Shot/" + version());
        if (api) c.setRequestProperty("Accept", "application/vnd.github+json");
        int code = c.getResponseCode();
        if (code >= 300 && code < 400 && c.getHeaderField("Location") != null) {
          url = new URL(u, c.getHeaderField("Location")).toString();
          continue;
        }
        if (api && code == 404) throw new Problem(t("未找到正式版 Release", "No stable release found"));
        if (code == 403 || code == 429)
          throw new Problem(
              t("GitHub 限制访问，请稍后重试", "GitHub access limited. Try again later.")
                  + " (HTTP "
                  + code
                  + ")");
        if (code != 200) throw new Problem("GitHub HTTP " + code);
        try (InputStream in = c.getInputStream()) {
          byte[] buffer = new byte[32768];
          int n;
          while ((n = in.read(buffer)) != -1) {
            if (id != generation) throw new InterruptedIOException();
            if ((limit -= n) < 0) throw new Problem(t("响应超出预期大小", "Unexpected response size"));
            out.write(buffer, 0, n);
          }
        }
        return;
      } finally {
        c.disconnect();
      }
    }
    throw new Problem(t("重定向次数过多", "Too many redirects"));
  }

  static int compare(String x, String y) {
    String[] left = parts(x), right = parts(y);
    for (int i = 0; i < Math.max(left.length, right.length); i++) {
      int c =
          Integer.compare(
              i < left.length ? Integer.parseInt(left[i]) : 0,
              i < right.length ? Integer.parseInt(right[i]) : 0);
      if (c != 0) return c;
    }
    return 0;
  }

  private static String[] parts(String v) {
    if (v == null || !v.matches("[vV]?\\d{1,9}(\\.\\d{1,9}){0,3}"))
      throw new IllegalArgumentException();
    return v.replaceFirst("^[vV]", "").split("\\.");
  }

  private void check(int id) throws Exception {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    fetch(
        id, "https://api.github.com/repos/bestoko/DDS-Shot/releases/latest", bytes, 2097152, true);
    JSONObject release = new JSONObject(bytes.toString("UTF-8"));
    String tag = release.getString("tag_name");
    if (compare(tag, version()) <= 0) {
      main.post(
          () -> finish(id, t("无需更新 · GitHub 最新版 ", "Up to date · Latest on GitHub ") + tag, null));
      return;
    }
    JSONArray files = release.getJSONArray("assets");
    for (int i = 0; i < files.length(); i++) {
      JSONObject file = files.getJSONObject(i);
      String name = file.getString("name").toLowerCase(Locale.ROOT);
      if (!name.endsWith(".apk") || name.contains("debug") || name.contains("test")) continue;
      long size = file.getLong("size");
      if (size <= 0
          || size > 134217728
          || !file.getString("browser_download_url").startsWith(REPO + "/releases/download/"))
        continue;
      file.put("tag", tag);
      String title = t("发现新版本 ", "Update available ") + tag;
      String notes = release.optString("body", "").trim();
      String prompt =
          String.format(
                  Locale.US, "DDS Shot %s → %s  ·  %.1f MB\n\n", version(), tag, size / 1048576.0)
              + (notes.length() > 600 ? notes.substring(0, 600) + "…" : notes);
      main.post(
          () ->
              finish(
                  id,
                  title,
                  () ->
                      new MaterialAlertDialogBuilder(a)
                          .setTitle(title)
                          .setMessage(prompt.trim())
                          .setNegativeButton(t("取消", "Cancel"), null)
                          .setPositiveButton(
                              t("下载并安装", "Download and install"), (d, w) -> run(file))
                          .show()));
      return;
    }
    throw new Problem(tag + t(" 没有可用的 APK", " has no compatible APK"));
  }

  private void download(int id, JSONObject file) throws Exception {
    File dir = new File(a.getCacheDir(), "updates");
    dir.mkdirs();
    File apk = File.createTempFile("dds-", ".apk", dir);
    boolean valid = false;
    try {
      MessageDigest sha = MessageDigest.getInstance("SHA-256");
      long size = file.getLong("size");
      try (OutputStream out =
          new java.security.DigestOutputStream(new FileOutputStream(apk), sha)) {
        fetch(id, file.getString("browser_download_url"), out, size, false);
      }
      String digest = file.optString("digest", "");
      String actual =
          "sha256:"
              + String.format(Locale.ROOT, "%064x", new java.math.BigInteger(1, sha.digest()));
      if (size != apk.length() || (!digest.isEmpty() && !digest.equalsIgnoreCase(actual)))
        throw new Problem(t("下载文件校验失败", "APK checksum mismatch"));
      PackageInfo old = current(),
          next =
              a.getPackageManager()
                  .getPackageArchiveInfo(apk.getPath(), PackageManager.GET_SIGNING_CERTIFICATES);
      if (next == null
          || !old.packageName.equals(next.packageName)
          || next.getLongVersionCode() <= old.getLongVersionCode()
          || compare(next.versionName, file.getString("tag")) != 0
          || next.signingInfo == null
          || !Arrays.equals(
              old.signingInfo.getApkContentsSigners(), next.signingInfo.getApkContentsSigners()))
        throw new Problem(t("安装包、版本或签名不匹配", "Package, version or signature mismatch"));
      valid = true;
      main.post(
          () -> {
            if (generation != id || a.page != 3) apk.delete();
            finish(
                id,
                t("安装包校验通过", "APK verified"),
                () -> {
                  pending = apk;
                  if (a.getPackageManager().canRequestPackageInstalls()) resumeInstall();
                  else {
                    message =
                        t("请允许 DDS Shot 安装应用，然后返回", "Allow installs from DDS Shot, then return.");
                    paint();
                    try {
                      a.startActivityForResult(
                          new Intent(
                              Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                              Uri.parse("package:" + a.getPackageName())),
                          PERMISSION);
                    } catch (ActivityNotFoundException e) {
                      resumeInstall();
                    }
                  }
                });
          });
    } finally {
      if (!valid) apk.delete();
    }
  }

  void resumeInstall() {
    if (pending == null) return;
    File apk = pending;
    pending = null;
    if (!a.getPackageManager().canRequestPackageInstalls()) {
      apk.delete();
      message = t("未授予安装权限，已取消", "Install permission denied. Cancelled.");
      paint();
      return;
    }
    try {
      Uri uri = FileProvider.getUriForFile(a, a.getPackageName() + ".updates", apk);
      a.startActivity(
          new Intent(Intent.ACTION_VIEW)
              .setDataAndType(uri, "application/vnd.android.package-archive")
              .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    } catch (RuntimeException e) {
      message = t("无法启动系统安装程序", "Cannot open package installer");
      paint();
    }
  }
}
