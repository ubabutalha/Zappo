package app.zappo;
import android.app.Activity; import android.content.Intent; import android.os.Bundle; import java.util.Collections;

public class OpenAudioActivity extends Activity {
  @Override protected void onCreate(Bundle b) { super.onCreate(b); if (getIntent().getData() != null) { MusicService.play(Collections.singletonList(Item.of(getIntent().getData(), PlayerActivity.nameOf(this, getIntent().getData()), false)), 0, 0, null); startActivity(new Intent(this, NowPlayingActivity.class).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)); } finish(); }
}
