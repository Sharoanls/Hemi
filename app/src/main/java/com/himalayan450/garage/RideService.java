package com.himalayan450.garage;

import com.reau.app.R;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.telephony.SmsManager;
import java.io.File;
import java.security.GeneralSecurityException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * What runs while the phone is in a pocket: it records the ride from the GPS, watches for a crash and shares the place with the group. It runs only while the
 * rider asked for one of them, with a notification that says so, and in the garage's process, so a fault here never touches the picture on the dash.
 */
public class RideService extends Service implements LocationListener, SensorEventListener {
    static final String START = "com.himalayan450.garage.RIDE_START", END = "com.himalayan450.garage.RIDE_END", OK = "com.himalayan450.garage.RIDE_OK",
            JOIN = "com.himalayan450.garage.GROUP_JOIN", LEAVE = "com.himalayan450.garage.GROUP_LEAVE", TEST = "com.himalayan450.garage.CRASH_TEST",
            HELP = "com.himalayan450.garage.CRASH_HELP";
    static final String CH_RIDE = "hemi_ride", CH_CRASH = "hemi_crash";
    static final int N_RIDE = 4501, N_CRASH = 4502, COUNTDOWN_S = 60;
    static final double AUTO_MIN_M = 1000, MIN_M = 100;
    private static final double RIDING_AGAIN_KMH = 20;
    private static final int SMS_TRIES = 8;

    /** The one running; read by the bridge and the crash screen, which live in the same process. */
    static volatile RideService live;

    private Handler h;
    private HandlerThread thread;
    private LocationManager lm;
    private SensorManager sm;
    private PowerManager.WakeLock wake;
    private NotificationManager nm;

    private boolean recording, auto, watching, listening;
    private RideTrack track;
    private CrashDetector detector;
    private SensorClock sensorClock = new SensorClock();
    private int readings, rate = -1;
    private long ratedAt;
    private GroupRide group;
    private long fixAt, savedAt, notedAt, toldAt;
    private double lastLat = Double.NaN, lastLon = Double.NaN, lastAcc;

    // The question to the rider: 0 none, 1 counting down, 2 the message is out (or could not go).
    private int asking;
    private boolean test;
    private long askedUntil;
    private String outcome = "";
    private int tries, ridingFixes;
    private MediaPlayer siren;
    private BroadcastReceiver sent;

    // ---------- from outside ----------
    static boolean allowed(Context c) { return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED; }

    static boolean go(Context c, String action, Bundle extra) {
        if (!allowed(c)) return false;
        Intent i = new Intent(c, RideService.class).setAction(action);
        if (extra != null) i.putExtras(extra);
        try {
            c.startForegroundService(i);
            return true;
        } catch (RuntimeException e) {
            // Android refuses a start from the background: the rider can still start it from the app.
            return false;
        }
    }

    static File safetyFile(Context c) { return new File(new File(c.getFilesDir(), "hemi"), "safety.json"); }

    static JSONObject safety(Context c) {
        JSONObject o = RideFiles.read(safetyFile(c));
        return o == null ? new JSONObject() : o;
    }

