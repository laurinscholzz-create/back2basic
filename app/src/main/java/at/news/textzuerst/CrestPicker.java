package at.news.textzuerst;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Auswahl beim Hinzufügen des Widgets "Ein Wappen". */
public class CrestPicker extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int id = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        Intent res = new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        setResult(RESULT_CANCELED, res); // Zurück = Widget doch nicht hinzufügen
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return; }

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (16 * d);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF000000);
        root.setFitsSystemWindows(true);
        getWindow().setStatusBarColor(0xFF000000);
        getWindow().setNavigationBarColor(0xFF000000);
        TextView h = text("Welches Wappen?", 24, 0xFFFFFFFF);
        h.setPadding(pad, pad * 2, pad, pad);
        root.addView(h);
        GridView g = new GridView(this);
        g.setNumColumns(3);
        g.setVerticalSpacing(pad);
        g.setPadding(pad, 0, pad, pad);
        g.setClipToPadding(false);
        g.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return Crest.ALL.length; }
            @Override public Object getItem(int p) { return Crest.ALL[p]; }
            @Override public long getItemId(int p) { return p; }
            @Override public View getView(int p, View old, ViewGroup parent) {
                LinearLayout c = new LinearLayout(CrestPicker.this);
                c.setOrientation(LinearLayout.VERTICAL);
                c.setGravity(Gravity.CENTER);
                ImageView i = new ImageView(CrestPicker.this);
                i.setImageResource(Crest.ALL[p].image);
                c.addView(i, new LinearLayout.LayoutParams((int) (88 * d), (int) (88 * d)));
                TextView t = text(Crest.ALL[p].label, 14, 0xFFE8B54F);
                t.setGravity(Gravity.CENTER);
                c.addView(t);
                return c;
            }
        });
        g.setOnItemClickListener((a, v, p, l) -> {
            Crest.prefs(this).edit().putString("w" + id, Crest.ALL[p].key).commit();
            Widgets.Single.show(this, AppWidgetManager.getInstance(this), id);
            setResult(RESULT_OK, res);
            finish();
        });
        root.addView(g, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private TextView text(String s, int size, int col) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(col);
        t.setTypeface(Typeface.create("serif", Typeface.BOLD));
        return t;
    }
}
