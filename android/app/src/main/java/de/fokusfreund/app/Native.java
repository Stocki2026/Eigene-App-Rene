package de.fokusfreund.app;

import android.content.Context;
import android.os.VibrationEffect;
import android.os.Vibrator;

final class Native {
    private Native() {}

    static void vibrate(Context c, long[] pattern) {
        try {
            Vibrator v = c.getSystemService(Vibrator.class);
            if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createWaveform(pattern, -1));
        } catch (Exception ignored) { }
    }
}
