package com.bg8lng.cwtrainer.ui;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.audio.LiveTonePlayer;
import com.bg8lng.cwtrainer.audio.MorsePlaybackOptions;
import com.bg8lng.cwtrainer.audio.MorsePlayer;
import com.bg8lng.cwtrainer.core.CallsignGenerator;
import com.bg8lng.cwtrainer.core.CopyScorer;
import com.bg8lng.cwtrainer.core.CwSettings;
import com.bg8lng.cwtrainer.core.KeyerTiming;
import com.bg8lng.cwtrainer.core.MorseTable;
import com.bg8lng.cwtrainer.core.MorseTimeline;
import com.bg8lng.cwtrainer.data.SettingsStore;
import com.bg8lng.cwtrainer.ui.widget.MorseWaveView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;
import java.util.Random;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * A small simulated CW contact. The simulated station sends CQ with a hidden
 * callsign; the user replies by keying CW or typing the callsign. Wrong
 * answers make the station slow down, and repeated failures make it change
 * callsign.
 */
public class QsoSimulationActivity extends BaseCwActivity {

    @Override
    protected boolean countsLearningTime() {
        return true;
    }

    private static final String USER_CALL = "BG8LNG";
    private static final long KEY_ELEMENT_GAP_MS = 650L;
    private static final long AUTO_NEXT_CONTACT_MS = 1200L;

    private enum Phase { LISTENING, WAITING, TRANSMITTING, CONFIRMING }

    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Handler keyerHandler = new Handler(Looper.getMainLooper());
    private final StringBuilder keyPattern = new StringBuilder();
    private final StringBuilder keyText = new StringBuilder();
    private final Deque<Character> keyerToneQueue = new ArrayDeque<>();

    private MorsePlayer qrmPlayer;
    private LiveTonePlayer liveTonePlayer;
    private Phase phase = Phase.WAITING;
    private String stationCall = "";
    private String previousCall = "";
    private String inputMode = "keyer";
    private String keyMode = "dual";
    private String pendingTextAnswer = "";
    private int baseWpm = 20;
    private int currentWpm = 20;
    private int speedStep = 2;
    private int failureLimit = 3;
    private int qrmLevel = 0;
    private int failureStreak = 0;
    private int successCount = 0;
    private boolean started = false;
    private boolean restartOnResume = false;
    private boolean answerEnabled = false;
    private boolean keyerToneBusy = false;
    private boolean singleKeyHeld = false;
    private boolean singleElementRecorded = false;
    private long singleKeyDownAtMs = 0L;

    private TextView qsoStationCall;
    private TextView qsoStatus;
    private TextView qsoFeedback;
    private TextView qsoSpeedLine;
    private TextView qsoSessionStats;
    private TextView qsoKeyerText;
    private TextView qsoKeyerPattern;
    private TextView qsoKeyerHint;
    private MorseWaveView qsoWave;
    private MaterialButton btnQsoReplay;
    private MaterialButton btnQsoSingleKey;
    private MaterialButton btnQsoDit;
    private MaterialButton btnQsoDah;
    private MaterialButton btnQsoKeySend;
    private MaterialButton btnQsoKeyClear;
    private MaterialButton btnQsoSendText;
    private MaterialButton btnQsoClearText;
    private LinearLayout qsoKeyerSection;
    private LinearLayout qsoTextSection;
    private LinearLayout qsoSingleKeyRow;
    private LinearLayout qsoDualKeyRow;
    private TextInputEditText qsoTextInput;
    private ChipGroup qsoInputModeChips;
    private ChipGroup qsoKeyModeChips;
    private ChipGroup qsoSpeedChips;
    private ChipGroup qsoSpeedStepChips;
    private ChipGroup qsoFailLimitChips;
    private ChipGroup qsoQrmChips;

    private final Runnable nextContactRunnable = new Runnable() {
        @Override
        public void run() {
            if (!started) return;
            startNewContact();
        }
    };

