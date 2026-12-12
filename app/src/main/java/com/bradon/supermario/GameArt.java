package com.bradon.supermario;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/**
 * All hand-authored pixel art.
 *
 * <p>Sprites are written as flat {@code {x, y, w, h, colour}} run arrays in sprite local
 * coordinates, which keeps the art compact and readable while remaining plain Canvas drawing.
 * The whole game is original artwork drawn from rectangles; no external image assets are used.</p>
 */
final class GameArt {

    private GameArt() {
        // Utility holder.
    }

    /** Player sprite width in pixels. */
    static final int PLAYER_W = 12;
    /** Player sprite height in pixels. */
    static final int PLAYER_H = 16;

    // --------------------------------------------------------------- player --
    // The player is 12 x 16 with feet flush to the bottom of the sprite. The physics hitbox
    // (Player.WIDTH x Player.HEIGHT) is the same size, so the art lines up with collisions.

    /** Standing still. */
    private static final float[] PLAYER_IDLE = {
            3, 0, 6, 2, Palette.RED,
            2, 1, 8, 4, Palette.RED,
            1, 3, 10, 4, Palette.SKIN,
            2, 5, 8, 2, Palette.HAIR,
            7, 3, 2, 3, Palette.EYE,
            9, 0, 2, 4, Palette.RED,
            3, 7, 6, 5, Palette.RED,
            2, 7, 2, 5, Palette.RED,
            8, 7, 2, 5, Palette.RED,
            0, 9, 12, 1, Palette.SKIN,
            2, 12, 8, 3, Palette.BLUE,
            3, 8, 6, 5, Palette.BLUE,
            1, 9, 2, 3, Palette.SKIN,
            9, 9, 2, 3, Palette.SKIN,
            1, 15, 4, 1, Palette.SHOE,
            7, 15, 4, 1, Palette.SHOE,
            2, 12, 3, 3, Palette.BLUE_DARK,
            7, 12, 3, 3, Palette.BLUE_DARK,
    };

    /** Running: four frames, arms swapping sides on the back frames. */
    private static final float[] PLAYER_RUN_0 = {
            3, 0, 6, 2, Palette.RED,
            2, 1, 8, 4, Palette.RED,
            1, 3, 10, 4, Palette.SKIN,
            2, 5, 8, 2, Palette.HAIR,
            7, 3, 2, 3, Palette.EYE,
            9, 0, 2, 4, Palette.RED,
            3, 7, 6, 5, Palette.RED,
            0, 9, 12, 1, Palette.SKIN,
            3, 8, 6, 5, Palette.BLUE,
            0, 8, 4, 2, Palette.SKIN,
            8, 9, 4, 2, Palette.SKIN,
            1, 15, 4, 1, Palette.SHOE,
            7, 15, 4, 1, Palette.SHOE,
            2, 12, 3, 3, Palette.BLUE_DARK,
            7, 12, 3, 3, Palette.BLUE_DARK,
    };

    private static final float[] PLAYER_RUN_1 = {
            3, 0, 6, 2, Palette.RED,
            2, 1, 8, 4, Palette.RED,
            1, 4, 10, 4, Palette.SKIN,
            2, 6, 8, 2, Palette.HAIR,
            7, 4, 2, 3, Palette.EYE,
            9, 1, 2, 4, Palette.RED,
            3, 8, 6, 5, Palette.RED,
            1, 10, 11, 1, Palette.SKIN,
            3, 9, 6, 5, Palette.BLUE,
            0, 9, 4, 2, Palette.SKIN,
            8, 10, 4, 2, Palette.SKIN,
            0, 15, 5, 1, Palette.SHOE,
            8, 14, 3, 2, Palette.SHOE,
            2, 13, 3, 3, Palette.BLUE_DARK,
            7, 13, 3, 3, Palette.BLUE_DARK,
    };

    private static final float[] PLAYER_RUN_2 = {
            3, 0, 6, 2, Palette.RED,
            2, 1, 8, 4, Palette.RED,
            1, 4, 10, 4, Palette.SKIN,
            2, 6, 8, 2, Palette.HAIR,
            7, 4, 2, 3, Palette.EYE,
            9, 1, 2, 4, Palette.RED,
            3, 8, 6, 5, Palette.RED,
            1, 10, 11, 1, Palette.SKIN,
            3, 9, 6, 5, Palette.BLUE,
            0, 9, 4, 2, Palette.SKIN,
            8, 10, 4, 2, Palette.SKIN,
            2, 14, 3, 2, Palette.SHOE,
            8, 15, 4, 1, Palette.SHOE,
            2, 13, 3, 3, Palette.BLUE_DARK,
            7, 13, 3, 3, Palette.BLUE_DARK,
    };

