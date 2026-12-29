package com.bg8lng.cwtrainer.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.audio.MorsePlayer;
import com.bg8lng.cwtrainer.core.CallsignGenerator;
import com.bg8lng.cwtrainer.core.CopyResult;
import com.bg8lng.cwtrainer.core.CopyScorer;
import com.bg8lng.cwtrainer.core.CwSettings;
import com.bg8lng.cwtrainer.core.MorseTimeline;
import com.bg8lng.cwtrainer.core.WordBank;
import com.bg8lng.cwtrainer.data.ProgressStore;
import com.bg8lng.cwtrainer.data.SessionRecord;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Listen-and-type dictation for words or simulated callsigns. Every question is
 * checked immediately; missed items can be replayed from the result screen and
 * retried as a new round.
 */
public class DictationActivity extends BaseCwActivity {

    public static final String EXTRA_KIND = "extra_kind";
    public static final String KIND_WORDS = "words";
    public static final String KIND_CALLSIGNS = "callsigns";

    @Override
    protected boolean countsLearningTime() {
        return true;
    }

    private ProgressStore progress;
    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private boolean wordMode;
    private String wordSource;
    private int questionCount;
    private final List<String> queue = new ArrayList<>();
    private int index = 0;
    private int total = 0;
    private int correctCount = 0;
    private boolean[] itemAnswered;
    private boolean[] itemCorrect;
    private final List<String> missed = new ArrayList<>();
    private final Map<Character, int[]> roundCharDelta = new LinkedHashMap<>();
    private int totalTargetChars = 0;
    private boolean roundActive = false;
    private boolean waitingNext = false;
    private boolean autoAdvancePending = false;
    private boolean resumed = false;
    private long roundStartMs = 0;
    private int secondsThisRound = 1;
    private CwSettings lastAppliedSettings;

    private androidx.core.widget.NestedScrollView scrollView;
    private TextView dictationSettingsTitle;
    private TextView dictationSettingsDesc;
    private LinearLayout sourceSection;
    private ChipGroup sourceChips;
    private ChipGroup countChips;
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
    private TextView dictResultAccuracy;
    private TextView dictResultBadge;
    private TextView dictResultSummary;
    private TextView dictMissedHint;
    private ChipGroup missedChips;
    private MaterialButton btnDictRetryWrong;
    private MaterialButton btnDictNewRound;
    private MaterialButton btnDictDone;

    private final Runnable advanceRunnable = new Runnable() {
        @Override
        public void run() {
            if (!autoAdvancePending) return;
            autoAdvancePending = false;
            advanceAfterAnswer();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dictation);
        progress = new ProgressStore(this);
        wordMode = !KIND_CALLSIGNS.equals(getIntent().getStringExtra(EXTRA_KIND));
        wordSource = settingsStore.getWordSource();
        questionCount = settingsStore.getDictationCount();
        bindViews();
        setupSettingsToolbar(toolbar, getString(wordMode
                ? R.string.dict_title_words : R.string.dict_title_callsigns));
        configurePlayer();
        configureSettings();
        configureInput();
        configureResult();
        startNewRound(generateItems());
        lastAppliedSettings = cwSettings;
    }

    private void bindViews() {
        toolbar = findViewById(R.id.toolbar);
        scrollView = findViewById(R.id.scrollView);
        dictationSettingsTitle = findViewById(R.id.dictationSettingsTitle);
        dictationSettingsDesc = findViewById(R.id.dictationSettingsDesc);
        sourceSection = findViewById(R.id.sourceSection);
        sourceChips = findViewById(R.id.sourceChips);
        countChips = findViewById(R.id.countChips);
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

        resultCard = findViewById(R.id.dictationResultCard);
        dictResultAccuracy = findViewById(R.id.dictResultAccuracy);
        dictResultBadge = findViewById(R.id.dictResultBadge);
        dictResultSummary = findViewById(R.id.dictResultSummary);
        dictMissedHint = findViewById(R.id.dictMissedHint);
        missedChips = findViewById(R.id.missedChips);
        btnDictRetryWrong = findViewById(R.id.btnDictRetryWrong);
        btnDictNewRound = findViewById(R.id.btnDictNewRound);
        btnDictDone = findViewById(R.id.btnDictDone);
    }

