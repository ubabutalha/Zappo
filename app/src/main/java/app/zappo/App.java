package app.zappo;
import android.app.Application;
import android.content.SharedPreferences;
import android.os.*;
import androidx.media3.common.Player;
import java.util.concurrent.*;

public class App extends Application {
  static App me; static SharedPreferences prefs;
  static final Handler ui = new Handler(Looper.getMainLooper());
  static final ExecutorService io = Executors.newFixedThreadPool(3);
  static Player video; static long sleepAt;
  static final Runnable sleeper = () -> { sleepAt = 0; if (video != null) video.pause(); if (MusicService.player != null) MusicService.player.pause(); };
  @Override public void onCreate() { super.onCreate(); me = this; prefs = getSharedPreferences("z", 0); }
  static void sleep(int min) { ui.removeCallbacks(sleeper); sleepAt = 0; if (min > 0) { sleepAt = SystemClock.elapsedRealtime() + min * 60000L; ui.postDelayed(sleeper, min * 60000L); } }
}
