package de.stockrahm.glyphstudio;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Erzeugt Leuchtmuster als Folge von Einzelbildern.
 * Wird sowohl fuer die echten Glyphs als auch fuer die Vorschau in der App benutzt.
 *
 * LED-Belegung Nothing Phone (3a) / (3a) Pro (laut Glyph Developer Kit):
 *   C1-C20 = Index 0-19  (C1 unten links, C20 oben rechts)
 *   A1-A11 = Index 20-30 (A1 oben, A11 unten)
 *   B1-B5  = Index 31-35 (B1 unten rechts, B5 oben links)
 */
public final class Effects {

    public static final int LED_COUNT = 36;
    public static final int MAX = 4000;

    public static final int[] IDX_A = range(20, 30);
    public static final int[] IDX_B = range(31, 35);
    public static final int[] IDX_C = range(0, 19);

    public static final String SOLID = "SOLID";
    public static final String BLINK = "BLINK";
    public static final String DOUBLE = "DOUBLE";
    public static final String BREATHE = "BREATHE";
    public static final String CHASE = "CHASE";
    public static final String COMET = "COMET";
    public static final String BOUNCE = "BOUNCE";
    public static final String FILL = "FILL";
    public static final String WAVE = "WAVE";
    public static final String SPARKLE = "SPARKLE";
    public static final String HEARTBEAT = "HEARTBEAT";
    public static final String ALARM = "ALARM";
    public static final String SOS = "SOS";

    public static final String[] ALL = {
            BLINK, DOUBLE, BREATHE, SOLID, CHASE, COMET, BOUNCE, FILL, WAVE,
            SPARKLE, HEARTBEAT, ALARM, SOS
    };
    public static final String[] LABELS = {
            "Blinken", "Doppelblitz", "Atmen", "Dauerlicht", "Lauflicht", "Komet",
            "Ping-Pong", "Auffüllen", "Welle (Zone für Zone)", "Funkeln", "Herzschlag",
            "Alarm (Wechselblitz)", "SOS (Morse)"
    };

    public static final class Frame {
        public final int[] v;
        public final int ms;

        Frame(int[] v, int ms) {
            this.v = v;
            this.ms = ms;
        }
    }

    private Effects() {
    }

