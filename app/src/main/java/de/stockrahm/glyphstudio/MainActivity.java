package de.stockrahm.glyphstudio;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int THEME = android.R.style.Theme_DeviceDefault_Dialog_Alert;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private ScrollView scroll;
    private TextView timerStatus;
    private TextView glyphStatus;

    private final Runnable refresher = new Runnable() {
        @Override
        public void run() {
            updateLive();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Store.bool(this, Store.S_SERVICE, true)) GlyphService.start(this);
        GlyphController.get(this).connect();
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
        handler.post(refresher);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(refresher);
        super.onPause();
    }

    // ------------------------------------------------------------------

    private void build() {
        int y = scroll == null ? 0 : scroll.getScrollY();
        ScrollView[] out = new ScrollView[1];
        LinearLayout root = Ui.page(this, out);
        scroll = out[0];

        root.addView(Ui.title(this, "GLYPH STUDIO"));
        TextView sub = Ui.text(this, "Eigene Leuchtmuster für dein Nothing Phone (3a)", 14, Ui.DIM);
        root.addView(sub);

        buildSetup(root);
        buildGeneral(root);
        buildTimer(root);
        buildRules(root);
        buildZoneTest(root);
        buildLog(root);
        buildBackup(root);
        buildHelp(root);

        TextView ver = Ui.text(this, "Glyph Studio · Version " + versionName(), 12, 0xFF4A4A4A);
        ver.setGravity(Gravity.CENTER);
        ver.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, 8));
        root.addView(ver, Ui.fill());

        scroll.post(() -> scroll.scrollTo(0, y));
    }

    // ---------- Einrichtung ----------

    private void buildSetup(LinearLayout root) {
        root.addView(Ui.heading(this, "Einrichtung"));
        LinearLayout card = Ui.card(this);

        boolean listener = hasNotificationAccess();
        statusRow(card, "Benachrichtigungszugriff", listener,
                listener ? "Erteilt" : "Nötig, damit Apps die Glyphs auslösen",
                listener ? null : "Freigeben",
                () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));

        boolean notif = checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        statusRow(card, "Eigene Benachrichtigung", notif,
                notif ? "Erlaubt" : "Für die Dienst-Anzeige und den Timer",
                notif ? null : "Erlauben",
                () -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1));

        PowerManager pm = getSystemService(PowerManager.class);
        boolean battery = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        statusRow(card, "Akku-Optimierung", battery,
                battery ? "Ausgenommen – läuft zuverlässig" : "Ausnehmen, damit Android die App nicht beendet",
                battery ? null : "Ausnehmen",
                () -> {
                    try {
                        startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:" + getPackageName())));
                    } catch (Exception e) {
                        startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                    }
                });

        GlyphController gc = GlyphController.get(this);
        card.addView(Ui.divider(this));
        LinearLayout r = Ui.row(this);
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.addView(Ui.text(this, "Glyph-Verbindung", 16, Ui.TEXT));
        glyphStatus = Ui.text(this, gc.status(), 13, gc.isConnected() ? Ui.GREEN : Ui.DIM);
        t.addView(glyphStatus);
        if (!gc.isSupportedDevice())
            t.addView(Ui.text(this, "Hinweis: Gerät wurde nicht als Phone (3a) erkannt.", 12, Ui.RED));
        r.addView(t, Ui.weight(1));
        Button test = Ui.button(this, "Testen", false);
        test.setOnClickListener(v -> {
            gc.connect();
            gc.play(Effects.build(Effects.COMET, Rule.ZONE_ALL, 2, 1200, 100));
        });
        r.addView(test, Ui.wrap());
        card.addView(r, Ui.fill());

        root.addView(card, Ui.fill());
    }

    private void statusRow(LinearLayout card, String label, boolean ok, String sub, String action, Runnable onAction) {
        if (card.getChildCount() > 0) card.addView(Ui.divider(this));
        LinearLayout r = Ui.row(this);
        TextView icon = Ui.text(this, ok ? "●" : "○", 18, ok ? Ui.GREEN : Ui.RED);
        icon.setPadding(0, 0, Ui.dp(this, 12), 0);
        r.addView(icon, Ui.wrap());
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.addView(Ui.text(this, label, 16, Ui.TEXT));
        t.addView(Ui.text(this, sub, 13, Ui.DIM));
        r.addView(t, Ui.weight(1));
        if (action != null) {
            Button b = Ui.button(this, action, true);
            b.setOnClickListener(v -> onAction.run());
            r.addView(b, Ui.wrap());
        }
        card.addView(r, Ui.fill());
    }

    private boolean hasNotificationAccess() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (flat == null) return false;
        ComponentName me = new ComponentName(this, GlyphNotificationListener.class);
        return flat.contains(me.flattenToString()) || flat.contains(me.flattenToShortString());
    }

    // ---------- Allgemein ----------

    private void buildGeneral(LinearLayout root) {
        root.addView(Ui.heading(this, "Allgemein"));
        LinearLayout card = Ui.card(this);

        Ui.switchRow(card, "Alle Regeln aktiv", "Hauptschalter – aus = nichts leuchtet",
                Store.bool(this, Store.S_MASTER, true), (b, on) -> {
                    Store.setBool(this, Store.S_MASTER, on);
                    if (!on) GlyphController.get(this).stop();
                });

        Ui.switchRow(card, "Hintergrunddienst", "Nötig für Akku-Regeln, Ladebalken, Timer und externe Befehle",
                Store.bool(this, Store.S_SERVICE, true), (b, on) -> {
                    Store.setBool(this, Store.S_SERVICE, on);
                    if (on) GlyphService.start(this);
                    else GlyphService.stop(this);
                });

        Ui.switchRow(card, "Ladestand beim Laden zeigen", "Balken auf dem C-Streifen, solange das Handy lädt",
                Store.bool(this, Store.S_CHARGE_BAR, true), (b, on) -> {
                    Store.setBool(this, Store.S_CHARGE_BAR, on);
                    GlyphService.start(this);
                });
        Ui.seekRow(card, "Helligkeit Ladebalken", 5, 100, Store.integer(this, Store.S_CHARGE_BRIGHT, 25),
                v -> v + " %", v -> Store.setInt(this, Store.S_CHARGE_BRIGHT, v));

        Ui.switchRow(card, "Dauerhafte Benachrichtigungen ignorieren", "z. B. Musik, Navigation, laufende Downloads",
                Store.bool(this, Store.S_SKIP_ONGOING, true), (b, on) -> Store.setBool(this, Store.S_SKIP_ONGOING, on));

        card.addView(Ui.divider(this));
        Ui.switchRow(card, "Nachtruhe", "In diesem Zeitraum bleiben die Glyphs aus (außer Regeln mit Ausnahme)",
                Store.bool(this, Store.S_QUIET, false), (b, on) -> Store.setBool(this, Store.S_QUIET, on));
        LinearLayout times = Ui.row(this);
        Button from = Ui.button(this, "Von " + hm(Store.integer(this, Store.S_QUIET_FROM, 22 * 60)), false);
        Button to = Ui.button(this, "Bis " + hm(Store.integer(this, Store.S_QUIET_TO, 6 * 60)), false);
        from.setOnClickListener(v -> pickTime(Store.S_QUIET_FROM, 22 * 60, from, "Von "));
        to.setOnClickListener(v -> pickTime(Store.S_QUIET_TO, 6 * 60, to, "Bis "));
        LinearLayout.LayoutParams lp1 = Ui.weight(1);
        lp1.rightMargin = Ui.dp(this, 6);
        LinearLayout.LayoutParams lp2 = Ui.weight(1);
        lp2.leftMargin = Ui.dp(this, 6);
        times.addView(from, lp1);
        times.addView(to, lp2);
        card.addView(times, Ui.top(this, 6));

        root.addView(card, Ui.fill());
    }

    private void pickTime(String key, int def, Button b, String prefix) {
        int m = Store.integer(this, key, def);
        new TimePickerDialog(this, THEME, (tp, h, min) -> {
            Store.setInt(this, key, h * 60 + min);
            b.setText(prefix + hm(h * 60 + min));
        }, m / 60, m % 60, true).show();
    }

    private static String hm(int minutes) {
        return String.format(Locale.GERMANY, "%02d:%02d", minutes / 60, minutes % 60);
    }

    // ---------- Timer ----------

    private void buildTimer(LinearLayout root) {
        root.addView(Ui.heading(this, "Glyph-Timer"));
        LinearLayout card = Ui.card(this);
        card.addView(Ui.text(this, "Die Restzeit läuft als Balken auf dem C-Streifen herunter. Am Ende startet die Regel „Timer abgelaufen“.", 13, Ui.DIM));

        LinearLayout presets = Ui.row(this);
        int[] mins = {1, 5, 10, 25, 60};
        for (int i = 0; i < mins.length; i++) {
            int m = mins[i];
            Button b = Ui.button(this, m + "′", false);
            b.setOnClickListener(v -> startTimer(m));
            LinearLayout.LayoutParams lp = Ui.weight(1);
            if (i > 0) lp.leftMargin = Ui.dp(this, 6);
            presets.addView(b, lp);
        }
        card.addView(presets, Ui.top(this, 10));

        LinearLayout custom = Ui.row(this);
        EditText min = Ui.input(this, "Minuten", "", true);
        custom.addView(min, Ui.weight(1));
        Button start = Ui.button(this, "Start", true);
        start.setOnClickListener(v -> {
            try {
                startTimer(Integer.parseInt(min.getText().toString().trim()));
            } catch (NumberFormatException e) {
                toast("Bitte Minuten eingeben");
            }
        });
        LinearLayout.LayoutParams lps = Ui.wrap();
        lps.leftMargin = Ui.dp(this, 8);
        custom.addView(start, lps);
        Button stop = Ui.button(this, "Stopp", false);
        stop.setOnClickListener(v -> GlyphService.send(this,
                new Intent(this, GlyphService.class).setAction(GlyphService.ACTION_TIMER_STOP)));
        LinearLayout.LayoutParams lpx = Ui.wrap();
        lpx.leftMargin = Ui.dp(this, 8);
        custom.addView(stop, lpx);
        card.addView(custom, Ui.top(this, 8));

        timerStatus = Ui.text(this, "", 22, Ui.TEXT);
        timerStatus.setTypeface(Typeface.MONOSPACE);
        timerStatus.setGravity(Gravity.CENTER);
        timerStatus.setPadding(0, Ui.dp(this, 10), 0, 0);
        card.addView(timerStatus, Ui.fill());

        root.addView(card, Ui.fill());
    }

    private void startTimer(int minutes) {
        if (minutes <= 0) return;
        if (!Store.bool(this, Store.S_SERVICE, true)) {
            Store.setBool(this, Store.S_SERVICE, true);
        }
        GlyphService.send(this, new Intent(this, GlyphService.class)
                .setAction(GlyphService.ACTION_TIMER_START).putExtra(GlyphService.EXTRA_MINUTES, minutes));
        toast("Timer: " + minutes + " Min.");
    }

    private void updateLive() {
        if (timerStatus != null) {
            long end = Store.lng(this, Store.S_TIMER_END, 0);
            if (end > 0) {
                timerStatus.setText(GlyphService.formatDuration(Math.max(0, end - System.currentTimeMillis())));
                timerStatus.setTextColor(Ui.TEXT);
            } else {
                timerStatus.setText("–:––");
                timerStatus.setTextColor(0xFF4A4A4A);
            }
        }
        if (glyphStatus != null) {
            GlyphController gc = GlyphController.get(this);
            glyphStatus.setText(gc.status());
            glyphStatus.setTextColor(gc.isConnected() ? Ui.GREEN : Ui.DIM);
        }
    }

    // ---------- Regeln ----------

    private void buildRules(LinearLayout root) {
        root.addView(Ui.heading(this, "Regeln"));
        root.addView(Ui.text(this, "Bei Benachrichtigungen gewinnt die oberste passende Regel.", 13, Ui.DIM));
        List<Rule> rules = Store.rules(this);
        for (int i = 0; i < rules.size(); i++) {
            Rule r = rules.get(i);
            root.addView(ruleCard(r, i, rules.size()), Ui.top(this, 10));
        }
        Button add = Ui.button(this, "+  Neue Regel", true);
        add.setOnClickListener(v -> startActivity(new Intent(this, RuleEditActivity.class)));
        root.addView(add, Ui.top(this, 12));
    }

    private LinearLayout ruleCard(Rule r, int pos, int count) {
        LinearLayout card = Ui.card(this);
        LinearLayout top = Ui.row(this);
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView name = Ui.text(this, r.name, 17, r.enabled ? Ui.TEXT : Ui.DIM);
        name.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        texts.addView(name);
        TextView trig = Ui.text(this, Rule.triggerLabel(r.trigger).toUpperCase(Locale.GERMANY), 11, Ui.RED);
        trig.setTypeface(Typeface.MONOSPACE);
        trig.setLetterSpacing(0.1f);
        texts.addView(trig);
        texts.addView(Ui.text(this, r.summary(), 13, Ui.DIM));
        top.addView(texts, Ui.weight(1));
        Switch s = new Switch(this);
        s.setChecked(r.enabled);
        Ui.tint(s);
        s.setOnCheckedChangeListener((b, on) -> {
            r.enabled = on;
            Store.upsert(this, r);
            name.setTextColor(on ? Ui.TEXT : Ui.DIM);
        });
        top.addView(s, Ui.wrap());
        card.addView(top, Ui.fill());

        LinearLayout actions = Ui.row(this);
        Button play = Ui.button(this, "▶ Test", false);
        play.setOnClickListener(v -> RuleEngine.fire(this, r, "Test", true));
        actions.addView(play, Ui.weight(1));
        Button edit = Ui.button(this, "Bearbeiten", false);
        edit.setOnClickListener(v -> startActivity(new Intent(this, RuleEditActivity.class).putExtra("id", r.id)));
        LinearLayout.LayoutParams lpe = Ui.weight(1.4f);
        lpe.leftMargin = Ui.dp(this, 6);
        actions.addView(edit, lpe);
        Button up = Ui.button(this, "▲", false);
        up.setEnabled(pos > 0);
        up.setAlpha(pos > 0 ? 1f : 0.3f);
        up.setOnClickListener(v -> {
            Store.move(this, r.id, -1);
            build();
        });
        LinearLayout.LayoutParams lpu = Ui.wrap();
        lpu.leftMargin = Ui.dp(this, 6);
        actions.addView(up, lpu);
        Button down = Ui.button(this, "▼", false);
        down.setEnabled(pos < count - 1);
        down.setAlpha(pos < count - 1 ? 1f : 0.3f);
        down.setOnClickListener(v -> {
            Store.move(this, r.id, 1);
            build();
        });
        LinearLayout.LayoutParams lpd = Ui.wrap();
        lpd.leftMargin = Ui.dp(this, 6);
        actions.addView(down, lpd);
        card.addView(actions, Ui.top(this, 10));
        return card;
    }

    // ---------- Zonen-Test ----------

    private void buildZoneTest(LinearLayout root) {
        root.addView(Ui.heading(this, "Zonen kennenlernen"));
        LinearLayout card = Ui.card(this);
        GlyphPreviewView pv = new GlyphPreviewView(this);
        pv.showStatic(new int[Effects.LED_COUNT]);
        card.addView(pv, Ui.fill());
        LinearLayout r = Ui.row(this);
        String[] names = {"A", "B", "C", "Alle", "Aus"};
        int[] zones = {Rule.ZONE_A, Rule.ZONE_B, Rule.ZONE_C, Rule.ZONE_ALL, 0};
        for (int i = 0; i < names.length; i++) {
            int z = zones[i];
            Button b = Ui.button(this, names[i], i == 4);
            b.setOnClickListener(v -> {
                if (z == 0) {
                    GlyphController.get(this).stop();
                    pv.showStatic(new int[Effects.LED_COUNT]);
                } else {
                    List<Effects.Frame> f = Effects.build(Effects.SOLID, z, 1, 2000, 100);
                    GlyphController.get(this).play(f);
                    pv.showStatic(f.get(0).v);
                }
            });
            LinearLayout.LayoutParams lp = Ui.weight(1);
            if (i > 0) lp.leftMargin = Ui.dp(this, 6);
            r.addView(b, lp);
        }
        card.addView(r, Ui.top(this, 8));
        root.addView(card, Ui.fill());
    }

    // ---------- Verlauf ----------

    private void buildLog(LinearLayout root) {
        root.addView(Ui.heading(this, "Verlauf"));
        LinearLayout card = Ui.card(this);
        List<String> lines = Store.logLines(this, 12);
        if (lines.isEmpty()) card.addView(Ui.text(this, "Noch nichts ausgelöst.", 14, Ui.DIM));
        for (String l : lines) {
            TextView t = Ui.text(this, l, 12, Ui.TEXT);
            t.setTypeface(Typeface.MONOSPACE);
            t.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 2));
            card.addView(t);
        }
        Button clear = Ui.button(this, "Verlauf leeren", false);
        clear.setOnClickListener(v -> {
            Store.clearLog(this);
            build();
        });
        card.addView(clear, Ui.top(this, 10));
        root.addView(card, Ui.fill());
    }

    // ---------- Sichern ----------

    private void buildBackup(LinearLayout root) {
        root.addView(Ui.heading(this, "Sichern & Teilen"));
        LinearLayout card = Ui.card(this);
        LinearLayout r = Ui.row(this);
        Button exp = Ui.button(this, "Exportieren", false);
        exp.setOnClickListener(v -> {
            String json = Store.rulesJson(Store.rules(this));
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, "Glyph Studio Regeln")
                    .putExtra(Intent.EXTRA_TEXT, json);
            startActivity(Intent.createChooser(send, "Regeln teilen"));
        });
        r.addView(exp, Ui.weight(1));
        Button imp = Ui.button(this, "Importieren", false);
        imp.setOnClickListener(v -> importDialog());
        LinearLayout.LayoutParams lp = Ui.weight(1);
        lp.leftMargin = Ui.dp(this, 6);
        r.addView(imp, lp);
        card.addView(r, Ui.fill());
        Button reset = Ui.button(this, "Vorlagen wiederherstellen", false);
        reset.setOnClickListener(v -> new AlertDialog.Builder(this, THEME)
                .setTitle("Vorlagen wiederherstellen?")
                .setMessage("Die Beispiel-Regeln werden unten an deine Liste angehängt. Deine Regeln bleiben erhalten.")
                .setPositiveButton("Anhängen", (d, w) -> {
                    List<Rule> l = Store.rules(this);
                    l.addAll(Store.defaults());
                    Store.saveRules(this, l);
                    build();
                })
                .setNegativeButton("Abbrechen", null).show());
        card.addView(reset, Ui.top(this, 8));
        root.addView(card, Ui.fill());
    }

    private void importDialog() {
        EditText e = new EditText(this);
        e.setHint("Exportierten Text hier einfügen");
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setMinLines(5);
        e.setTextSize(12);
        ClipboardManager cm = getSystemService(ClipboardManager.class);
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
            CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
            if (cs != null && cs.toString().trim().startsWith("[")) e.setText(cs);
        }
        new AlertDialog.Builder(this, THEME)
                .setTitle("Regeln importieren")
                .setView(e)
                .setPositiveButton("Anhängen", (d, w) -> doImport(e.getText().toString(), false))
                .setNeutralButton("Ersetzen", (d, w) -> doImport(e.getText().toString(), true))
                .setNegativeButton("Abbrechen", null)
                .show();
    }

    private void doImport(String json, boolean replace) {
        List<Rule> in = Store.parseRules(json.trim());
        if (in.isEmpty()) {
            toast("Keine gültigen Regeln gefunden");
            return;
        }
        List<Rule> l = replace ? in : Store.rules(this);
        if (!replace) {
            for (Rule r : in) {
                r.id = java.util.UUID.randomUUID().toString();
                l.add(r);
            }
        }
        Store.saveRules(this, l);
        toast(in.size() + " Regeln importiert");
        build();
    }

    // ---------- Hilfe ----------

    private void buildHelp(LinearLayout root) {
        root.addView(Ui.heading(this, "Home Assistant & Automationen"));
        LinearLayout card = Ui.card(this);
        card.addView(Ui.text(this,
                "Variante 1 – Benachrichtigung: Lege eine Regel für die Home-Assistant-App an und filtere nach einem Stichwort (z. B. „Klingel“).\n\n"
                        + "Variante 2 – Unsichtbarer Befehl: Home Assistant kann eine Regel direkt per Namen starten, ohne dass eine Benachrichtigung erscheint. "
                        + "Dafür gibt es Regeln mit dem Auslöser „Nur externer Befehl“. Beispiel für die Regel „Türklingel“:",
                14, Ui.TEXT));
        String yaml = haYaml("Türklingel");
        TextView code = Ui.text(this, yaml, 12, 0xFFE0E0E0);
        code.setTypeface(Typeface.MONOSPACE);
        code.setBackgroundColor(0xFF0A0A0A);
        int p = Ui.dp(this, 10);
        code.setPadding(p, p, p, p);
        code.setTextIsSelectable(true);
        card.addView(code, Ui.top(this, 10));
        Button copy = Ui.button(this, "YAML kopieren", false);
        copy.setOnClickListener(v -> copy(yaml));
        card.addView(copy, Ui.top(this, 8));
        card.addView(Ui.text(this,
                "\nWeitere Extras: „timer:10“ startet einen 10-Minuten-Timer, „stop:true“ stoppt das Leuchten, „force:true“ ignoriert Nachtruhe & Co.\n\n"
                        + "Tasker / MacroDroid: Intent senden (Broadcast) mit Action de.stockrahm.glyphstudio.TRIGGER, Paket de.stockrahm.glyphstudio und Extra rule = Name der Regel.",
                13, Ui.DIM));
        root.addView(card, Ui.fill());
    }

    static String haYaml(String rule) {
        return "action: notify.mobile_app_DEIN_HANDY\n"
                + "data:\n"
                + "  message: command_broadcast_intent\n"
                + "  data:\n"
                + "    intent_package_name: de.stockrahm.glyphstudio\n"
                + "    intent_class_name: de.stockrahm.glyphstudio.TriggerReceiver\n"
                + "    intent_action: de.stockrahm.glyphstudio.TRIGGER\n"
                + "    intent_extras: \"rule:" + rule + "\"";
    }

    private void copy(String s) {
        ClipboardManager cm = getSystemService(ClipboardManager.class);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Glyph Studio", s));
        toast("Kopiert");
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "?";
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        build();
    }
}
