package app.zappo;
import android.content.*; import android.database.Cursor; import android.net.Uri; import android.provider.MediaStore;
import java.util.*; import org.json.*;

class Library {
  static volatile List<Item> videos = new ArrayList<>(), songs = new ArrayList<>();
  static String s(Cursor c, int i) { String v = c.getString(i); return v == null ? "" : v; }
  static List<Item> load(Context x, boolean video) {
    List<Item> out = new ArrayList<>(); Uri base = video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
    String[] p = video ? new String[]{"_id", "_display_name", "title", "duration", "_size", "date_modified", "bucket_display_name", "width", "height"}
      : new String[]{"_id", "_display_name", "title", "duration", "_size", "date_modified", "artist", "album", "album_id"};
    try (Cursor c = x.getContentResolver().query(base, p, video ? null : "is_music!=0", null, null)) {
      if (c != null) while (c.moveToNext()) {
        Item i = new Item(); i.video = video; i.id = c.getLong(0); i.uri = ContentUris.withAppendedId(base, i.id);
        i.name = s(c, 1); i.title = video ? i.name.replaceFirst("\\.[A-Za-z0-9]{2,4}$", "") : s(c, 2); if (i.title.isEmpty()) i.title = i.name;
        i.dur = c.getLong(3); i.size = c.getLong(4); i.date = c.getLong(5);
        if (video) { i.folder = s(c, 6); if (i.folder.isEmpty()) i.folder = "ফোন মেমোরি"; i.w = c.getInt(7); i.h = c.getInt(8); }
        else { i.artist = s(c, 6); if (i.artist.isEmpty() || i.artist.equals("<unknown>")) i.artist = "অজানা শিল্পী"; i.album = s(c, 7); i.albumId = c.getLong(8); }
        out.add(i);
      }
    } catch (Exception e) { android.util.Log.w("zappo", e); }
    return out;
  }
  static void sort(List<Item> l, int mode) {
    Comparator<Item> c = mode == 1 ? Comparator.comparing((Item i) -> i.title.toLowerCase()) : mode == 2 ? Comparator.comparingLong((Item i) -> -i.dur) : mode == 3 ? Comparator.comparingLong((Item i) -> -i.size) : Comparator.comparingLong((Item i) -> -i.date);
    l.sort(c);
  }
  static Set<String> favs() { return new HashSet<>(App.prefs.getStringSet("fav", new HashSet<>())); }
  static boolean fav(String k) { return favs().contains(k); }
  static void toggleFav(String k) { Set<String> f = favs(); if (!f.remove(k)) f.add(k); App.prefs.edit().putStringSet("fav", f).apply(); }
  static JSONObject lists() { try { return new JSONObject(App.prefs.getString("lists", "{}")); } catch (JSONException e) { return new JSONObject(); } }
  static void saveLists(JSONObject o) { App.prefs.edit().putString("lists", o.toString()).apply(); }
  static List<Item> inList(String n) {
    List<Item> r = new ArrayList<>(); JSONArray a = lists().optJSONArray(n); if (a == null) return r;
    Map<String, Item> m = new HashMap<>(); for (Item i : songs) m.put(i.key(), i);
    for (int k = 0; k < a.length(); k++) { Item i = m.get(a.optString(k)); if (i != null) r.add(i); } return r;
  }
  static void addTo(String n, Item i) { try { JSONObject o = lists(); JSONArray a = o.optJSONArray(n); if (a == null) a = new JSONArray(); if (i != null) { for (int k = 0; k < a.length(); k++) if (a.optString(k).equals(i.key())) return; a.put(i.key()); } o.put(n, a); saveLists(o); } catch (JSONException e) { } }
  static void removeFrom(String n, Item i) { try { JSONObject o = lists(); JSONArray a = o.optJSONArray(n), b = new JSONArray(); if (a == null) return; for (int k = 0; k < a.length(); k++) if (!a.optString(k).equals(i.key())) b.put(a.optString(k)); o.put(n, b); saveLists(o); } catch (JSONException e) { } }
}
