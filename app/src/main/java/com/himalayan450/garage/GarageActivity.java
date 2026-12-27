package com.himalayan450.garage;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.View;
import android.view.Window;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.OutputStream;
import org.json.JSONException;
import org.json.JSONObject;

public class GarageActivity extends Activity {
    static final int REQ_FILE = 41;
    static final int REQ_SAVE = 42;
    static final int REQ_FOLDER = 43, REQ_FILE_BACKUP = 44, REQ_CAMERA = 45, REQ_PICK = 46, ASK_RIDE = 51, ASK_ONLY = 52, ASK_HERE = 53;
    private String waitingWhat, waitingJson;
    private Uri photo;
    WebView web;
    ValueCallback<Uri[]> fileCallback;
    private byte[] pendingData;
    static final String BASE = "file:///android_asset/www/index.html";

    @android.annotation.SuppressLint("SetJavaScriptEnabled") // the page is the app's own, from its assets
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        Window w = getWindow();
        w.getDecorView().setBackgroundColor(0xFF000000);

        web = new WebView(this);
        web.setBackgroundColor(0xFF000000);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        // From Android 15 every window reaches under the system bars: the page is kept between them, and above the keyboard.
        FrameLayout box = new FrameLayout(this);
        box.setBackgroundColor(0xFF000000);
        box.addView(web, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        box.setOnApplyWindowInsetsListener(new BarsInsets());
        setContentView(box);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setTextZoom(100);
        s.setSupportMultipleWindows(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setUserAgentString(s.getUserAgentString() + " HemiGarage/6.0 (personal motorcycle log; Android)");

        web.addJavascriptInterface(new Bridge(this), "AndroidApp");
        web.setWebViewClient(new AppWebClient(this));
        web.setWebChromeClient(new AppChromeClient(this));

        if (state != null && state.getString("photo") != null) photo = Uri.parse(state.getString("photo"));
        if (state != null) web.restoreState(state);
        else web.loadUrl(BASE + hashOf(getIntent(), true));
    }

    static String hashOf(Intent i, boolean withMark) {
        String h = i == null ? null : i.getStringExtra("hash");
        if (h == null || !h.matches("[a-z0-9_-]{1,60}")) return "";
        return withMark ? "#" + h : h;
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        String h = hashOf(i, false);
        if (!h.isEmpty() && web != null) web.evaluateJavascript("location.hash='" + h + "'", null);
    }

    /** The dash's half of Hemi, brought to the front with no animation: the two share one bar at the foot. */
    void openDash() {
        startActivity(new Intent().setClassName(this, "com.reau.app.MainActivity")
                .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NO_ANIMATION));
    }

