package app.zappo;
import android.app.PendingIntent; import android.content.*;
import androidx.media3.common.*; import androidx.media3.exoplayer.ExoPlayer; import androidx.media3.exoplayer.source.MediaSource; import androidx.media3.session.*;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.*;

public class MusicService extends MediaSessionService {
  static ExoPlayer player; static List<Item> queue = new ArrayList<>(); static Eq eq; private static ListenableFuture<MediaController> link;
  MediaSession session;
  @Override public void onCreate() {
    super.onCreate(); player = Engine.build(this, null, false); eq = new Eq(player.getAudioSessionId());
    player.setRepeatMode(App.prefs.getInt("rep", Player.REPEAT_MODE_ALL)); player.setShuffleModeEnabled(App.prefs.getBoolean("shuf", false));
    player.addListener(new Player.Listener() {
      int fails; @Override public void onMediaItemTransition(MediaItem m, int r) { if (r != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) a = b = -1; }
      @Override public void onPlayerError(PlaybackException e) { U.toast(T.s(R.string.cant_play)); if (++fails < 4 && player.hasNextMediaItem()) { player.seekToNextMediaItem(); player.prepare(); player.play(); } }
      @Override public void onIsPlayingChanged(boolean p) { if (p) fails = 0; }
      @Override public void onRepeatModeChanged(int m) { App.prefs.edit().putInt("rep", m).apply(); }
      @Override public void onShuffleModeEnabledChanged(boolean s) { App.prefs.edit().putBoolean("shuf", s).apply(); }
    });
    session = new MediaSession.Builder(this, player).setId("music").setSessionActivity(PendingIntent.getActivity(this, 1, new Intent(this, NowPlayingActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT)).build();
    DefaultMediaNotificationProvider np = new DefaultMediaNotificationProvider(this); np.setSmallIcon(R.drawable.ic_bolt); setMediaNotificationProvider(np);
  }
  @Override public MediaSession onGetSession(MediaSession.ControllerInfo c) { return session; }
  @Override public void onTaskRemoved(Intent i) { if (player == null || !player.isPlaying()) { if (player != null) { player.stop(); player.clearMediaItems(); } stopSelf(); } }
  @Override public void onDestroy() { eq.release(); session.release(); player.release(); player = null; link = null; queue = new ArrayList<>(); super.onDestroy(); }

  /** Starts the service if needed, then runs r with the player ready. */
  static void with(Runnable r) {
    if (player != null) { r.run(); return; }
    if (link == null) link = new MediaController.Builder(App.me, new SessionToken(App.me, new ComponentName(App.me, MusicService.class))).buildAsync();
    link.addListener(() -> { if (player != null) r.run(); else link = null; }, App.ui::post);
  }
  static void play(List<Item> l, int at, long pos, Boolean shuffle) {
    with(() -> { queue = new ArrayList<>(l); List<MediaSource> s = new ArrayList<>(); for (Item i : l) s.add(Engine.source(App.me, i.media(), Engine.odd(i.name)));
      if (shuffle != null) player.setShuffleModeEnabled(shuffle); player.setMediaSources(s, at, pos); player.prepare(); player.play(); });
  }
  static void add(Item i, boolean next) {
    if (player == null || player.getMediaItemCount() == 0) { play(Collections.singletonList(i), 0, 0, null); return; }
    int k = next ? player.getCurrentMediaItemIndex() + 1 : player.getMediaItemCount(); queue.add(k, i); player.addMediaSource(k, Engine.source(App.me, i.media(), Engine.odd(i.name))); U.toast(T.s(R.string.added));
  }
  static long a = -1, b = -1;
  static Item current() { return player == null || player.getMediaItemCount() == 0 || player.getCurrentMediaItemIndex() >= queue.size() ? null : queue.get(player.getCurrentMediaItemIndex()); }
}
