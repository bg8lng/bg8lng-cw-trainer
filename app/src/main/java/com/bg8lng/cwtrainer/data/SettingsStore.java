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
