package dz.sf.carnet;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

/** Widget « à faire » : les quatre premières tâches, cochables d'une pression. */
public class TaskWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_TOGGLE = "dz.sf.carnet.TASK_TOGGLE";
    public static final String PREFS = "carnet";
    private static final int[] ROWS = {R.id.t0, R.id.t1, R.id.t2, R.id.t3};

    public static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, TaskWidgetProvider.class))) update(c, m, id);
    }

    static void update(Context c, AppWidgetManager m, int id) {
        String raw = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("tasks", "[]");
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_tasks);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;

        try {
            JSONArray a = new JSONArray(raw);
            for (int i = 0; i < ROWS.length; i++) {
                if (i < a.length()) {
                    JSONObject o = a.getJSONObject(i);
                    boolean done = o.optInt("d", 0) == 1;
                    v.setViewVisibility(ROWS[i], android.view.View.VISIBLE);
                    v.setTextViewText(ROWS[i], (done ? "✓  " : "○  ") + o.optString("t", ""));
                    Intent t = new Intent(c, TaskWidgetProvider.class).setAction(ACTION_TOGGLE).putExtra("idx", i);
                    v.setOnClickPendingIntent(ROWS[i], PendingIntent.getBroadcast(c, 10 + i, t, flags));
                } else {
                    v.setViewVisibility(ROWS[i], android.view.View.GONE);
                }
            }
        } catch (Exception e) {
            v.setTextViewText(R.id.t0, "Ouvrez le carnet");
            for (int i = 1; i < ROWS.length; i++) v.setViewVisibility(ROWS[i], android.view.View.GONE);
        }

        Intent open = new Intent(c, TaskListActivity.class);
        v.setOnClickPendingIntent(R.id.t_more, PendingIntent.getActivity(c, 3, open, flags));
        m.updateAppWidget(id, v);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        super.onReceive(c, intent);
        if (intent == null || !ACTION_TOGGLE.equals(intent.getAction())) return;
        int idx = intent.getIntExtra("idx", -1);
        if (idx < 0) return;
        String raw = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("tasks", "[]");
        try {
            JSONArray a = new JSONArray(raw);
            if (idx < a.length()) {
                JSONObject o = a.getJSONObject(idx);
                o.put("d", o.optInt("d", 0) == 1 ? 0 : 1);
                a.put(idx, o);
                c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                        .edit().putString("tasks", a.toString()).apply();
            }
        } catch (Exception ignored) {}
        updateAll(c);
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) update(c, m, id);
    }
}
