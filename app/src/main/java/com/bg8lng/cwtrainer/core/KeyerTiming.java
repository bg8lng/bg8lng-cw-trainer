package com.bg8lng.cwtrainer.core;

/**
 * CW element timing for the on-screen keyer. A dit is one unit, a dah is three
 * units, and the boundary between a short and a long press is two units at the
 * currently selected character speed.
 */
public final class KeyerTiming {

    private KeyerTiming() {
    }

    public static double dotMs(int wpm) {
        return 1200.0 / Math.max(1, wpm);
    }

    public static double dashMs(int wpm) {
        return dotMs(wpm) * 3.0;
    }

    public static double dashThresholdMs(int wpm) {
        return dotMs(wpm) * 2.0;
    }

    public static double elementMs(int wpm, char element) {
        return element == '-' ? dashMs(wpm) : dotMs(wpm);
    }
}