    private static File current(Context c) { return new File(RideFiles.dir(c), "current"); }

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        live = this;
        nm = getSystemService(NotificationManager.class);
        lm = getSystemService(LocationManager.class);
        sm = getSystemService(SensorManager.class);
        thread = new HandlerThread("ride");
        thread.start();
        h = new Handler(thread.getLooper());
        nm.createNotificationChannel(new NotificationChannel(CH_RIDE, "Ride recording", NotificationManager.IMPORTANCE_LOW));
        NotificationChannel crash = new NotificationChannel(CH_CRASH, "Crash alert", NotificationManager.IMPORTANCE_HIGH);
        crash.setDescription("Asks whether you are OK after a hard fall, before it messages your contacts.");
        crash.setSound(null, null);
        crash.setBypassDnd(true);
        crash.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(crash);
    }

    @Override
    public int onStartCommand(Intent i, int flags, int id) {
        try {
            startForeground(N_RIDE, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } catch (RuntimeException e) {
            // Brought back by Android with no right to the location: keep what was recorded and go.
            h.post(() -> { closeStale(this); stopSelf(); });
            return START_NOT_STICKY;
        }
        String a = i == null || i.getAction() == null ? "" : i.getAction();
        Bundle x = i == null || i.getExtras() == null ? Bundle.EMPTY : i.getExtras();
        h.post(() -> act(a, x));
        return START_STICKY;
    }

    private synchronized void act(String a, Bundle x) {
        switch (a) {
            case START: begin(x.getBoolean("auto")); break;
            case END: if (!x.getBoolean("auto") || auto) finish(); break;
            case JOIN: join(x.getString("code", ""), x.getString("name", "Rider"), x.getString("me", "")); break;
            case LEAVE: if (group != null) { group.leave(); group = null; } break;
            case TEST: ask(true); break;
            case OK: fine(); break;
            case HELP: if (asking == 1) help(); break;
            default: resume(); break;
        }
        settle();
    }

    /** Listens to what is needed now, and ends when nothing is. */
    private void settle() {
        if (!recording && group == null && asking == 0) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return;
        }
        if (!listening) {
            try {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this, thread.getLooper());
                listening = true;
                Location l = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (l != null && Double.isNaN(lastLat) && System.currentTimeMillis() - l.getTime() < 120000) place(l);
            } catch (SecurityException | IllegalArgumentException ignored) { }
        }
        boolean want = recording && safety(this).optBoolean("crash") && asking == 0;
        if (want && !watching) {
            Sensor s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (s != null) {
                detector = new CrashDetector(knock(), s.getMaximumRange());
                sensorClock = new SensorClock();
                watching = sm.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME, h);
            }
        } else if (!want && watching) {
            sm.unregisterListener(this);
            watching = false;
        }
        boolean hold = recording || asking != 0;
        if (hold && wake == null) {
            wake = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "hemi:ride");
            wake.acquire(16 * 3600 * 1000L);
        } else if (!hold && wake != null) {
            if (wake.isHeld()) wake.release();
            wake = null;
        }
        nm.notify(N_RIDE, note());
    }

    private double knock() {
        String s = safety(this).optString("sens", "normal");
        return s.equals("high") ? 3.5 : s.equals("low") ? 7 : 5;
    }

    /** The settings changed in the garage. */
    void settingsChanged() {
        h.post(() -> {
            synchronized (this) {
                if (watching) {
                    sm.unregisterListener(this);
                    watching = false;
                }
                settle();
            }
        });
    }

    // ---------- the recording ----------
    private void begin(boolean byDash) {
        if (recording) return;
        closeStale(this);
        recording = true;
        auto = byDash;
        track = new RideTrack(System.currentTimeMillis());
        saveCurrent();
        WidgetData.setRideStart(this, track.startMs);
        WidgetData.updateAll(this);
    }

    private void resume() {
        JSONObject o = RideFiles.read(current(this));
        if (o == null || System.currentTimeMillis() - o.optLong("last") > 30 * 60000L) {
            closeStale(this);
            return;
        }
        track = new RideTrack(o.optLong("start"));
        track.resume(o.optDouble("m"), o.optLong("mv"), o.optDouble("top"), o.has("high") ? o.optDouble("high") : Double.NaN);
        recording = true;
        auto = o.optBoolean("auto");
    }

    private JSONObject totals() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", track.startMs).put("start", track.startMs).put("last", Math.max(track.lastMs, track.startMs)).put("m", Math.round(track.metres)).put("mv", track.movingMs)
                    .put("top", Math.round(track.topKmh)).put("auto", auto);
            if (!Double.isNaN(track.highest)) o.put("high", Math.round(track.highest));
        } catch (JSONException ignored) { }
        return o;
    }

    private void saveCurrent() {
        RideFiles.write(current(this), totals().toString());
        savedAt = SystemClock.elapsedRealtime();
    }

    /** A ride left open by a phone that switched off becomes a finished one. */
    private static void closeStale(Context c) {
        JSONObject o = RideFiles.read(current(c));
        if (o != null) keep(c, o, o.optLong("last"));
        current(c).delete();
    }

    /** The garage asks for the finished rides: one the phone cut short, with nobody left to go on with it, is one of them. */
    static void closeCut(Context c) {
        JSONObject o = live == null ? RideFiles.read(current(c)) : null;
        if (o == null || System.currentTimeMillis() - o.optLong("last") < 3 * 60000L) return;
        closeStale(c);
        WidgetData.setRideStart(c, 0);
        WidgetData.updateAll(c);
    }

    private static void keep(Context c, JSONObject o, long end) {
        long id = o.optLong("start");
        if (o.optDouble("m") < (o.optBoolean("auto") ? AUTO_MIN_M : MIN_M)) {
            RideFiles.delete(c, id);
            return;
        }
        try { o.put("end", end); } catch (JSONException ignored) { }
        RideFiles.saveSummary(c, id, o);
    }

    private void finish() {
        if (!recording) return;
        recording = false;
        keep(this, totals(), auto ? track.lastMs : System.currentTimeMillis());
        current(this).delete();
        track = null;
        WidgetData.setRideStart(this, 0);
        WidgetData.updateAll(this);
    }

    @Override
    public void onLocationChanged(Location l) {
        synchronized (this) {
            place(l);
            long now = l.getTime();
            double v = l.hasSpeed() ? l.getSpeed() : Double.NaN;
            if (recording && track.add(now, l.getLatitude(), l.getLongitude(), l.hasAltitude() ? l.getAltitude() : Double.NaN, l.getAccuracy(), v)) RideFiles.append(this, track.startMs, track);
            double kmh = recording ? track.kmh : Double.isNaN(v) ? 0 : v * 3.6;
            if (detector != null && watching && l.getAccuracy() <= RideTrack.MAX_ACCURACY_M) detector.speed(SystemClock.elapsedRealtime(), Double.isNaN(v) ? kmh : v * 3.6);
            // Riding on answers the question as well as the button does.
            ridingFixes = kmh > RIDING_AGAIN_KMH ? ridingFixes + 1 : 0;
            if (asking == 1 && !test && ridingFixes >= 6) { fine(); settle(); }
            long up = SystemClock.elapsedRealtime();
            if (recording && up - savedAt > 20000) saveCurrent();
            if (up - notedAt > 5000) { notedAt = up; nm.notify(N_RIDE, note()); }
            if (group != null && up - toldAt > (kmh > 5 ? 8000 : 25000)) tellGroup(kmh);
        }
    }

    private void place(Location l) {
        lastLat = l.getLatitude();
        lastLon = l.getLongitude();
        lastAcc = l.getAccuracy();
        fixAt = System.currentTimeMillis();
    }

    @Override public void onProviderEnabled(String p) { }

    @Override public void onProviderDisabled(String p) { }

    @Override @SuppressWarnings("deprecation") public void onStatusChanged(String p, int s, Bundle b) { }

    // ---------- the crash alert ----------
    @Override
    public void onSensorChanged(SensorEvent e) {
        synchronized (this) {
            if (detector == null || asking != 0 || !watching) return;
            readings++;
            if (detector.accel(sensorClock.at(e.timestamp, SystemClock.elapsedRealtime()), e.values[0], e.values[1], e.values[2])) {
                ask(false);
                settle();
            }
        }
    }

    /** The readings a second the crash alert really gets, looked at every two seconds or more; -1 before the first look. */
    private int rate() {
        long now = SystemClock.elapsedRealtime();
        if (ratedAt == 0) { ratedAt = now; readings = 0; }
        if (now - ratedAt >= 2000) {
            rate = (int) (readings * 1000L / (now - ratedAt));
            readings = 0;
            ratedAt = now;
        }
        return rate;
    }

    @Override public void onAccuracyChanged(Sensor s, int a) { }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            synchronized (RideService.this) {
                if (asking != 1) return;
                if (SystemClock.elapsedRealtime() >= askedUntil) help();
                else h.postDelayed(this, 500);
            }
        }
    };

    private void ask(boolean isTest) {
        if (asking != 0) return;
        asking = 1;
        test = isTest;
        ridingFixes = 0;
        outcome = "";
        tries = 0;
        askedUntil = SystemClock.elapsedRealtime() + (isTest ? 15 : COUNTDOWN_S) * 1000L;
        Intent i = new Intent(this, CrashActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent open = PendingIntent.getActivity(this, 61, i, WidgetRender.FL);
        nm.notify(N_CRASH, new Notification.Builder(this, CH_CRASH).setSmallIcon(R.drawable.ic_stat_reau).setContentTitle(isTest ? "Crash alert test" : "Are you OK?")
                .setContentText(isTest ? "This is only a test. Nobody will be messaged." : "Tap I'm OK, or your contacts get your location.")
                .setCategory(Notification.CATEGORY_ALARM).setOngoing(true).setColor(0xFFFF6B00).setContentIntent(open).setFullScreenIntent(open, true)
                .addAction(new Notification.Action.Builder(null, "I'm OK", self(OK, 62)).build()).build());
        try { startActivity(i); } catch (RuntimeException ignored) { }
        noise(true);
        h.postDelayed(tick, 500);
    }

    private void noise(boolean on) {
        Vibrator v = getSystemService(Vibrator.class);
        if (!on) {
            if (siren != null) { siren.release(); siren = null; }
            if (v != null) v.cancel();
            return;
        }
        AudioAttributes alarm = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        try {
            siren = new MediaPlayer();
            siren.setAudioAttributes(alarm);
            siren.setDataSource(this, RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM) == null
                    ? android.provider.Settings.System.DEFAULT_RINGTONE_URI : RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM));
            siren.setLooping(true);
            siren.prepare();
            siren.start();
        } catch (Exception e) {
            if (siren != null) { siren.release(); siren = null; }
        }
        if (v != null) v.vibrate(VibrationEffect.createWaveform(new long[]{0, 700, 400}, 0), alarm);
    }

    /** The rider is well: before the message goes, nothing is sent; after it, the contacts are told. */
    private void fine() {
        if (asking == 0) return;
        boolean out = asking == 2 && !test && !outcome.startsWith("No");
        h.removeCallbacks(tick);
        noise(false);
        if (out) sms("This is Hemi again: " + rider() + " says they are OK. Please ignore the last message.", false);
        boolean real = !test;
        asking = 0;
        test = false;
        if (group != null && real) tellGroup(track == null ? 0 : track.kmh);
        nm.cancel(N_CRASH);
    }

    private String rider() {
        String n = safety(this).optString("name", "").trim();
        return n.isEmpty() ? "the owner of this phone" : n;
    }

    private void help() {
        asking = 2;
        h.removeCallbacks(tick);
        if (test) {
            outcome = "Test finished. In a real crash your contacts would get a text message now.";
            noise(false);
            return;
        }
        StringBuilder s = new StringBuilder("Hemi crash alert: ").append(rider()).append(" may have crashed on a motorcycle and is not answering.");
        if (!Double.isNaN(lastLat)) {
            s.append(" Place: https://maps.google.com/?q=").append(String.format(Locale.ROOT, "%.6f,%.6f", lastLat, lastLon))
                    .append(" at ").append(new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date(fixAt)));
        } else s.append(" The place is not known.");
        s.append(". Call now. If there is no answer, call 112.");
        sms(s.toString(), true);
        if (group != null) tellGroup(0);
    }

    private ArrayList<String> numbers() {
        ArrayList<String> l = new ArrayList<>();
        JSONArray a = safety(this).optJSONArray("contacts");
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            String n = o == null ? "" : o.optString("p", "").replaceAll("[^+0-9]", "");
            if (n.length() >= 3) l.add(n);
        }
        return l;
    }

    @SuppressWarnings("deprecation")
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void sms(String text, boolean report) {
        ArrayList<String> to = numbers();
        if (to.isEmpty()) { if (report) outcome = "No contact is set. Call for help yourself: 112."; return; }
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            if (report) outcome = "No text was sent: Hemi may not send messages. Call 112.";
            return;
        }
        if (report) outcome = "Sending your location…";
        if (sent == null) {
            sent = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent i) {
                    boolean ok = getResultCode() == android.app.Activity.RESULT_OK;
                    synchronized (RideService.this) {
                        if (ok) outcome = "Your contacts have your location.";
                        else if (!outcome.startsWith("Your contacts")) {
                            outcome = "The message has not gone yet. Trying again…";
                            // A valley with no signal: try for some minutes more.
                            if (++tries <= SMS_TRIES * Math.max(1, numbers().size())) h.postDelayed(() -> { synchronized (RideService.this) { if (asking == 2 && !outcome.startsWith("Your contacts")) help(); } }, 40000);
                            else outcome = "No text could be sent. Call 112.";
                        }
                    }
                }
            };
            IntentFilter f = new IntentFilter("com.himalayan450.garage.SMS_SENT");
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(sent, f, null, h, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(sent, f, null, h); // before Android 13 there is no flag to give
        }
        SmsManager m = Build.VERSION.SDK_INT >= 31 ? getSystemService(SmsManager.class) : SmsManager.getDefault();
        for (String n : to) {
            try {
                ArrayList<String> parts = m.divideMessage(text);
                ArrayList<PendingIntent> done = new ArrayList<>();
                for (int i = 0; i < parts.size(); i++)
                    done.add(report && i == parts.size() - 1 ? PendingIntent.getBroadcast(this, 70 + to.indexOf(n), new Intent("com.himalayan450.garage.SMS_SENT").setPackage(getPackageName()), WidgetRender.FL) : null);
                m.sendMultipartTextMessage(n, null, parts, done, null);
            } catch (RuntimeException e) {
                if (report) outcome = "No text could be sent. Call 112.";
            }
        }
    }

    // ---------- the group ----------
    private void join(String code, String name, String me) {
        if (group != null) group.leave();
        group = null;
        toldAt = 0;
        try { if (GroupCrypt.valid(code)) group = new GroupRide(code, name, me); } catch (GeneralSecurityException ignored) { }
    }

    private void tellGroup(double kmh) {
        GroupRide g = group;
        if (g == null || Double.isNaN(lastLat)) return;
        JSONObject o = new JSONObject();
        try {
            o.put("la", Math.round(lastLat * 1e5) / 1e5).put("lo", Math.round(lastLon * 1e5) / 1e5).put("v", Math.round(kmh)).put("h", track == null ? 0 : Math.round(track.heading));
            if (asking == 2 && !test) o.put("sos", true);
        } catch (JSONException ignored) { }
        Thread t = new Thread(() -> { if (g.tell(o)) toldAt = SystemClock.elapsedRealtime(); }, "group-tell");
        t.setDaemon(true);
        t.start();
        toldAt = SystemClock.elapsedRealtime() - 4000;
    }

    // ---------- what it says ----------
    private PendingIntent self(String action, int rc) { return PendingIntent.getForegroundService(this, rc, new Intent(this, RideService.class).setAction(action), WidgetRender.FL); }

    private Notification note() {
        Notification.Builder b = new Notification.Builder(this, CH_RIDE).setSmallIcon(R.drawable.ic_stat_reau).setColor(0xFFFF6B00).setOngoing(true).setOnlyAlertOnce(true)
                .setContentIntent(WidgetRender.openApp(this, "live", 60)).setCategory(Notification.CATEGORY_NAVIGATION);
        if (recording && track != null) {
            b.setContentTitle(String.format(Locale.ROOT, "Recording: %.1f km", track.metres / 1000)).setWhen(track.startMs).setUsesChronometer(true).setShowWhen(true)
                    .setContentText((watching ? "Crash alert is on. " : "") + (group != null ? "Sharing with your group." : track.any ? "" : "Waiting for GPS."))
                    .addAction(new Notification.Action.Builder(null, "End ride", self(END, 63)).build());
        } else if (group != null) b.setContentTitle("Sharing your place with your group").addAction(new Notification.Action.Builder(null, "Leave group", self(LEAVE, 64)).build());
        else b.setContentTitle("Hemi");
        return b.build();
    }

    /** All the live page shows, asked for once a second. */
    static String snapshot() {
        RideService s = live;
        JSONObject o = new JSONObject();
        try {
            o.put("on", false);
            if (s == null) return o.toString();
            synchronized (s) {
                if (s.recording && s.track != null) {
                    RideTrack t = s.track;
                    o.put("on", true).put("auto", s.auto).put("start", t.startMs).put("km", Math.round(t.metres / 10) / 100.0).put("mv", t.movingMs).put("top", Math.round(t.topKmh))
                            .put("kmh", System.currentTimeMillis() - t.lastMs > 12000 ? 0 : Math.round(t.kmh)).put("hd", Math.round(t.heading)).put("watch", s.watching);
                    if (!Double.isNaN(t.alt)) o.put("alt", Math.round(t.alt));
                    if (!Double.isNaN(t.highest)) o.put("high", Math.round(t.highest));
                }
                if (!Double.isNaN(s.lastLat)) o.put("la", s.lastLat).put("lo", s.lastLon).put("acc", Math.round(s.lastAcc)).put("fix", s.fixAt);
                if (s.watching) o.put("hz", s.rate()).put("phase", s.detector.phase());
                if (s.asking != 0) o.put("ask", s.asking);
                if (s.group != null) o.put("group", new JSONObject().put("code", s.group.code).put("up", s.group.up()).put("riders", s.group.riders()));
            }
        } catch (JSONException ignored) { }
        return o.toString();
    }

    int asking() { return asking; }

    boolean testing() { return test; }

    int secondsLeft() { return (int) Math.max(0, (askedUntil - SystemClock.elapsedRealtime() + 999) / 1000); }

    String outcome() { return outcome; }

    @Override
    public void onDestroy() {
        live = null;
        noise(false);
        try { lm.removeUpdates(this); } catch (RuntimeException ignored) { }
        sm.unregisterListener(this);
        if (sent != null) unregisterReceiver(sent);
        if (group != null) group.leave();
        if (wake != null && wake.isHeld()) wake.release();
        thread.quitSafely();
        super.onDestroy();
    }
}
