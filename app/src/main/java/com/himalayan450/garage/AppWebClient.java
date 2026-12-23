package com.himalayan450.garage;

import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class AppWebClient extends WebViewClient {
    private final GarageActivity act;

    public AppWebClient(GarageActivity act) {
        this.act = act;
    }

    /** The map's tiles that were saved for a route come from the phone. */
    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
        return OfflineMaps.answer(act, req.getUrl());
    }

    @Override
    public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
        Uri u = req.getUrl();
        String scheme = u.getScheme() == null ? "" : u.getScheme();
        if (scheme.equals("file")) return false;
        act.openExternal(u);
        return true;
    }
}
