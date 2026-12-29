package com.bg8lng.cwtrainer.util;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** Tiny vibration helper; callers decide whether haptics are enabled. */
public final class Haptics {

    private Haptics() {
    }

    public static void tap(Context context) {
        vibrate(context, VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE));
    }

    public static void success(Context context) {
        vibrate(context, VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE));
    }

    public static void error(Context context) {
        vibrate(context, VibrationEffect.createWaveform(new long[]{0, 30, 40, 55}, -1));
    }

    private static void vibrate(Context context, VibrationEffect effect) {
        if (context == null) return;
        try {
            Vibrator vibrator = (Vibrator) context.getApplicationContext()
                    .getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator == null || !vibrator.hasVibrator()) return;
            vibrator.vibrate(effect);
        } catch (Exception ignored) {
        }
    }
}
