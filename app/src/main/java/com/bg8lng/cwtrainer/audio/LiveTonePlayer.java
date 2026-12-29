package com.bg8lng.cwtrainer.audio;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;

/**
 * Low-latency, live CW side tone. The audio is synthesised sample-by-sample as
 * a sine wave while the key is down; no recorded audio assets are involved.
 * While started the player keeps a silent stream running so that a key-down
 * can turn the carrier on immediately. A short linear ramp avoids clicks.
 */
public final class LiveTonePlayer {

    private static final int SAMPLE_RATE = 44100;
    private static final int CHUNK_FRAMES = 512;
    private static final int FADE_MS = 5;

    private final Object lock = new Object();

    private AudioTrack track;
    private Thread worker;
    private volatile boolean running = false;
    private volatile boolean toneOn = false;
    private volatile int toneHz = 800;
    private volatile int volumePercent = 80;
    private volatile int generation = 0;

    public boolean isRunning() {
        synchronized (lock) {
            return running && track != null;
        }
    }

    public boolean isToneOn() {
        return running && toneOn;
    }

    /**
     * Starts the silent carrier stream. Returns false if audio output is not
     * available on this device. The player can be reused after stop().
     */
    public boolean start(int toneHz, int volumePercent) {
        stopInternal();
        AudioTrack newTrack;
        try {
            newTrack = createTrack();
        } catch (Exception ignored) {
            newTrack = null;
        }
        if (newTrack == null) return false;
        final AudioTrack startedTrack = newTrack;
        final int gen;
        synchronized (lock) {
            gen = ++generation;
            track = startedTrack;
            this.toneHz = clampTone(toneHz);
            this.volumePercent = clampVolume(volumePercent);
            toneOn = false;
            running = true;
            try {
                startedTrack.play();
            } catch (Exception ex) {
                running = false;
                track = null;
                releaseTrackQuietly(startedTrack);
                return false;
            }
            Thread writer = new Thread(() -> writeLoop(gen, startedTrack), "LcwoLiveTone");
            writer.setDaemon(true);
            worker = writer;
            writer.start();
        }
        return true;
    }

    /** Updates tone parameters without restarting the audio stream. */
    public void updateTone(int toneHz, int volumePercent) {
        this.toneHz = clampTone(toneHz);
        this.volumePercent = clampVolume(volumePercent);
    }

    /** Turns the carrier on or off immediately (with a short anti-click ramp). */
    public void setToneOn(boolean on) {
        toneOn = on && running;
    }

    /** Stops the stream and releases the audio track. */
    public void stop() {
        stopInternal();
    }

    /** Alias for stop(); the player is reusable. */
    public void release() {
        stopInternal();
    }

    private void stopInternal() {
        Thread oldWorker;
        AudioTrack oldTrack;
        synchronized (lock) {
            running = false;
            toneOn = false;
            generation++;
            oldWorker = worker;
            worker = null;
            oldTrack = track;
            track = null;
        }
        if (oldWorker != null) oldWorker.interrupt();
        releaseTrackQuietly(oldTrack);
    }

    private void writeLoop(int gen, AudioTrack t) {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
        } catch (Exception ignored) {
        }
        final byte[] buffer = new byte[CHUNK_FRAMES * 2];
        final double fadeFrames = Math.max(1.0, SAMPLE_RATE * (FADE_MS / 1000.0));
        double phase = 0.0;
        double gain = 0.0;
        while (running && generation == gen) {
            int hz = clampTone(toneHz);
            double amplitude = (clampVolume(volumePercent) / 100.0) * 0.86 * 32767.0;
            double target = toneOn ? 1.0 : 0.0;
            double phaseStep = 2.0 * Math.PI * hz / SAMPLE_RATE;
            for (int i = 0; i < CHUNK_FRAMES; i++) {
                if (gain < target) {
                    gain = Math.min(target, gain + 1.0 / fadeFrames);
                } else if (gain > target) {
                    gain = Math.max(target, gain - 1.0 / fadeFrames);
                }
                double sample = Math.sin(phase) * amplitude * gain;
                phase += phaseStep;
                if (phase > 2.0 * Math.PI) phase -= 2.0 * Math.PI;
                int value = (int) Math.round(sample);
                if (value > 32767) value = 32767;
                if (value < -32768) value = -32768;
                buffer[i * 2] = (byte) (value & 0xFF);
                buffer[i * 2 + 1] = (byte) ((value >> 8) & 0xFF);
            }
            int bytes = buffer.length;
            int offset = 0;
            while (offset < bytes) {
                if (!running || generation != gen) return;
                int n = t.write(buffer, offset, bytes - offset);
                if (n < 0) return;
                offset += n;
            }
        }
    }

    private static AudioTrack createTrack() {
        int minBuffer = AudioTrack.getMinBufferSize(SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuffer <= 0) minBuffer = 4096;
        int bufferSize = Math.max(minBuffer, 4096);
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
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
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

    private static int clampTone(int hz) {
        return Math.max(80, Math.min(3000, hz));
    }

    private static int clampVolume(int volumePercent) {
        return Math.max(0, Math.min(100, volumePercent));
    }
}
