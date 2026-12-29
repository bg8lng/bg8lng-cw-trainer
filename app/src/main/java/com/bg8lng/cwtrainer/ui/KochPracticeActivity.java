package com.bg8lng.cwtrainer.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.audio.MorsePlayer;
import com.bg8lng.cwtrainer.core.CopyResult;
import com.bg8lng.cwtrainer.core.CopyScorer;
import com.bg8lng.cwtrainer.core.CwSettings;
import com.bg8lng.cwtrainer.core.KochCourse;
import com.bg8lng.cwtrainer.core.MorseTable;
import com.bg8lng.cwtrainer.core.MorseTimeline;
import com.bg8lng.cwtrainer.data.ProgressStore;
import com.bg8lng.cwtrainer.data.SessionRecord;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * One Koch lesson. It starts in "learn" mode where the new characters can be
 * listened to and recognised without being graded. The timed copy test
 * ("听抄检测") is a separate mode reachable with the chip or the dedicated
 * button. Any foreground time in either mode counts toward the daily goal.
 */
public class KochPracticeActivity extends BaseCwActivity {

    public static final String EXTRA_LESSON = "extra_lesson";

    private enum Phase { READY, PLAYING, FINISHED, RESULT }

    private enum Mode { LEARN, TEST }

    @Override
    protected boolean countsLearningTime() {
        return true;
    }

    private ProgressStore progress;
    private final Random random = new Random();
    private int lesson = 1;
    private Mode uiMode = Mode.LEARN;
    private boolean suppressModeCallback = false;
    private Phase phase = Phase.READY;
    private CwSettings sessionSettings;
    private CwSettings lastAppliedSettings;
    private String sentText = "";
    private MorseTimeline timeline;
    private CopyResult lastResult;
    private int lastBestAfter = -1;

    private char learnChar = '?';
    private char learnSelected = '?';
    private boolean learnAnswered = false;
    private boolean learnPlaying = false;
    private boolean learnHadError = false;
    private boolean learnAutoAdvancePending = false;
    private final Handler learnHandler = new Handler(Looper.getMainLooper());
    private final Runnable learnNextRunnable = new Runnable() {
        @Override
        public void run() {
            if (uiMode != Mode.LEARN || !learnAutoAdvancePending) return;
            learnAutoAdvancePending = false;
            startNextLearnCharacter();
        }
    };
    private final Runnable learnReplayRunnable = new Runnable() {
        @Override
        public void run() {
            if (uiMode != Mode.LEARN || learnPlaying || learnAnswered) return;
            learnSelected = '?';
            updateLearnButtons();
            playLearnAudio();
        }
    };

    private androidx.core.widget.NestedScrollView scrollView;
    private TextView lessonEyebrow;
    private TextView lessonBestBadge;
    private TextView lessonNewChar;
    private TextView lessonDesc;
    private ChipGroup lessonChars;
    private ChipGroup durationChips;
    private TextView kochDurationTitle;
    private ChipGroup kochModeChips;
    private TextView settingsSummary;
    private MaterialButton btnSettings;

    private View playerCard;
    private TextView playerTitle;
    private TextView playerStatus;
    private LinearProgressIndicator playerProgress;
    private com.bg8lng.cwtrainer.ui.widget.MorseWaveView waveView;
    private MaterialButton btnPlay;
    private MaterialButton btnStop;

    private View inputCard;
    private TextInputLayout inputLayout;
    private TextInputEditText answerInput;
    private TextView inputHelper;
    private TextView inputFeedback;
    private MaterialButton btnCheck;
    private MaterialButton btnClear;

    private View resultCard;
    private TextView resultAccuracy;
    private TextView resultBadge;
    private TextView resultSummary;
    private TextView resultWpm;
    private TextView resultWpmLabel;
    private TextView resultTime;
    private TextView resultTimeLabel;
    private TextView resultExtra;
    private TextView resultExtraLabel;
    private TextView resultSent;
    private TextView resultReceived;
    private TextView resultGroupsTitle;
    private ChipGroup resultGroups;
    private MaterialButton btnResultPrimary;
    private MaterialButton btnResultSecondary;

