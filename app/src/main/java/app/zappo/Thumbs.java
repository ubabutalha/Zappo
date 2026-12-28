package app.zappo;
import android.content.ContentUris; import android.graphics.*; import android.net.Uri; import android.os.Build; import android.provider.MediaStore; import android.util.*; import android.widget.ImageView;
import java.io.InputStream; import java.util.concurrent.*;

class Thumbs {
  static final LruCache<String, Bitmap> mem = new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 6)) { protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); } };
  static final java.util.Set<String> none = ConcurrentHashMap.newKeySet();
  // newest request first, so what is on screen loads before what was scrolled past
  static final ExecutorService ex = new ThreadPoolExecutor(3, 3, 1, TimeUnit.SECONDS, new LinkedBlockingDeque<Runnable>() { @Override public boolean offer(Runnable r) { return super.offerFirst(r); } });
  static void into(ImageView v, Item i, int px) {
    if (!App.prefs.getBoolean("thumbs", true) && px < 500) { v.setTag(null); v.setImageBitmap(null); return; }
    String k = (i.video || i.id <= 0 ? "v" + i.key() : "b" + i.albumId) + "_" + (px > 400 ? "L" : "S"); v.setTag(k); Bitmap b = mem.get(k);
    v.setImageBitmap(b); if (b != null || none.contains(k)) return;
    ex.execute(() -> { if (v.getTag() != k) return; Bitmap r = load(i, px); if (r == null) { none.add(k); return; } mem.put(k, r); App.ui.post(() -> { if (v.getTag() == k) v.setImageBitmap(r); }); });
  }
  static Bitmap local(Item i, int px) {
    android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
    try { r.setDataSource(App.me, i.uri); byte[] p = r.getEmbeddedPicture(); if (p != null) return BitmapFactory.decodeByteArray(p, 0, p.length); if (!i.video) return null; Bitmap b = r.getFrameAtTime(1000000); return b == null ? null : Bitmap.createScaledBitmap(b, px, Math.max(1, px * b.getHeight() / b.getWidth()), true); } catch (Throwable e) { return null; } finally { try { r.release(); } catch (Exception e) { } }
  }
  static Bitmap load(Item i, int px) {
    if ("file".equals(i.uri.getScheme())) return local(i, px); if (i.id <= 0) return null;
    try {
      if (Build.VERSION.SDK_INT >= 29) return App.me.getContentResolver().loadThumbnail(i.video ? i.uri : ContentUris.withAppendedId(MediaStore.Audio.Albums.EXTERNAL_CONTENT_URI, i.albumId), new Size(px, i.video ? px * 9 / 16 : px), null);
      if (i.video) return MediaStore.Video.Thumbnails.getThumbnail(App.me.getContentResolver(), i.id, MediaStore.Video.Thumbnails.MINI_KIND, null);
      try (InputStream s = App.me.getContentResolver().openInputStream(Uri.parse("content://media/external/audio/albumart/" + i.albumId))) { return BitmapFactory.decodeStream(s); }
    } catch (Throwable e) { return null; }
  }
}
