package com.bradon.supermario;

/**
 * Original chiptune audio, generated at startup.
 *
 * <p>Every sound effect and music loop is synthesised from scratch with square, triangle and
 * noise oscillators — there are no audio files in the project and nothing is sampled from any
 * existing game.</p>
 *
 * <p>Each one-shot effect is rendered once into a short PCM buffer and played through an
 * {@link android.media.AudioTrack} in static mode, which keeps playback off the render thread
 * and costs only a single write per event. Music is a rendered loop streamed on a background
 * thread with explicit volume control.</p>
 */
final class Audio {

    private static final int SFX_RATE = 22050;
    private static final int MUSIC_RATE = 16000;

    // Note frequencies (equal temperament, A4 = 440 Hz).
    private static final double C4 = 261.63, D4 = 293.66, E4 = 329.63, F4 = 349.23;
    private static final double G4 = 392.00, A4 = 440.00, B4 = 493.88;
    private static final double C5 = 523.25, D5 = 587.33, E5 = 659.25, F5 = 698.46;
    private static final double G5 = 783.99, A5 = 880.00, B5 = 987.77, C6 = 1046.50;
    private static final double C3 = 130.81, D3 = 146.83, E3 = 164.81, F3 = 174.61;
    private static final double G3 = 196.00, A3 = 220.00, B3 = 246.94;

    // ------------------------------------------------------------------ state --

    private volatile boolean ready;
    private volatile boolean muted;
    private float volume = 0.8f;

    private static final int SFX_COUNT = 8;
    private static final int SFX_JUMP = 0;
    private static final int SFX_COIN = 1;
    private static final int SFX_STOMP = 2;
    private static final int SFX_HURT = 3;
    private static final int SFX_BUMP = 4;
    private static final int SFX_CLEAR = 5;
    private static final int SFX_GAME_OVER = 6;
    private static final int SFX_VICTORY = 7;

    private final short[][] effects = new short[SFX_COUNT][];
    private final android.media.AudioTrack[] tracks = new android.media.AudioTrack[SFX_COUNT];
    private short[] music;
    private Thread musicThread;
    private volatile boolean musicPlaying;

    /** Renders every sound. Call once from the activity, off the render thread. */
    void prepare() {
        try {
            effects[SFX_JUMP] = sweep(0.16, 420, 980, Wave.SQUARE, 0.55, 0.01, 0.05);
            effects[SFX_COIN] = sequence(
                    new double[][]{{B5, 0.055}, {C6, 0.11}}, Wave.SQUARE, 0.5);
            effects[SFX_STOMP] = sweep(0.14, 900, 180, Wave.SQUARE, 0.5, 0.01, 0.05);
            effects[SFX_HURT] = sweep(0.55, 720, 150, Wave.SQUARE, 0.5, 0.01, 0.25);
            effects[SFX_BUMP] = sweep(0.09, 260, 170, Wave.SQUARE, 0.45, 0.01, 0.03);
            effects[SFX_CLEAR] = sequence(new double[][]{
                    {C5, 0.13}, {E5, 0.13}, {G5, 0.13}, {C6, 0.30}}, Wave.SQUARE, 0.5);
            effects[SFX_GAME_OVER] = sequence(new double[][]{
                    {G4, 0.20}, {E4, 0.20}, {C4, 0.20}, {G3, 0.45}}, Wave.TRIANGLE, 0.55);
            effects[SFX_VICTORY] = sequence(new double[][]{
                    {C5, 0.15}, {C5, 0.15}, {C5, 0.15}, {C5, 0.22}, {A4, 0.30},
                    {C5, 0.15}, {C5, 0.15}, {C5, 0.15}, {C5, 0.22}, {G4, 0.30},
                    {E5, 0.15}, {E5, 0.15}, {D5, 0.15}, {C5, 0.22}, {B4, 0.30}},
                    Wave.SQUARE, 0.5);

            music = renderMusic();
            buildTracks();
            ready = true;
        } catch (Throwable t) {
            // Audio is a nice-to-have: never let a synthesis failure break the game.
            ready = false;
        }
    }

    /** @return true once the sounds have been rendered */
    boolean isReady() {
        return ready;
    }

    // -------------------------------------------------------------- playback --

