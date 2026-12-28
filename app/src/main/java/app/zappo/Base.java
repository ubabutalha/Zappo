package app.zappo;
import android.app.Activity; import android.content.Context; import android.graphics.drawable.ColorDrawable; import android.os.Bundle; import android.view.*; import android.widget.*;

/** Every screen: applies the language and theme, and redraws itself when either changes. */
class Base extends Activity {
  String stamp;
  @Override protected void attachBaseContext(Context c) { super.attachBaseContext(T.wrap(c)); }
  @Override protected void onCreate(Bundle b) {
    T.colors(); stamp = T.stamp();
    if (!(this instanceof PlayerActivity)) { setTheme(T.light() ? R.style.ZappoLight : R.style.Zappo); super.onCreate(b); Window w = getWindow(); w.setBackgroundDrawable(new ColorDrawable(U.BG)); bars(U.BOLT, U.ON != -1); } else super.onCreate(b);
  }
  void bars(int top, boolean darkIcons) { Window w = getWindow(); w.setStatusBarColor(top); w.setNavigationBarColor(U.BG); w.getDecorView().setSystemUiVisibility((darkIcons ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0) | (T.light() ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0)); }
  @Override protected void onResume() { super.onResume(); if (!(this instanceof PlayerActivity) && !T.stamp().equals(stamp)) recreate(); }

  /** Colored top bar with a back button, and an empty column under it. */
  LinearLayout page(String title, View... actions) {
    LinearLayout root = U.col(this); root.setBackgroundColor(U.BG); root.setFitsSystemWindows(true); LinearLayout h = U.row(this); h.setBackgroundColor(U.BOLT); h.setPaddingRelative(U.dp(4), U.dp(6), U.dp(8), U.dp(6)); h.addView(U.icon(this, R.drawable.ic_back, U.ON, T.s(R.string.back), this::onBackPressed));
    TextView t = U.line(U.text(this, title, 20, U.ON)); t.setTypeface(U.MED); t.setPaddingRelative(U.dp(6), 0, 0, 0); h.addView(t, U.grow()); for (View v : actions) h.addView(v); root.addView(h, U.wide()); setContentView(root); return root;
  }
  LinearLayout scroll(LinearLayout root) { ScrollView s = new ScrollView(this); LinearLayout c = U.col(this); c.setPaddingRelative(0, U.dp(6), 0, U.dp(24)); s.addView(c); root.addView(s, U.lp(-1, 0, 1)); return c; }
  /** One line in a list: optional icon, title, small text under it. */
  LinearLayout item(LinearLayout to, int icon, String title, String sub, Runnable r) {
    LinearLayout l = U.row(this); l.setMinimumHeight(U.dp(60)); l.setPaddingRelative(U.dp(20), U.dp(8), U.dp(16), U.dp(8)); if (icon != 0) { ImageView i = new ImageView(this); i.setImageResource(icon); i.setColorFilter(U.HI); LinearLayout.LayoutParams p = U.lp(U.dp(26), U.dp(26), 0); p.setMarginEnd(U.dp(18)); l.addView(i, p); }
    LinearLayout c = U.col(this); c.addView(U.text(this, title, 16, U.TEXT)); if (sub != null) { TextView s = U.text(this, sub, 14, U.DIM); s.setPadding(0, U.dp(2), 0, 0); c.addView(s); } l.addView(c, U.grow()); if (r != null) { l.setBackground(U.press(null, 0)); l.setOnClickListener(v -> r.run()); } to.addView(l, U.wide()); return l;
  }
  void toggle(LinearLayout to, String title, String key, boolean def, Runnable after) { Switch s = new Switch(this); s.setChecked(App.prefs.getBoolean(key, def)); s.setClickable(false); s.setFocusable(false); LinearLayout l = item(to, 0, title, null, () -> { s.toggle(); App.prefs.edit().putBoolean(key, s.isChecked()).apply(); if (after != null) after.run(); }); l.setContentDescription(title); l.addView(s); }
}
