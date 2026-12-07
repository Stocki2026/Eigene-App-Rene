package de.stockrahm.glyphstudio;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

/** Eine Regel: Ausloeser -> Leuchtmuster. */
public class Rule {

    // Ausloeser
    public static final String T_NOTIFICATION = "NOTIFICATION";
    public static final String T_BATTERY_LOW = "BATTERY_LOW";
    public static final String T_CHARGER_ON = "CHARGER_ON";
    public static final String T_CHARGER_OFF = "CHARGER_OFF";
    public static final String T_BATTERY_FULL = "BATTERY_FULL";
    public static final String T_TIMER_END = "TIMER_END";
    public static final String T_EXTERNAL = "EXTERNAL";

    public static final String[] TRIGGERS = {
            T_NOTIFICATION, T_BATTERY_LOW, T_CHARGER_ON, T_CHARGER_OFF,
            T_BATTERY_FULL, T_TIMER_END, T_EXTERNAL
    };
    public static final String[] TRIGGER_LABELS = {
            "Benachrichtigung", "Akku niedrig", "Ladegerät angesteckt", "Ladegerät abgezogen",
            "Akku voll (100 %)", "Timer abgelaufen", "Nur externer Befehl"
    };

    // Zonen (Bitmaske)
    public static final int ZONE_A = 1;
    public static final int ZONE_B = 2;
    public static final int ZONE_C = 4;
    public static final int ZONE_ALL = 7;

    public String id = UUID.randomUUID().toString();
    public String name = "Neue Regel";
    public boolean enabled = true;
    public String trigger = T_NOTIFICATION;

    // Benachrichtigung
    public String pkg = "";        // leer = alle Apps
    public String appLabel = "";
    public String keywords = "";   // kommagetrennt, leer = jede Nachricht
    public String excludeWords = ""; // kommagetrennt, Treffer = ignorieren

    // Akku
    public int batteryLevel = 15;

    // Muster
    public int zones = ZONE_ALL;
    public String effect = Effects.BLINK;
    public int repeats = 3;
    public int speed = 600;        // ms (Dauer eines Durchlaufs)
    public int brightness = 100;   // Prozent

    // Bedingungen
    public boolean ignoreQuiet = false;
    public boolean onlyScreenOff = false;
    public boolean onlySilent = false;
    public int cooldownSec = 5;

    public static String triggerLabel(String t) {
        for (int i = 0; i < TRIGGERS.length; i++) if (TRIGGERS[i].equals(t)) return TRIGGER_LABELS[i];
        return t;
    }

    public static int triggerIndex(String t) {
        for (int i = 0; i < TRIGGERS.length; i++) if (TRIGGERS[i].equals(t)) return i;
        return 0;
    }

    public String zonesLabel() {
        if (zones == ZONE_ALL) return "alle Zonen";
        StringBuilder sb = new StringBuilder();
        if ((zones & ZONE_A) != 0) sb.append("A");
        if ((zones & ZONE_B) != 0) sb.append(sb.length() > 0 ? "+B" : "B");
        if ((zones & ZONE_C) != 0) sb.append(sb.length() > 0 ? "+C" : "C");
        return sb.length() == 0 ? "keine Zone" : "Zone " + sb;
    }

    public String summary() {
        StringBuilder sb = new StringBuilder();
        if (T_NOTIFICATION.equals(trigger)) {
            sb.append(pkg.isEmpty() ? "Alle Apps" : (appLabel.isEmpty() ? pkg : appLabel));
            if (!keywords.trim().isEmpty()) sb.append(" · „").append(keywords.trim()).append("“");
        } else if (T_BATTERY_LOW.equals(trigger)) {
            sb.append("Akku ≤ ").append(batteryLevel).append(" %");
        } else {
            sb.append(triggerLabel(trigger));
        }
        sb.append(" → ").append(Effects.label(effect)).append(", ").append(zonesLabel());
        return sb.toString();
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            o.put("enabled", enabled);
            o.put("trigger", trigger);
            o.put("pkg", pkg);
            o.put("appLabel", appLabel);
            o.put("keywords", keywords);
            o.put("excludeWords", excludeWords);
            o.put("batteryLevel", batteryLevel);
            o.put("zones", zones);
            o.put("effect", effect);
            o.put("repeats", repeats);
            o.put("speed", speed);
            o.put("brightness", brightness);
            o.put("ignoreQuiet", ignoreQuiet);
            o.put("onlyScreenOff", onlyScreenOff);
            o.put("onlySilent", onlySilent);
            o.put("cooldownSec", cooldownSec);
        } catch (JSONException ignored) {
        }
        return o;
    }

    public static Rule fromJson(JSONObject o) {
        Rule r = new Rule();
        r.id = o.optString("id", r.id);
        r.name = o.optString("name", r.name);
        r.enabled = o.optBoolean("enabled", true);
        r.trigger = o.optString("trigger", T_NOTIFICATION);
        r.pkg = o.optString("pkg", "");
        r.appLabel = o.optString("appLabel", "");
        r.keywords = o.optString("keywords", "");
        r.excludeWords = o.optString("excludeWords", "");
        r.batteryLevel = o.optInt("batteryLevel", 15);
        r.zones = o.optInt("zones", ZONE_ALL);
        r.effect = o.optString("effect", Effects.BLINK);
        r.repeats = o.optInt("repeats", 3);
        r.speed = o.optInt("speed", 600);
        r.brightness = o.optInt("brightness", 100);
        r.ignoreQuiet = o.optBoolean("ignoreQuiet", false);
        r.onlyScreenOff = o.optBoolean("onlyScreenOff", false);
        r.onlySilent = o.optBoolean("onlySilent", false);
        r.cooldownSec = o.optInt("cooldownSec", 5);
        return r;
    }

    public Rule copy() {
        Rule r = fromJson(toJson());
        r.id = UUID.randomUUID().toString();
        r.name = name + " (Kopie)";
        return r;
    }
}
