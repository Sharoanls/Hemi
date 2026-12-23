package com.himalayan450.garage;

import android.net.Uri;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;

public class AppChromeClient extends WebChromeClient {
    private final GarageActivity act;

    public AppChromeClient(GarageActivity act) {
        this.act = act;
    }

    @Override
    public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
        return act.chooseFile(cb, params);
    }
}
