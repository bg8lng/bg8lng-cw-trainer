package com.bg8lng.cwtrainer.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.bg8lng.cwtrainer.core.CopyResult;
import com.bg8lng.cwtrainer.core.KochCourse;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * All persistent learning progress. Stored as SharedPreferences with small
 * JSON documents so the app stays fully offline and needs no database layer.
 */
public final class ProgressStore {

    public static final String PREFS_NAME = "lcwo_progress";

    private static final String KEY_TOTAL_CHARS = "total_chars";
    private static final String KEY_TOTAL_SECONDS = "total_seconds";
    private static final String KEY_TOTAL_SESSIONS = "total_sessions";
    private static final String KEY_ACC_WEIGHTED_BITS = "acc_weighted_bits";
    private static final String KEY_HISTORY = "history";
    private static final String KEY_DAILY = "daily";
    private static final String KEY_CHAR_STATS = "char_stats";
    private static final String KEY_MM_BADNESS = "mm_badness";
    private static final String KEY_MM_COUNT = "mm_count";
    private static final String KEY_KOCH_CURRENT = "koch_current";
    private static final String KEY_HISTORY_LIMIT = "history_limit";

    private static final int MAX_HISTORY = 150;

    private final SharedPreferences prefs;

    public ProgressStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    // ---------------------------------------------------------------------
    // Koch course progress
    // ---------------------------------------------------------------------

    public synchronized int getCurrentLesson() {
        return KochCourse.clampLesson(prefs.getInt(KEY_KOCH_CURRENT, 1));
    }

    public synchronized int getLessonBest(int lesson) {
        int l = KochCourse.clampLesson(lesson);
        return prefs.getInt("koch_best_" + l, -1);
    }

    public synchronized int getLessonAttempts(int lesson) {
        int l = KochCourse.clampLesson(lesson);
        return prefs.getInt("koch_attempts_" + l, 0);
    }

    public synchronized int getCompletedLessons() {
        int n = 0;
        for (int l = 1; l <= KochCourse.TOTAL_LESSONS; l++) {
            if (prefs.getInt("koch_best_" + l, -1) >= KochCourse.PASS_PERCENT) n++;
        }
        return n;
    }

    // ---------------------------------------------------------------------
    // Recording sessions
    // ---------------------------------------------------------------------

    /** Result of a Koch lesson attempt, including course progression. */
    public static final class RecordOutcome {
        public final int lesson;
        public final int bestBefore;
        public final int bestAfter;
        public final boolean newBest;
        public final boolean passed;
        public final boolean advanced;
        public final int currentLesson;

        RecordOutcome(int lesson, int bestBefore, int bestAfter, boolean newBest,
                      boolean passed, boolean advanced, int currentLesson) {
            this.lesson = lesson;
            this.bestBefore = bestBefore;
            this.bestAfter = bestAfter;
            this.newBest = newBest;
            this.passed = passed;
            this.advanced = advanced;
            this.currentLesson = currentLesson;
        }
    }

    /**
     * Records a copy-style result (Koch, code groups, plain text). Char-level
     * deltas from the alignment are merged into mastery statistics.
     */
    public synchronized RecordOutcome recordCopySession(String mode, String detail,
                                                        CopyResult result, int lesson) {
        SessionRecord rec = addSessionInternal(mode, detail, result.sentChars, result.errors,
                result.accuracyPct, Math.max(0L, Math.round(result.durationSec)),
                result.realWpm, result.charDelta);
        if (SessionRecord.MODE_KOCH.equals(mode) && lesson >= 1) {
            int l = KochCourse.clampLesson(lesson);
            int bestBefore = prefs.getInt("koch_best_" + l, -1);
            int rounded = (int) Math.round(result.accuracyPct);
            int bestAfter = Math.max(bestBefore, rounded);
            boolean passed = KochCourse.isPass(result.accuracyPct);
            int oldCurrent = getCurrentLesson();
            int newCurrent = oldCurrent;
            if (passed && l >= oldCurrent) {
                newCurrent = l >= KochCourse.TOTAL_LESSONS
                        ? KochCourse.TOTAL_LESSONS : l + 1;
            }
            boolean advanced = newCurrent > oldCurrent;
            SharedPreferences.Editor e = prefs.edit();
            e.putInt("koch_best_" + l, bestAfter);
            e.putInt("koch_attempts_" + l, prefs.getInt("koch_attempts_" + l, 0) + 1);
            e.putInt(KEY_KOCH_CURRENT, newCurrent);
            e.apply();
            return new RecordOutcome(l, bestBefore, bestAfter, rounded > bestBefore,
                    passed, advanced, newCurrent);
        }
        return new RecordOutcome(lesson, -1, -1, false, false, false, getCurrentLesson());
    }

