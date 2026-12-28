package app.zappo;
import android.app.*; import android.content.SharedPreferences; import android.graphics.*; import android.media.audiofx.*; import android.os.Build; import android.view.*; import android.widget.*;
import java.util.*; import org.json.*;

/** Ten-band equalizer, bass, treble, surround and loudness for one audio session. Music and video share the settings. */
class Eq {
  static final int N = 10, MAX = 120; static final int[] HZ = {31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000};
  static final List<Eq> live = new ArrayList<>(); DynamicsProcessing ten; Equalizer eq; BassBoost bass; Virtualizer wide; LoudnessEnhancer loud;
  Eq(int session) {
    if (Build.VERSION.SDK_INT >= 28) try { ten = new DynamicsProcessing(0, session, new DynamicsProcessing.Config.Builder(DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION, 2, true, N, false, 0, false, 0, true).build()); } catch (Throwable e) { ten = null; }
    if (ten == null) try { eq = new Equalizer(0, session); } catch (Throwable e) { }
    try { bass = new BassBoost(0, session); } catch (Throwable e) { } try { wide = new Virtualizer(0, session); } catch (Throwable e) { } try { loud = new LoudnessEnhancer(session); } catch (Throwable e) { } live.add(this); apply();
  }
  /** Gain of a band in tenths of a decibel, with the treble slider added to the high bands. */
  static int band(int i) { return App.prefs.getInt("g" + i, 0); }
  static int total(int i) { int t = App.prefs.getInt("treble", 0); return (App.prefs.getBoolean("eq", false) ? band(i) : 0) + (i >= 7 ? t * (i - 6) / 30 : 0); }
  static int at(double hz) { if (hz <= HZ[0]) return total(0); for (int i = 1; i < N; i++) if (hz <= HZ[i]) { double k = Math.log(hz / HZ[i - 1]) / Math.log((double) HZ[i] / HZ[i - 1]); return (int) (total(i - 1) + k * (total(i) - total(i - 1))); } return total(N - 1); }
  void apply() {
    boolean on = App.prefs.getBoolean("eq", false) || App.prefs.getInt("treble", 0) > 0;
    if (Build.VERSION.SDK_INT >= 28) try { if (ten != null) { DynamicsProcessing.Eq q = new DynamicsProcessing.Eq(true, true, N); for (int i = 0; i < N; i++) q.setBand(i, new DynamicsProcessing.EqBand(true, i == N - 1 ? 20000 : (float) Math.sqrt((double) HZ[i] * HZ[i + 1]), total(i) / 10f)); ten.setPreEqAllChannelsTo(q); ten.setEnabled(on); } } catch (Throwable e) { }
    try { if (eq != null) { short[] r = eq.getBandLevelRange(); for (short b = 0; b < eq.getNumberOfBands(); b++) eq.setBandLevel(b, (short) Math.max(r[0], Math.min(r[1], at(eq.getCenterFreq(b) / 1000.) * 10))); eq.setEnabled(on); } } catch (Throwable e) { }
    try { if (bass != null) { bass.setStrength((short) App.prefs.getInt("bass", 0)); bass.setEnabled(App.prefs.getInt("bass", 0) > 0); } } catch (Throwable e) { }
    try { if (wide != null) { wide.setStrength((short) App.prefs.getInt("wide", 0)); wide.setEnabled(App.prefs.getInt("wide", 0) > 0); } } catch (Throwable e) { }
    try { int b = App.prefs.getInt("boost", 0); if (loud != null) { loud.setTargetGain(b * 12); loud.setEnabled(b > 0); } } catch (Throwable e) { }
  }
  void release() { live.remove(this); for (AudioEffect f : new AudioEffect[]{ten, eq, bass, wide, loud}) try { if (f != null) f.release(); } catch (Throwable e) { } }
  static void all() { for (Eq e : live) e.apply(); }
  static void boost(int percent) { App.prefs.edit().putInt("boost", Math.max(0, Math.min(100, percent))).apply(); all(); }
  static void boostRow(Activity a, LinearLayout l) { TextView t = U.text(a, "", 16, U.TEXT); java.util.function.IntConsumer f = v -> t.setText(T.s(R.string.boost) + ": +" + v + "%"); f.accept(App.prefs.getInt("boost", 0)); l.addView(t); LinearLayout r = U.row(a); SeekBar s = U.slider(a, 100, App.prefs.getInt("boost", 0), v -> { boost(v); f.accept(v); }); java.util.function.IntConsumer step = d -> { int v = Math.max(0, Math.min(100, s.getProgress() + d)); s.setProgress(v); boost(v); f.accept(v); }; TextView m = U.pill(a, "−", false), p = U.pill(a, "+", false); m.setOnClickListener(v -> step.accept(-10)); p.setOnClickListener(v -> step.accept(10)); r.addView(m, U.lp(U.dp(48), U.dp(44), 0)); r.addView(s, U.lp(0, U.dp(44), 1)); r.addView(p, U.lp(U.dp(48), U.dp(44), 0)); l.addView(r, U.wide()); }
  static List<SeekBar> knobs(Activity a, LinearLayout l) { List<SeekBar> r = new ArrayList<>(); int[] n = {R.string.bass, R.string.treble, R.string.surround}; String[] k = {"bass", "treble", "wide"}; for (int i = 0; i < 3; i++) { String key = k[i]; SeekBar s = U.slider(a, 1000, App.prefs.getInt(key, 0), v -> { App.prefs.edit().putInt(key, v).apply(); all(); }); r.add(s); add(a, l, T.s(n[i]), s); } return r; }
  static void effects(Activity a) { LinearLayout l = U.col(a); l.setPaddingRelative(U.dp(22), 0, U.dp(22), U.dp(12)); boostRow(a, l); knobs(a, l); U.sheet(a, T.s(R.string.effects), l); }
  static void add(Activity a, LinearLayout l, String n, View s) { LinearLayout r = U.row(a); r.addView(U.text(a, n, 14, U.DIM), U.lp(U.dp(84), -2, 0)); r.addView(s, U.lp(0, U.dp(44), 1)); l.addView(r, U.wide()); }

