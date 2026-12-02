package dz.sf.carnet;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Petite fenêtre flottante ouverte depuis le widget :
 * calendrier au toucher, boutons − / +, aucun clavier nécessaire.
 */
public class AgConfigActivity extends Activity {

    private EditText ddr, dpa;
    private TextView preview;
    private boolean lock = false;

    private static final SimpleDateFormat F =
            new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE);

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_ag);
        setFinishOnTouchOutside(true);

        ddr = findViewById(R.id.ag_ddr);
        dpa = findViewById(R.id.ag_dpa);
        preview = findViewById(R.id.ag_preview);

        SharedPreferences sp = getSharedPreferences("carnet", MODE_PRIVATE);
        long cur = sp.getLong("dpa", 0L);
        if (cur > 0) dpa.setText(F.format(new Date(cur)));

        TextWatcher w = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) {}
            public void afterTextChanged(Editable e) { refresh(e == ddr.getEditableText()); }
        };
        ddr.addTextChangedListener(w);
        dpa.addTextChangedListener(w);

        ddr.setOnClickListener(v -> pickDate(ddr));
        dpa.setOnClickListener(v -> pickDate(dpa));

        findViewById(R.id.ag_minus).setOnClickListener(v -> nudge(-1));
        findViewById(R.id.ag_plus).setOnClickListener(v -> nudge(1));
        findViewById(R.id.ag_cancel).setOnClickListener(v -> finish());
        findViewById(R.id.ag_save).setOnClickListener(v -> save());

        // affiche l'AG des l'ouverture, meme si seule la DPA est connue
        refresh(ddr.getText().toString().trim().length() > 0);
    }

    private void pickDate(final EditText target) {
        Calendar c = Calendar.getInstance();
        Date d = parse(target.getText().toString());
        if (d != null) c.setTime(d);
        new DatePickerDialog(this, (view, y, m, day) -> {
            Calendar cc = Calendar.getInstance();
            cc.set(y, m, day, 0, 0, 0);
            cc.set(Calendar.MILLISECOND, 0);
            target.setText(F.format(cc.getTime()));
            refresh(target == ddr);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void nudge(int days) {
        Date d = parse(dpa.getText().toString());
        if (d == null) return;
        dpa.setText(F.format(new Date(d.getTime() + days * 86400000L)));
    }

    private Date parse(String s) {
        if (s == null) return null;
        s = s.replace('-', '/').replace('.', '/').trim();
        try { return F.parse(s); } catch (Exception e) { return null; }
    }

    private void refresh(boolean fromDdr) {
        if (lock) return;
        Date d = parse(fromDdr ? ddr.getText().toString() : dpa.getText().toString());
        if (d == null) { preview.setText("— · choisissez une date"); return; }
        long dpaMs = fromDdr ? d.getTime() + 287L * 86400000L : d.getTime();
        long days = Math.round((dpaMs - System.currentTimeMillis()) / 86400000.0);
        int total = 287 - (int) days;
        int sa = Math.floorDiv(total, 7), j = Math.floorMod(total, 7);
        preview.setText((sa < 0 ? "—" : sa + " SA + " + j + " j") + "   ·   DPA " + F.format(new Date(dpaMs)));

        lock = true;
        if (fromDdr) dpa.setText(F.format(new Date(dpaMs)));
        else ddr.setText(F.format(new Date(dpaMs - 287L * 86400000L)));
        lock = false;
    }

    private void save() {
        Date d = parse(dpa.getText().toString());
        if (d == null) { Toast.makeText(this, "Choisissez une date", Toast.LENGTH_SHORT).show(); return; }
        SharedPreferences sp = getSharedPreferences("carnet", MODE_PRIVATE);
        sp.edit().putLong("dpa", d.getTime())
                 .putLong("datesAt", System.currentTimeMillis())
                 .putBoolean("saved", true).apply();
        CarnetWidgetProvider.updateAll(this);
        Toast.makeText(this, "Widget mis à jour", Toast.LENGTH_SHORT).show();
        finish();
    }
}
