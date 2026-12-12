package com.bradon.supermario;

/**
 * The player character.
 *
 * <p>Handles platformer physics (run, jump, variable jump height, gravity), axis separated
 * tile collision against {@link Level}, coin and score accounting and the temporary
 * invulnerability window after taking a hit.</p>
 */
final class Player {

    static final float WIDTH = 12f;
    static final float HEIGHT = 15f;

    /** Horizontal acceleration while a direction is held, in logical pixels per step. */
    private static final float MOVE_ACCEL = 0.42f;
    /** Horizontal deceleration when no direction is held. */
    private static final float FRICTION = 0.32f;
    private static final float MAX_RUN_SPEED = 2.6f;

    static final float GRAVITY = 0.5f;
    static final float JUMP_VELOCITY = -8.6f;
    /** Gravity applied while the jump button is held and the player is still rising. */
    private static final float HOLD_GRAVITY = 0.26f;
    private static final float MAX_FALL_SPEED = 11f;
    private static final float BOUNCE_VELOCITY = -6.4f;

    private static final float INVULNERABLE_TIME = 1.6f;

    /** Spawn point, in logical level pixels: three tiles in, standing on the ground row. */
    private static final float START_X = 3f * Level.TILE_SIZE;
    private static final float START_Y = Level.GROUND_ROW * Level.TILE_SIZE - HEIGHT;

    private float x;
    private float y;
    private float velocityX;
    private float velocityY;

    private boolean onGround;
    private boolean facingRight = true;
    private boolean invulnerable;
    private float invulnerableTimer;

    private int lives = 3;
    private int coins;
    private int score;

    private float runAnimTimer;
    private float animTimer;

    Player(float x, float y) {
        this.x = x;
        this.y = y;
    }

    /** @return the spawn X used on restart and after dying. */
    static float startX() {
        return START_X;
    }

    /** @return the spawn Y used on restart and after dying. */
    static float startY() {
        return START_Y;
    }

    void reset() {
        lives = 3;
        coins = 0;
        score = 0;
        onGround = false;
        facingRight = true;
        runAnimTimer = 0f;
        animTimer = 0f;
        invulnerable = true;
        invulnerableTimer = INVULNERABLE_TIME;
        teleport(START_X, START_Y);
    }

    void update(float deltaSeconds, boolean left, boolean right, boolean jumpHeld) {
        animTimer += deltaSeconds;
        if (invulnerableTimer > 0f) {
            invulnerableTimer -= deltaSeconds;
            if (invulnerableTimer <= 0f) {
                invulnerable = false;
            }
        }

        // ------------------------------------------------------------ input --
        if (left && !right) {
            velocityX -= MOVE_ACCEL;
            facingRight = false;
        } else if (right && !left) {
            velocityX += MOVE_ACCEL;
            facingRight = true;
        } else if (velocityX > 0f) {
            velocityX = Math.max(0f, velocityX - FRICTION);
        } else if (velocityX < 0f) {
            velocityX = Math.min(0f, velocityX + FRICTION);
        }

        if (velocityX > MAX_RUN_SPEED) {
            velocityX = MAX_RUN_SPEED;
        } else if (velocityX < -MAX_RUN_SPEED) {
            velocityX = -MAX_RUN_SPEED;
        }

        // ---------------------------------------------------------- gravity --
        boolean rising = velocityY < 0f;
        velocityY += (rising && jumpHeld) ? HOLD_GRAVITY : GRAVITY;
        if (velocityY > MAX_FALL_SPEED) {
            velocityY = MAX_FALL_SPEED;
        }

        // ----------------------------------------------------------- moving --
        float nextX = x + velocityX;
        if (Level.isSolidAt(nextX, y, nextX + WIDTH, y + HEIGHT)) {
            velocityX = 0f;
        } else {
            x = nextX;
        }

        onGround = false;
        float nextY = y + velocityY;
        if (Level.isSolidAt(x, nextY, x + WIDTH, nextY + HEIGHT)) {
            if (velocityY > 0f) {
                onGround = true;
            }
            velocityY = 0f;
        } else {
            y = nextY;
        }

        // Run animation advances with distance travelled.
        runAnimTimer += Math.abs(velocityX) * 2.2f;

        // Pit death.
        if (y > Level.HEIGHT_PX + 40f) {
            hurt();
        }
    }

    /** Starts a jump when the player is standing on solid ground. */
    boolean tryJump() {
        if (onGround) {
            velocityY = JUMP_VELOCITY;
            onGround = false;
            return true;
        }
        return false;
    }

    /** Small upward impulse used after stomping an enemy. */
    void bounce() {
        velocityY = BOUNCE_VELOCITY;
        onGround = false;
    }

    void collectCoin() {
        coins++;
        score += 200;
        if (coins % 20 == 0) {
            lives++;
        }
    }

    void addScore(int amount) {
        score += amount;
    }

    /** Applies damage unless the player is still invulnerable. */
    void hurt() {
        if (invulnerable) {
            return;
        }
        loseLife();
        teleport(START_X, START_Y);
    }

    /** Costs one life and grants the temporary invulnerability window. */
    void loseLife() {
        lives--;
        invulnerable = true;
        invulnerableTimer = INVULNERABLE_TIME;
    }

    /** Repositions the player, used on respawn or level restart. */
    void teleport(float newX, float newY) {
        x = newX;
        y = newY;
        velocityX = 0f;
        velocityY = 0f;
    }

    static boolean overlaps(float ox, float oy, float ow, float oh, Player player) {
        return ox < player.x + WIDTH
                && ox + ow > player.x
                && oy < player.y + HEIGHT
                && oy + oh > player.y;
    }

    float getX() {
        return x;
    }

    float getY() {
        return y;
    }

    float getBottom() {
        return y + HEIGHT;
    }

    float getCenterX() {
        return x + WIDTH / 2f;
    }

    float getVelocityY() {
        return velocityY;
    }

    boolean isOnGround() {
        return onGround;
    }

    boolean isFacingRight() {
        return facingRight;
    }

    boolean isFalling() {
        return velocityY > 0f;
    }

    boolean isInvulnerable() {
        return invulnerable;
    }

    boolean isMoving() {
        return Math.abs(velocityX) > 0.25f;
    }

    int getLives() {
        return lives;
    }

    int getCoins() {
        return coins;
    }

    int getScore() {
        return score;
    }

    float getAnimTimer() {
        return animTimer;
    }

    float getRunAnimTimer() {
        return runAnimTimer;
    }
}
