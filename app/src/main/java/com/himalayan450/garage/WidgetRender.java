package com.himalayan450.garage;

import com.reau.app.R;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Builds the three widget layouts from the summary the app syncs. */
public final class WidgetRender {
    static final int FL = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
    static final int LIME = 0xFFFF6B00, AMBER = 0xFFFFC53D, INK = 0xFFF7F3EE, MUTE = 0xFFE4DCD3;

    private WidgetRender() { }

    static void render(Context c, AppWidgetManager m, int id, Class<?> k) {
        try {
            RemoteViews v;
            if (k == RangeWidget.class) v = small(c);
            else if (k == DashWidget.class) v = medium(c);
            else v = large(c, m, id);
            m.updateAppWidget(id, v);
        } catch (Exception e) {
            try {
                boolean big = k == BoardWidget.class;
                RemoteViews f = new RemoteViews(c.getPackageName(), k == RangeWidget.class ? R.layout.w_small : k == DashWidget.class ? R.layout.w_medium : R.layout.w_large);
                f.setTextViewText(big ? R.id.photoName : R.id.big, big ? "Hemi" : "—");
                f.setTextViewText(big ? R.id.photoKm : R.id.sub, "Open the app to refresh");
                f.setOnClickPendingIntent(R.id.root, openApp(c, "cockpit", 99));
                m.updateAppWidget(id, f);
            } catch (Exception ignored) { }
        }
    }

