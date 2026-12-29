package com.bg8lng.cwtrainer.audio;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;

import com.bg8lng.cwtrainer.core.MorseTimeline;

import java.util.Random;

/**
 * Low-latency CW synthesiser built on AudioTrack.
 *
 * <p>The player streams a precise sequence of sine tones and silence. All
 * timing comes from {@link MorseTimeline}; a short raised-cosine style linear
 * ramp on every tone avoids key clicks. Progress is derived from the actual
 * playback head, not from wall-clock time.</p>
 */
public final class MorsePlayer {

    public interface Listener {
        default void onProgress(int percent) {
        }

        default void onFinished() {
        }

        default void onError(String message) {
        }
    }

    private static final int SAMPLE_RATE = 44100;
    private static final int CHUNK_FRAMES = 1024;
    private static final int FADE_MS = 4;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Object lock = new Object();

    private AudioTrack track;
    private Thread worker;
    private volatile boolean cancelled = true;
    private volatile int generation = 0;
    private Listener listener;
    private MorseTimeline activeTimeline;
    private long totalFrames;
    private Runnable progressRunnable;

    public boolean isPlaying() {
        synchronized (lock) {
            return !cancelled && track != null;
        }
    }

    /**
     * Starts playing the timeline. Any previous playback is stopped silently.
     */
    public void play(MorseTimeline timeline, Listener listener) {
        play(timeline, MorsePlaybackOptions.DRY, listener);
    }

    /**
     * Starts playback with optional synthetic band noise and slow random
     * amplitude fading. Passing null options is equivalent to dry playback.
     */
    public void play(MorseTimeline timeline, MorsePlaybackOptions options, Listener listener) {
        if (timeline == null || timeline.isEmpty()) {
            if (listener != null) listener.onFinished();
            return;
        }
        stopInternal();
        final MorsePlaybackOptions effectiveOptions =
                options == null ? MorsePlaybackOptions.DRY : options;

        final int gen;
        final AudioTrack newTrack;
        final long frames;
        try {
            newTrack = createTrack();
            frames = msToFrames(timeline.getTotalMs());
            if (newTrack == null || frames <= 0) {
                if (listener != null) listener.onError("无法初始化音频输出");
                releaseTrackQuietly(newTrack);
                return;
            }
        } catch (Exception ex) {
            if (listener != null) listener.onError("无法初始化音频输出");
            return;
        }

        synchronized (lock) {
            gen = ++generation;
            track = newTrack;
            worker = null;
            this.listener = listener;
            activeTimeline = timeline;
            totalFrames = frames;
            cancelled = false;
            try {
                newTrack.play();
            } catch (Exception ex) {
                cancelled = true;
                track = null;
                releaseTrackQuietly(newTrack);
                if (listener != null) listener.onError("音频播放失败");
                return;
            }
            final long framesForWorker = frames;
            worker = new Thread(() -> writeAll(gen, newTrack, timeline, framesForWorker,
                    effectiveOptions),
                    "LcwoMorsePlayer");
            worker.setDaemon(true);
            worker.start();
        }

        mainHandler.removeCallbacksAndMessages(null);
        final int progressGen = gen;
        final MorseTimeline progressTimeline = timeline;
        progressRunnable = new Runnable() {
            @Override
            public void run() {
                AudioTrack t;
                Listener l;
                long total;
                synchronized (lock) {
                    if (cancelled || generation != progressGen || track == null) return;
                    t = track;
                    l = MorsePlayer.this.listener;
                    total = totalFrames;
                }
                if (t == null || total <= 0) return;
                long framesPlayed = t.getPlaybackHeadPosition() & 0xFFFFFFFFL;
                int percent = (int) Math.min(100L, framesPlayed * 100L / total);
                if (l != null) l.onProgress(percent);
                synchronized (lock) {
                    if (!cancelled && generation == progressGen) {
                        mainHandler.postDelayed(this, 90);
                    }
                }
            }
        };
        mainHandler.postDelayed(progressRunnable, 90);
    }

    /** Stops playback immediately. No callback is delivered for a user stop. */
    public void stop() {
        stopInternal();
    }

    /** Releases resources; the player may still be reused after release(). */
    public void release() {
        stopInternal();
    }

