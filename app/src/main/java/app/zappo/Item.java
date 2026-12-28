package app.zappo;
import android.net.Uri;
import androidx.media3.common.*;

class Item {
  long id, albumId, dur, size, date; boolean video; int w, h; Uri uri;
  String title = "", name = "", folder = "", artist = "", album = "";
  String key() { return id > 0 ? (video ? "v" : "a") + id : uri.toString(); }
  long pos() { return App.prefs.getLong("p_" + key(), 0); }
  /** Remembers the position, unless the person turned that off or the file is nearly over. */
  void keep(long x, long d) { android.content.SharedPreferences.Editor e = App.prefs.edit(); if (x > 5000 && d > 0 && x < d - 5000) e.putLong("p_" + key(), x).putLong("w_" + key(), System.currentTimeMillis()); else if (d > 0) e.remove("p_" + key()); e.apply(); }
  static Item of(Uri u, String name, boolean video) { Item i = new Item(); i.uri = u; i.name = i.title = name; i.video = video; return i; }
  MediaItem media() {
    MediaMetadata.Builder m = new MediaMetadata.Builder().setTitle(Files.isLocked(this) ? "Zappo" : title).setArtist(artist).setAlbumTitle(album);
    if (!video && albumId > 0) m.setArtworkUri(Uri.parse("content://media/external/audio/albumart/" + albumId));
    return new MediaItem.Builder().setMediaId(key()).setUri(uri).setMediaMetadata(m.build()).build();
  }
}
