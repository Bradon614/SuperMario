package com.bradon.supermario;

import android.graphics.Canvas;
import android.graphics.Paint;

/**
 * Minimal pixel-art drawing helpers.
 *
 * <p>A sprite is a flat array of rectangles in the form {@code {x, y, w, h, colour}} in sprite
 * local coordinates. {@link #draw} only changes the paint colour when it actually changes, so a
 * detailed sprite costs just a handful of {@link Canvas} calls.</p>
 */
final class Sprites {

    private Sprites() {
        // Utility holder.
    }

    /**
     * Draws a sprite at the given offset, optionally mirrored horizontally.
     *
     * @param sprite flat {@code {x, y, w, h, colour}} runs in sprite local coordinates
     * @param width  sprite width, used to mirror around the sprite's own centre
     */
    static void draw(Canvas canvas, Paint paint, float[] sprite, float originX, float originY,
                     float width, boolean flipX) {
        int current = 0;
        boolean colourSet = false;
        for (int i = 0; i + 4 < sprite.length; i += 5) {
            int colour = (int) sprite[i + 4];
            if (!colourSet || colour != current) {
                paint.setColor(colour);
                current = colour;
                colourSet = true;
            }
            float x = sprite[i];
            float w = sprite[i + 2];
            if (flipX) {
                x = width - x - w;
            }
            canvas.drawRect(originX + x, originY + sprite[i + 1],
                    originX + x + w, originY + sprite[i + 1] + sprite[i + 3], paint);
        }
    }

    /** Draws a sprite scaled horizontally, used for the spinning coin. */
    static void drawSquashed(Canvas canvas, Paint paint, float[] sprite, float originX, float originY,
                             float width, float scaleX) {
        int current = 0;
        boolean colourSet = false;
        for (int i = 0; i + 4 < sprite.length; i += 5) {
            int colour = (int) sprite[i + 4];
            if (!colourSet || colour != current) {
                paint.setColor(colour);
                current = colour;
                colourSet = true;
            }
            float cx = width / 2f;
            float x = sprite[i];
            float w = sprite[i + 2];
            float left = cx + (x - cx) * scaleX;
            float right = cx + (x + w - cx) * scaleX;
            canvas.drawRect(originX + left, originY + sprite[i + 1],
                    originX + right, originY + sprite[i + 1] + sprite[i + 3], paint);
        }
    }
}
