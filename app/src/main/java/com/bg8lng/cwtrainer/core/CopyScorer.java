package com.bg8lng.cwtrainer.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Compares sent and received text. Whitespace is ignored while scoring, which
 * makes the app forgiving on a phone keyboard; the aligned display re-creates
 * group boundaries for readability.
 *
 * <p>Characters are aligned with a Levenshtein edit-distance alignment so a
 * single missing character does not shift all following characters.</p>
 */
public final class CopyScorer {

    private static final char MISSING = '\u00B7'; // middle dot

    private CopyScorer() {
    }

    private static final int OP_MATCH = 0;
    private static final int OP_SUB = 1;
    private static final int OP_DEL = 2;
    private static final int OP_INS = 3;

    public static CopyResult evaluate(String sentRaw, String receivedRaw, double durationSec) {
        String sentText = MorseTable.prepareForSending(sentRaw).text;
        String receivedText = MorseTable.normalizeText(receivedRaw);
        // Collapse whitespace for display and remove it for comparison.
        StringBuilder recvCollapsed = new StringBuilder();
        boolean lastSpace = false;
        for (int i = 0; i < receivedText.length(); i++) {
            char c = receivedText.charAt(i);
            if (Character.isWhitespace(c)) {
                if (!lastSpace && recvCollapsed.length() > 0) {
                    recvCollapsed.append(' ');
                    lastSpace = true;
                }
            } else {
                recvCollapsed.append(c);
                lastSpace = false;
            }
        }
        String receivedDisplay = recvCollapsed.toString().trim();

        String s = stripSpaces(sentText);
        String r = stripSpaces(receivedDisplay);
        int n = s.length();
        int m = r.length();

        // Determine group boundaries of the sent text.
        List<Integer> groupEnds = new ArrayList<>();
        int count = 0;
        boolean inGroup = false;
        for (int i = 0; i < sentText.length(); i++) {
            char c = sentText.charAt(i);
            if (c == ' ') {
                if (inGroup) {
                    groupEnds.add(count);
                    inGroup = false;
                }
            } else {
                count++;
                inGroup = true;
            }
        }
        if (inGroup) groupEnds.add(count);

        // Edit distance DP.
        int[][] dp = new int[n + 1][m + 1];
        for (int i = 0; i <= n; i++) dp[i][0] = i;
        for (int j = 0; j <= m; j++) dp[0][j] = j;
        for (int i = 1; i <= n; i++) {
            for (int j = 1; j <= m; j++) {
                int cost = s.charAt(i - 1) == r.charAt(j - 1) ? 0 : 1;
                int diag = dp[i - 1][j - 1] + cost;
                int up = dp[i - 1][j] + 1;
                int left = dp[i][j - 1] + 1;
                dp[i][j] = Math.min(diag, Math.min(up, left));
            }
        }

        // Trace back and collect operations in forward order.
        List<Integer> ops = new ArrayList<>();
        int i = n;
        int j = m;
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0 && s.charAt(i - 1) == r.charAt(j - 1)
                    && dp[i][j] == dp[i - 1][j - 1]) {
                ops.add(OP_MATCH);
                i--;
                j--;
            } else if (i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + 1) {
                ops.add(OP_SUB);
                i--;
                j--;
            } else if (i > 0 && dp[i][j] == dp[i - 1][j] + 1) {
                ops.add(OP_DEL);
                i--;
            } else {
                ops.add(OP_INS);
                j--;
            }
        }
        java.util.Collections.reverse(ops);

        int groups = Math.max(1, groupEnds.size());
        int[] groupErrors = new int[groups];
        Map<Character, int[]> charDelta = new LinkedHashMap<>();
        StringBuilder as = new StringBuilder();
        StringBuilder ar = new StringBuilder();
        List<Boolean> se = new ArrayList<>();
        List<Boolean> re = new ArrayList<>();

        int matches = 0;
        int subs = 0;
        int dels = 0;
        int ins = 0;
        int sentConsumed = 0;
        int groupIndex = 0;
        int si = 0;
        int ri = 0;

        for (int op : ops) {
            while (groupIndex < groupEnds.size() - 1 && sentConsumed == groupEnds.get(groupIndex)) {
                as.append(' ');
                ar.append(' ');
                se.add(false);
                re.add(false);
                groupIndex++;
            }
            switch (op) {
                case OP_MATCH: {
                    char sc = s.charAt(si++);
                    char rc = r.charAt(ri++);
                    as.append(sc);
                    ar.append(rc);
                    se.add(false);
                    re.add(false);
                    matches++;
                    sentConsumed++;
                    addCharStat(charDelta, sc, false);
                    break;
                }
                case OP_SUB: {
                    char sc = s.charAt(si++);
                    char rc = r.charAt(ri++);
                    as.append(sc);
                    ar.append(rc);
                    se.add(true);
                    re.add(true);
                    subs++;
                    groupErrors[groupIndex]++;
                    sentConsumed++;
                    addCharStat(charDelta, sc, true);
                    break;
                }
                case OP_DEL: {
                    char sc = s.charAt(si++);
                    as.append(sc);
                    ar.append(MISSING);
                    se.add(true);
                    re.add(true);
                    dels++;
                    groupErrors[groupIndex]++;
                    sentConsumed++;
                    addCharStat(charDelta, sc, true);
                    break;
                }
                default: { // OP_INS
                    char rc = r.charAt(ri++);
                    as.append(MISSING);
                    ar.append(rc);
                    se.add(true);
                    re.add(true);
                    ins++;
                    groupErrors[groupIndex]++;
                    break;
                }
            }
        }
        while (groupIndex < groupEnds.size() - 1 && sentConsumed == groupEnds.get(groupIndex)) {
            as.append(' ');
            ar.append(' ');
            se.add(false);
            re.add(false);
            groupIndex++;
        }

        // Trim trailing alignment padding spaces equally.
        int end = as.length();
        while (end > 0 && as.charAt(end - 1) == ' ') end--;
        as.setLength(end);
        ar.setLength(end);
        boolean[] sentErr = new boolean[as.length()];
        boolean[] recvErr = new boolean[as.length()];
        for (int k = 0; k < end; k++) {
            sentErr[k] = se.get(k);
            recvErr[k] = re.get(k);
        }

        int maxLen = Math.max(n, m);
        double accuracy;
        if (maxLen == 0) {
            accuracy = 100.0;
        } else {
            accuracy = Math.max(0.0, Math.min(100.0, matches * 100.0 / maxLen));
        }
        double safeDuration = Math.max(0.0, durationSec);
        double realWpm = safeDuration > 0 ? (n / 5.0) / (safeDuration / 60.0) : 0.0;
        double realCpm = safeDuration > 0 ? n / (safeDuration / 60.0) : 0.0;

        return new CopyResult(
                sentText, receivedDisplay, as.toString(), ar.toString(),
                sentErr, recvErr, n, m, matches, subs, dels, ins,
                groupErrors, accuracy, safeDuration, realWpm, realCpm, charDelta
        );
    }

    private static void addCharStat(Map<Character, int[]> map, char c, boolean error) {
        int[] v = map.get(c);
        if (v == null) {
            v = new int[]{0, 0};
            map.put(c, v);
        }
        v[0]++;
        if (error) v[1]++;
    }

    public static String stripSpaces(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!Character.isWhitespace(c)) sb.append(c);
        }
        return sb.toString();
    }

    /** Normalises a single typed answer for dictation / Morse Machine. */
    public static String normalizeAnswer(String raw) {
        if (raw == null) return "";
        return stripSpaces(MorseTable.normalizeText(raw));
    }
}
