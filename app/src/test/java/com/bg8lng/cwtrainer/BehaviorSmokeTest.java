package com.bg8lng.cwtrainer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.bg8lng.cwtrainer.data.ProgressStore;
import com.bg8lng.cwtrainer.data.SessionRecord;
import com.bg8lng.cwtrainer.data.SettingsStore;
import com.bg8lng.cwtrainer.ui.CopyPracticeActivity;
import com.bg8lng.cwtrainer.ui.KochPracticeActivity;
import com.bg8lng.cwtrainer.ui.MorseMachineActivity;
import com.bg8lng.cwtrainer.ui.QsoSimulationActivity;
import com.bg8lng.cwtrainer.ui.SettingsActivity;
import com.bg8lng.cwtrainer.ui.Text2CwActivity;
import com.google.android.material.slider.Slider;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.ConscryptMode;
import org.robolectric.annotation.Config;
import org.robolectric.Shadows;
import org.robolectric.shadows.ShadowSystemClock;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.List;

/** End-to-end-ish tests of the most important training flows using real views. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class BehaviorSmokeTest {

    @Test
    public void kochLessonCanBeCheckedAndAdvancesProgress() throws Exception {
        ProgressStore store = new ProgressStore(ApplicationProvider.getApplicationContext());
        store.resetAll();
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), KochPracticeActivity.class);
        i.putExtra(KochPracticeActivity.EXTRA_LESSON, 1);
        ActivityController<KochPracticeActivity> controller =
                Robolectric.buildActivity(KochPracticeActivity.class, i).setup();
        KochPracticeActivity activity = controller.get();
        // The lesson now opens in learning mode; switch to the copy test first.
        assertEquals(View.VISIBLE, activity.findViewById(R.id.kochLearnPanel).getVisibility());
        assertEquals(View.GONE, activity.findViewById(R.id.playerCard).getVisibility());
        activity.findViewById(R.id.btnKochStartTest).performClick();

        Field sentField = KochPracticeActivity.class.getDeclaredField("sentText");
        sentField.setAccessible(true);
        String sent = (String) sentField.get(activity);
        assertNotNull(sent);
        assertTrue(sent.split(" ").length > 1);

        // Simulate "the CW audio has finished" directly instead of waiting for
        // an emulated AudioTrack (Robolectric does not play real audio).
        Method finished = KochPracticeActivity.class.getDeclaredMethod("onPlaybackFinished");
        finished.setAccessible(true);
        finished.invoke(activity);

        TextInputEditText input = activity.findViewById(R.id.answerInput);
        input.setText(sent);
        activity.findViewById(R.id.btnCheck).performClick();

        assertEquals(View.VISIBLE, activity.findViewById(R.id.resultCard).getVisibility());
        assertEquals("100%", ((TextView) activity.findViewById(R.id.resultAccuracy)).getText().toString());
        ProgressStore fresh = new ProgressStore(ApplicationProvider.getApplicationContext());
        assertEquals(100, fresh.getLessonBest(1));
        assertEquals(2, fresh.getCurrentLesson());
        assertEquals(1, fresh.getCompletedLessons());
        List<SessionRecord> history = fresh.getHistory(5);
        assertEquals(1, history.size());
        assertEquals(SessionRecord.MODE_KOCH, history.get(0).mode);
        assertEquals(100.0, history.get(0).accuracyPct, 0.001);

        // The primary action becomes "next lesson".
        activity.findViewById(R.id.btnResultPrimary).performClick();
        assertEquals(View.GONE, activity.findViewById(R.id.resultCard).getVisibility());
        assertEquals("U", ((TextView) activity.findViewById(R.id.lessonNewChar)).getText().toString());
        assertEquals("第 2 课", ((com.google.android.material.appbar.MaterialToolbar)
                activity.findViewById(R.id.toolbar)).getTitle().toString());
        // Passing a lesson leads to learning the next character, not straight
        // into another copy test.
        assertEquals(View.VISIBLE, activity.findViewById(R.id.kochLearnPanel).getVisibility());
        assertEquals(View.GONE, activity.findViewById(R.id.playerCard).getVisibility());
        controller.pause().stop().destroy();
    }

    @Test
    public void wrongKochAnswerIsHighlightedInResult() throws Exception {
        ProgressStore store = new ProgressStore(ApplicationProvider.getApplicationContext());
        store.resetAll();
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), KochPracticeActivity.class);
        i.putExtra(KochPracticeActivity.EXTRA_LESSON, 1);
        ActivityController<KochPracticeActivity> controller =
                Robolectric.buildActivity(KochPracticeActivity.class, i).setup();
        KochPracticeActivity activity = controller.get();
        activity.findViewById(R.id.btnKochStartTest).performClick();
        Method finished = KochPracticeActivity.class.getDeclaredMethod("onPlaybackFinished");
        finished.setAccessible(true);
        finished.invoke(activity);
        activity.findViewById(R.id.answerInput).setEnabled(true);
        ((TextInputEditText) activity.findViewById(R.id.answerInput)).setText("ZZZZZ");
        activity.findViewById(R.id.btnCheck).performClick();
        assertEquals(View.VISIBLE, activity.findViewById(R.id.resultCard).getVisibility());
        assertNotNull(activity.findViewById(R.id.resultSent));
        assertTrue(activity.findViewById(R.id.resultGroups).getVisibility() == View.VISIBLE);
        ProgressStore fresh = new ProgressStore(ApplicationProvider.getApplicationContext());
        assertEquals(1, fresh.getCurrentLesson());
        assertTrue(fresh.getLessonBest(1) < 90);
        controller.pause().stop().destroy();
    }

    @Test
    public void kochLearningModeCountsTimeWithoutFinishingATest() {
        ProgressStore store = new ProgressStore(ApplicationProvider.getApplicationContext());
        store.resetAll();
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), KochPracticeActivity.class);
        i.putExtra(KochPracticeActivity.EXTRA_LESSON, 1);
        ActivityController<KochPracticeActivity> controller =
                Robolectric.buildActivity(KochPracticeActivity.class, i).setup();
        KochPracticeActivity activity = controller.get();
        assertEquals(View.VISIBLE, activity.findViewById(R.id.kochLearnPanel).getVisibility());
        assertEquals(View.VISIBLE, activity.findViewById(R.id.kochNewCharsContainer).getVisibility());
        assertNotNull(activity.findViewById(R.id.btnKochPracticePlay));
        ChipGroup options = activity.findViewById(R.id.kochPracticeOptions);
        assertTrue(options.getChildCount() >= 2);
        // Simulate 75 seconds of study in learning mode, then leave the screen.
        ShadowSystemClock.advanceBy(Duration.ofSeconds(75));
        controller.pause();
        ProgressStore fresh = new ProgressStore(ApplicationProvider.getApplicationContext());
        assertTrue(fresh.getTodaySeconds() >= 75);
        assertTrue(fresh.getSummary().totalSeconds >= 75);
        assertEquals(0, fresh.getHistory(5).size());
        controller.stop().destroy();
    }

    @Test
    public void learnModeOptionsJudgeCorrectAndWrongAnswers() throws Exception {
        ProgressStore store = new ProgressStore(ApplicationProvider.getApplicationContext());
        store.resetAll();
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), KochPracticeActivity.class);
        i.putExtra(KochPracticeActivity.EXTRA_LESSON, 1);
        ActivityController<KochPracticeActivity> controller =
                Robolectric.buildActivity(KochPracticeActivity.class, i).setup();
        KochPracticeActivity activity = controller.get();
        ChipGroup options = activity.findViewById(R.id.kochPracticeOptions);
        assertTrue(options.getChildCount() >= 2);

        // Pretend the hidden character "K" has just finished playing.
        Field charField = KochPracticeActivity.class.getDeclaredField("learnChar");
        charField.setAccessible(true);
        charField.setChar(activity, 'K');
        Field playingField = KochPracticeActivity.class.getDeclaredField("learnPlaying");
        playingField.setAccessible(true);
        playingField.setBoolean(activity, false);
        Method update = KochPracticeActivity.class.getDeclaredMethod("updateLearnButtons");
        update.setAccessible(true);
        update.invoke(activity);

        Chip chipK = null;
        Chip chipM = null;
        for (int idx = 0; idx < options.getChildCount(); idx++) {
            Chip c = (Chip) options.getChildAt(idx);
            if ("K".contentEquals(c.getText())) chipK = c;
            if ("M".contentEquals(c.getText())) chipM = c;
        }
        assertNotNull(chipK);
        assertNotNull(chipM);

        chipM.performClick();
        assertEquals(activity.getString(R.string.koch_practice_wrong, "M"),
                ((TextView) activity.findViewById(R.id.kochPracticeFeedback)).getText().toString());
        // A wrong choice keeps the character hidden; Morse Machine style.
        assertEquals("?", ((TextView) activity.findViewById(R.id.kochPracticeChar))
                .getText().toString());
        assertTrue(chipK.isEnabled());

        // Reset the answer state and choose the correct option.
        Field answeredField = KochPracticeActivity.class.getDeclaredField("learnAnswered");
        answeredField.setAccessible(true);
        answeredField.setBoolean(activity, false);
        Field selectedField = KochPracticeActivity.class.getDeclaredField("learnSelected");
        selectedField.setAccessible(true);
        selectedField.setChar(activity, '?');
        Field hadErrorField = KochPracticeActivity.class.getDeclaredField("learnHadError");
        hadErrorField.setAccessible(true);
        hadErrorField.setBoolean(activity, false);
        charField.setChar(activity, 'K');
        update.invoke(activity);
        chipK.performClick();
        assertEquals(activity.getString(R.string.koch_practice_correct, "K"),
                ((TextView) activity.findViewById(R.id.kochPracticeFeedback)).getText().toString());
        Field pendingField = KochPracticeActivity.class.getDeclaredField("learnAutoAdvancePending");
        pendingField.setAccessible(true);
        assertTrue(pendingField.getBoolean(activity));
        // After the same short delay used by Morse Machine, the next character
        // is picked and played automatically.
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(700));
        assertEquals('M', charField.getChar(activity));
        controller.pause().stop().destroy();
    }

    @Test
    public void copyInputCandidatesAppendAndKeyboardModeHidesThem() {
        SettingsStore settings = new SettingsStore(ApplicationProvider.getApplicationContext());
        settings.setCopyCandidatesEnabled(true);
        ProgressStore store = new ProgressStore(ApplicationProvider.getApplicationContext());
        store.resetAll();
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), KochPracticeActivity.class);
        i.putExtra(KochPracticeActivity.EXTRA_LESSON, 1);
        ActivityController<KochPracticeActivity> controller =
                Robolectric.buildActivity(KochPracticeActivity.class, i).setup();
        KochPracticeActivity activity = controller.get();
        activity.findViewById(R.id.btnKochStartTest).performClick();
        ChipGroup candidates = activity.findViewById(R.id.copyCandidates);
        assertTrue(candidates.getChildCount() >= 3);
        Chip first = (Chip) candidates.getChildAt(0);
        String expected = first.getText().toString();
        first.performClick();
        TextInputEditText input = activity.findViewById(R.id.answerInput);
        assertEquals(expected, input.getText().toString());

        ChipGroup modes = activity.findViewById(R.id.inputMethodChips);
        modes.check(R.id.chipInputKeyboard);
        assertEquals(View.GONE, candidates.getVisibility());
        assertEquals(View.VISIBLE, activity.findViewById(R.id.answerInput).getVisibility());
        controller.pause().stop().destroy();
    }

    @Test
    public void advancedListeningSwitchesPersist() {
        ActivityController<CopyPracticeActivity> controller =
                Robolectric.buildActivity(CopyPracticeActivity.class).setup();
        CopyPracticeActivity activity = controller.get();
        com.google.android.material.materialswitch.MaterialSwitch noise =
                activity.findViewById(R.id.advNoiseSwitch);
        com.google.android.material.materialswitch.MaterialSwitch fading =
                activity.findViewById(R.id.advFadingSwitch);
        assertNotNull(noise);
        assertNotNull(fading);
        noise.setChecked(true);
        fading.setChecked(true);
        SettingsStore settings = new SettingsStore(ApplicationProvider.getApplicationContext());
        assertTrue(settings.isListenNoiseEnabled());
        assertTrue(settings.isListenFadingEnabled());
        controller.pause().stop().destroy();
    }

    @Test
    public void qsoWrongAnswerLowersSpeedAndChangesStationAfterLimit() throws Exception {
        SettingsStore settings = new SettingsStore(ApplicationProvider.getApplicationContext());
        settings.setQsoSpeed(20);
        settings.setQsoSpeedStep(2);
        settings.setQsoFailureLimit(2);
        ActivityController<com.bg8lng.cwtrainer.ui.QsoSimulationActivity> controller =
                Robolectric.buildActivity(com.bg8lng.cwtrainer.ui.QsoSimulationActivity.class).setup();
        com.bg8lng.cwtrainer.ui.QsoSimulationActivity activity = controller.get();
        Field callField = com.bg8lng.cwtrainer.ui.QsoSimulationActivity.class
                .getDeclaredField("stationCall");
        callField.setAccessible(true);
        String firstCall = (String) callField.get(activity);
        Method wrong = com.bg8lng.cwtrainer.ui.QsoSimulationActivity.class
                .getDeclaredMethod("handleWrongAnswer", String.class);
        wrong.setAccessible(true);
        wrong.invoke(activity, "TEST");
        Field speedField = com.bg8lng.cwtrainer.ui.QsoSimulationActivity.class
                .getDeclaredField("currentWpm");
        speedField.setAccessible(true);
        assertEquals(18, speedField.getInt(activity));
        wrong.invoke(activity, "TEST");
        assertNotEquals("After the failure limit the station callsign should change",
                firstCall, callField.get(activity));
        assertTrue(speedField.getInt(activity) == 20);
        controller.pause().stop().destroy();
    }

    @Test
    public void qsoSingleKeyStartsOnPressAndCompletesCwTiming() throws Exception {
        SettingsStore settings = new SettingsStore(ApplicationProvider.getApplicationContext());
        settings.setQsoInputMode("keyer");
        settings.setQsoKeyMode("single");
        settings.setQsoSpeed(20);
        ActivityController<QsoSimulationActivity> controller =
                Robolectric.buildActivity(QsoSimulationActivity.class).setup();
        QsoSimulationActivity activity = controller.get();
        enterQsoKeyerWaiting(activity);

        Field patternField = QsoSimulationActivity.class.getDeclaredField("keyPattern");
        patternField.setAccessible(true);
        Field busyField = QsoSimulationActivity.class.getDeclaredField("keyerToneBusy");
        busyField.setAccessible(true);
        Field heldField = QsoSimulationActivity.class.getDeclaredField("singleKeyHeld");
        heldField.setAccessible(true);
        Method start = QsoSimulationActivity.class.getDeclaredMethod("startSingleKeyPress");
        start.setAccessible(true);
        Method release = QsoSimulationActivity.class.getDeclaredMethod("releaseSingleKeyPress");
        release.setAccessible(true);
        Method clear = QsoSimulationActivity.class.getDeclaredMethod("clearKeyerState");
        clear.setAccessible(true);

        assertTrue((Boolean) start.invoke(activity));
        assertEquals("The element is not decoded until release or the long-press threshold",
                "", patternField.get(activity).toString());
        assertTrue((Boolean) busyField.get(activity));
        assertTrue((Boolean) heldField.get(activity));
        release.invoke(activity);
        assertEquals(".", patternField.get(activity).toString());
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(70));
        assertFalse("A quick tap is padded to a proper dit",
                (Boolean) busyField.get(activity));

        clear.invoke(activity);
        enterQsoKeyerWaiting(activity);
        assertTrue((Boolean) start.invoke(activity));
        ShadowSystemClock.advanceBy(Duration.ofMillis(125));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals("-", patternField.get(activity).toString());
        release.invoke(activity);
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(70));
        assertFalse((Boolean) busyField.get(activity));
        controller.pause().stop().destroy();
    }

    @Test
    public void qsoDualKeyStartsElementOnTouchDown() throws Exception {
        SettingsStore settings = new SettingsStore(ApplicationProvider.getApplicationContext());
        settings.setQsoInputMode("keyer");
        settings.setQsoKeyMode("dual");
        settings.setQsoSpeed(20);
        ActivityController<QsoSimulationActivity> controller =
                Robolectric.buildActivity(QsoSimulationActivity.class).setup();
        QsoSimulationActivity activity = controller.get();
        enterQsoKeyerWaiting(activity);
        Field patternField = QsoSimulationActivity.class.getDeclaredField("keyPattern");
        patternField.setAccessible(true);
        Field busyField = QsoSimulationActivity.class.getDeclaredField("keyerToneBusy");
        busyField.setAccessible(true);

        View dit = activity.findViewById(R.id.btnQsoDit);
        MotionEvent down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, 10, 10, 0);
        dit.dispatchTouchEvent(down);
        down.recycle();
        assertEquals(".", patternField.get(activity).toString());
        assertTrue((Boolean) busyField.get(activity));
        MotionEvent up = MotionEvent.obtain(0, 0, MotionEvent.ACTION_UP, 10, 10, 0);
        dit.dispatchTouchEvent(up);
        up.recycle();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(130));
        assertFalse((Boolean) busyField.get(activity));
        controller.pause().stop().destroy();
    }

    private static void enterQsoKeyerWaiting(QsoSimulationActivity activity) throws Exception {
        Field phaseField = QsoSimulationActivity.class.getDeclaredField("phase");
        phaseField.setAccessible(true);
        @SuppressWarnings({"unchecked", "rawtypes"})
        Object waiting = Enum.valueOf((Class<? extends Enum>) phaseField.getType(), "WAITING");
        phaseField.set(activity, waiting);
        Field wpmField = QsoSimulationActivity.class.getDeclaredField("currentWpm");
        wpmField.setAccessible(true);
        wpmField.setInt(activity, 20);
        Method setControls = QsoSimulationActivity.class
                .getDeclaredMethod("setAnswerControlsEnabled", boolean.class);
        setControls.setAccessible(true);
        setControls.invoke(activity, true);
    }

    @Test
    public void sessionRecordingDoesNotDoubleCountLearningTime() {
        ProgressStore store = new ProgressStore(ApplicationProvider.getApplicationContext());
        store.resetAll();
        store.addLearningTime(75);
        store.recordSession(SessionRecord.MODE_GROUPS, "test", 20, 0, 100, 60, 15, null);
        ProgressStore.Summary s = store.getSummary();
        assertEquals(75, s.todaySeconds);
        assertEquals(75, s.totalSeconds);
        assertEquals(1, s.totalSessions);
        assertEquals(20, s.totalChars);
        assertEquals(1, store.getHistory(5).size());
    }

    @Test
    public void copyGroupSessionIsSaved() throws Exception {
        ProgressStore store = new ProgressStore(ApplicationProvider.getApplicationContext());
        store.resetAll();
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), CopyPracticeActivity.class);
        i.putExtra(CopyPracticeActivity.EXTRA_MODE, CopyPracticeActivity.MODE_GROUPS);
        ActivityController<CopyPracticeActivity> controller =
                Robolectric.buildActivity(CopyPracticeActivity.class, i).setup();
        CopyPracticeActivity activity = controller.get();
        Field sentField = CopyPracticeActivity.class.getDeclaredField("sentText");
        sentField.setAccessible(true);
        String sent = (String) sentField.get(activity);
        Field phaseField = CopyPracticeActivity.class.getDeclaredField("phase");
        phaseField.setAccessible(true);
        @SuppressWarnings({"unchecked", "rawtypes"})
        Class<? extends Enum> phaseClass = (Class<? extends Enum>) Class.forName(
                "com.bg8lng.cwtrainer.ui.CopyPracticeActivity$Phase");
        @SuppressWarnings("unchecked")
        Object finished = Enum.valueOf(phaseClass, "FINISHED");
        phaseField.set(activity, finished);
        ((TextInputEditText) activity.findViewById(R.id.answerInput)).setText(sent);
        activity.findViewById(R.id.btnCheck).performClick();
        assertEquals(View.VISIBLE, activity.findViewById(R.id.resultCard).getVisibility());
        ProgressStore fresh = new ProgressStore(ApplicationProvider.getApplicationContext());
        List<SessionRecord> history = fresh.getHistory(5);
        assertEquals(1, history.size());
        assertEquals(SessionRecord.MODE_GROUPS, history.get(0).mode);
        assertEquals(100.0, history.get(0).accuracyPct, 0.001);
        controller.pause().stop().destroy();
    }

    @Test
    public void morseMachineAcceptsCorrectAnswer() throws Exception {
        ProgressStore store = new ProgressStore(ApplicationProvider.getApplicationContext());
        store.resetAll();
        new SettingsStore(ApplicationProvider.getApplicationContext()).setMmLesson(1);
        ActivityController<MorseMachineActivity> controller =
                Robolectric.buildActivity(MorseMachineActivity.class).setup();
        MorseMachineActivity activity = controller.get();
        Field currentField = MorseMachineActivity.class.getDeclaredField("currentChar");
        currentField.setAccessible(true);
        char current = currentField.getChar(activity);
        assertTrue("Expect a real character to practise", current != '?');
        ((TextInputEditText) activity.findViewById(R.id.mmAnswerInput))
                .setText(String.valueOf(current));
        activity.findViewById(R.id.btnMmSubmit).performClick();
        assertEquals(String.valueOf(current),
                ((TextView) activity.findViewById(R.id.mmTargetChar)).getText().toString());
        assertEquals(activity.getString(R.string.mm_correct, current),
                ((TextView) activity.findViewById(R.id.mmFeedback)).getText().toString());
        ProgressStore fresh = new ProgressStore(ApplicationProvider.getApplicationContext());
        assertEquals(1, fresh.getMmCount());
        assertTrue(fresh.getWeakChars(10).size() >= 1);
        controller.pause().stop().destroy();
    }

    @Test
    public void textToCwUpdatesLiveAndIgnoresUnsupportedCharacters() {
        Text2CwActivity activity = Robolectric.buildActivity(Text2CwActivity.class).setup().get();
        TextInputEditText input = activity.findViewById(R.id.t2cInput);
        assertEquals("CQ CQ DE BG8LNG K", input.getText().toString());
        input.setText("SOS 中文");
        assertEquals("... --- ...",
                ((TextView) activity.findViewById(R.id.morseOutput)).getText().toString());
        TextView stats = activity.findViewById(R.id.t2cStats);
        assertTrue(stats.getText().toString().contains("3"));
        assertTrue(stats.getText().toString().contains("2"));
        input.setText("中文");
        assertEquals(activity.getString(R.string.t2c_invalid) + activity.getString(
                        R.string.t2c_stats_skipped, 2),
                stats.getText().toString());
    }

    @Test
    public void settingsSlidersReflectStoredValues() {
        SettingsStore store = new SettingsStore(ApplicationProvider.getApplicationContext());
        store.setCharSpeed(12);
        store.setEffSpeed(8);
        store.setToneHz(700);
        store.setVolumePercent(60);
        store.setDailyGoalMinutes(25);
        SettingsActivity activity =
                Robolectric.buildActivity(SettingsActivity.class).setup().get();
        Slider charSpeed = activity.findViewById(R.id.sliderCharSpeed);
        Slider effSpeed = activity.findViewById(R.id.sliderEffSpeed);
        assertEquals(12f, charSpeed.getValue(), 0.001f);
        assertEquals(8f, effSpeed.getValue(), 0.001f);
        assertEquals(12f, effSpeed.getValueTo(), 0.001f);
        assertEquals("12 WPM", ((TextView) activity.findViewById(R.id.charSpeedValue))
                .getText().toString());
        assertEquals("700 Hz", ((TextView) activity.findViewById(R.id.toneValue))
                .getText().toString());
        assertEquals("60%", ((TextView) activity.findViewById(R.id.volumeValue))
                .getText().toString());
        assertEquals("25 分钟", ((TextView) activity.findViewById(R.id.dailyGoalValue))
                .getText().toString());
    }
}
