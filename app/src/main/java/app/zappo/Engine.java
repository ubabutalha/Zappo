package app.zappo;
import android.content.Context; import android.media.AudioManager;
import androidx.media3.common.*;  import androidx.media3.exoplayer.*; import androidx.media3.exoplayer.source.*;
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.*;

class Engine {
  static ExoPlayer build(Context c, DecoderManager dm, boolean video) {
    NextRenderersFactory rf = new NextRenderersFactory(c); if (dm != null) rf.setDecoderManager(dm); rf.setEnableDecoderFallback(true);
    // small start buffer: local files begin almost at once
    LoadControl lc = new DefaultLoadControl.Builder().setBufferDurationsMs(15000, 50000, 250, 1000).build();
    ExoPlayer p = new ExoPlayer.Builder(c, rf).setLoadControl(lc).setHandleAudioBecomingNoisy(App.prefs.getBoolean("unplug", true)).setWakeMode(C.WAKE_MODE_LOCAL).setSkipSilenceEnabled(App.prefs.getBoolean("silence", false))
      .setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(video ? C.AUDIO_CONTENT_TYPE_MOVIE : C.AUDIO_CONTENT_TYPE_MUSIC).build(), true).build();
    if (dm != null) dm.attach(p);
    p.setAudioSessionId(((AudioManager) c.getSystemService(Context.AUDIO_SERVICE)).generateAudioSessionId()); return p;
  }
  static boolean odd(String n) { return n.toLowerCase().matches(".*\\.(wma|wmv|asf|rm|rmvb|vob|divx|ape|wv|dts|m2v|ogm)$"); }
  static MediaSource source(Context c, MediaItem m, boolean ff) { androidx.media3.datasource.DataSource.Factory d = Net.factory(c); return ff ? new FfmpegMediaSourceFactory(d).createMediaSource(m) : new DefaultMediaSourceFactory(d).createMediaSource(m); }
}
