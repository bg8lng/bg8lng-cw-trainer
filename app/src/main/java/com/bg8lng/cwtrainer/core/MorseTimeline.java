package com.bg8lng.cwtrainer.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Converts text into a precisely timed list of tone segments.
 *
 * <p>Timing rules:</p>
 * <ul>
 *     <li>dit = 1.2 / characterWpm seconds, dah = 3 dits;</li>
 *     <li>elements inside a character are separated by one dit;</li>
 *     <li>characters are separated by 3 spacing units and words by 7 spacing
 *     units. When Farnsworth is active the spacing unit is stretched using
 *     the same empirical formula as LCWO/jscwlib:
 *     {@code unit = (1.2 / effWpm) * (2.5 - 1.5 / (charWpm / effWpm)^1.25)}.</li>
 * </ul>
 */
public final class MorseTimeline {

    public static final int DEFAULT_LEAD_IN_MS = 1500;

    public static final class Tone {
        public final long startMs;
        public final long endMs;

        Tone(long startMs, long endMs) {
            this.startMs = startMs;
            this.endMs = endMs;
        }

        public long lengthMs() {
            return endMs - startMs;
        }
    }

    public static final class CharEvent {
        public final char ch;
        public final long startMs;
        public final long endMs;

        CharEvent(char ch, long startMs, long endMs) {
            this.ch = ch;
            this.startMs = startMs;
            this.endMs = endMs;
        }
    }

    private final String text;
    private final List<Tone> tones;
    private final List<CharEvent> chars;
    private final int leadInMs;
    private final long totalMs;
    private final long sequenceMs;
    private final int toneHz;
    private final int volumePercent;
    private final CwSettings settings;

    private MorseTimeline(String text, List<Tone> tones, List<CharEvent> chars, int leadInMs,
                          long totalMs, long sequenceMs, int toneHz, int volumePercent, CwSettings settings) {
        this.text = text;
        this.tones = Collections.unmodifiableList(tones);
        this.chars = Collections.unmodifiableList(chars);
        this.leadInMs = leadInMs;
        this.totalMs = totalMs;
        this.sequenceMs = sequenceMs;
        this.toneHz = toneHz;
        this.volumePercent = volumePercent;
        this.settings = settings;
    }

    public static MorseTimeline build(String rawText, CwSettings settings, int leadInMs) {
        CwSettings s = settings == null ? CwSettings.defaults() : settings;
        int safeLeadIn = Math.max(0, leadInMs);
        MorseTable.Prepared prepared = MorseTable.prepareForSending(rawText);
        String text = prepared.text;
        List<Tone> tones = new ArrayList<>();
        List<CharEvent> chars = new ArrayList<>();

        if (text.isEmpty()) {
            return new MorseTimeline(text, tones, chars, safeLeadIn, safeLeadIn, 0,
                    s.getToneHz(), s.getVolumePercent(), s);
        }

        double dot = 1200.0 / s.getWpm();
        double spacing = spacingUnitMs(s.getWpm(), s.getEffWpm());
        double charGap = 3.0 * spacing;
        double wordGap = 7.0 * spacing;

        double cursor = safeLeadIn;
        boolean firstChar = true;
        int i = 0;
        while (i < text.length()) {
            // skip spaces
            while (i < text.length() && text.charAt(i) == ' ') i++;
            int wordStart = i;
            while (i < text.length() && text.charAt(i) != ' ') i++;
            int wordEnd = i;

            for (int k = wordStart; k < wordEnd; k++) {
                char c = text.charAt(k);
                String pattern = MorseTable.pattern(c);
                if (pattern == null) continue;
                if (!firstChar) {
                    boolean firstCharOfWord = k == wordStart;
                    cursor += firstCharOfWord ? wordGap : charGap;
                }
                double charStart = cursor;
                for (int e = 0; e < pattern.length(); e++) {
                    double len = pattern.charAt(e) == '.' ? dot : 3.0 * dot;
                    long start = Math.round(cursor);
                    cursor += len;
                    long end = Math.round(cursor);
                    tones.add(new Tone(start, Math.max(start + 1, end)));
                    if (e < pattern.length() - 1) {
                        cursor += dot;
                    }
                }
                chars.add(new CharEvent(c, Math.round(charStart), Math.round(cursor)));
                firstChar = false;
            }
        }

        long total = Math.max(0, Math.round(cursor));
        long sequence = Math.max(0, total - safeLeadIn);
        return new MorseTimeline(text, tones, chars, safeLeadIn, total, sequence,
                s.getToneHz(), s.getVolumePercent(), s);
    }

    /**
     * Length of one Farnsworth spacing unit in milliseconds.
     */
    public static double spacingUnitMs(int charWpm, int effWpm) {
        double c = CwSettings.clamp(charWpm, CwSettings.MIN_WPM, CwSettings.MAX_WPM);
        double e = effWpm <= 0 ? c : CwSettings.clamp(effWpm, CwSettings.MIN_WPM, CwSettings.MAX_WPM);
        double dot = 1200.0 / c;
        if (e >= c) return dot;
        double effDot = 1200.0 / e;
        double stretch = 2.5 - 1.5 / Math.pow(c / e, 1.25);
        return effDot * stretch;
    }

    public static double characterGapMs(int charWpm, int effWpm) {
        return 3.0 * spacingUnitMs(charWpm, effWpm);
    }

    public static double wordGapMs(int charWpm, int effWpm) {
        return 7.0 * spacingUnitMs(charWpm, effWpm);
    }

    public String getText() {
        return text;
    }

    public List<Tone> getTones() {
        return tones;
    }

    public List<CharEvent> getChars() {
        return chars;
    }

    public int getLeadInMs() {
        return leadInMs;
    }

    /** Total playback duration including lead-in. */
    public long getTotalMs() {
        return totalMs;
    }

    /** Duration of the actual Morse sequence, excluding lead-in. */
    public long getSequenceMs() {
        return sequenceMs;
    }

    public int getToneHz() {
        return toneHz;
    }

    public int getVolumePercent() {
        return volumePercent;
    }

    public CwSettings getSettings() {
        return settings;
    }

    public boolean isEmpty() {
        return tones.isEmpty();
    }

    public String encodeMorse() {
        return MorseTable.encodeText(text);
    }

    /** Index of the character being sent at the given playback time, or -1. */
    public int characterIndexAt(long playbackMs) {
        int lo = 0;
        int hi = chars.size() - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            CharEvent ev = chars.get(mid);
            if (playbackMs < ev.startMs) {
                hi = mid - 1;
            } else if (playbackMs > ev.endMs) {
                lo = mid + 1;
            } else {
                return mid;
            }
        }
        return -1;
    }
}
