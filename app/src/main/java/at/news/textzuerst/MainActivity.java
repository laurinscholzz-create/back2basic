package at.news.textzuerst;

import android.animation.LayoutTransition;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.Xml;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    // ---------- Interessen ----------
    // Name, Quellen (Name=URL; "gn:" = Google-News-Suche, "wiki" = Heute vor X Jahren), standardmäßig an?
    static class Topic {
        String name; String[] feeds; boolean def; String hint;
        Topic(String n, boolean d, String hint, String... f) { name = n; def = d; this.hint = hint; feeds = f; }
    }
    private static final Topic[] TOPICS = {
            new Topic("Nachrichten Österreich", true, "ORF, Der Standard",
                    "ORF=https://rss.orf.at/news.xml", "Der Standard=https://www.derstandard.at/rss"),
            new Topic("Nachrichten Deutschland", true, "Tagesschau, NDR",
                    "Tagesschau=https://www.tagesschau.de/index~rss2.xml",
                    "NDR=https://www.ndr.de/nachrichten/index-rss.xml|https://www.ndr.de/home/index-rss.xml|https://www.ndr.de/nachrichten/info/index-rss.xml"),
            new Topic("Heute vor X Jahren", true, "Wikipedia", "Heute vor=wiki"),
            new Topic("Meine Stadt: aktuell", true, "was gerade bei dir passiert", "Stadt=gn:{CITY}"),
            new Topic("Fakten über meine Umgebung", false, "Geschichte deiner Stadt", "Umgebung=gn:{CITY} Geschichte"),
            new Topic("Wissenschaft", false, "Spektrum, scinexx",
                    "Spektrum=https://www.spektrum.de/alias/rss/spektrum-de-rss-feed/996406", "scinexx=https://www.scinexx.de/feed/"),
            new Topic("Physik", false, "Forschung & Entdeckungen", "Physik=gn:Physik Forschung"),
            new Topic("Mathe", false, "Neues aus der Mathematik", "Mathe=gn:Mathematik"),
            new Topic("Mathe-Facts", false, "verblüffende Zahlen & Fakten", "Mathe-Facts=gn:Mathematik Fakten OR Zahlen kurios"),
            new Topic("Mathe-Mysterien", false, "ungelöste Rätsel, Primzahlen …", "Mathe-Mysterien=gn:ungelöste Mathematik OR Millennium-Probleme OR Primzahlen Rätsel"),
            new Topic("Entdecken", true, "die App sucht selbst neue Themen für dich", "Entdeckt=discover"),
            new Topic("Geschichte & Archäologie", false, "Funde, Epochen", "Geschichte=gn:Archäologie Geschichte"),
            new Topic("Psychologie", false, "Studien, Psyche", "Psychologie=gn:Psychologie"),
            new Topic("C. G. Jung", false, "Archetypen, Tiefenpsychologie", "C. G. Jung=gn:\"C. G. Jung\" OR Tiefenpsychologie"),
            new Topic("Spiritualität", false, "Meditation, Mystik, Sinnsuche", "Spiritualitaet=gn:Spiritualität OR Mystik OR Meditation"),
            new Topic("Religionen weltweit", false, "alle Religionen, Feste, Dialog", "Religionen=gn:Religionen weltweit OR interreligiös"),
            new Topic("Buddhismus", false, "", "Buddhismus=gn:Buddhismus"),
            new Topic("Christentum", false, "", "Christentum=gn:Christentum"),
            new Topic("Islam", false, "", "Islam=gn:Islam Religion"),
            new Topic("Judentum", false, "", "Judentum=gn:Judentum"),
            new Topic("Hinduismus", false, "", "Hinduismus=gn:Hinduismus"),
            new Topic("Taoismus", false, "", "Taoismus=gn:Taoismus OR Daoismus"),
            new Topic("Naturreligionen", false, "Schamanismus, keltische Bräuche", "Naturreligionen=gn:Naturreligion OR Schamanismus"),
            new Topic("KI & Technik", false, "heise, KI-News",
                    "heise=https://www.heise.de/rss/heise-atom.xml", "KI=gn:Künstliche Intelligenz"),
            new Topic("Kelten", false, "Kultur, Funde", "Kelten=gn:Kelten"),
            new Topic("Chinesische Kultur", false, "Feste, Philosophie, Kunst", "China=gn:chinesische Kultur"),
            new Topic("TCM", false, "Traditionelle Chinesische Medizin", "TCM=gn:\"Traditionelle Chinesische Medizin\" OR TCM"),
            new Topic("Medizin & Gesundheit", false, "Studien, Forschung", "Medizin=gn:Medizin Forschung"),
            new Topic("Asiatische Kultur", false, "Japan, Korea, Indien …", "Asien=gn:asiatische Kultur"),
            new Topic("Europäische Kultur", false, "Kunst, Feste, Traditionen", "Europa=gn:europäische Kultur"),
    };
    private static final int PER_FEED = 5, MAX_PARSE = 10;
    // Pool für "Entdecken": die App wählt selbst zufällig Themen
    private static final String[] DISCOVER = {"Mathe Rätsel", "Unendlichkeit Mathematik", "Fibonacci Natur", "Goldener Schnitt",
            "Archäologie Sensationsfund", "Mythologie", "Alchemie Geschichte", "Astronomie Entdeckung", "Pilze Forschung",
            "Bewusstsein Forschung", "Träume Psychologie", "Philosophie Stoizismus", "Tee Kultur", "Daoismus", "Erfindungen Geschichte",
            "Kryptografie", "Tiefsee Entdeckung", "Quantenphysik Rätsel", "Vergessene Kulturen", "Steampunk Erfindungen"};
    private String discovered = "";
    // Updates: update.json im GitHub-Repo
    private static final String REPO = "laurinscholzz-create/back2basic";

    static class Item { String key = "", source, title, text, full, link, extra = "", origin = ""; }

    // ---------- Looks ----------
    static class Theme {
        String name; int bgTop, bgBottom, card, title, body, muted, accent, accent2, line;
        Typeface head, txt; boolean map;
        Theme(String n, int bt, int bb, int c, int t, int b, int m, int a, int a2, int l, Typeface h, Typeface x, boolean map) {
            name = n; bgTop = bt; bgBottom = bb; card = c; title = t; body = b; muted = m; accent = a; accent2 = a2; line = l; head = h; txt = x; this.map = map;
        }
    }
    private static final Typeface SERIF_B = Typeface.create("serif", Typeface.BOLD);
    private static final Typeface SERIF = Typeface.create("serif", Typeface.NORMAL);
    private static final Typeface COND_B = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private static final Typeface SANS = Typeface.create("sans-serif", Typeface.NORMAL);
    private static final Theme[] THEMES = {
            new Theme("Steampunk", 0xFF1F1D1A, 0xFF0D0C0B, 0xCC24211D, 0xFFEDE3D0, 0xFFB5AC9C, 0xFF7D7466, 0xFFC8963E, 0xFFE0B060, 0xFF4A3F30, SERIF_B, SERIF, false),
            new Theme("Patina", 0xFF2B4A44, 0xFF14211F, 0xB3162623, 0xFFF3E6D6, 0xFFB9CEC6, 0xFF7FA398, 0xFFD9844A, 0xFF6FC2A8, 0x55D9844A, SERIF_B, SERIF, false),
            new Theme("Alte Karte", 0xFFE8D3A9, 0xFFC9A66B, 0x55FFF4DC, 0xFF3B2412, 0xFF4E3620, 0xFF7A5A36, 0xFF8B2E16, 0xFF8B2E16, 0x553B2412, SERIF_B, SERIF, true),
            new Theme("Dunkel", 0xFF141414, 0xFF0B0B0B, 0xFF1E1E1E, 0xFFFFFFFF, 0xFFC4C4C4, 0xFF8A8A8A, 0xFFEF5350, 0xFFFF8A80, 0xFF2C2C2C, COND_B, SANS, false),
            new Theme("Neon", 0xFF0A0614, 0xFF000000, 0xFF140E24, 0xFFF1EBFF, 0xFFB9B2D6, 0xFF7C74A0, 0xFFB388FF, 0xFF4FC3F7, 0xFF2A2142, COND_B, SANS, false),
    };
    private static final String[] FONT_NAMES = {"Serif", "Schreibmaschine", "Schmal", "Handschrift"};
    private static final String[] FONT_FAM = {"serif", "serif-monospace", "sans-serif-condensed", "cursive"};
    private Typeface hf, tf;
    private Theme th;
    private SharedPreferences prefs;
    private List<Item> items = new ArrayList<>();
    private String err = "";
    private Pattern hl;

    private FrameLayout frame;
    private LinearLayout list;
    private TextView status;
    private View menu;
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getPreferences(MODE_PRIVATE);
        th = THEMES[prefs.getInt("look", 0) % THEMES.length];
        build();
        load();
        checkUpdate();
    }

    // ---------- Selbst-Update ----------
    private void checkUpdate() {
        pool.execute(() -> {
            try {
                JSONObject r = new JSONObject(get("https://raw.githubusercontent.com/" + REPO + "/main/update.json"));
                String tag = r.optString("version");
                String mine = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                if (!newer(tag, mine)) return;
                String url = r.optString("apk", null);
                if (url == null) return;
                final String u = url;
                ui.post(() -> showUpdate(tag, u));
            } catch (Exception ignored) { }
        });
    }

    private static boolean newer(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? Integer.parseInt(x[i].replaceAll("\\D", "0")) : 0;
            int q = i < y.length ? Integer.parseInt(y[i].replaceAll("\\D", "0")) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    private String updUrl, updTag;
    private void showUpdate(String tag, String url) {
        updTag = tag; updUrl = url;
        TextView b = pill("Neue Version " + tag + " – tippen zum Laden", true,
                v -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(12), 0, dp(12), dp(8));
        ((LinearLayout) status.getParent()).addView(b, 2, lp);
        b.setAlpha(0f);
        b.animate().alpha(1f).setDuration(400).start();
    }

    @Override
    public void onBackPressed() {
        if (menu != null) closeMenu(); else super.onBackPressed();
    }

    // ---------- Oberfläche ----------
    private void build() {
        int pad = dp(18);
        int fh = prefs.getInt("fh", -1), ft = prefs.getInt("ft", -1);
        hf = fh < 0 ? th.head : Typeface.create(FONT_FAM[fh], Typeface.BOLD);
        tf = ft < 0 ? th.txt : Typeface.create(FONT_FAM[ft], Typeface.NORMAL);
        frame = new FrameLayout(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        frame.setBackground(th.map ? new MapDrawable(th) : th.name.equals("Steampunk") ? new GearDrawable(th) : th.name.equals("Patina") ? new PatinaDrawable(th) :
                new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{th.bgTop, th.bgBottom}));
        getWindow().setStatusBarColor(th.bgTop);
        getWindow().setNavigationBarColor(th.bgBottom);
        getWindow().getDecorView().setSystemUiVisibility(th.map ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(pad, dp(30), pad, dp(4));
        TextView head = new TextView(this);
        head.setText("Back to Basic");
        head.setTextSize(28);
        head.setTypeface(hf);
        head.setTextColor(th.title);
        bar.addView(head, new LinearLayout.LayoutParams(0, -2, 1));
        bar.addView(pill("↻", true, v -> load()));
        bar.addView(space(8));
        bar.addView(pill("☰", true, v -> openMenu()));
        root.addView(bar);

        status = new TextView(this);
        status.setPadding(pad, 0, pad, dp(10));
        status.setTextColor(th.muted);
        status.setTextSize(12);
        status.setTypeface(tf);
        root.addView(status);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(12), 0, dp(12), dp(40));
        list.setLayoutTransition(new LayoutTransition());
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        frame.addView(root);
        setContentView(frame);
        frame.setAlpha(0f);
        frame.animate().alpha(1f).setDuration(350).start();
    }

    private View space(int w) { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(dp(w), 1)); return v; }

    private TextView pill(String txt, boolean on, View.OnClickListener l) {
        TextView p = new TextView(this);
        p.setText(txt);
        p.setTextSize(14);
        p.setTypeface(hf);
        p.setGravity(Gravity.CENTER);
        p.setTextColor(on ? th.accent : th.muted);
        p.setPadding(dp(14), dp(7), dp(14), dp(7));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(40));
        g.setStroke(dp(1), on ? th.accent : th.line);
        g.setColor(on ? (th.accent & 0x00FFFFFF) | 0x1A000000 : 0);
        p.setBackground(g);
        p.setOnClickListener(l);
        return p;
    }

    private boolean isOn(Topic t) { return prefs.getBoolean("t:" + t.name, t.def); }

    // ---------- Menü (gleitet weich von unten herein) ----------
    private void openMenu() {
        if (menu != null) return;
        FrameLayout dim = new FrameLayout(this);
        dim.setBackgroundColor(0x99000000);
        dim.setOnClickListener(v -> closeMenu());

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setClickable(true);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{blend(th.bgTop, th.accent, 0.08f), th.bgBottom});
        float r = dp(34);
        g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(g);
        sheet.setPadding(dp(22), dp(10), dp(22), dp(24));

        View grip = new View(this);
        GradientDrawable gg = new GradientDrawable(); gg.setCornerRadius(dp(4)); gg.setColor(th.muted);
        grip.setBackground(gg);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(44), dp(5));
        glp.gravity = Gravity.CENTER_HORIZONTAL; glp.bottomMargin = dp(12);
        sheet.addView(grip, glp);

        ScrollView sv = new ScrollView(this);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        sv.addView(c);

        c.addView(label("Was interessiert dich?", 22, th.title, hf));
        c.addView(label("Ankreuzen, was in deinem Feed landen soll.", 13, th.muted, tf));
        Set<String> before = new HashSet<>();
        for (Topic t : TOPICS) if (isOn(t)) before.add(t.name);
        for (Topic t : TOPICS) c.addView(check(t.name, t.hint, isOn(t), true, on -> prefs.edit().putBoolean("t:" + t.name, on).apply()));
        c.addView(check("YouTube-Zusammenfassungen", "kommt später, braucht KI", false, false, on -> { }));

        c.addView(label("Eigene Themen", 16, th.title, hf));
        EditText own = new EditText(this);
        own.setHint("z. B. Stoizismus, Mondfahrt, Tee");
        own.setText(prefs.getString("own", ""));
        own.setTextColor(th.title);
        own.setHintTextColor(th.muted);
        own.setTypeface(tf);
        own.setTextSize(15);
        GradientDrawable eg = new GradientDrawable(); eg.setCornerRadius(dp(24)); eg.setStroke(dp(1), th.line); eg.setColor(0x14FFFFFF);
        own.setBackground(eg);
        own.setPadding(dp(16), dp(10), dp(16), dp(10));
        c.addView(own);

        c.addView(label("Vorschläge für dich (antippen zum Hinzufügen)", 13, th.muted, tf));
        LinearLayout sug = new LinearLayout(this);
        Random sr = new Random();
        Set<String> used = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            String q = DISCOVER[sr.nextInt(DISCOVER.length)];
            if (!used.add(q)) continue;
            sug.addView(pill("+ " + q, false, v -> {
                String cur = own.getText().toString().trim();
                own.setText(cur.isEmpty() ? q : cur + ", " + q);
                v.setAlpha(0.35f);
            }));
            sug.addView(space(6));
        }
        android.widget.HorizontalScrollView ss = new android.widget.HorizontalScrollView(this);
        ss.setHorizontalScrollBarEnabled(false);
        ss.addView(sug);
        c.addView(ss);

        c.addView(label("Deine Stadt", 16, th.title, hf));
        EditText city = new EditText(this);
        city.setText(prefs.getString("city", "Graz"));
        city.setTextColor(th.title);
        city.setTypeface(tf);
        city.setTextSize(15);
        GradientDrawable cg = new GradientDrawable(); cg.setCornerRadius(dp(24)); cg.setStroke(dp(1), th.line); cg.setColor(0x14FFFFFF);
        city.setBackground(cg);
        city.setPadding(dp(16), dp(10), dp(16), dp(10));
        c.addView(city);

        Runnable save = () -> prefs.edit().putString("own", own.getText().toString().trim())
                .putString("city", city.getText().toString().trim()).apply();
        for (int which = 0; which < 2; which++) {
            final String key = which == 0 ? "fh" : "ft";
            c.addView(label(which == 0 ? "Schrift Überschriften" : "Schrift Text", 16, th.title, hf));
            LinearLayout fr = new LinearLayout(this);
            int cur = prefs.getInt(key, -1);
            for (int i = -1; i < FONT_NAMES.length; i++) {
                final int k = i;
                TextView pl = pill(i < 0 ? "Look-Standard" : FONT_NAMES[i], cur == i, v -> {
                    save.run();
                    prefs.edit().putInt(key, k).apply();
                    menu = null; build(); show(false); if (updUrl != null) showUpdate(updTag, updUrl); openMenu();
                });
                if (i >= 0) pl.setTypeface(Typeface.create(FONT_FAM[i], which == 0 ? Typeface.BOLD : Typeface.NORMAL));
                fr.addView(pl);
                fr.addView(space(6));
            }
            android.widget.HorizontalScrollView fs = new android.widget.HorizontalScrollView(this);
            fs.setHorizontalScrollBarEnabled(false);
            fs.addView(fr);
            c.addView(fs);
        }

        c.addView(label("Look", 16, th.title, hf));
        LinearLayout looks = new LinearLayout(this);
        looks.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < THEMES.length; i++) {
            final int k = i;
            looks.addView(pill(THEMES[i].name, THEMES[i] == th, v -> {
                prefs.edit().putInt("look", k).apply();
                save.run();
                th = THEMES[k]; menu = null; build(); show(false); if (updUrl != null) showUpdate(updTag, updUrl); openMenu();
            }));
            looks.addView(space(6));
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(looks);
        c.addView(hs);

        TextView done = pill("Fertig", true, v -> {
            save.run();
            closeMenu();
            load();
        });
        done.setTextSize(16);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
        dlp.topMargin = dp(18);
        c.addView(done, dlp);

        sheet.addView(sv);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, (int) (getResources().getDisplayMetrics().heightPixels * 0.82f));
        slp.gravity = Gravity.BOTTOM;
        dim.addView(sheet, slp);
        frame.addView(dim);
        menu = dim;
        dim.setAlpha(0f);
        dim.animate().alpha(1f).setDuration(250).start();
        sheet.setTranslationY(dp(500));
        sheet.animate().translationY(0).setInterpolator(new DecelerateInterpolator(2f)).setDuration(420).start();
    }

    private void closeMenu() {
        View m = menu;
        menu = null;
        if (m == null) return;
        m.animate().alpha(0f).setDuration(220).withEndAction(() -> frame.removeView(m)).start();
    }

    interface OnCheck { void on(boolean b); }

    private View check(String name, String hint, boolean on, boolean enabled, OnCheck l) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(10), dp(10), dp(10));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(26));
        row.setBackground(g);
        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        TextView n = label(name, 16, enabled ? th.title : th.muted, hf);
        n.setPadding(0, 0, 0, 0);
        txt.addView(n);
        TextView h = label(hint, 12, th.muted, tf);
        h.setPadding(0, 0, 0, 0);
        if (!hint.isEmpty()) txt.addView(h);
        row.addView(txt, new LinearLayout.LayoutParams(0, -2, 1));
        CheckBox cb = new CheckBox(this);
        cb.setChecked(on);
        cb.setEnabled(enabled);
        cb.setButtonTintList(android.content.res.ColorStateList.valueOf(th.accent));
        row.addView(cb);
        Runnable paint = () -> {
            g.setColor(cb.isChecked() ? (th.accent & 0x00FFFFFF) | 0x22000000 : 0x0AFFFFFF);
            g.setStroke(dp(1), cb.isChecked() ? th.accent : th.line);
        };
        paint.run();
        cb.setOnCheckedChangeListener((b, v) -> { paint.run(); l.on(v); });
        if (enabled) row.setOnClickListener(v -> cb.toggle());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(8);
        row.setLayoutParams(lp);
        return row;
    }

    private TextView label(String s, int size, int color, Typeface tf) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(tf);
        t.setPadding(0, dp(size > 14 ? 14 : 2), 0, dp(4));
        return t;
    }

    // ---------- Laden ----------
    private void load() {
        status.setText("Lade deinen Feed …");
        list.removeAllViews();
        // Quellen der gewählten Interessen + eigene Themen
        Map<String, String> feeds = new LinkedHashMap<>();
        List<String> words = new ArrayList<>();
        for (Topic t : TOPICS) if (isOn(t)) for (String f : t.feeds) { String[] kv = f.split("=", 2); feeds.put(kv[0], kv[1].replace("{CITY}", prefs.getString("city", "Graz"))); }
        for (String o : prefs.getString("own", "").split(",")) {
            o = o.trim();
            if (o.length() > 1) { feeds.put(o, "gn:" + o); words.add(Pattern.quote(o)); }
        }
        for (Topic t : TOPICS) if (isOn(t) && t.feeds[0].contains("gn:")) words.add(Pattern.quote(t.name.split(" ")[0]));
        hl = Pattern.compile("(\\b\\d[\\d.,]*\\s?(%|Prozent|Euro|Millionen|Milliarden|Jahre|Jahren)?)" +
                (words.isEmpty() ? "" : "|(" + String.join("|", words) + ")"), Pattern.CASE_INSENSITIVE);
        if (feeds.isEmpty()) { status.setText("Nichts angekreuzt. Tipp auf ☰."); return; }
        pool.execute(() -> {
            Map<String, List<Item>> got = new LinkedHashMap<>();
            StringBuilder e = new StringBuilder();
            for (Map.Entry<String, String> f : feeds.entrySet()) {
                List<Item> g = new ArrayList<>();
                for (String u : f.getValue().split("\\|")) {
                    try {
                        if (u.equals("wiki")) g = wiki();
                        else if (u.equals("discover")) {
                            // jeden Tag andere Themen, gewichtet nach dem, was du schon magst
                            Random rnd = new Random(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) * 31L + System.currentTimeMillis() / 3600000L);
                            String q = DISCOVER[rnd.nextInt(DISCOVER.length)];
                            discovered = q;
                            g = fetch("Entdeckt: " + q, "https://news.google.com/rss/search?q=" + URLEncoder.encode(q, "UTF-8") + "&hl=de&gl=AT&ceid=AT:de");
                        }
                        else if (u.startsWith("gn:")) g = fetch(f.getKey(), "https://news.google.com/rss/search?q="
                                + URLEncoder.encode(u.substring(3), "UTF-8") + "&hl=de&gl=AT&ceid=AT:de");
                        else g = fetch(f.getKey(), u);
                        if (!g.isEmpty()) break;
                    } catch (Exception ignored) { }
                }
                for (Item it : g) it.key = f.getKey();
                if (g.isEmpty()) e.append(f.getKey()).append(" nicht erreichbar. ");
                else got.put(f.getKey(), g);
            }
            // abwechselnd mischen
            // Lern-Algorithmus: Quellen, die du oft öffnest, kommen öfter und weiter oben
            List<Item> mixed = new ArrayList<>();
            Map<Item, Float> score = new java.util.HashMap<>();
            for (Map.Entry<String, List<Item>> en : got.entrySet()) {
                int w = prefs.getInt("w:" + en.getKey(), 0);
                int n = Math.min(en.getValue().size(), PER_FEED + Math.min(4, w / 2));
                for (int i = 0; i < n; i++) {
                    Item it = en.getValue().get(i);
                    mixed.add(it);
                    score.put(it, (i + 0.5f) / (1f + 0.35f * w));
                }
            }
            java.util.Collections.sort(mixed, (a, b2) -> Float.compare(score.get(a), score.get(b2)));
            ui.post(() -> { items = mixed; err = e.toString(); show(true); });
        });
    }

    private void show(boolean animate) {
        status.setText(items.size() + " Meldungen · antippen für mehr. " + err);
        list.removeAllViews();
        int i = 0;
        for (Item it : items) {
            View v = card(it);
            list.addView(v);
            if (animate) {
                v.setAlpha(0f);
                v.setTranslationY(dp(24));
                v.animate().alpha(1f).translationY(0).setStartDelay(Math.min(i++, 10) * 60L)
                        .setInterpolator(new DecelerateInterpolator()).setDuration(450).start();
            }
        }
    }

    private boolean learn(Item it, int n) {
        if (!it.key.isEmpty()) prefs.edit().putInt("w:" + it.key, prefs.getInt("w:" + it.key, 0) + n).apply();
        return true;
    }

    // Hashtag aus dem Thema: "Mathe-Facts" -> mathefacts, "Entdeckt: Tee Kultur" -> teekultur
    private static String igTag(Item it) {
        String k = it.key.equals("Entdeckt") ? it.source.replace("Entdeckt: ", "") :
                it.key.startsWith("Heute vor") ? "geschichte" : it.key.isEmpty() ? it.source : it.key;
        k = k.toLowerCase().replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss");
        k = k.replaceAll("[^a-z0-9]", "");
        return k.isEmpty() ? "news" : k;
    }

    private boolean startAct(Intent i) { startActivity(i); return true; }

    private static final Set<String> STOP = new HashSet<>(java.util.Arrays.asList(
            "werden", "wurden", "worden", "können", "sollen", "müssen", "sagt", "sagte", "nach", "gegen", "zwischen", "einen", "einem", "einer", "wieder", "bereits", "warum", "welche", "dieser", "diese", "neuen", "neues", "neue", "unter", "schon", "immer"));

    // Überschrift: Zahlen/Themen + die 2 wichtigsten (längsten) Wörter in Gold
    private CharSequence markTitle(String s) {
        SpannableString sp = (SpannableString) mark(s);
        List<int[]> cand = new ArrayList<>();
        Matcher m = Pattern.compile("[\\p{L}][\\p{L}\\-]{5,}").matcher(s);
        while (m.find()) if (!STOP.contains(m.group().toLowerCase())) cand.add(new int[]{m.start(), m.end()});
        java.util.Collections.sort(cand, (a, b) -> (b[1] - b[0]) - (a[1] - a[0]));
        for (int i = 0; i < Math.min(2, cand.size()); i++)
            sp.setSpan(new ForegroundColorSpan(th.accent2), cand.get(i)[0], cand.get(i)[1], Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sp;
    }

    private CharSequence mark(String s) {
        SpannableString sp = new SpannableString(s);
        if (hl == null) return sp;
        Matcher m = hl.matcher(s);
        while (m.find()) {
            if (m.end() - m.start() < 2) continue;
            sp.setSpan(new ForegroundColorSpan(th.accent2), m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sp.setSpan(new StyleSpan(Typeface.BOLD), m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return sp;
    }

    private View card(Item it) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(20), dp(16), dp(20), dp(16));
        c.setBackground(new BlobDrawable(it.title.hashCode(), getResources().getDisplayMetrics().density,
                blend(th.card, th.accent, 0.07f), th.card, th.line));
        c.setPadding(dp(24), dp(20), dp(24), dp(20));
        LayoutTransition lt = new LayoutTransition();
        lt.enableTransitionType(LayoutTransition.CHANGING);
        c.setLayoutTransition(lt);

        TextView src = new TextView(this);
        src.setText((it.origin.isEmpty() ? it.source : it.source + " · " + it.origin).toUpperCase());
        src.setTextSize(11);
        src.setLetterSpacing(0.12f);
        src.setTextColor(th.accent);
        src.setTypeface(hf);
        c.addView(src);

        TextView t = new TextView(this);
        t.setText(markTitle(it.title));
        t.setTextSize(21);
        t.setTypeface(hf);
        t.setTextColor(th.title);
        t.setLineSpacing(0, 1.05f);
        t.setPadding(0, dp(4), 0, 0);
        c.addView(t);

        TextView d = new TextView(this);
        d.setText(mark(it.text));
        d.setTextSize(15);
        d.setTypeface(tf);
        d.setTextColor(th.body);
        d.setLineSpacing(0, 1.15f);
        d.setPadding(0, dp(6), 0, 0);
        if (!it.text.isEmpty()) c.addView(d);

        TextView l = new TextView(this);
        l.setText("Quelle");
        l.setTextSize(13);
        l.setTypeface(hf);
        l.setTextColor(th.accent);
        l.setPadding(dp(14), dp(6), dp(14), dp(6));
        GradientDrawable lg = new GradientDrawable(); lg.setCornerRadius(dp(30)); lg.setStroke(dp(1), th.line);
        l.setBackground(lg);
        l.setVisibility(View.GONE);
        l.setOnClickListener(v -> { learn(it, 2); startAct(new Intent(Intent.ACTION_VIEW, Uri.parse(it.link))); });
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-2, -2);
        llp.topMargin = dp(12);
        // Quelle + Instagram-Hashtag zum Thema nebeneinander
        TextView ig = new TextView(this);
        ig.setText("Instagram #" + igTag(it));
        ig.setTextSize(13);
        ig.setTypeface(hf);
        ig.setTextColor(th.accent);
        ig.setPadding(dp(14), dp(6), dp(14), dp(6));
        GradientDrawable ib = new GradientDrawable(); ib.setCornerRadius(dp(30)); ib.setStroke(dp(1), th.line);
        ig.setBackground(ib);
        ig.setOnClickListener(v -> startAct(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://www.instagram.com/explore/tags/" + igTag(it) + "/"))));
        LinearLayout links = new LinearLayout(this);
        links.setVisibility(View.GONE);
        links.addView(l);
        links.addView(space(8));
        links.addView(ig);
        l.setVisibility(View.VISIBLE);
        c.addView(links, llp);

        c.setOnClickListener(v -> {
            boolean open = links.getVisibility() == View.VISIBLE;
            if (!open) learn(it, 1);
            links.setVisibility(open ? View.GONE : View.VISIBLE);
            d.setText(mark(open ? it.text : it.full));
            if (d.getParent() == null && !open && !it.full.isEmpty()) c.addView(d, 2);
            c.animate().scaleX(open ? 1f : 1.01f).scaleY(open ? 1f : 1.01f).setDuration(200).withEndAction(
                    () -> c.animate().scaleX(1f).scaleY(1f).setDuration(200).start()).start();
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(7), 0, dp(7));
        c.setLayoutParams(lp);
        return c;
    }

    // ---------- Heute vor X Jahren (Wikipedia) ----------
    private List<Item> wiki() throws Exception {
        Calendar cal = Calendar.getInstance();
        int year = cal.get(Calendar.YEAR);
        String md = String.format("%02d/%02d", cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
        String json = null; String lang = "de";
        for (String lg : new String[]{"de", "en"}) {
            try { json = get("https://api.wikimedia.org/feed/v1/wikipedia/" + lg + "/onthisday/selected/" + md); lang = lg; break; }
            catch (Exception ignored) { }
        }
        if (json == null) return new ArrayList<>();
        JSONArray arr = new JSONObject(json).getJSONArray("selected");
        List<Item> out = new ArrayList<>();
        for (int i = 0; i < arr.length() && out.size() < MAX_PARSE; i++) {
            JSONObject o = arr.getJSONObject(i);
            int y = o.optInt("year");
            Item it = new Item();
            it.source = "Heute vor " + (year - y) + " Jahren";
            it.origin = String.valueOf(y);
            it.title = o.optString("text");
            JSONArray pages = o.optJSONArray("pages");
            it.text = ""; it.link = "https://" + lang + ".wikipedia.org";
            if (pages != null && pages.length() > 0) {
                JSONObject p = pages.getJSONObject(0);
                it.full = p.optString("extract", "");
                it.text = shorten(it.full);
                JSONObject cu = p.optJSONObject("content_urls");
                if (cu != null) it.link = cu.getJSONObject("mobile").optString("page", it.link);
            }
            if (it.full == null) it.full = "";
            out.add(it);
        }
        return out;
    }

    private String get(String url) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(10000);
        con.setReadTimeout(10000);
        con.setRequestProperty("User-Agent", "BackToBasic/0.6 (Android)");
        try (InputStream in = con.getInputStream()) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) bo.write(buf, 0, n);
            return bo.toString("UTF-8");
        } finally { con.disconnect(); }
    }

    private static int blend(int a, int b, float f) {
        int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255, aa = (a >>> 24);
        int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return (aa << 24) | ((int) (ar + (br - ar) * f) << 16) | ((int) (ag + (bg - ag) * f) << 8) | (int) (ab + (bb - ab) * f);
    }

    // ---------- Organische Kartenform ----------
    static class BlobDrawable extends Drawable {
        private final float[] rad = new float[4], bulge = new float[4], shift = new float[4];
        private final int top, bottom, stroke; private final float d;
        BlobDrawable(int seed, float density, int top, int bottom, int stroke) {
            Random r = new Random(seed);
            d = density; this.top = top; this.bottom = bottom; this.stroke = stroke;
            for (int i = 0; i < 4; i++) {
                rad[i] = (14 + r.nextFloat() * 34) * d;      // jede Ecke anders rund
                bulge[i] = (r.nextFloat() * 2 - 1) * 5 * d;   // Kanten leicht gewölbt
                shift[i] = 0.3f + r.nextFloat() * 0.4f;       // Wölbung nicht mittig
            }
        }
        @Override public void draw(Canvas cv) {
            Rect b = getBounds();
            float in = 6 * d, L = b.left + in, T = b.top + in, R = b.right - in, B = b.bottom - in;
            float w = R - L, h = B - T;
            float[] r = new float[4];
            for (int i = 0; i < 4; i++) r[i] = Math.min(rad[i], Math.min(w, h) / 2.2f);
            Path p = new Path();
            p.moveTo(L + r[0], T);
            p.quadTo(L + w * shift[0], T - bulge[0], R - r[1], T);
            p.cubicTo(R - r[1] * 0.3f, T, R, T + r[1] * 0.3f, R, T + r[1]);
            p.quadTo(R + bulge[1], T + h * shift[1], R, B - r[2]);
            p.cubicTo(R, B - r[2] * 0.3f, R - r[2] * 0.3f, B, R - r[2], B);
            p.quadTo(L + w * shift[2], B + bulge[2], L + r[3], B);
            p.cubicTo(L + r[3] * 0.3f, B, L, B - r[3] * 0.3f, L, B - r[3]);
            p.quadTo(L - bulge[3], T + h * shift[3], L, T + r[0]);
            p.cubicTo(L, T + r[0] * 0.3f, L + r[0] * 0.3f, T, L + r[0], T);
            p.close();
            Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
            f.setShader(new LinearGradient(L, T, R, B, top, bottom, Shader.TileMode.CLAMP));
            cv.drawPath(p, f);
            Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
            s.setStyle(Paint.Style.STROKE);
            s.setStrokeWidth(1.2f * d);
            s.setColor(stroke);
            cv.drawPath(p, s);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter cf) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // ---------- Hintergrund "Steampunk" ----------
    static class GearDrawable extends Drawable {
        private final Theme t;
        GearDrawable(Theme t) { this.t = t; }
        private static void gear(Canvas cv, Paint p, float cx, float cy, float r, int teeth) {
            Path g = new Path();
            for (int i = 0; i < teeth * 4; i++) {
                double a = Math.PI * 2 * i / (teeth * 4);
                float rr = (i % 4 < 2) ? r : r * 0.86f;
                float x = cx + (float) Math.cos(a) * rr, y = cy + (float) Math.sin(a) * rr;
                if (i == 0) g.moveTo(x, y); else g.lineTo(x, y);
            }
            g.close();
            cv.drawPath(g, p);
            cv.drawCircle(cx, cy, r * 0.55f, p);
            cv.drawCircle(cx, cy, r * 0.15f, p);
            for (int i = 0; i < 6; i++) {
                double a = Math.PI / 3 * i;
                cv.drawLine(cx + (float) Math.cos(a) * r * 0.15f, cy + (float) Math.sin(a) * r * 0.15f,
                        cx + (float) Math.cos(a) * r * 0.55f, cy + (float) Math.sin(a) * r * 0.55f, p);
            }
        }
        @Override public void draw(Canvas cv) {
            Rect r = getBounds();
            int w = r.width(), h = r.height();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new LinearGradient(0, 0, 0, h, t.bgTop, t.bgBottom, Shader.TileMode.CLAMP));
            cv.drawRect(r, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3);
            p.setColor(0x26C8963E);
            gear(cv, p, w * 0.95f, h * 0.12f, w * 0.28f, 14);
            gear(cv, p, w * 0.62f, h * 0.2f, w * 0.13f, 9);
            gear(cv, p, w * 0.05f, h * 0.72f, w * 0.33f, 16);
            gear(cv, p, w * 0.4f, h * 0.86f, w * 0.14f, 10);
            p.setColor(0x1FB87333);
            gear(cv, p, w * 0.9f, h * 0.95f, w * 0.2f, 12);
            // Nieten am Rand
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x33C8963E);
            for (int y = h / 24; y < h; y += h / 12) { cv.drawCircle(w * 0.02f, y, 4, p); cv.drawCircle(w * 0.98f, y, 4, p); }
            // Vignette
            p.setShader(new RadialGradient(w / 2f, h / 2f, (float) Math.hypot(w, h) * 0.6f,
                    new int[]{0x00000000, 0x00000000, 0x99000000}, new float[]{0f, 0.65f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRect(r, p);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter cf) { }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    // ---------- Hintergrund "Kupfer-Patina" ----------
    static class PatinaDrawable extends Drawable {
        private final Theme t;
        PatinaDrawable(Theme t) { this.t = t; }
        @Override public void draw(Canvas cv) {
            Rect r = getBounds();
            int w = r.width(), h = r.height();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            // Kupfer-Grund
            p.setShader(new LinearGradient(0, 0, w, h, new int[]{0xFF7A4528, 0xFF4E2C1A, 0xFF6B3A20}, null, Shader.TileMode.CLAMP));
            cv.drawRect(r, p);
            Random rnd = new Random(7);
            // Grünspan-Flecken
            int[] cols = {0xEE3E7A6C, 0xDD4F8F7E, 0xCC2E5E54, 0xBB6FB3A0};
            for (int i = 0; i < 46; i++) {
                float x = rnd.nextFloat() * w, y = rnd.nextFloat() * h, rad = w * (0.12f + rnd.nextFloat() * 0.35f);
                int c = cols[rnd.nextInt(cols.length)];
                p.setShader(new RadialGradient(x, y, rad, new int[]{c, c & 0x88FFFFFF, 0x00000000},
                        new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP));
                cv.drawCircle(x, y, rad, p);
            }
            p.setShader(null);
            // feine Körnung
            for (int i = 0; i < 1500; i++) {
                p.setColor(rnd.nextBoolean() ? 0x18FFFFFF : 0x22000000);
                cv.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h, 1 + rnd.nextFloat() * 2, p);
            }
            // abdunkeln, damit Text lesbar bleibt
            p.setShader(new LinearGradient(0, 0, 0, h, 0x66000000, 0x99000000, Shader.TileMode.CLAMP));
            cv.drawRect(r, p);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter cf) { }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    // ---------- Hintergrund "Alte Karte" ----------
    static class MapDrawable extends Drawable {
        private final Theme t;
        MapDrawable(Theme t) { this.t = t; }
        @Override public void draw(Canvas cv) {
            Rect r = getBounds();
            int w = r.width(), h = r.height();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new LinearGradient(0, 0, w * 0.3f, h, t.bgTop, t.bgBottom, Shader.TileMode.CLAMP));
            cv.drawRect(r, p);
            p.setShader(null);
            Random rnd = new Random(42);
            // Kaffeeflecken
            for (int i = 0; i < 9; i++) {
                float x = rnd.nextFloat() * w, y = rnd.nextFloat() * h, rad = w * (0.08f + rnd.nextFloat() * 0.22f);
                p.setShader(new RadialGradient(x, y, rad, new int[]{0x00000000, 0x1A6B3E14, 0x336B3E14, 0x00000000},
                        new float[]{0f, 0.75f, 0.9f, 1f}, Shader.TileMode.CLAMP));
                cv.drawCircle(x, y, rad, p);
            }
            p.setShader(null);
            // Längen- und Breitengrade
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2);
            p.setColor(0x225C3A1A);
            p.setPathEffect(new DashPathEffect(new float[]{14, 10}, 0));
            for (int x = w / 6; x < w; x += w / 6) cv.drawLine(x, 0, x, h, p);
            for (int y = h / 10; y < h; y += h / 10) cv.drawLine(0, y, w, y, p);
            p.setPathEffect(null);
            // Küstenlinie
            Path coast = new Path();
            coast.moveTo(-10, h * 0.62f);
            for (int i = 1; i <= 12; i++)
                coast.quadTo(w * (i - 0.5f) / 12, h * (0.55f + rnd.nextFloat() * 0.15f), w * i / 12f, h * (0.58f + rnd.nextFloat() * 0.1f));
            p.setColor(0x305C3A1A);
            p.setStrokeWidth(3);
            cv.drawPath(coast, p);
            // Kompassrose
            float cx = w * 0.8f, cy = h * 0.82f, s = w * 0.12f;
            p.setColor(0x405C3A1A);
            cv.drawCircle(cx, cy, s, p);
            cv.drawCircle(cx, cy, s * 0.8f, p);
            Path star = new Path();
            for (int i = 0; i < 8; i++) {
                double a = Math.PI / 4 * i, a2 = a + Math.PI / 8;
                float len = (i % 2 == 0) ? s * 1.15f : s * 0.6f;
                if (i == 0) star.moveTo(cx + (float) Math.sin(a) * len, cy - (float) Math.cos(a) * len);
                else star.lineTo(cx + (float) Math.sin(a) * len, cy - (float) Math.cos(a) * len);
                star.lineTo(cx + (float) Math.sin(a2) * s * 0.18f, cy - (float) Math.cos(a2) * s * 0.18f);
            }
            star.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x305C3A1A);
            cv.drawPath(star, p);
            // verbrannte Ränder
            p.setShader(new RadialGradient(w / 2f, h / 2f, (float) Math.hypot(w, h) * 0.55f,
                    new int[]{0x00000000, 0x00000000, 0x553A1C08, 0xCC1E0E04}, new float[]{0f, 0.6f, 0.88f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRect(r, p);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter cf) { }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    private List<Item> fetch(String source, String url) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(10000);
        con.setReadTimeout(10000);
        con.setInstanceFollowRedirects(true);
        con.setRequestProperty("User-Agent", "BackToBasic/0.6 (Android)");
        List<Item> out = new ArrayList<>();
        try (InputStream in = con.getInputStream()) {
            XmlPullParser p = Xml.newPullParser();
            p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
            p.setInput(in, null);
            Item cur = null;
            String tag = null;
            for (int ev = p.getEventType(); ev != XmlPullParser.END_DOCUMENT && out.size() < MAX_PARSE; ev = p.next()) {
                if (ev == XmlPullParser.START_TAG) {
                    tag = p.getName();
                    if ("item".equals(tag) || "entry".equals(tag)) {
                        cur = new Item(); cur.source = source; cur.title = ""; cur.text = ""; cur.link = "";
                    } else if (cur != null && "link".equals(tag) && p.getAttributeValue(null, "href") != null) {
                        cur.link = p.getAttributeValue(null, "href");
                    }
                } else if (ev == XmlPullParser.TEXT && cur != null && tag != null) {
                    String s = p.getText();
                    if ("title".equals(tag)) cur.title += s;
                    else if ("link".equals(tag)) cur.link += s.trim();
                    else if ("content:encoded".equals(tag) || "content".equals(tag)) cur.extra += s;
                    else if ("source".equals(tag)) cur.origin += s;
                    else if ("description".equals(tag) || "summary".equals(tag)) cur.text += s;
                } else if (ev == XmlPullParser.END_TAG) {
                    String n = p.getName();
                    if (cur != null && ("item".equals(n) || "entry".equals(n))) {
                        cur.title = clean(cur.title);
                        cur.text = clean(cur.text);
                        cur.origin = cur.origin.trim();
                        if (!cur.origin.isEmpty() && cur.title.endsWith(" - " + cur.origin))
                            cur.title = cur.title.substring(0, cur.title.length() - cur.origin.length() - 3);
                        if (!cur.origin.isEmpty() && cur.text.startsWith(cur.title)) cur.text = "";
                        String ex = clean(cur.extra);
                        cur.full = ex.length() > cur.text.length() ? ex : cur.text;
                        if (cur.full.length() > 1200) cur.full = cur.full.substring(0, Math.max(800, cur.full.lastIndexOf(' ', 1197))) + " …";
                        cur.text = shorten(cur.text);
                        if (!cur.title.isEmpty() && !cur.link.isEmpty()) out.add(cur);
                        cur = null;
                    }
                    tag = null;
                }
            }
        } finally { con.disconnect(); }
        return out;
    }

    private static String clean(String s) {
        return Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY).toString()
                .replace('\uFFFC', ' ').replaceAll("\\s+", " ").trim();
    }

    // knackig: erster Satz, max. 160 Zeichen
    private static String shorten(String s) {
        int dot = s.indexOf(". ");
        if (dot > 40 && dot < 160) return s.substring(0, dot + 1);
        if (s.length() <= 160) return s;
        int cut = s.lastIndexOf(' ', 157);
        return s.substring(0, cut > 80 ? cut : 157).trim() + " …";
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
