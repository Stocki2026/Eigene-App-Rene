package de.fokusfreund.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/**
 * Hält den Fokus-Timer als laufende Benachrichtigung am Leben.
 * Ab Android 16 als „Live Update“ mit Fortschritt: Statusleisten-Chip und
 * auf dem Nothing Phone (3a) Anzeige auf den Glyph-Leuchten (Glyph Progress).
 */
public class TimerService extends Service {
    static final int NOTIF_ID = 1001;
    private final Handler h = new Handler(Looper.getMainLooper());
    private long end;
    private int dur;
    private String title = "Fokuszeit";
    private boolean warned5, warned1;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long left = end - System.currentTimeMillis();
            if (left <= 0) { stopSelf(); return; }
            if (MainActivity.warn) {
                if (!warned5 && dur >= 600 && left <= 300_000) { warned5 = true; Native.vibrate(TimerService.this, new long[]{0, 120, 80, 120}); }
                if (!warned1 && left <= 60_000) { warned1 = true; Native.vibrate(TimerService.this, new long[]{0, 120}); }
            }
            try { getSystemService(NotificationManager.class).notify(NOTIF_ID, build(left)); } catch (SecurityException ignored) { }
            h.postDelayed(this, 3000);
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) { stopSelf(); return START_NOT_STICKY; }
        end = intent.getLongExtra("end", 0);
        dur = Math.max(1, intent.getIntExtra("dur", 60));
        String t = intent.getStringExtra("title");
        if (t != null && !t.isEmpty()) title = t;
        long left = end - System.currentTimeMillis();
        warned5 = left <= 300_000;
        warned1 = left <= 60_000;
        Notif.ensure(this);
        Notification n = build(Math.max(0, left));
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(NOTIF_ID, n);
        h.removeCallbacks(tick);
        h.post(tick);
        return START_NOT_STICKY;
    }

    private Notification build(long left) {
        int pct = (int) Math.max(0, Math.min(100, Math.round(left * 100.0 / (dur * 1000.0))));
        long mins = (left + 59_999) / 60_000;
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = new Notification.Builder(this, Notif.CH_TIMER)
                .setSmallIcon(R.drawable.ic_stat)
                .setColor(0xFFFF5A36)
                .setContentTitle(title)
                .setContentText((title.startsWith("Pause") ? "Pause läuft" : "Fokuszeit läuft") + " · noch " + mins + " min")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setWhen(end)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setContentIntent(open);
        if (Build.VERSION.SDK_INT >= 36) {
            Notification.ProgressStyle ps = new Notification.ProgressStyle()
                    .setStyledByProgress(false)
                    .addProgressSegment(new Notification.ProgressStyle.Segment(100).setColor(title.startsWith("Pause") ? 0xFF6D5CE8 : 0xFFFF5A36))
                    .setProgress(pct);
            b.setStyle(ps);
            b.setShortCriticalText(mins <= 1 ? "<1 min" : mins + " min");
            Bundle e = new Bundle();
            e.putBoolean("android.requestPromotedOngoing", true);
            b.addExtras(e);
        } else {
            b.setProgress(100, pct, false);
        }
        return b.build();
    }

    @Override
    public void onDestroy() {
        h.removeCallbacks(tick);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
