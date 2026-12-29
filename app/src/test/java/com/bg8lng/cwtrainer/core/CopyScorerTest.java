package com.bg8lng.cwtrainer.core;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CopyScorerTest {

    @Test
    public void exactCopyIgnoresSpaces() {
        CopyResult r = CopyScorer.evaluate("EISH TMO", "eish tmo", 10);
        assertEquals(100.0, r.accuracyPct, 0.0001);
        assertEquals(0, r.errors);
        assertTrue(r.isExact());
        assertEquals(2, r.groups);
        assertEquals(2, r.perfectGroups);
        assertEquals(7, r.sentChars);
        // 7 chars = 1.4 PARIS words; 10 seconds => 8.4 WPM.
        assertEquals(8.4, r.realWpm, 0.0001);
    }

    @Test
    public void spacesInInputAreOptional() {
        CopyResult r = CopyScorer.evaluate("EISH TMO", "EISHTMO", 0);
        assertEquals(100.0, r.accuracyPct, 0.0001);
        assertEquals("EISH TMO", r.alignedSent);
        assertEquals("EISH TMO", r.alignedReceived);
    }

    @Test
    public void missingCharacterIsCountedAsErrorWithoutShift() {
        CopyResult r = CopyScorer.evaluate("EISH", "EIS", 0);
        assertEquals(3, r.matches);
        assertEquals(1, r.deletions);
        assertEquals(0, r.substitutions);
        assertEquals(1, r.errors);
        assertEquals(75.0, r.accuracyPct, 0.0001);
        assertEquals("EISH", r.alignedSent);
        assertEquals("EIS\u00B7", r.alignedReceived);
        assertArrayEquals(new boolean[]{false, false, false, true}, r.sentErrors);
        assertTrue(r.charDelta.get('H')[1] == 1);
        assertTrue(r.charDelta.get('E')[1] == 0);
        assertFalse(r.isExact());
    }

    @Test
    public void extraCharacterIsInsertion() {
        CopyResult r = CopyScorer.evaluate("EISH", "EISHX", 0);
        assertEquals(4, r.matches);
        assertEquals(1, r.insertions);
        assertEquals(1, r.errors);
        assertEquals(80.0, r.accuracyPct, 0.0001);
        assertEquals("EISH\u00B7", r.alignedSent);
        assertEquals("EISHX", r.alignedReceived);
    }

    @Test
    public void substitutionKeepsLengthAndMarksBothSides() {
        CopyResult r = CopyScorer.evaluate("EISH", "EISX", 0);
        assertEquals(3, r.matches);
        assertEquals(1, r.substitutions);
        assertEquals(75.0, r.accuracyPct, 0.0001);
        assertEquals("EISX", r.alignedReceived);
        assertTrue(r.receivedErrors[3]);
        assertTrue(r.sentErrors[3]);
    }

    @Test
    public void groupErrorsAreAligned() {
        CopyResult r = CopyScorer.evaluate("ABCDE FGHIJ", "ABCDF FGHIJ", 0);
        assertEquals(9, r.matches);
        assertEquals(1, r.errors);
        assertEquals(90.0, r.accuracyPct, 0.0001);
        assertEquals(2, r.groups);
        assertEquals(1, r.perfectGroups);
        assertEquals(1, r.groupErrors[0]);
        assertEquals(0, r.groupErrors[1]);
        assertEquals("ABCDE FGHIJ", r.alignedSent);
        assertEquals("ABCDF FGHIJ", r.alignedReceived);
    }

    @Test
    public void emptyAnswerScoresZero() {
        CopyResult r = CopyScorer.evaluate("CQ", "", 5);
        assertEquals(0, r.matches);
        assertEquals(2, r.deletions);
        assertEquals(2, r.errors);
        assertEquals(0.0, r.accuracyPct, 0.0001);
        assertEquals("\u00B7\u00B7", r.alignedReceived);
        assertFalse(r.isExact());
    }

    @Test
    public void answersAreNormalised() {
        assertEquals("CQ?", CopyScorer.normalizeAnswer(" cq？ "));
        assertEquals("K1ABC", CopyScorer.normalizeAnswer("k1abc"));
        CopyResult r = CopyScorer.evaluate("CQ", "ｃｑ", 0);
        assertEquals(100.0, r.accuracyPct, 0.0001);
    }
}
