package com.bg8lng.cwtrainer.audio;

/** Optional listening effects applied while synthesizing CW playback. */
public final class MorsePlaybackOptions {

    public static final MorsePlaybackOptions DRY = new MorsePlaybackOptions(false, false);

    private final boolean backgroundNoise;
    private final boolean randomFading;

    public MorsePlaybackOptions(boolean backgroundNoise, boolean randomFading) {
        this.backgroundNoise = backgroundNoise;
        this.randomFading = randomFading;
    }

    public boolean isBackgroundNoise() {
        return backgroundNoise;
    }

    public boolean isRandomFading() {
        return randomFading;
    }

    public boolean hasEffects() {
        return backgroundNoise || randomFading;
    }
}
