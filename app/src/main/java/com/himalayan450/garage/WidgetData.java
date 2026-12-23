package com.himalayan450.garage;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

/** Widget state: the summary the app sends, a queue of entries made on widgets, and small bits of widget-only state. */
@android.annotation.SuppressLint({"ApplySharedPref"})
public final class WidgetData {
    static final String P = "h450w";
    static final String[] MON = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

    private WidgetData() { }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(P, Context.MODE_PRIVATE); }

    static JSONObject sum(Context c) {
        try { return new JSONObject(prefs(c).getString("sum", "{}")); } catch (Exception e) { return new JSONObject(); }
    }

    static void saveSum(Context c, JSONObject o) {
        prefs(c).edit().putString("sum", o.toString()).commit();
        DashFile.writeGarage(c, o.toString());
    }

    static void saveSumRaw(Context c, String s) {
        try {
            JSONObject now = new JSONObject(s);
            // A fill-up the garage did not know: what the bike said of its range before it is out of date.
            String was = String.valueOf(sum(c).opt("lastFill")), is = String.valueOf(now.opt("lastFill"));
            if (!was.equals(is) && !"null".equals(was)) prefs(c).edit().putLong("fill_ts", System.currentTimeMillis()).commit();
            prefs(c).edit().putString("sum", s).commit();
            DashFile.writeGarage(c, s);
        } catch (Exception ignored) { }
    }

    static synchronized void addPending(Context c, JSONObject o) {
        JSONArray a;
        try { a = new JSONArray(prefs(c).getString("pending", "[]")); } catch (Exception e) { a = new JSONArray(); }
        a.put(o);
        prefs(c).edit().putString("pending", a.toString()).commit();
    }

    static synchronized String takePending(Context c) {
        String s = prefs(c).getString("pending", "[]");
        prefs(c).edit().putString("pending", "[]").commit();
        return s;
    }

    static long rideStart(Context c) { return prefs(c).getLong("ride_start", 0); }

    static void setRideStart(Context c, long t) { prefs(c).edit().putLong("ride_start", t).commit(); }

    static JSONObject weather(Context c) {
        try {
            String s = prefs(c).getString("wx", null);
            return s == null ? null : new JSONObject(s);
        } catch (Exception e) { return null; }
    }

    static void saveWeather(Context c, JSONObject w) { prefs(c).edit().putString("wx", w.toString()).commit(); }

    static int photoOffset(Context c) { return prefs(c).getInt("photo_off", 0); }

    static void bumpPhoto(Context c) { prefs(c).edit().putInt("photo_off", photoOffset(c) + 1).commit(); }

    /** Local day number, so "today" follows the phone's clock and time zone. */
    static long today() {
        long now = System.currentTimeMillis();
        return (now + TimeZone.getDefault().getOffset(now)) / 86400000L;
    }

    static String isoToday() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }

    static String monthLabel() { return MON[Calendar.getInstance().get(Calendar.MONTH)]; }

    static int daysSince(String iso) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date d = f.parse(iso), t = f.parse(isoToday());
            return (int) Math.round((t.getTime() - d.getTime()) / 86400000.0);
        } catch (Exception e) { return -1; }
    }

    static String fmt(double v, int dec) {
        NumberFormat n = NumberFormat.getNumberInstance(new Locale("en", "IN"));
        n.setMinimumFractionDigits(dec);
        n.setMaximumFractionDigits(dec);
        return n.format(v);
    }

    static String inr(double v) { return "₹" + fmt(Math.round(v), 0); }

    static boolean has(JSONObject o, String k) { return o != null && o.has(k) && !o.isNull(k); }

    // ---- skill of the day ----
    static JSONObject skillOfDay(Context c, JSONObject s) {
        JSONArray a = s.optJSONArray("skills");
        if (a == null || a.length() == 0) return null;
        String done = doneSkills(c);
        int n = a.length();
        int start = (int) (today() % n);
        for (int k = 0; k < n; k++) {
            JSONObject o = a.optJSONObject((start + k) % n);
            if (o != null && !done.contains("," + o.optString("id") + ",")) return o;
        }
        return null;
    }

    static String doneSkills(Context c) {
        SharedPreferences p = prefs(c);
        if (p.getLong("sk_day", -1) != today()) {
            p.edit().putLong("sk_day", today()).putString("sk_done", ",").commit();
            return ",";
        }
        return p.getString("sk_done", ",");
    }

    static int doneCount(Context c) {
        String d = doneSkills(c);
        int n = 0;
        for (String x : d.split(",")) if (!x.isEmpty()) n++;
        return n;
    }

    static void markSkill(Context c, String id) {
        String d = doneSkills(c);
        prefs(c).edit().putString("sk_done", d + id + ",").commit();
    }

    // ---- keep the widgets current between app opens ----
    private static JSONObject month(JSONObject s) throws Exception {
        JSONObject m = s.optJSONObject("month");
        String lab = monthLabel();
        if (m == null || !lab.equals(m.optString("lab"))) {
            m = new JSONObject();
            m.put("km", 0); m.put("spend", 0); m.put("rides", 0); m.put("lab", lab);
            s.put("month", m);
        }
        return m;
    }

    static void applyFuel(Context c, double litres, double price, double odo, boolean full) {
        try {
            JSONObject s = sum(c);
            double tank = s.optDouble("tank", 17), avg = s.optDouble("avg", Double.NaN), fl = s.optDouble("fuelLeft", Double.NaN), so = s.optDouble("odo", 0);
            if (!Double.isNaN(avg) && avg > 0 && !Double.isNaN(fl) && odo > so) fl = Math.max(0, fl - (odo - so) / avg);
            if (full) fl = tank;
            else if (!Double.isNaN(fl)) fl = Math.min(tank, fl + litres);
            if (!Double.isNaN(fl)) s.put("fuelLeft", Math.round(fl * 100) / 100.0);
            s.put("odo", Math.max(so, odo));
            s.put("price", price);
            JSONObject lf = new JSONObject();
            lf.put("l", litres); lf.put("date", isoToday()); lf.put("cost", Math.round(litres * price)); lf.put("odo", odo); lf.put("full", full);
            s.put("lastFill", lf);
            prefs(c).edit().putLong("fill_ts", System.currentTimeMillis()).commit();
            JSONObject m = month(s);
            m.put("spend", m.optDouble("spend", 0) + Math.round(litres * price));
            saveSum(c, s);
        } catch (Exception ignored) { }
    }

    static void applyRide(Context c, double km, double odo) {
        try {
            JSONObject s = sum(c);
            double avg = s.optDouble("avg", Double.NaN), fl = s.optDouble("fuelLeft", Double.NaN), so = s.optDouble("odo", 0);
            double now = odo > 0 ? Math.max(so, odo) : so + km;
            if (!Double.isNaN(avg) && avg > 0 && !Double.isNaN(fl)) s.put("fuelLeft", Math.round(Math.max(0, fl - (now - so) / avg) * 100) / 100.0);
            s.put("odo", now);
            s.put("lastRide", isoToday());
            JSONObject m = month(s);
            m.put("km", m.optDouble("km", 0) + km);
            m.put("rides", m.optInt("rides", 0) + 1);
            saveSum(c, s);
        } catch (Exception ignored) { }
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        Class<?>[] ks = {RangeWidget.class, DashWidget.class, BoardWidget.class};
        for (Class<?> k : ks) {
            int[] ids = m.getAppWidgetIds(new ComponentName(c, k));
            for (int id : ids) WidgetRender.render(c, m, id, k);
        }
    }
}
