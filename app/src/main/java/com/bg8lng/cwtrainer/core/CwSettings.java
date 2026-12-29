package com.bg8lng.cwtrainer.core;

/**
 * Immutable snapshot of the CW sending parameters used by the whole app.
 *
 * <p>Character speed ({@code wpm}) controls the length of dits and dahs.
 * Effective speed ({@code effWpm}) controls the spacing between characters and
 * words (Farnsworth timing). When the effective speed equals the character
 * speed, standard PARIS spacing is used.</p>
 */
public final class CwSettings {

    public static final int MIN_WPM = 5;
    public static final int MAX_WPM = 50;
    public static final int MIN_TONE_HZ = 300;
    public static final int MAX_TONE_HZ = 1200;
    public static final int MIN_VOLUME = 0;
    public static final int MAX_VOLUME = 100;

    public static final int DEFAULT_WPM = 20;
    public static final int DEFAULT_EFF_WPM = 15;
    public static final int DEFAULT_TONE_HZ = 800;
    public static final int DEFAULT_VOLUME = 80;

    private final int wpm;
    private final int effWpm;
    private final int toneHz;
    private final int volumePercent;

    public CwSettings(int wpm, int effWpm, int toneHz, int volumePercent) {
        this.wpm = clamp(wpm, MIN_WPM, MAX_WPM);
        int effective = effWpm <= 0 ? this.wpm : clamp(effWpm, MIN_WPM, MAX_WPM);
        this.effWpm = Math.min(effective, this.wpm);
        this.toneHz = clamp(toneHz, MIN_TONE_HZ, MAX_TONE_HZ);
        this.volumePercent = clamp(volumePercent, MIN_VOLUME, MAX_VOLUME);
    }

    public static CwSettings defaults() {
        return new CwSettings(DEFAULT_WPM, DEFAULT_EFF_WPM, DEFAULT_TONE_HZ, DEFAULT_VOLUME);
    }

    public int getWpm() {
        return wpm;
    }

    public int getEffWpm() {
        return effWpm;
    }

    public int getToneHz() {
        return toneHz;
    }

    public int getVolumePercent() {
        return volumePercent;
    }

    public float getVolume() {
        return volumePercent / 100f;
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CwSettings)) return false;
        CwSettings that = (CwSettings) o;
        return wpm == that.wpm
                && effWpm == that.effWpm
                && toneHz == that.toneHz
                && volumePercent == that.volumePercent;
    }

    @Override
    public int hashCode() {
        int result = wpm;
        result = 31 * result + effWpm;
        result = 31 * result + toneHz;
        result = 31 * result + volumePercent;
        return result;
    }
}
