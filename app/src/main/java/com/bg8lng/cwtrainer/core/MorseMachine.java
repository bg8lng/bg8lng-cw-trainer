package com.bg8lng.cwtrainer.core;

import java.util.Map;
import java.util.Random;

/**
 * Adaptive character selection inspired by LCWO's Morse Machine.
 *
 * <p>Every character carries a "badness" weight. Selection probability is
 * proportional to {@code badness^2}, so difficult characters appear more
 * often. A clean correct answer reduces the weight by 10%; mistakes and skips
 * raise it slightly.</p>
 */
public final class MorseMachine {

    public static final int INITIAL_BADNESS = 100;
    public static final int MIN_BADNESS = 10;
    public static final int MAX_BADNESS = 100;

    private MorseMachine() {
    }

    public static int badnessOf(Map<Character, Integer> badness, char c) {
        Integer v = badness.get(c);
        if (v == null) return INITIAL_BADNESS;
        return Math.max(0, Math.min(120, v));
    }

    /** Choose a character with probability proportional to badness squared. */
    public static char pickNext(String activeChars, Map<Character, Integer> badness, Random random) {
        if (activeChars == null || activeChars.isEmpty()) return '?';
        double total = 0;
        double[] weights = new double[activeChars.length()];
        for (int i = 0; i < activeChars.length(); i++) {
            double b = Math.max(1, badnessOf(badness, activeChars.charAt(i)));
            weights[i] = b * b;
            total += weights[i];
        }
        if (total <= 0) return activeChars.charAt(random.nextInt(activeChars.length()));
        double r = random.nextDouble() * total;
        for (int i = 0; i < activeChars.length(); i++) {
            r -= weights[i];
            if (r < 0) return activeChars.charAt(i);
        }
        return activeChars.charAt(activeChars.length() - 1);
    }

    public static int afterCorrect(int badness, boolean hadError) {
        if (hadError) {
            return Math.max(MIN_BADNESS, badness - 2);
        }
        if (badness <= MIN_BADNESS) return badness;
        return Math.max(MIN_BADNESS, (int) Math.floor(badness * 0.9));
    }

    public static int afterWrong(int badness) {
        return Math.min(MAX_BADNESS, badness + 3);
    }

    public static int afterSkip(int badness) {
        return Math.min(MAX_BADNESS, badness + 5);
    }

    /** 0..100, where 100 means the character is fully mastered. */
    public static int masteryPercent(int badness) {
        return Math.max(0, Math.min(100, 100 - badness));
    }
}
