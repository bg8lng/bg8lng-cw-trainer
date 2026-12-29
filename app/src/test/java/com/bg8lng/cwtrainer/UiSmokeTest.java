package com.bg8lng.cwtrainer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.view.View;

import androidx.fragment.app.Fragment;
import androidx.test.core.app.ApplicationProvider;

import com.bg8lng.cwtrainer.ui.CharacterTableActivity;
import com.bg8lng.cwtrainer.ui.CopyPracticeActivity;
import com.bg8lng.cwtrainer.ui.DictationActivity;
import com.bg8lng.cwtrainer.ui.KochPracticeActivity;
import com.bg8lng.cwtrainer.ui.MainActivity;
import com.bg8lng.cwtrainer.ui.MorseMachineActivity;
import com.bg8lng.cwtrainer.ui.QsoSimulationActivity;
import com.bg8lng.cwtrainer.ui.SettingsActivity;
import com.bg8lng.cwtrainer.ui.Text2CwActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigationrail.NavigationRailView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.ConscryptMode;
import org.robolectric.annotation.Config;

/**
 * Robolectric smoke tests: inflate real layouts, walk through every tab and
 * launch every screen so resource / null-view crashes surface on the build
 * machine even without an emulator.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
@ConscryptMode(ConscryptMode.Mode.OFF)
public class UiSmokeTest {

    @Test
    public void phoneMainActivityShowsAllTabs() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity activity = controller.get();
        BottomNavigationView nav = activity.findViewById(R.id.nav_bottom);
        assertNotNull("Phone layout should use bottom navigation", nav);
        assertEquals(R.id.nav_home, nav.getSelectedItemId());
        assertNotNull(activity.getSupportFragmentManager().findFragmentById(R.id.content_container));

        int[] ids = {R.id.nav_learn, R.id.nav_train, R.id.nav_tools, R.id.nav_stats, R.id.nav_home};
        for (int id : ids) {
            nav.setSelectedItemId(id);
            activity.getSupportFragmentManager().executePendingTransactions();
            Fragment f = activity.getSupportFragmentManager().findFragmentById(R.id.content_container);
            assertNotNull("Tab " + id + " should show a fragment", f);
            assertNotNull("Tab " + id + " should have a view", f.getView());
        }
        controller.pause().stop().destroy();
    }

    @Test
    public void homeQuickCardsOpenTheirFeatures() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity activity = controller.get();
        View machine = activity.findViewById(R.id.cardQuickMm);
        View groups = activity.findViewById(R.id.cardQuickGroups);
        assertNotNull(machine);
        assertNotNull(groups);
        machine.performClick();
        Intent first = Shadows.shadowOf(activity).getNextStartedActivity();
        assertNotNull(first);
        assertEquals(MorseMachineActivity.class.getName(), first.getComponent().getClassName());
        groups.performClick();
        Intent second = Shadows.shadowOf(activity).getNextStartedActivity();
        assertNotNull(second);
        assertEquals(CopyPracticeActivity.class.getName(), second.getComponent().getClassName());
        assertEquals(CopyPracticeActivity.MODE_GROUPS,
                second.getStringExtra(CopyPracticeActivity.EXTRA_MODE));
        controller.pause().stop().destroy();
    }

    @Test
    @Config(qualifiers = "sw720dp-w1280dp-h800dp-land")
    public void tabletMainActivityUsesNavigationRail() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity activity = controller.get();
        NavigationRailView rail = activity.findViewById(R.id.nav_rail);
        assertNotNull("sw720dp layout should use a navigation rail", rail);
        rail.setSelectedItemId(R.id.nav_stats);
        activity.getSupportFragmentManager().executePendingTransactions();
        assertNotNull(activity.getSupportFragmentManager().findFragmentById(R.id.content_container));
        controller.pause().stop().destroy();
    }

    @Test
    public void kochPracticeScreenLaunches() {
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), KochPracticeActivity.class);
        i.putExtra(KochPracticeActivity.EXTRA_LESSON, 3);
        ActivityController<KochPracticeActivity> controller =
                Robolectric.buildActivity(KochPracticeActivity.class, i).setup();
        KochPracticeActivity activity = controller.get();
        assertNotNull(activity.findViewById(R.id.answerInput));
        assertNotNull(activity.findViewById(R.id.btnPlay));
        assertEquals(View.GONE, activity.findViewById(R.id.resultCard).getVisibility());
        controller.pause().stop().destroy();
    }

    @Test
    public void codeGroupsAndPlainTextScreensLaunch() {
        Intent groups = new Intent(ApplicationProvider.getApplicationContext(), CopyPracticeActivity.class);
        groups.putExtra(CopyPracticeActivity.EXTRA_MODE, CopyPracticeActivity.MODE_GROUPS);
        ActivityController<CopyPracticeActivity> c1 =
                Robolectric.buildActivity(CopyPracticeActivity.class, groups).setup();
        assertNotNull(c1.get().findViewById(R.id.modeChips));
        c1.pause().stop().destroy();

        Intent plain = new Intent(ApplicationProvider.getApplicationContext(), CopyPracticeActivity.class);
        plain.putExtra(CopyPracticeActivity.EXTRA_MODE, CopyPracticeActivity.MODE_PLAIN);
        ActivityController<CopyPracticeActivity> c2 =
                Robolectric.buildActivity(CopyPracticeActivity.class, plain).setup();
        assertEquals(View.VISIBLE, c2.get().findViewById(R.id.plainSettings).getVisibility());
        c2.pause().stop().destroy();
    }

    @Test
    public void dictationScreensLaunchForWordsAndCallsigns() {
        Intent words = new Intent(ApplicationProvider.getApplicationContext(), DictationActivity.class);
        words.putExtra(DictationActivity.EXTRA_KIND, DictationActivity.KIND_WORDS);
        ActivityController<DictationActivity> c1 =
                Robolectric.buildActivity(DictationActivity.class, words).setup();
        assertEquals(View.VISIBLE, c1.get().findViewById(R.id.sourceSection).getVisibility());
        c1.pause().stop().destroy();

        Intent calls = new Intent(ApplicationProvider.getApplicationContext(), DictationActivity.class);
        calls.putExtra(DictationActivity.EXTRA_KIND, DictationActivity.KIND_CALLSIGNS);
        ActivityController<DictationActivity> c2 =
                Robolectric.buildActivity(DictationActivity.class, calls).setup();
        assertEquals(View.GONE, c2.get().findViewById(R.id.sourceSection).getVisibility());
        c2.pause().stop().destroy();
    }

    @Test
    public void morseMachineScreenLaunches() {
        ActivityController<MorseMachineActivity> controller =
                Robolectric.buildActivity(MorseMachineActivity.class).setup();
        MorseMachineActivity activity = controller.get();
        assertNotNull(activity.findViewById(R.id.mmTargetChar));
        assertNotNull(activity.findViewById(R.id.mmAnswerInput));
        controller.pause().stop().destroy();
    }

    @Test
    public void qsoSimulationScreenLaunches() {
        ActivityController<QsoSimulationActivity> controller =
                Robolectric.buildActivity(QsoSimulationActivity.class).setup();
        QsoSimulationActivity activity = controller.get();
        assertNotNull(activity.findViewById(R.id.qsoStationCall));
        assertNotNull(activity.findViewById(R.id.qsoInputModeChips));
        assertNotNull(activity.findViewById(R.id.qsoSpeedChips));
        assertNotNull(activity.findViewById(R.id.advNoiseSwitch));
        controller.pause().stop().destroy();
    }

    @Test
    public void toolsAndSettingsScreensLaunch() {
        ActivityController<Text2CwActivity> c1 =
                Robolectric.buildActivity(Text2CwActivity.class).setup();
        assertNotNull(c1.get().findViewById(R.id.morseOutput));
        c1.pause().stop().destroy();

        ActivityController<CharacterTableActivity> c2 =
                Robolectric.buildActivity(CharacterTableActivity.class).setup();
        assertNotNull(c2.get().findViewById(R.id.charRecycler));
        c2.pause().stop().destroy();

        ActivityController<SettingsActivity> c3 =
                Robolectric.buildActivity(SettingsActivity.class).setup();
        assertNotNull(c3.get().findViewById(R.id.sliderCharSpeed));
        assertTrue(c3.get().findViewById(R.id.btnPreview).isEnabled());
        assertEquals("试听「CQ CQ DE BG8LNG K」",
                ((android.widget.TextView) c3.get().findViewById(R.id.btnPreview))
                        .getText().toString());
        c3.pause().stop().destroy();
    }

    @Test
    @Config(qualifiers = "sw720dp-w1280dp-h800dp-land")
    public void tabletPracticeScreensLaunch() {
        Intent i = new Intent(ApplicationProvider.getApplicationContext(), KochPracticeActivity.class);
        i.putExtra(KochPracticeActivity.EXTRA_LESSON, 1);
        ActivityController<KochPracticeActivity> c1 =
                Robolectric.buildActivity(KochPracticeActivity.class, i).setup();
        assertNotNull(c1.get().findViewById(R.id.btnSettings));
        c1.pause().stop().destroy();

        Intent ci = new Intent(ApplicationProvider.getApplicationContext(), CopyPracticeActivity.class);
        ci.putExtra(CopyPracticeActivity.EXTRA_MODE, CopyPracticeActivity.MODE_GROUPS);
        ActivityController<CopyPracticeActivity> c2 =
                Robolectric.buildActivity(CopyPracticeActivity.class, ci).setup();
        assertNotNull(c2.get().findViewById(R.id.modeChips));
        c2.pause().stop().destroy();
    }
}
