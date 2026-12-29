package com.bg8lng.cwtrainer.data;

import org.json.JSONException;
import org.json.JSONObject;

/** One completed practice session, persisted in the history list. */
public final class SessionRecord {

    public static final String MODE_KOCH = "koch";
    public static final String MODE_MACHINE = "machine";
    public static final String MODE_GROUPS = "groups";
    public static final String MODE_WORDS = "words";
    public static final String MODE_CALLSIGNS = "callsigns";
    public static final String MODE_PLAIN = "plain";

    public final String mode;
    public final String detail;
    public final long timestamp;
    public final int chars;
    public final int errors;
    public final double accuracyPct;
    public final long seconds;
    public final double wpm;

    public SessionRecord(String mode, String detail, long timestamp, int chars, int errors,
                         double accuracyPct, long seconds, double wpm) {
        this.mode = mode;
        this.detail = detail == null ? "" : detail;
        this.timestamp = timestamp;
        this.chars = chars;
        this.errors = errors;
        this.accuracyPct = accuracyPct;
        this.seconds = seconds;
        this.wpm = wpm;
    }

    public static String modeLabel(String mode) {
        if (mode == null) return "练习";
        switch (mode) {
            case MODE_KOCH:
                return "Koch 课程";
            case MODE_MACHINE:
                return "Morse Machine";
            case MODE_GROUPS:
                return "代码组";
            case MODE_WORDS:
                return "单词听写";
            case MODE_CALLSIGNS:
                return "呼号听写";
            case MODE_PLAIN:
                return "文本抄收";
            default:
                return "练习";
        }
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("mode", mode);
            o.put("detail", detail);
            o.put("ts", timestamp);
            o.put("chars", chars);
            o.put("errors", errors);
            o.put("acc", accuracyPct);
            o.put("sec", seconds);
            o.put("wpm", wpm);
        } catch (JSONException ignored) {
        }
        return o;
    }

    public static SessionRecord fromJson(JSONObject o) {
        if (o == null) return null;
        return new SessionRecord(
                o.optString("mode", ""),
                o.optString("detail", ""),
                o.optLong("ts", 0L),
                o.optInt("chars", 0),
                o.optInt("errors", 0),
                o.optDouble("acc", 0.0),
                o.optLong("sec", 0L),
                o.optDouble("wpm", 0.0)
        );
    }
}
