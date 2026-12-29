package com.bg8lng.cwtrainer.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Detailed, immutable result of comparing sent text with received text. */
public final class CopyResult {

    public final String sent;
    public final String received;
    public final String alignedSent;
    public final String alignedReceived;
    public final boolean[] sentErrors;
    public final boolean[] receivedErrors;
    public final int sentChars;
    public final int receivedChars;
    public final int matches;
    public final int substitutions;
    public final int deletions;
    public final int insertions;
    public final int errors;
    public final int groups;
    public final int perfectGroups;
    public final int[] groupErrors;
    public final double accuracyPct;
    public final double durationSec;
    public final double realWpm;
    public final double realCpm;
    public final Map<Character, int[]> charDelta;

    CopyResult(String sent, String received, String alignedSent, String alignedReceived,
               boolean[] sentErrors, boolean[] receivedErrors, int sentChars, int receivedChars,
               int matches, int substitutions, int deletions, int insertions, int[] groupErrors,
               double accuracyPct, double durationSec, double realWpm, double realCpm,
               Map<Character, int[]> charDelta) {
        this.sent = sent;
        this.received = received;
        this.alignedSent = alignedSent;
        this.alignedReceived = alignedReceived;
        this.sentErrors = sentErrors;
        this.receivedErrors = receivedErrors;
        this.sentChars = sentChars;
        this.receivedChars = receivedChars;
        this.matches = matches;
        this.substitutions = substitutions;
        this.deletions = deletions;
        this.insertions = insertions;
        this.errors = substitutions + deletions + insertions;
        this.groups = groupErrors.length;
        int perfect = 0;
        for (int e : groupErrors) {
            if (e == 0) perfect++;
        }
        this.perfectGroups = perfect;
        this.groupErrors = groupErrors;
        this.accuracyPct = accuracyPct;
        this.durationSec = durationSec;
        this.realWpm = realWpm;
        this.realCpm = realCpm;
        this.charDelta = Collections.unmodifiableMap(charDelta);
    }

    public boolean isExact() {
        return errors == 0 && sentChars == receivedChars;
    }

    public static Map<Character, int[]> emptyDelta() {
        return new LinkedHashMap<>();
    }
}
