package com.bg8lng.cwtrainer.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.audio.MorsePlaybackOptions;
import com.bg8lng.cwtrainer.audio.MorsePlayer;
import com.bg8lng.cwtrainer.core.CwSettings;
import com.bg8lng.cwtrainer.data.ProgressStore;
import com.bg8lng.cwtrainer.data.SettingsStore;
import com.bg8lng.cwtrainer.util.Haptics;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.materialswitch.MaterialSwitch;

/**
 * Shared plumbing for all CW activities: settings snapshot, two audio players
 * (session audio + short character previews), toolbar handling and lifecycle
 * clean-up.
 */
public abstract class BaseCwActivity extends AppCompatActivity {

    protected SettingsStore settingsStore;
    protected CwSettings cwSettings;
    protected MorsePlayer player;
    protected MorsePlayer previewPlayer;
    protected MaterialToolbar toolbar;
    private long learningStartElapsedMs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        settingsStore = new SettingsStore(this);
        cwSettings = settingsStore.getCwSettings();
        player = new MorsePlayer();
        previewPlayer = new MorsePlayer();
    }

    @Override
    public void onContentChanged() {
        super.onContentChanged();
        bindAdvancedOptions();
    }

    private void bindAdvancedOptions() {
        if (settingsStore == null) return;
        MaterialSwitch noise = findViewById(R.id.advNoiseSwitch);
        MaterialSwitch fading = findViewById(R.id.advFadingSwitch);
        if (noise != null) {
            noise.setChecked(settingsStore.isListenNoiseEnabled());
            noise.setOnCheckedChangeListener((button, checked) ->
                    settingsStore.setListenNoiseEnabled(checked));
        }
        if (fading != null) {
            fading.setChecked(settingsStore.isListenFadingEnabled());
            fading.setOnCheckedChangeListener((button, checked) ->
                    settingsStore.setListenFadingEnabled(checked));
        }
    }

    /** Playback effects selected in the advanced listening options card. */
    protected MorsePlaybackOptions advancedPlaybackOptions() {
        return new MorsePlaybackOptions(settingsStore.isListenNoiseEnabled(),
                settingsStore.isListenFadingEnabled());
    }

    protected void setupToolbar(MaterialToolbar bar, CharSequence title) {
        toolbar = bar;
        bar.setTitle(title);
        bar.setNavigationOnClickListener(v -> finish());
    }

    /** Toolbar with the small CW settings action used by all practice/utility screens. */
    protected void setupSettingsToolbar(MaterialToolbar bar, CharSequence title) {
        setupToolbar(bar, title);
        bar.inflateMenu(R.menu.menu_practice);
        bar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        cwSettings = settingsStore.getCwSettings();
        onSettingsUpdated();
        if (countsLearningTime() && learningStartElapsedMs == 0L) {
            learningStartElapsedMs = SystemClock.elapsedRealtime();
        }
    }

    @Override
    protected void onPause() {
        flushLearningTime();
        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (player != null) player.stop();
        if (previewPlayer != null) previewPlayer.stop();
        onPlaybackStopped();
    }

    @Override
    protected void onDestroy() {
        if (player != null) player.release();
        if (previewPlayer != null) previewPlayer.release();
        super.onDestroy();
    }

    /** Called when returning to the activity; cwSettings is already refreshed. */
    protected void onSettingsUpdated() {
    }

    /** Called after audio was stopped by the lifecycle (not by the user). */
    protected void onPlaybackStopped() {
    }

    /**
     * Training screens override this so that any time actively spent learning
     * or practising (not just completed tests) counts toward the daily goal
     * and total practice time.
     */
    protected boolean countsLearningTime() {
        return false;
    }

    private void flushLearningTime() {
        if (learningStartElapsedMs == 0L) return;
        long elapsed = SystemClock.elapsedRealtime() - learningStartElapsedMs;
        learningStartElapsedMs = 0L;
        if (elapsed >= 1000L) {
            new ProgressStore(this).addLearningTime(elapsed / 1000L);
        }
    }

    protected void applyKeepScreenOn(boolean on) {
        if (on && settingsStore != null && settingsStore.isKeepScreenOn()) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    protected void hapticSuccess() {
        if (settingsStore.isHapticsEnabled()) Haptics.success(this);
    }

    protected void hapticError() {
        if (settingsStore.isHapticsEnabled()) Haptics.error(this);
    }

    protected void hapticTap() {
        if (settingsStore.isHapticsEnabled()) Haptics.tap(this);
    }

    protected void showSnackbar(CharSequence message) {
        View root = findViewById(android.R.id.content);
        if (root != null) {
            Snackbar.make(root, message, Snackbar.LENGTH_SHORT).show();
        }
    }

    protected void playPreview(String text, int leadInMs) {
        if (previewPlayer == null) return;
        CwSettings s = cwSettings != null ? cwSettings : settingsStore.getCwSettings();
        previewPlayer.play(com.bg8lng.cwtrainer.core.MorseTimeline.build(text, s, leadInMs), null);
    }

    protected CharSequence titleOr(CharSequence fallback) {
        return toolbar != null && toolbar.getTitle() != null ? toolbar.getTitle() : fallback;
    }

    protected void refreshCwSettingsSilently() {
        cwSettings = settingsStore.getCwSettings();
    }

    @NonNull
    protected CwSettings currentCwSettings() {
        return cwSettings != null ? cwSettings : settingsStore.getCwSettings();
    }
}
