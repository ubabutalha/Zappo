package app.zappo;
import android.app.*; import android.content.*; import android.graphics.*; import android.os.*; import android.view.*; import android.widget.*;
import androidx.media3.common.*; import androidx.media3.exoplayer.ExoPlayer;
import java.util.*;

/** The floating window: a small player over other apps that can be moved and resized. */
public class FloatService extends Service {
  static List<Item> queue = new ArrayList<>(); static int at; static long pos; static float speed = 1; static FloatService me;
  WindowManager wm; WindowManager.LayoutParams lp; FrameLayout box; TextureView view; LinearLayout bar; ImageView play; ExoPlayer p; Eq eq; float ratio = 16 / 9f; int maxW; final Runnable hide = () -> bar.setVisibility(View.GONE);
  static void start(Activity a, List<Item> q, int i, long ms, float sp) { queue = new ArrayList<>(q); at = i; pos = ms; speed = sp; if (me != null) me.stopSelf(); a.startForegroundService(new Intent(a, FloatService.class)); }
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public int onStartCommand(Intent i, int f, int id) {
    NotificationManager nm = getSystemService(NotificationManager.class); nm.createNotificationChannel(new NotificationChannel("float", "Zappo", NotificationManager.IMPORTANCE_LOW)); PendingIntent stop = PendingIntent.getService(this, 3, new Intent(this, FloatService.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
    startForeground(77, new Notification.Builder(this, "float").setSmallIcon(R.drawable.ic_bolt).setContentTitle(T.s(R.string.floating)).addAction(new Notification.Action.Builder(null, T.s(R.string.close), stop).build()).setOngoing(true).build());
    if (i == null || "stop".equals(i.getAction()) || queue.isEmpty()) { stopSelf(); return START_NOT_STICKY; } if (box == null) make(); else load(pos); return START_NOT_STICKY;
  }
  void make() {
    me = this; T.colors(); wm = getSystemService(WindowManager.class); Point s = new Point(); wm.getDefaultDisplay().getRealSize(s); maxW = Math.min(s.x, s.y); int w = (int) (maxW * .72f);
    box = new FrameLayout(this); box.setBackground(U.box(0xFF000000, 14)); box.setClipToOutline(true); view = new TextureView(this); box.addView(view, new FrameLayout.LayoutParams(-1, -1)); bar = U.row(this); bar.setGravity(Gravity.CENTER); bar.setBackgroundColor(0x66000000);
    FrameLayout over = new FrameLayout(this); play = U.icon(this, R.drawable.ic_pause, -1, T.s(R.string.play_pause), () -> { if (p.getPlayWhenReady()) p.pause(); else { if (p.getPlaybackState() == Player.STATE_ENDED) p.seekTo(0); p.play(); } later(); }); bar.addView(play); box.addView(bar, new FrameLayout.LayoutParams(-1, -1));
    ImageView full = U.icon(this, R.drawable.ic_float, -1, T.s(R.string.back), this::full), close = U.icon(this, R.drawable.ic_close, -1, T.s(R.string.close), this::stopSelf), size = U.icon(this, R.drawable.ic_resize, -1, T.s(R.string.size), null); bar.removeAllViews(); over.addView(play, new FrameLayout.LayoutParams(U.dp(48), U.dp(48), Gravity.CENTER)); over.addView(full, new FrameLayout.LayoutParams(U.dp(48), U.dp(48), Gravity.TOP | Gravity.LEFT)); over.addView(close, new FrameLayout.LayoutParams(U.dp(48), U.dp(48), Gravity.TOP | Gravity.RIGHT)); over.addView(size, new FrameLayout.LayoutParams(U.dp(48), U.dp(48), Gravity.BOTTOM | Gravity.RIGHT)); bar.addView(over, U.lp(-1, -1, 1));
    lp = new WindowManager.LayoutParams(w, (int) (w / ratio), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT); lp.gravity = Gravity.TOP | Gravity.LEFT; lp.x = (s.x - w) / 2; lp.y = (int) ((s.y - w / ratio) / 2); if (Files.isLocked(queue.get(at))) lp.flags |= WindowManager.LayoutParams.FLAG_SECURE;
    View.OnTouchListener drag = new View.OnTouchListener() { float x, y; int ox, oy; boolean moved; public boolean onTouch(View v, MotionEvent e) { switch (e.getAction()) { case 0: x = e.getRawX(); y = e.getRawY(); ox = lp.x; oy = lp.y; moved = false; break; case 2: if (Math.hypot(e.getRawX() - x, e.getRawY() - y) > U.dp(8)) moved = true; if (moved) { lp.x = (int) (ox + e.getRawX() - x); lp.y = (int) (oy + e.getRawY() - y); keepIn(); wm.updateViewLayout(box, lp); } break; case 1: if (!moved) { if (bar.getVisibility() == View.VISIBLE) bar.setVisibility(View.GONE); else { bar.setVisibility(View.VISIBLE); later(); } } } return true; } };
    box.setOnTouchListener(drag); over.setOnTouchListener(drag);
    size.setOnTouchListener(new View.OnTouchListener() { float x; int ow; public boolean onTouch(View v, MotionEvent e) { if (e.getAction() == 0) { x = e.getRawX(); ow = lp.width; } else if (e.getAction() == 2) { resize((int) (ow + e.getRawX() - x)); later(); } return true; } });
    try { wm.addView(box, lp); } catch (RuntimeException e) { U.toast(T.s(R.string.overlay_perm)); stopSelf(); return; }
    p = Engine.build(this, null, true); eq = new Eq(p.getAudioSessionId()); p.setVideoTextureView(view); App.video = p; p.addListener(new Player.Listener() { @Override public void onVideoSizeChanged(VideoSize v) { if (v.height > 0) { ratio = v.width * v.pixelWidthHeightRatio / v.height; if (ratio < 1) lp.width = Math.min(lp.width, (int) (maxW * .5f)); resize(lp.width); } } @Override public void onPlayWhenReadyChanged(boolean x, int r) { play.setImageResource(x ? R.drawable.ic_pause : R.drawable.ic_play); } @Override public void onPlaybackStateChanged(int st) { if (st == Player.STATE_ENDED) { if (at + 1 < queue.size() && App.prefs.getBoolean("autonext", true)) { at++; load(queue.get(at).pos()); } else stopSelf(); } } @Override public void onPlayerError(PlaybackException e) { U.toast(T.s(R.string.cant_play)); stopSelf(); } }); load(pos); later();
  }
  /** Back to the middle when the screen turns. */
  @Override public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); if (box == null || !box.isAttachedToWindow()) return; Point s = new Point(); wm.getDefaultDisplay().getRealSize(s); lp.x = (s.x - lp.width) / 2; lp.y = (s.y - lp.height) / 2; wm.updateViewLayout(box, lp); }
  void keepIn() { Point s = new Point(); wm.getDefaultDisplay().getRealSize(s); lp.x = Math.max(-lp.width / 2, Math.min(s.x - lp.width / 2, lp.x)); lp.y = Math.max(0, Math.min(s.y - U.dp(80), lp.y)); }
  void resize(int w) { lp.width = Math.max(U.dp(150), Math.min(maxW, w)); lp.height = (int) (lp.width / Math.max(.4f, Math.min(3, ratio))); if (box.isAttachedToWindow()) wm.updateViewLayout(box, lp); }
  void later() { App.ui.removeCallbacks(hide); App.ui.postDelayed(hide, 3000); }
  void load(long ms) { Item i = queue.get(at); p.setMediaSource(Engine.source(this, i.media(), Engine.odd(i.name)), ms); p.setPlaybackSpeed(speed); p.prepare(); p.play(); }
  void save() { if (p != null && at < queue.size()) queue.get(at).keep(p.getCurrentPosition(), p.getDuration()); }
  void full() { save(); PlayerActivity.queue = queue; PlayerActivity.at = at; startActivity(new Intent(this, PlayerActivity.class).setData(queue.get(at).uri).putExtra("own", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); stopSelf(); }
  @Override public void onDestroy() { save(); App.ui.removeCallbacks(hide); if (p != null) { eq.release(); if (App.video == p) App.video = null; p.release(); } if (box != null && box.isAttachedToWindow()) wm.removeView(box); if (me == this) me = null; super.onDestroy(); }
}
