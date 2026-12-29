package com.bg8lng.cwtrainer.ui;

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
import com.bg8lng.cwtrainer.audio.MorsePlayer;
import com.bg8lng.cwtrainer.core.CwSettings;
import com.bg8lng.cwtrainer.core.KochCourse;
import com.bg8lng.cwtrainer.core.MorseTimeline;
import com.bg8lng.cwtrainer.data.ProgressStore;
import com.bg8lng.cwtrainer.data.SessionRecord;
import com.bg8lng.cwtrainer.data.SettingsStore;
import com.bg8lng.cwtrainer.ui.widget.BarChartView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Statistics: totals, weekly chart, weakest characters and session history. */
public class StatsFragment extends Fragment {

    private ProgressStore progress;
    private SettingsStore settings;
    private MorsePlayer previewPlayer;
    private BarChartView weeklyChart;
    private LinearLayout masteryContainer;
    private TextView masteryEmpty;
    private LinearLayout historyContainer;
    private TextView historyEmpty;
    private boolean resumed;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        progress = new ProgressStore(requireContext());
        settings = new SettingsStore(requireContext());
        previewPlayer = new MorsePlayer();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_stats, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        weeklyChart = view.findViewById(R.id.weeklyChart);
        masteryContainer = view.findViewById(R.id.masteryContainer);
        masteryEmpty = view.findViewById(R.id.masteryEmpty);
        historyContainer = view.findViewById(R.id.historyContainer);
        historyEmpty = view.findViewById(R.id.historyEmpty);
    }

    @Override
    public void onResume() {
        super.onResume();
        resumed = true;
        refresh();
    }

    @Override
    public void onStop() {
        super.onStop();
        resumed = false;
        if (previewPlayer != null) previewPlayer.stop();
    }

    @Override
    public void onDestroy() {
        if (previewPlayer != null) previewPlayer.release();
        super.onDestroy();
    }

    private void refresh() {
        View view = getView();
        if (view == null) return;
        ProgressStore.Summary s = progress.getSummary();
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.CHINA);

        setText(view, R.id.statTotalMinutes, getString(R.string.stats_minutes_value,
                (int) (s.totalSeconds / 60)));
        setText(view, R.id.statTotalChars, nf.format(s.totalChars));
        setText(view, R.id.statAvgAccuracy, s.totalChars > 0
                ? getString(R.string.format_percent, (int) Math.round(s.avgAccuracyPct)) : "—");
        setText(view, R.id.statStreak, getString(R.string.stats_streak_value, s.streakDays));
        setText(view, R.id.statCompletedLessons, getString(R.string.stats_lessons_value,
                s.completedLessons, KochCourse.TOTAL_LESSONS));
        setText(view, R.id.statSessions, getString(R.string.stats_sessions_value, s.totalSessions));

        List<ProgressStore.DailyPoint> week = progress.getDailySeries(7);
        String[] labels = new String[week.size()];
        float[] values = new float[week.size()];
        int todayIndex = week.size() - 1;
        for (int i = 0; i < week.size(); i++) {
            ProgressStore.DailyPoint p = week.get(i);
            labels[i] = p.label;
            values[i] = p.seconds / 60f;
            if (p.today) todayIndex = i;
        }
        weeklyChart.setData(labels, values, todayIndex);

        buildMastery();
        buildHistory();
    }

    private void setText(View root, int id, CharSequence text) {
        TextView tv = root.findViewById(id);
        if (tv != null) tv.setText(text);
    }

    private void buildMastery() {
        masteryContainer.removeAllViews();
        List<ProgressStore.CharMastery> chars = progress.getWeakChars(8);
        if (chars.isEmpty()) {
            masteryEmpty.setVisibility(View.VISIBLE);
            masteryContainer.setVisibility(View.GONE);
            return;
        }
        masteryEmpty.setVisibility(View.GONE);
        masteryContainer.setVisibility(View.VISIBLE);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (ProgressStore.CharMastery cm : chars) {
            View row = inflater.inflate(R.layout.item_mastery_row, masteryContainer, false);
            TextView ch = row.findViewById(R.id.masteryChar);
            LinearProgressIndicator bar = row.findViewById(R.id.masteryProgress);
            TextView meta = row.findViewById(R.id.masteryMeta);
            ch.setText(String.valueOf(cm.ch));
            bar.setProgressCompat(cm.accuracyPct, false);
            int colorRes;
            if (cm.accuracyPct < 60) colorRes = R.color.md_error;
            else if (cm.accuracyPct < 80) colorRes = R.color.md_secondary;
            else colorRes = R.color.md_primary;
            bar.setIndicatorColor(ContextCompat.getColor(requireContext(), colorRes));
            meta.setText(getString(R.string.stats_mastery_meta, cm.accuracyPct, cm.attempts));
            row.setContentDescription(getString(R.string.stats_mastery_row,
                    cm.ch, cm.accuracyPct, cm.attempts));
            row.setOnClickListener(v -> playChar(cm.ch));
            masteryContainer.addView(row);
        }
    }

    private void buildHistory() {
        historyContainer.removeAllViews();
        List<SessionRecord> history = progress.getHistory(30);
        if (history.isEmpty()) {
            historyEmpty.setVisibility(View.VISIBLE);
            historyContainer.setVisibility(View.GONE);
            return;
        }
        historyEmpty.setVisibility(View.GONE);
        historyContainer.setVisibility(View.VISIBLE);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        SimpleDateFormat fmt = new SimpleDateFormat("M月d日 HH:mm", Locale.CHINA);
        for (SessionRecord r : history) {
            View row = inflater.inflate(R.layout.item_history_row, historyContainer, false);
            TextView title = row.findViewById(R.id.historyTitle);
            TextView detail = row.findViewById(R.id.historyDetail);
            TextView meta = row.findViewById(R.id.historyMeta);
            TextView accuracy = row.findViewById(R.id.historyAccuracy);
            title.setText(SessionRecord.modeLabel(r.mode));
            String date = fmt.format(new Date(r.timestamp));
            detail.setText(r.detail.isEmpty() ? date : r.detail + " · " + date);
            meta.setText(getString(R.string.history_meta, r.chars, r.seconds,
                    String.format(Locale.US, "%.1f", r.wpm)));
            accuracy.setText(getString(R.string.format_percent, (int) Math.round(r.accuracyPct)));
            int colorRes;
            if (r.accuracyPct >= 90) colorRes = R.color.md_success;
            else if (r.accuracyPct >= 75) colorRes = R.color.md_secondary;
            else colorRes = R.color.md_error;
            accuracy.setTextColor(ContextCompat.getColor(requireContext(), colorRes));
            historyContainer.addView(row);
        }
    }

    private void playChar(char c) {
        if (!resumed || previewPlayer == null) return;
        CwSettings s = settings.getCwSettings();
        previewPlayer.play(MorseTimeline.build(String.valueOf(c), s, 60), null);
    }
}