    private static final float[] PLAYER_RUN_3 = {
            3, 0, 6, 2, Palette.RED,
            2, 1, 8, 4, Palette.RED,
            1, 4, 10, 4, Palette.SKIN,
            2, 6, 8, 2, Palette.HAIR,
            7, 4, 2, 3, Palette.EYE,
            9, 1, 2, 4, Palette.RED,
            3, 8, 6, 5, Palette.RED,
            1, 10, 11, 1, Palette.SKIN,
            3, 9, 6, 5, Palette.BLUE,
            0, 10, 4, 2, Palette.SKIN,
            8, 10, 4, 2, Palette.SKIN,
            2, 13, 3, 2, Palette.SHOE,
            8, 14, 3, 2, Palette.SHOE,
            2, 12, 3, 3, Palette.BLUE_DARK,
            7, 12, 3, 3, Palette.BLUE_DARK,
    };

    /** Airborne: arms up, legs tucked. */
    private static final float[] PLAYER_JUMP = {
            3, 0, 6, 2, Palette.RED,
            2, 1, 8, 4, Palette.RED,
            1, 3, 10, 4, Palette.SKIN,
            2, 5, 8, 2, Palette.HAIR,
            7, 3, 2, 3, Palette.EYE,
            9, 0, 2, 4, Palette.RED,
            0, 2, 2, 4, Palette.SKIN,
            3, 7, 6, 5, Palette.RED,
            10, 2, 2, 4, Palette.SKIN,
            3, 8, 6, 5, Palette.BLUE,
            2, 12, 3, 3, Palette.BLUE_DARK,
            7, 12, 3, 3, Palette.BLUE_DARK,
            0, 14, 5, 2, Palette.SHOE,
            7, 14, 5, 2, Palette.SHOE,
    };

    /** Skidding to a stop, facing away from the direction of travel. */
    private static final float[] PLAYER_SKID = {
            3, 0, 6, 2, Palette.RED,
            2, 1, 8, 4, Palette.RED,
            1, 3, 10, 4, Palette.SKIN,
            2, 5, 8, 2, Palette.HAIR,
            4, 3, 2, 3, Palette.EYE,
            1, 0, 2, 4, Palette.RED,
            3, 7, 6, 5, Palette.RED,
            1, 9, 11, 1, Palette.SKIN,
            3, 8, 6, 5, Palette.BLUE,
            0, 10, 5, 2, Palette.SKIN,
            3, 12, 3, 3, Palette.BLUE_DARK,
            7, 12, 3, 3, Palette.BLUE_DARK,
            0, 15, 5, 1, Palette.SHOE,
            7, 15, 4, 1, Palette.SHOE,
    };

    /** Draws the player. The sprite origin is offset so the feet match the hitbox. */
    static void drawPlayer(Canvas canvas, Paint paint, float hitboxX, float hitboxY,
                           boolean walkFrameA, boolean walkFrameB,
                           boolean facingRight, boolean airborne, boolean skidding) {
        float[] sprite;
        if (airborne) {
            sprite = PLAYER_JUMP;
        } else if (skidding) {
            sprite = PLAYER_SKID;
        } else if (walkFrameB) {
            sprite = walkFrameA ? PLAYER_RUN_1 : PLAYER_RUN_3;
        } else if (walkFrameA) {
            sprite = PLAYER_RUN_2;
        } else {
            sprite = PLAYER_IDLE;
        }
        // Sprite is 1 px narrower than the 12 px hitbox, so nudge it right by half a pixel.
        Sprites.draw(canvas, paint, sprite, hitboxX - 0.5f, hitboxY, PLAYER_W, !facingRight);
    }

    // --------------------------------------------------------------- enemies --

    private static final float[] GOOMBA_BODY = {
        3, 0, 8, 1, Palette.GOOMBA_DARK,
        1, 1, 12, 1, Palette.GOOMBA_DARK,
        0, 2, 14, 7, Palette.GOOMBA_BODY,
        1, 3, 3, 2, Palette.GOOMBA_LIGHT,
        11, 4, 2, 5, Palette.GOOMBA_DARK,
        2, 4, 3, 4, Palette.WHITE,
        9, 4, 3, 4, Palette.WHITE,
        3, 5, 2, 3, Palette.EYE,
        9, 5, 2, 3, Palette.EYE,
        2, 10, 10, 2, Palette.GOOMBA_DARK,
    };

    /** Feet alternate to suggest a walk cycle. */
    private static final float[] GOOMBA_FEET_A = {
        0, 12, 5, 2, Palette.GOOMBA_FOOT,
        9, 12, 5, 2, Palette.GOOMBA_FOOT,
    };
    private static final float[] GOOMBA_FEET_B = {
        1, 12, 4, 2, Palette.GOOMBA_FOOT,
        8, 11, 5, 2, Palette.GOOMBA_FOOT,
    };

