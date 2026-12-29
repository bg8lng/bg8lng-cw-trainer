package com.bg8lng.cwtrainer.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.audio.MorsePlayer;
import com.bg8lng.cwtrainer.core.CwSettings;
import com.bg8lng.cwtrainer.core.KochCourse;
import com.bg8lng.cwtrainer.core.MorseTimeline;
import com.bg8lng.cwtrainer.data.ProgressStore;
import com.bg8lng.cwtrainer.data.SettingsStore;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

/** Koch course overview: progress card, character preview and a 40-lesson grid. */
public class LearnFragment extends Fragment {

    private ProgressStore progress;
    private SettingsStore settings;
    private MorsePlayer previewPlayer;
    private LessonAdapter adapter;
    private TextView currentText;
    private LinearProgressIndicator progressBar;
    private ChipGroup charChips;
    private MaterialButton continueButton;
    private int shownLesson = -1;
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
        return inflater.inflate(R.layout.fragment_learn, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        shownLesson = -1;
        currentText = view.findViewById(R.id.learnCurrentText);
        progressBar = view.findViewById(R.id.learnProgress);
        charChips = view.findViewById(R.id.learnCharChips);
        continueButton = view.findViewById(R.id.btnLearnContinue);

        RecyclerView recycler = view.findViewById(R.id.lessonsRecycler);
        int columns = Math.max(2, getResources().getInteger(R.integer.lesson_columns));
        recycler.setLayoutManager(new GridLayoutManager(requireContext(), columns));
        adapter = new LessonAdapter(lesson -> openLesson(lesson));
        recycler.setAdapter(adapter);

        continueButton.setOnClickListener(v -> openLesson(progress.getCurrentLesson()));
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

    private void openLesson(int lesson) {
        Intent i = new Intent(requireContext(), KochPracticeActivity.class);
        i.putExtra(KochPracticeActivity.EXTRA_LESSON, KochCourse.clampLesson(lesson));
        startActivity(i);
    }

    private void refresh() {
        if (getView() == null) return;
        int current = progress.getCurrentLesson();
        int completed = progress.getCompletedLessons();
        currentText.setText(getString(R.string.learn_current_lesson, current, KochCourse.TOTAL_LESSONS));
        progressBar.setMax(KochCourse.TOTAL_LESSONS);
        progressBar.setProgressCompat(completed, true);
        continueButton.setText(getString(R.string.learn_continue, current));

        if (shownLesson != current) {
            shownLesson = current;
            buildCharChips(current);
        }

        List<LessonAdapter.LessonItem> items = new ArrayList<>();
        for (int l = 1; l <= KochCourse.TOTAL_LESSONS; l++) {
            items.add(new LessonAdapter.LessonItem(l, progress.getLessonBest(l),
                    progress.getLessonAttempts(l), l == current));
        }
        adapter.submit(items);
    }

    private void buildCharChips(int lesson) {
        charChips.removeAllViews();
        String active = KochCourse.activeChars(lesson);
        int bg = ContextCompat.getColor(requireContext(), R.color.md_primary_container);
        int fg = ContextCompat.getColor(requireContext(), R.color.md_on_primary_container);
        float minHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 34,
                getResources().getDisplayMetrics());
        for (int i = 0; i < active.length(); i++) {
            char c = active.charAt(i);
            Chip chip = new Chip(requireContext());
            chip.setText(String.valueOf(c));
            chip.setCheckable(false);
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setCloseIconVisible(false);
            chip.setChipIconVisible(false);
            chip.setEnsureMinTouchTargetSize(false);
            chip.setChipMinHeight(minHeight);
            chip.setChipBackgroundColor(ColorStateList.valueOf(bg));
            chip.setTextColor(fg);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            chip.setTypeface(Typeface.MONOSPACE);
            chip.setChipStrokeWidth(0f);
            chip.setContentDescription(String.valueOf(c));
            chip.setOnClickListener(v -> playChar(c));
            charChips.addView(chip);
        }
    }

    private void playChar(char c) {
        if (!resumed || previewPlayer == null) return;
        CwSettings s = settings.getCwSettings();
        previewPlayer.play(MorseTimeline.build(String.valueOf(c), s, 60), null);
    }
}
