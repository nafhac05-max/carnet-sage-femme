package dz.sf.carnet;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Widget d'écran d'accueil : âge gestationnel et DPA, calculés depuis l'app. */
public class CarnetWidgetProvider extends AppWidgetProvider {

    public static final String PREFS = "carnet";

    public static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new android.content.ComponentName(c, CarnetWidgetProvider.class));
        for (int id : ids) update(c, m, id);
    }

    static void update(Context c, AppWidgetManager m, int id) {
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long dpa = sp.getLong("dpa", 0L);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_carnet);

        if (dpa > 0L) {
            long days = Math.round((dpa - System.currentTimeMillis()) / 86400000.0);
            int total = 287 - (int) days;
            int sa = Math.floorDiv(total, 7);
            int j = Math.floorMod(total, 7);
            if (sa < 0) {
                v.setTextViewText(R.id.w_ag, "—");
                v.setTextViewText(R.id.w_sub, "Vérifiez la date de référence");
            } else {
                v.setTextViewText(R.id.w_ag, sa + " SA");
                v.setTextViewText(R.id.w_sub, "+ " + j + " j · DPA " + fmt(dpa));
            }
        } else {
            v.setTextViewText(R.id.w_ag, "—");
            v.setTextViewText(R.id.w_sub, "Ouvrez le carnet pour enregistrer une grossesse");
        }

        Intent i = new Intent(c, AgConfigActivity.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 0, i, flags));
        m.updateAppWidget(id, v);
    }

    static String fmt(long ms) {
        SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE);
        return f.format(new Date(ms));
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) update(c, m, id);
    }
}