  static final int[] NAMES = {R.string.flat, R.string.bass, R.string.vocal, R.string.rock, R.string.pop, R.string.dance, R.string.jazz, R.string.classical, R.string.hiphop, R.string.electronic, R.string.treble};
  static final int[][] P = {{0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, {75, 70, 55, 30, 5, 0, 0, 0, 5, 10}, {-30, -25, -10, 10, 35, 50, 50, 35, 10, 0}, {50, 40, 25, 5, -15, -10, 15, 35, 45, 50}, {-15, -5, 10, 30, 45, 40, 20, 0, -10, -15}, {60, 65, 45, 10, -10, -15, 0, 25, 40, 35}, {35, 25, 10, 20, -15, -10, 5, 20, 30, 40}, {40, 30, 20, 10, -5, -5, 0, 20, 30, 40}, {65, 60, 25, 35, -10, -10, 15, 5, 20, 30}, {55, 50, 20, 0, -20, 15, 10, 20, 45, 55}, {0, 0, 0, 0, 0, 5, 25, 50, 70, 75}};
  static JSONObject mine() { try { return new JSONObject(App.prefs.getString("eqmine", "{}")); } catch (JSONException e) { return new JSONObject(); } }
  static int[] now() { int[] g = new int[N]; for (int i = 0; i < N; i++) g[i] = band(i); return g; }
  static void set(int[] g) { SharedPreferences.Editor e = App.prefs.edit().putBoolean("eq", true); for (int i = 0; i < N; i++) e.putInt("g" + i, g[i]); e.apply(); all(); }

  static void show(Activity a) {
    LinearLayout l = U.col(a); l.setPaddingRelative(U.dp(18), 0, U.dp(18), U.dp(8)); Switch sw = new Switch(a); sw.setText(T.s(R.string.on)); sw.setTextSize(16); sw.setTextColor(U.TEXT); sw.setMinHeight(U.dp(48)); sw.setChecked(App.prefs.getBoolean("eq", false)); l.addView(sw, U.wide());
    HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); LinearLayout ch = U.row(a); hs.addView(ch); l.addView(hs, U.wide()); Curve c = new Curve(a); l.addView(c, U.lp(-1, U.dp(236), 0)); Runnable[] chips = new Runnable[1];
    chips[0] = () -> { ch.removeAllViews(); int[] g = now(); JSONObject m = mine(); List<String> n = new ArrayList<>(); List<int[]> v = new ArrayList<>(); for (Iterator<String> it = m.keys(); it.hasNext(); ) { String k = it.next(); JSONArray j = m.optJSONArray(k); int[] x = new int[N]; for (int i = 0; i < N; i++) x[i] = j == null ? 0 : j.optInt(i); n.add(k); v.add(x); } int own = n.size(); for (int i = 0; i < P.length; i++) { n.add(T.s(NAMES[i])); v.add(P[i]); }
      for (int i = 0; i < n.size(); i++) { int[] x = v.get(i); String name = n.get(i); TextView t = U.pill(a, i < own ? "★ " + name : name, Arrays.equals(g, x)); LinearLayout.LayoutParams p = U.lp(-2, U.dp(42), 0); p.setMarginEnd(U.dp(8)); t.setOnClickListener(z -> { sw.setChecked(true); set(x); c.go(x); chips[0].run(); }); if (i < own) t.setOnLongClickListener(z -> { U.confirm(a, name, T.s(R.string.remove), () -> { JSONObject o = mine(); o.remove(name); App.prefs.edit().putString("eqmine", o.toString()).apply(); chips[0].run(); }); return true; }); ch.addView(t, p); } };
    chips[0].run(); sw.setOnCheckedChangeListener((b, on) -> { App.prefs.edit().putBoolean("eq", on).apply(); all(); c.invalidate(); }); c.changed = () -> { if (!sw.isChecked()) sw.setChecked(true); all(); }; c.released = chips[0];
    LinearLayout r = U.row(a); TextView save = U.pill(a, T.s(R.string.eq_save), true), reset = U.pill(a, T.s(R.string.eq_reset), false); LinearLayout.LayoutParams p = U.lp(0, U.dp(46), 1); p.setMarginEnd(U.dp(10)); r.addView(save, p); r.addView(reset, U.lp(-2, U.dp(46), 0)); LinearLayout.LayoutParams rp = U.wide(); rp.setMargins(0, U.dp(8), 0, U.dp(8)); l.addView(r, rp);
    List<SeekBar> k = knobs(a, l); boostRow(a, l); save.setOnClickListener(v -> U.ask(a, T.s(R.string.eq_save), T.s(R.string.name), T.s(R.string.done), s -> { try { JSONObject o = mine(); JSONArray j = new JSONArray(); for (int g : now()) j.put(g); o.put(s, j); App.prefs.edit().putString("eqmine", o.toString()).apply(); chips[0].run(); hs.scrollTo(0, 0); } catch (JSONException e) { } }));
    reset.setOnClickListener(v -> { App.prefs.edit().putInt("bass", 0).putInt("treble", 0).putInt("wide", 0).apply(); for (SeekBar s : k) s.setProgress(0); set(P[0]); c.go(P[0]); chips[0].run(); }); U.sheet(a, T.s(R.string.eq), l);
  }

