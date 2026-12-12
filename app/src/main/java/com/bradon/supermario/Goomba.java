package com.bradon.supermario;

/**
 * The classic stompable walker enemy.
 *
 * <p>Walks in a straight line, turns around when it hits a wall, and can be defeated
 * by a stomp from above. A side collision costs the player a life.</p>
 */
final class Goomba {

    private static final float WIDTH = 14f;
    private static final float HEIGHT = 14f;
    private static final float SPEED = 0.75f;

    private float x;
    private float y;
    private float velocityY;
    private int direction = -1;

    private boolean alive = true;
    private boolean squashed;
    private boolean stomped;
    private float squashTimer;
    private float animTimer;

    Goomba(float x, float groundY) {
        this.x = x;
        this.y = groundY - HEIGHT;
    }

    void update(float deltaSeconds, Player player) {
        if (squashed) {
            squashTimer -= deltaSeconds;
            if (squashTimer <= 0f) {
                alive = false;
            }
            return;
        }

        animTimer += deltaSeconds;

        float nextX = x + direction * SPEED;
        if (Level.isSolidAt(nextX, y, nextX + WIDTH, y + HEIGHT)) {
            direction = -direction;
        } else {
            x = nextX;
        }

        if (!onGround()) {
            velocityY += Player.GRAVITY;
        } else {
            velocityY = 0f;
        }

        if (velocityY != 0f) {
            float nextY = y + velocityY;
            if (Level.isSolidAt(x, nextY, x + WIDTH, nextY + HEIGHT)) {
                velocityY = 0f;
            } else {
                y = nextY;
            }
        }

        // Fall out of the world: remove silently.
        if (y > Level.heightPx() + 64f) {
            alive = false;
            return;
        }

        if (alive && Player.overlaps(x, y, WIDTH, HEIGHT, player)) {
            // Stomp when the player is descending and its feet are at or above this enemy's
            // head. A strict rectangle test is not enough: landing on an enemy leaves the
            // player's feet exactly on the enemy's top edge, which is not a positive overlap.
            if (player.isFalling() && player.getBottom() <= y + STOMP_TOLERANCE) {
                squash();
                player.bounce();
                player.addScore(100);
                stomped = true;
            } else {
                player.hurt();
            }
        }
    }

    /**
     * How far the player's feet may be below an enemy's head and still count as a stomp.
     *
     * <p>This is deliberately forgiving. At 60 Hz a falling player moves up to 11 px per step,
     * so a landing that is visually a clean stomp routinely ends with the feet a good way into
     * the enemy. A tight window turns those into side hits, which reads as the game cheating
     * the player. Roughly two thirds of the enemy's height still counts as landing on it.</p>
     */
    private static final float STOMP_TOLERANCE = 12f;

    /** @return true exactly once after this enemy has been stomped, for one-shot reactions */
    boolean consumeStomped() {
        if (stomped) {
            stomped = false;
            return true;
        }
        return false;
    }

    private boolean onGround() {
        return Level.isSolidAt(x, y + HEIGHT, x + WIDTH, y + HEIGHT + 1f);
    }

    private void squash() {
        squashed = true;
        squashTimer = 0.35f;
    }

    float getX() {
        return x;
    }

    float getY() {
        return y;
    }

    static float width() {
        return WIDTH;
    }

    static float height() {
        return HEIGHT;
    }

    boolean isAlive() {
        return alive;
    }

    boolean isSquashed() {
        return squashed;
    }

    float getAnimTimer() {
        return animTimer;
    }

    /** Enemies are only dangerous while walking normally. */
    boolean isDangerous() {
        return alive && !squashed;
    }
}
