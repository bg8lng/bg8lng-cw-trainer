package com.bg8lng.cwtrainer.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.audio.MorsePlayer;
import com.bg8lng.cwtrainer.core.CopyScorer;
import com.bg8lng.cwtrainer.core.CwSettings;
import com.bg8lng.cwtrainer.core.KochCourse;
import com.bg8lng.cwtrainer.core.MorseMachine;
import com.bg8lng.cwtrainer.core.MorseTimeline;
import com.bg8lng.cwtrainer.data.ProgressStore;
import com.bg8lng.cwtrainer.data.SessionRecord;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Morse Machine: listen to one character, answer it, and let the adaptive
 * weighting choose what to practise next.
 */
public class MorseMachineActivity extends BaseCwActivity {

    @Override
    protected boolean countsLearningTime() {
        return true;
    }

    private ProgressStore progress;
    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<Character, Integer> badness = new LinkedHashMap<>();

    private int mmLesson = 1;
    private char currentChar = '?';
    private boolean started = false;
    private boolean resolved = false;
    private boolean currentHadError = false;
    private boolean autoAdvancePending = false;
    private int sessionQuestions = 0;
    private int sessionCorrect = 0;
    private long sessionStartMs = 0;
    private CwSettings lastAppliedSettings;

    private androidx.core.widget.NestedScrollView scrollView;
    private TextView mmLessonLabel;
    private TextView mmSpeedLabel;
    private TextView mmTotalStats;
    private MaterialButton btnLessonMinus;
    private MaterialButton btnLessonPlus;
    private MaterialButton btnSpeedMinus;
    private MaterialButton btnSpeedPlus;
    private MaterialButton btnMmReset;
    private MaterialButton btnMmReplay;
    private MaterialButton btnMmSkip;
    private TextView mmTargetChar;
    private TextView mmPromptSubtitle;
    private TextView mmSessionStats;
    private com.bg8lng.cwtrainer.ui.widget.MorseWaveView mmWave;
    private TextView mmFeedback;
    private TextInputEditText mmAnswerInput;
    private MaterialButton btnMmSubmit;
    private ChipGroup mmCandidates;
    private ChipGroup mmMasteryChips;

    private final Runnable nextRunnable = new Runnable() {
        @Override
        public void run() {
            if (!autoAdvancePending) return;
            autoAdvancePending = false;
            newCharacterAndPlay();
        }
    };

    private final Runnable replayRunnable = new Runnable() {
        @Override
        public void run() {
            if (!resolved && started) playCurrentChar();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_morse_machine);
        progress = new ProgressStore(this);
        bindViews();
        setupSettingsToolbar(toolbar, getString(R.string.mm_title));
        setupClicks();
        configureInput();
        loadLessonAndBadness();
        updateLabels();
        buildActiveChips();
        updateMasteryChips();
        updateSessionStats();
        updateTotalStats();
        mmFeedback.setText(R.string.mm_ready);
        setAnsweringEnabled(false);
        lastAppliedSettings = cwSettings;
    }

    private void bindViews() {
        toolbar = findViewById(R.id.toolbar);
        scrollView = findViewById(R.id.scrollView);
        mmLessonLabel = findViewById(R.id.mmLessonLabel);
        mmSpeedLabel = findViewById(R.id.mmSpeedLabel);
        mmTotalStats = findViewById(R.id.mmTotalStats);
        btnLessonMinus = findViewById(R.id.btnLessonMinus);
        btnLessonPlus = findViewById(R.id.btnLessonPlus);
        btnSpeedMinus = findViewById(R.id.btnSpeedMinus);
        btnSpeedPlus = findViewById(R.id.btnSpeedPlus);
        btnMmReset = findViewById(R.id.btnMmReset);
        btnMmReplay = findViewById(R.id.btnMmReplay);
        btnMmSkip = findViewById(R.id.btnMmSkip);
        mmTargetChar = findViewById(R.id.mmTargetChar);
        mmPromptSubtitle = findViewById(R.id.mmPromptSubtitle);
        mmSessionStats = findViewById(R.id.mmSessionStats);
        mmWave = findViewById(R.id.mmWave);
        mmFeedback = findViewById(R.id.mmFeedback);
        mmAnswerInput = findViewById(R.id.mmAnswerInput);
        btnMmSubmit = findViewById(R.id.btnMmSubmit);
        mmCandidates = findViewById(R.id.mmCandidates);
        mmMasteryChips = findViewById(R.id.mmMasteryChips);
    }

