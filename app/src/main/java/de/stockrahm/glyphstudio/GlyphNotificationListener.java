package de.stockrahm.glyphstudio;

import android.app.Notification;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Liest eingehende Benachrichtigungen und gibt sie an die Regeln weiter. */
public class GlyphNotificationListener extends NotificationListenerService {

    private static volatile boolean running = false;

    public static boolean isRunning() {
        return running;
    }

    @Override
    public void onListenerConnected() {
        running = true;
        GlyphController.get(this).connect();
        if (Store.bool(this, Store.S_SERVICE, true)) GlyphService.start(this);
    }

    @Override
    public void onListenerDisconnected() {
        running = false;
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;
        String pkg = sbn.getPackageName();
        if (getPackageName().equals(pkg)) return;
        Notification n = sbn.getNotification();
        if (n == null) return;
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        boolean ongoing = (n.flags & Notification.FLAG_ONGOING_EVENT) != 0
                || (n.flags & Notification.FLAG_FOREGROUND_SERVICE) != 0;
        if (ongoing && Store.bool(this, Store.S_SKIP_ONGOING, true)) return;

        Bundle e = n.extras;
        String title = e == null ? "" : str(e.getCharSequence(Notification.EXTRA_TITLE));
        String text = e == null ? "" : str(e.getCharSequence(Notification.EXTRA_TEXT));
        String big = e == null ? "" : str(e.getCharSequence(Notification.EXTRA_BIG_TEXT));
        if (big.length() > text.length()) text = big;
        if (n.tickerText != null && title.isEmpty() && text.isEmpty()) text = n.tickerText.toString();

        RuleEngine.onNotification(this, pkg, appLabel(pkg), title, text);
    }

    private String appLabel(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            return pm.getApplicationLabel(ai).toString();
        } catch (Exception ex) {
            return pkg;
        }
    }

    private static String str(CharSequence cs) {
        return cs == null ? "" : cs.toString();
    }
}
