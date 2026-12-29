package com.bg8lng.cwtrainer.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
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
import com.bg8lng.cwtrainer.core.GroupGenerator;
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

import java.util.Locale;
import java.util.Random;

/**
 * Shared copy-practice screen for random code groups and custom plain text.
 */
public class CopyPracticeActivity extends BaseCwActivity {

    public static final String EXTRA_MODE = "extra_mode";
    public static final String MODE_GROUPS = "groups";
    public static final String MODE_PLAIN = "plain";

    @Override
    protected boolean countsLearningTime() {
        return true;
    }

    private enum Phase { READY, PLAYING, FINISHED, RESULT }

    private ProgressStore progress;
    private final Random random = new Random();
    private String sessionMode = MODE_GROUPS;
    private String groupMode = GroupGenerator.MODE_LETTERS;
    private Phase phase = Phase.READY;
    private CwSettings sessionSettings;
    private CwSettings lastAppliedSettings;
    private String sentText = "";
    private String currentDetail = "";
    private MorseTimeline timeline;
    private CopyResult lastResult;
    private boolean suppressWatchers;

    private androidx.core.widget.NestedScrollView scrollView;
    private TextView copySettingsTitle;
    private TextView copySettingsDesc;
    private LinearLayout groupSettings;
    private LinearLayout plainSettings;
    private ChipGroup modeChips;
    private TextInputLayout customCharsLayout;
    private TextInputEditText customCharsInput;
    private ChipGroup durationChips;
    private TextInputLayout plainTextLayout;
    private TextInputEditText plainTextInput;
    private TextView copySettingsError;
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
    private CopyInputController copyInput;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_copy_practice);
        progress = new ProgressStore(this);
        String requested = getIntent().getStringExtra(EXTRA_MODE);
        sessionMode = MODE_PLAIN.equals(requested) ? MODE_PLAIN : MODE_GROUPS;
        groupMode = settingsStore.getGroupsMode();
        bindViews();
        setupSettingsToolbar(toolbar, getString(MODE_PLAIN.equals(sessionMode)
                ? R.string.copy_title_plain : R.string.copy_title_groups));
        setupControls();
        copyInput = new CopyInputController(this);
        prepareSession();
        lastAppliedSettings = cwSettings;
    }

    private void bindViews() {
        toolbar = findViewById(R.id.toolbar);
        scrollView = findViewById(R.id.scrollView);
        copySettingsTitle = findViewById(R.id.copySettingsTitle);
        copySettingsDesc = findViewById(R.id.copySettingsDesc);
        groupSettings = findViewById(R.id.groupSettings);
        plainSettings = findViewById(R.id.plainSettings);
        modeChips = findViewById(R.id.modeChips);
        customCharsLayout = findViewById(R.id.customCharsLayout);
        customCharsInput = findViewById(R.id.customCharsInput);
        durationChips = findViewById(R.id.durationChips);
        plainTextLayout = findViewById(R.id.plainTextLayout);
        plainTextInput = findViewById(R.id.plainTextInput);
        copySettingsError = findViewById(R.id.copySettingsError);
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

        playerTitle.setText(R.string.player_title_send);
        inputLayout.setHint(getString(R.string.input_hint));
        inputHelper.setText(R.string.input_helper_copy);
    }

    private void setupControls() {
        copySettingsTitle.setText(R.string.copy_settings_title);
        if (MODE_PLAIN.equals(sessionMode)) {
            copySettingsDesc.setText(R.string.copy_settings_plain_desc);
            inputHelper.setText(R.string.input_helper_copy);
        } else {
            copySettingsDesc.setText(R.string.copy_settings_groups_desc);
        }
        InputFilter[] plainFilters = {new InputFilter.LengthFilter(600)};
        plainTextInput.setFilters(plainFilters);
        InputFilter[] customFilters = {new InputFilter.LengthFilter(80)};
        customCharsInput.setFilters(customFilters);

        modeChips.check(modeChipId(groupMode));
        durationChips.check(durationChipId(settingsStore.getGroupsDurationMin()));
        suppressWatchers = true;
        customCharsInput.setText(settingsStore.getCustomChars());
        suppressWatchers = false;
        updateSettingsVisibility();

        modeChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            String newMode = modeForChip(checkedIds.get(0));
            if (!newMode.equals(groupMode)) {
                groupMode = newMode;
                settingsStore.setGroupsMode(groupMode);
                updateSettingsVisibility();
                if (phase == Phase.READY) prepareSession();
            }
        });
        durationChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int minutes = durationForChip(checkedIds.get(0));
            if (minutes != settingsStore.getGroupsDurationMin()) {
                settingsStore.setGroupsDurationMin(minutes);
                if (phase == Phase.READY) prepareSession();
            }
        });

        customCharsInput.addTextChangedListener(new SimpleWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                if (suppressWatchers) return;
                settingsStore.setCustomChars(s.toString());
                if (phase == Phase.READY && GroupGenerator.MODE_CUSTOM.equals(groupMode)) {
                    prepareSession();
                }
            }
        });
        plainTextInput.addTextChangedListener(new SimpleWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                if (suppressWatchers) return;
                if (phase == Phase.READY && MODE_PLAIN.equals(sessionMode)) {
                    prepareSession();
                }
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
        btnResultPrimary.setOnClickListener(v -> {
            prepareSession();
            scrollToTop();
        });
        btnResultSecondary.setOnClickListener(v -> finish());
    }

    private static int modeChipId(String mode) {
        if (GroupGenerator.MODE_FIGURES.equals(mode)) return R.id.chipModeFigures;
        if (GroupGenerator.MODE_MIXED.equals(mode)) return R.id.chipModeMixed;
        if (GroupGenerator.MODE_CUSTOM.equals(mode)) return R.id.chipModeCustom;
        return R.id.chipModeLetters;
    }

    private static String modeForChip(int id) {
        if (id == R.id.chipModeFigures) return GroupGenerator.MODE_FIGURES;
        if (id == R.id.chipModeMixed) return GroupGenerator.MODE_MIXED;
        if (id == R.id.chipModeCustom) return GroupGenerator.MODE_CUSTOM;
        return GroupGenerator.MODE_LETTERS;
    }

    private static int durationChipId(int minutes) {
        if (minutes == 2) return R.id.chipCopyDur2;
        if (minutes == 3) return R.id.chipCopyDur3;
        if (minutes == 5) return R.id.chipCopyDur5;
        return R.id.chipCopyDur1;
    }

    private static int durationForChip(int id) {
        if (id == R.id.chipCopyDur2) return 2;
        if (id == R.id.chipCopyDur3) return 3;
        if (id == R.id.chipCopyDur5) return 5;
        return 1;
    }

    private void updateSettingsVisibility() {
        boolean plain = MODE_PLAIN.equals(sessionMode);
        groupSettings.setVisibility(plain ? View.GONE : View.VISIBLE);
        plainSettings.setVisibility(plain ? View.VISIBLE : View.GONE);
        customCharsLayout.setVisibility(GroupGenerator.MODE_CUSTOM.equals(groupMode)
                ? View.VISIBLE : View.GONE);
    }

    private String groupModeLabel() {
        if (GroupGenerator.MODE_FIGURES.equals(groupMode)) return getString(R.string.mode_figures_plain);
        if (GroupGenerator.MODE_MIXED.equals(groupMode)) return getString(R.string.mode_mixed_plain);
        if (GroupGenerator.MODE_CUSTOM.equals(groupMode)) return getString(R.string.mode_custom_plain);
        return getString(R.string.mode_letters_plain);
    }

    private void prepareSession() {
        sessionSettings = cwSettings != null ? cwSettings : settingsStore.getCwSettings();
        phase = Phase.READY;
        player.stop();
        waveView.setActive(false);
        playerProgress.setProgressCompat(0, false);
        answerInput.setText("");
        inputFeedback.setVisibility(View.GONE);
        resultCard.setVisibility(View.GONE);
        playerCard.setVisibility(View.VISIBLE);
        inputCard.setVisibility(View.VISIBLE);
        btnPlay.setText(R.string.btn_start_send);
        btnStop.setEnabled(false);
        btnCheck.setEnabled(false);
        btnClear.setEnabled(true);
        answerInput.setEnabled(true);
        setSettingsEnabled(true);
        applyKeepScreenOn(false);
        updateSettingsVisibility();

        String error = null;
        boolean softError = false;
        timeline = null;
        sentText = "";
        currentDetail = "";
        if (MODE_PLAIN.equals(sessionMode)) {
            String raw = plainTextInput.getText() == null ? "" : plainTextInput.getText().toString();
            if (raw.trim().isEmpty()) {
                error = getString(R.string.copy_plain_waiting);
                softError = true;
            } else {
                MorseTable.Prepared prepared = MorseTable.prepareForSending(raw);
                if (prepared.text.isEmpty()) {
                error = getString(R.string.copy_invalid_text);
                } else {
                    sentText = prepared.text;
                    timeline = MorseTimeline.build(sentText, sessionSettings,
                            MorseTimeline.DEFAULT_LEAD_IN_MS);
                    currentDetail = getString(R.string.copy_plain_detail, timeline.getChars().size());
                }
            }
        } else {
            String charset = GroupGenerator.charsetFor(groupMode,
                    customCharsInput.getText() == null ? "" : customCharsInput.getText().toString());
            if (charset.isEmpty()) {
                error = GroupGenerator.MODE_CUSTOM.equals(groupMode)
                        ? getString(R.string.copy_custom_empty)
                        : getString(R.string.copy_invalid_text);
            } else {
                sentText = GroupGenerator.groupsForDuration(charset, GroupGenerator.GROUP_LENGTH,
                        settingsStore.getGroupsDurationMin() * 60, sessionSettings, random);
                timeline = MorseTimeline.build(sentText, sessionSettings,
                        MorseTimeline.DEFAULT_LEAD_IN_MS);
                currentDetail = getString(R.string.copy_groups_detail, groupModeLabel(),
                        settingsStore.getGroupsDurationMin());
            }
        }

        if (error != null) {
            if (softError) {
                copySettingsError.setVisibility(View.GONE);
            } else {
                copySettingsError.setText(error);
                copySettingsError.setVisibility(View.VISIBLE);
            }
            playerStatus.setText(error);
            btnPlay.setEnabled(false);
        } else {
            copySettingsError.setVisibility(View.GONE);
            int groupCount = sentText.split(" ").length;
            if (MODE_PLAIN.equals(sessionMode)) {
                playerStatus.setText(getString(R.string.player_ready_plain, timeline.getChars().size()));
            } else {
                playerStatus.setText(getString(R.string.player_ready_groups, groupCount));
            }
            btnPlay.setEnabled(true);
        }
        if (copyInput != null) copyInput.setCandidates(error == null ? sentText : "");
        updateSettingsSummary();
    }

    private void updateSettingsSummary() {
        CwSettings s = sessionSettings;
        if (s == null || phase == Phase.READY) s = cwSettings;
        if (s == null) return;
        settingsSummary.setText(getString(R.string.format_settings_summary,
                s.getWpm(), s.getEffWpm(), s.getToneHz()));
    }

    private void setSettingsEnabled(boolean enabled) {
        for (int i = 0; i < modeChips.getChildCount(); i++) {
            modeChips.getChildAt(i).setEnabled(enabled);
        }
        for (int i = 0; i < durationChips.getChildCount(); i++) {
            durationChips.getChildAt(i).setEnabled(enabled);
        }
        customCharsInput.setEnabled(enabled);
        plainTextInput.setEnabled(enabled);
    }

    private void onPlayClicked() {
        if (phase == Phase.PLAYING || phase == Phase.RESULT) return;
        if (timeline == null || timeline.isEmpty()) return;
        phase = Phase.PLAYING;
        inputFeedback.setVisibility(View.GONE);
        resultCard.setVisibility(View.GONE);
        waveView.setActive(true);
        playerProgress.setProgressCompat(0, false);
        playerStatus.setText(R.string.player_playing);
        btnPlay.setEnabled(false);
        btnStop.setText(R.string.btn_stop);
        btnStop.setEnabled(true);
        btnCheck.setEnabled(false);
        setSettingsEnabled(false);
        applyKeepScreenOn(true);
        player.play(timeline, advancedPlaybackOptions(), new MorsePlayer.Listener() {
            @Override
            public void onProgress(int percent) {
                if (phase == Phase.PLAYING) playerProgress.setProgressCompat(percent, true);
            }

            @Override
            public void onFinished() {
                if (phase != Phase.PLAYING) return;
                phase = Phase.FINISHED;
                waveView.setActive(false);
                playerProgress.setProgressCompat(100, true);
                playerStatus.setText(R.string.player_finished);
                btnPlay.setText(R.string.btn_replay);
                btnPlay.setEnabled(true);
                btnStop.setEnabled(false);
                btnCheck.setEnabled(true);
                applyKeepScreenOn(false);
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
                setSettingsEnabled(true);
                applyKeepScreenOn(false);
                showSnackbar(message);
            }
        });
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
        setSettingsEnabled(true);
        applyKeepScreenOn(false);
    }

    @Override
    protected void onPlaybackStopped() {
        if (phase == Phase.PLAYING && waveView != null) {
            phase = Phase.READY;
            waveView.setActive(false);
            playerProgress.setProgressCompat(0, false);
            playerStatus.setText(R.string.player_stopped);
            btnPlay.setText(R.string.btn_resend);
            btnPlay.setEnabled(timeline != null && !timeline.isEmpty());
            btnStop.setEnabled(false);
            btnCheck.setEnabled(false);
            setSettingsEnabled(true);
            applyKeepScreenOn(false);
        }
    }

    @Override
    protected void onSettingsUpdated() {
        if (settingsSummary == null) return;
        if (lastAppliedSettings == null) lastAppliedSettings = cwSettings;
        boolean changed = !lastAppliedSettings.equals(cwSettings);
        if (changed) {
            lastAppliedSettings = cwSettings;
            if (phase == Phase.READY) {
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
        String mode = MODE_PLAIN.equals(sessionMode)
                ? SessionRecord.MODE_PLAIN : SessionRecord.MODE_GROUPS;
        progress.recordCopySession(mode, currentDetail, lastResult, 0);
        phase = Phase.RESULT;
        hideKeyboard();
        showResult();
    }

    private void showResult() {
        resultCard.setVisibility(View.VISIBLE);
        playerCard.setVisibility(View.GONE);
        inputCard.setVisibility(View.GONE);
        setSettingsEnabled(false);
        waveView.setActive(false);
        playerProgress.setProgressCompat(100, false);
        applyKeepScreenOn(false);

        resultAccuracy.setText(getString(R.string.format_percent,
                (int) Math.round(lastResult.accuracyPct)));
        if (lastResult.accuracyPct >= 90) {
            resultBadge.setText(R.string.result_badge_done);
            resultBadge.setTextColor(ContextCompat.getColor(this, R.color.md_success));
        } else {
            resultBadge.setText(R.string.result_badge_keep_training);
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
        resultExtraLabel.setText(R.string.result_extra_groups);
        resultExtra.setText(getString(R.string.result_extra_groups_value,
                lastResult.perfectGroups, lastResult.groups));
        resultSent.setText(buildDiffSpannable(lastResult.alignedSent, lastResult.sentErrors));
        resultReceived.setText(buildDiffSpannable(lastResult.alignedReceived,
                lastResult.receivedErrors));
        buildGroupChips(lastResult);
        btnResultPrimary.setText(R.string.btn_retry_same);
        btnResultSecondary.setText(R.string.btn_back);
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

    private abstract static class SimpleWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }
    }
}
