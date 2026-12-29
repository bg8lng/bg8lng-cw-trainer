package com.bg8lng.cwtrainer.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Small offline word banks for dictation practice. */
public final class WordBank {

    public static final String SOURCE_COMMON = "common";
    public static final String SOURCE_RADIO = "radio";

    private WordBank() {
    }

    private static final String[] COMMON = {
            "able", "about", "above", "across", "action", "after", "again", "age", "agree", "air",
            "all", "allow", "almost", "alone", "along", "already", "also", "always", "among", "animal",
            "another", "answer", "apple", "area", "arm", "around", "arrive", "art", "ask", "away",
            "baby", "back", "bad", "bag", "ball", "band", "bank", "base", "basket", "bath",
            "beach", "bear", "beat", "beauty", "because", "become", "bed", "before", "begin", "behind",
            "believe", "bell", "below", "best", "better", "between", "big", "bird", "black", "block",
            "boat", "body", "book", "born", "both", "bottom", "box", "branch", "bread", "break",
            "bright", "bring", "brother", "brown", "build", "burn", "bus", "business", "busy", "but",
            "buy", "cake", "call", "camera", "camp", "candle", "cap", "car", "card", "care",
            "carry", "cat", "catch", "cause", "chair", "chance", "change", "check", "child", "choose",
            "church", "city", "class", "clean", "clear", "climb", "clock", "close", "cloth", "cloud",
            "club", "coat", "coffee", "cold", "collect", "color", "come", "common", "cook", "cool",
            "copy", "corner", "correct", "cost", "count", "country", "course", "cover", "cow", "create",
            "cross", "crowd", "cry", "cup", "cut", "dance", "dark", "day", "dead", "deal",
            "dear", "decide", "deep", "desk", "dinner", "direction", "discover", "distance", "doctor", "dog",
            "door", "double", "down", "draw", "dream", "dress", "drink", "drive", "drop", "dry",
            "during", "each", "early", "earth", "east", "easy", "eat", "edge", "education", "effect",
            "egg", "eight", "either", "else", "end", "enemy", "energy", "enjoy", "enough", "enter",
            "equal", "even", "evening", "event", "ever", "every", "example", "except", "excited", "exercise",
            "expect", "experience", "eye", "face", "fact", "fair", "fall", "family", "famous", "far",
            "farm", "fast", "father", "favorite", "fear", "feel", "few", "field", "fill", "film",
            "find", "fine", "finger", "finish", "fire", "first", "fish", "fit", "five", "fix",
            "flat", "floor", "flower", "fly", "follow", "food", "foot", "force", "forest", "forget",
            "fork", "form", "four", "free", "friend", "from", "front", "fruit", "full", "fun",
            "funny", "game", "garden", "gas", "gate", "gather", "gentle", "get", "gift", "girl",
            "give", "glad", "glass", "goal", "gold", "good", "grass", "gray", "great", "green",
            "ground", "group", "grow", "guess", "guest", "guide", "gun", "hair", "half", "hall",
            "hand", "happen", "happy", "hard", "hat", "head", "hear", "heart", "heat", "heavy",
            "help", "here", "high", "hill", "history", "hit", "hold", "hole", "home", "hope",
            "horse", "hospital", "hot", "hour", "house", "how", "human", "hundred", "hungry", "hurry",
            "ice", "idea", "important", "inside", "instead", "interest", "iron", "island", "item", "job",
            "join", "joy", "jump", "just", "keep", "key", "kid", "kind", "king", "kitchen",
            "knee", "knife", "knock", "know", "lady", "lake", "lamp", "land", "language", "large",
            "last", "late", "laugh", "law", "lead", "learn", "leave", "left", "leg", "less",
            "let", "letter", "life", "light", "like", "line", "lion", "list", "listen", "little",
            "live", "long", "look", "lose", "lot", "loud", "love", "low", "luck", "machine",
            "made", "main", "make", "man", "many", "map", "mark", "market", "master", "matter",
            "may", "maybe", "meal", "mean", "measure", "meat", "medicine", "meet", "member", "middle",
            "might", "mile", "milk", "mind", "mine", "minute", "miss", "mistake", "mix", "model",
            "modern", "moment", "money", "month", "moon", "more", "morning", "most", "mother", "mountain",
            "mouse", "mouth", "move", "much", "music", "must", "name", "near", "neck", "need",
            "neighbor", "never", "new", "news", "next", "night", "noise", "none", "noon", "north",
            "nose", "note", "nothing", "notice", "now", "number", "nurse", "ocean", "offer", "office",
            "often", "oil", "old", "once", "one", "only", "open", "opinion", "orange", "order",
            "other", "out", "outside", "over", "own", "page", "pain", "paint", "pair", "paper",
            "parent", "park", "part", "party", "pass", "past", "pay", "peace", "people", "perhaps",
            "person", "pick", "picture", "piece", "place", "plan", "plant", "play", "please", "pocket",
            "point", "police", "poor", "possible", "post", "power", "practice", "prepare", "present", "pretty",
            "price", "print", "problem", "produce", "promise", "protect", "proud", "provide", "public", "pull",
            "push", "put", "question", "quick", "quiet", "quite", "race", "radio", "rain", "raise",
            "reach", "read", "ready", "real", "reason", "receive", "record", "red", "remember", "repeat",
            "reply", "rest", "return", "rich", "ride", "right", "ring", "rise", "river", "road",
            "rock", "room", "round", "rule", "run", "sad", "safe", "said", "sail", "salt",
            "same", "sand", "save", "say", "school", "science", "sea", "season", "seat", "second",
            "see", "seem", "sell", "send", "sense", "sent", "sentence", "serve", "set", "seven",
            "several", "shall", "shape", "share", "sharp", "sheep", "ship", "shoe", "shop", "short",
            "should", "show", "side", "sign", "silent", "simple", "since", "sing", "sister", "sit",
            "six", "size", "skill", "sky", "sleep", "slow", "small", "smile", "snow", "soft",
            "soil", "some", "song", "soon", "sound", "south", "space", "speak", "special", "speed",
            "spell", "spend", "spoon", "sport", "spring", "stand", "star", "start", "state", "station",
            "stay", "step", "stick", "still", "stone", "stop", "store", "story", "straight", "strange",
            "street", "strong", "student", "study", "such", "sugar", "summer", "sun", "sure", "surface",
            "surprise", "sweet", "swim", "system", "table", "tail", "take", "talk", "tall", "teach",
            "team", "tell", "ten", "tent", "term", "terrible", "test", "than", "thank", "that",
            "their", "them", "then", "there", "these", "they", "thing", "think", "third", "this",
            "those", "though", "thought", "thousand", "three", "through", "time", "tired", "today", "together",
            "told", "tomorrow", "too", "took", "top", "touch", "toward", "town", "train", "travel",
            "tree", "trip", "trouble", "true", "try", "turn", "two", "type", "under", "understand",
            "until", "up", "upon", "use", "usual", "valley", "value", "various", "very", "village",
            "visit", "voice", "wait", "walk", "wall", "want", "war", "warm", "wash", "watch",
            "water", "way", "weak", "wear", "weather", "week", "weight", "well", "west", "wet",
            "what", "wheel", "when", "where", "which", "while", "white", "who", "whole", "why",
            "wide", "wife", "wild", "will", "win", "wind", "window", "wing", "winter", "wire",
            "wise", "wish", "with", "within", "without", "woman", "wonder", "wood", "word", "work",
            "world", "would", "write", "wrong", "yard", "year", "yellow", "yes", "yesterday", "yet",
            "you", "young", "your"
    };

