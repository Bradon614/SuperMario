package com.bradon.supermario;

/**
 * A short lived floating score label shown after a successful hit or pickup.
 */
final class FloatingText {

    private static final float LIFETIME = 0.8f;

    private final String text;
    private final float x;
    private final float y;
    private float life = LIFETIME;

    FloatingText(String text, float x, float y) {
        this.text = text;
        this.x = x;
        this.y = y;
    }

    void update(float deltaSeconds) {
        life -= deltaSeconds;
    }

    boolean isAlive() {
        return life > 0f;
    }

    float getX() {
        return x;
    }

    /** The label rises as it fades out. */
    float getY() {
        return y - (LIFETIME - life) * 24f;
    }

    float getAlpha() {
        return Math.max(0f, Math.min(1f, life / LIFETIME));
    }

    String getText() {
        return text;
    }
}
