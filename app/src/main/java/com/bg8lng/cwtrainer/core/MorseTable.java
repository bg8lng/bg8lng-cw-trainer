package com.bg8lng.cwtrainer.core;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * International Morse code table plus small text normalisation helpers.
 *
 * <p>The Koch lesson order is the same sequence used by LCWO's Koch course:
 * K, M, U, R, E, S, N, A, P, T, L, W, I, ., J, Z, =, F, O, Y, ,, V, G, 5, /,
 * Q, 9, 2, H, 3, 8, B, ?, 4, 7, C, 1, D, 6, 0, X. Lesson one starts with K and
 * M, and every following lesson adds the next character (40 lessons total).</p>
 */
public final class MorseTable {

    private MorseTable() {
    }

    public static final String KOCH_ORDER = "KMURESNAPTLWI.JZ=FOY,VG5/Q92H38B?47C1D60X";
    public static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    public static final String FIGURES = "0123456789";
    public static final String PUNCTUATION = ".,?/='!():;-_\"@+&$";
    public static final String WORD_SEPARATOR = " / ";

    private static final Map<Character, String> ENCODE = new LinkedHashMap<>();
    private static final Map<String, Character> DECODE = new HashMap<>();

    static {
        String[][] letters = {
                {"A", ".-"}, {"B", "-..."}, {"C", "-.-."}, {"D", "-.."},
                {"E", "."}, {"F", "..-."}, {"G", "--."}, {"H", "...."},
                {"I", ".."}, {"J", ".---"}, {"K", "-.-"}, {"L", ".-.."},
                {"M", "--"}, {"N", "-."}, {"O", "---"}, {"P", ".--."},
                {"Q", "--.-"}, {"R", ".-."}, {"S", "..."}, {"T", "-"},
                {"U", "..-"}, {"V", "...-"}, {"W", ".--"}, {"X", "-..-"},
                {"Y", "-.--"}, {"Z", "--.."}
        };
        for (String[] row : letters) {
            ENCODE.put(row[0].charAt(0), row[1]);
        }

        String[][] figures = {
                {"0", "-----"}, {"1", ".----"}, {"2", "..---"}, {"3", "...--"},
                {"4", "....-"}, {"5", "....."}, {"6", "-...."}, {"7", "--..."},
                {"8", "---.."}, {"9", "----."}
        };
        for (String[] row : figures) {
            ENCODE.put(row[0].charAt(0), row[1]);
        }

        String[][] punctuation = {
                {".", ".-.-.-"}, {",", "--..--"}, {"?", "..--.."}, {"/", "-..-."},
                {"=", "-...-"}, {"'", ".----."}, {"!", "-.-.--"}, {"(", "-.--."},
                {")", "-.--.-"}, {":", "---..."}, {";", "-.-.-."}, {"-", "-....-"},
                {"_", "..--.-"}, {"\"", ".-..-."}, {"@", ".--.-."}, {"+", ".-.-."},
                {"&", ".-..."}, {"$", "...-..-"}
        };
        for (String[] row : punctuation) {
            ENCODE.put(row[0].charAt(0), row[1]);
        }
        for (Map.Entry<Character, String> entry : ENCODE.entrySet()) {
            DECODE.put(entry.getValue(), entry.getKey());
        }
    }

    public static String pattern(char c) {
        return ENCODE.get(Character.toUpperCase(c));
    }

    public static boolean isSupported(char c) {
        return ENCODE.containsKey(Character.toUpperCase(c));
    }

    /** Decodes a dot/dash pattern such as "-.-" into a character, or null if unknown. */
    public static Character decodePattern(String pattern) {
        if (pattern == null || pattern.isEmpty()) return null;
        return DECODE.get(pattern);
    }

    public static List<Character> allCharacters() {
        List<Character> out = new ArrayList<>(ENCODE.size());
        for (Character c : ENCODE.keySet()) {
            out.add(c);
        }
        return Collections.unmodifiableList(out);
    }

    public static List<Character> charactersIn(String alphabet) {
        List<Character> out = new ArrayList<>();
        if (alphabet == null) return out;
        for (int i = 0; i < alphabet.length(); i++) {
            char c = Character.toUpperCase(alphabet.charAt(i));
            if (ENCODE.containsKey(c)) out.add(c);
        }
        return out;
    }

    /**
     * Normalises user supplied text: Unicode compatibility forms (full width
     * letters, digits and punctuation), common CJK punctuation and case.
     */
    public static String normalizeText(String raw) {
        if (raw == null) return "";
        String s = Normalizer.normalize(raw, Normalizer.Form.NFKC);
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\u3002': // 。
                case '\u2024':
                    c = '.';
                    break;
                case '\u3001': // 、
                case '\u201A':
                case '\u2018':
                case '\u2019':
                    c = '\'';
                    break;
                case '\u201C':
                case '\u201D':
                    c = '"';
                    break;
                case '\u2013':
                case '\u2014':
                    c = '-';
                    break;
                case '\u2026':
                    sb.append("...");
                    continue;
                default:
                    break;
            }
            sb.append(c);
        }
        return sb.toString().toUpperCase(Locale.ROOT);
    }

    /** Result of preparing arbitrary text for CW transmission. */
    public static final class Prepared {
        public final String text;
        public final int skipped;

        Prepared(String text, int skipped) {
            this.text = text;
            this.skipped = skipped;
        }
    }

    /**
     * Keeps supported characters and single spaces between words. Unsupported
     * characters (for example Chinese characters or emoji) are skipped and
     * counted in {@link Prepared#skipped}.
     */
    public static Prepared prepareForSending(String raw) {
        String normalized = normalizeText(raw);
        StringBuilder sb = new StringBuilder(normalized.length());
        int skipped = 0;
        boolean lastWasSpace = true;
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (Character.isWhitespace(c)) {
                if (!lastWasSpace && sb.length() > 0) {
                    sb.append(' ');
                    lastWasSpace = true;
                }
            } else if (ENCODE.containsKey(c)) {
                sb.append(c);
                lastWasSpace = false;
            } else {
                skipped++;
            }
        }
        while (sb.length() > 0 && sb.charAt(sb.length() - 1) == ' ') {
            sb.setLength(sb.length() - 1);
        }
        return new Prepared(sb.toString(), skipped);
    }

    /** Encodes text as groups of dots and dashes, with words separated by " / ". */
    public static String encodeText(String text) {
        StringBuilder out = new StringBuilder();
        String normalized = normalizeText(text);
        boolean firstChar = true;
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (Character.isWhitespace(c)) {
                if (out.length() > 0 && !out.toString().endsWith(WORD_SEPARATOR)) {
                    out.append(WORD_SEPARATOR);
                    firstChar = true;
                }
                continue;
            }
            String p = ENCODE.get(c);
            if (p == null) continue;
            if (!firstChar) out.append(' ');
            out.append(p);
            firstChar = false;
        }
        String result = out.toString();
        if (result.endsWith(WORD_SEPARATOR)) {
            result = result.substring(0, result.length() - WORD_SEPARATOR.length());
        }
        return result;
    }

    /** Filters custom character sets: supported characters only, no duplicates. */
    public static String filterSupportedChars(String raw) {
        String normalized = normalizeText(raw);
        Set<Character> seen = new LinkedHashSet<>();
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (ENCODE.containsKey(c)) seen.add(c);
        }
        StringBuilder sb = new StringBuilder(seen.size());
        for (Character c : seen) sb.append(c);
        return sb.toString();
    }
}
