package app.zappo;
import android.app.Dialog; import android.content.Intent; import android.os.Bundle; import android.view.*; import android.widget.*;
import java.util.*;

/** Shows the recycle bin, or the locked folder when started with lock=true. */
public class FilesActivity extends Base {
  boolean lock, open, keep; List<Item> items = new ArrayList<>(); final Set<Item> sel = new HashSet<>(); ListView list; TextView empty, all, restore, erase; LinearLayout bar, root; List<String> copies = new ArrayList<>(); boolean picking; static List<Item> incoming;
  @Override protected void onCreate(Bundle b) { super.onCreate(b); lock = getIntent().getBooleanExtra("lock", false); if (lock) { getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); pin(); } else show(); }
  void show() {
    open = true; root = lock ? page(T.s(R.string.locked), U.icon(this, R.drawable.ic_plus, U.ON, T.s(R.string.add), this::pick), U.icon(this, R.drawable.ic_lock, U.ON, T.s(R.string.pin_change), () -> newPin(null))) : page(T.s(R.string.bin));
    LinearLayout top = U.row(this); top.setPaddingRelative(U.dp(16), U.dp(8), U.dp(16), U.dp(4)); all = U.pill(this, T.s(R.string.select_all), false); all.setOnClickListener(v -> { if (sel.size() == items.size()) sel.clear(); else sel.addAll(items); mark(); }); top.addView(all, U.lp(-2, U.dp(44), 0)); root.addView(top);
    FrameLayout f = new FrameLayout(this); list = new ListView(this); list.setDivider(null); list.setSelector(new android.graphics.drawable.ColorDrawable(0)); list.setAdapter(ad); f.addView(list); empty = U.text(this, T.s(lock ? R.string.lock_empty : R.string.bin_empty), 16, U.DIM); empty.setGravity(Gravity.CENTER); f.addView(empty); root.addView(f, U.lp(-1, 0, 1));
    bar = U.row(this); bar.setBackgroundColor(U.CARD); bar.setPaddingRelative(U.dp(16), U.dp(10), U.dp(16), U.dp(10)); restore = U.pill(this, T.s(R.string.restore), true); erase = U.pill(this, T.s(R.string.delete_forever), false); LinearLayout.LayoutParams p = U.lp(0, U.dp(48), 1); p.setMarginEnd(U.dp(10)); bar.addView(restore, p); bar.addView(erase, U.lp(0, U.dp(48), 1)); root.addView(bar, U.wide());
    restore.setOnClickListener(v -> act(true)); erase.setOnClickListener(v -> U.confirm(this, T.s(R.string.delete_n_ask), T.s(R.string.delete_forever), () -> act(false))); load(); if (incoming != null) { List<Item> l = incoming; incoming = null; lockAll(l); }
  }
  void load() { sel.clear(); App.io.execute(() -> { List<Item> l = lock ? Files.locked() : Files.bin(); App.ui.post(() -> { items = l; if (list != null) mark(); }); }); }
  void mark() { empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE); all.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE); all.setText(sel.isEmpty() ? T.s(R.string.select_all) : T.s(R.string.selected, sel.size())); bar.setVisibility(sel.isEmpty() ? View.GONE : View.VISIBLE); ad.notifyDataSetChanged(); }
  void act(boolean back) {
    List<Item> l = new ArrayList<>(sel);
    if (!lock) { try { if (back ? Files.restore(this, l, 1) : Files.erase(this, l, 2)) { if (back) U.toast(T.s(R.string.restored)); load(); } } catch (Exception e) { U.toast(T.s(back ? R.string.move_fail : R.string.delete_fail)); load(); } return; }
    Dialog d = busy(); App.io.execute(() -> { boolean bad = false; for (Item i : l) try { if (back) Files.release(i); else Files.unlockDrop(i.uri.getPath()); } catch (Exception e) { bad = true; } boolean x = bad; App.ui.post(() -> { end(d); U.toast(T.s(x ? R.string.move_fail : back ? R.string.restored : R.string.deleted)); load(); }); });
  }
  void end(Dialog d) { if (!isDestroyed()) d.dismiss(); }
  Dialog busy() { ProgressBar p = new ProgressBar(this); p.setPadding(0, U.dp(10), 0, U.dp(20)); Dialog d = U.sheet(this, T.s(R.string.moving), p); d.setCancelable(false); return d; }
  void pick() { List<Item> src = new ArrayList<>(Library.videos); src.addAll(Library.songs); String[] n = new String[src.size()]; for (int i = 0; i < n.length; i++) n[i] = src.get(i).title; boolean[] on = new boolean[n.length]; U.multi(this, T.s(R.string.lock_add), n, on, T.s(R.string.lock_add), () -> { List<Item> l = new ArrayList<>(); for (int i = 0; i < on.length; i++) if (on[i]) l.add(src.get(i)); if (!l.isEmpty()) lockAll(l); }); }
  void lockAll(List<Item> l) {
    Dialog d = busy(); copies.clear(); App.io.execute(() -> { List<Item> ok = new ArrayList<>(); for (Item i : l) try { copies.add(Files.lock(i)); ok.add(i); } catch (Exception e) { android.util.Log.w("zappo", e); } App.ui.post(() -> { end(d); if (ok.size() < l.size()) U.toast(T.s(R.string.move_fail)); if (ok.isEmpty()) { load(); return; }
      try { if (Files.NEW) { keep = true; Files.ask(this, android.provider.MediaStore.createDeleteRequest(getContentResolver(), Files.uris(ok)), 3); } else { for (int k = 0; k < ok.size(); k++) { String p = Files.path(ok.get(k).uri); if (p == null || !new java.io.File(p).delete()) { Files.unlockDrop(copies.get(k)); U.toast(T.s(R.string.move_fail)); } else getContentResolver().delete(ok.get(k).uri, null, null); } load(); } } catch (Exception e) { undo(); } }); });
  }
  void undo() { for (String p : copies) Files.unlockDrop(p); copies.clear(); load(); }
  @Override protected void onActivityResult(int r, int c, Intent i) { keep = false; if (r == 3) { if (c != RESULT_OK) undo(); else { copies.clear(); load(); } return; } if (c == RESULT_OK) { U.toast(T.s(r == 1 ? R.string.restored : R.string.deleted)); load(); } }
  @Override protected void onStop() { super.onStop(); if (lock && !keep && !isChangingConfigurations()) finish(); }
  @Override protected void onStart() { super.onStart(); keep = false; if (open) load(); }

  // ---- PIN ----
  void pin() { page(T.s(R.string.locked)); if (!Files.hasPin()) U.note(this, T.s(R.string.locked), T.s(R.string.lock_warn), T.s(R.string.go_on), () -> newPin(this::show)); else ask(T.s(R.string.pin_enter), p -> { App.io.execute(() -> { int x; try { x = Files.tryPin(p); } catch (Exception e) { x = 1; } int y = x; App.ui.post(() -> { if (isDestroyed()) return; if (y == 0) show(); else { U.toast(T.s(y == 2 ? R.string.pin_wait : R.string.pin_wrong)); pin(); } }); }); }); }
  void newPin(Runnable next) { ask(T.s(R.string.pin_new), p -> { if (p.length() < 4) { U.toast(T.s(R.string.pin_new)); newPin(next); return; } ask(T.s(R.string.pin_again), q -> { if (!p.equals(q)) { U.toast(T.s(R.string.pin_wrong)); newPin(next); return; } App.io.execute(() -> { try { Files.setPin(p); } catch (Exception e) { } App.ui.post(() -> { if (next != null && !isDestroyed()) next.run(); else U.toast(T.s(R.string.done)); }); }); }); }); }
  void ask(String title, java.util.function.Consumer<String> f) {
    LinearLayout l = U.col(this); l.setPaddingRelative(U.dp(22), 0, U.dp(22), U.dp(8)); EditText e = new EditText(this); e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD); e.setTextSize(28); e.setGravity(Gravity.CENTER); e.setTextColor(U.TEXT); e.setContentDescription(title); l.addView(e, U.wide()); TextView b = U.pill(this, T.s(R.string.go_on), true); LinearLayout.LayoutParams p = U.lp(-1, U.dp(48), 0); p.topMargin = U.dp(14); l.addView(b, p); boolean[] ok = {false};
    Dialog d = U.sheet(this, title, l); b.setOnClickListener(v -> { if (e.length() == 0) return; ok[0] = true; d.dismiss(); f.accept(e.getText().toString()); }); d.setOnDismissListener(x -> { if (!ok[0] && !open) finish(); }); e.requestFocus(); d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  }
  final BaseAdapter ad = new BaseAdapter() {
    public int getCount() { return items.size(); } public Object getItem(int p) { return items.get(p); } public long getItemId(int p) { return p; }
    public View getView(int p, View v, ViewGroup g) {
      LinearLayout r = (LinearLayout) v; if (r == null) { r = U.row(FilesActivity.this); r.setPaddingRelative(U.dp(6), U.dp(6), U.dp(16), U.dp(6)); r.setBackground(U.press(null, 0)); r.addView(U.icon(FilesActivity.this, R.drawable.ic_uncheck, U.HI, T.s(R.string.select_all), null)); ImageView i = new ImageView(FilesActivity.this); i.setScaleType(ImageView.ScaleType.CENTER_CROP); i.setBackground(U.box(U.CHIP, 10)); i.setClipToOutline(true); r.addView(i, U.lp(U.dp(84), U.dp(52), 0)); LinearLayout c = U.col(FilesActivity.this); c.setPaddingRelative(U.dp(14), 0, 0, 0); TextView a = U.text(FilesActivity.this, "", 16, U.TEXT); a.setMaxLines(2); c.addView(a); c.addView(U.text(FilesActivity.this, "", 13, U.DIM)); r.addView(c, U.grow()); }
      Item i = items.get(p); boolean on = sel.contains(i); ImageView cb = (ImageView) r.getChildAt(0); cb.setImageResource(on ? R.drawable.ic_check : R.drawable.ic_uncheck); cb.setContentDescription(i.title); Runnable t = () -> { if (!sel.remove(i)) sel.add(i); mark(); }; cb.setOnClickListener(x -> t.run()); Thumbs.into((ImageView) r.getChildAt(1), i, 256); LinearLayout c = (LinearLayout) r.getChildAt(2); ((TextView) c.getChildAt(0)).setText(i.title); ((TextView) c.getChildAt(1)).setText(T.s(i.video ? R.string.videos : R.string.music) + " · " + U.time(i.dur) + " · " + U.size(i.size));
      r.setOnClickListener(x -> { if (!lock || !sel.isEmpty()) { t.run(); return; } keep = true; List<Item> q = new ArrayList<>(); for (Item z : items) if (z.video == i.video) q.add(z); if (i.video) PlayerActivity.start(FilesActivity.this, q, q.indexOf(i)); else { MusicService.play(q, q.indexOf(i), 0, null); startActivity(new Intent(FilesActivity.this, NowPlayingActivity.class)); } }); r.setOnLongClickListener(x -> { t.run(); return true; }); return r;
    }
  };
}
