package com.bradon.supermario;

/**
 * A spinning collectible coin that floats above the ground and awards score when touched.
 */
final class Coin {

    static final float SIZE = 10f;

    private final float x;
    private final float y;
    private final float baseY;

    private boolean collected;
    private float phase;

    Coin(float x, float y) {
        this.x = x;
        this.y = y;
        this.baseY = y;
        this.phase = (x % 40f) / 20f;
    }

    void update(float deltaSeconds, Player player) {
        if (collected) {
            return;
        }
        phase += deltaSeconds * 4f;
        if (Player.overlaps(x, y, SIZE, SIZE, player)) {
            collected = true;
            player.collectCoin();
        }
    }

    float getX() {
        return x;
    }

    float getY() {
        return baseY + (float) Math.sin(phase) * 2f;
    }

    float getPhase() {
        return phase;
    }

    boolean isCollected() {
        return collected;
    }
}
