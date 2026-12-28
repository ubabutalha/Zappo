package app.zappo;
import android.Manifest; import android.app.*; import android.content.*; import android.content.pm.PackageManager; import android.database.ContentObserver; import android.graphics.drawable.ClipDrawable; import android.net.Uri; import android.os.*; import android.provider.*; import android.view.*; import android.view.inputmethod.InputMethodManager; import android.widget.*;
import androidx.media3.common.Player;
import java.util.*;

public class MainActivity extends Activity {
  static final String[] VT = {"ফোল্ডার", "সব ভিডিও", "দেখা বাকি"}, MT = {"গান", "অ্যালবাম", "শিল্পী", "পছন্দ", "প্লেলিস্ট"};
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
    LinearLayout root = U.col(this); root.setBackgroundColor(U.INK); root.setFitsSystemWindows(true);
    head = U.col(this); head.setBackgroundColor(U.BOLT); head.setPadding(U.dp(16), U.dp(6), U.dp(16), U.dp(12));
    LinearLayout top = U.row(this); ImageView logo = new ImageView(this); logo.setImageResource(R.drawable.logo); top.addView(logo, U.lp(U.dp(32), U.dp(32), 0));
    TextView n = U.text(this, "Zappo", 24, U.INK); n.setTypeface(U.BLACK); n.setPadding(U.dp(8), 0, 0, 0); top.addView(n, U.grow());
    top.addView(U.icon(this, R.drawable.ic_search, U.INK, "খুঁজুন", this::toggleSearch)); top.addView(U.icon(this, R.drawable.ic_sort, U.INK, "সাজান", this::sort)); top.addView(U.icon(this, R.drawable.ic_more, U.INK, "আরও", this::menu)); head.addView(top, U.wide());
    LinearLayout seg = U.row(this); seg.addView(segV = seg("ভিডিও", R.drawable.ic_video, false), U.lp(0, U.dp(48), 1)); View gap = new View(this); seg.addView(gap, U.lp(U.dp(8), 1, 0)); seg.addView(segM = seg("মিউজিক", R.drawable.ic_music, true), U.lp(0, U.dp(48), 1)); LinearLayout.LayoutParams sp = U.wide(); sp.topMargin = U.dp(6); head.addView(seg, sp);
    search = new EditText(this); search.setHint("নাম লিখে খুঁজুন"); search.setSingleLine(); search.setTextColor(U.INK); search.setHintTextColor(0x99121212); search.setBackground(U.box(0x33121212, 12)); search.setPadding(U.dp(14), 0, U.dp(14), 0); search.setVisibility(View.GONE); LinearLayout.LayoutParams ep = U.lp(-1, U.dp(46), 0); ep.topMargin = U.dp(8); head.addView(search, ep);
    search.addTextChangedListener(new android.text.TextWatcher() { public void beforeTextChanged(CharSequence s, int a, int c, int d) { } public void onTextChanged(CharSequence s, int a, int c, int d) { q = s.toString().trim().toLowerCase(); build(); } public void afterTextChanged(android.text.Editable e) { } });
    root.addView(head, U.wide());
    HorizontalScrollView hs = new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false); chips = U.row(this); chips.setPadding(U.dp(16), U.dp(10), U.dp(8), U.dp(8)); hs.addView(chips); root.addView(hs, U.wide());
    FrameLayout f = new FrameLayout(this); list = new ListView(this); list.setDivider(null); list.setAdapter(ad); list.setFastScrollEnabled(true); list.setSelector(new android.graphics.drawable.ColorDrawable(0)); list.setClipToPadding(false); list.setPadding(0, 0, 0, U.dp(16)); f.addView(list);
    empty = U.col(this); empty.setGravity(Gravity.CENTER); empty.setPadding(U.dp(36), 0, U.dp(36), 0); ImageView ei = new ImageView(this); ei.setImageResource(R.drawable.ic_bolt); ei.setColorFilter(U.LINE); empty.addView(ei, U.lp(U.dp(84), U.dp(84), 0)); emptyT = U.text(this, "", 16, U.DIM); emptyT.setGravity(Gravity.CENTER); emptyT.setPadding(0, U.dp(12), 0, U.dp(16)); empty.addView(emptyT); emptyB = U.pill(this, "অনুমতি দিন", true); emptyB.setOnClickListener(v -> askPerm(true)); empty.addView(emptyB, U.lp(-2, U.dp(48), 0)); f.addView(empty); root.addView(f, U.lp(-1, 0, 1));
    mini = U.col(this); mini.setBackgroundColor(U.CARD); mini.setVisibility(View.GONE); miniBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); miniBar.setMax(1000); miniBar.setProgressTintList(android.content.res.ColorStateList.valueOf(U.BOLT)); mini.addView(miniBar, U.lp(-1, U.dp(3), 0));
    LinearLayout mr = U.row(this); mr.setPadding(U.dp(12), U.dp(8), U.dp(4), U.dp(8)); miniArt = art(); mr.addView(miniArt, U.lp(U.dp(46), U.dp(46), 0)); LinearLayout mt = U.col(this); mt.setPadding(U.dp(12), 0, 0, 0); mt.addView(miniT = U.line(U.text(this, "", 15, U.TEXT))); mt.addView(miniS = U.line(U.text(this, "", 13, U.DIM))); mr.addView(mt, U.grow());
    mr.addView(miniPlay = U.icon(this, R.drawable.ic_play, U.BOLT, "প্লে বা পজ", () -> { Player p = MusicService.player; if (p != null) { if (p.getPlayWhenReady() && p.getPlaybackState() == Player.STATE_READY) p.pause(); else { p.prepare(); p.play(); } } })); mr.addView(U.icon(this, R.drawable.ic_next, U.TEXT, "পরেরটা", () -> { if (MusicService.player != null) MusicService.player.seekToNext(); })); mini.addView(mr); mr.setOnClickListener(v -> startActivity(new Intent(this, NowPlayingActivity.class))); root.addView(mini, U.wide());
    setContentView(root); build(); askPerm(false);
    getContentResolver().registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, obs); getContentResolver().registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, obs);
  }
  ImageView art() { ImageView v = new ImageView(this); v.setScaleType(ImageView.ScaleType.CENTER_CROP); v.setBackground(U.box(0xFF2A2A2A, 10)); v.setClipToOutline(true); return v; }
  TextView seg(String s, int ic, boolean m) { TextView t = U.text(this, s, 17, U.INK); t.setTypeface(U.MED); t.setGravity(Gravity.CENTER); android.graphics.drawable.Drawable d = getDrawable(ic).mutate(); d.setBounds(0, 0, U.dp(22), U.dp(22)); t.setCompoundDrawablesRelative(d, null, null, null); t.setCompoundDrawablePadding(U.dp(8)); t.addOnLayoutChangeListener((v, x1, a1, x2, a2, o1, o2, o3, o4) -> { int pad = Math.max(0, (int) (x2 - x1 - U.dp(30) - t.getPaint().measureText(s)) / 2); if (t.getPaddingLeft() != pad) t.post(() -> t.setPadding(pad, 0, pad, 0)); }); t.setOnClickListener(v -> { music = m; open = null; App.prefs.edit().putBoolean("music", m).apply(); build(); list.setSelection(0); }); return t; }
  void paint(TextView t, boolean on) { t.setTextColor(on ? U.BOLT : U.INK); t.setBackground(U.press(U.box(on ? U.INK : 0x1F121212, 14), 14)); t.getCompoundDrawablesRelative()[0].setTint(on ? U.BOLT : U.INK); t.setSelected(on); }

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
    paint(segV, !music); paint(segM, music); int t = tab[music ? 1 : 0]; String[] names = music ? MT : VT; chips.removeAllViews();
    if (open != null) { chips.addView(U.icon(this, R.drawable.ic_back, U.TEXT, "ফিরে যান", this::back)); TextView h = U.line(U.text(this, open, 18, U.TEXT)); h.setTypeface(U.MED); h.setMaxWidth(U.dp(280)); chips.addView(h); }
    else for (int i = 0; i < names.length; i++) { int k = i; TextView c = U.pill(this, names[i], i == t); LinearLayout.LayoutParams p = U.lp(-2, U.dp(42), 0); p.setMarginEnd(U.dp(8)); c.setOnClickListener(v -> { tab[music ? 1 : 0] = k; App.prefs.edit().putInt("t" + (music ? 1 : 0), k).apply(); build(); list.setSelection(0); }); chips.addView(c, p); }
    rows.clear(); List<Item> src = new ArrayList<>(music ? Library.songs : Library.videos); Library.sort(src, App.prefs.getInt(music ? "sm" : "sv", music ? 1 : 0));
    if (!q.isEmpty() && open == null) { for (Item i : src) if ((i.title + " " + i.artist + " " + i.album).toLowerCase().contains(q)) rows.add(i); }
    else {
      boolean grouped = music ? t == 1 || t == 2 || t == 4 : t == 0;
      if (grouped) {
        List<Group> gs = new ArrayList<>();
        if (music && t == 4) { Iterator<String> it = Library.lists().keys(); while (it.hasNext()) { String n = it.next(); List<Item> l = Library.inList(n); gs.add(new Group(n, l.size() + "টি গান", l)); } if (open == null) rows.add("+ নতুন প্লেলিস্ট"); }
        else { Map<String, List<Item>> m = new TreeMap<>(String.CASE_INSENSITIVE_ORDER); for (Item i : src) m.computeIfAbsent(!music ? i.folder : t == 1 ? i.album : i.artist, k -> new ArrayList<>()).add(i); for (Map.Entry<String, List<Item>> e : m.entrySet()) { long sz = 0; for (Item i : e.getValue()) sz += i.size; gs.add(new Group(e.getKey(), e.getValue().size() + (music ? "টি গান" : "টি ভিডিও · " + U.size(sz)), e.getValue())); } }
        if (open == null) rows.addAll(gs); else for (Group g : gs) if (g.name.equalsIgnoreCase(open)) for (Item i : g.items) if (q.isEmpty() || i.title.toLowerCase().contains(q)) rows.add(i);
      } else if (music && t == 3) { Set<String> f = Library.favs(); for (Item i : src) if (f.contains(i.key())) rows.add(i); }
      else if (!music && t == 2) { for (Item i : src) if (i.pos() > 0) rows.add(i); rows.sort((a, b) -> Long.compare(App.prefs.getLong("w_" + ((Item) b).key(), 0), App.prefs.getLong("w_" + ((Item) a).key(), 0))); }
      else rows.addAll(src);
      if (music && !rows.isEmpty() && rows.get(0) instanceof Item) rows.add(0, "শাফল করে সব বাজান · " + rows.size() + "টি গান");
    }
    boolean ok = can(music); empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE); emptyB.setVisibility(ok ? View.GONE : View.VISIBLE);
    emptyT.setText(!ok ? "ফোনের " + (music ? "গান" : "ভিডিও") + " দেখাতে Zappo-র অনুমতি লাগবে" : !loaded ? "লোড হচ্ছে…" : !q.isEmpty() ? "এই নামে কিছু পাওয়া যায়নি" : music && t == 3 ? "গানের পাশের মেনু থেকে পছন্দে যোগ করুন" : !music && t == 2 ? "মাঝপথে থামানো ভিডিও এখানে থাকবে" : music ? "ফোনে কোনো গান নেই" : "ফোনে কোনো ভিডিও নেই"); ad.notifyDataSetChanged();
  }
  String version() { try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (PackageManager.NameNotFoundException e) { return ""; } }
  void back() { open = null; build(); }
  @Override public void onBackPressed() { if (search.getVisibility() == View.VISIBLE) toggleSearch(); else if (open != null) back(); else super.onBackPressed(); }
  void toggleSearch() { boolean s = search.getVisibility() != View.VISIBLE; search.setVisibility(s ? View.VISIBLE : View.GONE); InputMethodManager im = getSystemService(InputMethodManager.class); if (s) { search.requestFocus(); im.showSoftInput(search, 0); } else { search.setText(""); im.hideSoftInputFromWindow(search.getWindowToken(), 0); } }
  void sort() { String k = music ? "sm" : "sv"; U.choose(this, "সাজান", new String[]{"নতুন আগে", "নাম", "বড় দৈর্ঘ্য আগে", "বড় সাইজ আগে"}, App.prefs.getInt(k, music ? 1 : 0), i -> { App.prefs.edit().putInt(k, i).apply(); build(); }); }
  void menu() { U.choose(this, "Zappo", new String[]{"ফাইল খুলুন", "লিংক থেকে চালান", "ইকুয়ালাইজার", "স্লিপ টাইমার", "লাইব্রেরি রিফ্রেশ", "অ্যাপ সম্পর্কে"}, -1, i -> {
    if (i == 0) try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"video/*", "audio/*", "application/octet-stream"}), 2); } catch (Exception e) { U.toast("ফাইল ম্যানেজার পাওয়া যায়নি"); }
    if (i == 1) U.ask(this, "লিংক থেকে চালান", "https://…", "চালান", s -> PlayerActivity.start(this, Collections.singletonList(Item.of(Uri.parse(s), s, true)), 0)); if (i == 2) Eq.show(this); if (i == 3) U.sleep(this); if (i == 4) { Thumbs.none.clear(); load(); }
    if (i == 5) { TextView t = U.text(this, "Zappo " + version() + "\n\nব্যক্তিগত ব্যবহারের ভিডিও ও মিউজিক প্লেয়ার। কোনো বিজ্ঞাপন নেই, কোনো ডেটা কোথাও পাঠায় না।\n\nওপেন সোর্স: AndroidX Media3 (Apache 2.0), nextlib ও FFmpeg (GPL 3.0), Material Icons (Apache 2.0)।", 15, U.TEXT); t.setPadding(U.dp(22), 0, U.dp(22), U.dp(16)); U.sheet(this, "অ্যাপ সম্পর্কে", t); } }); }
  @Override protected void onActivityResult(int r, int c, Intent d) {
    if (r == 2 && c == RESULT_OK && d != null && d.getData() != null) { Uri u = d.getData(); String n = PlayerActivity.nameOf(this, u), t = getContentResolver().getType(u); if (t != null && t.startsWith("audio")) { MusicService.play(Collections.singletonList(Item.of(u, n, false)), 0, 0, null); startActivity(new Intent(this, NowPlayingActivity.class)); } else PlayerActivity.start(this, Collections.singletonList(Item.of(u, n, true)), 0); }
    if (r == 3 && c == RESULT_OK) { U.toast("মুছে ফেলা হয়েছে"); load(); }
  }
  void click(int at) {
    Object o = rows.get(at);
    if (o instanceof Group) { open = ((Group) o).name; build(); list.setSelection(0); return; }
    if (o instanceof String) { if (((String) o).startsWith("+")) { U.ask(this, "নতুন প্লেলিস্ট", "নাম", "তৈরি করুন", s -> { Library.addTo(s, null); build(); }); return; } List<Item> l = items(); MusicService.play(l, new Random().nextInt(l.size()), 0, true); return; }
    List<Item> l = items(); int k = l.indexOf(o); if (music) MusicService.play(l, k, 0, null); else PlayerActivity.start(this, l, k);
  }
  List<Item> items() { List<Item> l = new ArrayList<>(); for (Object o : rows) if (o instanceof Item) l.add((Item) o); return l; }
  void more(Item i) {
    String[] n = music ? new String[]{"এরপর বাজান", "তালিকার শেষে যোগ করুন", Library.fav(i.key()) ? "পছন্দ থেকে সরান" : "পছন্দে রাখুন", "প্লেলিস্টে যোগ করুন", "শেয়ার", "তথ্য", "ফোন থেকে মুছুন", "এই প্লেলিস্ট থেকে সরান"} : new String[]{"শুরু থেকে চালান", "শুধু অডিও চালান", "শেয়ার", "তথ্য", "ফোন থেকে মুছুন"};
    if (music && !(tab[1] == 4 && open != null)) n = Arrays.copyOf(n, 7);
    U.choose(this, i.title, n, -1, k -> { if (music) switch (k) { case 0: MusicService.add(i, true); break; case 1: MusicService.add(i, false); break; case 2: Library.toggleFav(i.key()); build(); break; case 3: playlist(this, i, this::build); break; case 4: share(i); break; case 5: info(this, i); break; case 6: delete(i); break; case 7: Library.removeFrom(open, i); build(); } else switch (k) { case 0: App.prefs.edit().remove("p_" + i.key()).apply(); PlayerActivity.start(this, items(), items().indexOf(i)); break; case 1: MusicService.play(Collections.singletonList(i), 0, i.pos(), null); startActivity(new Intent(this, NowPlayingActivity.class)); break; case 2: share(i); break; case 3: info(this, i); break; case 4: delete(i); } });
  }
  static void playlist(Activity a, Item i, Runnable done) { List<String> n = new ArrayList<>(); Library.lists().keys().forEachRemaining(n::add); n.add("+ নতুন প্লেলিস্ট"); U.choose(a, "প্লেলিস্টে যোগ করুন", n.toArray(new String[0]), -1, k -> { if (k == n.size() - 1) U.ask(a, "নতুন প্লেলিস্ট", "নাম", "তৈরি করে যোগ করুন", s -> { Library.addTo(s, i); U.toast("যোগ হয়েছে"); done.run(); }); else { Library.addTo(n.get(k), i); U.toast("যোগ হয়েছে"); done.run(); } }); }
  void share(Item i) { startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType(i.video ? "video/*" : "audio/*").putExtra(Intent.EXTRA_STREAM, i.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "শেয়ার")); }
  static void info(Activity a, Item i) { TextView t = U.text(a, "ফাইল: " + i.name + "\n" + (i.video ? "ফোল্ডার: " + i.folder + "\nরেজোলিউশন: " + i.w + " × " + i.h : "শিল্পী: " + i.artist + "\nঅ্যালবাম: " + i.album) + "\nদৈর্ঘ্য: " + U.time(i.dur) + "\nসাইজ: " + U.size(i.size) + "\nতারিখ: " + java.text.DateFormat.getDateInstance().format(new Date(i.date * 1000)), 15, U.TEXT); t.setLineSpacing(U.dp(6), 1); t.setPadding(U.dp(22), 0, U.dp(22), U.dp(16)); U.sheet(a, "তথ্য", t); }
  void delete(Item i) {
    try {
      if (Build.VERSION.SDK_INT >= 30) { startIntentSenderForResult(MediaStore.createDeleteRequest(getContentResolver(), Collections.singletonList(i.uri)).getIntentSender(), 3, null, 0, 0, 0); return; }
      U.choose(this, "“" + i.title + "” চিরতরে মুছবেন?", new String[]{"হ্যাঁ, মুছুন", "না"}, -1, k -> { if (k == 0) try { if (getContentResolver().delete(i.uri, null, null) > 0) U.toast("মুছে ফেলা হয়েছে"); load(); } catch (Exception e) { U.toast("মুছতে পারিনি"); } });
    } catch (Exception e) { U.toast("মুছতে পারিনি"); }
  }
  void mini() { Item i = MusicService.current(); mini.setVisibility(i == null ? View.GONE : View.VISIBLE); if (i == null) return; miniT.setText(i.title); miniS.setText(i.video ? "অডিও মোড" : i.artist); Thumbs.into(miniArt, i, 256); miniPlay.setImageResource(MusicService.player.getPlayWhenReady() && MusicService.player.getPlaybackState() != Player.STATE_IDLE ? R.drawable.ic_pause : R.drawable.ic_play); }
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
        h = new H(); LinearLayout r = U.row(MainActivity.this); r.setBackground(U.press(null, 0)); r.setPadding(U.dp(16), U.dp(7), U.dp(4), U.dp(7)); r.setMinimumHeight(U.dp(60)); v = r; v.setTag(h);
        if (type == 0) { h.img = new ImageView(MainActivity.this); h.img.setColorFilter(U.BOLT); r.addView(h.img, U.lp(U.dp(26), U.dp(26), 0)); }
        else if (type == 2) { FrameLayout f = new FrameLayout(MainActivity.this); f.setBackground(U.box(0xFF2A2A2A, 10)); f.setClipToOutline(true); h.img = art(); f.addView(h.img, new FrameLayout.LayoutParams(-1, -1)); h.dur = U.text(MainActivity.this, "", 12, -1); h.dur.setTypeface(U.MED); h.dur.setBackground(U.box(0xCC000000, 5)); h.dur.setPadding(U.dp(5), U.dp(1), U.dp(5), U.dp(1)); FrameLayout.LayoutParams dp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END); dp.setMargins(0, 0, U.dp(5), U.dp(7)); f.addView(h.dur, dp); h.pr = new ProgressBar(MainActivity.this, null, android.R.attr.progressBarStyleHorizontal); h.pr.setMax(1000); h.pr.setProgressTintList(android.content.res.ColorStateList.valueOf(U.BOLT)); f.addView(h.pr, new FrameLayout.LayoutParams(-1, U.dp(4), Gravity.BOTTOM)); r.addView(f, U.lp(U.dp(136), U.dp(78), 0)); }
        else { h.img = art(); r.addView(h.img, U.lp(U.dp(52), U.dp(52), 0)); }
        LinearLayout c = U.col(MainActivity.this); c.setPadding(U.dp(14), 0, U.dp(4), 0); h.a = U.text(MainActivity.this, "", 16, U.TEXT); h.a.setMaxLines(type == 2 ? 2 : 1); h.a.setEllipsize(android.text.TextUtils.TruncateAt.END); c.addView(h.a); h.b = U.line(U.text(MainActivity.this, "", 13, U.DIM)); h.b.setPadding(0, U.dp(3), 0, 0); c.addView(h.b); r.addView(c, U.grow());
        if (type >= 2) { h.more = U.icon(MainActivity.this, R.drawable.ic_more, U.DIM, "অপশন", null); h.more.setFocusable(false); r.addView(h.more); }
      } else h = (H) v.getTag();
      v.setOnClickListener(x -> click(p));
      if (type == 0) { String s = (String) o; h.img.setImageResource(s.startsWith("+") ? R.drawable.ic_add : R.drawable.ic_shuffle); h.a.setText(s.startsWith("+") ? s.substring(2) : s); h.a.setTextColor(U.BOLT); h.b.setVisibility(View.GONE); }
      else if (type == 1) { Group x = (Group) o; h.a.setText(x.name); h.b.setText(x.sub);
        if (music && tab[1] == 1 && !x.items.isEmpty()) { h.img.setPadding(0, 0, 0, 0); h.img.clearColorFilter(); Thumbs.into(h.img, x.items.get(0), 256); } else { h.img.setTag(null); int d = U.dp(13); h.img.setPadding(d, d, d, d); h.img.setColorFilter(U.BOLT); h.img.setImageResource(!music ? R.drawable.ic_folder : tab[1] == 2 ? R.drawable.ic_person : R.drawable.ic_queue); }
        v.setOnLongClickListener(!(music && tab[1] == 4) ? null : y -> { U.choose(MainActivity.this, x.name, new String[]{"প্লেলিস্ট মুছুন"}, -1, k -> { org.json.JSONObject j = Library.lists(); j.remove(x.name); Library.saveLists(j); build(); }); return true; }); }
      else { Item i = (Item) o; Item cur = MusicService.current(); h.a.setText(i.title); h.a.setTextColor(cur != null && cur.key().equals(i.key()) ? U.BOLT : U.TEXT); Thumbs.into(h.img, i, i.video ? 384 : 256); h.more.setOnClickListener(x -> more(i)); v.setOnLongClickListener(x -> { more(i); return true; });
        if (i.video) { h.dur.setText(U.time(i.dur)); h.dur.setVisibility(i.dur > 0 ? View.VISIBLE : View.GONE); h.b.setText((i.h > 0 ? Math.min(i.w, i.h) + "p · " : "") + U.size(i.size)); long ps = i.pos(); h.pr.setVisibility(ps > 0 && i.dur > 0 ? View.VISIBLE : View.GONE); if (i.dur > 0) h.pr.setProgress((int) (1000 * ps / i.dur)); } else h.b.setText(i.artist + " · " + U.time(i.dur)); }
      return v;
    }
  }
}
