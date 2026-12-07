package de.stockrahm.glyphstudio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

import java.util.List;

/** Vereinfachte Vorschau der Glyphs des Phone (3a): drei Bogen-Segmente um die Kamera. */
public class GlyphPreviewView extends View {

    private final Paint led = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);

    private List<Effects.Frame> frames;
    private int pos = 0;
    private int[] current = new int[Effects.LED_COUNT];
    private boolean loop = true;

    // Winkel (Grad, im Uhrzeigersinn ab 3 Uhr) fuer jedes LED
    private final float[] angle = new float[Effects.LED_COUNT];

    private final Runnable step = new Runnable() {
        @Override
        public void run() {
            if (frames == null || frames.isEmpty()) return;
            if (pos >= frames.size()) {
                if (!loop) return;
                pos = 0;
                current = new int[Effects.LED_COUNT];
                invalidate();
                postDelayed(this, 700);
                return;
            }
            Effects.Frame f = frames.get(pos++);
            current = f.v;
            invalidate();
            postDelayed(this, Math.max(16, f.ms));
        }
    };

    public GlyphPreviewView(Context c) {
        super(c);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(0xFF2A2A2A);
        text.setColor(0xFF6E6E6E);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(android.graphics.Typeface.MONOSPACE);
        place(Effects.IDX_A, 240, 130);   // A1 oben -> A11 unten (linke Seite)
        place(Effects.IDX_C, 118, -32);   // C1 unten links -> C20 oben rechts
        place(Effects.IDX_B, -48, -102);  // B1 unten rechts -> B5 oben links
    }

    private void place(int[] idx, float from, float to) {
        for (int i = 0; i < idx.length; i++) {
            float t = idx.length == 1 ? 0 : (float) i / (idx.length - 1);
            angle[idx[i]] = from + (to - from) * t;
        }
    }

    public void setFrames(List<Effects.Frame> f, boolean loop) {
        removeCallbacks(step);
        this.frames = f;
        this.loop = loop;
        this.pos = 0;
        current = new int[Effects.LED_COUNT];
        invalidate();
        if (isAttachedToWindow()) post(step);
    }

    public void showStatic(int[] v) {
        removeCallbacks(step);
        frames = null;
        current = v;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (frames != null) post(step);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(step);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, (int) (width * 0.72f));
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float r = Math.min(w, h) * 0.36f;
        float dot = Math.max(3f, r / 14f);

        ring.setStrokeWidth(dot * 0.6f);
        c.drawCircle(cx, cy, r * 0.55f, ring);
        text.setTextSize(dot * 2.2f);
        c.drawText("A", cx - r * 1.28f, cy + dot, text);
        c.drawText("C", cx + r * 0.2f, cy + r * 1.32f, text);
        c.drawText("B", cx + r * 0.45f, cy - r * 1.18f, text);

        for (int i = 0; i < Effects.LED_COUNT; i++) {
            double a = Math.toRadians(angle[i]);
            float x = cx + (float) Math.cos(a) * r;
            float y = cy + (float) Math.sin(a) * r;
            int v = i < current.length ? current[i] : 0;
            float b = Math.min(1f, v / (float) Effects.MAX);
            if (b > 0) {
                glow.setColor(Color.argb((int) (70 * b), 255, 255, 255));
                c.drawCircle(x, y, dot * 2.4f, glow);
                int g = 60 + (int) (195 * b);
                led.setColor(Color.rgb(g, g, g));
            } else {
                led.setColor(0xFF242424);
            }
            c.drawCircle(x, y, dot, led);
        }
    }
}
