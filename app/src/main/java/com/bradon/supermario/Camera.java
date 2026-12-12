package com.bradon.supermario;

/**
 * Scrolling camera.
 *
 * <p>Follows the player horizontally, clamped to the level bounds, and keeps the
 * ground line at a fixed height so the vertical framing stays stable.</p>
 */
final class Camera {

    private float x;
    private final float viewportWidth;

    Camera(float viewportWidth) {
        this.viewportWidth = viewportWidth;
        this.x = 0f;
    }

    void follow(float targetCenterX) {
        float desired = targetCenterX - viewportWidth / 2f;
        // Never scroll back past the already revealed part of the level.
        if (desired > x) {
            x = desired;
        }
        float maxX = Level.WIDTH_PX - viewportWidth;
        if (maxX < 0f) {
            maxX = 0f;
        }
        if (x > maxX) {
            x = maxX;
        }
        if (x < 0f) {
            x = 0f;
        }
    }

    void reset() {
        x = 0f;
    }

    /** @return the camera's left edge in logical level coordinates. */
    float getX() {
        return x;
    }
}
