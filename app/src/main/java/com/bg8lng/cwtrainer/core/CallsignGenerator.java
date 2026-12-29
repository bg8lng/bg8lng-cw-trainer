package com.bg8lng.cwtrainer.core;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** Generates plausible-looking, easy-to-send amateur radio style callsigns. */
public final class CallsignGenerator {

    private CallsignGenerator() {
    }

    private static final String[] PREFIXES = {
            "K", "W", "N", "DL", "DJ", "DK", "DM", "DO", "G", "GM", "GD", "GI", "GW",
            "M", "F", "ON", "PA", "OH", "SM", "LA", "OZ", "OE", "SP", "OK", "YO",
            "LZ", "EA", "CT", "PY", "LU", "VE", "VK", "ZL", "UA", "RA", "BY", "BA",
            "BD", "BG", "BH", "BI", "BV", "BX", "HS", "ZS", "EI", "IS", "IT", "IK",
            "IW", "IZ", "JA", "JH", "JR", "JE", "JF", "JG", "JO", "HL", "DS", "DU",
            "DV", "YB", "YC", "YD", "SV", "TA", "ER", "EW", "LY", "YL", "ES", "AP",
            "EK", "TR", "D2", "D3", "C9", "Z2"
    };

    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";

    private static String pickSuffix(Random random) {
        int length = random.nextInt(100) < 30 ? 1 : (random.nextInt(100) < 70 ? 2 : 3);
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        }
        return sb.toString();
    }

    public static String next(Random random) {
        String prefix = PREFIXES[random.nextInt(PREFIXES.length)];
        int digit = random.nextInt(10);
        return prefix + digit + pickSuffix(random);
    }

    /** Returns {@code count} unique uppercase callsigns. */
    public static List<String> generate(int count, Random random) {
        int wanted = Math.max(1, count);
        Set<String> out = new LinkedHashSet<>();
        int guard = 0;
        while (out.size() < wanted && guard < wanted * 50 + 100) {
            out.add(next(random).toUpperCase(Locale.ROOT));
            guard++;
        }
        // Extremely unlikely fallback if the generator produced duplicates.
        while (out.size() < wanted) {
            out.add(next(random).toUpperCase(Locale.ROOT) + out.size());
        }
        return new ArrayList<>(out);
    }
}
