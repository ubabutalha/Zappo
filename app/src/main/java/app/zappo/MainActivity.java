package app.zappo;
import android.Manifest; import android.app.*; import android.content.*; import android.content.pm.PackageManager; import android.database.ContentObserver; import android.graphics.drawable.ClipDrawable; import android.net.Uri; import android.os.*; import android.provider.*; import android.view.*; import android.view.inputmethod.InputMethodManager; import android.widget.*;
import androidx.media3.common.Player;
import java.util.*;

public class MainActivity extends Base {
  static final int[] VT = {R.string.folders, R.string.all_videos, R.string.unfinished, R.string.playlists}, MT = {R.string.songs, R.string.albums, R.string.artists, R.string.favs, R.string.playlists};
  boolean lists() { return tab[music ? 1 : 0] == (music ? 4 : 3); }
  static class Group { String name, sub; List<Item> items; Group(String n, String s, List<Item> i) { name = n; sub = s; items = i; } }
  boolean music; int[] tab = {0, 0}; String open; String q = ""; boolean granted, loaded; Item deleting;
  LinearLayout chips, mini, head; TextView segV, segM, emptyT, emptyB, miniT, miniS; ImageView miniArt, miniPlay; LinearLayout empty; EditText search; ListView list; ProgressBar miniBar; final List<Object> rows = new ArrayList<>(); final Ad ad = new Ad();
  final Runnable reload = this::load;
  final ContentObserver obs = new ContentObserver(App.ui) { @Override public void onChange(boolean s) { App.ui.removeCallbacks(reload); App.ui.postDelayed(reload, 800); } };
  final Player.Listener pl = new Player.Listener() { @Override public void onEvents(Player p, Player.Events e) { mini(); if (e.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) ad.notifyDataSetChanged(); } };
  final Runnable tick = new Runnable() { public void run() { if (MusicService.player != null && MusicService.player.getDuration() > 0) miniBar.setProgress((int) (1000 * MusicService.player.getCurrentPosition() / MusicService.player.getDuration())); App.ui.postDelayed(this, 1000); } };
  Player bound;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b); music = App.prefs.getBoolean("music", false); tab[0] = App.prefs.getInt("t0", 0); tab[1] = App.prefs.getInt("t1", 0);
    LinearLayout root = U.col(this); root.setBackgroundColor(U.BG); root.setFitsSystemWindows(true);
    head = U.col(this); head.setBackgroundColor(U.BOLT); head.setPaddingRelative(U.dp(16), U.dp(6), U.dp(16), U.dp(12));
    LinearLayout top = U.row(this); ImageView logo = new ImageView(this); logo.setImageResource(R.drawable.logo); top.addView(logo, U.lp(U.dp(32), U.dp(32), 0));
    TextView n = U.text(this, "Zappo", 24, U.ON); n.setTypeface(U.BLACK); n.setPaddingRelative(U.dp(8), 0, 0, 0); top.addView(n, U.grow());
    top.addView(U.icon(this, R.drawable.ic_search, U.ON, T.s(R.string.search), this::toggleSearch)); top.addView(U.icon(this, R.drawable.ic_sort, U.ON, T.s(R.string.sort), this::sort)); top.addView(U.icon(this, R.drawable.ic_more, U.ON, T.s(R.string.more), this::menu)); head.addView(top, U.wide());
    LinearLayout seg = U.row(this); seg.addView(segV = seg(T.s(R.string.videos), R.drawable.ic_video, false), U.lp(0, U.dp(48), 1)); View gap = new View(this); seg.addView(gap, U.lp(U.dp(8), 1, 0)); seg.addView(segM = seg(T.s(R.string.music), R.drawable.ic_music, true), U.lp(0, U.dp(48), 1)); LinearLayout.LayoutParams sp = U.wide(); sp.topMargin = U.dp(6); head.addView(seg, sp);
    search = new EditText(this); search.setHint(T.s(R.string.search)); search.setSingleLine(); search.setTextColor(U.ON); search.setHintTextColor(U.ON & 0x99FFFFFF); search.setBackground(U.box(U.ON & 0x33FFFFFF, 12)); search.setPaddingRelative(U.dp(14), 0, U.dp(14), 0); search.setVisibility(View.GONE); LinearLayout.LayoutParams ep = U.lp(-1, U.dp(46), 0); ep.topMargin = U.dp(8); head.addView(search, ep);
    search.addTextChangedListener(new android.text.TextWatcher() { public void beforeTextChanged(CharSequence s, int a, int c, int d) { } public void onTextChanged(CharSequence s, int a, int c, int d) { q = s.toString().trim().toLowerCase(); build(); } public void afterTextChanged(android.text.Editable e) { } });
    root.addView(head, U.wide());
    HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false); chips = U.row(this); chips.setPaddingRelative(U.dp(16), U.dp(10), U.dp(8), U.dp(8)); hs.addView(chips); root.addView(hs, U.wide());
    FrameLayout f = new FrameLayout(this); list = new ListView(this); list.setDivider(null); list.setAdapter(ad); list.setFastScrollEnabled(true); list.setSelector(new android.graphics.drawable.ColorDrawable(0)); list.setClipToPadding(false); list.setPaddingRelative(0, 0, 0, U.dp(16)); f.addView(list);
    empty = U.col(this); empty.setGravity(Gravity.CENTER); empty.setPaddingRelative(U.dp(36), 0, U.dp(36), 0); ImageView ei = new ImageView(this); ei.setImageResource(R.drawable.ic_bolt); ei.setColorFilter(U.LINE); empty.addView(ei, U.lp(U.dp(84), U.dp(84), 0)); emptyT = U.text(this, "", 16, U.DIM); emptyT.setGravity(Gravity.CENTER); emptyT.setPaddingRelative(0, U.dp(12), 0, U.dp(16)); empty.addView(emptyT); emptyB = U.pill(this, T.s(R.string.allow), true); emptyB.setOnClickListener(v -> askPerm(true)); empty.addView(emptyB, U.lp(-2, U.dp(48), 0)); f.addView(empty); root.addView(f, U.lp(-1, 0, 1));
    mini = U.col(this); mini.setBackgroundColor(U.CARD); mini.setVisibility(View.GONE); miniBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); miniBar.setMax(1000); miniBar.setProgressTintList(android.content.res.ColorStateList.valueOf(U.HI)); mini.addView(miniBar, U.lp(-1, U.dp(3), 0));
    LinearLayout mr = U.row(this); mr.setPaddingRelative(U.dp(12), U.dp(8), U.dp(4), U.dp(8)); miniArt = art(); mr.addView(miniArt, U.lp(U.dp(46), U.dp(46), 0)); LinearLayout mt = U.col(this); mt.setPaddingRelative(U.dp(12), 0, 0, 0); mt.addView(miniT = U.line(U.text(this, "", 15, U.TEXT))); mt.addView(miniS = U.line(U.text(this, "", 13, U.DIM))); mr.addView(mt, U.grow());
    mr.addView(miniPlay = U.icon(this, R.drawable.ic_play, U.HI, T.s(R.string.play_pause), () -> { Player p = MusicService.player; if (p != null) { if (p.getPlayWhenReady() && p.getPlaybackState() == Player.STATE_READY) p.pause(); else { p.prepare(); p.play(); } } })); mr.addView(U.icon(this, R.drawable.ic_next, U.TEXT, T.s(R.string.next), () -> { if (MusicService.player != null) MusicService.player.seekToNext(); })); mini.addView(mr); mr.setOnClickListener(v -> startActivity(new Intent(this, NowPlayingActivity.class))); root.addView(mini, U.wide());
    setContentView(root); build(); askPerm(false); Update.auto(this);
    getContentResolver().registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, obs); getContentResolver().registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, obs);
  }
  ImageView art() { ImageView v = new ImageView(this); v.setScaleType(ImageView.ScaleType.CENTER_CROP); v.setBackground(U.box(U.CHIP, 10)); v.setClipToOutline(true); return v; }
  TextView seg(String s, int ic, boolean m) { TextView t = U.text(this, s, 17, U.ON); t.setTypeface(U.MED); t.setGravity(Gravity.CENTER); android.graphics.drawable.Drawable d = getDrawable(ic).mutate(); d.setBounds(0, 0, U.dp(22), U.dp(22)); t.setCompoundDrawablesRelative(d, null, null, null); t.setCompoundDrawablePadding(U.dp(8)); t.addOnLayoutChangeListener((v, x1, a1, x2, a2, o1, o2, o3, o4) -> { int pad = Math.max(0, (int) (x2 - x1 - U.dp(30) - t.getPaint().measureText(s)) / 2); if (t.getPaddingStart() != pad) t.post(() -> t.setPaddingRelative(pad, 0, pad, 0)); }); t.setOnClickListener(v -> { music = m; open = null; App.prefs.edit().putBoolean("music", m).apply(); build(); list.setSelection(0); }); return t; }
  void paint(TextView t, boolean on) { t.setTextColor(on ? U.BOLT : U.ON); t.setBackground(U.press(U.box(on ? U.ON : U.ON & 0x1FFFFFFF, 14), 14)); t.getCompoundDrawablesRelative()[0].setTint(on ? U.BOLT : U.ON); t.setSelected(on); }

  void askPerm(boolean user) {
    String[] p = Build.VERSION.SDK_INT >= 33 ? new String[]{Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO} : Build.VERSION.SDK_INT >= 30 ? new String[]{Manifest.permission.READ_EXTERNAL_STORAGE} : new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE};
    granted = false; boolean all = true; for (String s : p) { boolean g = checkSelfPermission(s) == PackageManager.PERMISSION_GRANTED; granted |= g; all &= g; }
    if (granted) load(); if (all) return;
    if (user && App.prefs.getBoolean("asked", false) && !shouldShowRequestPermissionRationale(p[music && p.length > 1 && Build.VERSION.SDK_INT >= 33 ? 1 : 0])) startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    else if (user || !App.prefs.getBoolean("asked", false)) requestPermissions(p, 1);
  }
  boolean can(boolean m) { return checkSelfPermission(Build.VERSION.SDK_INT >= 33 ? m ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_MEDIA_VIDEO : Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED; }
  @Override public void onRequestPermissionsResult(int r, String[] p, int[] g) { App.prefs.edit().putBoolean("asked", true).apply(); for (int x : g) granted |= x == 0; if (granted) load(); else build(); }
  void load() { App.io.execute(() -> { List<Item> v = Library.load(App.me, true); App.ui.post(() -> { Library.videos = v; if (!music) { loaded = true; build(); } }); }); App.io.execute(() -> { List<Item> s = Library.load(App.me, false); App.ui.post(() -> { Library.songs = s; loaded = true; build(); }); }); }

  void build() {
    paint(segV, !music); paint(segM, music); int t = tab[music ? 1 : 0]; int[] names = music ? MT : VT; chips.removeAllViews();
    if (open != null) { chips.addView(U.icon(this, R.drawable.ic_back, U.TEXT, T.s(R.string.back), this::back)); TextView h = U.line(U.text(this, open, 18, U.TEXT)); h.setTypeface(U.MED); h.setMaxWidth(U.dp(280)); chips.addView(h); }
    else for (int i = 0; i < names.length; i++) { int k = i; TextView c = U.pill(this, T.s(names[i]), i == t); LinearLayout.LayoutParams p = U.lp(-2, U.dp(42), 0); p.setMarginEnd(U.dp(8)); c.setOnClickListener(v -> { tab[music ? 1 : 0] = k; App.prefs.edit().putInt("t" + (music ? 1 : 0), k).apply(); build(); list.setSelection(0); }); chips.addView(c, p); }
    rows.clear(); List<Item> src = new ArrayList<>(music ? Library.songs : Library.videos); Library.sort(src, App.prefs.getInt(music ? "sm" : "sv", music ? 1 : 0));
    if (!q.isEmpty() && open == null) { for (Item i : src) if ((i.title + " " + i.artist + " " + i.album).toLowerCase().contains(q)) rows.add(i); }
    else {
      boolean grouped = music ? t == 1 || t == 2 || t == 4 : t == 0 || t == 3;
      if (grouped) {
        List<Group> gs = new ArrayList<>();
        if (lists()) { Iterator<String> it = Library.lists(!music).keys(); while (it.hasNext()) { String n = it.next(); List<Item> l = Library.inList(!music, n); gs.add(new Group(n, T.s(music ? R.string.songs : R.string.videos) + ": " + l.size(), l)); } if (open == null) rows.add("+ " + T.s(R.string.new_list)); }
        else { Map<String, List<Item>> m = new TreeMap<>(String.CASE_INSENSITIVE_ORDER); for (Item i : src) m.computeIfAbsent(!music ? i.folder : t == 1 ? i.album : i.artist, k -> new ArrayList<>()).add(i); for (Map.Entry<String, List<Item>> e : m.entrySet()) { long sz = 0; for (Item i : e.getValue()) sz += i.size; gs.add(new Group(e.getKey(), T.s(music ? R.string.songs : R.string.videos) + ": " + e.getValue().size() + (music ? "" : " · " + U.size(sz)), e.getValue())); } }
        if (open == null) rows.addAll(gs); else for (Group g : gs) if (g.name.equalsIgnoreCase(open)) for (Item i : g.items) if (q.isEmpty() || i.title.toLowerCase().contains(q)) rows.add(i);
      } else if (music && t == 3) { Set<String> f = Library.favs(); for (Item i : src) if (f.contains(i.key())) rows.add(i); }
      else if (!music && t == 2) { for (Item i : src) if (i.pos() > 0) rows.add(i); rows.sort((a, b) -> Long.compare(App.prefs.getLong("w_" + ((Item) b).key(), 0), App.prefs.getLong("w_" + ((Item) a).key(), 0))); }
      else rows.addAll(src);
      if (music && !rows.isEmpty() && rows.get(0) instanceof Item) rows.add(0, T.s(R.string.shuffle_all) + " · " + rows.size());
    }
    boolean ok = can(music); empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE); emptyB.setVisibility(ok ? View.GONE : View.VISIBLE);
    emptyT.setText(T.s(!ok ? R.string.need_perm : !loaded ? R.string.loading : !q.isEmpty() ? R.string.no_match : music && t == 3 ? R.string.fav_empty : !music && t == 2 ? R.string.unfin_empty : music ? R.string.no_songs : R.string.no_videos)); ad.notifyDataSetChanged();
  }
  void back() { open = null; build(); }
  @Override public void onBackPressed() { if (search.getVisibility() == View.VISIBLE) toggleSearch(); else if (open != null) back(); else super.onBackPressed(); }
  void toggleSearch() { boolean s = search.getVisibility() != View.VISIBLE; search.setVisibility(s ? View.VISIBLE : View.GONE); InputMethodManager im = getSystemService(InputMethodManager.class); if (s) { search.requestFocus(); im.showSoftInput(search, 0); } else { search.setText(""); im.hideSoftInputFromWindow(search.getWindowToken(), 0); } }
  void sort() { String k = music ? "sm" : "sv"; U.choose(this, T.s(R.string.sort), new String[]{T.s(R.string.newest), T.s(R.string.name), T.s(R.string.longest), T.s(R.string.largest)}, App.prefs.getInt(k, music ? 1 : 0), i -> { App.prefs.edit().putInt(k, i).apply(); build(); }); }
  void menu() { U.menu(this, "Zappo", new int[]{R.drawable.ic_settings, R.drawable.ic_net, R.drawable.ic_shield, R.drawable.ic_bin, R.drawable.ic_open, R.drawable.ic_link, R.drawable.ic_eq, R.drawable.ic_fx, R.drawable.ic_timer, R.drawable.ic_restore, R.drawable.ic_info}, new String[]{T.s(R.string.settings), T.s(R.string.network), T.s(R.string.locked), T.s(R.string.bin), T.s(R.string.open_file), T.s(R.string.open_link), T.s(R.string.eq), T.s(R.string.effects), T.s(R.string.sleep), T.s(R.string.refresh), T.s(R.string.about)}, i -> { switch (i) {
    case 0: SettingsActivity.open(this, ""); break; case 1: startActivity(new Intent(this, NetActivity.class)); break; case 2: startActivity(new Intent(this, FilesActivity.class).putExtra("lock", true)); break; case 3: startActivity(new Intent(this, FilesActivity.class)); break;
    case 4: try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"video/*", "audio/*", "application/octet-stream"}), 2); } catch (Exception e) { U.toast(T.s(R.string.no_fm)); } break;
    case 5: U.ask(this, T.s(R.string.open_link), "https://…", T.s(R.string.play), s -> PlayerActivity.start(this, Collections.singletonList(Item.of(Uri.parse(s), s, true)), 0)); break; case 6: Eq.show(this); break; case 7: Eq.effects(this); break; case 8: U.sleep(this); break; case 9: Thumbs.none.clear(); load(); break; case 10: SettingsActivity.open(this, "about"); } }); }
  @Override protected void onActivityResult(int r, int c, Intent d) {
    if (r == 2 && c == RESULT_OK && d != null && d.getData() != null) { Uri u = d.getData(); String n = PlayerActivity.nameOf(this, u), t = getContentResolver().getType(u); if (t != null && t.startsWith("audio")) { MusicService.play(Collections.singletonList(Item.of(u, n, false)), 0, 0, null); startActivity(new Intent(this, NowPlayingActivity.class)); } else PlayerActivity.start(this, Collections.singletonList(Item.of(u, n, true)), 0); }
    if (r == 3 && c == RESULT_OK) { U.toast(T.s(binning ? R.string.moved_bin : R.string.deleted)); load(); }
  } boolean binning;
  void click(int at) {
    Object o = rows.get(at);
    if (o instanceof Group) { open = ((Group) o).name; build(); list.setSelection(0); return; }
    if (o instanceof String) { if (((String) o).startsWith("+")) { U.ask(this, T.s(R.string.new_list), T.s(R.string.name), T.s(R.string.create), s -> { Library.addTo(!music, s, null); build(); }); return; } List<Item> l = items(); MusicService.play(l, new Random().nextInt(l.size()), 0, true); return; }
    List<Item> l = items(); int k = l.indexOf(o); if (music) MusicService.play(l, k, 0, null); else PlayerActivity.start(this, l, k);
  }
  List<Item> items() { List<Item> l = new ArrayList<>(); for (Object o : rows) if (o instanceof Item) l.add((Item) o); return l; }
  static int icon(int s) { return s == R.string.play_next ? R.drawable.ic_queuev : s == R.string.add_queue ? R.drawable.ic_queue : s == R.string.fav_add ? R.drawable.ic_heart : s == R.string.fav_rem ? R.drawable.ic_heartf : s == R.string.from_start ? R.drawable.ic_playstart : s == R.string.audio_only ? R.drawable.ic_headphone : s == R.string.add_list ? R.drawable.ic_add : s == R.string.remove_list ? R.drawable.ic_close : s == R.string.share ? R.drawable.ic_share : s == R.string.lock_add ? R.drawable.ic_shield : s == R.string.info ? R.drawable.ic_info : R.drawable.ic_trash; }
  void more(Item i) {
    List<Integer> ids = new ArrayList<>(); List<String> n = new ArrayList<>(); List<Runnable> f = new ArrayList<>(); java.util.function.BiConsumer<Integer, Runnable> o = (t, r) -> { n.add(T.s(t)); f.add(r); ids.add(t); };
    if (music) { o.accept(R.string.play_next, () -> MusicService.add(i, true)); o.accept(R.string.add_queue, () -> MusicService.add(i, false)); o.accept(Library.fav(i.key()) ? R.string.fav_rem : R.string.fav_add, () -> { Library.toggleFav(i.key()); build(); }); }
    else { o.accept(R.string.from_start, () -> { App.prefs.edit().remove("p_" + i.key()).apply(); PlayerActivity.start(this, items(), items().indexOf(i)); }); o.accept(R.string.audio_only, () -> { MusicService.play(Collections.singletonList(i), 0, i.pos(), null); startActivity(new Intent(this, NowPlayingActivity.class)); }); }
    o.accept(R.string.add_list, () -> playlist(this, i, this::build)); if (lists() && open != null) { String l = open; o.accept(R.string.remove_list, () -> { Library.removeFrom(!music, l, i); build(); }); }
    o.accept(R.string.share, () -> share(i)); o.accept(R.string.lock_add, () -> { FilesActivity.incoming = new ArrayList<>(Collections.singletonList(i)); startActivity(new Intent(this, FilesActivity.class).putExtra("lock", true)); }); o.accept(R.string.info, () -> info(this, i)); o.accept(R.string.delete, () -> delete(i)); int[] ic = new int[ids.size()]; for (int k = 0; k < ic.length; k++) ic[k] = icon(ids.get(k)); U.menu(this, i.title, ic, n.toArray(new String[0]), k -> f.get(k).run());
  }
  static void playlist(Activity a, Item i, Runnable done) { boolean v = i.video; List<String> n = new ArrayList<>(); Library.lists(v).keys().forEachRemaining(n::add); n.add("+ " + T.s(R.string.new_list)); U.choose(a, T.s(R.string.add_list), n.toArray(new String[0]), -1, k -> { java.util.function.Consumer<String> f = s -> { Library.addTo(v, s, i); U.toast(T.s(R.string.added)); done.run(); }; if (k == n.size() - 1) U.ask(a, T.s(R.string.new_list), T.s(R.string.name), T.s(R.string.create), f); else f.accept(n.get(k)); }); }
  void share(Item i) { startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType(i.video ? "video/*" : "audio/*").putExtra(Intent.EXTRA_STREAM, i.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), T.s(R.string.share))); }
  static void info(Activity a, Item i) { StringBuilder s = new StringBuilder(); java.util.function.BiConsumer<Integer, String> o = (k, v) -> s.append(s.length() > 0 ? "\n" : "").append(T.s(k)).append(": ").append(v); o.accept(R.string.file, i.name); if (i.video) { o.accept(R.string.folder, i.folder); o.accept(R.string.resolution, i.w + " × " + i.h); } else { o.accept(R.string.artist, i.artist); o.accept(R.string.album, i.album); } o.accept(R.string.length, U.time(i.dur)); o.accept(R.string.size, U.size(i.size)); o.accept(R.string.date, java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, T.loc()).format(new Date(i.date * 1000))); TextView t = U.text(a, s.toString(), 15, U.TEXT); t.setLineSpacing(U.dp(6), 1); t.setPaddingRelative(U.dp(22), 0, U.dp(22), U.dp(16)); U.sheet(a, T.s(R.string.info), t); }
  void delete(Item i) {
    binning = App.prefs.getBoolean("usebin", true);
    try {
      if (binning) { if (Files.trash(this, Collections.singletonList(i), 3)) { U.toast(T.s(R.string.moved_bin)); load(); } return; }
      if (Build.VERSION.SDK_INT >= 30) { startIntentSenderForResult(MediaStore.createDeleteRequest(getContentResolver(), Collections.singletonList(i.uri)).getIntentSender(), 3, null, 0, 0, 0); return; }
      U.choose(this, T.s(R.string.delete_ask, i.title), new String[]{T.s(R.string.yes_delete), T.s(R.string.cancel)}, -1, k -> { if (k == 0) try { if (getContentResolver().delete(i.uri, null, null) > 0) U.toast(T.s(R.string.deleted)); load(); } catch (Exception e) { U.toast(T.s(R.string.delete_fail)); } });
    } catch (Exception e) { U.toast(T.s(R.string.delete_fail)); }
  }
  void mini() { Item i = MusicService.current(); mini.setVisibility(i == null ? View.GONE : View.VISIBLE); if (i == null) return; miniT.setText(i.title); miniS.setText(i.video ? T.s(R.string.audio) : i.artist); Thumbs.into(miniArt, i, 256); miniPlay.setImageResource(MusicService.player.getPlayWhenReady() && MusicService.player.getPlaybackState() != Player.STATE_IDLE ? R.drawable.ic_pause : R.drawable.ic_play); }
  @Override protected void onStart() { super.onStart(); MusicService.with(() -> { if (bound != MusicService.player) { if (bound != null) bound.removeListener(pl); bound = MusicService.player; bound.addListener(pl); } mini(); }); App.ui.post(tick); if (!granted && can(music)) { granted = true; load(); } else if (loaded) build(); }
  @Override protected void onStop() { super.onStop(); App.ui.removeCallbacks(tick); }
  @Override protected void onDestroy() { if (bound != null) bound.removeListener(pl); getContentResolver().unregisterContentObserver(obs); super.onDestroy(); }

  class Ad extends BaseAdapter {
    public int getCount() { return rows.size(); } public Object getItem(int p) { return rows.get(p); } public long getItemId(int p) { return p; } @Override public int getViewTypeCount() { return 4; }
    @Override public int getItemViewType(int p) { Object o = rows.get(p); return o instanceof String ? 0 : o instanceof Group ? 1 : ((Item) o).video ? 2 : 3; }
    class H { ImageView img, more; TextView a, b, dur; ProgressBar pr; }
    public View getView(int p, View v, ViewGroup g) {
      Object o = rows.get(p); int type = getItemViewType(p); H h;
      if (v == null) {
        h = new H(); LinearLayout r = U.row(MainActivity.this); r.setBackground(U.press(null, 0)); r.setPaddingRelative(U.dp(16), U.dp(7), U.dp(4), U.dp(7)); r.setMinimumHeight(U.dp(60)); v = r; v.setTag(h);
        if (type == 0) { h.img = new ImageView(MainActivity.this); h.img.setColorFilter(U.HI); r.addView(h.img, U.lp(U.dp(26), U.dp(26), 0)); }
        else if (type == 2) { FrameLayout f = new FrameLayout(MainActivity.this); f.setBackground(U.box(U.CHIP, 10)); f.setClipToOutline(true); h.img = art(); f.addView(h.img, new FrameLayout.LayoutParams(-1, -1)); h.dur = U.text(MainActivity.this, "", 12, -1); h.dur.setTypeface(U.MED); h.dur.setBackground(U.box(0xCC000000, 5)); h.dur.setPaddingRelative(U.dp(5), U.dp(1), U.dp(5), U.dp(1)); FrameLayout.LayoutParams dp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END); dp.setMargins(0, 0, U.dp(5), U.dp(7)); f.addView(h.dur, dp); h.pr = new ProgressBar(MainActivity.this, null, android.R.attr.progressBarStyleHorizontal); h.pr.setMax(1000); h.pr.setProgressTintList(android.content.res.ColorStateList.valueOf(U.HI)); f.addView(h.pr, new FrameLayout.LayoutParams(-1, U.dp(4), Gravity.BOTTOM)); r.addView(f, U.lp(U.dp(136), U.dp(78), 0)); }
        else { h.img = art(); r.addView(h.img, U.lp(U.dp(52), U.dp(52), 0)); }
        LinearLayout c = U.col(MainActivity.this); c.setPaddingRelative(U.dp(14), 0, U.dp(4), 0); h.a = U.text(MainActivity.this, "", 16, U.TEXT); h.a.setMaxLines(type == 2 ? 2 : 1); h.a.setEllipsize(android.text.TextUtils.TruncateAt.END); c.addView(h.a); h.b = U.line(U.text(MainActivity.this, "", 13, U.DIM)); h.b.setPaddingRelative(0, U.dp(3), 0, 0); c.addView(h.b); r.addView(c, U.grow());
        if (type >= 2) { h.more = U.icon(MainActivity.this, R.drawable.ic_more, U.DIM, T.s(R.string.more), null); h.more.setFocusable(false); r.addView(h.more); }
      } else h = (H) v.getTag();
      v.setOnClickListener(x -> click(p));
      if (type == 0) { String s = (String) o; h.img.setImageResource(s.startsWith("+") ? R.drawable.ic_add : R.drawable.ic_shuffle); h.a.setText(s.startsWith("+") ? s.substring(2) : s); h.a.setTextColor(U.HI); h.b.setVisibility(View.GONE); }
      else if (type == 1) { Group x = (Group) o; h.a.setText(x.name); h.b.setText(x.sub);
        if (music && tab[1] == 1 && !x.items.isEmpty()) { h.img.setPaddingRelative(0, 0, 0, 0); h.img.clearColorFilter(); Thumbs.into(h.img, x.items.get(0), 256); } else { h.img.setTag(null); int d = U.dp(13); h.img.setPaddingRelative(d, d, d, d); h.img.setColorFilter(U.HI); h.img.setImageResource(lists() ? R.drawable.ic_queue : !music ? R.drawable.ic_folder : tab[1] == 2 ? R.drawable.ic_person : R.drawable.ic_queue); }
        v.setOnLongClickListener(!lists() ? null : y -> { U.choose(MainActivity.this, x.name, new String[]{T.s(R.string.delete_list)}, -1, k -> { org.json.JSONObject j = Library.lists(!music); j.remove(x.name); Library.saveLists(!music, j); build(); }); return true; }); }
      else { Item i = (Item) o; Item cur = MusicService.current(); h.a.setText(i.title); h.a.setTextColor(cur != null && cur.key().equals(i.key()) ? U.HI : U.TEXT); Thumbs.into(h.img, i, i.video ? 384 : 256); h.more.setOnClickListener(x -> more(i)); v.setOnLongClickListener(x -> { more(i); return true; });
        if (i.video) { h.dur.setText(U.time(i.dur)); h.dur.setVisibility(i.dur > 0 ? View.VISIBLE : View.GONE); h.b.setVisibility(App.prefs.getBoolean("details", true) ? View.VISIBLE : View.GONE); h.b.setText((i.h > 0 ? Math.min(i.w, i.h) + "p · " : "") + U.size(i.size)); long ps = i.pos(); h.pr.setVisibility(ps > 0 && i.dur > 0 ? View.VISIBLE : View.GONE); if (i.dur > 0) h.pr.setProgress((int) (1000 * ps / i.dur)); } else h.b.setText(i.artist + " · " + U.time(i.dur)); }
      return v;
    }
  }
}