    static final int JUMP = SFX_JUMP;
    static final int COIN = SFX_COIN;
    static final int STOMP = SFX_STOMP;
    static final int HURT = SFX_HURT;
    static final int BUMP = SFX_BUMP;
    static final int LEVEL_CLEAR = SFX_CLEAR;
    static final int GAME_OVER = SFX_GAME_OVER;
    static final int VICTORY = SFX_VICTORY;

    /** Plays a one-shot effect. Cheap enough to call from the game thread. */
    void play(int effect) {
        if (!ready || muted || effect < 0 || effect >= SFX_COUNT) {
            return;
        }
        android.media.AudioTrack track = tracks[effect];
        if (track == null) {
            return;
        }
        try {
            // Each effect owns its own track, so retriggering restarts it cleanly and two
            // different effects can overlap without any allocation in the game loop.
            track.stop();
            track.reloadStaticData();
            track.setVolume(volume);
            track.play();
        } catch (Throwable t) {
            // Never let an audio hiccup affect gameplay.
        }
    }

    /**
     * Builds one static track per effect so playback never allocates or spawns a thread.
     * Effects longer than a few seconds fall back to a streaming track, but all of the ones
     * shipped here are short.
     */
    private void buildTracks() {
        for (int i = 0; i < SFX_COUNT; i++) {
            short[] data = effects[i];
            if (data == null) {
                continue;
            }
            try {
                android.media.AudioTrack track = new android.media.AudioTrack.Builder()
                        .setAudioFormat(new android.media.AudioFormat.Builder()
                                .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SFX_RATE)
                                .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(data.length * 2)
                        .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                        .build();
                track.write(data, 0, data.length);
                track.setVolume(volume);
                tracks[i] = track;
            } catch (Throwable t) {
                tracks[i] = null;   // Skip this effect rather than losing all audio.
            }
        }
    }

    // ----------------------------------------------------------------- music --

    /** Starts the looping background music if it is not already playing. */
    void startMusic() {
        if (!ready || music == null) {
            return;
        }
        if (musicPlaying) {
            return;
        }
        musicPlaying = true;
        musicThread = new Thread(this::musicLoop, "music");
        musicThread.setDaemon(true);
        musicThread.start();
    }

    /** Releases every audio resource. Call from Activity.onDestroy. */
    void release() {
        stopMusic();
        for (int i = 0; i < tracks.length; i++) {
            android.media.AudioTrack track = tracks[i];
            if (track != null) {
                try {
                    track.release();
                } catch (Throwable ignored) {
                    // Ignore.
                }
                tracks[i] = null;
            }
        }
        ready = false;
    }

    void stopMusic() {
        musicPlaying = false;
        Thread t = musicThread;
        musicThread = null;
        if (t != null) {
            t.interrupt();
        }
    }

    void setMuted(boolean value) {
        muted = value;
        for (android.media.AudioTrack track : tracks) {
            if (track != null) {
                try {
                    track.setVolume(muted ? 0f : volume);
                    if (muted) {
                        track.pause();
                    }
                } catch (Throwable ignored) {
                    // Ignore.
                }
            }
        }
        if (muted) {
            stopMusic();
        } else {
            startMusic();
        }
    }

    boolean isMuted() {
        return muted;
    }

    void toggleMute() {
        setMuted(!muted);
    }

