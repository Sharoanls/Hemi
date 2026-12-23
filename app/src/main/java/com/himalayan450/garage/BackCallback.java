package com.himalayan450.garage;

import android.webkit.ValueCallback;

public class BackCallback implements ValueCallback<String> {
    private final GarageActivity act;

    public BackCallback(GarageActivity act) {
        this.act = act;
    }

    @Override
    public void onReceiveValue(String value) {
        act.afterBack(value);
    }
}
