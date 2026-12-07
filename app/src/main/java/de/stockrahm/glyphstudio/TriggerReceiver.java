package de.stockrahm.glyphstudio;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Externer Ausloeser, z. B. aus Home Assistant, Tasker oder MacroDroid.
 * Action: de.stockrahm.glyphstudio.TRIGGER
 * Extras: rule = Name der Regel
 *         timer = Minuten (startet den Timer)
 *         stop  = true (stoppt das laufende Muster)
 */
public class TriggerReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String rule = intent.getStringExtra("rule");
        String timer = intent.getStringExtra("timer");
        boolean stop = "true".equalsIgnoreCase(intent.getStringExtra("stop"))
                || intent.getBooleanExtra("stop", false);
        boolean force = "true".equalsIgnoreCase(intent.getStringExtra("force"));

        if (stop) {
            GlyphService.send(context, new Intent(context, GlyphService.class).setAction(GlyphService.ACTION_STOP_GLYPH));
        }
        if (timer != null) {
            try {
                int min = Integer.parseInt(timer.trim());
                GlyphService.send(context, new Intent(context, GlyphService.class)
                        .setAction(GlyphService.ACTION_TIMER_START).putExtra(GlyphService.EXTRA_MINUTES, min));
            } catch (NumberFormatException ignored) {
            }
        }
        if (rule != null) {
            // Ueber den Dienst ausfuehren, damit die App im Vordergrund-Status ist
            GlyphService.send(context, new Intent(context, GlyphService.class)
                    .setAction(GlyphService.ACTION_PLAY_RULE)
                    .putExtra(GlyphService.EXTRA_RULE, rule)
                    .putExtra(GlyphService.EXTRA_FORCE, force));
        }
    }
}
