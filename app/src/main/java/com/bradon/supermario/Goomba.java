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
            if (player.isFalling() && player.getBottom() - y < 10f) {
                squash();
                player.bounce();
                player.addScore(100);
                stomped = true;
            } else {
                player.hurt();
            }
        }
    }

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
