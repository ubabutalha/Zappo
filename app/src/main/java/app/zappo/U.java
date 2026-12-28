package app.zappo;
import android.app.*; import android.content.Context; import android.content.res.ColorStateList; import android.graphics.*; import android.graphics.drawable.*; import android.view.*; import android.widget.*;
import java.util.Locale; import java.util.function.*;

class U {
  static final int BOLT = 0xFFFFE21A, INK = 0xFF121212, CARD = 0xFF1E1E1E, LINE = 0xFF333333, TEXT = 0xFFF5F5F0, DIM = 0xFFA8A8A0;
  static final Typeface MED = Typeface.create("sans-serif-medium", 0), BLACK = Typeface.create("sans-serif-black", 0);
  static int dp(float v) { return Math.round(v * App.me.getResources().getDisplayMetrics().density); }
  static String time(long ms) { long s = Math.max(0, ms) / 1000; return s >= 3600 ? String.format(Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format(Locale.US, "%d:%02d", s / 60, s % 60); }
  static String size(long b) { return b > 1 << 30 ? String.format(Locale.US, "%.2f GB", b / 1073741824.0) : String.format(Locale.US, "%.1f MB", b / 1048576.0); }
  static TextView text(Context c, String s, float sp, int col) { TextView t = new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(col); return t; }
  static TextView line(TextView t) { t.setSingleLine(); t.setEllipsize(android.text.TextUtils.TruncateAt.END); return t; }
  static GradientDrawable box(int col, float r) { GradientDrawable g = new GradientDrawable(); g.setColor(col); g.setCornerRadius(dp(r)); return g; }
  static Drawable press(Drawable bg, float r) { return new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF), bg, box(-1, r)); }
  static ImageView icon(Context c, int res, int col, String label, Runnable r) {
    ImageView v = new ImageView(c); v.setImageResource(res); v.setColorFilter(col); v.setScaleType(ImageView.ScaleType.CENTER_INSIDE); v.setContentDescription(label);
    int p = dp(12); v.setPadding(p, p, p, p); v.setBackground(new RippleDrawable(ColorStateList.valueOf(col & 0x00FFFFFF | 0x40000000), null, box(-1, 24)));
    v.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48))); if (r != null) v.setOnClickListener(x -> r.run()); return v;
  }
  static LinearLayout row(Context c) { LinearLayout l = new LinearLayout(c); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
  static LinearLayout col(Context c) { LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
  static LinearLayout.LayoutParams lp(int w, int h, float wt) { return new LinearLayout.LayoutParams(w, h, wt); }
  static LinearLayout.LayoutParams wide() { return lp(-1, -2, 0); }
  static LinearLayout.LayoutParams grow() { return lp(0, -2, 1); }
  static void tint(SeekBar s) { s.setProgressTintList(ColorStateList.valueOf(BOLT)); s.setThumbTintList(ColorStateList.valueOf(BOLT)); s.setProgressBackgroundTintList(ColorStateList.valueOf(0x99FFFFFF)); s.setSplitTrack(false); }
  static SeekBar slider(Context c, int max, int val, IntConsumer f) {
    SeekBar s = new SeekBar(c); s.setMax(max); s.setProgress(val); tint(s); s.setMinimumHeight(dp(44));
    s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { public void onProgressChanged(SeekBar b, int p, boolean u) { if (u) f.accept(p); } public void onStartTrackingTouch(SeekBar b) { } public void onStopTrackingTouch(SeekBar b) { } }); return s;
  }
  static void toast(String s) { Toast.makeText(App.me, s, Toast.LENGTH_SHORT).show(); }
  static Dialog sheet(Activity a, String title, View body) {
    Dialog d = new Dialog(a, android.R.style.Theme_Material_NoActionBar); LinearLayout l = col(a); l.setPadding(0, dp(18), 0, dp(12));
    GradientDrawable g = box(CARD, 0); float r = dp(20); g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0}); l.setBackground(g);
    TextView t = line(text(a, title, 18, TEXT)); t.setTypeface(MED); t.setPadding(dp(22), 0, dp(22), dp(10)); l.addView(t);
    ScrollView s = new ScrollView(a); s.addView(body); l.addView(s, lp(-1, -2, 1)); d.setContentView(l);
    Window w = d.getWindow(); w.setBackgroundDrawable(new ColorDrawable(0)); Point p = new Point(); a.getWindowManager().getDefaultDisplay().getRealSize(p);
    w.setLayout(Math.min(p.x, dp(460)), -2); w.setGravity(Gravity.BOTTOM); w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND); w.setDimAmount(.5f); w.setWindowAnimations(android.R.style.Animation_InputMethod);
    int max = (int) (p.y * .85); l.addOnLayoutChangeListener((v, x1, y1, x2, y2, a1, b1, a2, b2) -> { if (y2 - y1 > max) w.setLayout(Math.min(p.x, dp(460)), max); });
    if (a instanceof PlayerActivity) { w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE); d.setOnShowListener(x -> { ((PlayerActivity) a).immersive(); w.getDecorView().setSystemUiVisibility(PlayerActivity.UI); w.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE); }); }
    d.setCanceledOnTouchOutside(true); d.show(); return d;
  }
  static void choose(Activity a, String title, String[] names, int sel, IntConsumer f) {
    LinearLayout l = col(a); Dialog[] d = new Dialog[1];
    for (int i = 0; i < names.length; i++) { int k = i; TextView t = text(a, names[i], 16, i == sel ? BOLT : TEXT); if (i == sel) t.setTypeface(MED); t.setGravity(Gravity.CENTER_VERTICAL); t.setMinHeight(dp(50)); t.setPadding(dp(22), dp(6), dp(22), dp(6)); t.setBackground(press(null, 0)); t.setOnClickListener(v -> { d[0].dismiss(); f.accept(k); }); l.addView(t, wide()); }
    d[0] = sheet(a, title, l);
  }
  static void ask(Activity a, String title, String hint, String ok, Consumer<String> f) {
    LinearLayout l = col(a); l.setPadding(dp(22), 0, dp(22), dp(8)); EditText e = new EditText(a); e.setHint(hint); e.setTextColor(TEXT); e.setHintTextColor(DIM); e.setSingleLine(); l.addView(e, wide());
    TextView b = pill(a, ok, true); LinearLayout.LayoutParams p = lp(-1, dp(48), 0); p.topMargin = dp(12); l.addView(b, p); Dialog d = sheet(a, title, l);
    b.setOnClickListener(v -> { String s = e.getText().toString().trim(); if (!s.isEmpty()) { d.dismiss(); f.accept(s); } }); e.requestFocus(); d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  }
  static TextView pill(Context c, String s, boolean on) { TextView t = text(c, s, 14, on ? INK : TEXT); t.setTypeface(MED); t.setGravity(Gravity.CENTER); t.setPadding(dp(16), 0, dp(16), 0); t.setMinHeight(dp(40)); t.setBackground(press(box(on ? BOLT : 0xFF2A2A2A, 20), 20)); return t; }
  static void speed(Activity a, float cur, Consumer<Float> f) {
    LinearLayout l = col(a); l.setPadding(dp(18), 0, dp(18), dp(8)); TextView v = text(a, cur + "x", 30, BOLT); v.setTypeface(BLACK); v.setGravity(Gravity.CENTER); l.addView(v, wide());
    SeekBar s = slider(a, 75, Math.round((cur - .25f) / .05f), p -> { float x = Math.round((.25f + p * .05f) * 100) / 100f; v.setText(x + "x"); f.accept(x); }); l.addView(s, wide());
    LinearLayout r = row(a); for (float x : new float[]{.5f, 1, 1.25f, 1.5f, 2}) { TextView t = pill(a, x == 1 ? "1x" : x == 2 ? "2x" : x + "x", x == 1); t.setPadding(0, 0, 0, 0); LinearLayout.LayoutParams p = lp(0, dp(42), 1); p.setMargins(dp(3), dp(6), dp(3), 0); t.setOnClickListener(q -> { s.setProgress(Math.round((x - .25f) / .05f)); v.setText(x + "x"); f.accept(x); }); r.addView(t, p); } l.addView(r); sheet(a, "প্লে স্পিড", l);
  }
  static void sleep(Activity a) {
    int[] m = {0, 10, 15, 30, 45, 60, 90}; String[] n = new String[m.length]; for (int i = 0; i < n.length; i++) n[i] = m[i] == 0 ? "বন্ধ" : m[i] + " মিনিট পর থামবে";
    long left = App.sleepAt - android.os.SystemClock.elapsedRealtime(); choose(a, App.sleepAt > 0 ? "স্লিপ টাইমার · বাকি " + time(left) : "স্লিপ টাইমার", n, App.sleepAt > 0 ? -1 : 0, i -> { App.sleep(m[i]); toast(m[i] == 0 ? "স্লিপ টাইমার বন্ধ" : m[i] + " মিনিট পর থামবে"); });
  }
}