    static void drawGoomba(Canvas canvas, Paint paint, float x, float y, boolean footPhase) {
        Sprites.draw(canvas, paint, GOOMBA_BODY, x, y, 14f, false);
        Sprites.draw(canvas, paint, footPhase ? GOOMBA_FEET_A : GOOMBA_FEET_B, x, y, 14f, false);
    }

    /** Flattened remains after a stomp. */
    static void drawGoombaSquashed(Canvas canvas, Paint paint, float x, float y) {
        paint.setColor(Palette.GOOMBA_DARK);
        canvas.drawRect(x, y + 10f, x + 14f, y + 14f, paint);
        paint.setColor(Palette.GOOMBA_BODY);
        canvas.drawRect(x + 2f, y + 11f, x + 12f, y + 13f, paint);
    }

    // ----------------------------------------------------------------- coins --

    private static final float[] COIN = {
        4, 0, 4, 1, Palette.COIN_LIGHT,
        2, 1, 8, 2, Palette.COIN,
        1, 2, 10, 8, Palette.COIN,
        2, 10, 8, 2, Palette.COIN,
        4, 12, 4, 1, Palette.COIN_DARK,
        0, 2, 1, 8, Palette.COIN_DARK,
        11, 2, 1, 8, Palette.COIN_DARK,
        4, 3, 4, 6, Palette.COIN_DARK,
    };

    static final float COIN_SIZE = 12f;

    /** Draws a spinning coin; {@code scaleX} (0..1) compresses it into a spinning edge. */
    static void drawCoin(Canvas canvas, Paint paint, float x, float y, float scaleX) {
        Sprites.drawSquashed(canvas, paint, COIN, x, y, COIN_SIZE, Math.max(0.12f, scaleX));
    }

    // ----------------------------------------------------------------- tiles --

    /** Draws one 16x16 tile with a lit top edge and directional shading. */
    static void drawTile(Canvas canvas, Paint paint, int tile, float x, float y) {
        float s = Level.TILE_SIZE;
        switch (tile) {
            case Level.T_GROUND:
                // Grass cap, then soil with a shadowed bottom and a few pebbles.
                paint.setColor(Palette.GROUND);
                canvas.drawRect(x, y, x + s, y + s, paint);
                paint.setColor(Palette.GRASS);
                canvas.drawRect(x, y, x + s, y + 5f, paint);
                paint.setColor(Palette.GRASS_DARK);
                canvas.drawRect(x, y + 4f, x + s, y + 5f, paint);
                paint.setColor(Palette.GROUND_DARK);
                canvas.drawRect(x, y + s - 2f, x + s, y + s, paint);
                paint.setColor(Palette.DIRT_SPECK);
                canvas.drawRect(x + 3f, y + 8f, x + 6f, y + 10f, paint);
                canvas.drawRect(x + 10f, y + 11f, x + 13f, y + 13f, paint);
                break;
            case Level.T_BRICK:
                paint.setColor(Palette.BRICK);
                canvas.drawRect(x, y, x + s, y + s, paint);
                paint.setColor(Palette.BRICK_LIGHT);
                canvas.drawRect(x, y, x + s, y + 1.5f, paint);
                paint.setColor(Palette.BRICK_MORTAR);
                canvas.drawRect(x, y + 7f, x + s, y + 8f, paint);
                canvas.drawRect(x + 7f, y + 1f, x + 8f, y + 7f, paint);
                canvas.drawRect(x + 3f, y + 8f, x + 4f, y + s, paint);
                canvas.drawRect(x + 12f, y + 8f, x + 13f, y + s, paint);
                paint.setColor(Palette.BRICK_MORTAR);
                canvas.drawRect(x, y + s - 1f, x + s, y + s, paint);
                break;
            case Level.T_QUESTION:
                drawQuestionBlock(canvas, paint, x, y);
                break;
            case Level.T_USED:
                paint.setColor(Palette.BLOCK_USED);
                canvas.drawRect(x, y, x + s, y + s, paint);
                paint.setColor(Palette.BLOCK_USED_DARK);
                canvas.drawRect(x, y + s - 2f, x + s, y + s, paint);
                canvas.drawRect(x, y, x + s, y + 1.5f, paint);
                canvas.drawRect(x, y, x + 1.5f, y + s, paint);
                canvas.drawRect(x + s - 1.5f, y, x + s, y + s, paint);
                paint.setColor(Palette.BRICK_USED);
                canvas.drawRect(x + 3f, y + 5f, x + 6f, y + 7f, paint);
                canvas.drawRect(x + 9f, y + 9f, x + 12f, y + 11f, paint);
                break;
            case Level.T_PIPE:
                paint.setColor(Palette.PIPE);
                canvas.drawRect(x, y, x + s, y + s, paint);
                paint.setColor(Palette.PIPE_LIGHT);
                canvas.drawRect(x + 2f, y, x + 6f, y + s, paint);
                paint.setColor(Palette.PIPE_DARK);
                canvas.drawRect(x + s - 4f, y, x + s, y + s, paint);
                break;
            case Level.T_FLAG:
                paint.setColor(Palette.FLAG_POLE);
                canvas.drawRect(x + 6f, y, x + 9f, y + s, paint);
                paint.setColor(Palette.FLAG_POLE_DARK);
                canvas.drawRect(x + 6f, y, x + 7f, y + s, paint);
                break;
            case Level.T_COIN:
                drawCoin(canvas, paint, x + 2f, y + 2f, 1f);
                break;
            default:
                break;
        }
    }