    private View kochLearnPanel;
    private LinearLayout kochNewCharsContainer;
    private TextView kochPracticeChar;
    private TextView kochPracticePattern;
    private TextView kochPracticeFeedback;
    private ChipGroup kochPracticeOptions;
    private MaterialButton btnKochPracticePlay;
    private MaterialButton btnKochPracticeNext;
    private MaterialButton btnKochStartTest;
    private View advancedOptionsCard;
    private CopyInputController copyInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_koch_practice);
        progress = new ProgressStore(this);
        lesson = KochCourse.clampLesson(getIntent().getIntExtra(EXTRA_LESSON, 1));
        bindViews();
        setupSettingsToolbar(toolbar, getString(R.string.koch_title, lesson));
        copyInput = new CopyInputController(this);
        setupChips();
        setupLearnPanel();
        updateLessonHeader();
        applyModeChange(Mode.LEARN);
        lastAppliedSettings = cwSettings;
    }

    private void bindViews() {
        toolbar = findViewById(R.id.toolbar);
        scrollView = findViewById(R.id.scrollView);
        lessonEyebrow = findViewById(R.id.lessonEyebrow);
        lessonBestBadge = findViewById(R.id.lessonBestBadge);
        lessonNewChar = findViewById(R.id.lessonNewChar);
        lessonDesc = findViewById(R.id.lessonDesc);
        lessonChars = findViewById(R.id.lessonChars);
        durationChips = findViewById(R.id.durationChips);
        kochDurationTitle = findViewById(R.id.kochDurationTitle);
        kochModeChips = findViewById(R.id.kochModeChips);
        settingsSummary = findViewById(R.id.settingsSummary);
        btnSettings = findViewById(R.id.btnSettings);

        playerCard = findViewById(R.id.playerCard);
        playerTitle = findViewById(R.id.playerTitle);
        playerStatus = findViewById(R.id.playerStatus);
        playerProgress = findViewById(R.id.playerProgress);
        waveView = findViewById(R.id.waveView);
        btnPlay = findViewById(R.id.btnPlay);
        btnStop = findViewById(R.id.btnStop);

        inputCard = findViewById(R.id.inputCard);
        inputLayout = findViewById(R.id.inputLayout);
        answerInput = findViewById(R.id.answerInput);
        inputHelper = findViewById(R.id.inputHelper);
        inputFeedback = findViewById(R.id.inputFeedback);
        btnCheck = findViewById(R.id.btnCheck);
        btnClear = findViewById(R.id.btnClear);

        resultCard = findViewById(R.id.resultCard);
        resultAccuracy = findViewById(R.id.resultAccuracy);
        resultBadge = findViewById(R.id.resultBadge);
        resultSummary = findViewById(R.id.resultSummary);
        resultWpm = findViewById(R.id.resultWpm);
        resultWpmLabel = findViewById(R.id.resultWpmLabel);
        resultTime = findViewById(R.id.resultTime);
        resultTimeLabel = findViewById(R.id.resultTimeLabel);
        resultExtra = findViewById(R.id.resultExtra);
        resultExtraLabel = findViewById(R.id.resultExtraLabel);
        resultSent = findViewById(R.id.resultSent);
        resultReceived = findViewById(R.id.resultReceived);
        resultGroupsTitle = findViewById(R.id.resultGroupsTitle);
        resultGroups = findViewById(R.id.resultGroups);
        btnResultPrimary = findViewById(R.id.btnResultPrimary);
        btnResultSecondary = findViewById(R.id.btnResultSecondary);

        kochLearnPanel = findViewById(R.id.kochLearnPanel);
        kochNewCharsContainer = findViewById(R.id.kochNewCharsContainer);
        kochPracticeChar = findViewById(R.id.kochPracticeChar);
        kochPracticePattern = findViewById(R.id.kochPracticePattern);
        kochPracticeFeedback = findViewById(R.id.kochPracticeFeedback);
        kochPracticeOptions = findViewById(R.id.kochPracticeOptions);
        btnKochPracticePlay = findViewById(R.id.btnKochPracticePlay);
        btnKochPracticeNext = findViewById(R.id.btnKochPracticeNext);
        btnKochStartTest = findViewById(R.id.btnKochStartTest);
        advancedOptionsCard = findViewById(R.id.advancedOptionsCard);

        playerTitle.setText(R.string.player_title_send);
        inputHelper.setText(R.string.input_helper_copy);
        inputLayout.setHint(getString(R.string.input_hint));
    }

    private void setupChips() {
        kochModeChips.check(R.id.chipKochLearn);
        kochModeChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (suppressModeCallback || checkedIds.isEmpty()) return;
            Mode target = checkedIds.get(0) == R.id.chipKochTest ? Mode.TEST : Mode.LEARN;
            if (target != uiMode) applyModeChange(target);
        });
        durationChips.check(durationChipId(settingsStore.getKochDurationMin()));
        durationChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int minutes = durationForChip(checkedIds.get(0));
            if (minutes != settingsStore.getKochDurationMin()) {
                settingsStore.setKochDurationMin(minutes);
            }
            if (uiMode == Mode.TEST && phase == Phase.READY) {
                prepareSession();
            }
        });
        btnSettings.setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        btnPlay.setOnClickListener(v -> onPlayClicked());
        btnStop.setOnClickListener(v -> onStopClicked());
        btnCheck.setOnClickListener(v -> onCheckClicked());
        btnClear.setOnClickListener(v -> {
            answerInput.setText("");
            inputFeedback.setVisibility(View.GONE);
            answerInput.requestFocus();
        });
        btnResultPrimary.setOnClickListener(v -> onResultPrimary());
        btnResultSecondary.setOnClickListener(v -> finish());
    }

    private void setupLearnPanel() {
        btnKochPracticePlay.setOnClickListener(v -> onLearnPlayClicked());
        btnKochPracticeNext.setOnClickListener(v -> onLearnNextClicked());
        btnKochStartTest.setOnClickListener(v -> setModeFromCode(Mode.TEST));
    }

    private static int durationChipId(int minutes) {
        if (minutes == 2) return R.id.chipDur2;
        if (minutes == 3) return R.id.chipDur3;
        if (minutes == 5) return R.id.chipDur5;
        return R.id.chipDur1;
    }

    private static int durationForChip(int chipId) {
        if (chipId == R.id.chipDur2) return 2;
        if (chipId == R.id.chipDur3) return 3;
        if (chipId == R.id.chipDur5) return 5;
        return 1;
    }

    private void updateLessonHeader() {
        toolbar.setTitle(getString(R.string.koch_title, lesson));
        lessonEyebrow.setText(getString(R.string.koch_eyebrow, lesson, KochCourse.TOTAL_LESSONS));
        lessonNewChar.setText(KochCourse.newChars(lesson));
        buildNewCharRows();
        int best = progress.getLessonBest(lesson);
        lessonBestBadge.setText(best >= 0
                ? getString(R.string.format_best_percent, best)
                : getString(R.string.koch_not_practiced));

        lessonChars.removeAllViews();
        String active = KochCourse.activeChars(lesson);
        int chipBg = ContextCompat.getColor(this, R.color.md_primary_container);
        int chipFg = ContextCompat.getColor(this, R.color.md_on_primary_container);
        float minHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 34,
                getResources().getDisplayMetrics());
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
            chip.setChipBackgroundColor(ColorStateList.valueOf(chipBg));
            chip.setTextColor(chipFg);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            chip.setTypeface(Typeface.MONOSPACE);
            chip.setChipStrokeWidth(0f);
            chip.setContentDescription(String.valueOf(c));
            chip.setOnClickListener(v -> {
                if (uiMode == Mode.TEST && phase == Phase.PLAYING) return;
                if (uiMode == Mode.LEARN) stopLearnAudioForPreview();
                playPreview(String.valueOf(c), 60);
            });
            lessonChars.addView(chip);
        }
        buildLearnOptionChips();
    }

    /** Options offered in the learn-mode listening recognition practice. */
    private void buildLearnOptionChips() {
        kochPracticeOptions.removeAllViews();
        String active = KochCourse.activeChars(lesson);
        int bg = ContextCompat.getColor(this, R.color.md_primary_container);
        int fg = ContextCompat.getColor(this, R.color.md_on_primary_container);
        float minHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 44,
                getResources().getDisplayMetrics());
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
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            chip.setTypeface(Typeface.MONOSPACE);
            chip.setChipStrokeWidth(0f);
            chip.setContentDescription(String.valueOf(c));
            chip.setOnClickListener(v -> onLearnOptionClicked(c));
            kochPracticeOptions.addView(chip);
        }
        updateLearnButtons();
    }

    /** Rebuilds the "learn the new character" rows in the learn panel. */
    private void buildNewCharRows() {
        kochNewCharsContainer.removeAllViews();
        String fresh = KochCourse.newChars(lesson).replace(" ", "");
        for (int i = 0; i < fresh.length(); i++) {
            char c = fresh.charAt(i);
            View row = getLayoutInflater().inflate(R.layout.item_koch_new_char,
                    kochNewCharsContainer, false);
            TextView symbol = row.findViewById(R.id.newCharSymbol);
            TextView pattern = row.findViewById(R.id.newCharPattern);
            MaterialButton listen = row.findViewById(R.id.newCharListen);
            symbol.setText(String.valueOf(c));
            pattern.setText(getString(R.string.koch_practice_pattern_format,
                    MorseTable.pattern(c)));
            listen.setOnClickListener(v -> {
                if (uiMode != Mode.LEARN) return;
                stopLearnAudioForPreview();
                playPreview(String.valueOf(c), 60);
            });
            kochNewCharsContainer.addView(row);
        }
    }

    private void setModeFromCode(Mode target) {
        int chipId = target == Mode.TEST ? R.id.chipKochTest : R.id.chipKochLearn;
        if (kochModeChips.getCheckedChipId() != chipId) {
            suppressModeCallback = true;
            kochModeChips.check(chipId);
            suppressModeCallback = false;
        }
        if (uiMode != target) {
            applyModeChange(target);
        }
    }

    private void applyModeChange(Mode target) {
        player.stop();
        previewPlayer.stop();
        learnHandler.removeCallbacks(learnNextRunnable);
        learnHandler.removeCallbacks(learnReplayRunnable);
        learnAutoAdvancePending = false;
        learnPlaying = false;
        if (waveView != null) waveView.setActive(false);
        applyKeepScreenOn(false);
        uiMode = target;
        if (target == Mode.TEST) {
            configureModeUI();
            prepareSession();
        } else {
            phase = Phase.READY;
            lastResult = null;
            configureModeUI();
            resetLearnPractice();
        }
    }

    private void configureModeUI() {
        boolean learn = uiMode == Mode.LEARN;
        kochLearnPanel.setVisibility(learn ? View.VISIBLE : View.GONE);
        if (advancedOptionsCard != null) {
            advancedOptionsCard.setVisibility(learn ? View.GONE : View.VISIBLE);
        }
        kochDurationTitle.setVisibility(learn ? View.GONE : View.VISIBLE);
        durationChips.setVisibility(learn ? View.GONE : View.VISIBLE);
        if (learn) {
            playerCard.setVisibility(View.GONE);
            inputCard.setVisibility(View.GONE);
            resultCard.setVisibility(View.GONE);
            lessonDesc.setText(R.string.koch_learn_mode_desc);
            durationChips.setEnabled(false);
        } else {
            playerCard.setVisibility(View.VISIBLE);
            inputCard.setVisibility(View.VISIBLE);
            resultCard.setVisibility(View.GONE);
            lessonDesc.setText(getString(R.string.koch_desc,
                    KochCourse.activeChars(lesson).length()));
            durationChips.setEnabled(true);
        }
        updateSettingsSummary();
    }

    private void resetLearnPractice() {
        learnHandler.removeCallbacks(learnNextRunnable);
        learnHandler.removeCallbacks(learnReplayRunnable);
        player.stop();
        learnPlaying = false;
        learnAutoAdvancePending = false;
        learnHadError = false;
        learnChar = '?';
        learnSelected = '?';
        learnAnswered = false;
        applyKeepScreenOn(false);
        kochPracticeChar.setTextColor(ContextCompat.getColor(this, R.color.md_primary));
        kochPracticeFeedback.setText(R.string.koch_practice_ready);
        kochPracticeFeedback.setTextColor(ContextCompat.getColor(this,
                R.color.md_on_surface_variant));
        updateLearnButtons();
    }

    private void updateLearnButtons() {
        boolean hasChar = learnChar != '?';
        boolean showAnswer = hasChar && learnAnswered;
        kochPracticeChar.setText(showAnswer
                ? String.valueOf(learnChar) : getString(R.string.koch_practice_placeholder));
        kochPracticeChar.setTextColor(ContextCompat.getColor(this,
                showAnswer ? R.color.md_success : R.color.md_primary));
        kochPracticePattern.setText(showAnswer
                ? getString(R.string.koch_practice_pattern_format, MorseTable.pattern(learnChar))
                : "");
        btnKochPracticePlay.setText(hasChar
                ? R.string.koch_practice_btn_replay : R.string.koch_practice_btn_play);
        boolean busy = learnPlaying || learnAutoAdvancePending;
        btnKochPracticePlay.setEnabled(!busy);
        btnKochPracticeNext.setEnabled(!busy);
        boolean optionsEnabled = hasChar && !busy && !learnAnswered;
        int normalBg = ContextCompat.getColor(this, R.color.md_primary_container);
        int normalFg = ContextCompat.getColor(this, R.color.md_on_primary_container);
        int okBg = ContextCompat.getColor(this, R.color.md_success_container);
        int okFg = ContextCompat.getColor(this, R.color.md_on_success_container);
        int errBg = ContextCompat.getColor(this, R.color.md_error_container);
        int errFg = ContextCompat.getColor(this, R.color.md_on_error_container);
        for (int i = 0; i < kochPracticeOptions.getChildCount(); i++) {
            Chip chip = (Chip) kochPracticeOptions.getChildAt(i);
            if (chip.getText() == null || chip.getText().length() == 0) continue;
            char opt = chip.getText().charAt(0);
            boolean isCorrect = showAnswer && opt == learnChar;
            boolean isWrongPick = !showAnswer && hasChar && learnSelected != '?'
                    && opt == learnSelected;
            if (isCorrect) {
                chip.setChipBackgroundColor(ColorStateList.valueOf(okBg));
                chip.setTextColor(okFg);
            } else if (isWrongPick) {
                chip.setChipBackgroundColor(ColorStateList.valueOf(errBg));
                chip.setTextColor(errFg);
            } else {
                chip.setChipBackgroundColor(ColorStateList.valueOf(normalBg));
                chip.setTextColor(normalFg);
            }
            chip.setEnabled(optionsEnabled);
            chip.setAlpha((optionsEnabled || learnAnswered) ? 1f : 0.5f);
        }
    }

    private char pickLearnChar() {
        String active = KochCourse.activeChars(lesson);
        String fresh = KochCourse.newChars(lesson).replace(" ", "");
        String pool = (random.nextFloat() < 0.55f && !fresh.isEmpty()) ? fresh : active;
        if (pool.isEmpty()) pool = active;
        char picked = pool.charAt(random.nextInt(pool.length()));
        if (picked == learnChar && active.length() > 1) {
            int idx = active.indexOf(picked);
            picked = active.charAt((idx + 1) % active.length());
        }
        return picked;
    }

    private void onLearnPlayClicked() {
        if (uiMode != Mode.LEARN || learnPlaying || learnAutoAdvancePending) return;
        learnHandler.removeCallbacks(learnReplayRunnable);
        learnSelected = '?';
        if (learnChar == '?') {
            learnChar = pickLearnChar();
            learnSelected = '?';
            learnAnswered = false;
            learnHadError = false;
        }
        updateLearnButtons();
        playLearnAudio();
    }

    private void onLearnNextClicked() {
        if (uiMode != Mode.LEARN || learnPlaying || learnAutoAdvancePending) return;
        learnHandler.removeCallbacks(learnReplayRunnable);
        learnHandler.removeCallbacks(learnNextRunnable);
        startNextLearnCharacter();
    }

    private void startNextLearnCharacter() {
        if (uiMode != Mode.LEARN) return;
        learnHandler.removeCallbacks(learnReplayRunnable);
        learnChar = pickLearnChar();
        learnSelected = '?';
        learnAnswered = false;
        learnHadError = false;
        updateLearnButtons();
        playLearnAudio();
    }

    private void onLearnOptionClicked(char option) {
        if (uiMode != Mode.LEARN || learnPlaying || learnChar == '?'
                || learnAnswered || learnAutoAdvancePending) return;
        learnHandler.removeCallbacks(learnReplayRunnable);
        learnHandler.removeCallbacks(learnNextRunnable);
        if (option == learnChar) {
            learnSelected = option;
            learnAnswered = true;
            learnHadError = false;
            learnAutoAdvancePending = true;
            updateLearnButtons();
            kochPracticeFeedback.setText(getString(R.string.koch_practice_correct,
                    String.valueOf(learnChar)));
            kochPracticeFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_success));
            hapticSuccess();
            learnHandler.postDelayed(learnNextRunnable, 650);
        } else {
            learnSelected = option;
            learnAnswered = false;
            learnHadError = true;
            updateLearnButtons();
            kochPracticeFeedback.setText(getString(R.string.koch_practice_wrong,
                    String.valueOf(option)));
            kochPracticeFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_error));
            hapticError();
            learnHandler.postDelayed(learnReplayRunnable, 650);
        }
    }

    private void playLearnAudio() {
        if (uiMode != Mode.LEARN || learnChar == '?' || learnPlaying) return;
        learnPlaying = true;
        updateLearnButtons();
        if (!learnAnswered && !learnHadError) {
            kochPracticeFeedback.setText(R.string.koch_practice_playing);
            kochPracticeFeedback.setTextColor(ContextCompat.getColor(this,
                    R.color.md_on_surface_variant));
        }
        applyKeepScreenOn(true);
        player.play(MorseTimeline.build(String.valueOf(learnChar), cwSettings, 240),
                new MorsePlayer.Listener() {
                    @Override
                    public void onFinished() {
                        if (uiMode != Mode.LEARN || !learnPlaying) return;
                        learnPlaying = false;
                        applyKeepScreenOn(false);
                        updateLearnButtons();
                        if (!learnAnswered && !learnHadError) {
                            kochPracticeFeedback.setText(R.string.koch_practice_finished_hidden);
                            kochPracticeFeedback.setTextColor(ContextCompat.getColor(
                                    KochPracticeActivity.this, R.color.md_on_surface_variant));
                        }
                    }

                    @Override
                    public void onError(String message) {
                        learnPlaying = false;
                        applyKeepScreenOn(false);
                        updateLearnButtons();
                        kochPracticeFeedback.setText(R.string.player_error);
                        showSnackbar(message);
                    }
                });
    }

    private void stopLearnAudioForPreview() {
        if (!learnPlaying) return;
        player.stop();
        learnPlaying = false;
        applyKeepScreenOn(false);
        updateLearnButtons();
        if (!learnAnswered && !learnHadError) {
            kochPracticeFeedback.setText(R.string.koch_practice_stopped);
            kochPracticeFeedback.setTextColor(ContextCompat.getColor(this,
                    R.color.md_on_surface_variant));
        }
    }

    private void prepareSession() {
        sessionSettings = cwSettings != null ? cwSettings : settingsStore.getCwSettings();
        sentText = KochCourse.generateSession(lesson, settingsStore.getKochDurationMin(),
                sessionSettings, random);
        if (copyInput != null) copyInput.setCandidates(sentText);
        timeline = MorseTimeline.build(sentText, sessionSettings, MorseTimeline.DEFAULT_LEAD_IN_MS);
        lastResult = null;
        lastBestAfter = -1;
        phase = Phase.READY;
        player.stop();
        waveView.setActive(false);
        playerProgress.setProgressCompat(0, false);
        playerStatus.setText(getString(R.string.player_ready_koch, timeline.getChars().size() > 0
                        ? sentText.split(" ").length : 0, timeline.getChars().size()));
        btnPlay.setText(R.string.btn_start_send);
        btnPlay.setEnabled(true);
        btnStop.setEnabled(false);
        answerInput.setText("");
        answerInput.setEnabled(true);
        inputFeedback.setVisibility(View.GONE);
        btnCheck.setEnabled(false);
        btnClear.setEnabled(true);
        resultCard.setVisibility(View.GONE);
        playerCard.setVisibility(View.VISIBLE);
        inputCard.setVisibility(View.VISIBLE);
        durationChips.setEnabled(true);
        applyKeepScreenOn(false);
        updateSettingsSummary();
    }

    private void updateSettingsSummary() {
        CwSettings s = sessionSettings;
        if (s == null || phase == Phase.READY) s = cwSettings;
        if (s == null) return;
        settingsSummary.setText(getString(R.string.format_settings_summary,
                s.getWpm(), s.getEffWpm(), s.getToneHz()));
    }

    private void onPlayClicked() {
        if (phase == Phase.PLAYING || phase == Phase.RESULT) return;
        if (timeline == null || timeline.isEmpty()) return;
        phase = Phase.PLAYING;
        inputFeedback.setVisibility(View.GONE);
        playerCard.setVisibility(View.VISIBLE);
        resultCard.setVisibility(View.GONE);
        waveView.setActive(true);
        playerProgress.setProgressCompat(0, false);
        playerStatus.setText(R.string.player_playing);
        btnPlay.setEnabled(false);
        btnStop.setText(R.string.btn_stop);
        btnStop.setEnabled(true);
        btnCheck.setEnabled(false);
        durationChips.setEnabled(false);
        applyKeepScreenOn(true);
        player.play(timeline, advancedPlaybackOptions(), new MorsePlayer.Listener() {
            @Override
            public void onProgress(int percent) {
                if (phase == Phase.PLAYING) playerProgress.setProgressCompat(percent, true);
            }

            @Override
            public void onFinished() {
                if (phase != Phase.PLAYING) return;
                onPlaybackFinished();
            }

            @Override
            public void onError(String message) {
                if (phase != Phase.PLAYING) return;
                phase = Phase.READY;
                waveView.setActive(false);
                playerStatus.setText(R.string.player_error);
                btnPlay.setText(R.string.btn_resend);
                btnPlay.setEnabled(true);
                btnStop.setEnabled(false);
                btnCheck.setEnabled(false);
                durationChips.setEnabled(true);
                applyKeepScreenOn(false);
                showSnackbar(message);
            }
        });
    }

    private void onPlaybackFinished() {
        phase = Phase.FINISHED;
        waveView.setActive(false);
        playerProgress.setProgressCompat(100, true);
        playerStatus.setText(R.string.player_finished);
        btnPlay.setText(R.string.btn_replay);
        btnPlay.setEnabled(true);
        btnStop.setEnabled(false);
        btnCheck.setEnabled(true);
        durationChips.setEnabled(false);
        applyKeepScreenOn(false);
    }

    private void onStopClicked() {
        if (phase != Phase.PLAYING) return;
        player.stop();
        phase = Phase.READY;
        waveView.setActive(false);
        playerProgress.setProgressCompat(0, false);
        playerStatus.setText(R.string.player_stopped);
        btnPlay.setText(R.string.btn_resend);
        btnPlay.setEnabled(true);
        btnStop.setEnabled(false);
        btnCheck.setEnabled(false);
        durationChips.setEnabled(true);
        applyKeepScreenOn(false);
    }

    @Override
    protected void onPlaybackStopped() {
        if (uiMode == Mode.LEARN) {
            learnHandler.removeCallbacks(learnNextRunnable);
            learnHandler.removeCallbacks(learnReplayRunnable);
            learnAutoAdvancePending = false;
            if (learnPlaying && kochPracticeFeedback != null) {
                learnPlaying = false;
                applyKeepScreenOn(false);
                updateLearnButtons();
                if (!learnAnswered && !learnHadError) {
                    kochPracticeFeedback.setText(R.string.koch_practice_stopped);
                    kochPracticeFeedback.setTextColor(ContextCompat.getColor(this,
                            R.color.md_on_surface_variant));
                }
            }
            return;
        }
        if (phase == Phase.PLAYING) {
            phase = Phase.READY;
            if (waveView != null) {
                waveView.setActive(false);
                playerProgress.setProgressCompat(0, false);
                playerStatus.setText(R.string.player_stopped);
                btnPlay.setText(R.string.btn_resend);
                btnPlay.setEnabled(true);
                btnStop.setEnabled(false);
                btnCheck.setEnabled(false);
                durationChips.setEnabled(true);
                applyKeepScreenOn(false);
            }
        }
    }

    @Override
    protected void onSettingsUpdated() {
        if (lessonBestBadge == null) return;
        if (lastAppliedSettings == null) lastAppliedSettings = cwSettings;
        boolean changed = !lastAppliedSettings.equals(cwSettings);
        if (changed) {
            lastAppliedSettings = cwSettings;
            if (uiMode == Mode.TEST && phase == Phase.READY) {
                prepareSession();
            }
        }
        updateSettingsSummary();
    }

    private void onCheckClicked() {
        if (phase != Phase.FINISHED) return;
        String raw = answerInput.getText() == null ? "" : answerInput.getText().toString();
        if (raw.trim().isEmpty()) {
            showInputError(getString(R.string.input_empty_error));
            return;
        }
        player.stop();
        double durationSec = timeline == null ? 0 : timeline.getSequenceMs() / 1000.0;
        lastResult = CopyScorer.evaluate(sentText, raw, durationSec);
        ProgressStore.RecordOutcome outcome = progress.recordCopySession(
                SessionRecord.MODE_KOCH, getString(R.string.koch_title, lesson), lastResult, lesson);
        lastBestAfter = outcome.bestAfter;
        phase = Phase.RESULT;
        hideKeyboard();
        showResult(outcome);
    }

    private void showResult(ProgressStore.RecordOutcome outcome) {
        resultCard.setVisibility(View.VISIBLE);
        playerCard.setVisibility(View.GONE);
        inputCard.setVisibility(View.GONE);
        durationChips.setEnabled(false);
        waveView.setActive(false);
        playerProgress.setProgressCompat(100, false);
        applyKeepScreenOn(false);
        lessonBestBadge.setText(outcome.bestAfter >= 0
                ? getString(R.string.format_best_percent, outcome.bestAfter)
                : getString(R.string.koch_not_practiced));

        resultAccuracy.setText(getString(R.string.format_percent,
                (int) Math.round(lastResult.accuracyPct)));
        boolean pass = KochCourse.isPass(lastResult.accuracyPct);
        if (pass) {
            resultBadge.setText(R.string.result_badge_pass);
            resultBadge.setTextColor(ContextCompat.getColor(this, R.color.md_success));
        } else {
            resultBadge.setText(R.string.result_badge_keep);
            resultBadge.setTextColor(ContextCompat.getColor(this,
                    R.color.md_on_surface_variant));
        }
        resultSummary.setText(getString(R.string.result_summary, lastResult.groups,
                lastResult.sentChars, lastResult.errors));
        resultWpm.setText(String.format(Locale.US, "%.1f", lastResult.realWpm));
        resultWpmLabel.setText(R.string.result_wpm_label);
        resultTime.setText(getString(R.string.result_time_value,
                String.valueOf(Math.max(1, Math.round(lastResult.durationSec)))));
        resultTimeLabel.setText(R.string.result_time_label);
        resultExtraLabel.setText(R.string.result_extra_best);
        resultExtra.setText(lastBestAfter >= 0
                ? getString(R.string.result_extra_best_value, lastBestAfter)
                : getString(R.string.result_best_none));
        resultSent.setText(buildDiffSpannable(lastResult.alignedSent, lastResult.sentErrors));
        resultReceived.setText(buildDiffSpannable(lastResult.alignedReceived,
                lastResult.receivedErrors));
        buildGroupChips(lastResult);

        if (KochCourse.isPass(lastResult.accuracyPct) && lesson < KochCourse.TOTAL_LESSONS) {
            btnResultPrimary.setText(getString(R.string.btn_next_lesson, lesson + 1));
        } else {
            btnResultPrimary.setText(R.string.btn_retry_same);
        }
        btnResultSecondary.setText(R.string.btn_back_to_course);
        scrollToResult();
    }

    private SpannableString buildDiffSpannable(String text, boolean[] errors) {
        SpannableString ss = new SpannableString(text);
        int bg = ContextCompat.getColor(this, R.color.md_error_container);
        int fg = ContextCompat.getColor(this, R.color.md_on_error_container);
        for (int i = 0; i < text.length() && i < errors.length; i++) {
            if (!errors[i]) continue;
            ss.setSpan(new BackgroundColorSpan(bg), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            ss.setSpan(new ForegroundColorSpan(fg), i, i + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return ss;
    }

    private void buildGroupChips(CopyResult result) {
        resultGroups.removeAllViews();
        if (result.groups <= 0) {
            resultGroupsTitle.setVisibility(View.GONE);
            return;
        }
        resultGroupsTitle.setVisibility(View.VISIBLE);
        int okBg = ContextCompat.getColor(this, R.color.md_primary_container);
        int okFg = ContextCompat.getColor(this, R.color.md_on_primary_container);
        int errBg = ContextCompat.getColor(this, R.color.md_error_container);
        int errFg = ContextCompat.getColor(this, R.color.md_on_error_container);
        float minHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 28,
                getResources().getDisplayMetrics());
        for (int i = 0; i < result.groupErrors.length; i++) {
            int err = result.groupErrors[i];
            Chip chip = new Chip(this);
            chip.setText(err == 0
                    ? getString(R.string.result_chip_perfect, i + 1)
                    : getString(R.string.result_chip_errors, i + 1, err));
            chip.setCheckable(false);
            chip.setClickable(false);
            chip.setFocusable(false);
            chip.setCloseIconVisible(false);
            chip.setChipIconVisible(false);
            chip.setEnsureMinTouchTargetSize(false);
            chip.setChipMinHeight(minHeight);
            chip.setChipBackgroundColor(ColorStateList.valueOf(err == 0 ? okBg : errBg));
            chip.setTextColor(err == 0 ? okFg : errFg);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            chip.setChipStrokeWidth(0f);
            resultGroups.addView(chip);
        }
    }

    private void onResultPrimary() {
        if (lastResult == null) return;
        if (KochCourse.isPass(lastResult.accuracyPct) && lesson < KochCourse.TOTAL_LESSONS) {
            lesson = KochCourse.clampLesson(lesson + 1);
            updateLessonHeader();
            setModeFromCode(Mode.LEARN);
        } else {
            prepareSession();
        }
        scrollToTop();
        playerTitle.setText(R.string.player_title_send);
    }

    private void showInputError(String message) {
        inputFeedback.setText(message);
        inputFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_error));
        inputFeedback.setVisibility(View.VISIBLE);
    }

    private void scrollToResult() {
        scrollView.post(() -> scrollView.smoothScrollTo(0, Math.max(0, resultCard.getTop() - dp(12))));
    }

    private void scrollToTop() {
        scrollView.post(() -> scrollView.smoothScrollTo(0, 0));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && answerInput.getWindowToken() != null) {
            imm.hideSoftInputFromWindow(answerInput.getWindowToken(), 0);
        }
        answerInput.clearFocus();
    }

    @Override
    protected void onDestroy() {
        learnHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
