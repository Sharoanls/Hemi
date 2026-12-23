package com.himalayan450.garage;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The projection's process says the bike told something new (its range, the low-fuel light, a ride that ended): the widgets are drawn again. */
public class DashSync extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        WidgetData.updateAll(c);
    }
}