    // ---------- intents ----------
    static PendingIntent openApp(Context c, String hash, int rc) {
        Intent i = new Intent(c, GarageActivity.class);
        i.setAction("com.himalayan450.garage.OPEN." + hash);
        i.putExtra("hash", hash);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, rc, i, FL);
    }

    static PendingIntent action(Context c, String a, int rc) {
        Intent i = new Intent(c, WidgetActions.class);
        i.setAction(a);
        return PendingIntent.getBroadcast(c, rc, i, FL);
    }

    static PendingIntent dialog(Context c, Class<?> k, int rc) {
        Intent i = new Intent(c, k);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        return PendingIntent.getActivity(c, rc, i, FL);
    }

    static PendingIntent nav(Context c, JSONObject s) {
        JSONObject nx = s.optJSONObject("next");
        String url = nx == null ? "" : nx.optString("url", "");
        if (!url.startsWith("https://")) return openApp(c, "routes", 41);
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, 42, i, FL);
    }

    // ---------- shared pieces ----------
    static void fuel(Context c, RemoteViews v, JSONObject s, boolean small) {
        double tank = s.optDouble("tank", 17), fl = s.optDouble("fuelLeft", Double.NaN), avg = s.optDouble("avg", Double.NaN);
        JSONObject dash = DashFile.dash(c);
        int bike = DashFile.range(c, dash);
        if (bike >= 0) {
            // The bike's own number, as its dash gave it.
            boolean low = dash.optBoolean("lowFuel", false) || bike < 80;
            int pct = Double.isNaN(avg) || avg <= 0 ? 0 : (int) Math.round(Math.max(0, Math.min(1, bike / (avg * tank))) * 100);
            v.setTextViewText(R.id.big, WidgetData.fmt(bike, 0));
            v.setTextColor(R.id.big, low ? AMBER : INK);
            v.setViewVisibility(R.id.bar, low ? View.GONE : View.VISIBLE);
            v.setViewVisibility(R.id.barLow, low ? View.VISIBLE : View.GONE);
            v.setProgressBar(low ? R.id.barLow : R.id.bar, 100, pct, false);
            v.setTextViewText(R.id.sub, (low ? "Low · " : "") + "From the bike, " + DashFile.ago(dash.optLong("rangeAt", 0)));
            return;
        }
        if (Double.isNaN(fl) || Double.isNaN(avg) || avg <= 0) {
            v.setTextViewText(R.id.big, "—");
            v.setTextColor(R.id.big, INK);
            v.setViewVisibility(R.id.bar, View.VISIBLE);
            v.setViewVisibility(R.id.barLow, View.GONE);
            v.setProgressBar(R.id.bar, 100, 0, false);
            v.setTextViewText(R.id.sub, s.length() == 0 ? "Open Hemi once" : "Log two full tanks");
            return;
        }
        double range = fl * avg;
        boolean low = range < 80;
        int pct = (int) Math.round(Math.max(0, Math.min(1, fl / tank)) * 100);
        v.setTextViewText(R.id.big, WidgetData.fmt(range, 0));
        v.setTextColor(R.id.big, low ? AMBER : INK);
        v.setViewVisibility(R.id.bar, low ? View.GONE : View.VISIBLE);
        v.setViewVisibility(R.id.barLow, low ? View.VISIBLE : View.GONE);
        v.setProgressBar(low ? R.id.barLow : R.id.bar, 100, pct, false);
        String sub = small ? WidgetData.fmt(fl, 1) + " L · " + WidgetData.fmt(avg, 1) + " km/l"
                : WidgetData.fmt(fl, 1) + " L left of " + WidgetData.fmt(tank, 0);
        if (low) sub = "Low · " + sub;
        v.setTextViewText(R.id.sub, sub);
    }

    static void ride(Context c, RemoteViews v) {
        long st = WidgetData.rideStart(c);
        if (st > 0) {
            v.setViewVisibility(R.id.rideBtn, View.GONE);
            v.setViewVisibility(R.id.rideChrono, View.VISIBLE);
            long base = SystemClock.elapsedRealtime() - (System.currentTimeMillis() - st);
            v.setChronometer(R.id.rideChrono, base, "■  %s", true);
            v.setOnClickPendingIntent(R.id.rideChrono, RideService.live != null ? openApp(c, "live", 33) : dialog(c, RideDoneActivity.class, 31));
        } else {
            v.setViewVisibility(R.id.rideBtn, View.VISIBLE);
            v.setViewVisibility(R.id.rideChrono, View.GONE);
            v.setChronometer(R.id.rideChrono, SystemClock.elapsedRealtime(), null, false);
            v.setOnClickPendingIntent(R.id.rideBtn, action(c, WidgetActions.RIDE, 32));
        }
    }

    /** Where the page measured its distances from: "home", "here" or the name of the place. */
    static String start(JSONObject s) {
        String n = s.optString("from", "").trim();
        return n.isEmpty() || n.equalsIgnoreCase("home") ? "home" : n;
    }

    static String streak(JSONObject s) {
        String d = WidgetData.has(s, "lastRide") ? s.optString("lastRide") : "";
        if (d.isEmpty()) return "No rides logged yet";
        int n = WidgetData.daysSince(d);
        if (n < 0) return "Last ride " + d;
        if (n == 0) return "Rode today";
        if (n == 1) return "Last ride yesterday";
        return "Last ride " + n + " days ago";
    }

    // ---------- small: range ----------
    static RemoteViews small(Context c) {
        JSONObject s = WidgetData.sum(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.w_small);
        fuel(c, v, s, true);
        v.setOnClickPendingIntent(R.id.root, openApp(c, "fuel", 11));
        v.setOnClickPendingIntent(R.id.fuelBtn, dialog(c, QuickFuelActivity.class, 12));
        return v;
    }

    // ---------- medium: dashboard ----------
    static RemoteViews medium(Context c) {
        JSONObject s = WidgetData.sum(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.w_medium);
        fuel(c, v, s, false);
        double avg = s.optDouble("avg", Double.NaN), cpk = s.optDouble("cpk", Double.NaN);
        v.setTextViewText(R.id.kmpl, Double.isNaN(avg) ? "—" : WidgetData.fmt(avg, 1));
        int tr = s.optInt("trend", 0);
        v.setTextViewText(R.id.trend, tr > 0 ? "  ▲" : tr < 0 ? "  ▼" : "");
        v.setTextColor(R.id.trend, tr > 0 ? 0xFFFFA45C : AMBER);
        JSONObject lf = s.optJSONObject("lastFill");
        String cp = Double.isNaN(cpk) ? "Fuel cost per km after two tanks" : "₹" + WidgetData.fmt(cpk, 2) + " per km";
        if (lf != null) cp += " · last " + WidgetData.fmt(lf.optDouble("l", 0), 1) + " L";
        v.setTextViewText(R.id.cpk, cp);
        JSONObject m = s.optJSONObject("month");
        if (m != null && WidgetData.monthLabel().equals(m.optString("lab"))) {
            int r = m.optInt("rides", 0);
            v.setTextViewText(R.id.month, m.optString("lab").toUpperCase(Locale.US) + " · " + WidgetData.fmt(m.optDouble("km", 0), 0) + " km · "
                    + WidgetData.inr(m.optDouble("spend", 0)) + " · " + r + (r == 1 ? " ride" : " rides"));
        } else {
            v.setTextViewText(R.id.month, WidgetData.monthLabel().toUpperCase(Locale.US) + " · nothing logged yet");
        }
        v.setTextViewText(R.id.streak, streak(s));
        ride(c, v);
        v.setOnClickPendingIntent(R.id.root, openApp(c, "cockpit", 21));
        v.setOnClickPendingIntent(R.id.fuelBtn, dialog(c, QuickFuelActivity.class, 22));
        v.setOnClickPendingIntent(R.id.navBtn, nav(c, s));
        return v;
    }

    // ---------- large: ride board ----------
    static RemoteViews large(Context c, AppWidgetManager mgr, int id) {
        JSONObject s = WidgetData.sum(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.w_large);
        float d = c.getResources().getDisplayMetrics().density;

        // rotating destination photo
        JSONObject nx = s.optJSONObject("next");
        ArrayList<JSONObject> list = new ArrayList<JSONObject>();
        if (nx != null && nx.optString("img", "").length() > 0) list.add(nx);
        JSONArray ds = s.optJSONArray("dests");
        if (ds != null) for (int i = 0; i < ds.length(); i++) {
            JSONObject o = ds.optJSONObject(i);
            if (o != null && (nx == null || !o.optString("id").equals(nx.optString("id")))) list.add(o);
        }
        if (!list.isEmpty()) {
            long slot = System.currentTimeMillis() / (3L * 3600 * 1000);
            JSONObject p = list.get((int) ((slot + WidgetData.photoOffset(c)) % list.size()));
            boolean isNext = nx != null && p.optString("id").equals(nx.optString("id"));
            Bundle o = mgr.getAppWidgetOptions(id);
            int wdp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0), hdp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
            if (wdp <= 0) wdp = 300;
            if (hdp <= 0) hdp = 340;
            int pw = Math.max(120, wdp - 16), ph = Math.max(64, Math.min(260, hdp - 16 - 214));
            float k = Math.min(1f, 900f / (pw * d));
            Bitmap b = photo(c, p.optString("img"), Math.round(pw * d * k), Math.round(ph * d * k), 16 * d * k);
            if (b != null) v.setImageViewBitmap(R.id.photo, b);
            v.setTextViewText(R.id.chip, isNext ? "NEXT RIDE" : "RIDE IDEA");
            v.setTextViewText(R.id.photoName, p.optString("name"));
            v.setTextViewText(R.id.photoKm, WidgetData.fmt(p.optDouble("km", 0), 0) + " km from " + start(s));
            v.setOnClickPendingIntent(R.id.photo, openApp(c, "dest-" + p.optString("id"), 51));
        } else {
            v.setTextViewText(R.id.photoName, "Open Hemi");
            v.setTextViewText(R.id.photoKm, "to load your routes");
            v.setOnClickPendingIntent(R.id.photo, openApp(c, "routes", 51));
        }
        v.setOnClickPendingIntent(R.id.photoNext, action(c, WidgetActions.PHOTO, 52));

        // next ride + weather
        if (nx != null) {
            v.setTextViewText(R.id.nextLabel, ("Next ride · " + nx.optString("name") + " · " + WidgetData.fmt(nx.optDouble("km", 0), 0) + " km").toUpperCase(Locale.US));
            v.setTextViewText(R.id.weather, weatherText(c, nx));
        } else {
            v.setTextViewText(R.id.nextLabel, "NEXT RIDE");
            v.setTextViewText(R.id.weather, "Pick one: Set as next ride on any route");
        }
        v.setOnClickPendingIntent(R.id.navBtn, nav(c, s));
        v.setOnClickPendingIntent(R.id.nextRow, nx != null ? openApp(c, "dest-" + nx.optString("id"), 53) : openApp(c, "routes", 53));

        // dream ladder
        JSONObject l = s.optJSONObject("ladder");
        if (l != null) {
            int pct = l.optInt("pct", 0);
            v.setImageViewBitmap(R.id.ring, ring(c, pct));
            v.setTextViewText(R.id.ladderT, l.optString("n") + " · " + pct + "% ready");
            v.setTextViewText(R.id.ladderMs, l.optString("ms"));
        } else {
            v.setImageViewBitmap(R.id.ring, ring(c, 0));
            v.setTextViewText(R.id.ladderT, "Dream ladder");
            v.setTextViewText(R.id.ladderMs, "Open the app to sync");
        }
        v.setOnClickPendingIntent(R.id.ladderRow, openApp(c, "ladder", 54));

        // skill of the day
        JSONObject sk = WidgetData.skillOfDay(c, s);
        int done = WidgetData.doneCount(c);
        if (sk != null) {
            v.setTextViewText(R.id.skillLabel, done > 0 ? "SKILL OF THE DAY · " + done + " DONE" : "SKILL OF THE DAY");
            v.setTextViewText(R.id.skill, sk.optString("n"));
            v.setViewVisibility(R.id.skillDone, View.VISIBLE);
            v.setOnClickPendingIntent(R.id.skillDone, action(c, WidgetActions.SKILL, 55));
        } else {
            v.setTextViewText(R.id.skillLabel, "SKILL OF THE DAY");
            v.setTextViewText(R.id.skill, done > 0 ? "All practised today. Nice." : "Open the app to sync skills");
            v.setViewVisibility(R.id.skillDone, View.GONE);
        }
        v.setOnClickPendingIntent(R.id.skillBox, openApp(c, "skills", 56));

        // stats line
        double fl = s.optDouble("fuelLeft", Double.NaN), avg = s.optDouble("avg", Double.NaN);
        int bike = DashFile.range(c, DashFile.dash(c));
        String st = (bike >= 0 ? "Range " + WidgetData.fmt(bike, 0) + " km" : Double.isNaN(fl) || Double.isNaN(avg) ? "Range —" : "Range " + WidgetData.fmt(fl * avg, 0) + " km")
                + (Double.isNaN(avg) ? "" : " · " + WidgetData.fmt(avg, 1) + " km/l") + " · " + streak(s).toLowerCase(Locale.US);
        v.setTextViewText(R.id.stats, st);

        ride(c, v);
        v.setOnClickPendingIntent(R.id.fuelBtn, dialog(c, QuickFuelActivity.class, 57));
        v.setOnClickPendingIntent(R.id.root, openApp(c, "cockpit", 58));
        return v;
    }

    static String weatherText(Context c, JSONObject nx) {
        JSONObject w = WidgetData.weather(c);
        if (w == null || Math.abs(w.optDouble("lat") - nx.optDouble("lat")) > 1e-3 || Math.abs(w.optDouble("lon") - nx.optDouble("lon")) > 1e-3
                || w.optLong("day", -1) != WidgetData.today()) return "Weather shows when you're online";
        int code = w.optInt("code", -1), pp = w.optInt("pp", -1);
        String t = wx(code) + " · " + Math.round(w.optDouble("tmax")) + "° / " + Math.round(w.optDouble("tmin")) + "°";
        if (pp >= 0) t += " · " + pp + "% rain";
        return t;
    }

    static String wx(int c) {
        if (c == 0) return "☀️ Clear";
        if (c == 1 || c == 2) return "⛅ Partly cloudy";
        if (c == 3) return "☁️ Cloudy";
        if (c == 45 || c == 48) return "🌫️ Fog";
        if (c >= 51 && c <= 57) return "🌦️ Drizzle";
        if (c >= 61 && c <= 67) return "🌧️ Rain";
        if (c >= 71 && c <= 77) return "❄️ Snow";
        if (c >= 80 && c <= 82) return "🌦️ Showers";
        if (c == 85 || c == 86) return "🌨️ Snow showers";
        if (c >= 95) return "⛈️ Storms";
        return "Today";
    }

    // ---------- bitmaps ----------
    static Bitmap photo(Context c, String asset, int w, int h, float radius) {
        if (asset == null || asset.isEmpty() || w <= 0 || h <= 0) return null;
        InputStream in = null;
        try {
            in = c.getAssets().open("www/" + asset);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            int sample = 1;
            while (o.outWidth / (sample * 2) >= w && o.outHeight / (sample * 2) >= h) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            in = c.getAssets().open("www/" + asset);
            Bitmap src = BitmapFactory.decodeStream(in, null, o2);
            if (src == null) return null;
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            BitmapShader sh = new BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            float sc = Math.max(w / (float) src.getWidth(), h / (float) src.getHeight());
            Matrix mx = new Matrix();
            mx.setScale(sc, sc);
            mx.postTranslate((w - src.getWidth() * sc) / 2f, (h - src.getHeight() * sc) / 2f);
            sh.setLocalMatrix(mx);
            p.setShader(sh);
            cv.drawRoundRect(new RectF(0, 0, w, h), radius, radius, p);
            src.recycle();
            return out;
        } catch (Exception e) {
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Exception ignored) { }
        }
    }

    static Bitmap ring(Context c, int pct) {
        float d = c.getResources().getDisplayMetrics().density;
        int s = Math.round(40 * d);
        Bitmap b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4.5f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        float in = 3f * d;
        RectF r = new RectF(in, in, s - in, s - in);
        p.setColor(0x38FFFFFF);
        cv.drawArc(r, 0, 360, false, p);
        p.setColor(LIME);
        if (pct > 0) cv.drawArc(r, -90, Math.min(100, pct) * 3.6f, false, p);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setColor(INK);
        t.setTextSize(11.5f * d);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        t.setTextAlign(Paint.Align.CENTER);
        cv.drawText(pct + "%", s / 2f, s / 2f - (t.descent() + t.ascent()) / 2f, t);
        return b;
    }
}
