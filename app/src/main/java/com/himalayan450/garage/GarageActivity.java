package com.himalayan450.garage;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.OutputStream;

public class GarageActivity extends Activity {
    static final int REQ_FILE = 41;
    static final int REQ_SAVE = 42;
    WebView web;
    ValueCallback<Uri[]> fileCallback;
    private byte[] pendingData;
    static final String BASE = "file:///android_asset/www/index.html";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.getDecorView().setBackgroundColor(0xFF0B0C0E);

        web = new WebView(this);
        web.setBackgroundColor(0xFF0B0C0E);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        // From Android 15 every window reaches under the system bars: the page is kept between them, and above the keyboard.
        FrameLayout box = new FrameLayout(this);
        box.setBackgroundColor(0xFF0B0C0E);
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
        s.setUserAgentString(s.getUserAgentString() + " HemiGarage/5.0 (personal motorcycle log; Android)");

        web.addJavascriptInterface(new Bridge(this), "AndroidApp");
        web.setWebViewClient(new AppWebClient(this));
        web.setWebChromeClient(new AppChromeClient(this));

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

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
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

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(window.appBack&&window.appBack())?'1':'0'", new BackCallback(this));
    }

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
    }
}
