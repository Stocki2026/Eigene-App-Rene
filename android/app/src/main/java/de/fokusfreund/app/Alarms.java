package de.fokusfreund.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Map;

/** Exakte Wecker für Timer-Ende und Erinnerungen; übersteht Neustarts. */
final class Alarms {
    static final long DAY = 24L * 60 * 60 * 1000;
    private static final String SEP = "\u0001";

    private Alarms() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("alarms", Context.MODE_PRIVATE);
    }

    private static PendingIntent pi(Context c, String id, String title, String text, boolean daily) {
        Intent i = new Intent(c, AlarmReceiver.class)
                .setAction("de.fokusfreund.ALARM." + id)
                .putExtra("id", id).putExtra("title", title).putExtra("text", text).putExtra("daily", daily);
        return PendingIntent.getBroadcast(c, id.hashCode(), i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c, String id, long at, String title, String text, boolean daily) {
        long now = System.currentTimeMillis();
        if (daily) { while (at <= now) at += DAY; }
        else if (at <= now) { cancel(c, id); return; }
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent p = pi(c, id, title, text, daily);
        boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p);
        prefs(c).edit().putString(id, at + SEP + daily + SEP + title + SEP + text).apply();
    }

    static void cancel(Context c, String id) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        am.cancel(pi(c, id, "", "", false));
        prefs(c).edit().remove(id).apply();
    }

    static void forget(Context c, String id) {
        prefs(c).edit().remove(id).apply();
    }

    static void restoreAll(Context c) {
        for (Map.Entry<String, ?> e : prefs(c).getAll().entrySet()) {
            String[] p = String.valueOf(e.getValue()).split(SEP, 4);
            if (p.length < 4) continue;
            try {
                schedule(c, e.getKey(), Long.parseLong(p[0]), p[2], p[3], Boolean.parseBoolean(p[1]));
            } catch (NumberFormatException ignored) { }
        }
    }
}