    private void configurePlayer() {
        playerTitle.setText(R.string.dict_player_title);
        playerProgress.setVisibility(View.GONE);
        btnStop.setVisibility(View.GONE);
        btnPlay.setText(R.string.dict_btn_play);
        btnPlay.setIconResource(R.drawable.ic_refresh);
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnPlay.getLayoutParams();
        lp.weight = 2f;
        lp.setMarginEnd(0);
        btnPlay.setLayoutParams(lp);
        btnPlay.setOnClickListener(v -> {
            if (roundActive && !autoAdvancePending) playCurrentWord();
        });
        inputLayout.setHint(getString(R.string.dict_input_hint));
        inputHelper.setText(R.string.dict_input_helper);
        answerInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        answerInput.setSingleLine(true);
        answerInput.setMaxLines(1);
        answerInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        answerInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN)) {
                onSubmitClicked();
                return true;
            }
            return false;
        });
        btnCheck.setOnClickListener(v -> onSubmitClicked());
        btnClear.setOnClickListener(v -> {
            answerInput.setText("");
            inputFeedback.setVisibility(View.GONE);
            answerInput.requestFocus();
        });
    }

    private void configureSettings() {
        sourceSection.setVisibility(wordMode ? View.VISIBLE : View.GONE);
        sourceChips.check(WordBank.SOURCE_RADIO.equals(wordSource)
                ? R.id.chipSourceRadio : R.id.chipSourceCommon);
        countChips.check(countChipId(questionCount));
        sourceChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            wordSource = checkedIds.get(0) == R.id.chipSourceRadio
                    ? WordBank.SOURCE_RADIO : WordBank.SOURCE_COMMON;
            settingsStore.setWordSource(wordSource);
        });
        countChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            questionCount = countForChip(checkedIds.get(0));
            settingsStore.setDictationCount(questionCount);
        });
        btnSettings.setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
        updateSettingsSummary();
    }

    private void configureInput() {
        inputCard.setVisibility(View.VISIBLE);
    }

    private static int countChipId(int count) {
        if (count == 20) return R.id.chipCount20;
        if (count == 30) return R.id.chipCount30;
        return R.id.chipCount10;
    }

    private static int countForChip(int id) {
        if (id == R.id.chipCount20) return 20;
        if (id == R.id.chipCount30) return 30;
        return 10;
    }

    private void configureResult() {
        btnDictRetryWrong.setOnClickListener(v -> {
            if (missed.isEmpty()) return;
            startNewRound(new ArrayList<>(missed));
        });
        btnDictNewRound.setOnClickListener(v -> startNewRound(generateItems()));
        btnDictDone.setOnClickListener(v -> finish());
    }

    private List<String> generateItems() {
        if (wordMode) return WordBank.pick(wordSource, questionCount, random);
        return CallsignGenerator.generate(questionCount, random);
    }

    private void startNewRound(List<String> items) {
        player.stop();
        handler.removeCallbacks(advanceRunnable);
        autoAdvancePending = false;
        waitingNext = false;
        queue.clear();
        queue.addAll(items);
        total = queue.size();
        index = 0;
        correctCount = 0;
        itemAnswered = new boolean[total];
        itemCorrect = new boolean[total];
        missed.clear();
        roundCharDelta.clear();
        totalTargetChars = 0;
        for (String item : queue) totalTargetChars += item.length();
        roundStartMs = System.currentTimeMillis();
        roundActive = total > 0;
        resultCard.setVisibility(View.GONE);
        playerCard.setVisibility(View.VISIBLE);
        inputCard.setVisibility(View.VISIBLE);
        setSettingsEnabled(false);
        updateSettingsSummary();
        if (!roundActive) return;
        startCurrentQuestion();
    }

    private void startCurrentQuestion() {
        if (!roundActive || index >= total) return;
        waitingNext = false;
        answerInput.setEnabled(true);
        answerInput.setText("");
        inputFeedback.setVisibility(View.GONE);
        btnCheck.setEnabled(true);
        btnCheck.setText(R.string.dict_btn_submit);
        btnClear.setEnabled(true);
        btnPlay.setEnabled(true);
        playerStatus.setText(getString(R.string.player_dict_ready, index + 1, total));
        playCurrentWord();
    }

    private void playCurrentWord() {
        if (!roundActive || index >= total || autoAdvancePending) return;
        String expected = queue.get(index);
        playerProgress.setProgressCompat(0, false);
        waveView.setActive(true);
        playerStatus.setText(getString(R.string.player_dict_playing, index + 1, total));
        btnPlay.setEnabled(true);
        player.play(MorseTimeline.build(expected, cwSettings, 260), advancedPlaybackOptions(),
                new MorsePlayer.Listener() {
            @Override
            public void onFinished() {
                if (!roundActive) return;
                waveView.setActive(false);
                playerStatus.setText(getString(R.string.player_dict_ready, index + 1, total));
            }

            @Override
            public void onError(String message) {
                waveView.setActive(false);
                playerStatus.setText(R.string.player_error);
            }
        });
    }

    private void playCorrectAnswer(String word) {
        waveView.setActive(true);
        playerStatus.setText(R.string.player_dict_correct_playing);
        player.play(MorseTimeline.build(word, cwSettings, 260), advancedPlaybackOptions(),
                new MorsePlayer.Listener() {
            @Override
            public void onFinished() {
                waveView.setActive(false);
                if (roundActive) {
                    playerStatus.setText(getString(R.string.player_dict_ready, index + 1, total));
                }
            }

            @Override
            public void onError(String message) {
                waveView.setActive(false);
                playerStatus.setText(R.string.player_error);
            }
        });
    }

    private void onSubmitClicked() {
        if (!roundActive) return;
        if (waitingNext) {
            advanceAfterAnswer();
            return;
        }
        if (autoAdvancePending) return;
        String raw = answerInput.getText() == null ? "" : answerInput.getText().toString();
        String typed = CopyScorer.normalizeAnswer(raw);
        if (typed.isEmpty()) {
            showInputError(getString(R.string.dict_feedback_empty));
            return;
        }
        player.stop();
        waveView.setActive(false);
        String expected = queue.get(index);
        boolean correct = typed.equals(expected);
        CopyResult partial = CopyScorer.evaluate(expected, typed, 0);
        mergeCharDelta(roundCharDelta, partial.charDelta);
        itemAnswered[index] = true;
        itemCorrect[index] = correct;
        answerInput.setEnabled(false);
        btnClear.setEnabled(false);
        inputFeedback.setVisibility(View.VISIBLE);

        if (correct) {
            correctCount++;
            inputFeedback.setText(getString(R.string.dict_feedback_correct, expected));
            inputFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_success));
            hapticSuccess();
            btnCheck.setEnabled(false);
            btnPlay.setEnabled(false);
            playerStatus.setText(getString(R.string.player_dict_ready, index + 1, total));
            autoAdvancePending = true;
            handler.removeCallbacks(advanceRunnable);
            handler.postDelayed(advanceRunnable, 550);
        } else {
            missed.add(expected);
            boolean last = index >= total - 1;
            inputFeedback.setText(getString(last
                    ? R.string.dict_feedback_last_wrong : R.string.dict_feedback_wrong, expected));
            inputFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_error));
            hapticError();
            waitingNext = true;
            btnCheck.setEnabled(true);
            btnCheck.setText(last ? R.string.dict_btn_result : R.string.dict_btn_next);
            btnPlay.setEnabled(true);
            playCorrectAnswer(expected);
        }
    }

    private void advanceAfterAnswer() {
        if (!roundActive) return;
        if (index >= total - 1) {
            finishRound();
        } else {
            index++;
            startCurrentQuestion();
        }
    }

    private void finishRound() {
        if (!roundActive) return;
        roundActive = false;
        waitingNext = false;
        autoAdvancePending = false;
        handler.removeCallbacks(advanceRunnable);
        player.stop();
        waveView.setActive(false);
        btnPlay.setEnabled(false);
        secondsThisRound = (int) Math.max(1L, (System.currentTimeMillis() - roundStartMs) / 1000L);

        int attempts = 0;
        int errors = 0;
        for (int[] delta : roundCharDelta.values()) {
            attempts += delta[0];
            errors += delta[1];
        }
        int chars = Math.max(totalTargetChars, attempts);
        int safeErrors = Math.min(chars, errors);
        double charAccuracy = chars > 0 ? 100.0 * (chars - safeErrors) / chars : 0.0;
        double itemAccuracy = total > 0 ? 100.0 * correctCount / total : 0.0;
        double wpm = secondsThisRound > 0 ? (chars / 5.0) / (secondsThisRound / 60.0) : 0.0;
        String detail;
        if (wordMode) {
            String sourceLabel = getString(WordBank.SOURCE_RADIO.equals(wordSource)
                    ? R.string.dict_source_radio_detail : R.string.dict_source_common_detail);
            detail = getString(R.string.dict_detail, sourceLabel, total);
        } else {
            detail = getString(R.string.dict_callsign_detail, total);
        }
        progress.recordSession(wordMode ? SessionRecord.MODE_WORDS : SessionRecord.MODE_CALLSIGNS,
                detail, chars, safeErrors, charAccuracy, secondsThisRound, wpm, roundCharDelta);
        showResult(itemAccuracy);
        setSettingsEnabled(true);
    }

    private void showResult(double itemAccuracy) {
        resultCard.setVisibility(View.VISIBLE);
        playerCard.setVisibility(View.GONE);
        inputCard.setVisibility(View.GONE);
        int rounded = (int) Math.round(itemAccuracy);
        dictResultAccuracy.setText(getString(R.string.format_percent, rounded));
        dictResultBadge.setText(getString(R.string.dict_result_badge, rounded));
        dictResultBadge.setTextColor(ContextCompat.getColor(this,
                itemAccuracy >= 90 ? R.color.md_success : R.color.md_on_surface_variant));
        dictResultSummary.setText(getString(R.string.dict_result_summary,
                correctCount, total, totalTargetChars));

        missedChips.removeAllViews();
        btnDictRetryWrong.setText(wordMode ? R.string.dict_retry_wrong
                : R.string.dict_retry_wrong_callsigns);
        LinearLayout.LayoutParams newLp = (LinearLayout.LayoutParams) btnDictNewRound.getLayoutParams();
        if (missed.isEmpty()) {
            dictMissedHint.setText(R.string.dict_result_missed_hint_empty);
            missedChips.setVisibility(View.GONE);
            btnDictRetryWrong.setVisibility(View.GONE);
            newLp.weight = 2f;
            newLp.setMarginStart(0);
        } else {
            dictMissedHint.setText(R.string.dict_result_missed_hint);
            missedChips.setVisibility(View.VISIBLE);
            btnDictRetryWrong.setVisibility(View.VISIBLE);
            newLp.weight = 1f;
            newLp.setMarginStart(dp(5));
            int errBg = ContextCompat.getColor(this, R.color.md_error_container);
            int errFg = ContextCompat.getColor(this, R.color.md_on_error_container);
            float minHeight = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 34,
                    getResources().getDisplayMetrics());
            for (String word : missed) {
                Chip chip = new Chip(this);
                chip.setText(word);
                chip.setCheckable(false);
                chip.setClickable(true);
                chip.setFocusable(true);
                chip.setCloseIconVisible(false);
                chip.setChipIconVisible(false);
                chip.setEnsureMinTouchTargetSize(false);
                chip.setChipMinHeight(minHeight);
                chip.setChipBackgroundColor(ColorStateList.valueOf(errBg));
                chip.setTextColor(errFg);
                chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                chip.setChipStrokeWidth(0f);
                chip.setContentDescription(getString(R.string.dict_result_missed_hint) + " " + word);
                chip.setOnClickListener(v -> playPreview(word, 200));
                missedChips.addView(chip);
            }
        }
        btnDictNewRound.setLayoutParams(newLp);
        scrollToResult();
    }

    private void setSettingsEnabled(boolean enabled) {
        for (int i = 0; i < sourceChips.getChildCount(); i++) sourceChips.getChildAt(i).setEnabled(enabled);
        for (int i = 0; i < countChips.getChildCount(); i++) countChips.getChildAt(i).setEnabled(enabled);
    }

    private void updateSettingsSummary() {
        if (settingsSummary == null) return;
        CwSettings s = cwSettings;
        if (s == null) return;
        settingsSummary.setText(getString(R.string.format_settings_summary,
                s.getWpm(), s.getEffWpm(), s.getToneHz()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (autoAdvancePending && roundActive) {
            autoAdvancePending = false;
            advanceAfterAnswer();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        resumed = false;
        if (autoAdvancePending) {
            handler.removeCallbacks(advanceRunnable);
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    protected void onPlaybackStopped() {
        if (waveView == null) return;
        waveView.setActive(false);
        if (roundActive && !waitingNext && btnPlay != null) {
            playerStatus.setText(getString(R.string.player_dict_ready, index + 1, total));
        }
    }

    @Override
    protected void onSettingsUpdated() {
        if (settingsSummary == null) return;
        if (lastAppliedSettings == null) lastAppliedSettings = cwSettings;
        if (!lastAppliedSettings.equals(cwSettings)) {
            lastAppliedSettings = cwSettings;
        }
        updateSettingsSummary();
    }

    private void showInputError(String message) {
        inputFeedback.setText(message);
        inputFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_error));
        inputFeedback.setVisibility(View.VISIBLE);
    }

    private static void mergeCharDelta(Map<Character, int[]> target, Map<Character, int[]> delta) {
        for (Map.Entry<Character, int[]> entry : delta.entrySet()) {
            int[] t = target.get(entry.getKey());
            if (t == null) {
                t = new int[]{0, 0};
                target.put(entry.getKey(), t);
            }
            t[0] += entry.getValue()[0];
            t[1] += entry.getValue()[1];
        }
    }

    private void scrollToResult() {
        scrollView.post(() -> scrollView.smoothScrollTo(0, Math.max(0, resultCard.getTop() - dp(12))));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
