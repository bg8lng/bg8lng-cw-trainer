package com.bg8lng.cwtrainer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MorseCoreTest {

    @Test
    public void kochOrderAndLessonsMatchLcwo() {
        assertEquals(41, MorseTable.KOCH_ORDER.length());
        assertEquals("KM", KochCourse.activeChars(1));
        assertEquals("KMU", KochCourse.activeChars(2));
        assertEquals("U", KochCourse.newChars(2));
        assertEquals(41, KochCourse.activeChars(40).length());
        assertEquals('X', KochCourse.activeChars(40).charAt(40));
        assertEquals("K M", KochCourse.newChars(1));
        assertTrue(KochCourse.isPass(90.0));
        assertFalse(KochCourse.isPass(89.99));
    }

    @Test
    public void morseTableCoversLettersDigitsAndPunctuation() {
        assertEquals("....", MorseTable.pattern('h'));
        assertEquals("-----", MorseTable.pattern('0'));
        assertEquals("-.-.--", MorseTable.pattern('!'));
        assertEquals(".----", MorseTable.pattern('1'));
        assertEquals("--..--", MorseTable.pattern(','));
        assertEquals(Character.valueOf('C'), MorseTable.decodePattern("-.-."));
        assertEquals(Character.valueOf('0'), MorseTable.decodePattern("-----"));
        assertNull(MorseTable.decodePattern("...x"));
        assertEquals("... --- ...", MorseTable.encodeText("SOS"));
        assertEquals("... --- ... / - . ... -", MorseTable.encodeText("SOS TEST"));
    }

    @Test
    public void textPreparationNormalisesAndDropsUnsupported() {
        MorseTable.Prepared p = MorseTable.prepareForSending("  hello   world  ");
        assertEquals("HELLO WORLD", p.text);
        assertEquals(0, p.skipped);

        MorseTable.Prepared mixed = MorseTable.prepareForSending("CQ 中文 DE");
        assertEquals("CQ DE", mixed.text);
        assertEquals(2, mixed.skipped);

        assertEquals("CQ?", MorseTable.prepareForSending("cｑ？").text);
        assertTrue(MorseTable.prepareForSending("中文").text.isEmpty());
        assertEquals("KMRSTU", MorseTable.filterSupportedChars("kmrstukmr"));
    }

    @Test
    public void standardTimingUsesThreeAndSevenUnitGaps() {
        CwSettings s = new CwSettings(20, 20, 800, 80);
        MorseTimeline single = MorseTimeline.build("E", s, 100);
        assertEquals(1, single.getTones().size());
        assertEquals(100, single.getTones().get(0).startMs);
        assertEquals(160, single.getTones().get(0).endMs);
        assertEquals(160, single.getTotalMs());
        assertEquals(60, single.getSequenceMs());

        MorseTimeline twoChars = MorseTimeline.build("EE", s, 100);
        // E ends at 160, character gap is 3 * 60 = 180, so the second E starts at 340.
        assertEquals(340, twoChars.getTones().get(1).startMs);
        assertEquals(400, twoChars.getTotalMs());
        assertEquals(300, twoChars.getSequenceMs());

        MorseTimeline words = MorseTimeline.build("E E", s, 0);
        // Word gap 7 * 60 = 420.
        assertEquals(60 + 420, words.getTones().get(1).startMs);
        assertEquals(2, words.getChars().size());
        assertEquals(0, words.getChars().get(0).startMs);
        assertEquals(60, words.getChars().get(0).endMs);
    }

    @Test
    public void onScreenKeyerTimingUsesStandardCwUnits() {
        assertEquals(60.0, KeyerTiming.dotMs(20), 0.0001);
        assertEquals(180.0, KeyerTiming.dashMs(20), 0.0001);
        assertEquals(120.0, KeyerTiming.dashThresholdMs(20), 0.0001);
        assertEquals(60.0, KeyerTiming.elementMs(20, '.'), 0.0001);
        assertEquals(180.0, KeyerTiming.elementMs(20, '-'), 0.0001);
        assertEquals(150.0, KeyerTiming.dotMs(8), 0.0001);
    }

    @Test
    public void farnsworthSpacingMatchesLcwoFormula() {
        CwSettings s = new CwSettings(20, 15, 800, 80);
        double dot = 1200.0 / 20;
        double expectedUnit = (1200.0 / 15) * (2.5 - 1.5 / Math.pow(20.0 / 15.0, 1.25));
        assertEquals(expectedUnit, MorseTimeline.spacingUnitMs(20, 15), 0.0001);
        MorseTimeline timeline = MorseTimeline.build("EE", s, 0);
        long firstEnd = timeline.getTones().get(0).endMs;
        long secondStart = timeline.getTones().get(1).startMs;
        assertEquals(Math.round(firstEnd + 3 * expectedUnit), secondStart, 1);
        // Effective speed equal to character speed falls back to standard spacing.
        assertEquals(dot, MorseTimeline.spacingUnitMs(20, 20), 0.0001);
        assertEquals(dot, MorseTimeline.spacingUnitMs(20, 0), 0.0001);
        // A lower effective speed must never make characters shorter.
        assertTrue(MorseTimeline.spacingUnitMs(20, 10) > MorseTimeline.spacingUnitMs(20, 15));
    }

    @Test
    public void cwSettingsClampValues() {
        CwSettings s = new CwSettings(99, 99, 5000, 200);
        assertEquals(50, s.getWpm());
        assertEquals(50, s.getEffWpm());
        assertEquals(1200, s.getToneHz());
        assertEquals(100, s.getVolumePercent());
        CwSettings low = new CwSettings(2, 0, 100, -5);
        assertEquals(5, low.getWpm());
        assertEquals(5, low.getEffWpm());
        assertEquals(300, low.getToneHz());
        assertEquals(0, low.getVolumePercent());
    }
}
