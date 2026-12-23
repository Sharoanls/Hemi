package com.himalayan450.garage;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import org.json.JSONObject;

/** Taps on widget buttons that don't need a screen: start the ride timer, tick a skill, next photo. */
public class WidgetActions extends BroadcastReceiver {
    static final String RIDE = "com.himalayan450.garage.RIDE";
    static final String SKILL = "com.himalayan450.garage.SKILL";
    static final String PHOTO = "com.himalayan450.garage.PHOTO";

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        try {
            if (RIDE.equals(a)) {
                if (WidgetData.rideStart(c) == 0) {
                    WidgetData.setRideStart(c, System.currentTimeMillis());
                    boolean gps = RideService.go(c, RideService.START, null);
                    Toast.makeText(c, gps ? "Recording your ride. Tap the timer when you're back." : "Ride timer started. Tap the timer when you're back.", Toast.LENGTH_LONG).show();
                }
            } else if (SKILL.equals(a)) {
                JSONObject sk = WidgetData.skillOfDay(c, WidgetData.sum(c));
                if (sk != null) {
                    String id = sk.optString("id");
                    WidgetData.markSkill(c, id);
                    JSONObject p = new JSONObject();
                    p.put("t", "skill");
                    p.put("id", id);
                    p.put("ts", System.currentTimeMillis());
                    WidgetData.addPending(c, p);
                    Toast.makeText(c, "Practice logged: " + sk.optString("n"), Toast.LENGTH_SHORT).show();
                }
            } else if (PHOTO.equals(a)) {
                WidgetData.bumpPhoto(c);
            }
        } catch (Exception ignored) { }
        WidgetData.updateAll(c);
    }
}
