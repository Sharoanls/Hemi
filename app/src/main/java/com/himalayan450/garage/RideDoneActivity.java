package com.himalayan450.garage;

import com.reau.app.R;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.Date;
import org.json.JSONObject;

/** Tapping the running ride timer on a widget: log the ride, keep riding, or discard. */
public class RideDoneActivity extends Activity implements View.OnClickListener {
    static final String[] TERRAINS = {"Mixed", "Highway", "Twisties", "Mountain pass", "Off-road", "City"};
    EditText km, odo, title;
    Spinner terrain;
    TextView err, save, keep, discard;
    long start;
    boolean armed;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        start = WidgetData.rideStart(this);
        if (start <= 0) {
            Toast.makeText(this, "No ride timer is running.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        long mins = Math.max(1, (System.currentTimeMillis() - start) / 60000);
        LinearLayout col = Ui.column(this);
        col.addView(Ui.text(this, "Back from your ride?", 22, Ui.INK, true));
        TextView sub = Ui.text(this, "Riding for " + dur(mins) + ", since " + DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(start)) + ".", 14, Ui.LIME, false);
        sub.setPadding(0, Ui.dp(this, 4), 0, 0);
        col.addView(sub);
        col.addView(Ui.label(this, "Kilometres ridden"));
        km = Ui.field(this, "e.g. 128", true);
        col.addView(km);
        col.addView(Ui.label(this, "Odometer now (optional)"));
        double so = WidgetData.sum(this).optDouble("odo", 0);
        odo = Ui.field(this, so > 0 ? "Last known " + WidgetData.fmt(so, 0) : "e.g. 4231", false);
        col.addView(odo);
        col.addView(Ui.label(this, "Name it (optional)"));
        title = Ui.textField(this, "e.g. Nandi Hills sunrise");
        col.addView(title);
        col.addView(Ui.label(this, "Terrain"));
        terrain = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, TERRAINS);
        terrain.setAdapter(ad);
        terrain.setBackgroundResource(R.drawable.w_field);
        terrain.setMinimumHeight(Ui.dp(this, 48));
        col.addView(terrain);
        err = Ui.text(this, "", 13, Ui.RED, false);
        err.setPadding(0, Ui.dp(this, 8), 0, 0);
        err.setVisibility(View.GONE);
        col.addView(err);

        LinearLayout row = Ui.row(this);
        discard = Ui.button(this, "Discard", 2);
        keep = Ui.button(this, "Keep riding", 0);
        save = Ui.button(this, "Save ride", 1);
        row.addView(discard);
        row.addView(keep, Ui.gap(this));
        row.addView(save, Ui.gap(this));
        col.addView(row);
        discard.setOnClickListener(this);
        keep.setOnClickListener(this);
        save.setOnClickListener(this);

        ScrollView sv = new ScrollView(this);
        sv.addView(col);
        setContentView(sv);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        km.requestFocus();
    }

    static String dur(long mins) {
        if (mins < 60) return mins + " min";
        return (mins / 60) + " h " + (mins % 60) + " min";
    }

    @Override
    public void onClick(View v) {
        if (v == keep) { finish(); return; }
        if (v == discard) {
            if (!armed) { armed = true; discard.setText("Tap again"); return; }
            WidgetData.setRideStart(this, 0);
            WidgetData.updateAll(this);
            Toast.makeText(this, "Ride timer cleared.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        double k = QuickFuelActivity.num(km), o = QuickFuelActivity.num(odo);
        if (Double.isNaN(k) || k <= 0 || k > 2500) { err.setText("Enter how many kilometres you rode."); err.setVisibility(View.VISIBLE); return; }
        long end = System.currentTimeMillis();
        try {
            JSONObject e = new JSONObject();
            e.put("t", "ride");
            e.put("ts", end);
            e.put("start", start);
            e.put("end", end);
            e.put("km", k);
            if (!Double.isNaN(o) && o > 0) e.put("odo", o);
            String t = title.getText().toString().trim();
            if (t.length() > 0) e.put("title", t);
            e.put("terrain", TERRAINS[terrain.getSelectedItemPosition()]);
            WidgetData.addPending(this, e);
            WidgetData.setRideStart(this, 0);
            WidgetData.applyRide(this, k, Double.isNaN(o) ? 0 : o);
            WidgetData.updateAll(this);
            Toast.makeText(this, "Ride saved: " + QuickFuelActivity.trim(k) + " km in " + dur(Math.max(1, (end - start) / 60000)) + ".", Toast.LENGTH_SHORT).show();
        } catch (Exception x) {
            Toast.makeText(this, "Could not save. Try again in the app.", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
