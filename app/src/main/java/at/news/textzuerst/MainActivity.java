package at.news.textzuerst;

import android.animation.LayoutTransition;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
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
    private static Topic[] TOPICS = {
            new Topic("Nachrichten Österreich", false, "ORF, Der Standard",
                    "ORF=https://rss.orf.at/news.xml", "Der Standard=https://www.derstandard.at/rss"),
            new Topic("Nachrichten Deutschland", false, "Tagesschau, NDR",
                    "Tagesschau=https://www.tagesschau.de/index~rss2.xml",
                    "NDR=https://www.ndr.de/nachrichten/index-rss.xml|https://www.ndr.de/home/index-rss.xml|https://www.ndr.de/nachrichten/info/index-rss.xml"),
            new Topic("Heute vor X Jahren", false, "Wikipedia", "Heute vor=wiki"),
            new Topic("Geburtstage heute", false, "wer heute Geburtstag hat oder hätte", "Geburtstage=wikibirths"),
            new Topic("Meine Stadt: aktuell", false, "was gerade bei dir passiert", "Stadt=gn:{CITY}"),
            new Topic("Fakten über meine Umgebung", false, "Geschichte deiner Stadt", "Umgebung=gn:{CITY} Geschichte"),
            new Topic("Wissenschaft", false, "Spektrum, scinexx",
                    "Spektrum=https://www.spektrum.de/alias/rss/spektrum-de-rss-feed/996406", "scinexx=https://www.scinexx.de/feed/"),
            new Topic("Physik", false, "Forschung & Entdeckungen", "Physik=gn:Physik Forschung"),
            new Topic("Mathe", false, "Neues aus der Mathematik", "Mathe=gn:Mathematik"),
            new Topic("Mathe-Facts", false, "verblüffende Zahlen & Fakten", "Mathe-Facts=gn:Mathematik Fakten OR Zahlen kurios"),
            new Topic("Mathe-Mysterien", false, "ungelöste Rätsel, Primzahlen …", "Mathe-Mysterien=gn:ungelöste Mathematik OR Millennium-Probleme OR Primzahlen Rätsel"),
            new Topic("Entdecken", false, "die App sucht selbst neue Themen für dich", "Entdeckt=discover"),
            new Topic("Griechenland", false, "", "Griechenland=gn:Griechenland"),
            new Topic("Antike Kulturen", false, "Ägypter, Maya, Römer …", "Antike=gn:antike Kulturen OR Archäologie Antike"),
            new Topic("Dinos", false, "", "Dinos=gn:Dinosaurier"),
            new Topic("Geologie", false, "Vulkane, Gestein, Erdbeben", "Geologie=gn:Geologie OR Vulkan Forschung"),
            new Topic("Sterne & Weltall", false, "", "Weltall=gn:Astronomie OR Weltall"),
            new Topic("Verschwörungen & Aliens", false, "UFOs, Mythen, Faktenchecks", "Aliens=gn:UFO OR Aliens OR Verschwörungstheorie"),
            new Topic("Musik", false, "", "Musik=gn:Musik neue Alben"),
            new Topic("Rap-News", false, "", "Rap=gn:Rap OR Deutschrap"),
            new Topic("Rock", false, "", "Rock=gn:Rockmusik OR Rockband"),
            new Topic("Metal", false, "", "Metal=gn:Metal Band"),
            new Topic("Videospiele", false, "News aus der Gaming-Welt", "Games=gn:Videospiele OR Gaming News"),
            new Topic("GTA 6", false, "", "GTA6=gn:\"GTA 6\""),
            new Topic("Pokémon", false, "", "Pokemon=gn:Pokémon"),
            new Topic("Magic: The Gathering", false, "", "Magic=gn:\"Magic: The Gathering\""),
            new Topic("Zelda", false, "", "Zelda=gn:Zelda Nintendo"),
            new Topic("Minecraft", false, "", "Minecraft=gn:Minecraft"),
            new Topic("Nintendo", false, "", "Nintendo=gn:Nintendo Switch"),
            new Topic("PlayStation & Xbox", false, "", "Konsolen=gn:PlayStation OR Xbox"),
            new Topic("Brettspiele", false, "", "Brettspiele=gn:Brettspiele"),
            new Topic("YouTube-Vorschläge", false, "Videos zu deinen Themen", "YT=none"),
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
    private static final int PER_FEED = 8, MAX_PARSE = 10;
    // Pool für "Entdecken": die App wählt selbst zufällig Themen
    private static String[] DISCOVER = {"Mathe Rätsel", "Unendlichkeit Mathematik", "Fibonacci Natur", "Goldener Schnitt",
            "Archäologie Sensationsfund", "Mythologie", "Alchemie Geschichte", "Astronomie Entdeckung", "Pilze Forschung",
            "Bewusstsein Forschung", "Träume Psychologie", "Philosophie Stoizismus", "Tee Kultur", "Daoismus", "Erfindungen Geschichte",
            "Kryptografie", "Tiefsee Entdeckung", "Quantenphysik Rätsel", "Vergessene Kulturen", "Steampunk Erfindungen"};
    private String discovered = "";
    // Updates: update.json im GitHub-Repo
    private static final String REPO = "laurinscholzz-create/back2basic";

    static class Item { String image = "", reader = null; int group; String topic = "", key = "", source, title, text, full, link, extra = "", origin = ""; }

    // ---------- Looks ----------
    static class Theme {
        String name; int bgTop, bgBottom, card, title, body, muted, accent, accent2, line;
        Typeface head, txt; boolean light;
        Theme(String n, int bt, int bb, int c, int t, int b, int m, int a, int a2, int l, Typeface h, Typeface x, boolean light) {
            name = n; bgTop = bt; bgBottom = bb; card = c; title = t; body = b; muted = m; accent = a; accent2 = a2; line = l; head = h; txt = x; this.light = light;
        }
    }
    private static final Typeface SERIF_B = Typeface.create("serif", Typeface.BOLD);
    private static final Typeface SERIF = Typeface.create("serif", Typeface.NORMAL);
    private static final Typeface COND_B = Typeface.create("sans-serif-condensed", Typeface.BOLD);
    private static final Typeface SANS = Typeface.create("sans-serif", Typeface.NORMAL);
    // genau zwei Modi, Farben wie in der Desktop-App (desktop/app/stil.css)
    private static final Theme[] THEMES = {
            new Theme("Dark", 0xFF000000, 0xFF000000, 0xFF0C0B0A, 0xFFFFFFFF, 0xFFE6E6E6, 0xFFA3A09A, 0xFFC8963E, 0xFFE0B060, 0xFF4A3F30, SERIF_B, SERIF, false),
            new Theme("Gold", 0xFFE9CF8C, 0xFFD3A94F, 0xFFF7EAC6, 0xFF06332C, 0xFF1D4039, 0xFF3A5148, 0xFF0A4A40, 0xFF7A3D00, 0xFFA8822F, SERIF_B, SERIF, true),
    };
    // Unten-Leiste im Gold Mode: dunkelgrün mit goldener Schrift
    private static final Theme GREEN_BAR = new Theme("", 0xFF0A3A33, 0xFF06231F, 0xFF0A3A33, 0xFFF7E3A8, 0xFFECDCAE, 0xFFC5BB93, 0xFFE9C46F, 0xFFE9C46F, 0xFFD6A94F, SERIF_B, SERIF, false);
    private static final String[] FONT_NAMES = {"Serif", "Schreibmaschine", "Schmal", "Handschrift", "Verspielt", "Kapitälchen", "Leicht", "Kräftig", "Mono"};
    private static final String[] FONT_FAM = {"serif", "serif-monospace", "sans-serif-condensed", "cursive", "casual", "sans-serif-smallcaps", "sans-serif-light", "sans-serif-black", "monospace"};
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
        th = THEMES[prefs.getInt("mode", 0) % THEMES.length];
        applyContent(prefs.getString("content", ""));
        build();
        // vom Wappen aus direkt zum Thema, ohne Begrüßung
        if (!openCrest(getIntent()) && (b == null || b.getBoolean("chest"))) welcome();
        load();
        checkUpdate();
        fetchContent();
    }

    private ChestView chestView;   // Truhe vor dem Feed, null sobald sie offen ist

    /** Begrüßung beim Öffnen: Die Truhe füllt den ganzen Bildschirm und bleibt zu, bis man sie antippt. Nochmal tippen überspringt. */
    private void welcome() {
        ChestView w = chestView = new ChestView(this, th.light);
        w.setContentDescription("Nimm dir Zeit. Du hast sie noch. Zum Öffnen tippen.");
        w.setZ(dp(10));   // auch über den Farbstreifen hinter Status- und Navigationsleiste
        ((android.view.ViewGroup) getWindow().getDecorView()).addView(w, new FrameLayout.LayoutParams(-1, -1));
        frame.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        fullScreen(true);
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(2300);
        a.setInterpolator(new android.view.animation.LinearInterpolator());
        a.addUpdateListener(x -> { w.p = (float) x.getAnimatedValue(); w.invalidate(); });
        a.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator x) { closeWelcome(); }
        });
        w.setOnClickListener(v -> { if (a.isStarted()) a.end(); else a.start(); });
    }

    private void closeWelcome() {
        if (chestView == null) return;
        ((android.view.ViewGroup) getWindow().getDecorView()).removeView(chestView);
        chestView = null;
        frame.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        fullScreen(false);
    }

    /** Leisten ausblenden und bis unter die Kamera-Aussparung zeichnen. LAYOUT_STABLE: der Feed dahinter verrutscht nicht. */
    private void fullScreen(boolean on) {
        if (android.os.Build.VERSION.SDK_INT >= 28) {
            android.view.WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = on ? android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    : android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
            getWindow().setAttributes(lp);
        }
        getWindow().getDecorView().setSystemUiVisibility((th.light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0)
                | (on ? View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE : 0));
    }

    @Override
    protected void onSaveInstanceState(Bundle o) {
        super.onSaveInstanceState(o);
        o.putBoolean("chest", chestView != null);   // z. B. beim Drehen: ungeöffnete Truhe bleibt da
    }

    /** Zeichnet die Truhe zum Fortschritt p (0 = zu, 1 = offen und weg). Maße in Pixeln von welcome.webp. */
    static class ChestView extends View {
        float p = 0f;
        private static final float SEAM = 375, KX = 470, KY = 322, KR = 47;
        // äußerer Goldrand der Truhe im Bild: genau der kommt an den Bildschirmrand
        private static final float X0 = 67, Y0 = 65, X1 = 873, Y1 = 1610;
        private final android.graphics.Bitmap bm;
        private final int back;
        private final Paint pic = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG), glow = new Paint();
        private final Path lid = new Path(), chest = new Path(), key = new Path();

        ChestView(android.content.Context c, boolean gold) {
            super(c);
            android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inScaled = false;
            bm = android.graphics.BitmapFactory.decodeResource(getResources(), gold ? R.drawable.welcome_gold : R.drawable.welcome, o);
            back = gold ? 0x041917 : 0x050505;
            // Umriss des Schlosses: es bleibt am unteren Teil
            float[] l = {388, 250, 430, 232, 512, 232, 553, 250, 560, 285, 553, 325, 560, 350, 553, 385, 515, 402, 505, 425, 470, 440,
                    435, 425, 425, 402, 388, 385, 381, 350, 390, 325, 381, 285};
            Path lock = new Path();
            lock.moveTo(l[0], l[1]);
            for (int i = 2; i < l.length; i += 2) lock.lineTo(l[i], l[i + 1]);
            lock.close();
            lid.addRoundRect(new android.graphics.RectF(48, 46, 892, SEAM + 40), 40, 40, Path.Direction.CW);
            Path below = new Path();
            below.addRect(0, SEAM, 941, 1672, Path.Direction.CW);
            lid.op(below, Path.Op.DIFFERENCE);
            lid.op(lock, Path.Op.DIFFERENCE);
            chest.addRoundRect(new android.graphics.RectF(48, SEAM - 40, 892, 1626), 40, 40, Path.Direction.CW);
            Path above = new Path();
            above.addRect(0, 0, 941, SEAM, Path.Direction.CW);
            chest.op(above, Path.Op.DIFFERENCE);
            chest.op(lock, Path.Op.UNION);
            key.addCircle(KX, KY, KR, Path.Direction.CW);
        }

        private static float part(float p, float from, float to) {
            float f = Math.max(0f, Math.min(1f, (p - from) / (to - from)));
            return f * f * (3 - 2 * f);
        }

        @Override protected void onDraw(Canvas cv) {
            float turn = part(p, 0.17f, 0.45f), open = part(p, 0.45f, 1f), light = part(p, 0.40f, 0.60f), fade = part(p, 0.52f, 0.85f);
            int w = getWidth(), h = getHeight();
            cv.drawColor(((int) (255 * (1 - fade)) << 24) | back);
            float sx = w / (X1 - X0), sy = h / (Y1 - Y0);
            // Handy: auf den Bildschirm gestreckt. Querformat, Tablet: sonst zu verzerrt, daher ganze Truhe in der Mitte
            if (sy / sx < 0.7f || sy / sx > 1.5f) sx = sy = Math.min(sx, sy);
            float up = (h + 200 * sy) * 0.5f * open, down = h * 0.95f * open;
            cv.save();
            cv.translate(w / 2f, h / 2f);
            cv.scale(sx, sy);
            cv.translate(-(X0 + X1) / 2, -(Y0 + Y1) / 2);
            if (light > 0 && open < 1) {
                float r = 250 + 900 * open;
                glow.setShader(new android.graphics.RadialGradient(KX, SEAM, r, new int[]{0xFFFFE2A0, 0xAAF0AE3C, 0x00F0AE3C}, new float[]{0f, 0.35f, 1f}, android.graphics.Shader.TileMode.CLAMP));
                glow.setAlpha((int) (235 * light * (1 - part(p, 0.7f, 1f))));
                cv.drawCircle(KX, SEAM, r, glow);
            }
            part(cv, lid, -up / sy, 0);
            part(cv, chest, down / sy, turn);
            cv.restore();
        }

        private void part(Canvas cv, Path clip, float dy, float turn) {
            cv.save();
            cv.translate(0, dy);
            cv.save();
            cv.clipPath(clip);
            cv.drawBitmap(bm, 0, 0, pic);
            cv.restore();
            if (clip == chest && turn > 0) {
                cv.clipPath(key);
                cv.rotate(90 * turn, KX, KY);
                cv.drawBitmap(bm, 0, 0, pic);
            }
            cv.restore();
        }
    }

    // ---------- Neue Inhalte: content.json im Repo (wird wöchentlich ergänzt, gilt ab nächstem Start) ----------
    private static boolean contentApplied = false;
    private void fetchContent() {
        pool.execute(() -> {
            try {
                String js = get("https://raw.githubusercontent.com/" + REPO + "/main/content.json");
                new JSONObject(js);
                prefs.edit().putString("content", js).apply();
            } catch (Exception ignored) { }
        });
    }

    private static void applyContent(String js) {
        if (contentApplied || js == null || js.isEmpty()) return;
        try {
            JSONObject o = new JSONObject(js);
            java.util.List<Topic> tl = new ArrayList<>(java.util.Arrays.asList(TOPICS));
            java.util.List<java.util.List<String>> gl = new ArrayList<>();
            for (String[] g : GROUPS) gl.add(new ArrayList<>(java.util.Arrays.asList(g)));
            Set<String> names = new HashSet<>();
            for (Topic t : tl) names.add(t.name);
            JSONArray ta = o.optJSONArray("topics");
            for (int i = 0; ta != null && i < ta.length(); i++) {
                JSONObject t = ta.getJSONObject(i);
                String n = t.optString("name"); JSONArray fa = t.optJSONArray("feeds");
                if (n.isEmpty() || fa == null || fa.length() == 0 || !names.add(n)) continue;
                String[] fe = new String[fa.length()];
                for (int k = 0; k < fe.length; k++) fe[k] = fa.getString(k);
                tl.add(new Topic(n, false, t.optString("hint"), fe));
                String gn = t.optString("group", "Entdeckt");
                java.util.List<String> target = null;
                for (java.util.List<String> g : gl) if (g.get(0).equals(gn)) target = g;
                if (target == null) { target = new ArrayList<>(); target.add(gn); gl.add(gl.size() - 1, target); }
                target.add(n);
            }
            // Mehr Quellen für bestehende Themen: "extra": {"Thema": ["Name=URL", ...]}
            JSONObject ex = o.optJSONObject("extra");
            if (ex != null) for (int i = 0; i < tl.size(); i++) {
                Topic t = tl.get(i); JSONArray fa = ex.optJSONArray(t.name);
                if (fa == null) continue;
                java.util.List<String> fl = new ArrayList<>(java.util.Arrays.asList(t.feeds));
                for (int k = 0; k < fa.length(); k++) if (!fl.contains(fa.getString(k))) fl.add(fa.getString(k));
                tl.set(i, new Topic(t.name, t.def, t.hint, fl.toArray(new String[0])));
            }
            JSONArray da = o.optJSONArray("discover");
            java.util.List<String> dl = new ArrayList<>(java.util.Arrays.asList(DISCOVER));
            for (int i = 0; da != null && i < da.length(); i++) if (!dl.contains(da.getString(i))) dl.add(da.getString(i));
            TOPICS = tl.toArray(new Topic[0]);
            DISCOVER = dl.toArray(new String[0]);
            String[][] ng = new String[gl.size()][];
            for (int i = 0; i < ng.length; i++) ng[i] = gl.get(i).toArray(new String[0]);
            GROUPS = ng;
            contentApplied = true;
        } catch (Exception ignored) { }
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
        root.addView(b, 2, lp);
        b.setAlpha(0f);
        b.animate().alpha(1f).setDuration(400).start();
    }

    // ---------- Wappen-Widgets: direkt zum passenden Thema ----------
    private Set<String> crest = null;                    // nur diese Themen zeigen (null = alle)
    private Set<String> guests = new HashSet<>();        // dafür mitgeladen, ohne die Interessen zu ändern

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (!openCrest(i)) return;
        closeWelcome();
        if (menu != null) closeMenu();
        buildNav();
        load();
    }

    private boolean openCrest(Intent i) {
        Crest w = Crest.byKey(i.getStringExtra(Crest.EXTRA));
        if (w == null) return false;
        if (page.equals("edit")) saveEditor();
        Set<String> on = new HashSet<>();
        for (Topic t : TOPICS) if (isOn(t) && java.util.Arrays.asList(w.topics).contains(t.name)) on.add(t.name);
        if (on.isEmpty()) on.add(w.topics[0]);
        crest = on;
        guests = new HashSet<>(on);
        filter = null;
        page = "feed";
        return true;
    }

    /** null = alle Themen */
    private void show(String topic) {
        filter = topic;
        crest = null;
        if (topic == null) guests.clear();
    }

    // ---------- Navigation ----------
    private String page = "feed", filter = null, query = "", netQ = "";
    private List<Item> netHits = new ArrayList<>(); private boolean netBusy;
    private void searchNet(String q) {
        netQ = q; netHits = new ArrayList<>(); netBusy = true;
        pool.execute(() -> {
            List<Item> got = new ArrayList<>();
            try {
                got = fetch("Suche", "https://news.google.com/rss/search?q=" + URLEncoder.encode(q, "UTF-8") + "&hl=de&gl=AT&ceid=AT:de");
                for (Item it : got) { it.topic = q; it.key = "Suche"; it.group = GROUPS.length - 1; }
            } catch (Exception ignored) { }
            final List<Item> g = got;
            ui.post(() -> { if (q.equals(query)) { netHits = g; netBusy = false; if (page.equals("feed")) render(false); } });
        });
    }
    private int editing = -1;          // welche Notiz gerade offen ist (-2 = neu)
    private boolean dirty = false;     // Themen geändert -> neu laden
    private LinearLayout root;
    private FrameLayout body;
    private EditText editor;

    @Override
    public void onBackPressed() {
        if (menu != null) closeMenu();
        else if (page.equals("edit")) { saveEditor(); go("notes"); }
        else if (page.equals("article")) go("feed");
        else if ((filter != null || crest != null) && page.equals("feed")) { show(null); render(true); }
        else if (!page.equals("feed")) go("feed");
        else super.onBackPressed();
    }

    private void go(String p) {
        if (page.equals("themes") && dirty) { dirty = false; page = p; buildNav(); load(); return; }
        page = p;
        buildNav();
        render(true);
    }

    // ---------- Oberfläche ----------
    private void build() {
        int pad = dp(18);
        int fh = prefs.getInt("fh", -1), ft = prefs.getInt("ft", -1);
        hf = fh < 0 ? th.head : Typeface.create(FONT_FAM[fh], Typeface.BOLD);
        tf = ft < 0 ? th.txt : Typeface.create(FONT_FAM[ft], Typeface.NORMAL);
        frame = new FrameLayout(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        frame.setBackground(new GearDrawable(th, th.light ? getResources() : null));
        getWindow().setStatusBarColor(th.bgTop);
        getWindow().setNavigationBarColor(th.light ? GREEN_BAR.bgBottom : th.bgBottom);
        getWindow().getDecorView().setSystemUiVisibility(th.light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(pad, dp(28), pad, dp(2));
        TextView head = new TextView(this);
        head.setText("Back to Basic");
        head.setTextSize(28);
        head.setTypeface(hf);
        head.setTextColor(th.title);
        bar.addView(head, new LinearLayout.LayoutParams(0, -2, 1));
        bar.addView(pill("↻", true, v -> load()));
        bar.addView(space(8));
        bar.addView(pill("✦", true, v -> openMenu()));
        root.addView(bar);

        status = new TextView(this);
        status.setPadding(pad, 0, pad, dp(6));
        status.setTextColor(th.muted);
        status.setTextSize(12);
        status.setTypeface(tf);
        root.addView(status);

        body = new FrameLayout(this);
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));

        nav = new LinearLayout(this);
        root.addView(nav);
        buildNav();

        frame.addView(root);
        setContentView(frame);
        frame.setAlpha(0f);
        frame.animate().alpha(1f).setDuration(350).start();
    }

    private LinearLayout nav;
    private void buildNav() {
        Theme mode = th;
        if (th.light) th = GREEN_BAR;
        fillNav();
        th = mode;
    }

    private void fillNav() {
        nav.removeAllViews();
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(dp(10), dp(8), dp(10), dp(10));
        LinearLayout in = new LinearLayout(this);
        in.setPadding(dp(8), dp(6), dp(8), dp(6));
        in.setBackground(new BlobDrawable(7, getResources().getDisplayMetrics().density, blend(th.card, th.accent, 0.12f), th.card, th.line));
        String[][] tabs = {{"feed", "Feed"}, {"themes", "Themen"}, {"notes", "Notizen"}};
        for (String[] t : tabs) {
            boolean on = page.equals(t[0]) || (t[0].equals("notes") && page.equals("edit")) || (t[0].equals("feed") && page.equals("article"));
            TextView b = pill(t[1], on, v -> { if (page.equals("edit")) saveEditor(); show(null); go(t[0]); });
            b.setTextSize(15);
            if (!on) ((Pebble) b.getBackground()).set(0, 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(dp(4), 0, dp(4), 0);
            in.addView(b, lp);
        }
        nav.addView(in, new LinearLayout.LayoutParams(-1, -2));
    }

    private ScrollView scroller() {
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(12), dp(4), dp(12), dp(30));
        list.setLayoutTransition(new LayoutTransition());
        sv.addView(list);
        return sv;
    }

    private void render(boolean animate) {
        body.removeAllViews();
        View v;
        if (page.equals("themes")) v = themesPage();
        else if (page.equals("notes")) v = notesPage();
        else if (page.equals("edit")) v = editorPage();
        else if (page.equals("article")) v = articlePage();
        else v = feedPage(animate);
        body.addView(v);
        v.setAlpha(0f);
        v.setTranslationX(dp(12));
        v.animate().alpha(1f).translationX(0).setInterpolator(new DecelerateInterpolator()).setDuration(300).start();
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
        p.setBackground(new Pebble(txt.hashCode(), getResources().getDisplayMetrics().density,
                on ? (th.accent & 0x00FFFFFF) | 0x22000000 : 0, on ? th.accent : th.line));
        p.setOnClickListener(l);
        return p;
    }

    private boolean isOn(Topic t) { return prefs.getBoolean("t:" + t.name, t.def); }

    // Zeilenumbrechende Anordnung für Themen-Chips
    static class Flow extends android.view.ViewGroup {
        final int gap;
        Flow(android.content.Context c, int gap) { super(c); this.gap = gap; }
        @Override protected void onMeasure(int ws, int hs) {
            int max = MeasureSpec.getSize(ws) - getPaddingLeft() - getPaddingRight(), x = 0, y = 0, row = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                c.measure(MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED);
                if (x + c.getMeasuredWidth() > max && x > 0) { x = 0; y += row + gap; row = 0; }
                x += c.getMeasuredWidth() + gap;
                row = Math.max(row, c.getMeasuredHeight());
            }
            setMeasuredDimension(MeasureSpec.getSize(ws), y + row + getPaddingTop() + getPaddingBottom());
        }
        @Override protected void onLayout(boolean ch, int l, int t, int r, int b) {
            int max = r - l - getPaddingLeft() - getPaddingRight(), x = 0, y = 0, row = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                if (x + c.getMeasuredWidth() > max && x > 0) { x = 0; y += row + gap; row = 0; }
                c.layout(getPaddingLeft() + x, getPaddingTop() + y, getPaddingLeft() + x + c.getMeasuredWidth(), getPaddingTop() + y + c.getMeasuredHeight());
                x += c.getMeasuredWidth() + gap;
                row = Math.max(row, c.getMeasuredHeight());
            }
        }
    }

    // ---------- Feed: nach Themen sortiert ----------
    private View feedPage(boolean animate) {
        ScrollView sv = scroller();
        // Themen-Leiste: "Alle" oder nur ein Thema
        List<String> topics = new ArrayList<>();
        for (Item it : items) if (!topics.contains(it.topic)) topics.add(it.topic);
        LinearLayout chips = new LinearLayout(this);
        chips.addView(pill("Alle", filter == null && crest == null, v -> { show(null); render(true); }));
        for (String t : topics) {
            chips.addView(space(6));
            boolean sel = t.equals(filter) || (crest != null && crest.contains(t));
            TextView ch = pill(t, sel, v -> { show(t); render(true); });
            int cc = gcol(groupOf(t));
            ch.setTextColor(sel ? cc : blend(cc, th.muted, 0.35f));
            ((Pebble) ch.getBackground()).set(sel ? (cc & 0x00FFFFFF) | 0x33000000 : (cc & 0x00FFFFFF) | 0x10000000, sel ? cc : (cc & 0x00FFFFFF) | 0x66000000);
            chips.addView(ch);
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(chips);
        // Suchleiste: Stichwort in allen geladenen Artikeln + Wissenssammlung (Wikipedia)
        EditText search = field("Stichwort suchen …", query);
        search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        search.setOnEditorActionListener((tv, act, ev) -> {
            query = tv.getText().toString().trim();
            if (!query.isEmpty() && !query.equals(netQ)) searchNet(query);
            ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(tv.getWindowToken(), 0);
            render(true);
            return true;
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.setMargins(dp(4), 0, dp(4), dp(8));
        list.addView(search, slp);
        if (!query.isEmpty()) {
            String ql = query.toLowerCase();
            List<Item> hits = new ArrayList<>();
            for (Item it : items) if ((it.title + " " + it.text + " " + it.topic).toLowerCase().contains(ql)) hits.add(it);
            LinearLayout row = new LinearLayout(this);
            String q = query;
            row.addView(pill("✕ Suche beenden", false, v -> { query = ""; render(true); }));
            row.addView(space(6));
            row.addView(pill("Wissen: Wikipedia", true, v -> startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://de.wikipedia.org/w/index.php?search=" + Uri.encode(q))))));
            row.addView(space(6));
            row.addView(pill("Bücher dazu", false, v -> startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/search?tbm=bks&q=" + Uri.encode(q))))));
            android.widget.HorizontalScrollView rs = new android.widget.HorizontalScrollView(this);
            rs.setHorizontalScrollBarEnabled(false);
            rs.addView(row);
            list.addView(rs);
            list.addView(section(hits.size() + " Treffer für „" + q + "“"));
            for (int k = 0; k < hits.size(); k++) list.addView(card(hits.get(k), k));
            list.addView(section("Frisch aus dem Netz"));
            if (netHits.isEmpty()) list.addView(label(netBusy ? "Suche läuft …" : "Nichts gefunden", 14, th.muted, tf));
            for (int k = 0; k < netHits.size(); k++) list.addView(card(netHits.get(k), hits.size() + k));
            status.setText((hits.size() + netHits.size()) + " Treffer");
            return sv;
        }
        list.addView(hs);

        int shown = 0, i = 0;
        for (String t : topics) {
            if (filter != null && !t.equals(filter)) continue;
            if (crest != null && !crest.contains(t)) continue;
            List<Item> its = new ArrayList<>();
            for (Item it : items) if (it.topic.equals(t)) its.add(it);
            list.addView(section(t));
            int max = filter == null && crest == null ? 3 : its.size();
            for (int k = 0; k < Math.min(max, its.size()); k++) {
                View v = card(its.get(k), shown);
                list.addView(v);
                shown++;
                if (animate) {
                    v.setAlpha(0f);
                    v.setTranslationY(dp(20));
                    v.animate().alpha(1f).translationY(0).setStartDelay(Math.min(i++, 10) * 50L)
                            .setInterpolator(new DecelerateInterpolator()).setDuration(420).start();
                }
            }
            if (its.size() > max) {
                TextView more = pill("Mehr zu " + t + " (" + (its.size() - max) + ")", false, v -> { show(t); render(true); });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
                lp.gravity = Gravity.END;
                lp.setMargins(0, dp(2), dp(8), dp(6));
                list.addView(more, lp);
            }
        }
        videoSection();
        status.setText(items.isEmpty() ? "Lade deinen Feed …" : shown + " Meldungen · antippen für mehr. " + err);
        return sv;
    }

    /** Gezeichnetes Bild zu einem Thema, 0 = keins. */
    private int art(String topic) {
        switch (topic) {
            case "Feiertage weltweit": return R.drawable.art_feiertage;
            case "Japan": return R.drawable.art_japan;
            case "Mittelalter": return R.drawable.art_mittelalter;
            case "Mythen & Sagen": return R.drawable.art_mythen;
            case "Physik": return R.drawable.art_physik;
            case "Nachrichten Österreich": return R.drawable.art_oesterreich;
            case "Nachrichten Deutschland": return R.drawable.art_deutschland;
            case "Kelten": return R.drawable.art_kelten;
            case "Chinesische Kultur": return R.drawable.art_china;
            case "KI & Technik": return R.drawable.art_ki;
            case "Medizin & Gesundheit": return R.drawable.art_medizin;
            case "TCM": return R.drawable.art_tcm;
            case "Mathe": case "Mathe-Facts": case "Mathe-Mysterien": return R.drawable.art_mathe;
            case "Spiritualität": return R.drawable.art_spiritualitaet;
            case "Religionen weltweit": case "Buddhismus": case "Judentum":
            case "Hinduismus": case "Taoismus": case "Naturreligionen": return R.drawable.art_religionen;
            case "Islam": return R.drawable.art_islam;
            case "Christentum": return R.drawable.art_christentum;
            case "Psychologie": case "C. G. Jung": return R.drawable.art_psychologie;
            case "Geburtstage heute": return R.drawable.art_geburtstag;
            case "Heute vor X Jahren": case "Geschichte & Archäologie": case "Antike Kulturen": case "Griechenland": return R.drawable.art_geschichte;
            case "Verschwörungen & Aliens": return R.drawable.art_mysterien;
            case "YouTube-Vorschläge": return R.drawable.art_videos;
            // der Uhrturm passt nur zu Graz
            case "Meine Stadt: aktuell": return isGraz() ? R.drawable.art_stadt : R.drawable.art_nachrichten;
            case "Fakten über meine Umgebung": return isGraz() ? R.drawable.art_stadt : R.drawable.art_geschichte;
        }
        // ganze Gruppen mit einem gemeinsamen Bild
        switch (GROUPS[groupOf(topic)][0]) {
            case "Musik": return R.drawable.art_musik;
            case "Spiele": return R.drawable.art_spiele;
            default: return 0;
        }
    }

    private boolean isGraz() { return "Graz".equalsIgnoreCase(prefs.getString("city", "Graz")); }

    /** Rundes Wappen zu einem Thema, 0 = keins. */
    private int badge(String topic) {
        for (Crest c : Crest.ALL) if (java.util.Arrays.asList(c.topics).contains(topic)) return c.key.equals("stadt") && !isGraz() ? 0 : c.image;
        return 0;
    }

    private View section(String t) {
        int col = gcol(groupOf(t));
        LinearLayout s = new LinearLayout(this);
        s.setGravity(Gravity.CENTER_VERTICAL);
        s.setPadding(dp(8), dp(18), dp(8), dp(4));
        int badge = badge(t);
        if (badge != 0) {
            android.widget.ImageView m = new android.widget.ImageView(this);
            m.setImageResource(badge);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(dp(76), dp(76));
            mp.rightMargin = dp(12);
            s.addView(m, mp);
        }
        TextView h = new TextView(this);
        h.setText(t);
        h.setTextSize(19);
        h.setTypeface(hf);
        h.setTextColor(col);
        s.addView(h);
        View line = new View(this);
        line.setBackground(new Wave(col, getResources().getDisplayMetrics().density, t.hashCode()));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(10), 1);
        lp.setMargins(dp(12), dp(4), 0, 0);
        s.addView(line, lp);
        return s;
    }

    // ---------- Themen-Seite ----------
    private View themesPage() {
        ScrollView sv = scroller();
        list.setPadding(dp(20), dp(4), dp(20), dp(30));
        list.addView(label("Was interessiert dich?", 22, th.title, hf));
        list.addView(label("Antippen zum An- und Ausschalten.", 13, th.muted, tf));
        for (int gi = 0; gi < GROUPS.length - 1; gi++) {
            final int col = gcol(gi);
            TextView gh = label(GROUPS[gi][0], 15, col, hf);
            gh.setPadding(dp(4), dp(14), 0, dp(6));
            list.addView(gh);
            Flow f = new Flow(this, dp(8));
            for (Topic t : TOPICS) {
                if (groupOf(t.name) != gi) continue;
                TextView c = pill(t.name, false, null);
                Runnable paint = () -> {
                    boolean on = isOn(t);
                    c.setTextColor(on ? col : th.muted);
                    ((Pebble) c.getBackground()).set(on ? (col & 0x00FFFFFF) | 0x30000000 : (col & 0x00FFFFFF) | 0x0A000000, on ? col : (col & 0x00FFFFFF) | 0x44000000);
                };
                paint.run();
                c.setOnClickListener(v -> {
                    prefs.edit().putBoolean("t:" + t.name, !isOn(t)).apply();
                    dirty = true;
                    paint.run();
                    c.animate().scaleX(1.08f).scaleY(1.08f).setDuration(120).withEndAction(() -> c.animate().scaleX(1f).scaleY(1f).setDuration(160).start()).start();
                });
                f.addView(c);
            }
            list.addView(f);
        }

        list.addView(label("Eigene Begriffe", 18, th.title, hf));
        Flow own = new Flow(this, dp(8));
        Runnable[] fillOwn = new Runnable[1];
        fillOwn[0] = () -> {
            own.removeAllViews();
            for (String o : ownTerms()) own.addView(pill(o + "  ×", true, v -> {
                List<String> l = ownTerms(); l.remove(o); saveOwn(l); dirty = true; fillOwn[0].run();
            }));
        };
        fillOwn[0].run();
        list.addView(own);
        LinearLayout addRow = new LinearLayout(this);
        addRow.setGravity(Gravity.CENTER_VERTICAL);
        EditText in = field("z. B. Stoizismus, Mondfahrt", "");
        addRow.addView(in, new LinearLayout.LayoutParams(0, -2, 1));
        addRow.addView(space(8));
        addRow.addView(pill("+", true, v -> {
            String w = in.getText().toString().trim();
            if (w.length() > 1) { List<String> l = ownTerms(); for (String p : w.split(",")) if (p.trim().length() > 1 && !l.contains(p.trim())) l.add(p.trim()); saveOwn(l); dirty = true; in.setText(""); fillOwn[0].run(); }
        }));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, -2);
        alp.topMargin = dp(8);
        list.addView(addRow, alp);

        list.addView(label("Vorschläge", 13, th.muted, tf));
        Flow sug = new Flow(this, dp(8));
        Random sr = new Random();
        Set<String> used = new HashSet<>();
        for (int i = 0; i < 6; i++) {
            String q = DISCOVER[sr.nextInt(DISCOVER.length)];
            if (!used.add(q)) continue;
            sug.addView(pill("+ " + q, false, v -> {
                List<String> l = ownTerms(); if (!l.contains(q)) l.add(q); saveOwn(l); dirty = true; fillOwn[0].run(); v.setAlpha(0.3f);
            }));
        }
        list.addView(sug);

        list.addView(label("Deine Stadt", 18, th.title, hf));
        EditText city = field("Stadt", prefs.getString("city", "Graz"));
        city.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(android.text.Editable e) { prefs.edit().putString("city", e.toString().trim()).apply(); dirty = true; }
        });
        list.addView(city);

        TextView done = pill("Feed laden", true, v -> go("feed"));
        done.setTextSize(16);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, -2);
        dlp.topMargin = dp(22);
        list.addView(done, dlp);
        status.setText("Themen wählen");
        return sv;
    }

    private EditText field(String hint, String val) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(val);
        e.setSingleLine(true);
        e.setTextColor(th.title);
        e.setHintTextColor(th.muted);
        e.setTypeface(tf);
        e.setTextSize(15);
        e.setBackground(new Pebble(hint.hashCode(), getResources().getDisplayMetrics().density, 0x14FFFFFF, th.line));
        e.setPadding(dp(16), dp(10), dp(16), dp(10));
        return e;
    }

    private List<String> ownTerms() {
        List<String> l = new ArrayList<>();
        for (String o : prefs.getString("own", "").split(",")) if (o.trim().length() > 1) l.add(o.trim());
        return l;
    }
    private void saveOwn(List<String> l) { prefs.edit().putString("own", String.join(", ", l)).apply(); }

    // ---------- Notizen ----------
    private JSONArray notes() {
        try { return new JSONArray(prefs.getString("notes", "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    private void saveNotes(JSONArray a) { prefs.edit().putString("notes", a.toString()).apply(); }

    private void addNote(String text) {
        try {
            JSONArray a = notes();
            JSONArray n = new JSONArray();
            n.put(new JSONObject().put("t", text).put("d", System.currentTimeMillis()));
            for (int i = 0; i < a.length(); i++) n.put(a.get(i));
            saveNotes(n);
        } catch (Exception ignored) { }
    }

    private View notesPage() {
        ScrollView sv = scroller();
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(8), 0, dp(8), 0);
        TextView h = label("Notizen", 22, th.title, hf);
        top.addView(h, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(pill("+ Neu", true, v -> { editing = -2; go("edit"); }));
        list.addView(top);
        JSONArray a = notes();
        if (a.length() == 0) {
            TextView e = label("Noch leer. Tipp auf „+ Neu“ oder bei einem Artikel auf „Notiz“.", 14, th.muted, tf);
            e.setPadding(dp(8), dp(16), dp(8), 0);
            list.addView(e);
        }
        java.text.DateFormat df = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            String txt = o.optString("t");
            String[] lines = txt.split("\n", 2);
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setPadding(dp(24), dp(18), dp(24), dp(18));
            c.setBackground(new BlobDrawable(txt.hashCode() + i, getResources().getDisplayMetrics().density, blend(th.card, th.accent, 0.07f), th.card, th.line));
            TextView d = label(df.format(new java.util.Date(o.optLong("d"))), 11, th.accent, hf);
            d.setPadding(0, 0, 0, 0);
            c.addView(d);
            TextView t = label(lines[0].isEmpty() ? "Ohne Titel" : lines[0], 18, th.title, hf);
            t.setPadding(0, dp(2), 0, 0);
            c.addView(t);
            if (lines.length > 1 && !lines[1].trim().isEmpty()) {
                TextView p = label(lines[1].trim(), 14, th.body, tf);
                p.setMaxLines(2);
                p.setEllipsize(android.text.TextUtils.TruncateAt.END);
                c.addView(p);
            }
            final int idx = i;
            c.setOnClickListener(v -> { editing = idx; go("edit"); });
            c.setOnLongClickListener(v -> {
                new android.app.AlertDialog.Builder(this).setMessage("Notiz löschen?")
                        .setPositiveButton("Löschen", (dl, w) -> {
                            JSONArray n = new JSONArray(), cur = notes();
                            for (int k = 0; k < cur.length(); k++) if (k != idx) n.put(cur.opt(k));
                            saveNotes(n);
                            render(false);
                        }).setNegativeButton("Abbrechen", null).show();
                return true;
            });
            list.addView(c, cardParams(i));
        }
        status.setText(a.length() + " Notizen · lange drücken zum Löschen");
        return sv;
    }

    private View editorPage() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(16), dp(4), dp(16), dp(8));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(pill("← Notizen", false, v -> { saveEditor(); go("notes"); }));
        top.addView(space(8));
        View sp = new View(this);
        top.addView(sp, new LinearLayout.LayoutParams(0, 1, 1));
        top.addView(pill("Fertig", true, v -> { saveEditor(); go("notes"); }));
        l.addView(top);
        editor = new EditText(this);
        editor.setGravity(Gravity.TOP);
        editor.setHint("Titel\nDeine Gedanken …");
        editor.setTextColor(th.title);
        editor.setHintTextColor(th.muted);
        editor.setTypeface(tf);
        editor.setTextSize(17);
        editor.setLineSpacing(0, 1.2f);
        editor.setPadding(dp(24), dp(20), dp(24), dp(20));
        editor.setBackground(new BlobDrawable(99, getResources().getDisplayMetrics().density, blend(th.card, th.accent, 0.05f), th.card, th.line));
        if (editing >= 0) editor.setText(notes().optJSONObject(editing) != null ? notes().optJSONObject(editing).optString("t") : "");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 0, 1);
        lp.topMargin = dp(10);
        l.addView(editor, lp);
        status.setText("Erste Zeile = Titel");
        editor.requestFocus();
        return l;
    }

    private void saveEditor() {
        if (editor == null) return;
        String t = editor.getText().toString().trim();
        try {
            JSONArray a = notes();
            if (editing >= 0 && editing < a.length()) {
                if (t.isEmpty()) {
                    JSONArray n = new JSONArray();
                    for (int k = 0; k < a.length(); k++) if (k != editing) n.put(a.opt(k));
                    saveNotes(n);
                } else { a.getJSONObject(editing).put("t", t); saveNotes(a); }
            } else if (!t.isEmpty()) addNote(t);
        } catch (Exception ignored) { }
        editor = null;
        editing = -1;
        ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(frame.getWindowToken(), 0);
    }

    // ---------- Menü ✦: Schrift + Look (gleitet weich von unten herein) ----------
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

        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        for (int which = 0; which < 2; which++) {
            final String key = which == 0 ? "fh" : "ft";
            c.addView(label(which == 0 ? "Schrift Überschriften" : "Schrift Text", 16, th.title, hf));
            Flow fr = new Flow(this, dp(6));
            int cur = prefs.getInt(key, -1);
            for (int i = -1; i < FONT_NAMES.length; i++) {
                final int k = i;
                TextView pl = pill(i < 0 ? "Standard" : FONT_NAMES[i], cur == i, v -> {
                    prefs.edit().putInt(key, k).apply();
                    rebuild(true);
                });
                if (i >= 0) pl.setTypeface(Typeface.create(FONT_FAM[i], which == 0 ? Typeface.BOLD : Typeface.NORMAL));
                fr.addView(pl);
            }
            c.addView(fr);
        }
        c.addView(label("Modus", 16, th.title, hf));
        Flow looks = new Flow(this, dp(6));
        for (int i = 0; i < THEMES.length; i++) {
            final int k = i;
            looks.addView(pill(THEMES[i].name, THEMES[i] == th, v -> {
                prefs.edit().putInt("mode", k).apply();
                th = THEMES[k];
                rebuild(true);
            }));
        }
        c.addView(looks);
        sheet.addView(c);

        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, -2);
        slp.gravity = Gravity.BOTTOM;
        dim.addView(sheet, slp);
        frame.addView(dim);
        menu = dim;
        dim.setAlpha(0f);
        dim.animate().alpha(1f).setDuration(250).start();
        sheet.setTranslationY(dp(400));
        sheet.animate().translationY(0).setInterpolator(new DecelerateInterpolator(2f)).setDuration(420).start();
    }

    private void rebuild(boolean reopenMenu) {
        menu = null;
        build();
        render(false);
        if (updUrl != null) showUpdate(updTag, updUrl);
        if (reopenMenu) openMenu();
    }

    private void closeMenu() {
        View m = menu;
        menu = null;
        if (m == null) return;
        m.animate().alpha(0f).setDuration(220).withEndAction(() -> frame.removeView(m)).start();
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
        // Quellen der gewählten Interessen + eigene Themen
        Map<String, String> feeds = new LinkedHashMap<>();
        Map<String, String> topicOf = new java.util.HashMap<>();
        List<String> words = new ArrayList<>();
        for (Topic t : TOPICS) if (isOn(t) || guests.contains(t.name)) for (String f : t.feeds) { String[] kv = f.split("=", 2); feeds.put(kv[0], kv[1].replace("{CITY}", prefs.getString("city", "Graz"))); topicOf.put(kv[0], t.name); }
        for (String o : prefs.getString("own", "").split(",")) {
            o = o.trim();
            if (o.length() > 1) { feeds.put(o, "gn:" + o); topicOf.put(o, o); words.add(Pattern.quote(o)); }
        }
        // Wappen-Thema, das (noch) nicht in der Themen-Liste steht: per Suche laden
        for (String g : guests) if (!topicOf.containsValue(g)) { feeds.put(g, "gn:" + g); topicOf.put(g, g); }
        for (Topic t : TOPICS) if (isOn(t) && t.feeds[0].contains("gn:")) words.add(Pattern.quote(t.name.split(" ")[0]));
        hl = Pattern.compile("(\\b\\d[\\d.,]*\\s?(%|Prozent|Euro|Millionen|Milliarden|Jahre|Jahren)?)" +
                (words.isEmpty() ? "" : "|(" + String.join("|", words) + ")"), Pattern.CASE_INSENSITIVE);
        if (feeds.isEmpty()) { items = new ArrayList<>(); page = "themes"; buildNav(); render(true); status.setText("Wähl zuerst deine Themen"); return; }
        items = new ArrayList<>();
        if (page.equals("feed")) render(false);
        // zuerst den zuletzt geladenen Feed sofort zeigen
        List<Item> cached = readCache();
        cached.removeIf(it -> !feeds.containsKey(it.key));
        if (!cached.isEmpty()) { items = cached; if (page.equals("feed")) render(true); status.setText("Aktualisiere …"); }
        pool.execute(() -> {
            Map<String, List<Item>> got = new LinkedHashMap<>();
            StringBuilder e = new StringBuilder();
            // alle Quellen gleichzeitig laden statt nacheinander
            ExecutorService net = Executors.newFixedThreadPool(8);
            Map<String, java.util.concurrent.Future<List<Item>>> fut = new LinkedHashMap<>();
            for (Map.Entry<String, String> f : feeds.entrySet()) {
                if (f.getValue().equals("none")) continue;
                fut.put(f.getKey(), net.submit(() -> {
                List<Item> g = new ArrayList<>();
                for (String u : f.getValue().split("\\|")) {
                    try {
                        if (u.equals("wiki")) g = wiki("selected");
                        else if (u.equals("wikibirths")) g = wiki("births");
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
                String tp = topicOf.containsKey(f.getKey()) ? topicOf.get(f.getKey()) : f.getKey();
                for (Item it : g) { it.key = f.getKey(); it.topic = tp; it.group = groupOf(tp); }
                return g;
                }));
            }
            for (Map.Entry<String, java.util.concurrent.Future<List<Item>>> en : fut.entrySet()) {
                List<Item> g;
                try { g = en.getValue().get(15, java.util.concurrent.TimeUnit.SECONDS); } catch (Exception x) { g = new ArrayList<>(); }
                if (g.isEmpty()) e.append(en.getKey()).append(" nicht erreichbar. ");
                else got.put(en.getKey(), g);
            }
            net.shutdownNow();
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
            // sortiert: nach Gruppe, darin nach Lern-Gewicht
            java.util.Collections.sort(mixed, (a, b2) -> a.group != b2.group ? a.group - b2.group : Float.compare(score.get(a), score.get(b2)));
            if (!mixed.isEmpty()) writeCache(mixed);
            ui.post(() -> { if (mixed.isEmpty() && !items.isEmpty()) { status.setText("Offline – letzter Stand"); return; } items = mixed; err = e.toString(); if (page.equals("feed")) render(true); });
        });
    }

    private void writeCache(List<Item> l) {
        try {
            org.json.JSONArray a = new org.json.JSONArray();
            for (Item it : l) a.put(new org.json.JSONObject().put("s", it.source).put("t", it.title).put("x", it.text).put("f", it.full)
                    .put("l", it.link).put("i", it.image).put("k", it.key).put("p", it.topic).put("g", it.group).put("e", it.extra).put("o", it.origin));
            prefs.edit().putString("cache", a.toString()).apply();
        } catch (Exception ignored) { }
    }

    private List<Item> readCache() {
        List<Item> l = new ArrayList<>();
        try {
            org.json.JSONArray a = new org.json.JSONArray(prefs.getString("cache", "[]"));
            for (int i = 0; i < a.length(); i++) {
                org.json.JSONObject o = a.getJSONObject(i); Item it = new Item();
                it.source = o.optString("s"); it.title = o.optString("t"); it.text = o.optString("x"); it.full = o.optString("f");
                it.link = o.optString("l"); it.image = o.optString("i"); it.key = o.optString("k"); it.topic = o.optString("p");
                it.group = o.optInt("g"); it.extra = o.optString("e"); it.origin = o.optString("o"); l.add(it);
            }
        } catch (Exception ignored) { }
        return l;
    }

    private boolean learn(Item it, int n) {
        if (!it.key.isEmpty()) prefs.edit().putInt("w:" + it.key, prefs.getInt("w:" + it.key, 0) + n).apply();
        return true;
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

    // ---------- Themen-Gruppen mit eigener Farbe ----------
    private static String[][] GROUPS = {
            {"Nachrichten", "Nachrichten Österreich", "Nachrichten Deutschland", "Meine Stadt: aktuell"},
            {"Geschichte", "Heute vor X Jahren", "Geburtstage heute", "Fakten über meine Umgebung", "Geschichte & Archäologie", "Griechenland", "Antike Kulturen", "Kelten"},
            {"Wissen", "Wissenschaft", "Physik", "Mathe", "Mathe-Facts", "Mathe-Mysterien", "Sterne & Weltall", "Geologie", "Dinos"},
            {"Geist & Seele", "Psychologie", "C. G. Jung", "Spiritualität", "Religionen weltweit", "Buddhismus", "Christentum", "Islam", "Judentum", "Hinduismus", "Taoismus", "Naturreligionen"},
            {"Gesundheit", "TCM", "Medizin & Gesundheit"},
            {"Kultur", "Chinesische Kultur", "Asiatische Kultur", "Europäische Kultur"},
            {"Technik", "KI & Technik"},
            {"Musik", "Musik", "Rap-News", "Rock", "Metal"},
            {"Spiele", "Videospiele", "GTA 6", "Pokémon", "Magic: The Gathering", "Zelda", "Minecraft", "Nintendo", "PlayStation & Xbox", "Brettspiele"},
            {"Videos", "YouTube-Vorschläge"},
            {"Mysterien & Entdecken", "Verschwörungen & Aliens", "Entdecken"},
            {"Eigene"}};
    private static final int[] GROUP_COL = {0xFFD4A24C, 0xFFC8743E, 0xFF5FB3A6, 0xFFA486D6, 0xFF86B862, 0xFFD06A6A, 0xFF6A9BE0, 0xFFD86AB0, 0xFF4FC3E0, 0xFFE0584A, 0xFFB8C94A, 0xFFD8C890};

    private static int groupOf(String topic) {
        for (int g = 0; g < GROUPS.length; g++) for (int i = 1; i < GROUPS[g].length; i++) if (GROUPS[g][i].equals(topic)) return g;
        return GROUPS.length - 1;
    }
    private int gcol(int g) {
        return th.light ? blend(GROUP_COL[g % GROUP_COL.length], 0xFF06231F, 0.62f) : GROUP_COL[g % GROUP_COL.length];
    }

    private LinearLayout.LayoutParams cardParams(int i) {
        // leicht versetzt, damit es organisch fließt
        int[] off = {0, 6, 2, 8, 4};
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(dp(off[i % 5]), dp(6), dp(off[(i + 2) % 5]), dp(6));
        return lp;
    }

    private static String teaser(String s) {
        if (s == null || s.isEmpty()) return "";
        if (s.length() <= 180) return s;
        int cut = s.lastIndexOf(' ', 176);
        return s.substring(0, cut > 80 ? cut : 176) + " …";
    }

    private CharSequence dropCap(String s, int col) {
        android.text.SpannableStringBuilder b = new android.text.SpannableStringBuilder(mark(s));
        if (b.length() > 1) {
            b.setSpan(new android.text.style.RelativeSizeSpan(1.45f), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            b.setSpan(new ForegroundColorSpan(col), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            b.setSpan(new StyleSpan(Typeface.BOLD), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return b;
    }

    // Karte im Feed: Titel, Hashtags, Anreißer. Antippen öffnet die eigene Artikel-Seite.
    private View card(Item it, int idx) {
        int col = gcol(it.group);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(new BlobDrawable(it.title.hashCode(), getResources().getDisplayMetrics().density,
                blend(th.card, col, 0.09f), th.light ? 0xFFF3DFA8 : blend(th.card, 0xFF000000, 0.25f), (col & 0x00FFFFFF) | 0x77000000));
        c.setPadding(dp(24), dp(18), dp(24), dp(18));

        TextView src = new TextView(this);
        src.setText((it.origin.isEmpty() ? it.source : it.source + " · " + it.origin).toUpperCase());
        src.setTextSize(11);
        src.setLetterSpacing(0.12f);
        src.setTextColor(col);
        src.setTypeface(hf);
        c.addView(src);

        TextView t = new TextView(this);
        t.setText(markTitle(it.title));
        t.setTextSize(20);
        t.setTypeface(hf);
        t.setTextColor(th.title);
        t.setLineSpacing(0, 1.05f);
        t.setPadding(0, dp(3), 0, 0);
        c.addView(t);

        TextView tz = new TextView(this);
        tz.setText(teaser(it.text));
        tz.setTextSize(14);
        tz.setTypeface(tf, Typeface.ITALIC);
        tz.setTextColor(th.muted);
        tz.setMaxLines(3);
        tz.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tz.setPadding(0, dp(4), 0, 0);
        if (!it.text.isEmpty()) c.addView(tz);

        c.addView(hashRow(it, col, 12));

        c.setOnClickListener(v -> {
            learn(it, 1);
            c.animate().scaleX(1.015f).scaleY(1.015f).setDuration(140).withEndAction(() -> {
                c.setScaleX(1f); c.setScaleY(1f);
                openArticle(it);
            }).start();
        });
        c.setLayoutParams(cardParams(idx));
        return c;
    }

    // Hashtags: Thema + die wichtigsten Wörter aus dem Titel
    private List<String> tags(Item it) {
        List<String> out = new ArrayList<>();
        out.add(tagOf(it.topic.isEmpty() ? it.source : it.topic));
        List<String> w = new ArrayList<>();
        Matcher m = Pattern.compile("[\\p{L}][\\p{L}\\-]{4,}").matcher(it.title);
        while (m.find()) if (!STOP.contains(m.group().toLowerCase())) w.add(m.group());
        java.util.Collections.sort(w, (a, b) -> b.length() - a.length());
        for (String x : w) { String tg = tagOf(x); if (!out.contains(tg) && out.size() < 3) out.add(tg); }
        return out;
    }

    private TextView hashRow(Item it, int col, int size) {
        TextView h = new TextView(this);
        StringBuilder b = new StringBuilder();
        for (String tg : tags(it)) b.append("#").append(tg).append("   ");
        h.setText(b.toString().trim());
        h.setTextSize(size);
        h.setTypeface(tf);
        h.setTextColor(blend(col, th.muted, 0.2f));
        h.setPadding(0, dp(6), 0, 0);
        return h;
    }

    private static String tagOf(String k) {
        k = k.toLowerCase().replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss");
        k = k.replaceAll("[^a-z0-9]", "");
        return k.isEmpty() ? "news" : k;
    }

    // ---------- Eigene Artikel-Seite ----------
    private Item article;
    private void openArticle(Item it) { article = it; page = "article"; buildNav(); render(true); }

    private View articlePage() {
        Item it = article;
        int col = gcol(it.group);
        ScrollView sv = scroller();
        list.setPadding(dp(14), dp(4), dp(14), dp(30));
        TextView back = pill("← zurück", false, v -> go("feed"));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.bottomMargin = dp(8);
        list.addView(back, blp);

        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(24), dp(22), dp(24), dp(24));
        c.setBackground(new BlobDrawable(it.link.hashCode(), getResources().getDisplayMetrics().density,
                blend(th.card, col, 0.08f), th.light ? 0xFFF3DFA8 : blend(th.card, 0xFF000000, 0.25f), (col & 0x00FFFFFF) | 0x77000000));

        // ein einfaches Bild (aus dem Feed oder der Original-Seite)
        android.widget.ImageView img = new android.widget.ImageView(this);
        img.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        img.setVisibility(View.GONE);
        img.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v, android.graphics.Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(26)); }
        });
        img.setClipToOutline(true);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, dp(190));
        ilp.bottomMargin = dp(14);
        c.addView(img, ilp);
        // Themen-Bild zeigen, bis (oder falls nie) ein echtes Bild da ist
        int art = art(it.topic);
        if (art != 0) {
            ilp.height = -2;
            img.setAdjustViewBounds(true);
            img.setImageResource(art);
            img.setVisibility(View.VISIBLE);
        }

        TextView src = label((it.origin.isEmpty() ? it.source : it.source + " · " + it.origin).toUpperCase(), 11, col, hf);
        src.setLetterSpacing(0.12f);
        src.setPadding(0, 0, 0, 0);
        c.addView(src);
        TextView t = label("", 25, th.title, hf);
        t.setText(markTitle(it.title));
        t.setLineSpacing(0, 1.05f);
        t.setPadding(0, dp(4), 0, 0);
        c.addView(t);
        c.addView(hashRow(it, col, 13));

        TextView body = new TextView(this);
        body.setTextSize(16);
        body.setTypeface(tf);
        body.setTextColor(th.body);
        body.setLineSpacing(0, 1.3f);
        body.setPadding(0, dp(14), 0, 0);
        String start = it.reader != null ? it.reader : (it.full.isEmpty() ? it.text : it.full);
        body.setText(dropCap(start.isEmpty() ? "Für diesen Artikel gibt es nur den Titel. Tipp auf „Original“." : start, col));
        c.addView(body);

        TextView more = pill("Weiterlesen", true, null);
        more.setVisibility(View.GONE);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-2, -2);
        mlp.topMargin = dp(10);
        c.addView(more, mlp);

        Flow acts = new Flow(this, dp(8));
        acts.setPadding(0, dp(16), 0, 0);
        acts.addView(pill("Notiz", false, v -> { addNote(it.title + "\n" + it.text + "\n" + it.link); ((TextView) v).setText("Gemerkt ✓"); }));
        acts.addView(pill("▶ Videos dazu", false, v -> startAct(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(String.join(" ", tags(it))))))));
        acts.addView(pill("Original", true, v -> { learn(it, 2); startAct(new Intent(Intent.ACTION_VIEW, Uri.parse(it.link))); }));
        c.addView(acts);
        list.addView(c);

        // Ähnliche Artikel: gleiches Thema oder gleiche Hashtags
        List<Item> sim = new ArrayList<>();
        List<String> mine = tags(it);
        for (Item o : items) {
            if (o == it) continue;
            boolean same = o.topic.equals(it.topic);
            for (String tg : tags(o)) if (mine.subList(1, mine.size()).contains(tg)) same = true;
            if (same) sim.add(o);
            if (sim.size() >= 4) break;
        }
        if (!sim.isEmpty()) {
            list.addView(section("Ähnliche Artikel"));
            int i = 0;
            for (Item o : sim) {
                int oc = gcol(o.group);
                LinearLayout m = new LinearLayout(this);
                m.setOrientation(LinearLayout.VERTICAL);
                m.setPadding(dp(22), dp(14), dp(22), dp(14));
                m.setBackground(new BlobDrawable(o.title.hashCode(), getResources().getDisplayMetrics().density,
                        blend(th.card, oc, 0.12f), th.card, (oc & 0x00FFFFFF) | 0x66000000));
                TextView ms = label(o.source.toUpperCase(), 10, oc, hf);
                ms.setPadding(0, 0, 0, 0);
                m.addView(ms);
                TextView mt = label(o.title, 16, th.title, hf);
                mt.setPadding(0, dp(2), 0, 0);
                m.addView(mt);
                m.setOnClickListener(v -> { learn(o, 1); openArticle(o); });
                list.addView(m, cardParams(i++));
            }
        }
        status.setText(it.topic);

        // Mehr Text und Bild von der Original-Seite holen (nicht bei Google-News-Weiterleitungen)
        pool.execute(() -> {
            try {
                String imgUrl = it.image;
                if (it.reader == null && !it.link.contains("news.google.com")) {
                    String html = get(it.link);
                    if (imgUrl.isEmpty()) {
                        Matcher om = Pattern.compile("<meta[^>]+(?:property|name)=[\"']og:image[\"'][^>]*content=[\"']([^\"']+)").matcher(html);
                        if (om.find()) imgUrl = om.group(1);
                    }
                    StringBuilder sb = new StringBuilder();
                    Matcher pm = Pattern.compile("<p[^>]*>(.*?)</p>", Pattern.DOTALL).matcher(html);
                    while (pm.find() && sb.length() < 12000) {
                        String para = clean(pm.group(1));
                        if (para.length() < 70 || para.contains("Cookie") || para.contains("©") || para.contains("Newsletter")) continue;
                        if (sb.length() > 0) sb.append("\n\n");
                        sb.append(para);
                    }
                    if (sb.length() > start.length() + 100) it.reader = sb.toString();
                    it.image = imgUrl;
                }
                android.graphics.Bitmap bm = imgUrl.isEmpty() ? null : bitmap(imgUrl);
                ui.post(() -> {
                    if (article != it || !page.equals("article")) return;
                    if (bm != null) { ilp.height = dp(190); img.setAdjustViewBounds(false); img.setLayoutParams(ilp); img.setImageBitmap(bm); img.setVisibility(View.VISIBLE); img.setAlpha(0f); img.animate().alpha(1f).setDuration(400).start(); }
                    if (it.reader != null) {
                        // kleiner, feiner Artikel: erst die ersten Absätze, dann "Weiterlesen"
                        String[] ps = it.reader.split("\n\n");
                        StringBuilder sh = new StringBuilder();
                        for (int k = 0; k < Math.min(6, ps.length); k++) { if (k > 0) sh.append("\n\n"); sh.append(ps[k]); }
                        body.setText(dropCap(sh.toString(), col));
                        if (ps.length > 6) {
                            more.setVisibility(View.VISIBLE);
                            more.setOnClickListener(v -> { body.setText(dropCap(it.reader, col)); more.setVisibility(View.GONE); });
                        }
                    }
                });
            } catch (Exception ignored) { }
        });
        return sv;
    }

    private android.graphics.Bitmap bitmap(String url) {
        try {
            HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
            con.setConnectTimeout(8000);
            con.setReadTimeout(8000);
            con.setRequestProperty("User-Agent", "BackToBasic (Android)");
            try (InputStream in = con.getInputStream()) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) > 0 && bo.size() < 4_000_000; ) bo.write(buf, 0, n);
                byte[] d = bo.toByteArray();
                android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                android.graphics.BitmapFactory.decodeByteArray(d, 0, d.length, o);
                o.inSampleSize = Math.max(1, o.outWidth / 1080);
                o.inJustDecodeBounds = false;
                return android.graphics.BitmapFactory.decodeByteArray(d, 0, d.length, o);
            } finally { con.disconnect(); }
        } catch (Exception e) { return null; }
    }

    // Videos zu deinen Themen (Link zu YouTube)
    private void videoSection() {
        boolean on = false;
        for (Topic t : TOPICS) if (t.name.equals("YouTube-Vorschläge")) on = isOn(t);
        boolean asked = crest != null && crest.contains("YouTube-Vorschläge");
        if (!asked && (!on || filter != null || crest != null)) return;
        list.addView(section("YouTube-Vorschläge"));
        int col = gcol(groupOf("YouTube-Vorschläge"));
        LinearLayout f = new LinearLayout(this);
        f.setPadding(dp(6), dp(4), dp(6), dp(4));
        TextView tr = pill("▶ Trends DE", true, v -> startAct(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/feed/trending?gl=DE"))));
        tr.setTextColor(col);
        f.addView(tr);
        List<String> done = new ArrayList<>();
        for (Item it : items) {
            if (done.contains(it.topic) || done.size() >= 6) continue;
            done.add(it.topic);
            String q = it.topic.startsWith("Nachrichten") || it.topic.startsWith("Meine Stadt") ? it.topic : it.topic + " Doku";
            TextView v2 = pill("▶ " + it.topic, false, v -> startAct(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(q)))));
            v2.setTextColor(gcol(it.group));
            f.addView(space(8));
            f.addView(v2);
        }
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(f);
        list.addView(hs);
    }

    // ---------- Heute vor X Jahren (Wikipedia) ----------
    private List<Item> wiki(String kind) throws Exception {
        Calendar cal = Calendar.getInstance();
        int year = cal.get(Calendar.YEAR);
        String md = String.format("%02d/%02d", cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH));
        String json = null; String lang = "de";
        for (String lg : new String[]{"de", "en"}) {
            try { json = get("https://api.wikimedia.org/feed/v1/wikipedia/" + lg + "/onthisday/" + kind + "/" + md); lang = lg; break; }
            catch (Exception ignored) { }
        }
        if (json == null) return new ArrayList<>();
        JSONArray arr = new JSONObject(json).getJSONArray(kind);
        List<Item> out = new ArrayList<>();
        boolean births = kind.equals("births");
        // die Geburtstagsliste ist lang und nach Jahr sortiert: quer durch die Zeit auswählen
        int step = births ? Math.max(1, arr.length() / PER_FEED) : 1;
        for (int i = 0; i < arr.length() && out.size() < MAX_PARSE; i += step) {
            JSONObject o = arr.getJSONObject(i);
            int y = o.optInt("year");
            Item it = new Item();
            it.source = "Heute vor " + (year - y) + " Jahren" + (births ? " geboren" : "");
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

    // ---------- Organische Kieselform für Knöpfe ----------
    static class Pebble extends Drawable {
        private final float[] noise = new float[12]; private final float d;
        private int fill, stroke;
        Pebble(int seed, float density, int fill, int stroke) {
            Random r = new Random(seed);
            for (int i = 0; i < noise.length; i++) noise[i] = 1f + (r.nextFloat() * 2 - 1) * 0.035f;
            d = density; this.fill = fill; this.stroke = stroke;
        }
        void set(int fill, int stroke) { this.fill = fill; this.stroke = stroke; invalidateSelf(); }
        @Override public void draw(Canvas cv) {
            // wieder die klassische runde Form
            Rect b = getBounds();
            android.graphics.RectF r = new android.graphics.RectF(b.left + d, b.top + d, b.right - d, b.bottom - d);
            float rad = Math.min(r.height() / 2f, 40 * d);
            Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
            if ((fill >>> 24) != 0) { f.setColor(fill); cv.drawRoundRect(r, rad, rad, f); }
            if ((stroke >>> 24) != 0) {
                f.setStyle(Paint.Style.STROKE);
                f.setStrokeWidth(d);
                f.setColor(stroke);
                cv.drawRoundRect(r, rad, rad, f);
            }
        }
        @Override public void setAlpha(int al) { }
        @Override public void setColorFilter(ColorFilter cf) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // Wellenlinie statt gerader Linie
    static class Wave extends Drawable {
        private final int col; private final float d, ph;
        Wave(int col, float d, int seed) { this.col = col; this.d = d; ph = (seed & 255) / 40f; }
        @Override public void draw(Canvas cv) {
            Rect b = getBounds();
            Path p = new Path();
            float mid = b.exactCenterY();
            p.moveTo(b.left, mid);
            p.lineTo(b.right, mid);
            Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
            f.setStyle(Paint.Style.STROKE);
            f.setStrokeWidth(1.6f * d);
            f.setStrokeCap(Paint.Cap.ROUND);
            f.setShader(new LinearGradient(b.left, 0, b.right, 0, (col & 0x00FFFFFF) | 0xAA000000, col & 0x00FFFFFF, Shader.TileMode.CLAMP));
            cv.drawPath(p, f);
        }
        @Override public void setAlpha(int al) { }
        @Override public void setColorFilter(ColorFilter cf) { }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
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
        private final android.graphics.Bitmap leaf;   // Blattgold, nur im Gold Mode
        GearDrawable(Theme t, android.content.res.Resources gold) {
            this.t = t;
            leaf = gold == null ? null : android.graphics.BitmapFactory.decodeResource(gold, R.drawable.blattgold);
        }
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
            if (leaf != null) {
                android.graphics.BitmapShader sh = new android.graphics.BitmapShader(leaf, Shader.TileMode.MIRROR, Shader.TileMode.MIRROR);
                android.graphics.Matrix m = new android.graphics.Matrix();
                m.setScale(w / 640f, w / 640f);
                sh.setLocalMatrix(m);
                p.setShader(sh);
                cv.drawRect(r, p);
                p.setShader(null);
                p.setColor(0xBBF3DFA8);
                cv.drawRect(r, p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3);
            p.setColor(t.light ? 0x1F06332C : 0x1AC8963E);
            gear(cv, p, w * 0.95f, h * 0.12f, w * 0.28f, 14);
            gear(cv, p, w * 0.62f, h * 0.2f, w * 0.13f, 9);
            gear(cv, p, w * 0.05f, h * 0.72f, w * 0.33f, 16);
            gear(cv, p, w * 0.4f, h * 0.86f, w * 0.14f, 10);
            p.setColor(t.light ? 0x1806332C : 0x15B87333);
            gear(cv, p, w * 0.9f, h * 0.95f, w * 0.2f, 12);
            // Nieten am Rand
            p.setStyle(Paint.Style.FILL);
            p.setColor(t.light ? 0x5506332C : 0x33C8963E);
            for (int y = h / 24; y < h; y += h / 12) { cv.drawCircle(w * 0.02f, y, 4, p); cv.drawCircle(w * 0.98f, y, 4, p); }
            if (t.light) return;
            // Vignette
            p.setShader(new RadialGradient(w / 2f, h / 2f, (float) Math.hypot(w, h) * 0.6f,
                    new int[]{0x00000000, 0x00000000, 0x99000000}, new float[]{0f, 0.65f, 1f}, Shader.TileMode.CLAMP));
            cv.drawRect(r, p);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(ColorFilter cf) { }
        @Override public int getOpacity() { return PixelFormat.OPAQUE; }
    }

    private List<Item> fetch(String source, String url) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(6000);
        con.setReadTimeout(6000);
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
                    } else if (cur != null && cur.image.isEmpty() && ("enclosure".equals(tag) || "media:content".equals(tag) || "media:thumbnail".equals(tag))) {
                        String u = p.getAttributeValue(null, "url"), ty = p.getAttributeValue(null, "type");
                        if (u != null && (ty == null || ty.startsWith("image"))) cur.image = u;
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
        if (s.length() <= 320) return s;
        int cut = s.lastIndexOf(' ', 317);
        return s.substring(0, cut > 160 ? cut : 317).trim() + " …";
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
