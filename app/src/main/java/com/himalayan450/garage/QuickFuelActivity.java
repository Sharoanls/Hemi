package com.himalayan450.garage;

import android.app.Activity;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;

/** "+ Fuel" from a widget: a small pop-up over the home screen. */
public class QuickFuelActivity extends Activity implements View.OnClickListener, TextWatcher {
    EditText litres, price, odo;
    CheckBox full;
    TextView total, err, save, cancel;
    double lastOdo;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        JSONObject s = WidgetData.sum(this);
        JSONObject lf = s.optJSONObject("lastFill");
        lastOdo = lf != null ? lf.optDouble("odo", 0) : 0;
        double so = s.optDouble("odo", 0);

        LinearLayout col = Ui.column(this);
        col.addView(Ui.text(this, "Log a fill-up", 22, Ui.INK, true));
        TextView sub = Ui.text(this, "Saved now and added to your fuel log the next time you open Hemi.", 13, Ui.MUTE, false);
        sub.setPadding(0, Ui.dp(this, 4), 0, 0);
        col.addView(sub);

        col.addView(Ui.label(this, "Litres"));
        litres = Ui.field(this, "e.g. 12.4", true);
        col.addView(litres);
        col.addView(Ui.label(this, "Price per litre (₹)"));
        price = Ui.field(this, "e.g. 103.10", true);
        double pr = s.optDouble("price", Double.NaN);
        if (!Double.isNaN(pr) && pr > 0) price.setText(trim(pr));
        col.addView(price);
        total = Ui.text(this, "Total —", 14, Ui.LIME, true);
        total.setPadding(0, Ui.dp(this, 8), 0, 0);
        col.addView(total);
        col.addView(Ui.label(this, "Odometer now (km)"));
        odo = Ui.field(this, so > 0 ? "Last known " + WidgetData.fmt(so, 0) : "e.g. 4231", false);
        col.addView(odo);
        full = new CheckBox(this);
        full.setText("Filled to the brim (full tank)");
        full.setChecked(true);
        full.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        Ui.tint(full);
        full.setPadding(Ui.dp(this, 6), Ui.dp(this, 10), 0, Ui.dp(this, 4));
        col.addView(full);
        err = Ui.text(this, "", 13, Ui.RED, false);
        err.setVisibility(View.GONE);
        col.addView(err);

        LinearLayout row = Ui.row(this);
        cancel = Ui.button(this, "Cancel", 0);
        save = Ui.button(this, "Save fill-up", 1);
        row.addView(cancel);
        row.addView(save, Ui.gap(this));
        col.addView(row);
        cancel.setOnClickListener(this);
        save.setOnClickListener(this);
        litres.addTextChangedListener(this);
        price.addTextChangedListener(this);

        ScrollView sv = new ScrollView(this);
        sv.addView(col);
        setContentView(sv);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        litres.requestFocus();
    }

    static String trim(double v) {
        String s = String.valueOf(Math.round(v * 100) / 100.0);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    static double num(EditText e) {
        try { return Double.parseDouble(e.getText().toString().trim().replace(",", "")); } catch (Exception x) { return Double.NaN; }
    }

    @Override
    public void onClick(View v) {
        if (v == cancel) { finish(); return; }
        double l = num(litres), p = num(price), o = num(odo);
        String problem = null;
        if (Double.isNaN(l) || l < 0.3 || l > 25) problem = "Enter the litres you filled (the tank holds 17 L).";
        else if (Double.isNaN(p) || p < 40 || p > 250) problem = "Enter the price per litre in rupees.";
        else if (Double.isNaN(o) || o <= 0) problem = "Enter the odometer reading. It's how your km/l is worked out.";
        else if (lastOdo > 0 && o < lastOdo) problem = "That's below your last fill-up at " + WidgetData.fmt(lastOdo, 0) + " km.";
        if (problem != null) { err.setText(problem); err.setVisibility(View.VISIBLE); return; }
        try {
            JSONObject e = new JSONObject();
            e.put("t", "fuel");
            e.put("ts", System.currentTimeMillis());
            e.put("litres", l);
            e.put("price", p);
            e.put("odo", o);
            e.put("full", full.isChecked());
            WidgetData.addPending(this, e);
            WidgetData.applyFuel(this, l, p, o, full.isChecked());
            WidgetData.updateAll(this);
            Toast.makeText(this, "Fill-up saved: " + trim(l) + " L, " + WidgetData.inr(l * p), Toast.LENGTH_SHORT).show();
        } catch (Exception x) {
            Toast.makeText(this, "Could not save. Try again in the app.", Toast.LENGTH_LONG).show();
        }
        finish();
    }

    @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
    @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }

    @Override
    public void afterTextChanged(Editable s) {
        double l = num(litres), p = num(price);
        total.setText(Double.isNaN(l) || Double.isNaN(p) ? "Total —" : "Total " + WidgetData.inr(l * p));
        err.setVisibility(View.GONE);
    }
}
