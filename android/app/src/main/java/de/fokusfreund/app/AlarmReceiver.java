package de.fokusfreund.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Wird vom Wecker ausgelöst: Timer-Ende oder Erinnerung. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        String id = i.getStringExtra("id");
        if (id == null) return;
        String title = i.getStringExtra("title");
        String text = i.getStringExtra("text");
        boolean daily = i.getBooleanExtra("daily", false);

        Notif.ensure(c);
        PendingIntent open = PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, Notif.CH_ALERT)
                .setSmallIcon(R.drawable.ic_stat)
                .setColor(0xFFFF5A36)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setCategory("timer-end".equals(id) ? Notification.CATEGORY_ALARM : Notification.CATEGORY_REMINDER)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build();
        try {
            c.getSystemService(NotificationManager.class).notify(id.hashCode(), n);
        } catch (SecurityException ignored) { /* Benachrichtigungen nicht erlaubt */ }

        if ("timer-end".equals(id)) {
            c.stopService(new Intent(c, TimerService.class));
            Native.vibrate(c, new long[]{0, 400, 200, 400, 200, 400});
        }
        if (daily) {
            Alarms.schedule(c, id, System.currentTimeMillis() + Alarms.DAY - 30_000, title, text, true);
        } else {
            Alarms.forget(c, id);
        }
    }
}
