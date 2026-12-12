package com.bradon.supermario;

/**
 * Scrolling camera.
 *
 * <p>Follows the player horizontally and clamps to the level bounds, keeping the vertical
 * framing fixed so the ground line never moves.</p>
 *
 * <p>The camera tracks the player in both directions. It deliberately does <em>not</em> latch
 * to the furthest point reached: after a death the player respawns at the start of the stage,
 * and a one-way camera would leave them off-screen.</p>
 */
final class Camera {

    private float x;
    private final float viewportWidth;

    Camera(float viewportWidth) {
        this.viewportWidth = viewportWidth;
        this.x = 0f;
    }

    /** Centres the viewport on the given target, clamped to the level bounds. */
    void follow(float targetCenterX) {
        setCenter(targetCenterX);
    }

    /** Centres the viewport on the given target without clamping beyond the level. */
    void setCenter(float targetCenterX) {
        float desired = targetCenterX - viewportWidth / 2f;
        float maxX = Level.widthPx() - viewportWidth;
        if (maxX < 0f) {
            maxX = 0f;
        }
        if (desired < 0f) {
            desired = 0f;
        }
        if (desired > maxX) {
            desired = maxX;
        }
        x = desired;
    }

    void reset() {
        x = 0f;
    }

    /** @return the camera's left edge in logical level coordinates. */
    float getX() {
        return x;
    }
}