    /**
     * Records a session whose statistics are already aggregated (word/callsign
     * dictation, Morse Machine).
     */
    public synchronized SessionRecord recordSession(String mode, String detail, int chars,
                                                    int errors, double accuracyPct, long seconds,
                                                    double wpm, Map<Character, int[]> charDelta) {
        return addSessionInternal(mode, detail, chars, errors, accuracyPct, seconds, wpm, charDelta);
    }

    private SessionRecord addSessionInternal(String mode, String detail, int chars, int errors,
                                             double accuracyPct, long seconds, double wpm,
                                             Map<Character, int[]> charDelta) {
        long now = System.currentTimeMillis();
        int safeChars = Math.max(0, chars);
        int safeErrors = Math.max(0, errors);
        long safeSeconds = Math.max(0L, seconds);
        double safeAcc = Double.isFinite(accuracyPct) ? Math.max(0.0, Math.min(100.0, accuracyPct)) : 0.0;
        double safeWpm = Double.isFinite(wpm) ? Math.max(0.0, wpm) : 0.0;

        SessionRecord rec = new SessionRecord(mode, detail, now, safeChars, safeErrors,
                safeAcc, safeSeconds, safeWpm);

        // Cumulative aggregates.
        int totalChars = prefs.getInt(KEY_TOTAL_CHARS, 0) + safeChars;
        int totalSessions = prefs.getInt(KEY_TOTAL_SESSIONS, 0) + 1;
        double weighted = Double.longBitsToDouble(prefs.getLong(KEY_ACC_WEIGHTED_BITS,
                Double.doubleToLongBits(0.0)));
        weighted += safeAcc * Math.max(1, safeChars);

        SharedPreferences.Editor e = prefs.edit();
        e.putInt(KEY_TOTAL_CHARS, totalChars);
        e.putInt(KEY_TOTAL_SESSIONS, totalSessions);
        e.putLong(KEY_ACC_WEIGHTED_BITS, Double.doubleToLongBits(weighted));

        // History (newest first, bounded).
        JSONArray oldHistory = getJsonArray(KEY_HISTORY);
        JSONArray newHistory = new JSONArray();
        newHistory.put(rec.toJson());
        for (int i = 0; i < oldHistory.length() && i < MAX_HISTORY - 1; i++) {
            Object o = oldHistory.opt(i);
            if (o != null) newHistory.put(o);
        }
        e.putString(KEY_HISTORY, newHistory.toString());

        // Character mastery.
        if (charDelta != null && !charDelta.isEmpty()) {
            JSONObject stats = getJsonObject(KEY_CHAR_STATS);
            mergeCharStats(stats, charDelta);
            e.putString(KEY_CHAR_STATS, stats.toString());
        }

        e.apply();
        return rec;
    }

    /**
     * Adds actual foreground learning time. Daily goal minutes and total
     * practice minutes come from this method, so time spent studying a new
     * character counts even when no graded session is completed. Session
     * records deliberately do not add seconds again.
     */
    public synchronized void addLearningTime(long seconds) {
        if (seconds <= 0) return;
        long now = System.currentTimeMillis();
        JSONObject daily = getJsonObject(KEY_DAILY);
        String key = dateKey(now);
        JSONObject point = daily.optJSONObject(key);
        if (point == null) point = new JSONObject();
        try {
            point.put("sec", point.optLong("sec", 0L) + seconds);
            daily.put(key, point);
        } catch (JSONException ignored) {
        }
        long totalSeconds = prefs.getLong(KEY_TOTAL_SECONDS, 0L) + seconds;
        prefs.edit()
                .putLong(KEY_TOTAL_SECONDS, totalSeconds)
                .putString(KEY_DAILY, daily.toString())
                .apply();
    }

