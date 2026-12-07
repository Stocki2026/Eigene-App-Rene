package de.stockrahm.glyphstudio;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** Kleine Helfer fuer die Oberflaeche im Nothing-Stil (schwarz, weiss, rot, Punktschrift-Optik). */
public final class Ui {

    public static final int BG = 0xFF000000;
    public static final int CARD = 0xFF121212;
    public static final int LINE = 0xFF2A2A2A;
    public static final int TEXT = 0xFFFFFFFF;
    public static final int DIM = 0xFF8C8C8C;
    public static final int RED = 0xFFD71921;
    public static final int GREEN = 0xFF4CD964;

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Scrollbare Seite mit Abstand zu Statusleiste/Navigationsleiste. */
    public static LinearLayout page(Activity a, ScrollView[] outScroll) {
        a.getWindow().setStatusBarColor(BG);
        a.getWindow().setNavigationBarColor(BG);
        ScrollView sv = new ScrollView(a);
        sv.setBackgroundColor(BG);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(a, 16);
        root.setPadding(p, p, p, p);
        sv.addView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sv.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
        a.setContentView(sv);
        if (outScroll != null && outScroll.length > 0) outScroll[0] = sv;
        return root;
    }

    public static TextView title(Context c, String s) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextColor(TEXT);
        t.setTextSize(30);
        t.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        t.setLetterSpacing(0.08f);
        return t;
    }

    public static TextView heading(Context c, String s) {
        TextView t = new TextView(c);
        t.setText(s.toUpperCase(java.util.Locale.GERMANY));
        t.setTextColor(DIM);
        t.setTextSize(12);
        t.setTypeface(Typeface.MONOSPACE);
        t.setLetterSpacing(0.15f);
        t.setPadding(0, dp(c, 22), 0, dp(c, 8));
        return t;
    }

    public static TextView text(Context c, String s, int sizeSp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(sizeSp);
        return t;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARD);
        g.setCornerRadius(dp(c, 18));
        g.setStroke(dp(c, 1), LINE);
        l.setBackground(g);
        int p = dp(c, 14);
        l.setPadding(p, p, p, p);
        return l;
    }

    public static Button button(Context c, String s, boolean primary) {
        Button b = new Button(c);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTextColor(primary ? Color.WHITE : TEXT);
        b.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        GradientDrawable g = new GradientDrawable();
        g.setColor(primary ? RED : 0xFF1E1E1E);
        g.setCornerRadius(dp(c, 50));
        if (!primary) g.setStroke(dp(c, 1), LINE);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), g, null));
        b.setStateListAnimator(null);
        int ph = dp(c, 16);
        b.setPadding(ph, 0, ph, 0);
        b.setMinHeight(dp(c, 46));
        b.setMinimumHeight(dp(c, 46));
        return b;
    }

    public static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams fill() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    public static LinearLayout.LayoutParams weight(float w) {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
    }

    public static LinearLayout.LayoutParams top(Context c, int dpTop) {
        LinearLayout.LayoutParams lp = fill();
        lp.topMargin = dp(c, dpTop);
        return lp;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    /** Zeile mit Text links und Schalter rechts. */
    public static Switch switchRow(LinearLayout parent, String label, String sub, boolean checked,
                                   android.widget.CompoundButton.OnCheckedChangeListener l) {
        Context c = parent.getContext();
        LinearLayout row = row(c);
        row.setPadding(0, dp(c, 6), 0, dp(c, 6));
        LinearLayout texts = new LinearLayout(c);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(c, label, 16, TEXT));
        if (sub != null) texts.addView(text(c, sub, 13, DIM));
        row.addView(texts, weight(1));
        Switch s = new Switch(c);
        s.setChecked(checked);
        tint(s);
        s.setOnCheckedChangeListener(l);
        row.addView(s, wrap());
        row.setOnClickListener(v -> s.toggle());
        parent.addView(row, fill());
        return s;
    }

    public static void tint(Switch s) {
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[]{Color.WHITE, 0xFF9A9A9A}));
        s.setTrackTintList(new ColorStateList(states, new int[]{RED, 0xFF3A3A3A}));
    }

    public static CheckBox check(Context c, String label, boolean checked) {
        CheckBox cb = new CheckBox(c);
        cb.setText(label);
        cb.setTextColor(TEXT);
        cb.setTextSize(15);
        cb.setChecked(checked);
        cb.setButtonTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{RED, DIM}));
        return cb;
    }

    public interface IntFormat {
        String format(int v);
    }

    public interface IntListener {
        void onChange(int v);
    }

    /** Schieberegler mit Beschriftung und Wertanzeige. */
    public static SeekBar seekRow(LinearLayout parent, String label, int min, int max, int value,
                                  IntFormat fmt, IntListener l) {
        Context c = parent.getContext();
        LinearLayout head = row(c);
        head.setPadding(0, dp(c, 8), 0, 0);
        head.addView(text(c, label, 15, TEXT), weight(1));
        TextView val = text(c, fmt.format(value), 15, RED);
        val.setTypeface(Typeface.MONOSPACE);
        head.addView(val, wrap());
        parent.addView(head, fill());
        SeekBar sb = new SeekBar(c);
        sb.setMin(min);
        sb.setMax(max);
        sb.setProgress(Math.max(min, Math.min(max, value)));
        sb.setProgressTintList(ColorStateList.valueOf(RED));
        sb.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF3A3A3A));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                val.setText(fmt.format(p));
                if (l != null) l.onChange(p);
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        parent.addView(sb, fill());
        return sb;
    }

    public static EditText input(Context c, String hint, String value, boolean number) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(TEXT);
        e.setHintTextColor(0xFF5A5A5A);
        e.setTextSize(16);
        e.setSingleLine(true);
        e.setBackgroundTintList(ColorStateList.valueOf(LINE));
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER);
        return e;
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1));
        lp.topMargin = dp(c, 8);
        lp.bottomMargin = dp(c, 8);
        v.setLayoutParams(lp);
        return v;
    }

    /** Auswahl-Knopf (zeigt den aktuellen Wert, oeffnet beim Tippen eine Liste). */
    public static TextView chooser(Context c, String value) {
        TextView t = new TextView(c);
        t.setText(value + "  ▾");
        t.setTextColor(TEXT);
        t.setTextSize(16);
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xFF1E1E1E);
        g.setCornerRadius(dp(c, 12));
        g.setStroke(dp(c, 1), LINE);
        t.setBackground(g);
        int p = dp(c, 12);
        t.setPadding(p, p, p, p);
        return t;
    }
}
