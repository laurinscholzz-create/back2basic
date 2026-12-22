package at.news.textzuerst;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;

/** Ein Wappen: Bild + die Themen, die es in der App öffnet (das erste ist das Hauptthema). */
class Crest {
    static final String EXTRA = "crest";
    final String key, label;
    final int image;
    final String[] topics;

    private Crest(String key, String label, int image, String... topics) {
        this.key = key; this.label = label; this.image = image; this.topics = topics;
    }

    static final Crest[] ALL = {
            new Crest("oesterreich", "Österreich", R.drawable.w_oesterreich, "Nachrichten Österreich"),
            new Crest("deutschland", "Deutschland", R.drawable.w_deutschland, "Nachrichten Deutschland"),
            new Crest("geburtstag", "Geburtstage", R.drawable.w_geburtstag, "Geburtstage heute"),
            new Crest("geschichte", "Geschichte", R.drawable.w_geschichte, "Heute vor X Jahren", "Geschichte & Archäologie", "Antike Kulturen", "Griechenland"),
            new Crest("psychologie", "Psychologie", R.drawable.w_psychologie, "Psychologie", "C. G. Jung"),
            new Crest("kelten", "Kelten", R.drawable.w_kelten, "Kelten"),
            new Crest("china", "China", R.drawable.w_china, "Chinesische Kultur"),
            new Crest("ki", "KI & Technik", R.drawable.w_ki, "KI & Technik"),
            new Crest("medizin", "Medizin", R.drawable.w_medizin, "Medizin & Gesundheit"),
            new Crest("tcm", "TCM", R.drawable.w_tcm, "TCM"),
            new Crest("physik", "Physik", R.drawable.w_physik, "Physik"),
            new Crest("mathe", "Mathe", R.drawable.w_mathe, "Mathe", "Mathe-Facts", "Mathe-Mysterien"),
            new Crest("musik", "Musik", R.drawable.w_musik, "Musik", "Rap-News", "Rock", "Metal"),
            new Crest("spiele", "Spiele", R.drawable.w_spiele, "Videospiele", "GTA 6", "Pokémon", "Magic: The Gathering", "Zelda",
                    "Minecraft", "Nintendo", "PlayStation & Xbox", "Brettspiele"),
            new Crest("videos", "Videos", R.drawable.w_videos, "YouTube-Vorschläge"),
            new Crest("mysterien", "Mysterien", R.drawable.w_mysterien, "Verschwörungen & Aliens"),
            new Crest("spiritualitaet", "Spirituelles", R.drawable.w_spiritualitaet, "Spiritualität"),
            new Crest("islam", "Islam", R.drawable.w_islam, "Islam"),
            new Crest("christentum", "Christentum", R.drawable.w_christentum, "Christentum"),
            new Crest("religionen", "Religionen", R.drawable.w_religionen, "Religionen weltweit", "Buddhismus",
                    "Judentum", "Hinduismus", "Taoismus", "Naturreligionen"),
            new Crest("stadt", "Meine Stadt", R.drawable.w_stadt, "Meine Stadt: aktuell", "Fakten über meine Umgebung"),
            new Crest("feiertage", "Feiertage", R.drawable.w_feiertage, "Feiertage weltweit"),
            new Crest("japan", "Japan", R.drawable.w_japan, "Japan"),
            new Crest("mittelalter", "Mittelalter", R.drawable.w_mittelalter, "Mittelalter"),
            new Crest("mythen", "Mythen", R.drawable.w_mythen, "Mythen & Sagen"),
    };

    static Crest byKey(String key) {
        for (Crest c : ALL) if (c.key.equals(key)) return c;
        return null;
    }

    /** Welches Wappen ein einzelnes Wappen-Widget zeigt. */
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("widgets", Context.MODE_PRIVATE); }

    /** Öffnet die App, mit key direkt beim passenden Thema. */
    static Intent open(Context c, String key) {
        Intent i = new Intent(c, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        // eigene Uri je Wappen, sonst teilen sich alle Widgets denselben PendingIntent
        if (key != null) i.setData(Uri.parse("backtobasic://wappen/" + key)).putExtra(EXTRA, key);
        return i;
    }
}
