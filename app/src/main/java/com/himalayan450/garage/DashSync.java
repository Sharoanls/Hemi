package com.himalayan450.garage;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The projection's process says the bike told something new (its range, the low-fuel light, a ride that ended): the widgets are drawn again. */
public class DashSync extends BroadcastReceiver {
    private static android.os.Bundle autoEnd() {
        android.os.Bundle b = new android.os.Bundle();
        b.putBoolean("auto", true);
        return b;
    }

    @Override
    public void onReceive(Context c, Intent i) {
        // The projection was turned off: a ride it had started is over.
        if (i.getBooleanExtra("off", false) && RideService.live != null) RideService.go(c, RideService.END, autoEnd());
        WidgetData.updateAll(c);
    }
}
