package com.bg8lng.cwtrainer.ui;

import android.os.Bundle;
import android.widget.TextView;

import com.bg8lng.cwtrainer.R;
import com.bg8lng.cwtrainer.audio.MorsePlayer;
import com.bg8lng.cwtrainer.core.CwSettings;
import com.bg8lng.cwtrainer.core.MorseTimeline;
import com.bg8lng.cwtrainer.data.ProgressStore;
import com.bg8lng.cwtrainer.core.KochCourse;
import com.bg8lng.cwtrainer.data.SettingsStore;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;

/** CW parameters, training preferences, appearance, data reset and about. */
public class SettingsActivity extends BaseCwActivity {

    private static final String PREVIEW_TEXT = "CQ CQ DE BG8LNG K";

    private ProgressStore progress;
    private Slider sliderCharSpeed;
    private Slider sliderEffSpeed;
    private Slider sliderTone;
    private Slider sliderVolume;
    private Slider sliderDailyGoal;
    private TextView charSpeedValue;
    private TextView effSpeedValue;
    private TextView toneValue;
    private TextView volumeValue;
    private TextView dailyGoalValue;
    private TextView previewStatus;
    private MaterialButton btnPreview;
    private MaterialButton btnResetProgress;
    private MaterialButton btnResetSettings;
    private MaterialSwitch switchKeepScreenOn;
    private MaterialSwitch switchHaptics;
    private ChipGroup themeChips;