    /** Merges alignment char-delta stats into the JSON stats object. */
    private static void mergeCharStats(JSONObject stats, Map<Character, int[]> delta) {
        for (Map.Entry<Character, int[]> entry : delta.entrySet()) {
            String key = String.valueOf(entry.getKey());
            JSONObject o = stats.optJSONObject(key);
            if (o == null) o = new JSONObject();
            int attempts = o.optInt("a", 0) + entry.getValue()[0];
            int errors = o.optInt("e", 0) + entry.getValue()[1];
            try {
                o.put("a", attempts);
                o.put("e", errors);
                stats.put(key, o);
            } catch (JSONException ignored) {
            }
        }
    }

    /**
     * Records one Morse Machine answer (single character) for mastery and
     * adaptive weighting. Session totals are recorded separately on exit.
     */
    public synchronized void recordCharAttempt(char ch, boolean error) {
        JSONObject stats = getJsonObject(KEY_CHAR_STATS);
        Map<Character, int[]> delta = new LinkedHashMap<>();
        delta.put(Character.toUpperCase(ch), new int[]{1, error ? 1 : 0});
        mergeCharStats(stats, delta);
        SharedPreferences.Editor e = prefs.edit();
        e.putString(KEY_CHAR_STATS, stats.toString());
        e.putInt(KEY_MM_COUNT, prefs.getInt(KEY_MM_COUNT, 0) + 1);
        e.apply();
    }

    public synchronized int getMmCount() {
        return prefs.getInt(KEY_MM_COUNT, 0);
    }

    // ---------------------------------------------------------------------
    // Morse Machine adaptive weights
    // ---------------------------------------------------------------------

    public synchronized Map<Character, Integer> getBadness() {
        Map<Character, Integer> out = new LinkedHashMap<>();
        JSONObject o = getJsonObject(KEY_MM_BADNESS);
        JSONArray names = o.names();
        if (names == null) return out;
        for (int i = 0; i < names.length(); i++) {
            String name = names.optString(i, "");
            if (name.length() != 1) continue;
            int v = o.optInt(name, 100);
            out.put(name.charAt(0), Math.max(0, Math.min(120, v)));
        }
        return out;
    }

