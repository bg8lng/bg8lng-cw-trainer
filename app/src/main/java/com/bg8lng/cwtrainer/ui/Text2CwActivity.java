package com.bg8lng.cwtrainer.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.audio.MorsePlayer;
import com.bg8lng.cwtrainer.core.CwSettings;
import com.bg8lng.cwtrainer.core.MorseTable;
import com.bg8lng.cwtrainer.core.MorseTimeline;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

/** Converts arbitrary text to CW, displays the dots/dashes and plays it. */
public class Text2CwActivity extends BaseCwActivity {

    private static final int LEAD_IN_MS = 1200;
    private static final String DEFAULT_TEXT = "CQ CQ DE BG8LNG K";

    private boolean playing = false;
    private boolean suppressWatcher = false;
    private MorseTimeline timeline;
    private CwSettings lastAppliedSettings;

    private TextInputEditText t2cInput;
    private TextView t2cStats;
    private View playerCard;
    private TextView playerTitle;
    private TextView playerStatus;
    private LinearProgressIndicator playerProgress;
    private com.bg8lng.cwtrainer.ui.widget.MorseWaveView waveView;
    private com.google.android.material.button.MaterialButton btnPlay;
    private com.google.android.material.button.MaterialButton btnStop;
    private TextView morseOutput;
    private com.google.android.material.button.MaterialButton btnCopy;
    private com.google.android.material.button.MaterialButton btnClear;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_text2cw);
        bindViews();
        setupSettingsToolbar(toolbar, getString(R.string.t2c_title));
        playerTitle.setText(R.string.player_t2cw_title);
        btnPlay.setText(R.string.t2c_btn_play);
        btnStop.setText(R.string.t2c_btn_stop);
        btnStop.setEnabled(false);
        t2cInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(800)});
        suppressWatcher = true;
        t2cInput.setText(DEFAULT_TEXT);
        t2cInput.setSelection(t2cInput.getText() == null ? 0 : t2cInput.getText().length());
        suppressWatcher = false;
        t2cInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (suppressWatcher) return;
                refreshFromInput(true);
            }
        });
        btnPlay.setOnClickListener(v -> onPlayClicked());
        btnStop.setOnClickListener(v -> onStopClicked());
        btnCopy.setOnClickListener(v -> onCopyClicked());
        btnClear.setOnClickListener(v -> {
            t2cInput.setText("");
            t2cInput.requestFocus();
        });
        refreshFromInput(false);
        lastAppliedSettings = cwSettings;
    }

    private void bindViews() {
        toolbar = findViewById(R.id.toolbar);
        t2cInput = findViewById(R.id.t2cInput);
        t2cStats = findViewById(R.id.t2cStats);
        playerCard = findViewById(R.id.playerCard);
        playerTitle = findViewById(R.id.playerTitle);
        playerStatus = findViewById(R.id.playerStatus);
        playerProgress = findViewById(R.id.playerProgress);
        waveView = findViewById(R.id.waveView);
        btnPlay = findViewById(R.id.btnPlay);
        btnStop = findViewById(R.id.btnStop);
        morseOutput = findViewById(R.id.morseOutput);
        btnCopy = findViewById(R.id.btnCopy);
        btnClear = findViewById(R.id.btnClear);
    }

    private void refreshFromInput(boolean stopAudio) {
        if (stopAudio) {
            stopPlaybackUi();
        }
        String raw = t2cInput.getText() == null ? "" : t2cInput.getText().toString();
        MorseTable.Prepared prepared = MorseTable.prepareForSending(raw);
        if (prepared.text.isEmpty()) {
            timeline = null;
            morseOutput.setText(R.string.t2c_output_empty);
            if (raw.trim().isEmpty()) {
                t2cStats.setText("");
            } else {
                String message = getString(R.string.t2c_invalid);
                if (prepared.skipped > 0) {
                    message += getString(R.string.t2c_stats_skipped, prepared.skipped);
                }
                t2cStats.setText(message);
            }
            btnPlay.setEnabled(false);
            btnCopy.setEnabled(false);
            btnClear.setEnabled(!raw.isEmpty());
            if (!playing) {
                playerProgress.setProgressCompat(0, false);
                playerStatus.setText(R.string.player_t2cw_ready);
            }
            return;
        }
        timeline = MorseTimeline.build(prepared.text, cwSettings, LEAD_IN_MS);
        morseOutput.setText(timeline.encodeMorse());
        int chars = timeline.getChars().size();
        long seconds = Math.max(1L, Math.round(timeline.getSequenceMs() / 1000.0));
        String stats = getString(R.string.t2c_stats, chars, seconds);
        if (prepared.skipped > 0) {
            stats += getString(R.string.t2c_stats_skipped, prepared.skipped);
        }
        t2cStats.setText(stats);
        btnPlay.setEnabled(true);
        btnCopy.setEnabled(true);
        btnClear.setEnabled(true);
        if (!playing) {
            playerProgress.setProgressCompat(0, false);
            playerStatus.setText(R.string.player_t2cw_ready);
        }
    }

    private void onPlayClicked() {
        if (playing || timeline == null || timeline.isEmpty()) return;
        playing = true;
        waveView.setActive(true);
        playerProgress.setProgressCompat(0, false);
        playerStatus.setText(R.string.player_t2cw_playing);
        btnPlay.setEnabled(false);
        btnStop.setEnabled(true);
        applyKeepScreenOn(true);
        player.play(timeline, new MorsePlayer.Listener() {
            @Override
            public void onProgress(int percent) {
                if (playing) playerProgress.setProgressCompat(percent, true);
            }

            @Override
            public void onFinished() {
                if (!playing) return;
                playing = false;
                waveView.setActive(false);
                playerProgress.setProgressCompat(100, true);
                playerStatus.setText(R.string.player_t2cw_done);
                btnPlay.setEnabled(timeline != null && !timeline.isEmpty());
                btnStop.setEnabled(false);
                applyKeepScreenOn(false);
            }

            @Override
            public void onError(String message) {
                playing = false;
                waveView.setActive(false);
                playerStatus.setText(R.string.player_error);
                btnPlay.setEnabled(timeline != null && !timeline.isEmpty());
                btnStop.setEnabled(false);
                applyKeepScreenOn(false);
                showSnackbar(message);
            }
        });
    }

    private void onStopClicked() {
        if (!playing) return;
        player.stop();
        playing = false;
        waveView.setActive(false);
        playerProgress.setProgressCompat(0, false);
        playerStatus.setText(R.string.player_t2cw_stopped);
        btnPlay.setEnabled(timeline != null && !timeline.isEmpty());
        btnStop.setEnabled(false);
        applyKeepScreenOn(false);
    }

    private void stopPlaybackUi() {
        if (playing) {
            player.stop();
            playing = false;
        }
        waveView.setActive(false);
        applyKeepScreenOn(false);
        btnPlay.setEnabled(timeline != null && !timeline.isEmpty());
        btnStop.setEnabled(false);
        playerProgress.setProgressCompat(0, false);
        playerStatus.setText(R.string.player_t2cw_ready);
    }

    private void onCopyClicked() {
        CharSequence value = morseOutput.getText();
        String text = value == null ? "" : value.toString();
        if (text.trim().isEmpty() || text.equals(getString(R.string.t2c_output_empty))) {
            showSnackbar(getString(R.string.t2c_no_output));
            return;
        }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("Morse", text));
            showSnackbar(getString(R.string.t2c_copied));
        }
    }

    @Override
    protected void onPlaybackStopped() {
        if (waveView == null) return;
        playing = false;
        waveView.setActive(false);
        applyKeepScreenOn(false);
        btnStop.setEnabled(false);
        btnPlay.setEnabled(timeline != null && !timeline.isEmpty());
        playerProgress.setProgressCompat(0, false);
        playerStatus.setText(R.string.player_t2cw_ready);
    }

    @Override
    protected void onSettingsUpdated() {
        if (t2cInput == null) return;
        if (lastAppliedSettings == null) lastAppliedSettings = cwSettings;
        if (!lastAppliedSettings.equals(cwSettings)) {
            lastAppliedSettings = cwSettings;
            refreshFromInput(true);
        }
    }
}
