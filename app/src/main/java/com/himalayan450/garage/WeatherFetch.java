package com.himalayan450.garage;

import android.content.BroadcastReceiver;
import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Today's forecast for the next ride, from Open-Meteo (free, no key). Cached for 90 minutes. */
public class WeatherFetch implements Runnable {
    private final Context c;
    private final BroadcastReceiver.PendingResult pr;
    private final double lat, lon;

    WeatherFetch(Context c, BroadcastReceiver.PendingResult pr, double lat, double lon) {
        this.c = c; this.pr = pr; this.lat = lat; this.lon = lon;
    }

    static void maybe(Context c, BroadcastReceiver.PendingResult pr) {
        JSONObject nx = WidgetData.sum(c).optJSONObject("next");
        if (nx == null || !WidgetData.has(nx, "lat") || !WidgetData.has(nx, "lon")) { if (pr != null) pr.finish(); return; }
        double lat = nx.optDouble("lat"), lon = nx.optDouble("lon");
        JSONObject w = WidgetData.weather(c);
        boolean fresh = w != null && Math.abs(w.optDouble("lat") - lat) < 1e-3 && Math.abs(w.optDouble("lon") - lon) < 1e-3
                && System.currentTimeMillis() - w.optLong("ts", 0) < 90L * 60 * 1000 && w.optLong("day", -1) == WidgetData.today();
        if (fresh) { if (pr != null) pr.finish(); return; }
        new Thread(new WeatherFetch(c.getApplicationContext(), pr, lat, lon)).start();
    }

    @Override
    public void run() {
        HttpURLConnection h = null;
        try {
            URL u = new URL(String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=1", lat, lon));
            h = (HttpURLConnection) u.openConnection();
            h.setConnectTimeout(8000);
            h.setReadTimeout(8000);
            h.setRequestProperty("User-Agent", "HemiGarage/5.0 (personal motorcycle log; Android)");
            if (h.getResponseCode() == 200) {
                BufferedReader r = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
                r.close();
                JSONObject d = new JSONObject(sb.toString()).getJSONObject("daily");
                JSONArray code = d.optJSONArray("weather_code"), tx = d.optJSONArray("temperature_2m_max"), tn = d.optJSONArray("temperature_2m_min"), pp = d.optJSONArray("precipitation_probability_max");
                JSONObject w = new JSONObject();
                w.put("lat", lat);
                w.put("lon", lon);
                w.put("ts", System.currentTimeMillis());
                w.put("day", WidgetData.today());
                w.put("code", code == null ? -1 : code.optInt(0, -1));
                w.put("tmax", tx == null ? 0 : tx.optDouble(0, 0));
                w.put("tmin", tn == null ? 0 : tn.optDouble(0, 0));
                w.put("pp", pp == null ? -1 : pp.optInt(0, -1));
                WidgetData.saveWeather(c, w);
                WidgetData.updateAll(c);
            }
        } catch (Exception ignored) {
        } finally {
            if (h != null) h.disconnect();
            if (pr != null) pr.finish();
        }
    }
}