    public synchronized void saveBadness(Map<Character, Integer> badness) {
        JSONObject o = new JSONObject();
        for (Map.Entry<Character, Integer> entry : badness.entrySet()) {
            try {
                o.put(String.valueOf(entry.getKey()), entry.getValue());
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString(KEY_MM_BADNESS, o.toString()).apply();
    }

    public synchronized void resetBadness() {
        prefs.edit().remove(KEY_MM_BADNESS).apply();
    }

    // ---------------------------------------------------------------------
    // Queries for the UI
    // ---------------------------------------------------------------------

    public static final class Summary {
        public int totalChars;
        public int totalSessions;
        public long totalSeconds;
        public double avgAccuracyPct;
        public int todaySeconds;
        public int streakDays;
        public int currentLesson;
        public int completedLessons;
        public int mmCount;
    }

    public synchronized Summary getSummary() {
        Summary s = new Summary();
        s.totalChars = prefs.getInt(KEY_TOTAL_CHARS, 0);
        s.totalSessions = prefs.getInt(KEY_TOTAL_SESSIONS, 0);
        s.totalSeconds = prefs.getLong(KEY_TOTAL_SECONDS, 0L);
        double weighted = Double.longBitsToDouble(prefs.getLong(KEY_ACC_WEIGHTED_BITS,
                Double.doubleToLongBits(0.0)));
        s.avgAccuracyPct = s.totalChars > 0 ? weighted / s.totalChars : 0.0;
        s.todaySeconds = getTodaySeconds();
        s.streakDays = getStreakDays();
        s.currentLesson = getCurrentLesson();
        s.completedLessons = getCompletedLessons();
        s.mmCount = getMmCount();
        return s;
    }

    public synchronized int getTodaySeconds() {
        JSONObject daily = getJsonObject(KEY_DAILY);
        JSONObject today = daily.optJSONObject(dateKey(System.currentTimeMillis()));
        return today == null ? 0 : (int) today.optLong("sec", 0L);
    }

    public synchronized int getTotalSecondsToday() {
        return getTodaySeconds();
    }

    public synchronized int getStreakDays() {
        JSONObject daily = getJsonObject(KEY_DAILY);
        Calendar cal = Calendar.getInstance();
        int streak = 0;
        // If nothing was done today yet, a streak from yesterday is still alive.
        if (daySeconds(daily, cal) <= 0) {
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        while (daySeconds(daily, cal) > 0) {
            streak++;
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        return streak;
    }

    private static long daySeconds(JSONObject daily, Calendar cal) {
        JSONObject o = daily.optJSONObject(dateKey(cal.getTimeInMillis()));
        return o == null ? 0L : o.optLong("sec", 0L);
    }

    public synchronized List<SessionRecord> getHistory(int limit) {
        List<SessionRecord> out = new ArrayList<>();
        JSONArray arr = getJsonArray(KEY_HISTORY);
        for (int i = 0; i < arr.length() && out.size() < limit; i++) {
            SessionRecord r = SessionRecord.fromJson(arr.optJSONObject(i));
            if (r != null) out.add(r);
        }
        return out;
    }

    public static final class CharMastery {
        public final char ch;
        public final int attempts;
        public final int errors;
        public final int accuracyPct;

        CharMastery(char ch, int attempts, int errors, int accuracyPct) {
            this.ch = ch;
            this.attempts = attempts;
            this.errors = errors;
            this.accuracyPct = accuracyPct;
        }
    }

    public synchronized List<CharMastery> getWeakChars(int limit) {
        List<CharMastery> out = new ArrayList<>();
        JSONObject stats = getJsonObject(KEY_CHAR_STATS);
        JSONArray names = stats.names();
        if (names == null) return out;
        for (int i = 0; i < names.length(); i++) {
            String key = names.optString(i, "");
            if (key.length() != 1) continue;
            JSONObject o = stats.optJSONObject(key);
            if (o == null) continue;
            int attempts = o.optInt("a", 0);
            int errors = Math.min(attempts, o.optInt("e", 0));
            if (attempts <= 0) continue;
            int acc = (int) Math.round(100.0 * (attempts - errors) / attempts);
            out.add(new CharMastery(key.charAt(0), attempts, errors, acc));
        }
        Collections.sort(out, (a, b) -> {
            if (a.accuracyPct != b.accuracyPct) return Integer.compare(a.accuracyPct, b.accuracyPct);
            if (a.attempts != b.attempts) return Integer.compare(b.attempts, a.attempts);
            return Character.compare(a.ch, b.ch);
        });
        if (out.size() > limit) {
            return new ArrayList<>(out.subList(0, limit));
        }
        return out;
    }

    public static final class DailyPoint {
        public final String dateKey;
        public final String label;
        public final int seconds;
        public final boolean today;

        DailyPoint(String dateKey, String label, int seconds, boolean today) {
            this.dateKey = dateKey;
            this.label = label;
            this.seconds = seconds;
            this.today = today;
        }
    }

    /** Last {@code days} daily activity points, oldest first. */
    public synchronized List<DailyPoint> getDailySeries(int days) {
        int safeDays = Math.max(1, days);
        JSONObject daily = getJsonObject(KEY_DAILY);
        List<DailyPoint> out = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        cal.add(Calendar.DAY_OF_YEAR, -(safeDays - 1));
        String todayKey = dateKey(System.currentTimeMillis());
        String[] weekdays = {"日", "一", "二", "三", "四", "五", "六"};
        for (int i = 0; i < safeDays; i++) {
            String key = dateKey(cal.getTimeInMillis());
            JSONObject o = daily.optJSONObject(key);
            int sec = o == null ? 0 : (int) o.optLong("sec", 0L);
            String label = weekdays[cal.get(Calendar.DAY_OF_WEEK) - 1];
            out.add(new DailyPoint(key, label, sec, key.equals(todayKey)));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return out;
    }

    public synchronized void resetAll() {
        prefs.edit().clear().apply();
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private JSONObject getJsonObject(String key) {
        String raw = prefs.getString(key, null);
        if (raw == null) return new JSONObject();
        try {
            return new JSONObject(raw);
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private JSONArray getJsonArray(String key) {
        String raw = prefs.getString(key, null);
        if (raw == null) return new JSONArray();
        try {
            return new JSONArray(raw);
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    public static String dateKey(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(millis));
    }
}