    private final Runnable flushKeyerRunnable = new Runnable() {
        @Override
        public void run() {
            flushKeyerLetter();
        }
    };

    private final Runnable singleDashRunnable = new Runnable() {
        @Override
        public void run() {
            if (!singleKeyHeld || singleElementRecorded || !keyerToneBusy) return;
            singleElementRecorded = true;
            recordKeyerElement('-');
            long elapsed = Math.round(SystemClock.elapsedRealtime() - singleKeyDownAtMs);
            long remaining = Math.max(0L,
                    Math.round(KeyerTiming.dashMs(currentWpm)) - elapsed);
            if (remaining > 0L) {
                keyerHandler.postDelayed(QsoSimulationActivity.this::stopSingleTone, remaining);
            } else {
                stopSingleTone();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qso_simulation);
        qrmPlayer = new MorsePlayer();
        liveTonePlayer = new LiveTonePlayer();
        inputMode = settingsStore.getQsoInputMode();
        keyMode = settingsStore.getQsoKeyMode();
        baseWpm = settingsStore.getQsoSpeed();
        currentWpm = baseWpm;
        speedStep = settingsStore.getQsoSpeedStep();
        failureLimit = settingsStore.getQsoFailureLimit();
        qrmLevel = settingsStore.getQsoQrmLevel();
        bindViews();
        setupSettingsToolbar(toolbar, getString(R.string.qso_title));
        setupControls();
        setupSettingChips();
        applyInputModeUi();
        setAnswerControlsEnabled(false);
        started = true;
        startNewContact();
    }

    private void bindViews() {
        toolbar = findViewById(R.id.toolbar);
        qsoStationCall = findViewById(R.id.qsoStationCall);
        qsoStatus = findViewById(R.id.qsoStatus);
        qsoFeedback = findViewById(R.id.qsoFeedback);
        qsoSpeedLine = findViewById(R.id.qsoSpeedLine);
        qsoSessionStats = findViewById(R.id.qsoSessionStats);
        qsoKeyerText = findViewById(R.id.qsoKeyerText);
        qsoKeyerPattern = findViewById(R.id.qsoKeyerPattern);
        qsoKeyerHint = findViewById(R.id.qsoKeyerHint);
        qsoWave = findViewById(R.id.qsoWave);
        btnQsoReplay = findViewById(R.id.btnQsoReplay);
        btnQsoSingleKey = findViewById(R.id.btnQsoSingleKey);
        btnQsoDit = findViewById(R.id.btnQsoDit);
        btnQsoDah = findViewById(R.id.btnQsoDah);
        btnQsoKeySend = findViewById(R.id.btnQsoKeySend);
        btnQsoKeyClear = findViewById(R.id.btnQsoKeyClear);
        btnQsoSendText = findViewById(R.id.btnQsoSendText);
        btnQsoClearText = findViewById(R.id.btnQsoClearText);
        qsoKeyerSection = findViewById(R.id.qsoKeyerSection);
        qsoTextSection = findViewById(R.id.qsoTextSection);
        qsoSingleKeyRow = findViewById(R.id.qsoSingleKeyRow);
        qsoDualKeyRow = findViewById(R.id.qsoDualKeyRow);
        qsoTextInput = findViewById(R.id.qsoTextInput);
        qsoInputModeChips = findViewById(R.id.qsoInputModeChips);
        qsoKeyModeChips = findViewById(R.id.qsoKeyModeChips);
        qsoSpeedChips = findViewById(R.id.qsoSpeedChips);
        qsoSpeedStepChips = findViewById(R.id.qsoSpeedStepChips);
        qsoFailLimitChips = findViewById(R.id.qsoFailLimitChips);
        qsoQrmChips = findViewById(R.id.qsoQrmChips);
    }

    private void setupControls() {
        btnQsoReplay.setOnClickListener(v -> replayCurrentStation());

        qsoInputModeChips.check("text".equals(inputMode)
                ? R.id.chipQsoText : R.id.chipQsoKeyer);
        qsoInputModeChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            String newMode = checkedIds.get(0) == R.id.chipQsoText ? "text" : "keyer";
            if (!newMode.equals(inputMode)) {
                inputMode = newMode;
                settingsStore.setQsoInputMode(inputMode);
                clearAnswerInputs();
                applyInputModeUi();
            }
        });
        qsoKeyModeChips.check("single".equals(keyMode)
                ? R.id.chipQsoSingleKey : R.id.chipQsoDualKey);
        qsoKeyModeChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            String newMode = checkedIds.get(0) == R.id.chipQsoSingleKey ? "single" : "dual";
            if (!newMode.equals(keyMode)) {
                keyMode = newMode;
                settingsStore.setQsoKeyMode(keyMode);
                clearKeyerState();
                applyInputModeUi();
            }
        });

        btnQsoSingleKey.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                boolean started = startSingleKeyPress();
                v.setPressed(started);
                return true;
            }
            if (action == MotionEvent.ACTION_UP) {
                v.setPressed(false);
                releaseSingleKeyPress();
                return true;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                v.setPressed(false);
                cancelSingleKeyPress();
                return true;
            }
            return true;
        });
        View.OnTouchListener dualKeyListener = (v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                boolean started = triggerDualElement(
                        v.getId() == R.id.btnQsoDit ? '.' : '-');
                v.setPressed(started);
                return true;
            }
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.setPressed(false);
                return true;
            }
            return true;
        };
        btnQsoDit.setOnTouchListener(dualKeyListener);
        btnQsoDah.setOnTouchListener(dualKeyListener);
        View.OnClickListener dualClickListener = v -> triggerDualElement(
                v.getId() == R.id.btnQsoDit ? '.' : '-');
        btnQsoDit.setOnClickListener(dualClickListener);
        btnQsoDah.setOnClickListener(dualClickListener);
        btnQsoSingleKey.setOnClickListener(v -> {
            if (startSingleKeyPress()) {
                releaseSingleKeyPress();
            }
        });
        btnQsoKeySend.setOnClickListener(v -> sendKeyerAnswer());
        btnQsoKeyClear.setOnClickListener(v -> clearKeyerState());
        btnQsoSendText.setOnClickListener(v -> sendTextAnswer());
        btnQsoClearText.setOnClickListener(v -> {
            qsoTextInput.setText("");
            qsoTextInput.requestFocus();
        });
        qsoTextInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                sendTextAnswer();
                return true;
            }
            return false;
        });
    }

    private void setupSettingChips() {
        buildValueChips(qsoSpeedChips, new int[]{10, 15, 20, 25, 30, 35}, baseWpm,
                value -> getString(R.string.qso_wpm_option, value), value -> {
                    settingsStore.setQsoSpeed(value);
                    baseWpm = value;
                    restartWithNewContact();
                });
        buildValueChips(qsoSpeedStepChips, new int[]{1, 2, 3, 4}, speedStep,
                value -> getString(R.string.qso_step_option, value), value -> {
                    settingsStore.setQsoSpeedStep(value);
                    speedStep = value;
                });
        buildValueChips(qsoFailLimitChips, new int[]{2, 3, 4, 5}, failureLimit,
                value -> getString(R.string.qso_fail_option, value), value -> {
                    settingsStore.setQsoFailureLimit(value);
                    failureLimit = value;
                    updateStationMeta();
                });
        buildValueChips(qsoQrmChips, new int[]{0, 1, 2, 3}, qrmLevel,
                value -> getString(value == 0 ? R.string.qso_qrm_off
                        : value == 1 ? R.string.qso_qrm_weak
                        : value == 2 ? R.string.qso_qrm_medium
                        : R.string.qso_qrm_strong), value -> {
                    settingsStore.setQsoQrmLevel(value);
                    qrmLevel = value;
                    restartWithNewContact();
                });
    }

    private void buildValueChips(ChipGroup group, int[] values, int selected,
                                 IntFunction<String> labeler, IntConsumer onSelect) {
        if (group == null) return;
        group.removeAllViews();
        group.setSingleSelection(true);
        group.setSelectionRequired(true);
        int selectedId = View.NO_ID;
        for (int value : values) {
            Chip chip = new Chip(new android.view.ContextThemeWrapper(this,
                    R.style.Widget_Lcwo_Chip_Filter));
            chip.setId(View.generateViewId());
            chip.setCheckable(true);
            chip.setEnsureMinTouchTargetSize(false);
            chip.setChipMinHeight(dp(38));
            chip.setTextSize(13);
            chip.setText(labeler.apply(value));
            chip.setTag(value);
            chip.setOnClickListener(v -> onSelect.accept(value));
            group.addView(chip);
            if (value == selected) selectedId = chip.getId();
        }
        if (selectedId != View.NO_ID) group.check(selectedId);
    }

    private void startNewContact() {
        handler.removeCallbacks(nextContactRunnable);
        handler.removeCallbacks(flushKeyerRunnable);
        failureStreak = 0;
        currentWpm = baseWpm;
        stationCall = nextStationCall();
        qsoStationCall.setText(R.string.qso_station_unknown);
        qsoStationCall.setTextColor(ContextCompat.getColor(this, R.color.md_primary));
        qsoFeedback.setText("");
        clearAnswerInputs();
        setAnswerControlsEnabled(false);
        updateStationMeta();
        playCurrentCq();
    }

    private void restartWithNewContact() {
        if (!started) return;
        handler.removeCallbacksAndMessages(null);
        player.stop();
        previewPlayer.stop();
        qrmPlayer.stop();
        startNewContact();
    }

    private String nextStationCall() {
        String candidate;
        int guard = 0;
        do {
            candidate = CallsignGenerator.next(random).toUpperCase(Locale.ROOT);
            guard++;
        } while (guard < 10 && (candidate.equals(stationCall)
                || candidate.equals(previousCall)));
        previousCall = stationCall;
        return candidate;
    }

    private CwSettings simSettings(int wpm) {
        return new CwSettings(wpm, wpm, cwSettings.getToneHz(), cwSettings.getVolumePercent());
    }

    private void playCurrentCq() {
        phase = Phase.LISTENING;
        setAnswerControlsEnabled(false);
        qsoWave.setActive(true);
        applyKeepScreenOn(true);
        qsoStatus.setText(R.string.qso_status_listening);
        qsoStationCall.setText(R.string.qso_station_unknown);
        qsoStationCall.setTextColor(ContextCompat.getColor(this, R.color.md_primary));
        qrmPlayer.stop();
        String text = "CQ CQ DE " + stationCall + " " + stationCall + " K";
        player.stop();
        player.play(MorseTimeline.build(text, simSettings(currentWpm), 500),
                advancedPlaybackOptions(), new MorsePlayer.Listener() {
                    @Override
                    public void onFinished() {
                        if (phase != Phase.LISTENING) return;
                        qsoWave.setActive(false);
                        applyKeepScreenOn(false);
                        qrmPlayer.stop();
                        phase = Phase.WAITING;
                        qsoStatus.setText(R.string.qso_status_waiting);
                        setAnswerControlsEnabled(true);
                    }

                    @Override
                    public void onError(String message) {
                        qsoWave.setActive(false);
                        applyKeepScreenOn(false);
                        qrmPlayer.stop();
                        phase = Phase.WAITING;
                        qsoStatus.setText(R.string.player_error);
                        qsoFeedback.setText("");
                        setAnswerControlsEnabled(true);
                        showSnackbar(message);
                    }
                });
        startQrm();
    }

    private void startQrm() {
        if (qrmLevel <= 0 || qrmPlayer == null) return;
        String q1 = CallsignGenerator.next(random).toUpperCase(Locale.ROOT);
        String q2 = CallsignGenerator.next(random).toUpperCase(Locale.ROOT);
        String text = "CQ CQ DE " + q1 + " " + q1 + " K " + q2 + " " + q2 + " K";
        int qrmWpm = Math.min(CwSettings.MAX_WPM, currentWpm + 2);
        int qrmTone = Math.min(CwSettings.MAX_TONE_HZ, cwSettings.getToneHz() + 130);
        double factor = qrmLevel == 1 ? 0.20 : qrmLevel == 2 ? 0.32 : 0.45;
        int qrmVolume = Math.max(5, Math.round(cwSettings.getVolumePercent() * (float) factor));
        CwSettings qrmSettings = new CwSettings(qrmWpm, qrmWpm, qrmTone, qrmVolume);
        qrmPlayer.play(MorseTimeline.build(text, qrmSettings, 300),
                MorsePlaybackOptions.DRY, null);
    }

    private void replayCurrentStation() {
        if (!started || phase != Phase.WAITING) return;
        clearAnswerInputs();
        setAnswerControlsEnabled(false);
        playCurrentCq();
    }

    private void applyInputModeUi() {
        boolean keyer = !"text".equals(inputMode);
        qsoKeyerSection.setVisibility(keyer ? View.VISIBLE : View.GONE);
        qsoTextSection.setVisibility(keyer ? View.GONE : View.VISIBLE);
        int wanted = keyer ? R.id.chipQsoKeyer : R.id.chipQsoText;
        if (qsoInputModeChips.getCheckedChipId() != wanted) qsoInputModeChips.check(wanted);
        boolean single = "single".equals(keyMode);
        qsoSingleKeyRow.setVisibility(single ? View.VISIBLE : View.GONE);
        qsoDualKeyRow.setVisibility(single ? View.GONE : View.VISIBLE);
        qsoKeyerHint.setText(single ? R.string.qso_keyer_single_hint
                : R.string.qso_keyer_dual_hint);
        int keyWanted = single ? R.id.chipQsoSingleKey : R.id.chipQsoDualKey;
        if (qsoKeyModeChips.getCheckedChipId() != keyWanted) qsoKeyModeChips.check(keyWanted);
        updateKeyerViews();
        setAnswerControlsEnabled(answerEnabled);
    }

    private void setAnswerControlsEnabled(boolean enabled) {
        answerEnabled = enabled;
        if (!enabled) {
            cancelKeyerTonesInternal();
            if (liveTonePlayer != null) liveTonePlayer.stop();
        } else if (!"text".equals(inputMode)) {
            ensureLiveToneStarted();
        } else {
            cancelKeyerTonesInternal();
            if (liveTonePlayer != null) liveTonePlayer.stop();
        }
        refreshKeyerControls();
    }

    private void refreshKeyerControls() {
        boolean single = "single".equals(keyMode);
        boolean toneSettled = !keyerToneBusy && !singleKeyHeld;
        qsoTextInput.setEnabled(answerEnabled);
        btnQsoSendText.setEnabled(answerEnabled);
        btnQsoClearText.setEnabled(answerEnabled);
        btnQsoKeySend.setEnabled(answerEnabled && toneSettled);
        btnQsoKeyClear.setEnabled(answerEnabled);
        btnQsoSingleKey.setEnabled(answerEnabled && single);
        btnQsoDit.setEnabled(answerEnabled && !single);
        btnQsoDah.setEnabled(answerEnabled && !single);
        btnQsoReplay.setEnabled(answerEnabled && phase == Phase.WAITING && toneSettled);
    }

    private void ensureLiveToneStarted() {
        if (liveTonePlayer == null) return;
        int tone = cwSettings.getToneHz();
        int volume = cwSettings.getVolumePercent();
        if (liveTonePlayer.isRunning()) {
            liveTonePlayer.updateTone(tone, volume);
        } else {
            liveTonePlayer.start(tone, volume);
        }
    }

    private boolean canKeyNow() {
        return answerEnabled && phase == Phase.WAITING && "keyer".equals(inputMode);
    }

    private boolean startSingleKeyPress() {
        if (!canKeyNow() || !"single".equals(keyMode)) return false;
        if (singleKeyHeld || keyerToneBusy) return false;
        ensureLiveToneStarted();
        singleKeyHeld = true;
        singleElementRecorded = false;
        singleKeyDownAtMs = SystemClock.elapsedRealtime();
        keyerToneBusy = true;
        liveTonePlayer.setToneOn(true);
        hapticTap();
        clearFocusForKeyer();
        long threshold = Math.max(1L,
                Math.round(KeyerTiming.dashThresholdMs(currentWpm)));
        keyerHandler.postDelayed(singleDashRunnable, threshold);
        refreshKeyerControls();
        return true;
    }

    private void releaseSingleKeyPress() {
        if (!singleKeyHeld) return;
        singleKeyHeld = false;
        keyerHandler.removeCallbacks(singleDashRunnable);
        if (!singleElementRecorded && keyerToneBusy) {
            long elapsed = Math.round(SystemClock.elapsedRealtime() - singleKeyDownAtMs);
            singleElementRecorded = true;
            recordKeyerElement('.');
            long dotMs = Math.max(1L, Math.round(KeyerTiming.dotMs(currentWpm)));
            long remaining = dotMs - elapsed;
            if (remaining > 0L) {
                keyerHandler.postDelayed(this::stopSingleTone, remaining);
            } else {
                stopSingleTone();
            }
        }
        refreshKeyerControls();
    }

    private void cancelSingleKeyPress() {
        cancelKeyerTonesInternal();
        refreshKeyerControls();
    }

    private void stopSingleTone() {
        if (liveTonePlayer != null) liveTonePlayer.setToneOn(false);
        keyerToneBusy = false;
        refreshKeyerControls();
    }

    private boolean triggerDualElement(char element) {
        if (!canKeyNow() || !"dual".equals(keyMode)) return false;
        if (singleKeyHeld) return false;
        recordKeyerElement(element);
        hapticTap();
        clearFocusForKeyer();
        enqueueKeyerTone(element);
        return true;
    }

    private void enqueueKeyerTone(char element) {
        keyerToneQueue.addLast(element);
        if (!keyerToneBusy) {
            keyerToneBusy = true;
            startNextKeyerTone();
        }
        refreshKeyerControls();
    }

    private void startNextKeyerTone() {
        if (keyerToneQueue.isEmpty()) {
            keyerToneBusy = false;
            refreshKeyerControls();
            return;
        }
        char element = keyerToneQueue.removeFirst();
        liveTonePlayer.setToneOn(true);
        long duration = Math.max(1L,
                Math.round(KeyerTiming.elementMs(currentWpm, element)));
        long gapMs = Math.max(1L, Math.round(KeyerTiming.dotMs(currentWpm)));
        keyerHandler.postDelayed(() -> {
            if (liveTonePlayer != null) liveTonePlayer.setToneOn(false);
            keyerHandler.postDelayed(this::afterKeyerToneGap, gapMs);
        }, duration);
    }

    private void afterKeyerToneGap() {
        if (keyerToneQueue.isEmpty()) {
            keyerToneBusy = false;
            refreshKeyerControls();
        } else {
            startNextKeyerTone();
        }
    }

    private void cancelKeyerTonesInternal() {
        keyerHandler.removeCallbacksAndMessages(null);
        keyerToneQueue.clear();
        keyerToneBusy = false;
        singleKeyHeld = false;
        singleElementRecorded = false;
        if (liveTonePlayer != null) liveTonePlayer.setToneOn(false);
    }

    private void clearAnswerInputs() {
        cancelKeyerTonesInternal();
        handler.removeCallbacks(flushKeyerRunnable);
        qsoTextInput.setText("");
        keyPattern.setLength(0);
        keyText.setLength(0);
        updateKeyerViews();
        refreshKeyerControls();
    }

    private void clearKeyerState() {
        cancelKeyerTonesInternal();
        handler.removeCallbacks(flushKeyerRunnable);
        keyPattern.setLength(0);
        keyText.setLength(0);
        updateKeyerViews();
        refreshKeyerControls();
    }

    private void recordKeyerElement(char element) {
        if (!answerEnabled || phase != Phase.WAITING) return;
        handler.removeCallbacks(flushKeyerRunnable);
        keyPattern.append(element);
        updateKeyerViews();
        handler.postDelayed(flushKeyerRunnable, KEY_ELEMENT_GAP_MS);
    }

    private void flushKeyerLetter() {
        if (keyPattern.length() == 0) return;
        Character decoded = MorseTable.decodePattern(keyPattern.toString());
        keyText.append(decoded == null ? '?' : decoded);
        keyPattern.setLength(0);
        updateKeyerViews();
    }

    private void updateKeyerViews() {
        if (qsoKeyerText == null) return;
        qsoKeyerText.setText(keyText.length() == 0
                ? getString(R.string.qso_keyer_text_empty) : keyText.toString());
        qsoKeyerPattern.setText(keyPattern.length() == 0
                ? getString(R.string.qso_keyer_pattern_empty) : keyPattern.toString());
    }

    private void sendKeyerAnswer() {
        if (!answerEnabled || phase != Phase.WAITING || keyerToneBusy || singleKeyHeld) return;
        handler.removeCallbacks(flushKeyerRunnable);
        flushKeyerLetter();
        String answer = CopyScorer.normalizeAnswer(keyText.toString());
        if (answer.isEmpty()) {
            qsoFeedback.setText(R.string.qso_feedback_empty_keyer);
            qsoFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_error));
            return;
        }
        setAnswerControlsEnabled(false);
        evaluateAnswer(answer);
    }

    private void sendTextAnswer() {
        if (!answerEnabled || phase != Phase.WAITING) return;
        String raw = qsoTextInput.getText() == null ? "" : qsoTextInput.getText().toString();
        String answer = CopyScorer.normalizeAnswer(raw);
        if (answer.isEmpty()) {
            qsoFeedback.setText(R.string.qso_feedback_empty_text);
            qsoFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_error));
            return;
        }
        for (int i = 0; i < answer.length(); i++) {
            if (!MorseTable.isSupported(answer.charAt(i))) {
                qsoFeedback.setText(R.string.qso_feedback_unsupported);
                qsoFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_error));
                return;
            }
        }
        pendingTextAnswer = answer;
        phase = Phase.TRANSMITTING;
        setAnswerControlsEnabled(false);
        qsoFeedback.setText("");
        qsoStatus.setText(R.string.qso_status_user_tx);
        hideKeyboard();
        qsoWave.setActive(true);
        applyKeepScreenOn(true);
        qrmPlayer.stop();
        player.stop();
        player.play(MorseTimeline.build(answer, simSettings(currentWpm), 200),
                MorsePlaybackOptions.DRY, new MorsePlayer.Listener() {
                    @Override
                    public void onFinished() {
                        qsoWave.setActive(false);
                        applyKeepScreenOn(false);
                        if (phase != Phase.TRANSMITTING) return;
                        evaluateAnswer(pendingTextAnswer);
                    }

                    @Override
                    public void onError(String message) {
                        qsoWave.setActive(false);
                        applyKeepScreenOn(false);
                        phase = Phase.WAITING;
                        qsoStatus.setText(R.string.player_error);
                        setAnswerControlsEnabled(true);
                        showSnackbar(message);
                    }
                });
    }

    private void evaluateAnswer(String answer) {
        if (stationCall.equals(answer)) {
            successCount++;
            failureStreak = 0;
            qsoStationCall.setText(stationCall);
            qsoStationCall.setTextColor(ContextCompat.getColor(this, R.color.md_success));
            qsoFeedback.setText(getString(R.string.qso_feedback_correct, stationCall));
            qsoFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_success));
            qsoStatus.setText(R.string.qso_status_success);
            hapticSuccess();
            updateStationMeta();
            setAnswerControlsEnabled(false);
            playConfirmation();
        } else {
            handleWrongAnswer(answer);
        }
    }

    private void handleWrongAnswer(String answer) {
        failureStreak++;
        currentWpm = Math.max(8, currentWpm - speedStep);
        boolean newStation = failureStreak >= failureLimit;
        if (newStation) {
            failureStreak = 0;
            stationCall = nextStationCall();
            currentWpm = baseWpm;
            qsoFeedback.setText(getString(R.string.qso_feedback_new_station, currentWpm));
        } else {
            qsoFeedback.setText(getString(R.string.qso_feedback_wrong_slow, answer, currentWpm));
        }
        qsoFeedback.setTextColor(ContextCompat.getColor(this, R.color.md_error));
        qsoStationCall.setText(R.string.qso_station_unknown);
        qsoStationCall.setTextColor(ContextCompat.getColor(this, R.color.md_primary));
        hapticError();
        clearAnswerInputs();
        setAnswerControlsEnabled(false);
        updateStationMeta();
        playCurrentCq();
    }

    private void playConfirmation() {
        phase = Phase.CONFIRMING;
        qsoStatus.setText(R.string.qso_status_confirming);
        String text = stationCall + " DE " + USER_CALL + " R R 73";
        qsoWave.setActive(true);
        applyKeepScreenOn(true);
        player.stop();
        player.play(MorseTimeline.build(text, simSettings(currentWpm), 300),
                advancedPlaybackOptions(), new MorsePlayer.Listener() {
                    @Override
                    public void onFinished() {
                        qsoWave.setActive(false);
                        applyKeepScreenOn(false);
                        if (phase != Phase.CONFIRMING) return;
                        qsoStatus.setText(R.string.qso_status_success);
                        handler.postDelayed(nextContactRunnable, AUTO_NEXT_CONTACT_MS);
                    }

                    @Override
                    public void onError(String message) {
                        qsoWave.setActive(false);
                        applyKeepScreenOn(false);
                        showSnackbar(message);
                        handler.postDelayed(nextContactRunnable, AUTO_NEXT_CONTACT_MS);
                    }
                });
    }

    private void updateStationMeta() {
        qsoSpeedLine.setText(getString(R.string.qso_speed_line,
                currentWpm, failureStreak, failureLimit));
        qsoSessionStats.setText(getString(R.string.qso_session_stats, successCount));
    }

    private void clearFocusForKeyer() {
        View current = getCurrentFocus();
        if (current != null) current.clearFocus();
        hideKeyboard();
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && qsoTextInput != null && qsoTextInput.getWindowToken() != null) {
            imm.hideSoftInputFromWindow(qsoTextInput.getWindowToken(), 0);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (started && restartOnResume) {
            restartOnResume = false;
            startNewContact();
        }
        if (answerEnabled && !"text".equals(inputMode)) {
            ensureLiveToneStarted();
        }
        refreshKeyerControls();
    }

    @Override
    protected void onStop() {
        handler.removeCallbacksAndMessages(null);
        keyerHandler.removeCallbacksAndMessages(null);
        keyerToneQueue.clear();
        keyerToneBusy = false;
        singleKeyHeld = false;
        singleElementRecorded = false;
        if (liveTonePlayer != null) {
            liveTonePlayer.setToneOn(false);
            liveTonePlayer.stop();
        }
        if (qrmPlayer != null) qrmPlayer.stop();
        if (phase == Phase.LISTENING || phase == Phase.TRANSMITTING
                || phase == Phase.CONFIRMING) {
            restartOnResume = true;
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        keyerHandler.removeCallbacksAndMessages(null);
        if (liveTonePlayer != null) liveTonePlayer.release();
        if (qrmPlayer != null) qrmPlayer.release();
        super.onDestroy();
    }
}