    /** The classic animated question block: a raised gold cube with a bold question mark. */
    private static void drawQuestionBlock(Canvas canvas, Paint paint, float x, float y) {
        float s = Level.TILE_SIZE;
        paint.setColor(Palette.QUESTION);
        canvas.drawRect(x, y, x + s, y + s, paint);
        paint.setColor(Palette.QUESTION_LIGHT);
        canvas.drawRect(x + 1.5f, y + 1.5f, x + s - 1.5f, y + 3f, paint);
        canvas.drawRect(x + 1.5f, y + 3f, x + 3f, y + 5f, paint);
        paint.setColor(Palette.QUESTION_DARK);
        canvas.drawRect(x, y + s - 2f, x + s, y + s, paint);
        canvas.drawRect(x + s - 2f, y, x + s, y + s, paint);
        canvas.drawRect(x, y, x + 2f, y + s, paint);
        // Question mark glyph.
        paint.setColor(Palette.BRICK_MORTAR);
        canvas.drawRect(x + 6f, y + 4f, x + 10f, y + 6f, paint);
        canvas.drawRect(x + 9f, y + 6f, x + 11f, y + 8f, paint);
        canvas.drawRect(x + 7f, y + 8f, x + 10f, y + 10f, paint);
        canvas.drawRect(x + 7f, y + 12f, x + 9f, y + 13f, paint);
    }

    /** Flag cloth on the pole, drawn separately so it can be tinted per level. */
    static void drawFlagCloth(Canvas canvas, Paint paint, float x, float y) {
        paint.setColor(Palette.FLAG_CLOTH);
        canvas.drawRect(x + 1f, y, x + 12f, y + 7f, paint);
        paint.setColor(Palette.FLAG_CLOTH_DARK);
        canvas.drawRect(x + 1f, y + 4f, x + 12f, y + 7f, paint);
    }

    /** A soft cloud for the parallax sky layer. */
    static void drawCloud(Canvas canvas, Paint paint, float x, float y, float scale) {
        paint.setColor(0xE6FFFFFF);
        canvas.drawRect(x, y + 4f * scale, x + 22f * scale, y + 10f * scale, paint);
        canvas.drawRect(x + 4f * scale, y, x + 18f * scale, y + 6f * scale, paint);
        canvas.drawRect(x + 8f * scale, y + 2f * scale, x + 20f * scale, y + 8f * scale, paint);
    }

    /** A rounded background hill for the parallax ground layer. */
    static void drawHill(Canvas canvas, Paint paint, float x, float baseY, float w, float h,
                         int colour) {
        paint.setColor(colour);
        // Three stacked slabs approximate a smooth rounded hill at pixel-art resolution.
        canvas.drawRect(x, baseY - h * 0.45f, x + w, baseY, paint);
        canvas.drawRect(x + w * 0.15f, baseY - h * 0.75f, x + w * 0.85f, baseY, paint);
        canvas.drawRect(x + w * 0.3f, baseY - h, x + w * 0.7f, baseY, paint);
    }

    /** A bush sitting on the ground line. */
    static void drawBush(Canvas canvas, Paint paint, float x, float y, int colour) {
        paint.setColor(colour);
        canvas.drawRect(x, y - 5f, x + 18f, y, paint);
        canvas.drawRect(x + 3f, y - 9f, x + 15f, y - 5f, paint);
        canvas.drawRect(x + 6f, y - 12f, x + 12f, y - 9f, paint);
    }

    /** Rounded button used by the on-screen controls and menus. */
    static void drawPanel(Canvas canvas, Paint paint, RectF rect, int fill, int border) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill);
        canvas.drawRoundRect(rect, 5f, 5f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(border);
        canvas.drawRoundRect(rect, 5f, 5f, paint);
        paint.setStyle(Paint.Style.FILL);
    }
}