    void openExternal(Uri u) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No app can open this link", Toast.LENGTH_SHORT).show();
        }
    }

    boolean chooseFile(ValueCallback<Uri[]> cb, WebChromeClient.FileChooserParams params) {
        if (fileCallback != null) fileCallback.onReceiveValue(null);
        fileCallback = cb;
        try {
            startActivityForResult(params.createIntent(), REQ_FILE);
        } catch (ActivityNotFoundException e) {
            fileCallback = null;
            return false;
        }
        return true;
    }

    void requestSave(String name, String mime, byte[] data) {
        pendingData = data;
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(mime == null || mime.isEmpty() ? "application/octet-stream" : mime);
        i.putExtra(Intent.EXTRA_TITLE, name);
        try {
            startActivityForResult(i, REQ_SAVE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No file manager available", Toast.LENGTH_LONG).show();
        }
    }

    void afterBack(String value) {
        if (value != null && value.contains("1")) return;
        if (web.canGoBack()) web.goBack();
        else finish();
    }

    void say(String js) {
        runOnUiThread(() -> { if (web != null) web.evaluateJavascript(js, null); });
    }

    // ---------- permissions ----------
    private boolean has(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    String allowed() {
        JSONObject o = new JSONObject();
        try {
            o.put("place", has(Manifest.permission.ACCESS_FINE_LOCATION)).put("here", canPlace()).put("sms", has(Manifest.permission.SEND_SMS))
                    .put("notes", Build.VERSION.SDK_INT < 33 || has(Manifest.permission.POST_NOTIFICATIONS))
                    .put("full", Build.VERSION.SDK_INT < 34 || getSystemService(NotificationManager.class).canUseFullScreenIntent())
                    .put("gps", getSystemService(LocationManager.class).isProviderEnabled(LocationManager.GPS_PROVIDER))
                    .put("battery", getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()));
        } catch (JSONException ignored) { }
        return o.toString();
    }

    private static String[] place() {
        return Build.VERSION.SDK_INT >= 33 ? new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.POST_NOTIFICATIONS}
                : new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION};
    }

    void askFor(String what) {
        try {
            switch (what) {
                case "sms": requestPermissions(new String[]{Manifest.permission.SEND_SMS}, ASK_ONLY); break;
                case "full": if (Build.VERSION.SDK_INT >= 34) startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + getPackageName()))); break;
                case "app": startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); break;
                case "gps": startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)); break;
                default: requestPermissions(place(), ASK_ONLY);
            }
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Open Android's settings for Hemi", Toast.LENGTH_LONG).show();
        }
    }

    void ride(String what, String json) {
        if (!RideService.allowed(this)) {
            waitingWhat = what;
            waitingJson = json;
            requestPermissions(place(), ASK_RIDE);
            return;
        }
        Bundle b = new Bundle();
        try {
            JSONObject o = new JSONObject(json == null || json.isEmpty() ? "{}" : json);
            for (String k : new String[]{"code", "name", "me"}) if (o.has(k)) b.putString(k, o.getString(k));
        } catch (JSONException ignored) { }
        String a = what.equals("start") ? RideService.START : what.equals("end") ? RideService.END : what.equals("join") ? RideService.JOIN : what.equals("leave") ? RideService.LEAVE
                : what.equals("test") ? RideService.TEST : null;
        boolean ok = a != null && RideService.go(this, a, b);
        say("window.__h450Ride&&window.__h450Ride('" + (ok ? "ok" : "no") + "')");
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] names, int[] given) {
        super.onRequestPermissionsResult(request, names, given);
        if (request == ASK_RIDE && waitingWhat != null) {
            String w = waitingWhat;
            waitingWhat = null;
            if (RideService.allowed(this)) ride(w, waitingJson);
            else say("window.__h450Ride&&window.__h450Ride('denied')");
        } else if (request == ASK_HERE) {
            if (canPlace()) whereAmI();
            else say("window.__h450Here&&window.__h450Here(null)");
        }
        say("window.__h450Allowed&&window.__h450Allowed()");
    }

    /** Whether the rider lets the app see at least about where the phone is. */
    private boolean canPlace() {
        return has(Manifest.permission.ACCESS_COARSE_LOCATION) || RideService.allowed(this);
    }

    void whereAmI() {
        if (!canPlace()) { requestPermissions(place(), ASK_HERE); return; }
        LocationManager lm = getSystemService(LocationManager.class);
        final boolean[] told = {false};
        LocationListener l = new LocationListener() {
            @Override public void onLocationChanged(Location at) { here(at, told); lm.removeUpdates(this); }
            @Override public void onProviderEnabled(String p) { }
            @Override public void onProviderDisabled(String p) { }
            @Override @SuppressWarnings("deprecation") public void onStatusChanged(String p, int s, Bundle b) { }
        };
        try {
            Location best = null;
            for (String p : lm.getProviders(true)) {
                Location k = lm.getLastKnownLocation(p);
                if (k != null && System.currentTimeMillis() - k.getTime() < 600000 && (best == null || k.getAccuracy() < best.getAccuracy())) best = k;
            }
            // The start of a route needs the neighbourhood, not the doorstep.
            if (best != null && best.getAccuracy() < 1500) { here(best, told); return; }
        } catch (SecurityException ignored) { }
        for (String p : new String[]{LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER}) {
            // With only the approximate place allowed, Android refuses the GPS: the network's answer is enough.
            try { if (lm.isProviderEnabled(p)) lm.requestLocationUpdates(p, 0, 0, l); } catch (SecurityException | IllegalArgumentException ignored) { }
        }
        web.postDelayed(() -> { lm.removeUpdates(l); here(null, told); }, 25000);
    }

    private void here(Location l, boolean[] told) {
        if (told[0]) return;
        told[0] = true;
        say("window.__h450Here&&window.__h450Here(" + (l == null ? "null" : "[" + l.getLatitude() + "," + l.getLongitude() + "]") + ")");
    }

    void shareText(String t) {
        try { startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), null)); } catch (ActivityNotFoundException ignored) { }
    }

    // ---------- backup and the photo of a pump ----------
    void chooseBackup(boolean folder) {
        Intent i = folder ? new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                : new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE, "Hemi backup.json");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try { startActivityForResult(i, folder ? REQ_FOLDER : REQ_FILE_BACKUP); } catch (ActivityNotFoundException e) { Toast.makeText(this, "No file manager available", Toast.LENGTH_LONG).show(); }
    }

    void scan(boolean camera) {
        try {
            if (camera) {
                java.io.File d = new java.io.File(getCacheDir(), "scan");
                d.mkdirs();
                photo = androidx.core.content.FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", new java.io.File(d, "pump.jpg"));
                Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, photo).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                i.setClipData(android.content.ClipData.newRawUri("", photo));
                startActivityForResult(i, REQ_CAMERA);
            } else startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), REQ_PICK);
        } catch (ActivityNotFoundException | SecurityException e) {
            say("window.__h450Scan&&window.__h450Scan({err:'No camera app could be opened. Pick a photo instead.'})");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (photo != null) out.putString("photo", photo.toString());
        web.saveState(out);
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == REQ_FILE) {
            if (fileCallback != null) {
                fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
                fileCallback = null;
            }
        } else if (request == REQ_FOLDER || request == REQ_FILE_BACKUP) {
            if (result == RESULT_OK && data != null && data.getData() != null) {
                Backup.choose(this, data.getData(), request == REQ_FOLDER);
                new Thread(() -> { Backup.run(getApplicationContext(), true); say("window.__h450Backup&&window.__h450Backup()"); }, "backup").start();
            }
        } else if (request == REQ_CAMERA || request == REQ_PICK) {
            Uri u = request == REQ_CAMERA ? photo : data == null ? null : data.getData();
            if (result == RESULT_OK && u != null) new ScanTask(this, u).start();
            else say("window.__h450Scan&&window.__h450Scan({})");
        } else if (request == REQ_SAVE) {
            if (result == RESULT_OK && data != null && data.getData() != null && pendingData != null) {
                OutputStream os = null;
                try {
                    os = getContentResolver().openOutputStream(data.getData());
                    os.write(pendingData);
                    Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Toast.makeText(this, "Could not save the file", Toast.LENGTH_LONG).show();
                } finally {
                    try { if (os != null) os.close(); } catch (Exception ignored) { }
                }
            }
            pendingData = null;
        }
    }

    /** Android before 13 calls it; from 13 on, the back gesture comes by the callback of [onCreate]. */
    @Override
    @android.annotation.SuppressLint("GestureBackNavigation")
    public void onBackPressed() { back(); }

    private void back() { web.evaluateJavascript("(window.appBack&&window.appBack())?'1':'0'", new BackCallback(this)); }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        web.evaluateJavascript("window.__h450Resume&&window.__h450Resume()", null);
        Backup.maybe(this);
    }
}
