package de.fokusfreund.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

/** Benachrichtigungs-Kanäle. */
final class Notif {
    static final String CH_TIMER = "timer";
    static final String CH_ALERT = "alert";

    private Notif() {}

    static void ensure(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel t = new NotificationChannel(CH_TIMER, "Laufender Fokus-Timer", NotificationManager.IMPORTANCE_DEFAULT);
        t.setDescription("Zeigt die Restzeit, auf dem Nothing Phone auch auf den Glyph-Leuchten.");
        t.setSound(null, null);
        t.enableVibration(false);
        t.setShowBadge(false);
        nm.createNotificationChannel(t);

        NotificationChannel a = new NotificationChannel(CH_ALERT, "Timer-Ende & Erinnerungen", NotificationManager.IMPORTANCE_HIGH);
        a.setDescription("Klingelt, wenn die Fokuszeit um ist, und für Erinnerungen.");
        a.enableVibration(true);
        a.setVibrationPattern(new long[]{0, 300, 150, 300, 150, 300});
        nm.createNotificationChannel(a);
    }
}
