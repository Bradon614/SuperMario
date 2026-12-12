package com.bradon.supermario;

import android.graphics.Canvas;
import android.graphics.Paint;

/**
 * A fixed-size pool of {@link Particle}s.
 *
 * <p>The pool is allocated once and every effect reuses slots, so firing a burst during play
 * creates no garbage and cannot cause a frame hitch on a mid-range device. When the pool is
 * exhausted the oldest slot is recycled, which is far better than dropping the effect or
 * growing the pool at an unpredictable moment.</p>
 */
final class ParticlePool {

    private static final int CAPACITY = 96;

    private final Particle[] particles = new Particle[CAPACITY];
    private int next;

    ParticlePool() {
        for (int i = 0; i < CAPACITY; i++) {
            particles[i] = new Particle();
        }
    }

    private Particle take() {
        Particle p = particles[next];
        next = (next + 1) % CAPACITY;
        return p;   // Reusing a live slot is preferable to allocating.
    }

    /** @return how many particles are currently alive, for tests and diagnostics */
    int liveCount() {
        int n = 0;
        for (Particle p : particles) {
            if (p.isAlive()) {
                n++;
            }
        }
        return n;
    }

    void clear() {
        for (Particle p : particles) {
            p.kill();
        }
        next = 0;
    }

    // ------------------------------------------------------------- recipes --

    /** A coin spinning away: a few bright sparks rising and falling. */
    void coinBurst(float x, float y) {
        for (int i = 0; i < 6; i++) {
            float angle = (float) (Math.PI * (0.25 + 0.5 * (i / 5.0)));
            float speed = 1.1f + (i % 3) * 0.35f;
            take().spawn(x, y,
                    (float) Math.cos(angle) * speed * (i % 2 == 0 ? 1f : -1f),
                    (float) -Math.sin(angle) * speed,
                    0.18f, 0.42f, 2f, Palette.COIN, Particle.KIND_SPARK);
        }
    }

    /** Enemy stomped: a puff of dust and a couple of debris chips. */
    void stompBurst(float x, float y) {
        for (int i = 0; i < 5; i++) {
            float dir = (i - 2) * 0.55f;
            take().spawn(x, y, dir, -0.5f - (i % 2) * 0.4f, 0.10f, 0.36f, 2.5f,
                    Palette.GOOMBA_BODY, Particle.KIND_DEBRIS);
        }
        for (int i = 0; i < 3; i++) {
            take().spawn(x + (i - 1) * 3f, y, (i - 1) * 0.5f, -0.25f, 0.04f, 0.30f, 3f,
                    Palette.WHITE, Particle.KIND_DUST);
        }
    }

    /** Question block struck: gold chips fly off the block face. */
    void blockBurst(float x, float y) {
        for (int i = 0; i < 6; i++) {
            float dir = (i - 2.5f) * 0.6f;
            take().spawn(x, y, dir, -0.9f - (i % 3) * 0.35f, 0.22f, 0.45f, 2f,
                    i % 2 == 0 ? Palette.QUESTION : Palette.QUESTION_LIGHT,
                    Particle.KIND_DEBRIS);
        }
    }

    /** The player took a hit: a red flash of sparks. */
    void hurtBurst(float x, float y) {
        for (int i = 0; i < 8; i++) {
            float angle = (float) (2 * Math.PI * i / 8.0);
            take().spawn(x, y,
                    (float) Math.cos(angle) * 1.2f, (float) Math.sin(angle) * 1.2f,
                    0.10f, 0.40f, 2f, Palette.RED, Particle.KIND_SPARK);
        }
    }

    /** Landing puff: a little dust at the player's feet. */
    void landDust(float x, float y) {
        for (int i = 0; i < 3; i++) {
            take().spawn(x + (i - 1) * 4f, y, (i - 1) * 0.45f, -0.15f, 0.05f, 0.24f, 3f,
                    Palette.WHITE, Particle.KIND_DUST);
        }
    }

    /** Reaching the flag: a wide celebratory spray. */
    void victoryBurst(float x, float y) {
        for (int i = 0; i < 16; i++) {
            float angle = (float) (-Math.PI * (0.15 + 0.7 * (i / 15.0)));
            float speed = 1.4f + (i % 4) * 0.5f;
            int colour = (i % 3 == 0) ? Palette.COIN
                    : (i % 3 == 1) ? Palette.WHITE : Palette.FLAG_CLOTH;
            take().spawn(x, y,
                    (float) Math.cos(angle) * speed * (i % 2 == 0 ? 1f : -1f),
                    (float) Math.sin(angle) * speed,
                    0.16f, 0.9f, 2.5f, colour, Particle.KIND_SPARK);
        }
    }

    // --------------------------------------------------------------- frame --

    void update(float deltaSeconds) {
        for (Particle p : particles) {
            if (p.isAlive()) {
                p.update(deltaSeconds);
            }
        }
    }

    void draw(Canvas canvas, Paint paint, float cameraX) {
        for (Particle p : particles) {
            if (p.isAlive()) {
                p.draw(canvas, paint, cameraX);
            }
        }
    }
}
