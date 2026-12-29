package com.bg8lng.cwtrainer.core;

import java.util.Random;

/** Random group / call generator used by Koch lessons, code groups and drills. */
public final class GroupGenerator {

    public static final int GROUP_LENGTH = 5;
    public static final String MODE_LETTERS = "letters";
    public static final String MODE_FIGURES = "figures";
    public static final String MODE_MIXED = "mixed";
    public static final String MODE_CUSTOM = "custom";

    private GroupGenerator() {
    }

    public static String charsetFor(String mode, String custom) {
        if (MODE_FIGURES.equals(mode)) return MorseTable.FIGURES;
        if (MODE_MIXED.equals(mode)) return MorseTable.LETTERS + MorseTable.FIGURES;
        if (MODE_CUSTOM.equals(mode)) return MorseTable.filterSupportedChars(custom);
        return MorseTable.LETTERS;
    }

    public static String randomGroup(String charset, int length, Random random) {
        if (charset == null || charset.isEmpty() || length <= 0) return "";
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(charset.charAt(random.nextInt(charset.length())));
        }
        return sb.toString();
    }

    public static String randomGroups(String charset, int length, int groupCount, Random random) {
        StringBuilder sb = new StringBuilder();
        for (int g = 0; g < groupCount; g++) {
            if (g > 0) sb.append(' ');
            sb.append(randomGroup(charset, length, random));
        }
        return sb.toString();
    }

    /**
     * Generates complete groups until the planned session duration is reached.
     * The final group is never cut in half; the session may therefore be a
     * little longer than requested (like LCWO's timed lessons).
     */
    public static String groupsForDuration(String charset, int length, int targetSeconds,
                                           CwSettings settings, Random random) {
        if (charset == null || charset.isEmpty() || length <= 0) return "";
        CwSettings s = settings == null ? CwSettings.defaults() : settings;
        long targetMs = Math.max(1, targetSeconds) * 1000L;

        double dot = 1200.0 / s.getWpm();
        double spacing = MorseTimeline.spacingUnitMs(s.getWpm(), s.getEffWpm());
        double charGap = 3.0 * spacing;
        double wordGap = 7.0 * spacing;
        double avgUnits = averageCharacterUnits(charset);
        double avgGroupMs = Math.max(1.0, length * avgUnits * dot + (length - 1) * charGap);
        int count = (int) Math.ceil((targetMs + wordGap) / (avgGroupMs + wordGap));
        if (count < 1) count = 1;

        String text = randomGroups(charset, length, count, random);
        MorseTimeline timeline = MorseTimeline.build(text, s, 0);
        int guard = 0;
        while (timeline.getSequenceMs() < targetMs && guard++ < 20) {
            long missing = targetMs - timeline.getSequenceMs();
            int extra = (int) Math.ceil((missing + wordGap) / (avgGroupMs + wordGap)) + 1;
            count += Math.max(1, extra);
            text = randomGroups(charset, length, count, random);
            timeline = MorseTimeline.build(text, s, 0);
        }
        // Do not send a half group just because the estimate was a bit long.
        while (count > 1) {
            int lastSpace = text.lastIndexOf(' ');
            if (lastSpace <= 0) break;
            String shorter = text.substring(0, lastSpace);
            MorseTimeline shorterTimeline = MorseTimeline.build(shorter, s, 0);
            if (shorterTimeline.getSequenceMs() >= targetMs) {
                text = shorter;
                count--;
                timeline = shorterTimeline;
            } else {
                break;
            }
        }
        return text;
    }

    /**
     * Average number of dit-units a character occupies, including the 1-unit
     * gap between its own elements (but not the gap after the character).
     */
    private static double averageCharacterUnits(String charset) {
        double sum = 0;
        for (int i = 0; i < charset.length(); i++) {
            String pattern = MorseTable.pattern(charset.charAt(i));
            if (pattern == null) continue;
            double units = 0;
            for (int j = 0; j < pattern.length(); j++) {
                units += pattern.charAt(j) == '.' ? 1 : 3;
                if (j < pattern.length() - 1) units += 1;
            }
            sum += units;
        }
        return Math.max(1.0, sum / Math.max(1, charset.length()));
    }
}
