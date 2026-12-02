package dz.sf.carnet;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;
import android.widget.RemoteViews;

/** Widget « contractions » : chronomètre autonome, sans ouvrir l'application. */
public class ChronoWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_TOGGLE = "dz.sf.carnet.CU_TOGGLE";
    public static final String PREFS = "carnet";

    public static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, ChronoWidgetProvider.class))) update(c, m, id);
    }

    static void update(Context c, AppWidgetManager m, int id) {
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long start = sp.getLong("cu_start", 0L);
        int count = sp.getInt("cu_count", 0);
        int avg = sp.getInt("cu_avg", 0);
        boolean running = start > 0L;

        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_chrono);
        long base = running ? SystemClock.elapsedRealtime() - (System.currentTimeMillis() - start)
                            : SystemClock.elapsedRealtime();
        v.setChronometer(R.id.c_chrono, base, null, running);
        v.setTextViewText(R.id.c_btn, running ? "ARRÊTER" : "DÉMARRER");

        String info = count + (count > 1 ? " contractions" : " contraction");
        if (avg > 0) info += " · moy. " + avg + " s";
        v.setTextViewText(R.id.c_info, info);

        Intent i = new Intent(c, ChronoWidgetProvider.class).setAction(ACTION_TOGGLE);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        v.setOnClickPendingIntent(R.id.c_btn, PendingIntent.getBroadcast(c, 1, i, flags));

        Intent open = new Intent(c, MainActivity.class).putExtra("route", "chrono");
        v.setOnClickPendingIntent(R.id.c_chrono, PendingIntent.getActivity(c, 2, open, flags));

        m.updateAppWidget(id, v);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        super.onReceive(c, intent);
        if (intent == null || !ACTION_TOGGLE.equals(intent.getAction())) return;
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long start = sp.getLong("cu_start", 0L);
        SharedPreferences.Editor ed = sp.edit();
        if (start > 0L) {
            int sec = (int) Math.max(1, (System.currentTimeMillis() - start) / 1000);
            int count = sp.getInt("cu_count", 0) + 1;
            int avg = sp.getInt("cu_avg", 0);
            avg = avg == 0 ? sec : Math.round((avg * (count - 1) + sec) / (float) count);
            ed.putLong("cu_start", 0L).putInt("cu_count", count).putInt("cu_avg", avg).putInt("cu_last", sec);
        } else {
            ed.putLong("cu_start", System.currentTimeMillis());
        }
        ed.apply();
        updateAll(c);
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) update(c, m, id);
    }
}
