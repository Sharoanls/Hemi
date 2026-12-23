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

    // ---------- recorded rides, the crash alert and the group ----------
    /** Starts, ends, joins, leaves...: the words are RideService's. The rider is asked for the permissions first, and the page is told how it went. */
    @JavascriptInterface
    public void ride(String what, String json) {
        act.runOnUiThread(() -> act.ride(what, json));
    }

    @JavascriptInterface
    public String rideState() {
        return RideService.snapshot();
    }

    @JavascriptInterface
    public String rideList() {
        RideService.closeCut(act);
        return RideFiles.list(act).toString();
    }

    @JavascriptInterface
    public String rideTrack(String id) {
        return RideFiles.track(act, num(id)).toString();
    }

    /** The garage has the ride (or the rider threw it away): only the points of a kept one stay, for a GPX. */
    @JavascriptInterface
    public void rideTaken(String id, boolean keep) {
        if (keep) {
            org.json.JSONObject o = RideFiles.summary(act, num(id));
            if (o != null) try { o.put("taken", true); RideFiles.saveSummary(act, num(id), o); } catch (org.json.JSONException ignored) { }
        } else RideFiles.delete(act, num(id));
    }

    @JavascriptInterface
    public String safety() {
        return RideService.safety(act).toString();
    }

    @JavascriptInterface
    public void setSafety(String json) {
        try {
            RideFiles.write(RideService.safetyFile(act), new org.json.JSONObject(json).toString());
        } catch (org.json.JSONException e) { return; }
        RideService s = RideService.live;
        if (s != null) s.settingsChanged();
    }

    @JavascriptInterface
    public String newCode() {
        return GroupCrypt.newCode();
    }

    @JavascriptInterface
    public boolean goodCode(String code) {
        return GroupCrypt.valid(code);
    }

    /** Which permissions the rider has given. */
    @JavascriptInterface
    public String allowed() {
        return act.allowed();
    }

    @JavascriptInterface
    public void ask(String what) {
        act.runOnUiThread(() -> act.askFor(what));
    }

    @JavascriptInterface
    public void share(String text) {
        act.runOnUiThread(() -> act.shareText(text));
    }

    /** Where the phone is now; the answer comes to window.__h450Here. */
    @JavascriptInterface
    public void whereAmI() {
        act.runOnUiThread(act::whereAmI);
    }

    // ---------- offline maps ----------
    @JavascriptInterface
    public boolean saveMap(String json) {
        return OfflineMaps.save(act, json);
    }

    @JavascriptInterface
    public void cancelMap() {
        OfflineMaps.cancel();
    }

    @JavascriptInterface
    public String mapState() {
        return OfflineMaps.state(act);
    }

    @JavascriptInterface
    public void deleteMap(String id) {
        OfflineMaps.delete(act, id);
    }

    // ---------- backup ----------
    @JavascriptInterface
    public void backupData(String json, int own) {
        Backup.take(act, json, own);
        Backup.maybe(act);
    }

    @JavascriptInterface
    public String backupState() {
        return Backup.state(act);
    }

    @JavascriptInterface
    public void chooseBackup(boolean folder) {
        act.runOnUiThread(() -> act.chooseBackup(folder));
    }

    @JavascriptInterface
    public void backupNow() {
        new Thread(() -> { Backup.run(act.getApplicationContext(), true); act.say("window.__h450Backup&&window.__h450Backup()"); }, "backup").start();
    }

    @JavascriptInterface
    public void backupOff() {
        Backup.off(act);
    }

    // ---------- a fill-up from a photo ----------
    @JavascriptInterface
    public void scan(boolean camera) {
        act.runOnUiThread(() -> act.scan(camera));
    }

    private static long num(String id) {
        try { return Long.parseLong(id); } catch (NumberFormatException e) { return 0; }
    }

    /** Fill-ups, rides and skill practice logged on widgets since the app last looked. */
    @JavascriptInterface
    public String takePending() {
        return WidgetData.takePending(act);
    }

    @JavascriptInterface
    public String version() {
        return "6.0";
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