    public static String label(String e) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i].equals(e)) return LABELS[i];
        return e;
    }

    public static int index(String e) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i].equals(e)) return i;
        return 0;
    }

    static int[] range(int from, int to) {
        int[] r = new int[to - from + 1];
        for (int i = 0; i < r.length; i++) r[i] = from + i;
        return r;
    }

    /** LEDs der gewaehlten Zonen als durchgehender Ring: A (oben->unten), C (links->rechts), B. */
    public static int[] order(int zones) {
        List<Integer> l = new ArrayList<>();
        if ((zones & Rule.ZONE_A) != 0) for (int i : IDX_A) l.add(i);
        if ((zones & Rule.ZONE_C) != 0) for (int i : IDX_C) l.add(i);
        if ((zones & Rule.ZONE_B) != 0) for (int i : IDX_B) l.add(i);
        int[] r = new int[l.size()];
        for (int i = 0; i < r.length; i++) r[i] = l.get(i);
        return r;
    }

    static int[] zoneIdx(int zone) {
        if (zone == Rule.ZONE_A) return IDX_A;
        if (zone == Rule.ZONE_B) return IDX_B;
        return IDX_C;
    }

    static int[] blank() {
        return new int[LED_COUNT];
    }

    static int[] lit(int[] idx, int val) {
        int[] v = blank();
        for (int i : idx) v[i] = val;
        return v;
    }

    static int clampMs(int ms) {
        return Math.max(20, ms);
    }

    public static List<Frame> build(Rule r) {
        return build(r.effect, r.zones, r.repeats, r.speed, r.brightness);
    }

    public static List<Frame> build(String effect, int zones, int repeats, int speed, int brightPct) {
        List<Frame> f = new ArrayList<>();
        if (zones == 0) zones = Rule.ZONE_ALL;
        repeats = Math.max(1, Math.min(repeats, 100));
        speed = Math.max(60, Math.min(speed, 10000));
        int val = Math.max(1, MAX * Math.max(1, Math.min(brightPct, 100)) / 100);
        int[] idx = order(zones);
        int n = idx.length;

        switch (effect) {
            case SOLID:
                f.add(new Frame(lit(idx, val), clampMs(speed * repeats)));
                break;

            case DOUBLE:
                for (int r = 0; r < repeats; r++) {
                    f.add(new Frame(lit(idx, val), clampMs(speed / 6)));
                    f.add(new Frame(blank(), clampMs(speed / 6)));
                    f.add(new Frame(lit(idx, val), clampMs(speed / 6)));
                    f.add(new Frame(blank(), clampMs(speed)));
                }
                break;

            case BREATHE: {
                int steps = 16;
                int stepMs = clampMs(speed / (steps * 2));
                for (int r = 0; r < repeats; r++) {
                    for (int s = 1; s <= steps; s++) f.add(new Frame(lit(idx, ease(val, s, steps)), stepMs));
                    for (int s = steps - 1; s >= 0; s--) f.add(new Frame(lit(idx, ease(val, s, steps)), stepMs));
                }
                break;
            }

            case CHASE: {
                int stepMs = clampMs(speed / Math.max(1, n));
                for (int r = 0; r < repeats; r++)
                    for (int i = 0; i < n; i++) {
                        int[] v = blank();
                        for (int k = 0; k < 3; k++) v[idx[(i + k) % n]] = val;
                        f.add(new Frame(v, stepMs));
                    }
                break;
            }

            case COMET: {
                int stepMs = clampMs(speed / Math.max(1, n));
                int tail = 6;
                for (int r = 0; r < repeats; r++)
                    for (int i = 0; i < n; i++) {
                        int[] v = blank();
                        for (int k = 0; k < tail; k++) {
                            int p = i - k;
                            if (p < 0) p += n;
                            v[idx[p]] = Math.max(v[idx[p]], val * (tail - k) / tail);
                        }
                        f.add(new Frame(v, stepMs));
                    }
                break;
            }

            case BOUNCE: {
                int stepMs = clampMs(speed / Math.max(1, 2 * n));
                for (int r = 0; r < repeats; r++) {
                    for (int i = 0; i < n; i++) f.add(new Frame(dot(idx, i, val), stepMs));
                    for (int i = n - 2; i > 0; i--) f.add(new Frame(dot(idx, i, val), stepMs));
                }
                break;
            }

            case FILL: {
                int stepMs = clampMs(speed / Math.max(1, n));
                for (int r = 0; r < repeats; r++) {
                    for (int i = 1; i <= n; i++) {
                        int[] v = blank();
                        for (int k = 0; k < i; k++) v[idx[k]] = val;
                        f.add(new Frame(v, stepMs));
                    }
                    f.add(new Frame(lit(idx, val), clampMs(speed / 3)));
                    f.add(new Frame(blank(), clampMs(speed / 4)));
                }
                break;
            }

            case WAVE: {
                int[] zl = {Rule.ZONE_A, Rule.ZONE_C, Rule.ZONE_B};
                List<int[]> parts = new ArrayList<>();
                for (int z : zl) if ((zones & z) != 0) parts.add(zoneIdx(z));
                int stepMs = clampMs(speed / Math.max(1, parts.size()));
                for (int r = 0; r < repeats; r++)
                    for (int[] p : parts) f.add(new Frame(lit(p, val), stepMs));
                break;
            }

            case SPARKLE: {
                Random rnd = new Random(42);
                int steps = 10;
                int stepMs = clampMs(speed / steps);
                for (int r = 0; r < repeats; r++)
                    for (int s = 0; s < steps; s++) {
                        int[] v = blank();
                        for (int i : idx) if (rnd.nextInt(100) < 30) v[i] = val * (40 + rnd.nextInt(61)) / 100;
                        f.add(new Frame(v, stepMs));
                    }
                break;
            }

            case HEARTBEAT:
                for (int r = 0; r < repeats; r++) {
                    f.add(new Frame(lit(idx, val), clampMs(speed / 7)));
                    f.add(new Frame(blank(), clampMs(speed / 9)));
                    f.add(new Frame(lit(idx, val * 6 / 10), clampMs(speed / 7)));
                    f.add(new Frame(blank(), clampMs(speed)));
                }
                break;

            case ALARM: {
                int half = n / 2;
                int[] first = new int[half];
                int[] second = new int[n - half];
                System.arraycopy(idx, 0, first, 0, half);
                System.arraycopy(idx, half, second, 0, n - half);
                int stepMs = clampMs(speed / 8);
                for (int r = 0; r < repeats; r++)
                    for (int k = 0; k < 4; k++) {
                        f.add(new Frame(lit(first, val), stepMs));
                        f.add(new Frame(lit(second, val), stepMs));
                    }
                break;
            }

            case SOS: {
                int u = clampMs(speed / 6);
                int[] on = lit(idx, val);
                for (int r = 0; r < repeats; r++) {
                    morse(f, on, u, false);
                    morse(f, on, u, true);
                    morse(f, on, u, false);
                    f.add(new Frame(blank(), u * 6));
                }
                break;
            }

            case BLINK:
            default:
                for (int r = 0; r < repeats; r++) {
                    f.add(new Frame(lit(idx, val), clampMs(speed / 2)));
                    f.add(new Frame(blank(), clampMs(speed / 2)));
                }
                break;
        }
        f.add(new Frame(blank(), 0));
        return f;
    }

    private static int[] dot(int[] idx, int i, int val) {
        int[] v = blank();
        v[idx[i]] = val;
        return v;
    }

    private static void morse(List<Frame> f, int[] on, int u, boolean dash) {
        for (int i = 0; i < 3; i++) {
            f.add(new Frame(on, dash ? u * 3 : u));
            f.add(new Frame(blank(), u));
        }
        f.add(new Frame(blank(), u * 2));
    }

    private static int ease(int max, int s, int steps) {
        double x = (double) s / steps;
        double y = (1 - Math.cos(Math.PI * x)) / 2; // weiche Kurve
        return (int) Math.round(max * y);
    }

    /** Fortschrittsbalken auf dem C-Streifen (0-100 %). */
    public static int[] progress(int pct, int brightPct) {
        int[] v = blank();
        int val = Math.max(1, MAX * brightPct / 100);
        int count = Math.round(IDX_C.length * Math.max(0, Math.min(pct, 100)) / 100f);
        if (pct > 0 && count == 0) count = 1;
        for (int i = 0; i < count; i++) v[IDX_C[i]] = val;
        return v;
    }

    public static int totalMs(List<Frame> f) {
        int t = 0;
        for (Frame x : f) t += x.ms;
        return t;
    }
}
