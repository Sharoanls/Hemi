package com.himalayan450.garage;

import android.content.Context;
import android.util.AtomicFile;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Recorded rides on the phone: a CSV of points and a small summary for each, named by the moment the ride began. They stay in the app's own storage; the garage
 * takes a ride into its log and tells which ones it has taken.
 */
final class RideFiles {
    private RideFiles() { }

    static File dir(Context c) {
        File d = new File(new File(c.getFilesDir(), "hemi"), "rides");
        d.mkdirs();
        return d;
    }

    static File points(Context c, long id) { return new File(dir(c), id + ".csv"); }

    private static File sum(Context c, long id) { return new File(dir(c), id + ".json"); }

    static void write(File file, String text) {
        AtomicFile f = new AtomicFile(file);
        FileOutputStream o = null;
        try {
            o = f.startWrite();
            o.write(text.getBytes("UTF-8"));
            f.finishWrite(o);
        } catch (IOException e) {
            if (o != null) f.failWrite(o);
        }
    }

    static JSONObject read(File file) {
        try {
            return new JSONObject(new String(new AtomicFile(file).readFully(), "UTF-8"));
        } catch (IOException | JSONException e) {
            return null;
        }
    }

    static void saveSummary(Context c, long id, JSONObject o) { write(sum(c, id), o.toString()); }

    static JSONObject summary(Context c, long id) { return read(sum(c, id)); }

    static void append(Context c, long id, RideTrack t) {
        try (FileWriter w = new FileWriter(points(c, id), true)) {
            w.write(String.format(Locale.ROOT, "%d,%.6f,%.6f,%s,%.1f%n", t.lastMs, t.lat, t.lon, Double.isNaN(t.alt) ? "" : String.format(Locale.ROOT, "%.0f", t.alt), t.kmh));
        } catch (IOException ignored) { }
    }

    /** The rides that are finished, newest first. */
    static JSONArray list(Context c) {
        JSONArray a = new JSONArray();
        File[] fs = dir(c).listFiles((d, n) -> n.matches("\\d+\\.json"));
        if (fs == null) return a;
        Arrays.sort(fs, (x, y) -> y.getName().compareTo(x.getName()));
        for (File f : fs) {
            JSONObject o = read(f);
            if (o != null && o.optLong("end", 0) > 0) a.put(o);
        }
        return a;
    }

    /** The points as [[time, lat, lon, height or null, km/h], ...]. */
    static JSONArray track(Context c, long id) {
        JSONArray a = new JSONArray();
        try (BufferedReader r = new BufferedReader(new FileReader(points(c, id)))) {
            for (String s; (s = r.readLine()) != null; ) {
                String[] p = s.split(",", -1);
                if (p.length < 5) continue;
                try {
                    a.put(new JSONArray().put(Long.parseLong(p[0])).put(Double.parseDouble(p[1])).put(Double.parseDouble(p[2]))
                            .put(p[3].isEmpty() ? JSONObject.NULL : (Object) Integer.parseInt(p[3])).put(Double.parseDouble(p[4])));
                } catch (NumberFormatException | JSONException ignored) { }
            }
        } catch (IOException ignored) { }
        return a;
    }

    static void delete(Context c, long id) {
        points(c, id).delete();
        sum(c, id).delete();
    }
}
