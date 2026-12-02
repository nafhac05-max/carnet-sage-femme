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

/** Widget « contractions » : chronomètre autonome + remise à zéro. */
public class ChronoWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_TOGGLE = "dz.sf.carnet.CU_TOGGLE";
    public static final String ACTION_RESET  = "dz.sf.carnet.CU_RESET";
    public static final String PREFS = "carnet";

    /** Une contraction laissée « en cours » plus de 3 h est oubliée. */
    private static final long STALE_MS = 3L * 3600L * 1000L;

    public static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, ChronoWidgetProvider.class))) update(c, m, id);
    }

    static void update(Context c, AppWidgetManager m, int id) {
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long start = sp.getLong("cu_start", 0L);
        int count = sp.getInt("cu_count", 0);
        int avg = sp.getInt("cu_avg", 0);
        boolean running = start > 0L && (System.currentTimeMillis() - start) < STALE_MS;

        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_chrono);
        long base = running ? SystemClock.elapsedRealtime() - (System.currentTimeMillis() - start)
                            : SystemClock.elapsedRealtime();
        v.setChronometer(R.id.c_chrono, base, null, running);
        v.setTextViewText(R.id.c_btn, running ? "ARRÊTER" : "DÉMARRER");

        String info = count + (count > 1 ? " contractions" : " contraction");
        if (avg > 0) info += " · moy. " + avg + " s";
        if (running) info = "en cours · " + info;
        v.setTextViewText(R.id.c_info, info);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;

        Intent t = new Intent(c, ChronoWidgetProvider.class).setAction(ACTION_TOGGLE);
        v.setOnClickPendingIntent(R.id.c_btn, PendingIntent.getBroadcast(c, 1, t, flags));

        Intent r = new Intent(c, ChronoWidgetProvider.class).setAction(ACTION_RESET);
        v.setOnClickPendingIntent(R.id.c_reset, PendingIntent.getBroadcast(c, 4, r, flags));

        Intent open = new Intent(c, MainActivity.class).putExtra("route", "chrono");
        v.setOnClickPendingIntent(R.id.c_chrono, PendingIntent.getActivity(c, 2, open, flags));

        m.updateAppWidget(id, v);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        super.onReceive(c, intent);
        if (intent == null) return;
        String action = intent.getAction();
        if (action == null) return;

        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        if (ACTION_RESET.equals(action)) {
            sp.edit()
              .putLong("cu_start", 0L)
              .putInt("cu_count", 0)
              .putInt("cu_avg", 0)
              .putInt("cu_last", 0)
              .apply();
            updateAll(c);
            return;
        }

        if (!ACTION_TOGGLE.equals(action)) return;

        long start = sp.getLong("cu_start", 0L);
        boolean running = start > 0L && (System.currentTimeMillis() - start) < STALE_MS;
        SharedPreferences.Editor ed = sp.edit();

        if (running) {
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
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long start = sp.getLong("cu_start", 0L);
        if (start > 0L && (System.currentTimeMillis() - start) > STALE_MS) {
            sp.edit().putLong("cu_start", 0L).apply();
        }
        for (int id : ids) update(c, m, id);
    }
}