  /** Ten points on a curve; drag any of them up or down. */
  static class Curve extends View {
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); final Path path = new Path(), fill = new Path(); float[] v = new float[N]; int held = -1; Runnable changed, released;
    Curve(Activity a) { super(a); setLayoutDirection(LAYOUT_DIRECTION_LTR); int[] g = now(); for (int i = 0; i < N; i++) v[i] = g[i]; p.setTextAlign(Paint.Align.CENTER); setContentDescription(T.s(R.string.eq)); }
    float x(int i) { float s = getWidth() / (float) N; return s * (i + .5f); } float top() { return U.dp(30); } float bot() { return getHeight() - U.dp(30); } float y(float g) { return (top() + bot()) / 2 - g / MAX * (bot() - top()) / 2; }
    void go(int[] to) { float[] from = v.clone(); android.animation.ValueAnimator m = android.animation.ValueAnimator.ofFloat(0, 1); m.setDuration(260); m.addUpdateListener(z -> { float k = (float) z.getAnimatedValue(); for (int i = 0; i < N; i++) v[i] = from[i] + (to[i] - from[i]) * k; invalidate(); }); m.start(); }
    @Override protected void onDraw(Canvas c) {
      boolean on = App.prefs.getBoolean("eq", false); int col = on ? U.HI : U.DIM; p.setStyle(Paint.Style.FILL); p.setStrokeWidth(U.dp(1)); p.setColor(U.LINE); for (int i = 0; i < N; i++) c.drawLine(x(i), top(), x(i), bot(), p); c.drawLine(x(0), y(0), x(N - 1), y(0), p);
      path.reset(); path.moveTo(x(0), y(v[0])); for (int i = 1; i < N; i++) { float m = (x(i - 1) + x(i)) / 2; path.cubicTo(m, y(v[i - 1]), m, y(v[i]), x(i), y(v[i])); } fill.set(path); fill.lineTo(x(N - 1), bot()); fill.lineTo(x(0), bot()); fill.close(); p.setColor(col & 0x00FFFFFF | 0x30000000); c.drawPath(fill, p); p.setColor(col); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(U.dp(3)); c.drawPath(path, p); p.setStyle(Paint.Style.FILL);
      p.setTextSize(U.dp(11)); for (int i = 0; i < N; i++) { p.setColor(col); c.drawCircle(x(i), y(v[i]), U.dp(i == held ? 11 : 8), p); p.setColor(U.CARD); c.drawCircle(x(i), y(v[i]), U.dp(3), p); int g = Math.round(v[i] / 10); p.setColor(i == held ? U.HI : U.DIM); c.drawText(g > 0 ? "+" + g : "" + g, x(i), U.dp(14), p); c.drawText(HZ[i] >= 1000 ? HZ[i] / 1000 + "k" : "" + HZ[i], x(i), getHeight() - U.dp(8), p); }
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
      switch (e.getActionMasked()) { case MotionEvent.ACTION_DOWN: held = Math.max(0, Math.min(N - 1, (int) (e.getX() / getWidth() * N))); getParent().requestDisallowInterceptTouchEvent(true); case MotionEvent.ACTION_MOVE: v[held] = Math.max(-MAX, Math.min(MAX, ((top() + bot()) / 2 - e.getY()) / ((bot() - top()) / 2) * MAX)); v[held] = Math.round(v[held] / 5) * 5; App.prefs.edit().putInt("g" + held, (int) v[held]).apply(); changed.run(); invalidate(); break; case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: held = -1; invalidate(); released.run(); } return true;
    }
  }
}
