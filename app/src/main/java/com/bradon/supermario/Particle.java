package com.bradon.supermario;

import android.graphics.Canvas;
import android.graphics.Paint;

/**
 * A small short-lived particle, used to give actions a visible kick.
 *
 * <p>Particles are plain rectangles so they stay on the pixel-art grid, and they are pooled by
 * the caller so bursts allocate nothing during play.</p>
 */
final class Particle {

    /** Effect shape, chosen by what spawned the particle. */
    static final int KIND_SPARK = 0;
    static final int KIND_DEBRIS = 1;
    static final int KIND_DUST = 2;

    private float x;
    private float y;
    private float velocityX;
    private float velocityY;
    private float gravity;
    private float life;
    private float maxLife;
    private float size;
    private int color;
    private int kind;
    private boolean alive;

    void spawn(float x, float y, float velocityX, float velocityY, float gravity,
               float lifeSeconds, float size, int color, int kind) {
        this.x = x;
        this.y = y;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.gravity = gravity;
        this.life = lifeSeconds;
        this.maxLife = lifeSeconds;
        this.size = size;
        this.color = color;
        this.kind = kind;
        this.alive = true;
    }

    void update(float deltaSeconds) {
        if (!alive) {
            return;
        }
        velocityY += gravity;
        x += velocityX;
        y += velocityY;
        life -= deltaSeconds;
        if (life <= 0f) {
            alive = false;
        }
    }

    void draw(Canvas canvas, Paint paint, float cameraX) {
        float fade = Math.max(0f, life / maxLife);
        int alpha = (int) (255 * fade);
        if (alpha <= 8) {
            return;
        }
        paint.setColor(color);
        paint.setAlpha(alpha);

        float drawX = x - cameraX;
        switch (kind) {
            case KIND_DUST:
                // Dust drifts outward and flattens as it fades.
                float w = size * (2f - fade);
                canvas.drawRect(drawX, y, drawX + w, y + size * 0.6f, paint);
                break;
            case KIND_DEBRIS:
                // Debris spins by shrinking its width over time.
                float d = size * fade;
                canvas.drawRect(drawX, y, drawX + d, y + d, paint);
                break;
            case KIND_SPARK:
            default:
                canvas.drawRect(drawX, y, drawX + size, y + size, paint);
                break;
        }
        paint.setAlpha(255);
    }

    boolean isAlive() {
        return alive;
    }

    void kill() {
        alive = false;
    }
}