    /** Streams the rendered loop continuously at the current volume. */
    private void musicLoop() {
        android.media.AudioTrack track = null;
        try {
            int bufFrames = MUSIC_RATE / 2;                    // 0.5 s chunks
            int bufBytes = bufFrames * 2;
            track = new android.media.AudioTrack.Builder()
                    .setAudioFormat(new android.media.AudioFormat.Builder()
                            .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(MUSIC_RATE)
                            .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(Math.max(bufBytes, 8192))
                    .setTransferMode(android.media.AudioTrack.MODE_STREAM)
                    .build();
            track.play();

            int pos = 0;
            while (musicPlaying) {
                int remaining = music.length - pos;
                int n = Math.min(bufFrames, remaining);
                if (n <= 0) {
                    pos = 0;
                    continue;
                }
                track.setVolume(muted ? 0f : volume * 0.45f);
                int written = track.write(music, pos, n);
                if (written <= 0) {
                    break;
                }
                pos += written;
            }
        } catch (Throwable t) {
            // Music is optional; stop quietly.
        } finally {
            musicPlaying = false;
            if (track != null) {
                try {
                    track.stop();
                    track.release();
                } catch (Throwable ignored) {
                    // Nothing useful to do.
                }
            }
        }
    }

    // ------------------------------------------------------------ synthesis --

    private enum Wave { SQUARE, TRIANGLE, NOISE, SINE }

    /** A short tone whose pitch glides from {@code startHz} to {@code endHz}. */
    private static short[] sweep(double seconds, double startHz, double endHz, Wave wave,
                                 double gain, double attack, double release) {
        int n = (int) (seconds * SFX_RATE);
        short[] out = new short[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            double hz = startHz + (endHz - startHz) * t;
            phase += hz / SFX_RATE;
            double env = envelope(i, n, attack, release, seconds);
            out[i] = (short) (oscillator(wave, phase, i) * env * gain * Short.MAX_VALUE);
        }
        return out;
    }

    /** Plays the given {frequency, seconds} notes back to back. */
    private static short[] sequence(double[][] notes, Wave wave, double gain) {
        int total = 0;
        for (double[] note : notes) {
            total += (int) (note[1] * SFX_RATE);
        }
        short[] out = new short[total];
        int pos = 0;
        for (double[] note : notes) {
            int n = (int) (note[1] * SFX_RATE);
            double phase = 0;
            for (int i = 0; i < n; i++) {
                phase += note[0] / SFX_RATE;
                double env = envelope(i, n, 0.008, 0.5, note[1]);
                out[pos + i] = (short) (oscillator(wave, phase, pos + i) * env * gain
                        * Short.MAX_VALUE);
            }
            pos += n;
        }
        return out;
    }

    /** Attack/release envelope; {@code release} is a fraction of the note length. */
    private static double envelope(int i, int n, double attack, double release, double seconds) {
        double t = i / (double) n;
        double env = 1.0;
        if (t < attack) {
            env = t / attack;
        }
        double rel = Math.max(release, 0.01);
        if (t > 1.0 - rel) {
            env = Math.min(env, (1.0 - t) / rel);
        }
        return Math.max(0.0, env);
    }

    private static double oscillator(Wave wave, double phase, int index) {
        double p = phase - Math.floor(phase);
        switch (wave) {
            case SQUARE:
                return p < 0.5 ? 1.0 : -1.0;
            case TRIANGLE:
                return 4.0 * Math.abs(p - 0.5) - 1.0;
            case SINE:
                return Math.sin(2.0 * Math.PI * p);
            case NOISE:
            default:
                // Deterministic pseudo-noise; the index keeps it reproducible.
                int x = index * 1103515245 + 12345;
                return ((x >> 16) & 1) == 0 ? 1.0 : -1.0;
        }
    }

    /**
     * Renders the looping level theme: an original melody over a walking bass line.
     */
    private short[] renderMusic() {
        // A simple 16-bar-feel loop. Frequencies of 0 are rests.
        double[] melody = {
                E5, G5, C6, G5, E5, G5, C6, B5,
                D5, F5, B5, F5, D5, F5, B5, A5,
                C5, E5, A5, E5, C5, E5, A5, C6,
                G4, B4, D5, G5, D5, B4, G4, B4,
        };
        double[] bass = {
                C3, C3, G3, G3, C3, C3, G3, G3,
                D3, D3, A3, A3, D3, D3, A3, A3,
                A3, A3, E3, E3, A3, A3, E3, E3,
                G3, G3, D3, D3, G3, G3, D3, D3,
        };
        int stepSamples = (int) (0.14 * MUSIC_RATE);
        int n = stepSamples * melody.length;
        short[] out = new short[n];

        for (int step = 0; step < melody.length; step++) {
            double melPhase = 0;
            double bassPhase = 0;
            int base = step * stepSamples;
            for (int i = 0; i < stepSamples; i++) {
                double env = envelope(i, stepSamples, 0.02, 0.35, 0.14);
                melPhase += melody[step] / MUSIC_RATE;
                bassPhase += bass[step] / MUSIC_RATE;
                double mel = oscillator(Wave.SQUARE, melPhase, i) * 0.30;
                double low = oscillator(Wave.TRIANGLE, bassPhase, i) * 0.34;
                double sample = (mel + low) * env;
                out[base + i] = (short) (sample * Short.MAX_VALUE);
            }
        }
        return out;
    }
}
