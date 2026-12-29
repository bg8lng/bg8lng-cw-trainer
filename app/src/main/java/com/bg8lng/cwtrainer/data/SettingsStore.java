package com.bg8lng.cwtrainer.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import com.bg8lng.cwtrainer.core.CwSettings;
import com.bg8lng.cwtrainer.core.GroupGenerator;
import com.bg8lng.cwtrainer.core.KochCourse;
import com.bg8lng.cwtrainer.core.MorseTable;
import com.bg8lng.cwtrainer.core.WordBank;

/** Persistent user settings: CW parameters, theme, practice defaults. */
public final class SettingsStore {

    public static final String PREFS_NAME = "lcwo_settings";
    public static final int THEME_SYSTEM = 0;
    public static final int THEME_LIGHT = 1;
    public static final int THEME_DARK = 2;
    public static final int DEFAULT_DAILY_GOAL_MIN = 15;

    private final SharedPreferences prefs;

    public SettingsStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // ---------------------------------------------------------------------
    // CW parameters
    // ---------------------------------------------------------------------

    public CwSettings getCwSettings() {
        return new CwSettings(
                prefs.getInt("wpm", CwSettings.DEFAULT_WPM),
                prefs.getInt("eff_wpm", CwSettings.DEFAULT_EFF_WPM),
                prefs.getInt("tone_hz", CwSettings.DEFAULT_TONE_HZ),
                prefs.getInt("volume", CwSettings.DEFAULT_VOLUME)
        );
    }

    public int getCharSpeed() {
        return getCwSettings().getWpm();
    }

    public int getEffSpeed() {
        return getCwSettings().getEffWpm();
    }

    public void setCharSpeed(int wpm) {
        int w = CwSettings.clamp(wpm, CwSettings.MIN_WPM, CwSettings.MAX_WPM);
        int eff = Math.min(getEffSpeed(), w);
        prefs.edit().putInt("wpm", w).putInt("eff_wpm", eff).apply();
    }

    public void setEffSpeed(int effWpm) {
        int w = getCharSpeed();
        int e = CwSettings.clamp(effWpm, CwSettings.MIN_WPM, w);
        prefs.edit().putInt("eff_wpm", e).apply();
    }

    public void setToneHz(int hz) {
        prefs.edit().putInt("tone_hz",
                CwSettings.clamp(hz, CwSettings.MIN_TONE_HZ, CwSettings.MAX_TONE_HZ)).apply();
    }

    public void setVolumePercent(int volume) {
        prefs.edit().putInt("volume",
                CwSettings.clamp(volume, CwSettings.MIN_VOLUME, CwSettings.MAX_VOLUME)).apply();
    }

    // ---------------------------------------------------------------------
    // Behaviour / appearance
    // ---------------------------------------------------------------------

    public int getDailyGoalMinutes() {
        return Math.max(5, Math.min(120, prefs.getInt("daily_goal_min", DEFAULT_DAILY_GOAL_MIN)));
    }

    public void setDailyGoalMinutes(int minutes) {
        prefs.edit().putInt("daily_goal_min", Math.max(5, Math.min(120, minutes))).apply();
    }

    public int getThemeMode() {
        int m = prefs.getInt("theme_mode", THEME_SYSTEM);
        return m == THEME_LIGHT || m == THEME_DARK ? m : THEME_SYSTEM;
    }

    public void setThemeMode(int mode) {
        prefs.edit().putInt("theme_mode", mode).apply();
    }