    private void stopInternal() {
        AudioTrack toRelease;
        Thread oldWorker;
        synchronized (lock) {
            cancelled = true;
            generation++;
            toRelease = track;
            track = null;
            oldWorker = worker;
            worker = null;
            listener = null;
            activeTimeline = null;
            totalFrames = 0;
        }
        mainHandler.removeCallbacksAndMessages(null);
        progressRunnable = null;
        if (oldWorker != null) oldWorker.interrupt();
        releaseTrackQuietly(toRelease);
    }

    private static AudioTrack createTrack() {
        int minBuffer = AudioTrack.getMinBufferSize(SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuffer <= 0) minBuffer = 4096;
        int bufferSize = Math.max(minBuffer, 8192);
        AudioTrack.Builder builder = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build())
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(bufferSize);
        AudioTrack t = builder.build();
        if (t.getState() != AudioTrack.STATE_INITIALIZED) {
            t.release();
            return null;
        }
        return t;
    }

    private static void releaseTrackQuietly(AudioTrack t) {
        if (t == null) return;
        try {
            t.pause();
        } catch (Exception ignored) {
        }
        try {
            t.flush();
        } catch (Exception ignored) {
        }
        try {
            t.stop();
        } catch (Exception ignored) {
        }
        try {
            t.release();
        } catch (Exception ignored) {
        }
    }

    private void writeAll(int gen, AudioTrack t, MorseTimeline timeline, long expectedFrames,
                          MorsePlaybackOptions options) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
        } catch (Exception ignored) {
        }
        try {
            SignalState signal = new SignalState(options, timeline.getVolumePercent());
            double cursorMs = 0;
            for (MorseTimeline.Tone tone : timeline.getTones()) {
                if (cancelled || generation != gen) return;
                if (tone.startMs > cursorMs) {
                    if (!writeSilence(gen, t, tone.startMs - cursorMs, signal)) return;
                }
                if (!writeTone(gen, t, tone.lengthMs(), timeline.getToneHz(),
                        timeline.getVolumePercent(), signal)) {
                    return;
                }
                cursorMs = tone.endMs;
            }
            if (timeline.getTotalMs() > cursorMs) {
                if (!writeSilence(gen, t, timeline.getTotalMs() - cursorMs, signal)) return;
            }

            // Wait until the hardware has actually consumed the final frames.
            while (!cancelled && generation == gen) {
                long head = t.getPlaybackHeadPosition() & 0xFFFFFFFFL;
                if (head >= expectedFrames) break;
                Thread.sleep(20);
            }
            if (cancelled || generation != gen) return;

            boolean completed = false;
            AudioTrack toRelease = null;
            synchronized (lock) {
                if (generation == gen && !cancelled) {
                    completed = true;
                    toRelease = track;
                    track = null;
                    worker = null;
                }
            }
            releaseTrackQuietly(toRelease);
            if (completed) {
                mainHandler.post(() -> {
                    Listener l;
                    synchronized (lock) {
                        if (cancelled || generation != gen) return;
                        l = listener;
                    }
                    if (l != null) {
                        l.onProgress(100);
                        l.onFinished();
                    }
                });
            }
        } catch (InterruptedException ignored) {
        } catch (Exception ex) {
            boolean report = !cancelled && generation == gen;
            if (report) {
                mainHandler.post(() -> {
                    Listener l;
                    synchronized (lock) {
                        if (cancelled || generation != gen) return;
                        l = listener;
                    }
                    if (l != null) l.onError("音频播放出错");
                });
            }
        }
    }

    private boolean writeSilence(int gen, AudioTrack t, double durationMs, SignalState signal) {
        long frames = msToFrames(durationMs);
        if (frames <= 0) return true;
        byte[] silence = new byte[CHUNK_FRAMES * 2];
        if (signal == null || !signal.noiseEnabled()) {
            // Fast path: a zero-filled buffer is reused for every chunk.
            long remaining = frames;
            while (remaining > 0) {
                if (cancelled || generation != gen) return false;
                int chunk = (int) Math.min(CHUNK_FRAMES, remaining);
                int bytes = chunk * 2;
                int offset = 0;
                while (offset < bytes) {
                    int n = t.write(silence, offset, bytes - offset);
                    if (n < 0) return false;
                    offset += n;
                }
                remaining -= chunk;
            }
            return true;
        }
        long remaining = frames;
        while (remaining > 0) {
            if (cancelled || generation != gen) return false;
            int chunk = (int) Math.min(CHUNK_FRAMES, remaining);
            for (int i = 0; i < chunk; i++) {
                int value = (int) Math.round(signal.noiseSample());
                if (value > 32767) value = 32767;
                if (value < -32768) value = -32768;
                silence[i * 2] = (byte) (value & 0xFF);
                silence[i * 2 + 1] = (byte) ((value >> 8) & 0xFF);
            }
            int bytes = chunk * 2;
            int offset = 0;
            while (offset < bytes) {
                int n = t.write(silence, offset, bytes - offset);
                if (n < 0) return false;
                offset += n;
            }
            remaining -= chunk;
        }
        return true;
    }

    private boolean writeTone(int gen, AudioTrack t, double durationMs, int toneHz,
                              int volumePercent, SignalState signal) {
        long frames = msToFrames(durationMs);
        if (frames <= 0) return true;
        final double frequency = Math.max(80, Math.min(3000, toneHz));
        final double amp = Math.max(0f, Math.min(1f, volumePercent / 100f)) * 0.86;
        final double amplitude = 32767.0 * amp;
        final long fadeFrames = Math.min((long) (SAMPLE_RATE * FADE_MS / 1000.0), frames / 2);
        final double phaseStep = 2.0 * Math.PI * frequency / SAMPLE_RATE;
        final byte[] buffer = new byte[CHUNK_FRAMES * 2];
        double phase = 0.0;
        long writtenFrames = 0;
        while (writtenFrames < frames) {
            if (cancelled || generation != gen) return false;
            int chunk = (int) Math.min(CHUNK_FRAMES, frames - writtenFrames);
            for (int i = 0; i < chunk; i++) {
                long position = writtenFrames + i;
                double envelope = 1.0;
                if (fadeFrames > 0) {
                    if (position < fadeFrames) {
                        envelope = (position + 1.0) / (fadeFrames + 1.0);
                    } else if (position >= frames - fadeFrames) {
                        envelope = (frames - position) / (double) (fadeFrames + 1.0);
                    }
                }
                double toneGain = signal == null ? 1.0 : signal.toneGain();
                double noise = signal == null ? 0.0 : signal.noiseSample();
                double sample = Math.sin(phase) * amplitude * envelope * toneGain + noise;
                phase += phaseStep;
                if (phase > 2.0 * Math.PI) phase -= 2.0 * Math.PI;
                int value = (int) Math.round(sample);
                if (value > 32767) value = 32767;
                if (value < -32768) value = -32768;
                buffer[i * 2] = (byte) (value & 0xFF);
                buffer[i * 2 + 1] = (byte) ((value >> 8) & 0xFF);
            }
            int bytes = chunk * 2;
            int offset = 0;
            while (offset < bytes) {
                int written = t.write(buffer, offset, bytes - offset);
                if (written < 0) return false;
                offset += written;
            }
            writtenFrames += chunk;
        }
        return true;
    }

    /**
     * Per-playback state for continuous band noise and a slow random tone
     * amplitude walk. It is created and consumed only by the audio writer thread.
     */
    private static final class SignalState {
        private final boolean noise;
        private final boolean fading;
        private final Random random = new Random();
        private final double noiseAmplitude;
        private double gain = 1.0;
        private double target = 1.0;
        private long nextTargetToneSample = 0;
        private long toneSamples = 0;

        SignalState(MorsePlaybackOptions options, int volumePercent) {
            noise = options != null && options.isBackgroundNoise();
            fading = options != null && options.isRandomFading();
            double volumeScale = Math.max(0.35, Math.min(1.0, volumePercent / 100.0));
            noiseAmplitude = 0.04 * 32767.0 * volumeScale;
        }

        boolean noiseEnabled() {
            return noise;
        }

        double noiseSample() {
            if (!noise) return 0.0;
            return (random.nextDouble() * 2.0 - 1.0) * noiseAmplitude;
        }

        double toneGain() {
            if (!fading) return 1.0;
            if (toneSamples >= nextTargetToneSample) {
                target = 0.5 + random.nextDouble() * 0.5;
                nextTargetToneSample = toneSamples
                        + (long) (SAMPLE_RATE * (0.12 + random.nextDouble() * 0.22));
            }
            gain += (target - gain) * 0.00035;
            toneSamples++;
            return gain;
        }
    }

    private static long msToFrames(double ms) {
        return Math.max(0L, Math.round(ms * SAMPLE_RATE / 1000.0));
    }
}
