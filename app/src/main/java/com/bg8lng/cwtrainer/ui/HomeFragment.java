package com.bg8lng.cwtrainer.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.core.KochCourse;
import com.bg8lng.cwtrainer.data.ProgressStore;
import com.bg8lng.cwtrainer.data.SessionRecord;
import com.bg8lng.cwtrainer.data.SettingsStore;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Dashboard: current Koch lesson, daily goal, quick start and recent sessions. */
public class HomeFragment extends Fragment {

    private ProgressStore progress;
    private SettingsStore settings;

    private TextView heroLesson;
    private TextView heroNewChars;
    private TextView heroProgressText;
    private LinearProgressIndicator heroProgress;
    private TextView dailyGoalText;
    private TextView dailyGoalStatus;
    private TextView streakText;
    private LinearProgressIndicator dailyGoalProgress;
    private TextView statChars;
    private TextView statAccuracy;
    private TextView statMinutes;
    private TextView statLessons;
    private LinearLayout recentContainer;
    private TextView recentEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        progress = new ProgressStore(requireContext());
        settings = new SettingsStore(requireContext());

        heroLesson = view.findViewById(R.id.homeHeroLesson);
        heroNewChars = view.findViewById(R.id.homeHeroNewChars);
        heroProgressText = view.findViewById(R.id.homeHeroProgressText);
        heroProgress = view.findViewById(R.id.homeHeroProgress);
        dailyGoalText = view.findViewById(R.id.dailyGoalText);
        dailyGoalStatus = view.findViewById(R.id.dailyGoalStatus);
        streakText = view.findViewById(R.id.streakText);
        dailyGoalProgress = view.findViewById(R.id.dailyGoalProgress);
        statChars = view.findViewById(R.id.statChars);
        statAccuracy = view.findViewById(R.id.statAccuracy);
        statMinutes = view.findViewById(R.id.statMinutes);
        statLessons = view.findViewById(R.id.statLessons);
        recentContainer = view.findViewById(R.id.recentContainer);
        recentEmpty = view.findViewById(R.id.recentEmpty);

        view.findViewById(R.id.btnContinueKoch).setOnClickListener(v -> openKoch(progress.getCurrentLesson()));
        view.findViewById(R.id.cardQuickMm).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), MorseMachineActivity.class)));
        view.findViewById(R.id.cardQuickGroups).setOnClickListener(v -> {
            Intent i = new Intent(requireContext(), CopyPracticeActivity.class);
            i.putExtra(CopyPracticeActivity.EXTRA_MODE, CopyPracticeActivity.MODE_GROUPS);
            startActivity(i);
        });
        view.findViewById(R.id.cardQuickWords).setOnClickListener(v -> {
            Intent i = new Intent(requireContext(), DictationActivity.class);
            i.putExtra(DictationActivity.EXTRA_KIND, DictationActivity.KIND_WORDS);
            startActivity(i);
        });
        view.findViewById(R.id.cardQuickText2Cw).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), Text2CwActivity.class)));
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void openKoch(int lesson) {
        Intent i = new Intent(requireContext(), KochPracticeActivity.class);
        i.putExtra(KochPracticeActivity.EXTRA_LESSON, KochCourse.clampLesson(lesson));
        startActivity(i);
    }

    private void refresh() {
        if (getView() == null) return;
        ProgressStore.Summary s = progress.getSummary();
        int currentLesson = s.currentLesson;
        heroLesson.setText(getString(R.string.home_hero_lesson, currentLesson, KochCourse.TOTAL_LESSONS));
        heroNewChars.setText(getString(R.string.home_hero_new_chars, KochCourse.newChars(currentLesson)));
        heroProgress.setMax(KochCourse.TOTAL_LESSONS);
        heroProgress.setProgressCompat(s.completedLessons, true);
        heroProgressText.setText(getString(R.string.home_hero_progress, s.completedLessons,
                KochCourse.TOTAL_LESSONS));

        int goalMin = settings.getDailyGoalMinutes();
        int todayMinutes = (int) Math.round(s.todaySeconds / 60.0);
        dailyGoalText.setText(getString(R.string.home_daily_progress, todayMinutes, goalMin));
        int percent = goalMin <= 0 ? 0 : (int) Math.min(100, Math.round(s.todaySeconds * 100.0 / (goalMin * 60)));
        dailyGoalProgress.setProgressCompat(percent, true);
        boolean done = s.todaySeconds >= goalMin * 60;
        if (done) {
            dailyGoalStatus.setText(R.string.home_daily_done);
        } else {
            int remaining = (int) Math.ceil((goalMin * 60 - s.todaySeconds) / 60.0);
            dailyGoalStatus.setText(getString(R.string.home_daily_remaining, Math.max(1, remaining)));
        }
        if (s.streakDays > 0) {
            streakText.setText(getString(R.string.home_streak, s.streakDays));
        } else {
            streakText.setText(R.string.home_streak_zero);
        }

        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.CHINA);
        statChars.setText(nf.format(s.totalChars));
        statAccuracy.setText(s.totalChars > 0
                ? getString(R.string.format_percent, (int) Math.round(s.avgAccuracyPct))
                : "—");
        statMinutes.setText(getString(R.string.home_stat_minutes_value, (int) (s.totalSeconds / 60)));
        statLessons.setText(getString(R.string.home_stat_lessons_value, s.completedLessons,
                KochCourse.TOTAL_LESSONS));

        recentContainer.removeAllViews();
        List<SessionRecord> history = progress.getHistory(4);
        recentEmpty.setVisibility(history.isEmpty() ? View.VISIBLE : View.GONE);
        if (history.isEmpty()) return;
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        SimpleDateFormat fmt = new SimpleDateFormat("M月d日 HH:mm", Locale.CHINA);
        for (SessionRecord r : history) {
            View row = inflater.inflate(R.layout.item_recent_session, recentContainer, false);
            TextView title = row.findViewById(R.id.recentTitle);
            TextView subtitle = row.findViewById(R.id.recentSubtitle);
            TextView accuracy = row.findViewById(R.id.recentAccuracy);
            title.setText(SessionRecord.modeLabel(r.mode));
            String date = fmt.format(new Date(r.timestamp));
            subtitle.setText(r.detail.isEmpty() ? date : r.detail + " · " + date);
            accuracy.setText(getString(R.string.format_percent, (int) Math.round(r.accuracyPct)));
            int colorRes;
            if (r.accuracyPct >= 90) colorRes = R.color.md_success;
            else if (r.accuracyPct >= 75) colorRes = R.color.md_secondary;
            else colorRes = R.color.md_error;
            accuracy.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
            recentContainer.addView(row);
        }
    }
}