    /** Must be called before activities are created (Application.onCreate and after changes). */
    public static void applyTheme(Context context) {
        int mode = new SettingsStore(context).getThemeMode();
        if (mode == THEME_LIGHT) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else if (mode == THEME_DARK) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    public boolean isKeepScreenOn() {
        return prefs.getBoolean("keep_screen_on", true);
    }

    public void setKeepScreenOn(boolean on) {
        prefs.edit().putBoolean("keep_screen_on", on).apply();
    }

    public boolean isHapticsEnabled() {
        return prefs.getBoolean("haptics", true);
    }

    public void setHapticsEnabled(boolean on) {
        prefs.edit().putBoolean("haptics", on).apply();
    }

    // ---------------------------------------------------------------------
    // Advanced listening effects and copy input
    // ---------------------------------------------------------------------

    /** Adds band noise to copy/listening playback when enabled. */
    public boolean isListenNoiseEnabled() {
        return prefs.getBoolean("listen_noise", false);
    }

    public void setListenNoiseEnabled(boolean on) {
        prefs.edit().putBoolean("listen_noise", on).apply();
    }

    /** Randomly varies tone strength (fading) during copy/listening playback. */
    public boolean isListenFadingEnabled() {
        return prefs.getBoolean("listen_fading", false);
    }

    public void setListenFadingEnabled(boolean on) {
        prefs.edit().putBoolean("listen_fading", on).apply();
    }

    /** Whether copy modules default to on-screen character candidates. */
    public boolean isCopyCandidatesEnabled() {
        return prefs.getBoolean("copy_candidates", true);
    }

    public void setCopyCandidatesEnabled(boolean on) {
        prefs.edit().putBoolean("copy_candidates", on).apply();
    }

    // ---------------------------------------------------------------------
    // Simulated real CW contact
    // ---------------------------------------------------------------------

    public int getQsoSpeed() {
        return Math.max(8, Math.min(40, prefs.getInt("qso_speed", 20)));
    }

    public void setQsoSpeed(int wpm) {
        prefs.edit().putInt("qso_speed", Math.max(8, Math.min(40, wpm))).apply();
    }

    public int getQsoSpeedStep() {
        return Math.max(1, Math.min(5, prefs.getInt("qso_speed_step", 2)));
    }

    public void setQsoSpeedStep(int step) {
        prefs.edit().putInt("qso_speed_step", Math.max(1, Math.min(5, step))).apply();
    }

    public int getQsoFailureLimit() {
        return Math.max(2, Math.min(6, prefs.getInt("qso_failure_limit", 3)));
    }

    public void setQsoFailureLimit(int limit) {
        prefs.edit().putInt("qso_failure_limit", Math.max(2, Math.min(6, limit))).apply();
    }

    /** 0 = off, 1 = weak, 2 = medium, 3 = strong interfering station. */
    public int getQsoQrmLevel() {
        return Math.max(0, Math.min(3, prefs.getInt("qso_qrm_level", 0)));
    }

    public void setQsoQrmLevel(int level) {
        prefs.edit().putInt("qso_qrm_level", Math.max(0, Math.min(3, level))).apply();
    }

    /** "keyer" (on-screen CW sending) or "text" (type the callsign). */
    public String getQsoInputMode() {
        String v = prefs.getString("qso_input_mode", "keyer");
        return "text".equals(v) ? "text" : "keyer";
    }

    public void setQsoInputMode(String mode) {
        prefs.edit().putString("qso_input_mode",
                "text".equals(mode) ? "text" : "keyer").apply();
    }

    /** "single" (one key, tap/long press) or "dual" (separate dit/dah keys). */
    public String getQsoKeyMode() {
        return "single".equals(prefs.getString("qso_key_mode", "dual")) ? "single" : "dual";
    }

    public void setQsoKeyMode(String mode) {
        prefs.edit().putString("qso_key_mode",
                "single".equals(mode) ? "single" : "dual").apply();
    }

    // ---------------------------------------------------------------------
    // Practice defaults
    // ---------------------------------------------------------------------

    private static boolean isDurationChoice(int min) {
        return min == 1 || min == 2 || min == 3 || min == 5;
    }

    public int getKochDurationMin() {
        int v = prefs.getInt("koch_duration_min", 1);
        return isDurationChoice(v) ? v : 1;
    }

    public void setKochDurationMin(int min) {
        prefs.edit().putInt("koch_duration_min", isDurationChoice(min) ? min : 1).apply();
    }

    public int getGroupsDurationMin() {
        int v = prefs.getInt("groups_duration_min", 1);
        return isDurationChoice(v) ? v : 1;
    }

    public void setGroupsDurationMin(int min) {
        prefs.edit().putInt("groups_duration_min", isDurationChoice(min) ? min : 1).apply();
    }

    public String getGroupsMode() {
        String v = prefs.getString("groups_mode", GroupGenerator.MODE_LETTERS);
        if (GroupGenerator.MODE_FIGURES.equals(v) || GroupGenerator.MODE_MIXED.equals(v)
                || GroupGenerator.MODE_CUSTOM.equals(v)) {
            return v;
        }
        return GroupGenerator.MODE_LETTERS;
    }

    public void setGroupsMode(String mode) {
        if (!(GroupGenerator.MODE_FIGURES.equals(mode) || GroupGenerator.MODE_MIXED.equals(mode)
                || GroupGenerator.MODE_CUSTOM.equals(mode))) {
            mode = GroupGenerator.MODE_LETTERS;
        }
        prefs.edit().putString("groups_mode", mode).apply();
    }

    public String getCustomChars() {
        return prefs.getString("custom_chars", "KMRSTU");
    }

    public void setCustomChars(String chars) {
        prefs.edit().putString("custom_chars", MorseTable.filterSupportedChars(chars)).apply();
    }

    public String getWordSource() {
        String v = prefs.getString("word_source", WordBank.SOURCE_COMMON);
        return WordBank.SOURCE_RADIO.equals(v) ? WordBank.SOURCE_RADIO : WordBank.SOURCE_COMMON;
    }

    public void setWordSource(String source) {
        prefs.edit().putString("word_source",
                WordBank.SOURCE_RADIO.equals(source) ? WordBank.SOURCE_RADIO : WordBank.SOURCE_COMMON).apply();
    }

    public int getDictationCount() {
        int c = prefs.getInt("dictation_count", 10);
        return (c == 10 || c == 20 || c == 30) ? c : 10;
    }

    public void setDictationCount(int count) {
        int c = (count == 10 || count == 20 || count == 30) ? count : 10;
        prefs.edit().putInt("dictation_count", c).apply();
    }

    /** Last Morse Machine lesson; 0 means "not set yet, follow the current Koch lesson". */
    public int getMmLesson() {
        return Math.max(0, Math.min(KochCourse.TOTAL_LESSONS, prefs.getInt("mm_lesson", 0)));
    }

    public void setMmLesson(int lesson) {
        prefs.edit().putInt("mm_lesson", KochCourse.clampLesson(lesson)).apply();
    }

    public void resetDefaults() {
        SharedPreferences.Editor e = prefs.edit();
        e.remove("wpm");
        e.remove("eff_wpm");
        e.remove("tone_hz");
        e.remove("volume");
        e.remove("daily_goal_min");
        e.remove("theme_mode");
        e.remove("keep_screen_on");
        e.remove("haptics");
        e.remove("listen_noise");
        e.remove("listen_fading");
        e.remove("copy_candidates");
        e.remove("qso_speed");
        e.remove("qso_speed_step");
        e.remove("qso_failure_limit");
        e.remove("qso_qrm_level");
        e.remove("qso_input_mode");
        e.remove("qso_key_mode");
        e.remove("koch_duration_min");
        e.remove("groups_duration_min");
        e.remove("groups_mode");
        e.remove("custom_chars");
        e.remove("word_source");
        e.remove("dictation_count");
        e.remove("mm_lesson");
        e.apply();
    }
}