    private void configureInput() {
        mmAnswerInput.setSingleLine(true);
        mmAnswerInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        mmAnswerInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN)) {
                submitFromInput();
                return true;
            }
            return false;
        });
    }

    private void setupClicks() {
        btnLessonMinus.setOnClickListener(v -> changeLesson(-1));
        btnLessonPlus.setOnClickListener(v -> changeLesson(1));
        btnSpeedMinus.setOnClickListener(v -> changeSpeed(-1));
        btnSpeedPlus.setOnClickListener(v -> changeSpeed(1));
        btnMmReset.setOnClickListener(v -> confirmReset());
        btnMmReplay.setOnClickListener(v -> {
            if (started && !resolved) playCurrentChar();
        });
        btnMmSkip.setOnClickListener(v -> skipCharacter());
        btnMmSubmit.setOnClickListener(v -> submitFromInput());
    }

    private void loadLessonAndBadness() {
        mmLesson = settingsStore.getMmLesson();
        if (mmLesson <= 0) {
            mmLesson = progress.getCurrentLesson();
            settingsStore.setMmLesson(mmLesson);
        }
        mmLesson = KochCourse.clampLesson(mmLesson);
        badness.clear();
        badness.putAll(progress.getBadness());
        ensureActiveBadness();
    }

    private void ensureActiveBadness() {
        String active = KochCourse.activeChars(mmLesson);
        for (int i = 0; i < active.length(); i++) {
            char c = active.charAt(i);
            if (!badness.containsKey(c)) badness.put(c, MorseMachine.INITIAL_BADNESS);
        }
    }

    private int badnessOf(char c) {
        return MorseMachine.badnessOf(badness, c);
    }

    private void updateLabels() {
        mmLessonLabel.setText(getString(R.string.mm_lesson, mmLesson));
        mmSpeedLabel.setText(getString(R.string.mm_speed, cwSettings.getWpm()));
        updateTotalStats();
    }

    private void updateTotalStats() {
        if (mmTotalStats == null) return;
        mmTotalStats.setText(getString(R.string.mm_total_stats, progress.getMmCount()));
    }

    private void updateSessionStats() {
        if (mmSessionStats == null) return;
        if (sessionQuestions == 0) {
            mmSessionStats.setText(R.string.mm_session_stats_empty);
            return;
        }
        int acc = (int) Math.round(100.0 * sessionCorrect / sessionQuestions);
        long seconds = sessionStartMs > 0
                ? Math.max(1L, (System.currentTimeMillis() - sessionStartMs) / 1000L) : 1L;
        double wpm = (sessionQuestions / 5.0) / (seconds / 60.0);
        mmSessionStats.setText(getString(R.string.mm_session_stats, sessionQuestions, acc,
                String.format(Locale.US, "%.1f", wpm)));
    }

    private void buildActiveChips() {
        String active = KochCourse.activeChars(mmLesson);
        int bg = ContextCompat.getColor(this, R.color.md_primary_container);
        int fg = ContextCompat.getColor(this, R.color.md_on_primary_container);
        float minHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 36,
                getResources().getDisplayMetrics());
        mmCandidates.removeAllViews();
        for (int i = 0; i < active.length(); i++) {
            char c = active.charAt(i);
            Chip chip = new Chip(this);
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
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            chip.setTypeface(Typeface.MONOSPACE);
            chip.setChipStrokeWidth(0f);
            chip.setContentDescription(String.valueOf(c));
            chip.setOnClickListener(v -> {
                if (!started || resolved || autoAdvancePending) return;
                mmAnswerInput.setText(String.valueOf(c));
                submitAnswer(String.valueOf(c));
            });
            mmCandidates.addView(chip);
        }
    }

    private void updateMasteryChips() {
        String active = KochCourse.activeChars(mmLesson);
        int neutralBg = ContextCompat.getColor(this, R.color.md_surface_variant);
        int neutralFg = ContextCompat.getColor(this, R.color.md_on_surface_variant);
        int goodBg = ContextCompat.getColor(this, R.color.md_primary_container);
        int goodFg = ContextCompat.getColor(this, R.color.md_on_primary_container);
        int midBg = ContextCompat.getColor(this, R.color.md_secondary_container);
        int midFg = ContextCompat.getColor(this, R.color.md_on_secondary_container);
        int lowBg = ContextCompat.getColor(this, R.color.md_error_container);
        int lowFg = ContextCompat.getColor(this, R.color.md_on_error_container);
        float minHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 32,
                getResources().getDisplayMetrics());
        mmMasteryChips.removeAllViews();
        for (int i = 0; i < active.length(); i++) {
            char c = active.charAt(i);
            int b = badnessOf(c);
            boolean fresh = b >= MorseMachine.INITIAL_BADNESS;
            int mastery = MorseMachine.masteryPercent(b);
            Chip chip = new Chip(this);
            if (fresh) {
                chip.setText(getString(R.string.mm_char_new, String.valueOf(c)));
                chip.setChipBackgroundColor(ColorStateList.valueOf(neutralBg));
                chip.setTextColor(neutralFg);
                chip.setContentDescription(getString(R.string.mm_char_new_desc,
                        String.valueOf(c)));
            } else {
                chip.setText(getString(R.string.mm_char_item, String.valueOf(c), mastery));
                if (mastery >= 70) {
                    chip.setChipBackgroundColor(ColorStateList.valueOf(goodBg));
                    chip.setTextColor(goodFg);
                } else if (mastery >= 40) {
                    chip.setChipBackgroundColor(ColorStateList.valueOf(midBg));
                    chip.setTextColor(midFg);
                } else {
                    chip.setChipBackgroundColor(ColorStateList.valueOf(lowBg));
                    chip.setTextColor(lowFg);
                }
                chip.setContentDescription(getString(R.string.mm_char_item_desc,
                        String.valueOf(c), mastery));
            }
            chip.setCheckable(false);
            chip.setClickable(false);
            chip.setFocusable(false);
            chip.setCloseIconVisible(false);
            chip.setChipIconVisible(false);
            chip.setEnsureMinTouchTargetSize(false);
            chip.setChipMinHeight(minHeight);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            chip.setChipStrokeWidth(0f);
            mmMasteryChips.addView(chip);
        }
    }

    private void newCharacterAndPlay() {
        handler.removeCallbacks(nextRunnable);
        handler.removeCallbacks(replayRunnable);
        autoAdvancePending = false;
        String active = KochCourse.activeChars(mmLesson);
        if (active.isEmpty()) return;
        currentChar = MorseMachine.pickNext(active, badness, random);
        resolved = false;
        currentHadError = false;
        if (sessionStartMs == 0) sessionStartMs = System.currentTimeMillis();
        mmTargetChar.setText("?");
        mmTargetChar.setTextColor(ContextCompat.getColor(this, R.color.md_primary));
        mmPromptSubtitle.setText(R.string.mm_prompt_subtitle);
        mmFeedback.setText(R.string.mm_playing);
        mmFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_on_surface_variant));
        mmAnswerInput.setText("");
        mmAnswerInput.setEnabled(true);
        setAnsweringEnabled(true);
        updateSessionStats();
        playCurrentChar();
    }

    private void playCurrentChar() {
        if (!started || resolved || currentChar == '?') return;
        handler.removeCallbacks(replayRunnable);
        player.stop();
        mmWave.setActive(true);
        applyKeepScreenOn(true);
        if (!currentHadError) {
            mmFeedback.setText(R.string.mm_playing);
            mmFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_on_surface_variant));
        }
        player.play(MorseTimeline.build(String.valueOf(currentChar), cwSettings, 220),
                advancedPlaybackOptions(),
                new MorsePlayer.Listener() {
                    @Override
                    public void onFinished() {
                        mmWave.setActive(false);
                        applyKeepScreenOn(false);
                        if (!resolved && !currentHadError) {
                            mmFeedback.setText(R.string.mm_after_play);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        mmWave.setActive(false);
                        applyKeepScreenOn(false);
                        mmFeedback.setText(R.string.player_error);
                        mmFeedback.setTextColor(ContextCompat.getColor(
                                MorseMachineActivity.this, R.color.md_error));
                    }
                });
    }

    private void submitFromInput() {
        if (!started || resolved || autoAdvancePending) return;
        String raw = mmAnswerInput.getText() == null ? "" : mmAnswerInput.getText().toString();
        submitAnswer(raw);
    }

    private void submitAnswer(String raw) {
        if (!started || resolved || autoAdvancePending) return;
        String typed = CopyScorer.normalizeAnswer(raw);
        if (typed.length() != 1) {
            mmFeedback.setText(R.string.mm_need_answer);
            mmFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_on_surface_variant));
            return;
        }
        char guess = typed.charAt(0);
        handler.removeCallbacks(replayRunnable);
        player.stop();
        mmWave.setActive(false);
        applyKeepScreenOn(false);
        if (guess == currentChar) {
            handleCorrect();
        } else {
            handleWrong(typed);
        }
    }

    private void handleCorrect() {
        boolean hadError = currentHadError;
        int updated = MorseMachine.afterCorrect(badnessOf(currentChar), hadError);
        badness.put(currentChar, updated);
        progress.saveBadness(badness);
        progress.recordCharAttempt(currentChar, hadError);
        sessionQuestions++;
        if (!hadError) sessionCorrect++;
        resolved = true;
        mmTargetChar.setText(String.valueOf(currentChar));
        mmTargetChar.setTextColor(ContextCompat.getColor(this, R.color.md_success));
        mmFeedback.setText(getString(R.string.mm_correct, currentChar));
        mmFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_success));
        mmAnswerInput.setText("");
        setAnsweringEnabled(false);
        updateMasteryChips();
        updateSessionStats();
        updateTotalStats();
        hapticSuccess();
        autoAdvancePending = true;
        handler.removeCallbacks(nextRunnable);
        handler.postDelayed(nextRunnable, 650);
    }

    private void handleWrong(String typed) {
        currentHadError = true;
        int updated = MorseMachine.afterWrong(badnessOf(currentChar));
        badness.put(currentChar, updated);
        progress.saveBadness(badness);
        updateMasteryChips();
        mmTargetChar.setText("?");
        mmTargetChar.setTextColor(ContextCompat.getColor(this, R.color.md_primary));
        mmFeedback.setText(getString(R.string.mm_wrong, typed));
        mmFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_error));
        mmAnswerInput.setText("");
        mmAnswerInput.setEnabled(true);
        setAnsweringEnabled(true);
        hapticError();
        handler.removeCallbacks(replayRunnable);
        handler.postDelayed(replayRunnable, 650);
    }

    private void skipCharacter() {
        if (!started || resolved || autoAdvancePending) return;
        handler.removeCallbacks(replayRunnable);
        player.stop();
        mmWave.setActive(false);
        applyKeepScreenOn(false);
        resolved = true;
        currentHadError = true;
        int updated = MorseMachine.afterSkip(badnessOf(currentChar));
        badness.put(currentChar, updated);
        progress.saveBadness(badness);
        progress.recordCharAttempt(currentChar, true);
        sessionQuestions++;
        mmTargetChar.setText(String.valueOf(currentChar));
        mmTargetChar.setTextColor(ContextCompat.getColor(this, R.color.md_error));
        mmFeedback.setText(getString(R.string.mm_skip_reveal, currentChar));
        mmFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_error));
        mmAnswerInput.setText("");
        setAnsweringEnabled(false);
        updateMasteryChips();
        updateSessionStats();
        updateTotalStats();
        hapticError();
        autoAdvancePending = true;
        handler.removeCallbacks(nextRunnable);
        handler.postDelayed(nextRunnable, 950);
    }

    private void setAnsweringEnabled(boolean enabled) {
        if (mmAnswerInput != null) mmAnswerInput.setEnabled(enabled);
        if (btnMmSubmit != null) btnMmSubmit.setEnabled(enabled);
        if (btnMmReplay != null) btnMmReplay.setEnabled(enabled);
        if (btnMmSkip != null) btnMmSkip.setEnabled(enabled);
        if (mmCandidates != null) {
            for (int i = 0; i < mmCandidates.getChildCount(); i++) {
                mmCandidates.getChildAt(i).setEnabled(enabled);
            }
        }
    }

    private void changeLesson(int delta) {
        int next = KochCourse.clampLesson(mmLesson + delta);
        if (next == mmLesson) return;
        player.stop();
        handler.removeCallbacks(nextRunnable);
        handler.removeCallbacks(replayRunnable);
        autoAdvancePending = false;
        mmLesson = next;
        settingsStore.setMmLesson(mmLesson);
        ensureActiveBadness();
        sessionQuestions = 0;
        sessionCorrect = 0;
        sessionStartMs = 0;
        updateLabels();
        buildActiveChips();
        updateMasteryChips();
        updateSessionStats();
        mmWave.setActive(false);
        applyKeepScreenOn(false);
        newCharacterAndPlay();
    }

    private void changeSpeed(int delta) {
        int wpm = cwSettings.getWpm();
        int target = CwSettings.clamp(wpm + delta, CwSettings.MIN_WPM, CwSettings.MAX_WPM);
        if (target == wpm) return;
        settingsStore.setCharSpeed(target);
        cwSettings = settingsStore.getCwSettings();
        lastAppliedSettings = cwSettings;
        updateLabels();
        if (!resolved && started) {
            playCurrentChar();
        }
    }

    private void confirmReset() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.mm_reset_confirm_title)
                .setMessage(R.string.mm_reset_confirm_body)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.common_retry, (dialog, which) -> {
                    badness.clear();
                    ensureActiveBadness();
                    progress.saveBadness(badness);
                    updateMasteryChips();
                    showSnackbar(getString(R.string.mm_reset_done));
                })
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!started) {
            started = true;
            newCharacterAndPlay();
        } else if (autoAdvancePending) {
            autoAdvancePending = false;
            newCharacterAndPlay();
        }
    }

    @Override
    protected void onPlaybackStopped() {
        if (mmWave == null) return;
        mmWave.setActive(false);
        applyKeepScreenOn(false);
        handler.removeCallbacks(nextRunnable);
        handler.removeCallbacks(replayRunnable);
        if (!resolved && !currentHadError) {
            mmFeedback.setText(R.string.mm_after_play);
            mmFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_on_surface_variant));
        }
    }

    @Override
    protected void onSettingsUpdated() {
        if (mmLessonLabel == null) return;
        if (lastAppliedSettings == null) lastAppliedSettings = cwSettings;
        if (!lastAppliedSettings.equals(cwSettings)) {
            lastAppliedSettings = cwSettings;
        }
        updateLabels();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (isFinishing() && started && sessionQuestions > 0) {
            long seconds = sessionStartMs > 0
                    ? Math.max(1L, (System.currentTimeMillis() - sessionStartMs) / 1000L) : 1L;
            int errors = sessionQuestions - sessionCorrect;
            double acc = 100.0 * sessionCorrect / sessionQuestions;
            double wpm = (sessionQuestions / 5.0) / (seconds / 60.0);
            progress.recordSession(SessionRecord.MODE_MACHINE,
                    getString(R.string.koch_title, mmLesson), sessionQuestions, errors, acc,
                    seconds, wpm, null);
        }
        super.onDestroy();
    }
}
