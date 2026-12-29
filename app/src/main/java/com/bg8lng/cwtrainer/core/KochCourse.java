package com.bg8lng.cwtrainer.core;

import java.util.Random;

/** Koch course helpers for the 40 LCWO-style lessons. */
public final class KochCourse {

    public static final int TOTAL_LESSONS = 40;
    public static final int PASS_PERCENT = 90;
    public static final int GROUP_LENGTH = 5;

    private KochCourse() {
    }

    public static int clampLesson(int lesson) {
        return Math.max(1, Math.min(TOTAL_LESSONS, lesson));
    }

    /** All characters introduced up to and including the given lesson. */
    public static String activeChars(int lesson) {
        int l = clampLesson(lesson);
        int count = l == 1 ? 2 : Math.min(MorseTable.KOCH_ORDER.length(), l + 1);
        return MorseTable.KOCH_ORDER.substring(0, count);
    }

    /** Characters newly introduced in the given lesson. */
    public static String newChars(int lesson) {
        int l = clampLesson(lesson);
        if (l == 1) return "K M";
        return String.valueOf(MorseTable.KOCH_ORDER.charAt(Math.min(l, MorseTable.KOCH_ORDER.length() - 1)));
    }

    /** Friendly spelling of the lesson's characters, e.g. "K M U". */
    public static String spacedChars(String chars) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < chars.length(); i++) {
            if (i > 0) sb.append(' ');
            sb.append(chars.charAt(i));
        }
        return sb.toString();
    }

    public static boolean isPass(double accuracyPct) {
        return accuracyPct >= PASS_PERCENT;
    }

    /**
     * Generates a Koch lesson session: random groups of five characters drawn
     * from all characters the student has learned so far.
     */
    public static String generateSession(int lesson, int durationMinutes, CwSettings settings, Random random) {
        int safeMinutes = Math.max(1, durationMinutes);
        return GroupGenerator.groupsForDuration(activeChars(lesson), GROUP_LENGTH,
                safeMinutes * 60, settings, random);
    }
}
