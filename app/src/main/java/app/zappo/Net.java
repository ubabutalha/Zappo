package app.zappo;
import android.net.Uri; import android.security.keystore.*; import android.util.Base64;
import androidx.media3.common.C; import androidx.media3.datasource.*;
import java.io.IOException; import java.nio.charset.StandardCharsets; import java.security.KeyStore; import java.util.*; import java.util.concurrent.ConcurrentHashMap; import javax.crypto.*; import javax.crypto.spec.GCMParameterSpec; import org.json.*;

/** Saved servers and the link between them and the player (zappo://server-id/path). */
class Net {
  static final Map<String, Remote> open = new ConcurrentHashMap<>();
  static SecretKey aes() throws Exception { KeyStore k = KeyStore.getInstance("AndroidKeyStore"); k.load(null); if (!k.containsAlias("net")) { KeyGenerator g = KeyGenerator.getInstance("AES", "AndroidKeyStore"); g.init(new KeyGenParameterSpec.Builder("net", KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()); g.generateKey(); } return (SecretKey) k.getKey("net", null); }
  static String seal(String s) throws Exception { if (s.isEmpty()) return ""; Cipher c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, aes()); return Base64.encodeToString(c.getIV(), Base64.NO_WRAP) + ":" + Base64.encodeToString(c.doFinal(s.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP); }
  static String unseal(String s) { if (s.isEmpty()) return ""; try { String[] p = s.split(":"); Cipher c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.DECRYPT_MODE, aes(), new GCMParameterSpec(128, Base64.decode(p[0], 0))); return new String(c.doFinal(Base64.decode(p[1], 0)), StandardCharsets.UTF_8); } catch (Exception e) { return ""; } }
  static List<Remote.Server> all() {
    List<Remote.Server> r = new ArrayList<>(); try { JSONArray a = new JSONArray(App.prefs.getString("servers", "[]")); for (int i = 0; i < a.length(); i++) { JSONObject o = a.getJSONObject(i); Remote.Server s = new Remote.Server(); s.id = o.getString("id"); s.type = o.getString("type"); s.host = o.getString("host"); s.port = o.optInt("port"); s.user = o.optString("user"); s.name = o.optString("name"); s.path = o.optString("path"); s.enc = o.optString("enc", "UTF-8"); s.pin = o.optString("pin"); s.anon = o.optBoolean("anon"); s.active = o.optBoolean("active"); s.implicit = o.optBoolean("implicit"); s.pass = unseal(o.optString("pass")); s.key = unseal(o.optString("key")); r.add(s); } } catch (JSONException e) { } return r;
  }
  static void save(List<Remote.Server> l) throws Exception { JSONArray a = new JSONArray(); for (Remote.Server s : l) a.put(new JSONObject().put("id", s.id).put("type", s.type).put("host", s.host).put("port", s.port).put("user", s.user).put("name", s.name).put("path", s.path).put("enc", s.enc).put("pin", s.pin).put("anon", s.anon).put("active", s.active).put("implicit", s.implicit).put("pass", seal(s.pass)).put("key", seal(s.key))); App.prefs.edit().putString("servers", a.toString()).apply(); }
  static void put(Remote.Server s) throws Exception { List<Remote.Server> l = all(); boolean f = false; for (int i = 0; i < l.size(); i++) if (l.get(i).id.equals(s.id)) { l.set(i, s); f = true; } if (!f) l.add(s); save(l); drop(s.id); }
  static void remove(String id) throws Exception { List<Remote.Server> l = all(); l.removeIf(s -> s.id.equals(id)); save(l); drop(id); }
  static Remote get(String id) throws IOException { synchronized (open) { Remote r = open.get(id); if (r != null) return r; for (Remote.Server s : all()) if (s.id.equals(id)) { r = Remote.connect(s); open.put(id, r); return r; } throw new IOException("server"); } }
  static void drop(String id) { Remote r = open.remove(id); if (r != null) App.io.execute(() -> { try { r.close(); } catch (Exception e) { } }); }
  interface Job<R> { R run(Remote r) throws IOException; }
  /** Runs a job; when an old connection has gone stale it reconnects once. */
  static <R> R with(String id, Job<R> j) throws IOException { boolean old = open.containsKey(id); try { return j.run(get(id)); } catch (IOException e) { if (!old || Remote.identity(e)) throw e; drop(id); return j.run(get(id)); } }
  static Uri uri(String id, String path) { Uri.Builder b = new Uri.Builder().scheme("zappo").authority(id); for (String p : path.split("/")) if (!p.isEmpty()) b.appendPath(p); return b.build(); }

  static class Source extends BaseDataSource {
    Remote.Stream in; Uri uri; long left; boolean started; Source() { super(true); }
    @Override public long open(DataSpec d) throws IOException {
      uri = d.uri; transferInitializing(d); in = with(uri.getAuthority(), r -> r.open(uri.getPath(), d.position)); if (in.total >= 0 && d.position > in.total) { close(); throw new DataSourceException(androidx.media3.common.PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE); }
      left = d.length != C.LENGTH_UNSET ? d.length : in.total >= 0 ? in.total - d.position : C.LENGTH_UNSET; started = true; transferStarted(d); return left;
    }
    @Override public int read(byte[] b, int o, int n) throws IOException { if (n == 0) return 0; if (left == 0) return C.RESULT_END_OF_INPUT; int k = in.read(b, o, left > 0 ? (int) Math.min(left, n) : n); if (k < 0) return C.RESULT_END_OF_INPUT; if (left > 0) left -= k; bytesTransferred(k); return k; }
    @Override public Uri getUri() { return uri; }
    @Override public void close() { try { if (in != null) in.close(); } catch (IOException e) { } in = null; if (started) { started = false; transferEnded(); } }
  }
  /** Sends zappo:// links to the servers and everything else to the normal reader. */
  static DataSource.Factory factory(android.content.Context c) {
    DataSource.Factory base = new DefaultDataSource.Factory(c);
    return () -> new DataSource() {
      DataSource cur; final List<TransferListener> ls = new ArrayList<>();
      @Override public void addTransferListener(TransferListener l) { ls.add(l); }
      @Override public long open(DataSpec d) throws IOException { cur = "zappo".equals(d.uri.getScheme()) ? new Source() : base.createDataSource(); for (TransferListener l : ls) cur.addTransferListener(l); return cur.open(d); }
      @Override public int read(byte[] b, int o, int n) throws IOException { return cur.read(b, o, n); }
      @Override public Uri getUri() { return cur == null ? null : cur.getUri(); }
      @Override public Map<String, List<String>> getResponseHeaders() { return cur == null ? Collections.emptyMap() : cur.getResponseHeaders(); }
      @Override public void close() throws IOException { if (cur != null) cur.close(); }
    };
  }
}
