package dz.sf.carnet;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Petite fenêtre native : saisir la DDR ou la DPA, voir l'âge gestationnel, sans ouvrir le carnet. */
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
        refresh(true);

        findViewById(R.id.ag_cancel).setOnClickListener(v -> finish());
        findViewById(R.id.ag_save).setOnClickListener(v -> save());
    }

    private Date parse(String s) {
        if (s == null) return null;
        s = s.replace('-', '/').trim();
        try { return F.parse(s); } catch (Exception e) { return null; }
    }

    private void refresh(boolean fromDdr) {
        if (lock) return;
        Date d = parse(fromDdr ? ddr.getText().toString() : dpa.getText().toString());
        if (d == null) { preview.setText("—"); return; }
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
        String s = dpa.getText().toString();
        Date d = parse(s);
        if (d == null) { preview.setText("Date invalide — utilisez jj/mm/aaaa"); return; }
        SharedPreferences sp = getSharedPreferences("carnet", MODE_PRIVATE);
        sp.edit().putLong("dpa", d.getTime())
                 .putLong("datesAt", System.currentTimeMillis())
                 .putBoolean("saved", true).apply();
        CarnetWidgetProvider.updateAll(this);
        finish();
    }
}
