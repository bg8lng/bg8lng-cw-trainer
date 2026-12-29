package com.bg8lng.cwtrainer.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class TrainingEngineTest {

    @Test
    public void groupsUseOnlyAllowedCharactersAndFixedLength() {
        String text = GroupGenerator.randomGroups(MorseTable.FIGURES, 5, 20, new Random(7));
        String[] groups = text.split(" ");
        assertEquals(20, groups.length);
        for (String g : groups) {
            assertEquals(5, g.length());
            for (int i = 0; i < g.length(); i++) {
                assertTrue(Character.isDigit(g.charAt(i)));
            }
        }
        assertEquals("", GroupGenerator.groupsForDuration("", 5, 60,
                CwSettings.defaults(), new Random(1)));
        assertEquals("", GroupGenerator.groupsForDuration("ABC", 0, 60,
                CwSettings.defaults(), new Random(1)));
    }

    @Test
    public void timedGroupsReachTargetDurationWithoutOverShootingWildly() {
        CwSettings settings = new CwSettings(18, 12, 800, 80);
        Random random = new Random(42);
        String text = GroupGenerator.groupsForDuration("ABCDEFGHIJKLMNOPQRSTUVWXYZ", 5,
                30, settings, random);
        String[] groups = text.split(" ");
        assertTrue(groups.length > 1);
        MorseTimeline timeline = MorseTimeline.build(text, settings, 0);
        double seconds = timeline.getSequenceMs() / 1000.0;
        assertTrue("Duration should reach target: " + seconds, seconds >= 30.0);
        // Removing one group would fall below target, so overshoot is bounded by the
        // duration of one group plus the inter-group gap.
        String shorter = text.substring(0, text.lastIndexOf(' '));
        MorseTimeline shorterTimeline = MorseTimeline.build(shorter, settings, 0);
        assertTrue(shorterTimeline.getSequenceMs() < 30000);
        assertTrue("Overshoot suspiciously large: " + seconds, seconds < 30.0 + 12.0);
    }

    @Test
    public void timedGroupsWorkForFiguresAndShortTargets() {
        CwSettings settings = new CwSettings(25, 25, 700, 80);
        String figures = GroupGenerator.groupsForDuration(MorseTable.FIGURES, 5, 5,
                settings, new Random(3));
        assertTrue(MorseTimeline.build(figures, settings, 0).getSequenceMs() >= 5000);
        String custom = GroupGenerator.groupsForDuration("KMR", 5, 1,
                settings, new Random(3));
        assertTrue(!custom.isEmpty());
    }

    @Test
    public void morseMachineAdaptsWeights() {
        assertEquals(90, MorseMachine.afterCorrect(100, false));
        assertEquals(81, MorseMachine.afterCorrect(90, false));
        assertEquals(10, MorseMachine.afterCorrect(10, false));
        assertEquals(10, MorseMachine.afterCorrect(11, false));
        assertEquals(98, MorseMachine.afterCorrect(100, true));
        assertEquals(100, MorseMachine.afterWrong(100));
        assertEquals(53, MorseMachine.afterWrong(50));
        assertEquals(55, MorseMachine.afterSkip(50));
        assertEquals(100, MorseMachine.afterSkip(98));
        assertEquals(100, MorseMachine.masteryPercent(0));
        assertEquals(0, MorseMachine.masteryPercent(100));
        assertEquals(70, MorseMachine.masteryPercent(30));
    }

    @Test
    public void morseMachinePicksWeakCharactersMoreOften() {
        Map<Character, Integer> badness = new HashMap<>();
        badness.put('A', 100);
        badness.put('B', 10);
        Random random = new Random(123);
        int a = 0;
        int b = 0;
        for (int i = 0; i < 5000; i++) {
            char c = MorseMachine.pickNext("AB", badness, random);
            if (c == 'A') a++;
            else if (c == 'B') b++;
        }
        assertEquals(5000, a + b);
        assertTrue("Weak character should dominate: A=" + a + ", B=" + b, a > b * 5);
        assertEquals('Z', MorseMachine.pickNext("Z", badness, random));
        assertEquals('?', MorseMachine.pickNext("", badness, random));
    }

    @Test
    public void wordPicksAreUpperCaseAndReasonablyVaried() {
        Random random = new Random(5);
        List<String> words = WordBank.pick(WordBank.SOURCE_COMMON, 20, random);
        assertEquals(20, words.size());
        for (String w : words) {
            assertEquals(w.toUpperCase(java.util.Locale.ROOT), w);
            assertTrue(w.length() >= 2);
            for (int i = 0; i < w.length(); i++) assertTrue(MorseTable.isSupported(w.charAt(i)));
        }
        List<String> radio = WordBank.pick(WordBank.SOURCE_RADIO, 12, random);
        assertEquals(12, radio.size());
        assertNotEquals(radio.get(0), radio.get(1));
    }

    @Test
    public void callsignsLookLikeCallsigns() {
        List<String> calls = CallsignGenerator.generate(30, new Random(99));
        assertEquals(30, calls.size());
        Set<String> unique = new HashSet<>(calls);
        assertEquals(30, unique.size());
        for (String call : calls) {
            assertEquals(call.toUpperCase(java.util.Locale.ROOT), call);
            assertTrue(call.matches("[A-Z0-9]+"));
            boolean hasDigit = false;
            for (int i = 0; i < call.length(); i++) {
                char c = call.charAt(i);
                assertTrue(MorseTable.isSupported(c));
                if (Character.isDigit(c)) hasDigit = true;
            }
            assertTrue(call, hasDigit);
        }
    }

    @Test
    public void kochSessionUsesActiveCharactersOnly() {
        CwSettings settings = new CwSettings(30, 30, 700, 80);
        int lesson = 4;
        String text = KochCourse.generateSession(lesson, 1, settings, new Random(11));
        String active = KochCourse.activeChars(lesson);
        String[] groups = text.split(" ");
        assertTrue(groups.length > 1);
        for (String g : groups) {
            assertEquals(5, g.length());
            for (int i = 0; i < g.length(); i++) {
                assertTrue(active.indexOf(g.charAt(i)) >= 0);
            }
        }
        assertTrue(MorseTimeline.build(text, settings, 0).getSequenceMs() >= 60000);
    }
}
