package app.zappo;
import android.app.*; import android.content.*; import android.content.pm.*; import android.net.Uri; import android.os.Build; import android.provider.Settings; import android.widget.*;
import java.io.*; import java.net.*; import org.json.JSONObject;

/** Looks at Zappo's website for a newer version, downloads it and hands it to the phone's installer. */
class Update {
  static final String SITE = "https://ubabutalha.github.io/Zappo/";
  static String version() { try { return App.me.getPackageManager().getPackageInfo(App.me.getPackageName(), 0).versionName; } catch (PackageManager.NameNotFoundException e) { return ""; } }
  static boolean newer(String a, String b) { String[] x = a.split("\\."), y = b.split("\\."); for (int i = 0; i < Math.max(x.length, y.length); i++) { int p = i < x.length ? Integer.parseInt(x[i]) : 0, q = i < y.length ? Integer.parseInt(y[i]) : 0; if (p != q) return p > q; } return false; }
  static HttpURLConnection get(String u) throws IOException { HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection(); c.setConnectTimeout(15000); c.setReadTimeout(20000); c.setUseCaches(false); if (c.getResponseCode() != 200) throw new IOException("http " + c.getResponseCode()); return c; }
  static void check(Activity a, boolean quiet) {
    if (!quiet) U.toast(T.s(R.string.checking));
    App.io.execute(() -> { try { ByteArrayOutputStream o = new ByteArrayOutputStream(); try (InputStream in = get(SITE + "version.json?" + System.currentTimeMillis()).getInputStream()) { Files.copy(in, o); } JSONObject j = new JSONObject(o.toString("UTF-8")); String v = j.getString("version"); App.prefs.edit().putLong("upd", System.currentTimeMillis()).apply(); boolean n = newer(v, version());
      App.ui.post(() -> { if (a.isDestroyed() || a.isFinishing()) return; if (n) U.note(a, T.s(R.string.update_ready, v), T.s(R.string.version) + ": " + version() + " → " + v, T.s(R.string.update_now), () -> install(a, j)); else if (!quiet) U.toast(T.s(R.string.latest)); }); } catch (Exception e) { if (!quiet) App.ui.post(() -> U.toast(T.s(R.string.update_fail))); } });
  }
  static void auto(Activity a) { if (App.prefs.getBoolean("autoupd", true) && Math.abs(System.currentTimeMillis() - App.prefs.getLong("upd", 0)) > 86400000L) check(a, true); }
  static void install(Activity a, JSONObject j) {
    if (!a.getPackageManager().canRequestPackageInstalls()) { U.toast(T.s(R.string.install_perm)); try { a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName()))); } catch (ActivityNotFoundException e) { } return; }
    ProgressBar p = new ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal); p.setPadding(U.dp(22), U.dp(12), U.dp(22), U.dp(24)); p.setMax(1000); Dialog d = U.sheet(a, T.s(R.string.downloading), p); boolean[] stop = {false}; d.setOnCancelListener(x -> stop[0] = true);
    App.io.execute(() -> {
      File f = new File(App.me.getCacheDir(), "update.apk");
      try {
        java.security.MessageDigest h = java.security.MessageDigest.getInstance("SHA-256"); HttpURLConnection c = get(SITE + "Zappo.apk?" + j.getString("version")); long total = c.getContentLengthLong(), n = 0;
        try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(f)) { byte[] b = new byte[1 << 16]; int k; while ((k = in.read(b)) > 0) { if (stop[0]) return; out.write(b, 0, k); h.update(b, 0, k); n += k; if (total > 0) p.setProgress((int) (1000 * n / total)); } }
        StringBuilder s = new StringBuilder(); for (byte x : h.digest()) s.append(String.format("%02x", x)); if (j.has("sha256") && !j.getString("sha256").equals(s.toString())) throw new IOException("hash");
        PackageInstaller pi = App.me.getPackageManager().getPackageInstaller(); PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL); sp.setAppPackageName(App.me.getPackageName()); int id = pi.createSession(sp);
        try (PackageInstaller.Session ses = pi.openSession(id)) { try (InputStream in = new FileInputStream(f); OutputStream out = ses.openWrite("zappo", 0, f.length())) { Files.copy(in, out); ses.fsync(out); } ses.commit(PendingIntent.getBroadcast(App.me, id, new Intent(App.me, Done.class), PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0)).getIntentSender()); }
      } catch (Exception e) { android.util.Log.w("zappo", e); App.ui.post(() -> U.toast(T.s(R.string.update_fail))); } finally { f.delete(); App.ui.post(() -> { if (!a.isDestroyed()) d.dismiss(); }); }
    });
  }
  public static class Done extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) { int s = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1); if (s == PackageInstaller.STATUS_PENDING_USER_ACTION) { Intent n = i.getParcelableExtra(Intent.EXTRA_INTENT); if (n != null) c.startActivity(n.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } else if (s != PackageInstaller.STATUS_SUCCESS && s != PackageInstaller.STATUS_FAILURE_ABORTED) U.toast(T.s(R.string.update_fail)); }
  }
}