    private static final String[] RADIO = {
            "antenna", "amplifier", "attenuator", "band", "beacon", "callsign", "capacitor", "carrier",
            "contact", "contest", "crystal", "dipole", "distance", "earth", "electron", "filter",
            "frequency", "ground", "harmonic", "headphone", "impedance", "inductor", "interference", "key",
            "kilowatt", "lightning", "logbook", "microphone", "mode", "modulation", "noise", "oscillator",
            "output", "power", "propagation", "radio", "receiver", "report", "resistor", "signal",
            "skywave", "solar", "station", "static", "telegraph", "telephone", "tower", "transformer",
            "transmitter", "transceiver", "tune", "tuner", "voltage", "watt", "wavelength", "weather",
            "wire", "yagi", "qsl", "qso", "qth", "cq", "roger", "over",
            "copy", "confirm", "portable", "mobile", "repeater", "simplex", "duplex", "net",
            "check", "handle", "name", "location", "address", "temperature", "wind", "cloudy",
            "sunny", "rain", "snow", "clear", "storm", "mayday", "sos", "thank",
            "please", "again", "hello", "good", "morning", "evening", "night", "north",
            "south", "east", "west", "fine", "cold", "warm", "hot", "zero",
            "one", "two", "three", "four", "five", "six", "seven", "eight", "nine"
    };

    public static String[] wordsFor(String source) {
        return SOURCE_RADIO.equals(source) ? RADIO : COMMON;
    }

    /** Returns {@code count} uppercase words, avoiding immediate repetitions. */
    public static List<String> pick(String source, int count, Random random) {
        String[] src = wordsFor(source);
        List<String> pool = new ArrayList<>(Arrays.asList(src));
        List<String> out = new ArrayList<>();
        int wanted = Math.max(1, count);
        while (out.size() < wanted) {
            Collections.shuffle(pool, random);
            for (String w : pool) {
                if (out.size() >= wanted) break;
                String upper = w.toUpperCase(Locale.ROOT);
                if (!out.isEmpty() && out.get(out.size() - 1).equals(upper) && pool.size() > 1) continue;
                out.add(upper);
            }
        }
        return out;
    }
}
