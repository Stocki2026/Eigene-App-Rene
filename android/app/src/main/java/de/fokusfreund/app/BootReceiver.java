package de.fokusfreund.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Stellt nach Neustart oder App-Update alle Wecker wieder her. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Alarms.restoreAll(c);
    }
}
