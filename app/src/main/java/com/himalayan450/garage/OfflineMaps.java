package com.himalayan450.garage;

import android.content.Context;
import android.net.Uri;
import android.webkit.WebResourceResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Maps kept on the phone for the roads with no signal. The rider saves one route at a time; the page then finds its tiles here before it asks the net. The limits are
 * OpenFreeMap's own for downloads: 3,000 tiles and 50 MB each, four at a time, with the app's name on every request.
 */
final class OfflineMaps {
    static final String HOST = "tiles.openfreemap.org", AGENT = "HemiGarage/6.0 (Android; https://github.com/Sharoanls/Hemi)";
    static final int MOST_TILES = 3000, AT_ONCE = 4;
    static final long MOST_BYTES = 50L * 1024 * 1024;
    private static final Pattern TILE = Pattern.compile("(\\d{1,2})/(\\d{1,7})/(\\d{1,7})(?:\\.pbf)?");
    private static final byte[] NONE = new byte[0];

    private static volatile String busy = "";
    private static volatile boolean stop;
    private static final AtomicInteger done = new AtomicInteger(), failed = new AtomicInteger();
    private static final AtomicLong bytes = new AtomicLong();
    private static volatile int total;

    private OfflineMaps() { }

    private static File root(Context c) { return new File(c.getFilesDir(), "maps"); }

    private static File tile(Context c, String zxy) { return new File(root(c), "t/" + zxy); }

    private static File region(Context c, String id) { return new File(root(c), "r/" + id + ".json"); }

    static boolean goodId(String id) { return id != null && id.matches("[a-z0-9_]{1,60}"); }

    // ---------- the page's side ----------
    /** A tile the phone has, or null for the net to answer. */
    static WebResourceResponse answer(Context c, Uri u) {
        if (u == null || !HOST.equals(u.getHost()) || u.getPath() == null || !u.getPath().endsWith(".pbf")) return null;
        Matcher m = Pattern.compile("/(\\d{1,2}/\\d{1,7}/\\d{1,7})\\.pbf$").matcher(u.getPath());
        if (!m.find()) return null;
        File f = tile(c, m.group(1));
        if (!f.isFile()) return null;
        try {
            byte[] b = plain(all(new FileInputStream(f)));
            Map<String, String> h = new HashMap<>();
            h.put("Access-Control-Allow-Origin", "*");
            h.put("Cache-Control", "max-age=86400");
            // A tile with nothing on it was kept as an empty file.
            return new WebResourceResponse("application/x-protobuf", null, 200, "OK", h, new ByteArrayInputStream(b));
        } catch (IOException e) {
            return null;
        }
    }

    static byte[] plain(byte[] b) throws IOException {
        return b.length > 2 && (b[0] & 255) == 0x1f && (b[1] & 255) == 0x8b ? all(new GZIPInputStream(new ByteArrayInputStream(b))) : b;
    }

