package com.himalayan450.garage;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * A copy of the garage, once a week, where the rider chose: a folder of the phone (the last eight are kept) or one file in Google Drive or another app, written over.
 * The page hands its logs over whenever they change; the copying needs no page open.
 */
@android.annotation.SuppressLint({"ApplySharedPref"})
final class Backup {
    static final long WEEK_MS = 7L * 24 * 3600 * 1000;
    static final int KEEP = 8;
    private static final String NAME = "Hemi backup ";

    private Backup() { }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("hemi_backup", Context.MODE_PRIVATE); }

    private static File data(Context c) { return new File(new File(c.getFilesDir(), "hemi"), "backup.json"); }

    /** What the page has now. A garage with nothing of the rider's own in it is not worth a copy, and never writes over one that is. */
    static void take(Context c, String json, int own) {
        data(c).getParentFile().mkdirs();
        RideFiles.write(data(c), json);
        prefs(c).edit().putInt("own", own).commit();
    }

    static void choose(Context c, Uri u, boolean folder) {
        try { c.getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION); } catch (SecurityException ignored) { }
        prefs(c).edit().putString("uri", u.toString()).putBoolean("folder", folder).remove("at").remove("err").remove("kept").commit();
    }

    static void off(Context c) {
        String u = prefs(c).getString("uri", null);
        if (u != null) try { c.getContentResolver().releasePersistableUriPermission(Uri.parse(u), Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION); } catch (SecurityException ignored) { }
        prefs(c).edit().remove("uri").remove("err").commit();
    }

    static boolean due(Context c) {
        SharedPreferences p = prefs(c);
        return p.contains("uri") && p.getInt("own", 0) > 0 && System.currentTimeMillis() - p.getLong("at", 0) >= WEEK_MS;
    }

    /** Copies if a week has passed, or now; blocking. */
    static synchronized boolean run(Context c, boolean now) {
        SharedPreferences p = prefs(c);
        if (!p.contains("uri") || !now && (!due(c) || System.currentTimeMillis() - p.getLong("tried", 0) < 6 * 3600 * 1000L)) return false;
        p.edit().putLong("tried", System.currentTimeMillis()).commit();
        int own = p.getInt("own", 0);
        String err = null;
        try {
            byte[] b = new android.util.AtomicFile(data(c)).readFully();
            if (own <= 0) err = "Nothing of your own is logged yet.";
            else if (!p.getBoolean("folder", true) && own * 2 < p.getInt("kept", 0) && !now) err = "The garage has far fewer entries than the last backup, so it was not written over. Tap Back up now if that is right.";
            else if (p.getBoolean("folder", true)) folder(c, Uri.parse(p.getString("uri", "")), b);
            else write(c, Uri.parse(p.getString("uri", "")), b);
        } catch (Exception e) {
            err = "The chosen place could not be reached. Choose it again.";
        }
        SharedPreferences.Editor e = p.edit();
        if (err == null) e.putLong("at", System.currentTimeMillis()).putInt("kept", own).remove("err");
        else e.putString("err", err);
        e.commit();
        return err == null;
    }

    private static void write(Context c, Uri u, byte[] b) throws IOException {
        try (OutputStream o = c.getContentResolver().openOutputStream(u, "wt")) {
            if (o == null) throw new IOException();
            o.write(b);
        }
    }

    private static void folder(Context c, Uri tree, byte[] b) throws IOException {
        Uri dir = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        String name = NAME + new SimpleDateFormat("yyyy-MM-dd HH-mm", Locale.ROOT).format(new Date()) + ".json";
        Uri f = DocumentsContract.createDocument(c.getContentResolver(), dir, "application/json", name);
        if (f == null) throw new IOException();
        write(c, f, b);
        // Only its own older copies are ever removed.
        List<String[]> mine = new ArrayList<>();
        try (Cursor q = c.getContentResolver().query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree)),
                new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_DOCUMENT_ID}, null, null, null)) {
            while (q != null && q.moveToNext()) if (q.getString(0) != null && q.getString(0).matches(NAME + "\\d{4}-\\d\\d-\\d\\d \\d\\d-\\d\\d.*\\.json")) mine.add(new String[]{q.getString(0), q.getString(1)});
        } catch (RuntimeException ignored) { }
        Collections.sort(mine, (x, y) -> y[0].compareTo(x[0]));
        for (int i = KEEP; i < mine.size(); i++) try { DocumentsContract.deleteDocument(c.getContentResolver(), DocumentsContract.buildDocumentUriUsingTree(tree, mine.get(i)[1])); } catch (IOException | RuntimeException ignored) { }
    }

    static String state(Context c) {
        SharedPreferences p = prefs(c);
        JSONObject o = new JSONObject();
        try {
            String u = p.getString("uri", null);
            o.put("on", u != null).put("folder", p.getBoolean("folder", true)).put("at", p.getLong("at", 0)).put("err", p.getString("err", ""));
            if (u != null) o.put("where", where(Uri.parse(u), p.getBoolean("folder", true)));
        } catch (JSONException ignored) { }
        return o.toString();
    }

    private static String where(Uri u, boolean folder) {
        if (folder) {
            String id = "";
            try { id = DocumentsContract.getTreeDocumentId(u); } catch (RuntimeException ignored) { }
            int k = id.indexOf(':');
            return k >= 0 && k + 1 < id.length() ? id.substring(k + 1) : "the folder you chose";
        }
        String a = u.getAuthority() == null ? "" : u.getAuthority();
        return a.contains("google.android.apps.docs") ? "Google Drive" : "the file you chose";
    }

    /** From the widgets' updates and the app's opening: cheap when nothing is due. */
    static void maybe(Context c) {
        if (!due(c)) return;
        final Context app = c.getApplicationContext();
        new Thread(() -> run(app, false), "backup").start();
    }
}
