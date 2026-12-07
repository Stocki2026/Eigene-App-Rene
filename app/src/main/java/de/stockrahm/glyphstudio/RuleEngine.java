package de.stockrahm.glyphstudio;

import android.content.Context;
import android.media.AudioManager;
import android.os.PowerManager;

import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Prueft Regeln und loest die passenden Leuchtmuster aus. */
public final class RuleEngine {

    private static final Map<String, Long> lastFired = new HashMap<>();
    private static int lastLevel = -1;
    private static int lastPlugged = -1;

    private RuleEngine() {
    }

    // ---------- Bedingungen ----------

    public static boolean inQuietHours(Context c) {
        if (!Store.bool(c, Store.S_QUIET, false)) return false;
        int from = Store.integer(c, Store.S_QUIET_FROM, 22 * 60);
        int to = Store.integer(c, Store.S_QUIET_TO, 6 * 60);
        Calendar cal = Calendar.getInstance();
        int now = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        if (from == to) return false;
        if (from < to) return now >= from && now < to;
        return now >= from || now < to; // ueber Mitternacht
    }

    private static String blockReason(Context c, Rule r, boolean manual) {
        if (!r.enabled && !manual) return "Regel aus";
        if (!Store.bool(c, Store.S_MASTER, true) && !manual) return "Alle Regeln pausiert";
        if (manual) return null;
        if (!r.ignoreQuiet && inQuietHours(c)) return "Nachtruhe";
        if (r.onlyScreenOff) {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            if (pm != null && pm.isInteractive()) return "Display an";
        }
        if (r.onlySilent) {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am != null && am.getRingerMode() == AudioManager.RINGER_MODE_NORMAL) return "nicht lautlos";
        }
        synchronized (lastFired) {
            Long last = lastFired.get(r.id);
            if (last != null && r.cooldownSec > 0
                    && System.currentTimeMillis() - last < r.cooldownSec * 1000L) return "Pause zwischen Auslösungen";
        }
        return null;
    }

    /** Loest eine Regel aus. manual = Test-Knopf (ignoriert alle Bedingungen). */
    public static boolean fire(Context c, Rule r, String reason, boolean manual) {
        String block = blockReason(c, r, manual);
        if (block != null) {
            if (!manual && r.enabled) Store.log(c, "⏸ " + r.name + " (" + block + ")");
            return false;
        }
        synchronized (lastFired) {
            lastFired.put(r.id, System.currentTimeMillis());
        }
        GlyphController.get(c).play(r);
        Store.log(c, "✦ " + r.name + (reason == null || reason.isEmpty() ? "" : " – " + reason));
        return true;
    }

    // ---------- Benachrichtigungen ----------

    public static void onNotification(Context c, String pkg, String appLabel, String title, String text) {
        String hay = ((title == null ? "" : title) + " " + (text == null ? "" : text)).toLowerCase(Locale.GERMANY);
        for (Rule r : Store.rules(c)) {
            if (!r.enabled || !Rule.T_NOTIFICATION.equals(r.trigger)) continue;
            if (!r.pkg.isEmpty() && !r.pkg.equals(pkg)) continue;
            if (!matchesAny(hay, r.keywords, true)) continue;
            if (matchesAny(hay, r.excludeWords, false)) continue;
            // erste passende Regel gewinnt (Reihenfolge = Prioritaet)
            fire(c, r, appLabel + (title == null || title.isEmpty() ? "" : ": " + title), false);
            return;
        }
    }

    /** Leere Liste: emptyResult. Sonst: true, wenn eines der Woerter vorkommt. */
    static boolean matchesAny(String hay, String words, boolean emptyResult) {
        if (words == null || words.trim().isEmpty()) return emptyResult;
        for (String w : words.split(",")) {
            String k = w.trim().toLowerCase(Locale.GERMANY);
            if (!k.isEmpty() && hay.contains(k)) return true;
        }
        return false;
    }

    // ---------- Akku ----------

    public static synchronized void onBattery(Context c, int level, boolean plugged) {
        int p = plugged ? 1 : 0;
        boolean first = lastPlugged < 0;
        List<Rule> rules = Store.rules(c);
        if (!first) {
            if (p != lastPlugged) fireFirst(c, rules, plugged ? Rule.T_CHARGER_ON : Rule.T_CHARGER_OFF, level + " %");
            if (plugged && level >= 100 && lastLevel < 100) fireFirst(c, rules, Rule.T_BATTERY_FULL, "100 %");
            if (!plugged && lastLevel >= 0) {
                for (Rule r : rules) {
                    if (!r.enabled || !Rule.T_BATTERY_LOW.equals(r.trigger)) continue;
                    if (level <= r.batteryLevel && lastLevel > r.batteryLevel) {
                        fire(c, r, level + " %", false);
                        break;
                    }
                }
            }
        }
        lastLevel = level;
        lastPlugged = p;
    }

    private static void fireFirst(Context c, List<Rule> rules, String trigger, String reason) {
        for (Rule r : rules) {
            if (r.enabled && trigger.equals(r.trigger)) {
                fire(c, r, reason, false);
                return;
            }
        }
    }

    // ---------- Timer & extern ----------

    public static void onTimerEnd(Context c) {
        for (Rule r : Store.rules(c)) {
            if (r.enabled && Rule.T_TIMER_END.equals(r.trigger)) {
                fire(c, r, "Timer", false);
                return;
            }
        }
        GlyphController.get(c).play(Effects.build(Effects.DOUBLE, Rule.ZONE_ALL, 5, 700, 100));
        Store.log(c, "✦ Timer abgelaufen");
    }

    /** Externer Befehl: Regel per Name ausloesen (Gross-/Kleinschreibung egal). */
    public static boolean onExternal(Context c, String name, boolean force) {
        if (name == null) return false;
        for (Rule r : Store.rules(c)) {
            if (r.name.trim().equalsIgnoreCase(name.trim())) {
                return fire(c, r, "externer Befehl", force);
            }
        }
        Store.log(c, "? Unbekannte Regel: " + name);
        return false;
    }
}
