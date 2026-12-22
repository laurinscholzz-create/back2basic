package at.news.textzuerst;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

/** Die vier Homescreen-Widgets. */
public class Widgets {

    private static PendingIntent tap(Context c, String key) {
        return PendingIntent.getActivity(c, 0, Crest.open(c, key), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Zahnrad-Uhr: läuft von selbst, Android stellt die Zeiger. */
    public static class Clock extends AppWidgetProvider {
        @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
            for (int id : ids) {
                RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_uhr);
                v.setOnClickPendingIntent(R.id.w_root, tap(c, null));
                m.updateAppWidget(id, v);
            }
        }
    }

    /** "Nimm dir Zeit": Truhe hochkant oder quer, je nach Größe. */
    public static class Time extends AppWidgetProvider {
        @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
            for (int id : ids) show(c, m, id, m.getAppWidgetOptions(id));
        }
        @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) { show(c, m, id, o); }

        private void show(Context c, AppWidgetManager m, int id, Bundle o) {
            // Hochformat des Handys: Breite = MIN_WIDTH, Höhe = MAX_HEIGHT
            int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_bild);
            v.setImageViewResource(R.id.w_bild, h > w ? R.drawable.w_zeit_hoch : R.drawable.w_zeit_quer);
            v.setContentDescription(R.id.w_bild, "Nimm dir Zeit");
            v.setOnClickPendingIntent(R.id.w_root, tap(c, null));
            m.updateAppWidget(id, v);
        }
    }

    /** Ein einzelnes Wappen, ausgesucht beim Hinzufügen. */
    public static class Single extends AppWidgetProvider {
        @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { for (int id : ids) show(c, m, id); }
        @Override public void onDeleted(Context c, int[] ids) {
            SharedPreferences.Editor e = Crest.prefs(c).edit();
            for (int id : ids) e.remove("w" + id);
            e.apply();
        }

        static void show(Context c, AppWidgetManager m, int id) {
            Crest w = Crest.byKey(Crest.prefs(c).getString("w" + id, ""));
            if (w == null) return; // noch nicht ausgesucht
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_bild);
            v.setImageViewResource(R.id.w_bild, w.image);
            v.setContentDescription(R.id.w_bild, w.label);
            v.setOnClickPendingIntent(R.id.w_root, tap(c, w.key));
            m.updateAppWidget(id, v);
        }
    }

    /** Alle Wappen in einem scrollbaren Raster. */
    public static class All extends AppWidgetProvider {
        @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
            // muss veränderbar sein: jedes Wappen setzt sein eigenes Ziel ein
            int mutable = Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0;
            PendingIntent open = PendingIntent.getActivity(c, 1, Crest.open(c, null), PendingIntent.FLAG_UPDATE_CURRENT | mutable);
            for (int id : ids) {
                RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_alle);
                v.setRemoteAdapter(R.id.w_raster, new Intent(c, GridService.class));
                v.setPendingIntentTemplate(R.id.w_raster, open);
                m.updateAppWidget(id, v);
            }
        }
    }

    public static class GridService extends RemoteViewsService {
        @Override public RemoteViewsFactory onGetViewFactory(Intent i) {
            String pkg = getPackageName();
            return new RemoteViewsFactory() {
                @Override public void onCreate() { }
                @Override public void onDataSetChanged() { }
                @Override public void onDestroy() { }
                @Override public int getCount() { return Crest.ALL.length; }
                @Override public RemoteViews getViewAt(int p) {
                    if (p < 0 || p >= Crest.ALL.length) return null;
                    Crest w = Crest.ALL[p];
                    RemoteViews v = new RemoteViews(pkg, R.layout.widget_wappen);
                    v.setImageViewResource(R.id.w_bild, w.image);
                    v.setTextViewText(R.id.w_name, w.label);
                    v.setOnClickFillInIntent(R.id.w_zelle, new Intent().setData(Crest.open(getApplicationContext(), w.key).getData()).putExtra(Crest.EXTRA, w.key));
                    return v;
                }
                @Override public RemoteViews getLoadingView() { return null; }
                @Override public int getViewTypeCount() { return 1; }
                @Override public long getItemId(int p) { return p; }
                @Override public boolean hasStableIds() { return true; }
            };
        }
    }
}
