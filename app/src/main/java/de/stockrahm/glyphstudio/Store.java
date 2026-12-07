package de.stockrahm.glyphstudio;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Speichert Regeln, Einstellungen und Verlauf. */
public final class Store {

    private static final String PREFS = "glyphstudio";
    private static final String K_RULES = "rules";
    private static final String K_LOG = "log";

    public static final String S_MASTER = "master";
    public static final String S_SERVICE = "service";
    public static final String S_CHARGE_BAR = "chargeBar";
    public static final String S_CHARGE_BRIGHT = "chargeBright";
    public static final String S_QUIET = "quiet";
    public static final String S_QUIET_FROM = "quietFrom"; // Minuten ab 0 Uhr
    public static final String S_QUIET_TO = "quietTo";
    public static final String S_TIMER_END = "timerEnd";   // ms Zeitpunkt
    public static final String S_TIMER_TOTAL = "timerTotal";
    public static final String S_SKIP_ONGOING = "skipOngoing";

    private Store() {
    }

    public static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean bool(Context c, String key, boolean def) {
        return prefs(c).getBoolean(key, def);
    }

    public static void setBool(Context c, String key, boolean v) {
        prefs(c).edit().putBoolean(key, v).apply();
    }

    public static int integer(Context c, String key, int def) {
        return prefs(c).getInt(key, def);
    }

    public static void setInt(Context c, String key, int v) {
        prefs(c).edit().putInt(key, v).apply();
    }

    public static long lng(Context c, String key, long def) {
        return prefs(c).getLong(key, def);
    }

    public static void setLong(Context c, String key, long v) {
        prefs(c).edit().putLong(key, v).apply();
    }

    // ---------- Regeln ----------

    public static synchronized List<Rule> rules(Context c) {
        String s = prefs(c).getString(K_RULES, null);
        if (s == null) {
            List<Rule> d = defaults();
            saveRules(c, d);
            return d;
        }
        return parseRules(s);
    }

    public static List<Rule> parseRules(String s) {
        List<Rule> l = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(s);
            for (int i = 0; i < a.length(); i++) l.add(Rule.fromJson(a.getJSONObject(i)));
        } catch (JSONException ignored) {
        }
        return l;
    }

    public static String rulesJson(List<Rule> rules) {
        JSONArray a = new JSONArray();
        for (Rule r : rules) a.put(r.toJson());
        try {
            return a.toString(2);
        } catch (JSONException e) {
            return a.toString();
        }
    }

    public static synchronized void saveRules(Context c, List<Rule> rules) {
        JSONArray a = new JSONArray();
        for (Rule r : rules) a.put(r.toJson());
        prefs(c).edit().putString(K_RULES, a.toString()).apply();
    }

    public static Rule rule(Context c, String id) {
        for (Rule r : rules(c)) if (r.id.equals(id)) return r;
        return null;
    }

    public static synchronized void upsert(Context c, Rule rule) {
        List<Rule> l = rules(c);
        boolean found = false;
        for (int i = 0; i < l.size(); i++)
            if (l.get(i).id.equals(rule.id)) {
                l.set(i, rule);
                found = true;
            }
        if (!found) l.add(rule);
        saveRules(c, l);
    }

    public static synchronized void delete(Context c, String id) {
        List<Rule> l = rules(c);
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).id.equals(id)) l.remove(i);
        saveRules(c, l);
    }

    public static synchronized void move(Context c, String id, int dir) {
        List<Rule> l = rules(c);
        for (int i = 0; i < l.size(); i++)
            if (l.get(i).id.equals(id)) {
                int j = i + dir;
                if (j < 0 || j >= l.size()) return;
                Rule t = l.get(j);
                l.set(j, l.get(i));
                l.set(i, t);
                saveRules(c, l);
                return;
            }
    }

    /** Vorlagen fuer den ersten Start. */
    public static List<Rule> defaults() {
        List<Rule> l = new ArrayList<>();

        Rule ha = new Rule();
        ha.name = "Home Assistant";
        ha.pkg = "io.homeassistant.companion.android";
        ha.appLabel = "Home Assistant";
        ha.effect = Effects.COMET;
        ha.repeats = 3;
        ha.speed = 900;
        l.add(ha);

        Rule alarm = new Rule();
        alarm.name = "Feuerwehr-Alarm";
        alarm.enabled = false;
        alarm.pkg = "";
        alarm.keywords = "Alarm, Einsatz";
        alarm.effect = Effects.ALARM;
        alarm.repeats = 15;
        alarm.speed = 500;
        alarm.ignoreQuiet = true;
        alarm.cooldownSec = 0;
        l.add(alarm);

        Rule wa = new Rule();
        wa.name = "WhatsApp";
        wa.pkg = "com.whatsapp";
        wa.appLabel = "WhatsApp";
        wa.effect = Effects.BREATHE;
        wa.zones = Rule.ZONE_A;
        wa.repeats = 2;
        wa.speed = 1600;
        wa.brightness = 70;
        l.add(wa);

        Rule low = new Rule();
        low.name = "Akku niedrig";
        low.trigger = Rule.T_BATTERY_LOW;
        low.batteryLevel = 15;
        low.effect = Effects.HEARTBEAT;
        low.zones = Rule.ZONE_C;
        low.repeats = 3;
        low.speed = 900;
        l.add(low);

        Rule on = new Rule();
        on.name = "Laden gestartet";
        on.trigger = Rule.T_CHARGER_ON;
        on.effect = Effects.FILL;
        on.zones = Rule.ZONE_C;
        on.repeats = 1;
        on.speed = 800;
        l.add(on);

        Rule full = new Rule();
        full.name = "Akku voll";
        full.trigger = Rule.T_BATTERY_FULL;
        full.effect = Effects.WAVE;
        full.repeats = 3;
        full.speed = 900;
        l.add(full);

        Rule timer = new Rule();
        timer.name = "Timer fertig";
        timer.trigger = Rule.T_TIMER_END;
        timer.effect = Effects.DOUBLE;
        timer.repeats = 6;
        timer.speed = 700;
        timer.ignoreQuiet = true;
        l.add(timer);

        Rule bell = new Rule();
        bell.name = "Türklingel";
        bell.trigger = Rule.T_EXTERNAL;
        bell.effect = Effects.CHASE;
        bell.repeats = 4;
        bell.speed = 700;
        l.add(bell);

        return l;
    }

    // ---------- Verlauf ----------

    public static synchronized void log(Context c, String text) {
        try {
            JSONArray a = new JSONArray(prefs(c).getString(K_LOG, "[]"));
            JSONObject o = new JSONObject();
            o.put("t", System.currentTimeMillis());
            o.put("m", text);
            JSONArray n = new JSONArray();
            n.put(o);
            for (int i = 0; i < Math.min(a.length(), 49); i++) n.put(a.get(i));
            prefs(c).edit().putString(K_LOG, n.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    public static List<String> logLines(Context c, int max) {
        List<String> l = new ArrayList<>();
        SimpleDateFormat f = new SimpleDateFormat("dd.MM. HH:mm:ss", Locale.GERMANY);
        try {
            JSONArray a = new JSONArray(prefs(c).getString(K_LOG, "[]"));
            for (int i = 0; i < Math.min(a.length(), max); i++) {
                JSONObject o = a.getJSONObject(i);
                l.add(f.format(new Date(o.getLong("t"))) + "  " + o.getString("m"));
            }
        } catch (JSONException ignored) {
        }
        return l;
    }

    public static void clearLog(Context c) {
        prefs(c).edit().putString(K_LOG, "[]").apply();
    }
}
