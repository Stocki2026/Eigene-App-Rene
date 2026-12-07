package de.stockrahm.glyphstudio;

import android.content.ComponentName;
import android.content.Context;
import android.util.Log;

import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphFrame;
import com.nothing.ketchum.GlyphManager;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Verbindung zu den Glyph-LEDs. Spielt Muster nacheinander ab und zeigt
 * danach wieder den Dauerzustand (z. B. Ladebalken oder Timer) an.
 */
public final class GlyphController {

    private static final String TAG = "GlyphStudio";
    private static GlyphController instance;

    private final Context app;
    private GlyphManager gm;
    private volatile boolean connected = false;
    private volatile boolean connecting = false;
    private volatile String lastError = "";
    private final String device;

    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final AtomicInteger generation = new AtomicInteger();
    private volatile boolean playing = false;
    private volatile List<Effects.Frame> pending = null;

    private volatile int ambientPct = -1;
    private volatile int ambientBright = 40;

    public static synchronized GlyphController get(Context c) {
        if (instance == null) instance = new GlyphController(c.getApplicationContext());
        return instance;
    }

    private GlyphController(Context app) {
        this.app = app;
        String d = Glyph.DEVICE_24111;
        try {
            if (Common.is24111()) d = Glyph.DEVICE_24111;
            else if (Common.is23111()) d = Glyph.DEVICE_23111;
            else if (Common.is23113()) d = Glyph.DEVICE_23113;
            else if (Common.is22111()) d = Glyph.DEVICE_22111;
            else if (Common.is20111()) d = Glyph.DEVICE_20111;
        } catch (Throwable t) {
            Log.w(TAG, "Geraeteerkennung fehlgeschlagen", t);
        }
        device = d;
    }

    public boolean isSupportedDevice() {
        try {
            return Common.is24111();
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public String status() {
        if (connected) return "Verbunden";
        if (connecting) return "Verbinde …";
        return lastError.isEmpty() ? "Nicht verbunden" : "Fehler: " + lastError;
    }

    public synchronized void connect() {
        if (connected || connecting) return;
        connecting = true;
        try {
            if (gm == null) gm = GlyphManager.getInstance(app);
            gm.init(new GlyphManager.Callback() {
                @Override
                public void onServiceConnected(ComponentName componentName) {
                    try {
                        boolean ok = gm.register(device);
                        if (!ok) Log.w(TAG, "register() lieferte false");
                        gm.openSession();
                        connected = true;
                        lastError = "";
                        Log.i(TAG, "Glyph verbunden");
                    } catch (Throwable t) {
                        lastError = String.valueOf(t.getMessage());
                        Log.e(TAG, "openSession fehlgeschlagen", t);
                    } finally {
                        connecting = false;
                    }
                    List<Effects.Frame> p = pending;
                    pending = null;
                    if (p != null) play(p);
                    else showAmbientIfIdle();
                }

                @Override
                public void onServiceDisconnected(ComponentName componentName) {
                    connected = false;
                    connecting = false;
                    try {
                        gm.closeSession();
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable t) {
            connecting = false;
            lastError = String.valueOf(t.getMessage());
            Log.e(TAG, "init fehlgeschlagen", t);
        }
    }

    public synchronized void disconnect() {
        generation.incrementAndGet();
        if (gm == null) return;
        try {
            gm.turnOff();
            gm.closeSession();
        } catch (Throwable ignored) {
        }
        try {
            gm.unInit();
        } catch (Throwable ignored) {
        }
        connected = false;
        connecting = false;
    }

    /** Spielt ein Muster ab. Ein laufendes Muster wird abgebrochen. */
    public void play(final List<Effects.Frame> frames) {
        if (!connected) {
            pending = frames;
            connect();
            return;
        }
        final int my = generation.incrementAndGet();
        exec.execute(() -> {
            playing = true;
            try {
                for (Effects.Frame f : frames) {
                    if (generation.get() != my) return;
                    show(f.v);
                    if (f.ms > 0) Thread.sleep(f.ms);
                }
            } catch (InterruptedException ignored) {
            } finally {
                if (generation.get() == my) {
                    playing = false;
                    showAmbient();
                }
            }
        });
    }

    public void play(Rule r) {
        play(Effects.build(r));
    }

    public void stop() {
        generation.incrementAndGet();
        playing = false;
        exec.execute(this::showAmbient);
    }

    /** Dauerhafte Anzeige auf dem C-Streifen, -1 = aus. */
    public void setAmbient(int pct, int brightPct) {
        if (pct == ambientPct && brightPct == ambientBright) return;
        ambientPct = pct;
        ambientBright = brightPct;
        if (!connected && pct >= 0) connect();
        showAmbientIfIdle();
    }

    private void showAmbientIfIdle() {
        if (!playing) exec.execute(() -> {
            if (!playing) showAmbient();
        });
    }

    private void showAmbient() {
        if (ambientPct >= 0) show(Effects.progress(ambientPct, ambientBright));
        else show(new int[Effects.LED_COUNT]);
    }

    private void show(int[] v) {
        if (!connected || gm == null) return;
        try {
            boolean any = false;
            GlyphFrame.Builder b = new GlyphFrame.Builder(device);
            for (int i = 0; i < v.length; i++) {
                if (v[i] > 0) {
                    b.buildChannel(i, v[i]);
                    any = true;
                }
            }
            if (any) gm.toggle(b.build());
            else gm.turnOff();
        } catch (Throwable t) {
            lastError = String.valueOf(t.getMessage());
            Log.e(TAG, "Anzeige fehlgeschlagen", t);
        }
    }
}
