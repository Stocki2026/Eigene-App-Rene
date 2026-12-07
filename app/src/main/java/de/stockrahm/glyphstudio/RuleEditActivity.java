package de.stockrahm.glyphstudio;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class RuleEditActivity extends Activity {

    private static final int THEME = android.R.style.Theme_DeviceDefault_Dialog_Alert;

    private Rule rule;
    private boolean isNew;
    private GlyphPreviewView preview;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable previewUpdate = () -> preview.setFrames(Effects.build(rule), true);

    private LinearLayout notifBox, batteryBox, externalBox;
    private TextView appChooser, triggerChooser, effectChooser, durationInfo, externalYaml;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String id = getIntent().getStringExtra("id");
        Rule existing = id == null ? null : Store.rule(this, id);
        isNew = existing == null;
        rule = isNew ? new Rule() : existing;
        build();
    }

    private void build() {
        LinearLayout root = Ui.page(this, null);

        LinearLayout head = Ui.row(this);
        Button back = Ui.button(this, "←", false);
        back.setOnClickListener(v -> finish());
        head.addView(back, Ui.wrap());
        TextView t = Ui.text(this, isNew ? "NEUE REGEL" : "REGEL BEARBEITEN", 18, Ui.TEXT);
        t.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        t.setPadding(Ui.dp(this, 14), 0, 0, 0);
        head.addView(t, Ui.weight(1));
        root.addView(head, Ui.fill());

        // ----- Vorschau -----
        LinearLayout pc = Ui.card(this);
        preview = new GlyphPreviewView(this);
        pc.addView(preview, Ui.fill());
        durationInfo = Ui.text(this, "", 12, Ui.DIM);
        durationInfo.setTypeface(Typeface.MONOSPACE);
        pc.addView(durationInfo);
        Button test = Ui.button(this, "▶  Auf den Glyphs testen", true);
        test.setOnClickListener(v -> {
            GlyphController.get(this).connect();
            GlyphController.get(this).play(rule);
        });
        pc.addView(test, Ui.top(this, 8));
        Button stop = Ui.button(this, "■  Stopp", false);
        stop.setOnClickListener(v -> GlyphController.get(this).stop());
        pc.addView(stop, Ui.top(this, 6));
        root.addView(pc, Ui.top(this, 14));

        // ----- Name -----
        root.addView(Ui.heading(this, "Name"));
        LinearLayout nc = Ui.card(this);
        EditText name = Ui.input(this, "z. B. Türklingel", rule.name, false);
        name.addTextChangedListener(watch(s -> {
            rule.name = s;
            updateExternal();
        }));
        nc.addView(name, Ui.fill());
        root.addView(nc, Ui.fill());

        // ----- Ausloeser -----
        root.addView(Ui.heading(this, "Auslöser"));
        LinearLayout tc = Ui.card(this);
        triggerChooser = Ui.chooser(this, Rule.triggerLabel(rule.trigger));
        triggerChooser.setOnClickListener(v -> new AlertDialog.Builder(this, THEME)
                .setTitle("Auslöser")
                .setSingleChoiceItems(Rule.TRIGGER_LABELS, Rule.triggerIndex(rule.trigger), (d, w) -> {
                    rule.trigger = Rule.TRIGGERS[w];
                    triggerChooser.setText(Rule.TRIGGER_LABELS[w] + "  ▾");
                    updateVisibility();
                    d.dismiss();
                }).show());
        tc.addView(triggerChooser, Ui.fill());

        // Benachrichtigung
        notifBox = new LinearLayout(this);
        notifBox.setOrientation(LinearLayout.VERTICAL);
        notifBox.addView(Ui.text(this, "App", 14, Ui.DIM), Ui.top(this, 14));
        appChooser = Ui.chooser(this, appText());
        appChooser.setOnClickListener(v -> pickApp());
        notifBox.addView(appChooser, Ui.top(this, 4));
        notifBox.addView(Ui.text(this, "Stichwörter (kommagetrennt, leer = jede Nachricht)", 14, Ui.DIM), Ui.top(this, 14));
        EditText kw = Ui.input(this, "z. B. Klingel, Alarm, Mama", rule.keywords, false);
        kw.addTextChangedListener(watch(s -> rule.keywords = s));
        notifBox.addView(kw, Ui.fill());
        notifBox.addView(Ui.text(this, "Ausschließen, wenn enthalten (optional)", 14, Ui.DIM), Ui.top(this, 10));
        EditText ex = Ui.input(this, "z. B. Werbung, Angebot", rule.excludeWords, false);
        ex.addTextChangedListener(watch(s -> rule.excludeWords = s));
        notifBox.addView(ex, Ui.fill());
        notifBox.addView(Ui.text(this, "Durchsucht werden Titel und Text der Benachrichtigung – also auch Absender-Namen.", 12, Ui.DIM), Ui.top(this, 4));
        tc.addView(notifBox, Ui.fill());

        // Akku
        batteryBox = new LinearLayout(this);
        batteryBox.setOrientation(LinearLayout.VERTICAL);
        Ui.seekRow(batteryBox, "Auslösen bei Akkustand ≤", 1, 99, rule.batteryLevel, v -> v + " %", v -> rule.batteryLevel = v);
        tc.addView(batteryBox, Ui.fill());

        // Extern
        externalBox = new LinearLayout(this);
        externalBox.setOrientation(LinearLayout.VERTICAL);
        externalBox.addView(Ui.text(this, "Wird über den Regel-Namen gestartet. Home-Assistant-Beispiel:", 13, Ui.DIM), Ui.top(this, 12));
        externalYaml = Ui.text(this, "", 11, 0xFFE0E0E0);
        externalYaml.setTypeface(Typeface.MONOSPACE);
        externalYaml.setBackgroundColor(0xFF0A0A0A);
        int p = Ui.dp(this, 8);
        externalYaml.setPadding(p, p, p, p);
        externalYaml.setTextIsSelectable(true);
        externalBox.addView(externalYaml, Ui.top(this, 6));
        Button copy = Ui.button(this, "YAML kopieren", false);
        copy.setOnClickListener(v -> {
            ClipboardManager cm = getSystemService(ClipboardManager.class);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Glyph Studio", MainActivity.haYaml(rule.name)));
            Toast.makeText(this, "Kopiert", Toast.LENGTH_SHORT).show();
        });
        externalBox.addView(copy, Ui.top(this, 6));
        tc.addView(externalBox, Ui.fill());
        TextView tip = Ui.text(this, "Tipp: Jede Regel lässt sich zusätzlich per externem Befehl über ihren Namen starten.", 12, Ui.DIM);
        tc.addView(tip, Ui.top(this, 10));
        root.addView(tc, Ui.fill());

        // ----- Muster -----
        root.addView(Ui.heading(this, "Leuchtmuster"));
        LinearLayout ec = Ui.card(this);
        effectChooser = Ui.chooser(this, Effects.label(rule.effect));
        effectChooser.setOnClickListener(v -> new AlertDialog.Builder(this, THEME)
                .setTitle("Effekt")
                .setSingleChoiceItems(Effects.LABELS, Effects.index(rule.effect), (d, w) -> {
                    rule.effect = Effects.ALL[w];
                    effectChooser.setText(Effects.LABELS[w] + "  ▾");
                    refreshPreview();
                    d.dismiss();
                }).show());
        ec.addView(effectChooser, Ui.fill());

        ec.addView(Ui.text(this, "Zonen", 14, Ui.DIM), Ui.top(this, 14));
        LinearLayout zr = Ui.row(this);
        CheckBox za = Ui.check(this, "A (11)", (rule.zones & Rule.ZONE_A) != 0);
        CheckBox zb = Ui.check(this, "B (5)", (rule.zones & Rule.ZONE_B) != 0);
        CheckBox zc = Ui.check(this, "C (20)", (rule.zones & Rule.ZONE_C) != 0);
        android.widget.CompoundButton.OnCheckedChangeListener zl = (cb, on) -> {
            int z = (za.isChecked() ? Rule.ZONE_A : 0) | (zb.isChecked() ? Rule.ZONE_B : 0) | (zc.isChecked() ? Rule.ZONE_C : 0);
            if (z == 0) {
                cb.setChecked(true);
                return;
            }
            rule.zones = z;
            refreshPreview();
        };
        za.setOnCheckedChangeListener(zl);
        zb.setOnCheckedChangeListener(zl);
        zc.setOnCheckedChangeListener(zl);
        zr.addView(za, Ui.weight(1));
        zr.addView(zb, Ui.weight(1));
        zr.addView(zc, Ui.weight(1));
        ec.addView(zr, Ui.fill());

        Ui.seekRow(ec, "Wiederholungen", 1, 30, rule.repeats, v -> v + "×", v -> {
            rule.repeats = v;
            refreshPreview();
        });
        Ui.seekRow(ec, "Tempo (Dauer pro Durchgang)", 1, 50, rule.speed / 100,
                v -> String.format(Locale.GERMANY, "%.1f s", v / 10f), v -> {
                    rule.speed = Math.max(100, v * 100);
                    refreshPreview();
                });
        Ui.seekRow(ec, "Helligkeit", 5, 100, rule.brightness, v -> v + " %", v -> {
            rule.brightness = v;
            refreshPreview();
        });
        root.addView(ec, Ui.fill());

        // ----- Bedingungen -----
        root.addView(Ui.heading(this, "Bedingungen"));
        LinearLayout cc = Ui.card(this);
        Ui.switchRow(cc, "Auch in der Nachtruhe", "Für wichtige Dinge wie Alarme", rule.ignoreQuiet, (x, on) -> rule.ignoreQuiet = on);
        Ui.switchRow(cc, "Nur bei ausgeschaltetem Display", "Leuchtet nicht, während du das Handy benutzt", rule.onlyScreenOff, (x, on) -> rule.onlyScreenOff = on);
        Ui.switchRow(cc, "Nur im Lautlos-/Vibrationsmodus", null, rule.onlySilent, (x, on) -> rule.onlySilent = on);
        Ui.seekRow(cc, "Pause bis zur nächsten Auslösung", 0, 120, rule.cooldownSec,
                v -> v == 0 ? "keine" : v + " s", v -> rule.cooldownSec = v);
        root.addView(cc, Ui.fill());

        // ----- Speichern -----
        Button save = Ui.button(this, "Speichern", true);
        save.setOnClickListener(v -> {
            if (rule.name.trim().isEmpty()) rule.name = "Regel";
            rule.name = rule.name.trim();
            Store.upsert(this, rule);
            GlyphService.start(this);
            finish();
        });
        root.addView(save, Ui.top(this, 20));

        if (!isNew) {
            LinearLayout r = Ui.row(this);
            Button dup = Ui.button(this, "Duplizieren", false);
            dup.setOnClickListener(v -> {
                Store.upsert(this, rule);
                Rule c = rule.copy();
                Store.upsert(this, c);
                startActivity(new Intent(this, RuleEditActivity.class).putExtra("id", c.id));
                finish();
            });
            r.addView(dup, Ui.weight(1));
            Button del = Ui.button(this, "Löschen", false);
            del.setTextColor(Ui.RED);
            del.setOnClickListener(v -> new AlertDialog.Builder(this, THEME)
                    .setTitle("Regel löschen?")
                    .setMessage("„" + rule.name + "“ wird entfernt.")
                    .setPositiveButton("Löschen", (d, w) -> {
                        Store.delete(this, rule.id);
                        finish();
                    })
                    .setNegativeButton("Abbrechen", null).show());
            LinearLayout.LayoutParams lp = Ui.weight(1);
            lp.leftMargin = Ui.dp(this, 8);
            r.addView(del, lp);
            root.addView(r, Ui.top(this, 10));
        }

        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, Ui.dp(this, 30)));

        updateVisibility();
        updateExternal();
        refreshPreview();
    }

    private void updateVisibility() {
        notifBox.setVisibility(Rule.T_NOTIFICATION.equals(rule.trigger) ? View.VISIBLE : View.GONE);
        batteryBox.setVisibility(Rule.T_BATTERY_LOW.equals(rule.trigger) ? View.VISIBLE : View.GONE);
        externalBox.setVisibility(Rule.T_EXTERNAL.equals(rule.trigger) ? View.VISIBLE : View.GONE);
    }

    private void updateExternal() {
        if (externalYaml != null) externalYaml.setText(MainActivity.haYaml(rule.name.trim()));
    }

    private void refreshPreview() {
        handler.removeCallbacks(previewUpdate);
        handler.postDelayed(previewUpdate, 120);
        int ms = Effects.totalMs(Effects.build(rule));
        durationInfo.setText(String.format(Locale.GERMANY, "Gesamtdauer: %.1f s · %s", ms / 1000f, rule.zonesLabel()));
    }

    private String appText() {
        if (rule.pkg.isEmpty()) return "Alle Apps";
        return rule.appLabel.isEmpty() ? rule.pkg : rule.appLabel;
    }

    // ---------- App-Auswahl ----------

    private static final class AppItem {
        final String label, pkg;

        AppItem(String label, String pkg) {
            this.label = label;
            this.pkg = pkg;
        }

        @Override
        public String toString() {
            return pkg.isEmpty() ? label : label + "\n" + pkg;
        }
    }

    private void pickApp() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        box.setPadding(p, p / 2, p, 0);
        EditText search = Ui.input(this, "App suchen …", "", false);
        box.addView(search, Ui.fill());
        TextView loading = Ui.text(this, "Lade Apps …", 14, Ui.DIM);
        box.addView(loading, Ui.fill());
        ListView list = new ListView(this);
        box.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 380)));

        AlertDialog dlg = new AlertDialog.Builder(this, THEME)
                .setTitle("App wählen")
                .setView(box)
                .setNegativeButton("Abbrechen", null)
                .create();
        dlg.show();

        new Thread(() -> {
            List<AppItem> apps = loadApps();
            runOnUiThread(() -> {
                loading.setVisibility(View.GONE);
                List<AppItem> shown = new ArrayList<>(apps);
                ArrayAdapter<AppItem> ad = new ArrayAdapter<AppItem>(this, android.R.layout.simple_list_item_1, shown) {
                    @Override
                    public View getView(int pos, View cv, ViewGroup parent) {
                        TextView tv = (TextView) super.getView(pos, cv, parent);
                        tv.setTextSize(15);
                        return tv;
                    }
                };
                list.setAdapter(ad);
                list.setOnItemClickListener((a, v, pos, id) -> {
                    AppItem it = ad.getItem(pos);
                    if (it == null) return;
                    rule.pkg = it.pkg;
                    rule.appLabel = it.pkg.isEmpty() ? "" : it.label;
                    if (isNew && (rule.name.equals("Neue Regel") || rule.name.isEmpty()) && !it.pkg.isEmpty()) {
                        rule.name = it.label;
                        build();
                    } else {
                        appChooser.setText(appText() + "  ▾");
                    }
                    dlg.dismiss();
                });
                search.addTextChangedListener(watch(q -> {
                    String s = q.toLowerCase(Locale.GERMANY);
                    shown.clear();
                    for (AppItem it : apps)
                        if (s.isEmpty() || it.label.toLowerCase(Locale.GERMANY).contains(s) || it.pkg.contains(s))
                            shown.add(it);
                    ad.notifyDataSetChanged();
                }));
            });
        }).start();
    }

    private List<AppItem> loadApps() {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> ris = pm.queryIntentActivities(main, 0);
        List<AppItem> l = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (ResolveInfo ri : ris) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
            l.add(new AppItem(ri.loadLabel(pm).toString(), pkg));
        }
        Collator col = Collator.getInstance(Locale.GERMANY);
        Collections.sort(l, (a, b) -> col.compare(a.label, b.label));
        l.add(0, new AppItem("★ Alle Apps", ""));
        return l;
    }

    // ---------- Hilfen ----------

    private interface StrListener {
        void on(String s);
    }

    private static TextWatcher watch(StrListener l) {
        return new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                l.on(s.toString());
            }
        };
    }
}
