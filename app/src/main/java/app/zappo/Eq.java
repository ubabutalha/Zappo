package app.zappo;
import android.app.*; import android.media.audiofx.*; import android.view.*; import android.widget.*;
import java.util.*;

/** Equalizer, bass and extra loudness for one audio session; settings are shared by music and video. */
class Eq {
  static final List<Eq> live = new ArrayList<>(); Equalizer eq; BassBoost bass; Virtualizer wide; LoudnessEnhancer loud;
  Eq(int session) { try { eq = new Equalizer(0, session); } catch (Throwable e) { } try { bass = new BassBoost(0, session); } catch (Throwable e) { } try { wide = new Virtualizer(0, session); } catch (Throwable e) { } try { loud = new LoudnessEnhancer(session); } catch (Throwable e) { } live.add(this); apply(); }
  void apply() {
    boolean on = App.prefs.getBoolean("eq", false);
    try { if (eq != null) { short[] r = eq.getBandLevelRange(); for (short b = 0; b < eq.getNumberOfBands(); b++) eq.setBandLevel(b, (short) Math.max(r[0], Math.min(r[1], App.prefs.getInt("eq" + b, 0)))); eq.setEnabled(on); } } catch (Throwable e) { }
    try { if (bass != null) { bass.setStrength((short) App.prefs.getInt("bass", 0)); bass.setEnabled(App.prefs.getInt("bass", 0) > 0); } } catch (Throwable e) { }
    try { if (wide != null) { wide.setStrength((short) App.prefs.getInt("wide", 0)); wide.setEnabled(App.prefs.getInt("wide", 0) > 0); } } catch (Throwable e) { }
    try { int b = App.prefs.getInt("boost", 0); if (loud != null) { loud.setTargetGain(b * 12); loud.setEnabled(b > 0); } } catch (Throwable e) { }
  }
  static void boost(int percent) { App.prefs.edit().putInt("boost", Math.max(0, Math.min(100, percent))).apply(); all(); }
  static void boostRow(Activity a, LinearLayout l) { TextView t = U.text(a, "", 16, U.TEXT); java.util.function.IntConsumer f = v -> t.setText(T.s(R.string.boost) + ": +" + v + "%"); f.accept(App.prefs.getInt("boost", 0)); l.addView(t); LinearLayout r = U.row(a); SeekBar s = U.slider(a, 100, App.prefs.getInt("boost", 0), v -> { boost(v); f.accept(v); }); java.util.function.IntConsumer step = d -> { int v = Math.max(0, Math.min(100, s.getProgress() + d)); s.setProgress(v); boost(v); f.accept(v); }; TextView m = U.pill(a, "−", false), p = U.pill(a, "+", false); m.setOnClickListener(v -> step.accept(-10)); p.setOnClickListener(v -> step.accept(10)); r.addView(m, U.lp(U.dp(48), U.dp(44), 0)); r.addView(s, U.lp(0, U.dp(44), 1)); r.addView(p, U.lp(U.dp(48), U.dp(44), 0)); l.addView(r, U.wide()); }
  static void effects(Activity a) { LinearLayout l = U.col(a); l.setPaddingRelative(U.dp(22), 0, U.dp(22), U.dp(12)); boostRow(a, l); add(a, l, T.s(R.string.bass), U.slider(a, 1000, App.prefs.getInt("bass", 0), v -> { App.prefs.edit().putInt("bass", v).apply(); all(); })); add(a, l, T.s(R.string.surround), U.slider(a, 1000, App.prefs.getInt("wide", 0), v -> { App.prefs.edit().putInt("wide", v).apply(); all(); })); U.sheet(a, T.s(R.string.effects), l); }
  void release() { live.remove(this); try { if (eq != null) eq.release(); } catch (Throwable e) { } try { if (bass != null) bass.release(); } catch (Throwable e) { } try { if (wide != null) wide.release(); } catch (Throwable e) { } try { if (loud != null) loud.release(); } catch (Throwable e) { } }
  static void all() { for (Eq e : live) e.apply(); }
  static final int[] NAMES = {R.string.flat, R.string.bass, R.string.vocal, R.string.rock, R.string.pop, R.string.treble};
  static final int[][] P = {{0, 0, 0, 0, 0}, {800, 550, 0, 0, 100}, {-200, 100, 600, 450, 0}, {500, 250, -150, 300, 550}, {-100, 250, 500, 250, -100}, {0, 0, 100, 550, 800}};
  static void show(Activity a) {
    Eq e = live.isEmpty() ? null : live.get(live.size() - 1); if (e == null || e.eq == null) { U.toast(T.s(R.string.eq_first)); return; }
    try {
      LinearLayout l = U.col(a); l.setPaddingRelative(U.dp(18), 0, U.dp(18), U.dp(8)); int n = e.eq.getNumberOfBands(); short[] r = e.eq.getBandLevelRange(); SeekBar[] bars = new SeekBar[n];
      Switch sw = new Switch(a); sw.setText(T.s(R.string.on)); sw.setTextSize(16); sw.setTextColor(U.TEXT); sw.setMinHeight(U.dp(48)); sw.setChecked(App.prefs.getBoolean("eq", false)); sw.setOnCheckedChangeListener((b, on) -> { App.prefs.edit().putBoolean("eq", on).apply(); all(); }); l.addView(sw, U.wide());
      HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); LinearLayout ch = U.row(a); hs.addView(ch); l.addView(hs, U.wide());
      for (int i = 0; i < NAMES.length; i++) { int k = i; TextView t = U.pill(a, T.s(NAMES[i]), false); LinearLayout.LayoutParams p = U.lp(-2, U.dp(42), 0); p.setMarginEnd(U.dp(8)); ch.addView(t, p);
        t.setOnClickListener(v -> { android.content.SharedPreferences.Editor ed = App.prefs.edit(); for (int b = 0; b < n; b++) { int lv = P[k][Math.min(4, b * 5 / n)]; ed.putInt("eq" + b, lv); bars[b].setProgress(lv - r[0]); } ed.apply(); if (sw.isChecked()) all(); else sw.setChecked(true); }); }
      for (short b = 0; b < n; b++) { int k = b; int hz = e.eq.getCenterFreq(b) / 1000; bars[b] = U.slider(a, r[1] - r[0], App.prefs.getInt("eq" + b, 0) - r[0], v -> { App.prefs.edit().putInt("eq" + k, v + r[0]).apply(); all(); }); add(a, l, hz >= 1000 ? hz / 1000 + " kHz" : hz + " Hz", bars[b]); }
      add(a, l, T.s(R.string.bass), U.slider(a, 1000, App.prefs.getInt("bass", 0), v -> { App.prefs.edit().putInt("bass", v).apply(); all(); }));
      U.sheet(a, T.s(R.string.eq), l);
    } catch (Throwable x) { U.toast(T.s(R.string.eq_no)); }
  }
  static void add(Activity a, LinearLayout l, String n, View s) { LinearLayout r = U.row(a); r.addView(U.text(a, n, 14, U.DIM), U.lp(U.dp(84), -2, 0)); r.addView(s, U.lp(0, U.dp(44), 1)); l.addView(r, U.wide()); }
}