    private boolean binding = false;
    private boolean previewing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        progress = new ProgressStore(this);
        bindViews();
        setupToolbar(toolbar, getString(R.string.settings_title));
        btnPreview.setText(R.string.settings_preview);
        bindValues();
        attachListeners();
    }

    private void bindViews() {
        toolbar = findViewById(R.id.toolbar);
        sliderCharSpeed = findViewById(R.id.sliderCharSpeed);
        sliderEffSpeed = findViewById(R.id.sliderEffSpeed);
        sliderTone = findViewById(R.id.sliderTone);
        sliderVolume = findViewById(R.id.sliderVolume);
        sliderDailyGoal = findViewById(R.id.sliderDailyGoal);
        charSpeedValue = findViewById(R.id.charSpeedValue);
        effSpeedValue = findViewById(R.id.effSpeedValue);
        toneValue = findViewById(R.id.toneValue);
        volumeValue = findViewById(R.id.volumeValue);
        dailyGoalValue = findViewById(R.id.dailyGoalValue);
        previewStatus = findViewById(R.id.previewStatus);
        btnPreview = findViewById(R.id.btnPreview);
        btnResetProgress = findViewById(R.id.btnResetProgress);
        btnResetSettings = findViewById(R.id.btnResetSettings);
        switchKeepScreenOn = findViewById(R.id.switchKeepScreenOn);
        switchHaptics = findViewById(R.id.switchHaptics);
        themeChips = findViewById(R.id.themeChips);
    }

    private void bindValues() {
        binding = true;
        CwSettings s = settingsStore.getCwSettings();
        int wpm = s.getWpm();
        sliderCharSpeed.setValue(wpm);
        sliderEffSpeed.setValue(Math.min(sliderEffSpeed.getValue(), wpm));
        sliderEffSpeed.setValueTo(wpm);
        int eff = Math.min(wpm, s.getEffWpm());
        sliderEffSpeed.setValue(eff);

        int tone = Math.round(snap(s.getToneHz(), 400f, 25f, 1000f));
        if (tone != s.getToneHz()) settingsStore.setToneHz(tone);
        sliderTone.setValue(tone);

        int volume = Math.round(snap(s.getVolumePercent(), 0f, 5f, 100f));
        if (volume != s.getVolumePercent()) settingsStore.setVolumePercent(volume);
        sliderVolume.setValue(volume);

        int goal = Math.round(snap(settingsStore.getDailyGoalMinutes(), 5f, 5f, 120f));
        if (goal != settingsStore.getDailyGoalMinutes()) settingsStore.setDailyGoalMinutes(goal);
        sliderDailyGoal.setValue(goal);

        switchKeepScreenOn.setChecked(settingsStore.isKeepScreenOn());
        switchHaptics.setChecked(settingsStore.isHapticsEnabled());
        themeChips.check(themeChipId(settingsStore.getThemeMode()));
        binding = false;

        updateAudioLabels();
        dailyGoalValue.setText(getString(R.string.settings_daily_goal_value,
                (int) sliderDailyGoal.getValue()));
    }

    private void updateAudioLabels() {
        charSpeedValue.setText(getString(R.string.settings_speed_value,
                Math.round(sliderCharSpeed.getValue())));
        effSpeedValue.setText(getString(R.string.settings_speed_value,
                Math.round(sliderEffSpeed.getValue())));
        toneValue.setText(getString(R.string.settings_tone_value,
                Math.round(sliderTone.getValue())));
        volumeValue.setText(getString(R.string.settings_volume_value,
                Math.round(sliderVolume.getValue())));
    }

    private void attachListeners() {
        sliderCharSpeed.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser || binding) return;
            int wpm = Math.round(value);
            settingsStore.setCharSpeed(wpm);
            int storedEff = settingsStore.getEffSpeed();
            binding = true;
            sliderEffSpeed.setValue(Math.min(sliderEffSpeed.getValue(), wpm));
            sliderEffSpeed.setValueTo(wpm);
            sliderEffSpeed.setValue(storedEff);
            binding = false;
            updateAudioLabels();
        });
        sliderEffSpeed.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser || binding) return;
            settingsStore.setEffSpeed(Math.round(value));
            updateAudioLabels();
        });
        sliderTone.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser || binding) return;
            settingsStore.setToneHz(Math.round(value));
            updateAudioLabels();
        });
        sliderVolume.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser || binding) return;
            settingsStore.setVolumePercent(Math.round(value));
            updateAudioLabels();
        });
        sliderDailyGoal.addOnChangeListener((slider, value, fromUser) -> {
            if (!fromUser || binding) return;
            int minutes = Math.round(value);
            settingsStore.setDailyGoalMinutes(minutes);
            dailyGoalValue.setText(getString(R.string.settings_daily_goal_value, minutes));
        });
        switchKeepScreenOn.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding) return;
            settingsStore.setKeepScreenOn(isChecked);
        });
        switchHaptics.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (binding) return;
            settingsStore.setHapticsEnabled(isChecked);
        });
        themeChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (binding || checkedIds.isEmpty()) return;
            int mode = themeModeForChip(checkedIds.get(0));
            if (mode == settingsStore.getThemeMode()) return;
            settingsStore.setThemeMode(mode);
            SettingsStore.applyTheme(this);
        });
        btnPreview.setOnClickListener(v -> onPreviewClicked());
        btnResetProgress.setOnClickListener(v -> confirmResetProgress());
        btnResetSettings.setOnClickListener(v -> confirmResetSettings());
    }

    private static int themeChipId(int mode) {
        if (mode == SettingsStore.THEME_LIGHT) return R.id.chipThemeLight;
        if (mode == SettingsStore.THEME_DARK) return R.id.chipThemeDark;
        return R.id.chipThemeSystem;
    }

    private static int themeModeForChip(int chipId) {
        if (chipId == R.id.chipThemeLight) return SettingsStore.THEME_LIGHT;
        if (chipId == R.id.chipThemeDark) return SettingsStore.THEME_DARK;
        return SettingsStore.THEME_SYSTEM;
    }

    private void onPreviewClicked() {
        if (previewing) {
            previewPlayer.stop();
            previewing = false;
            btnPreview.setText(R.string.settings_preview);
            previewStatus.setText("");
            return;
        }
        CwSettings s = settingsStore.getCwSettings();
        previewing = true;
        btnPreview.setText(R.string.btn_stop);
        previewStatus.setText(R.string.settings_preview_playing);
        previewPlayer.play(MorseTimeline.build(PREVIEW_TEXT, s, 450), new MorsePlayer.Listener() {
            @Override
            public void onFinished() {
                previewing = false;
                if (btnPreview == null) return;
                btnPreview.setText(R.string.settings_preview);
                previewStatus.setText(R.string.settings_preview_done);
            }

            @Override
            public void onError(String message) {
                previewing = false;
                if (btnPreview == null) return;
                btnPreview.setText(R.string.settings_preview);
                previewStatus.setText(message);
            }
        });
    }

    private void confirmResetProgress() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settings_reset_progress_confirm_title)
                .setMessage(R.string.settings_reset_progress_confirm_body)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.settings_reset_progress_confirm_ok, (dialog, which) -> {
                    progress.resetAll();
                    showSnackbar(getString(R.string.settings_reset_done));
                })
                .show();
    }

    private void confirmResetSettings() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settings_reset_settings_confirm_title)
                .setMessage(R.string.settings_reset_settings_confirm_body)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.settings_reset_settings_confirm_ok, (dialog, which) -> {
                    settingsStore.resetDefaults();
                    cwSettings = settingsStore.getCwSettings();
                    bindValues();
                    SettingsStore.applyTheme(this);
                    showSnackbar(getString(R.string.settings_reset_settings_done));
                })
                .show();
    }

    @Override
    protected void onPlaybackStopped() {
        if (previewStatus == null) return;
        previewing = false;
        btnPreview.setText(R.string.settings_preview);
        previewStatus.setText("");
    }

    private static float snap(float value, float from, float step, float to) {
        float snapped = from + Math.round((value - from) / step) * step;
        return Math.max(from, Math.min(to, snapped));
    }
}
