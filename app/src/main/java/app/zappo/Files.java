package app.zappo;
import android.app.*; import android.content.*; import android.database.Cursor; import android.net.Uri; import android.os.*; import android.provider.MediaStore;
import java.io.*; import java.util.*; import org.json.*;

/** Recycle bin and locked folder. */
class Files {
  static final boolean NEW = Build.VERSION.SDK_INT >= 30;
  static JSONArray read(String k) { try { return new JSONArray(App.prefs.getString(k, "[]")); } catch (JSONException e) { return new JSONArray(); } }
  static JSONObject json(Item i) throws JSONException { return new JSONObject().put("name", i.name).put("title", i.title).put("video", i.video).put("dur", i.dur).put("size", i.size).put("artist", i.artist).put("w", i.w).put("h", i.h); }
  static Item item(JSONObject o) { Item i = new Item(); i.name = o.optString("name"); i.title = o.optString("title", i.name); i.video = o.optBoolean("video"); i.dur = o.optLong("dur"); i.size = o.optLong("size"); i.artist = o.optString("artist"); i.w = o.optInt("w"); i.h = o.optInt("h"); return i; }
  static String path(Uri u) { try (Cursor c = App.me.getContentResolver().query(u, new String[]{"_data"}, null, null, null)) { return c != null && c.moveToFirst() ? c.getString(0) : null; } catch (Exception e) { return null; } }
  static List<Uri> uris(List<Item> l) { List<Uri> r = new ArrayList<>(); for (Item i : l) r.add(i.uri); return r; }
  static void ask(Activity a, PendingIntent p, int code) throws IntentSender.SendIntentException { a.startIntentSenderForResult(p.getIntentSender(), code, null, 0, 0, 0); }

  // ---- recycle bin: Android 11+ has its own; older phones get a hidden folder ----
  static File binDir() { File d = new File(Environment.getExternalStorageDirectory(), ".ZappoBin"); d.mkdirs(); try { new File(d, ".nomedia").createNewFile(); } catch (IOException e) { } return d; }
  /** Returns true when finished; false when the phone is asking the person (result comes back with this code). */
  static boolean trash(Activity a, List<Item> l, int code) throws Exception {
    if (NEW) { ask(a, MediaStore.createTrashRequest(a.getContentResolver(), uris(l), true), code); return false; }
    JSONArray bin = read("bin"); int ok = 0;
    for (Item i : l) { String p = path(i.uri); if (p == null) continue; File to = new File(binDir(), System.currentTimeMillis() + "_" + new File(p).getName()); if (!new File(p).renameTo(to)) continue; bin.put(json(i).put("path", to.getPath()).put("orig", p)); App.prefs.edit().putString("bin", bin.toString()).commit(); a.getContentResolver().delete(i.uri, null, null); ok++; }
    if (ok < l.size()) throw new IOException("move"); return true;
  }
  static List<Item> bin() {
    List<Item> r = new ArrayList<>();
    if (NEW) { for (boolean v : new boolean[]{true, false}) r.addAll(Library.load(App.me, v, true)); r.sort(Comparator.comparingLong(i -> -i.date)); return r; }
    JSONArray a = read("bin"); for (int k = a.length() - 1; k >= 0; k--) { JSONObject o = a.optJSONObject(k); Item i = item(o); i.uri = Uri.fromFile(new File(o.optString("path"))); if (new File(o.optString("path")).exists()) r.add(i); } return r;
  }
  static boolean restore(Activity a, List<Item> l, int code) throws Exception {
    if (NEW) { ask(a, MediaStore.createTrashRequest(a.getContentResolver(), uris(l), false), code); return false; }
    for (Item i : l) { JSONObject o = record("bin", i.uri.getPath()); if (o == null) continue; File to = new File(o.optString("orig")); to.getParentFile().mkdirs(); if (to.exists()) to = new File(to.getParentFile(), System.currentTimeMillis() + "_" + to.getName()); if (!new File(i.uri.getPath()).renameTo(to)) throw new IOException("move"); forget("bin", i.uri.getPath()); android.media.MediaScannerConnection.scanFile(App.me, new String[]{to.getPath()}, null, null); } return true;
  }
  static boolean erase(Activity a, List<Item> l, int code) throws Exception { if (NEW) { ask(a, MediaStore.createDeleteRequest(a.getContentResolver(), uris(l)), code); return false; } for (Item i : l) if (new File(i.uri.getPath()).delete()) forget("bin", i.uri.getPath()); return true; }
  static JSONObject record(String key, String path) { JSONArray a = read(key); for (int k = 0; k < a.length(); k++) if (a.optJSONObject(k).optString("path").equals(path)) return a.optJSONObject(k); return null; }
  static synchronized void forget(String key, String path) { JSONArray a = read(key), b = new JSONArray(); for (int k = 0; k < a.length(); k++) if (!a.optJSONObject(k).optString("path").equals(path)) b.put(a.optJSONObject(k)); App.prefs.edit().putString(key, b.toString()).commit(); }

