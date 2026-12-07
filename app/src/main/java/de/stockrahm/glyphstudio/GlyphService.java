package de.stockrahm.glyphstudio;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

/**
 * Hintergrunddienst: haelt die Glyph-Verbindung, ueberwacht den Akku
 * und fuehrt den Timer aus.
 */
public class GlyphService extends Service {

    public static final String ACTION_TIMER_START = "de.stockrahm.glyphstudio.TIMER_START";
    public static final String ACTION_TIMER_STOP = "de.stockrahm.glyphstudio.TIMER_STOP";
    public static final String ACTION_STOP_GLYPH = "de.stockrahm.glyphstudio.STOP_GLYPH";
    public static final String ACTION_REFRESH = "de.stockrahm.glyphstudio.REFRESH";
    public static final String ACTION_PLAY_RULE = "de.stockrahm.glyphstudio.PLAY_RULE";
    public static final String EXTRA_MINUTES = "minutes";
    public static final String EXTRA_SECONDS = "seconds";
    public static final String EXTRA_RULE = "rule";
    public static final String EXTRA_FORCE = "force";

    private static final String CHANNEL = "glyphstudio_service";
    private static final int NOTIF_ID = 42;

    private static volatile boolean running = false;
    private static volatile int batteryLevel = -1;
    private static volatile boolean pluggedIn = false;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::onTick;

    public static boolean isRunning() {
        return running;
    }

    public static int batteryLevel() {
        return batteryLevel;
    }

    public static void start(Context c) {
        send(c, new Intent(c, GlyphService.class).setAction(ACTION_REFRESH));
    }

    public static void send(Context c, Intent i) {
        try {
            c.startForegroundService(i);
        } catch (Exception e) {
            Log.w("GlyphStudio", "Dienst konnte nicht starten", e);
        }
    }

    public static void stop(Context c) {
        c.stopService(new Intent(c, GlyphService.class));
    }

    private final BroadcastReceiver battery = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
            if (level < 0 || scale <= 0) return;
            int pct = Math.round(level * 100f / scale);
            batteryLevel = pct;
            pluggedIn = plugged != 0;
            RuleEngine.onBattery(GlyphService.this, pct, pluggedIn);
            updateAmbient();
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        createChannel();
        startAsForeground(buildNotification());
        GlyphController.get(this).connect();
        registerReceiver(battery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        handler.post(tick);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startAsForeground(buildNotification());
        String a = intent == null ? null : intent.getAction();
        if (ACTION_TIMER_START.equals(a)) {
            long secs = intent.getIntExtra(EXTRA_SECONDS, 0) + intent.getIntExtra(EXTRA_MINUTES, 0) * 60L;
            if (secs > 0) {
                Store.setLong(this, Store.S_TIMER_END, System.currentTimeMillis() + secs * 1000);
                Store.setLong(this, Store.S_TIMER_TOTAL, secs * 1000);
                Store.log(this, "⏱ Timer gestartet: " + formatDuration(secs * 1000));
            }
        } else if (ACTION_TIMER_STOP.equals(a)) {
            if (Store.lng(this, Store.S_TIMER_END, 0) > 0) Store.log(this, "⏱ Timer gestoppt");
            Store.setLong(this, Store.S_TIMER_END, 0);
        } else if (ACTION_STOP_GLYPH.equals(a)) {
            GlyphController.get(this).stop();
        } else if (ACTION_PLAY_RULE.equals(a)) {
            RuleEngine.onExternal(this, intent.getStringExtra(EXTRA_RULE), intent.getBooleanExtra(EXTRA_FORCE, false));
        }
        handler.removeCallbacks(tick);
        handler.post(tick);
        return START_STICKY;
    }

    private void onTick() {
        long end = Store.lng(this, Store.S_TIMER_END, 0);
        if (end > 0 && System.currentTimeMillis() >= end) {
            Store.setLong(this, Store.S_TIMER_END, 0);
            updateAmbient();
            RuleEngine.onTimerEnd(this);
        } else {
            updateAmbient();
        }
        updateNotification();
        handler.postDelayed(tick, Store.lng(this, Store.S_TIMER_END, 0) > 0 ? 1000 : 30000);
    }

    private void updateAmbient() {
        GlyphController gc = GlyphController.get(this);
        long end = Store.lng(this, Store.S_TIMER_END, 0);
        long total = Store.lng(this, Store.S_TIMER_TOTAL, 0);
        if (end > 0 && total > 0) {
            long left = Math.max(0, end - System.currentTimeMillis());
            int pct = (int) Math.ceil(left * 100.0 / total);
            gc.setAmbient(pct, 60);
        } else if (pluggedIn && Store.bool(this, Store.S_CHARGE_BAR, true) && batteryLevel >= 0) {
            gc.setAmbient(batteryLevel, Store.integer(this, Store.S_CHARGE_BRIGHT, 25));
        } else {
            gc.setAmbient(-1, 0);
        }
    }

    private void createChannel() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Glyph Studio Dienst", NotificationManager.IMPORTANCE_MIN);
        ch.setDescription("Hält die Glyph-Steuerung im Hintergrund aktiv");
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    private Notification buildNotification() {
        PendingIntent open = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle("Glyph Studio aktiv")
                .setContentIntent(open)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false);
        long end = Store.lng(this, Store.S_TIMER_END, 0);
        if (end > 0) {
            long left = Math.max(0, end - System.currentTimeMillis());
            b.setContentText("Timer: noch " + formatDuration(left));
            PendingIntent stop = PendingIntent.getService(this, 1,
                    new Intent(this, GlyphService.class).setAction(ACTION_TIMER_STOP), PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder(null, "Timer stoppen", stop).build());
        } else {
            int n = 0;
            for (Rule r : Store.rules(this)) if (r.enabled) n++;
            b.setContentText(Store.bool(this, Store.S_MASTER, true) ? n + " Regeln aktiv" : "Pausiert");
        }
        return b.build();
    }

    private void startAsForeground(Notification n) {
        try {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } catch (Exception e) {
            Log.w("GlyphStudio", "startForeground fehlgeschlagen", e);
        }
    }

    private void updateNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        try {
            nm.notify(NOTIF_ID, buildNotification());
        } catch (SecurityException ignored) {
        }
    }

    public static String formatDuration(long ms) {
        long s = (ms + 999) / 1000;
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        if (h > 0) return String.format(java.util.Locale.GERMANY, "%d:%02d:%02d", h, m, sec);
        return String.format(java.util.Locale.GERMANY, "%d:%02d", m, sec);
    }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(tick);
        try {
            unregisterReceiver(battery);
        } catch (Exception ignored) {
        }
        GlyphController.get(this).setAmbient(-1, 0);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
