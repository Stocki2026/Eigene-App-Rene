package de.stockrahm.glyphstudio;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Startet den Hintergrunddienst nach Neustart oder Update. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Store.bool(context, Store.S_SERVICE, true)) GlyphService.start(context);
    }
}