  // ---- locked folder: files live in Zappo's private storage ----
  static File vault() { File d = new File(App.me.getNoBackupFilesDir(), "locked"); d.mkdirs(); return d; }
  static boolean isLocked(Item i) { return i != null && "file".equals(i.uri.getScheme()) && String.valueOf(i.uri.getPath()).startsWith(vault().getPath()); }
  static List<Item> locked() { List<Item> r = new ArrayList<>(); JSONArray a = read("vault"); for (int k = a.length() - 1; k >= 0; k--) { JSONObject o = a.optJSONObject(k); File f = new File(o.optString("path")); if (!f.exists()) continue; Item i = item(o); i.uri = Uri.fromFile(f); r.add(i); } return r; }
  static long copy(InputStream in, OutputStream out) throws IOException { byte[] b = new byte[1 << 17]; long n = 0; int k; while ((k = in.read(b)) > 0) { out.write(b, 0, k); n += k; } out.flush(); return n; }
  static long length(Uri u) throws IOException { try (android.os.ParcelFileDescriptor f = App.me.getContentResolver().openFileDescriptor(u, "r")) { return f.getStatSize(); } }
  /** Copies one file into the locked folder and checks it. The original is still in place afterwards. */
  static synchronized String lock(Item i) throws Exception {
    String n = i.name.lastIndexOf('.') > 0 ? i.name.substring(i.name.lastIndexOf('.')) : ""; File f = new File(vault(), UUID.randomUUID() + n);
    try (InputStream in = App.me.getContentResolver().openInputStream(i.uri); FileOutputStream out = new FileOutputStream(f)) { long k = copy(in, out), want = length(i.uri); out.getFD().sync(); if (k == 0 || want > 0 && k != want) throw new IOException("size"); } catch (Exception e) { f.delete(); throw e; }
    if (!App.prefs.edit().putString("vault", read("vault").put(json(i).put("path", f.getPath())).toString()).commit()) { f.delete(); throw new IOException("save"); } return f.getPath();
  }
  static void unlockDrop(String path) { forget("vault", path); new File(path).delete(); }
  /** Puts a locked file back into the phone's Movies or Music folder, and only then removes the locked copy. */
  static void release(Item i) throws Exception {
    File f = new File(i.uri.getPath()); String dir = i.video ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_MUSIC;
    if (Build.VERSION.SDK_INT >= 29) {
      ContentResolver r = App.me.getContentResolver(); ContentValues c = new ContentValues(); c.put("_display_name", i.name); c.put("relative_path", dir + "/Zappo"); c.put("is_pending", 1); String m = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(i.name.substring(i.name.lastIndexOf('.') + 1).toLowerCase()); if (m != null && m.startsWith(i.video ? "video" : "audio")) c.put("mime_type", m); else c.put("mime_type", i.video ? "video/mp4" : "audio/mpeg");
      Uri u = r.insert(i.video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, c); if (u == null) throw new IOException("insert");
      try (InputStream in = new FileInputStream(f); OutputStream out = r.openOutputStream(u)) { if (copy(in, out) != f.length()) throw new IOException("size"); } catch (Exception e) { r.delete(u, null, null); throw e; } c.clear(); c.put("is_pending", 0); r.update(u, c, null, null);
    } else { File d = new File(Environment.getExternalStoragePublicDirectory(dir), "Zappo"); d.mkdirs(); File to = new File(d, i.name); if (to.exists()) to = new File(d, System.currentTimeMillis() + "_" + i.name); try (InputStream in = new FileInputStream(f); OutputStream out = new FileOutputStream(to)) { if (copy(in, out) != f.length()) throw new IOException("size"); } android.media.MediaScannerConnection.scanFile(App.me, new String[]{to.getPath()}, null, null); }
    unlockDrop(f.getPath());
  }

  static String hash(String pin, String salt) throws Exception { javax.crypto.spec.PBEKeySpec k = new javax.crypto.spec.PBEKeySpec(pin.toCharArray(), salt.getBytes("UTF-8"), 120000, 256); return android.util.Base64.encodeToString(javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(k).getEncoded(), 2); }
  static boolean hasPin() { return App.prefs.contains("pinh"); }
  static void setPin(String p) throws Exception { String s = UUID.randomUUID().toString(); App.prefs.edit().putString("pins", s).putString("pinh", hash(p, s)).putInt("pinn", 0).commit(); }
  /** 0 = right, 1 = wrong, 2 = wait. */
  static int tryPin(String p) throws Exception { long until = App.prefs.getLong("pinw", 0), now = System.currentTimeMillis(); if (now < until && until - now < 31000) return 2; if (java.security.MessageDigest.isEqual(hash(p, App.prefs.getString("pins", "")).getBytes(), App.prefs.getString("pinh", "").getBytes())) { App.prefs.edit().putInt("pinn", 0).commit(); return 0; } int n = App.prefs.getInt("pinn", 0) + 1; App.prefs.edit().putInt("pinn", n % 5).putLong("pinw", n >= 5 ? now + 30000 : 0).commit(); return 1; }
}