    private static byte[] all(InputStream in) throws IOException {
        try (InputStream i = in) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            for (int n; (n = i.read(b)) > 0; ) o.write(b, 0, n);
            return o.toByteArray();
        }
    }

    // ---------- saving ----------
    /** Starts to save a region; false when one is being saved or the ask is not a fair one. */
    static synchronized boolean save(Context c, String json) {
        if (!busy.isEmpty()) return false;
        final String id, name, template;
        final List<String> tiles = new ArrayList<>();
        try {
            JSONObject o = new JSONObject(json);
            id = o.getString("id");
            name = o.optString("name");
            template = o.getString("tiles");
            Uri u = Uri.parse(template);
            if (!goodId(id) || !"https".equals(u.getScheme()) || !HOST.equals(u.getHost())) return false;
            JSONArray a = o.getJSONArray("list");
            for (int i = 0; i < a.length() && tiles.size() < MOST_TILES; i++) if (TILE.matcher(a.optString(i)).matches()) tiles.add(a.optString(i));
        } catch (JSONException e) {
            return false;
        }
        if (tiles.isEmpty()) return false;
        busy = id;
        stop = false;
        done.set(0);
        failed.set(0);
        bytes.set(0);
        total = tiles.size();
        final Context app = c.getApplicationContext();
        new Thread(() -> {
            try { fetchAll(app, id, name, template, tiles); } finally { busy = ""; }
        }, "maps").start();
        return true;
    }

    private static void fetchAll(Context c, String id, String name, String template, List<String> tiles) {
        ExecutorService pool = Executors.newFixedThreadPool(AT_ONCE);
        for (String t : tiles) pool.execute(() -> {
            if (stop || bytes.get() > MOST_BYTES || failed.get() > 60) return;
            File f = tile(c, t);
            // The same place on two routes is fetched once.
            if (!f.isFile() && !fetch(template, t, f)) { failed.incrementAndGet(); return; }
            bytes.addAndGet(f.length());
            done.incrementAndGet();
        });
        pool.shutdown();
        try { pool.awaitTermination(2, TimeUnit.HOURS); } catch (InterruptedException ignored) { }
        try {
            JSONArray have = new JSONArray();
            for (String t : tiles) if (tile(c, t).isFile()) have.put(t);
            if (have.length() == 0) return;
            region(c, id).getParentFile().mkdirs();
            RideFiles.write(region(c, id), new JSONObject().put("id", id).put("name", name).put("at", System.currentTimeMillis()).put("bytes", bytes.get())
                    .put("n", have.length()).put("of", tiles.size()).put("list", have).toString());
        } catch (JSONException ignored) { }
    }

    private static boolean fetch(String template, String t, File f) {
        String[] p = t.split("/");
        for (int go = 0; go < 3 && !stop; go++) {
            HttpURLConnection h = null;
            try {
                h = (HttpURLConnection) new URL(template.replace("{z}", p[0]).replace("{x}", p[1]).replace("{y}", p[2])).openConnection();
                h.setConnectTimeout(15000);
                h.setReadTimeout(20000);
                h.setRequestProperty("User-Agent", AGENT);
                h.setRequestProperty("Accept-Encoding", "gzip");
                int s = h.getResponseCode();
                byte[] b = s == 200 ? all(h.getInputStream()) : s == 204 || s == 404 ? NONE : null;
                if (b != null) {
                    f.getParentFile().mkdirs();
                    File part = new File(f.getPath() + "." + Thread.currentThread().getId());
                    try (FileOutputStream o = new FileOutputStream(part)) { o.write(b); }
                    if (part.renameTo(f)) return true;
                }
            } catch (IOException ignored) {
            } finally {
                if (h != null) h.disconnect();
            }
            try { Thread.sleep(800L << go); } catch (InterruptedException e) { return false; }
        }
        return false;
    }

    static void cancel() { stop = true; }

    static String state(Context c) {
        JSONObject o = new JSONObject();
        try {
            o.put("busy", busy).put("done", done.get()).put("total", total).put("bytes", bytes.get()).put("failed", failed.get());
            JSONArray a = new JSONArray();
            for (JSONObject r : regions(c)) { r.remove("list"); a.put(r); }
            o.put("saved", a);
        } catch (JSONException ignored) { }
        return o.toString();
    }

    private static List<JSONObject> regions(Context c) {
        List<JSONObject> l = new ArrayList<>();
        File[] fs = new File(root(c), "r").listFiles((d, n) -> n.endsWith(".json"));
        if (fs != null) for (File f : fs) { JSONObject o = RideFiles.read(f); if (o != null) l.add(o); }
        return l;
    }

    /** Removes a region and every tile no other region needs. */
    static void delete(Context c, String id) {
        if (!goodId(id) || id.equals(busy)) return;
        JSONObject gone = RideFiles.read(region(c, id));
        region(c, id).delete();
        if (gone == null || gone.optJSONArray("list") == null) return;
        Set<String> need = new HashSet<>();
        for (JSONObject r : regions(c)) { JSONArray a = r.optJSONArray("list"); for (int i = 0; a != null && i < a.length(); i++) need.add(a.optString(i)); }
        JSONArray a = gone.optJSONArray("list");
        for (int i = 0; i < a.length(); i++) if (!need.contains(a.optString(i)) && TILE.matcher(a.optString(i)).matches()) tile(c, a.optString(i)).delete();
    }
}
