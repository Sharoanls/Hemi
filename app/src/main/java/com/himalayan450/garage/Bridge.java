package com.himalayan450.garage;

import android.util.Base64;
import android.webkit.JavascriptInterface;
import java.nio.charset.StandardCharsets;

public class Bridge {
    private final GarageActivity act;

    public Bridge(GarageActivity act) {
        this.act = act;
    }

    @JavascriptInterface
    public void saveFile(String name, String mime, String data) {
        act.runOnUiThread(new SaveTask(act, name, mime, data.getBytes(StandardCharsets.UTF_8)));
    }

    @JavascriptInterface
    public void saveBase64(String name, String mime, String b64) {
        try {
            act.runOnUiThread(new SaveTask(act, name, mime, Base64.decode(b64, Base64.DEFAULT)));
        } catch (Exception ignored) { }
    }

    /** The app sends a fresh summary whenever data changes; widgets redraw from it. */
    @JavascriptInterface
    public void syncWidget(String json) {
        WidgetData.saveSumRaw(act, json);
        WidgetData.updateAll(act);
        WeatherFetch.maybe(act, null);
    }

    /** Fill-ups, rides and skill practice logged on widgets since the app last looked. */
    @JavascriptInterface
    public String takePending() {
        return WidgetData.takePending(act);
    }

    @JavascriptInterface
    public String version() {
        return "5.0";
    }

    /** What the bike's dash said last, where its link stands and the rides it was connected for; "{}" when it never connected. */
    @JavascriptInterface
    public String dashState() {
        return DashFile.dash(act).toString();
    }

    @JavascriptInterface
    public void openDash() {
        act.runOnUiThread(new OpenDash(act));
    }
}
