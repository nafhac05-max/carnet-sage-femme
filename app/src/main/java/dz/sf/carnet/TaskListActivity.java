package dz.sf.carnet;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

/** Éditeur natif des tâches : ajouter, cocher, modifier, supprimer — sans ouvrir le carnet. */
public class TaskListActivity extends Activity {

    private JSONArray arr = new JSONArray();
    private LinearLayout list;
    private EditText input;
    private Button addBtn;
    private int editing = -1;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_tasks);
        list = findViewById(R.id.tk_list);
        input = findViewById(R.id.tk_input);
        addBtn = findViewById(R.id.tk_add);
        load();
        render();

        addBtn.setOnClickListener(v -> commit());
        findViewById(R.id.tk_close).setOnClickListener(v -> finish());
    }

    private void load() {
        String raw = getSharedPreferences("carnet", MODE_PRIVATE).getString("tasks", "[]");
        try { arr = new JSONArray(raw); } catch (Exception e) { arr = new JSONArray(); }
    }

    private void save() {
        getSharedPreferences("carnet", MODE_PRIVATE).edit()
                .putString("tasks", arr.toString())
                .putLong("tasksAt", System.currentTimeMillis()).apply();
        TaskWidgetProvider.updateAll(this);
    }

    private void commit() {
        String t = input.getText().toString().trim();
        if (t.isEmpty()) return;
        try {
            if (editing >= 0) {
                JSONObject o = arr.getJSONObject(editing);
                o.put("t", t);
                arr.put(editing, o);
                editing = -1;
                addBtn.setText("Ajouter");
            } else {
                JSONObject o = new JSONObject();
                o.put("t", t);
                o.put("d", 0);
                arr.put(o);
            }
        } catch (Exception ignored) {}
        input.setText("");
        save(); render();
    }

    private void render() {
        list.removeAllViews();
        for (int i = 0; i < arr.length(); i++) {
            final int idx = i;
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String text = o.optString("t", "");
            boolean done = o.optInt("d", 0) == 1;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 14, 0, 14);

            CheckBox cb = new CheckBox(this);
            cb.setChecked(done);
            cb.setOnCheckedChangeListener((v, checked) -> {
                try {
                    JSONObject oo = arr.getJSONObject(idx);
                    oo.put("d", checked ? 1 : 0);
                    arr.put(idx, oo);
                } catch (Exception ignored) {}
                save(); render();
            });

            TextView tv = new TextView(this);
            tv.setText(text);
            tv.setTextSize(15);
            tv.setTextColor(0xFF3D2F37);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp.leftMargin = 8;
            tv.setLayoutParams(lp);
            if (done) tv.setPaintFlags(tv.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            tv.setOnClickListener(v -> {
                editing = idx;
                input.setText(text);
                input.setSelection(input.getText().length());
                addBtn.setText("Enregistrer");
                input.requestFocus();
            });

            Button del = new Button(this);
            del.setText("×");
            del.setTextSize(18);
            del.setTextColor(0xFFB08D9C);
            del.setBackgroundColor(0x00000000);
            del.setOnClickListener(v -> {
                JSONArray next = new JSONArray();
                for (int k = 0; k < arr.length(); k++) if (k != idx) next.put(arr.opt(k));
                arr = next;
                if (editing == idx) { editing = -1; input.setText(""); addBtn.setText("Ajouter"); }
                save(); render();
            });

            row.addView(cb);
            row.addView(tv);
            row.addView(del);
            list.addView(row);
        }
        if (arr.length() == 0) {
            TextView empty = new TextView(this);
            empty.setText("Aucune tâche. Écrivez-en une ci-dessus.");
            empty.setTextColor(0xFF8F7683);
            empty.setPadding(0, 22, 0, 22);
            list.addView(empty);
        }
    }
}
