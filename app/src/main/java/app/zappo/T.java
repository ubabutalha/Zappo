package app.zappo;
import android.content.*; import android.content.res.Configuration; import android.graphics.Color; import java.util.Locale;

/** Language and theme of the app. */
class T {
  static final String[] TAGS = {"", "en", "bn", "hi", "ur", "ar", "fa", "es", "pt", "fr", "de", "it", "nl", "ru", "uk", "pl", "tr", "id", "ms", "fil", "vi", "th", "zh", "ja", "ko", "sw", "ta", "te", "mr", "gu", "pa"};
  static final String[] NAMES = {"", "English", "বাংলা", "हिन्दी", "اردو", "العربية", "فارسی", "Español", "Português", "Français", "Deutsch", "Italiano", "Nederlands", "Русский", "Українська", "Polski", "Türkçe", "Bahasa Indonesia", "Bahasa Melayu", "Filipino", "Tiếng Việt", "ไทย", "中文", "日本語", "한국어", "Kiswahili", "தமிழ்", "తెలుగు", "मराठी", "ગુજરાતી", "ਪੰਜਾਬੀ"};
  static Context ctx; static String made;
  static Context wrap(Context c) { String l = App.prefs == null ? "" : App.prefs.getString("lang", ""); if (l.isEmpty()) return c; Configuration f = new Configuration(c.getResources().getConfiguration()); f.setLocale(Locale.forLanguageTag(l)); return c.createConfigurationContext(f); }
  static Context ctx() { String k = App.prefs.getString("lang", "") + App.me.getResources().getConfiguration().getLocales(); if (!k.equals(made)) { ctx = wrap(App.me); made = k; } return ctx; }
  static String s(int id) { return ctx().getString(id); }
  static String s(int id, Object v) { return s(id).replace("%s", String.valueOf(v)); }
  static Locale loc() { return ctx().getResources().getConfiguration().getLocales().get(0); }

  static final int YELLOW = 0xFFFFE21A;
  static boolean light() { int m = App.prefs.getInt("theme", 0); return m == 1 || m == 3 && App.prefs.getBoolean("clight", false) || m == 0 && (App.me.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_YES; }
  static double lum(int c) { double[] v = {Color.red(c) / 255., Color.green(c) / 255., Color.blue(c) / 255.}; for (int i = 0; i < 3; i++) v[i] = v[i] <= .03928 ? v[i] / 12.92 : Math.pow((v[i] + .055) / 1.055, 2.4); return .2126 * v[0] + .7152 * v[1] + .0722 * v[2]; }
  static double contrast(int a, int b) { double x = lum(a), y = lum(b); return (Math.max(x, y) + .05) / (Math.min(x, y) + .05); }
  /** The main color, moved toward black or white until it can be read on this background. */
  static int readable(int c, int bg) { int to = lum(bg) > .4 ? 0 : 255; for (int i = 0; i < 20 && contrast(c, bg) < 4.6; i++) c = Color.rgb(Color.red(c) + (to - Color.red(c)) / 8, Color.green(c) + (to - Color.green(c)) / 8, Color.blue(c) + (to - Color.blue(c)) / 8); return c; }
  static void colors() {
    boolean l = light(); U.BOLT = App.prefs.getInt("theme", 0) == 3 ? App.prefs.getInt("ccolor", YELLOW) | 0xFF000000 : YELLOW; U.ON = contrast(U.BOLT, 0xFF121212) >= contrast(U.BOLT, -1) ? 0xFF121212 : -1;
    U.BG = l ? 0xFFFFFFFF : 0xFF121212; U.CARD = l ? 0xFFF4F4F0 : 0xFF1E1E1E; U.CHIP = l ? 0xFFE8E8E2 : 0xFF2A2A2A; U.LINE = l ? 0xFFD0D0C8 : 0xFF333333; U.TEXT = l ? 0xFF16160F : 0xFFF5F5F0; U.DIM = l ? 0xFF5C5C54 : 0xFFA8A8A0; U.HI = readable(U.BOLT, l ? U.CHIP : U.CARD); U.GLOW = readable(U.BOLT, 0xFF121212);
  }
  static String stamp() { return ctx().getResources().getConfiguration().getLocales() + "|" + light() + "|" + App.prefs.getInt("theme", 0) + "|" + App.prefs.getInt("ccolor", 0); }
}
