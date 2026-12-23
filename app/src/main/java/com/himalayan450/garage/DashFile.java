package com.himalayan450.garage;

import android.content.Context;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import org.json.JSONObject;

/**
 * The two small files the garage and the projection's process share (see com.reau.app.hemi.HemiLink): dash.json is what the bike's dash said, read here;
 * garage.json is the garage's summary, written here. Each has one writer, and each write replaces the file whole.
 */
final class DashFile {
    static final long FRESH_MS = 24L * 3600 * 1000;

    private DashFile() { }

    private static AtomicFile at(Context c, String name) {
        File d = new File(c.getFilesDir(), "hemi");
        d.mkdirs();
        return new AtomicFile(new File(d, name));
    }

    static JSONObject dash(Context c) {
        try {
            return new JSONObject(new String(at(c, "dash.json").readFully(), "UTF-8"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    static void writeGarage(Context c, String json) {
        AtomicFile f = at(c, "garage.json");
        FileOutputStream o = null;
        try {
            o = f.startWrite();
            o.write(json.getBytes("UTF-8"));
            f.finishWrite(o);
        } catch (Exception e) {
            if (o != null) f.failWrite(o);
        }
    }

    /** The range the bike gave, in km, when it is from the last day and from after the last fill-up; -1 otherwise. */
    static int range(Context c, JSONObject dash) {
        if (dash.isNull("rangeKm")) return -1;
        long at = dash.optLong("rangeAt", 0);
        if (System.currentTimeMillis() - at > FRESH_MS || at < WidgetData.prefs(c).getLong("fill_ts", 0)) return -1;
        return dash.optInt("rangeKm", -1);
    }

    static String ago(long at) {
        long min = Math.max(0, (System.currentTimeMillis() - at) / 60000);
        if (min < 2) return "now";
        if (min < 60) return min + " min ago";
        return (min / 60) + " h ago";
    }
}
