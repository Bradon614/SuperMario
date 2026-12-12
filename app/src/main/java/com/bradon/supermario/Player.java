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
    static final float JUMP_VELOCITY = -7.6f;
    /**
     * Gravity applied while the jump button is held and the player is still rising.
     *
     * <p>Variable jump height works by weakening gravity during the rise, so the gain is the
     * ratio {@code GRAVITY / HOLD_GRAVITY}. At 0.6 the held jump tops out at about 6.2 tiles
     * against 4.6 tiles for a tap, which keeps the two clearly distinguishable. A much lower
     * value silently doubles the jump height and invalidates the level geometry.</p>
     */
    private static final float HOLD_GRAVITY = 0.30f;
    private static final float MAX_FALL_SPEED = 11f;
    private static final float BOUNCE_VELOCITY = -6.4f;

    private static final float INVULNERABLE_TIME = 1.6f;

    /** Spawn point, in logical level pixels: three tiles in, standing on the ground row. */
    private static final float START_X = LevelSet.SPAWN_COL * Level.TILE_SIZE;
    private static final float START_Y = Level.GROUND_ROW * Level.TILE_SIZE - HEIGHT;

    private float x;
    private float y;
    private float velocityX;
    private float velocityY;

    private boolean onGround;
    private boolean facingRight = true;
    private boolean invulnerable;
    private float invulnerableTimer;

    /** Set while the player is rising, so a jump cannot be re-triggered on the way up. */
    private boolean jumpInProgress;
    /** Bumped on every death, so the view can react (snap the camera back, etc). */
    private int deathCount;
    /** Set when damage is taken, consumed by the view to play a one-shot reaction. */
    private boolean hurtPending;

    private int lives = 3;
    private int coins;
    private int score;

    private float runAnimTimer;
    private float animTimer;
    /** Movement input captured each update, used to derive the skid pose. */
    private boolean inputLeft;
    private boolean inputRight;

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
        jumpInProgress = false;
        deathCount = 0;
        teleport(START_X, START_Y);
    }

    /** Restores only the player's position and motion, keeping score, coins and lives. */
    void respawn() {
        onGround = false;
        facingRight = true;
        runAnimTimer = 0f;
        animTimer = 0f;
        invulnerable = true;
        invulnerableTimer = INVULNERABLE_TIME;
        jumpInProgress = false;
        teleport(START_X, START_Y);
    }

    void update(float deltaSeconds, boolean left, boolean right, boolean jumpHeld) {
        inputLeft = left;
        inputRight = right;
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

        // ---------------------------------------------------------- moving ---
        // Horizontal: move, and when blocked snap flush against the tile edge. Snapping
        // (rather than only zeroing the velocity) is what prevents the player from
        // becoming wedged inside a wall when a large step would overshoot it.
        float nextX = x + velocityX;
        boolean blockedHorizontally = false;
        if (Level.isSolidAt(nextX, y, nextX + WIDTH, y + HEIGHT)) {
            if (velocityX > 0f) {
                x = snapLeft(nextX, velocityX, WIDTH) - WIDTH;
            } else if (velocityX < 0f) {
                x = snapRight(nextX, velocityX);
            }
            velocityX = 0f;
            blockedHorizontally = true;
        } else {
            x = nextX;
        }

        // Vertical: move, snap onto the floor or up against a ceiling, and record contact.
        onGround = false;
        float nextY = y + velocityY;
        if (Level.isSolidAt(x, nextY, x + WIDTH, nextY + HEIGHT)) {
            if (velocityY > 0f) {
                // snapTop returns the corrected top edge; do not subtract HEIGHT again.
                y = snapTop(nextY, velocityY, HEIGHT);
                onGround = true;
                jumpInProgress = false;
            } else if (velocityY < 0f) {
                y = snapBottom(nextY, velocityY);
            }
            velocityY = 0f;
        } else if (velocityY > 0f && Level.isSolidAt(x, y + HEIGHT, x + WIDTH,
                y + HEIGHT + GROUND_TOLERANCE)) {
            // Already standing on the floor and only sinking a fraction of a pixel: hold the
            // position instead of dropping and re-snapping, which would jitter every frame.
            onGround = true;
            jumpInProgress = false;
            velocityY = 0f;
        } else {
            y = nextY;
        }

        // Run animation advances with distance travelled.
        runAnimTimer += Math.abs(velocityX) * 2.2f;

        // Corner assist: while rising and pushing into a wall, nudge the player onto a ledge it
        // has only just clipped. Without this the player wedges on the side of every 1 tile
        // step, because a blocked horizontal move zeroes the velocity and the jump then goes
        // straight up. The nudge is capped at a couple of pixels and only applied where the
        // destination is genuinely clear.
        if (blockedHorizontally && velocityY < 0f) {
            int dir = facingRight ? 1 : -1;
            for (int nudge = 1; nudge <= MAX_CORNER_ASSIST; nudge++) {
                float candidateX = x + dir * nudge;
                if (Level.isSolidAt(candidateX, y, candidateX + WIDTH, y + HEIGHT)) {
                    break;                       // Cannot get any further across: give up.
                }
                float liftedY = y - nudge;
                if (!Level.isSolidAt(candidateX, liftedY, candidateX + WIDTH, liftedY + HEIGHT)) {
                    x = candidateX;
                    y = liftedY;
                    break;
                }
            }
        }

        // Pit death.
        if (y > Level.heightPx() + 40f) {
            hurt();
        }
    }

    /**
     * Starts a jump when the player is standing on solid ground.
     *
     * <p>Must only be called on the press edge of the jump control: the caller is responsible
     * for not re-calling it while the button is held, and for clearing
     * {@link #jumpInProgress} via {@link #releaseJump()} when the button is let go.</p>
     *
     * @return true when the jump actually started
     */
    boolean tryJump() {
        if (onGround && !jumpInProgress) {
            velocityY = JUMP_VELOCITY;
            onGround = false;
            jumpInProgress = true;
            return true;
        }
        return false;
    }

    /** Re-arms the jump control; called when the jump button is released. */
    void releaseJump() {
        jumpInProgress = false;
    }

    /** Small upward impulse used after stomping an enemy. */
    void bounce() {
        velocityY = BOUNCE_VELOCITY;
        onGround = false;
    }

    // ------------------------------------------------------- snap helpers ----

    private static final float FLOOR_EPSILON = 0.01f;
    /** How far a grounded player may sink before the floor pushes it back out. */
    private static final float GROUND_TOLERANCE = 0.6f;
    /** Maximum sideways nudge used to help the player onto a ledge it just clipped. */
    private static final int MAX_CORNER_ASSIST = 2;

    /** @return the corrected left edge when moving right into a wall */
    private static float snapLeft(float nextLeft, float dx, float w) {
        int col = (int) Math.floor(nextLeft / Level.TILE_SIZE);
        return col * Level.TILE_SIZE - w;
    }

    /** @return the corrected left edge when moving left into a wall */
    private static float snapRight(float nextLeft, float dx) {
        int col = (int) Math.floor(nextLeft / Level.TILE_SIZE);
        return (col + 1) * Level.TILE_SIZE;
    }

    /**
     * @return the corrected top edge when landing.
     *
     * <p>The blocking row is found from the tile the player's feet end up in. Probing from the
     * <em>leading</em> edge is what makes this correct: once a player is resting flush on a
     * floor its feet sit exactly on that tile's boundary, so a leading-edge lookup would round
     * down into the empty tile above and snap the player up through the floor.</p>
     */
    private static float snapTop(float nextTop, float dy, float h) {
        int row = (int) Math.floor((nextTop + h) / Level.TILE_SIZE);
        return row * Level.TILE_SIZE - h;
    }

    /** @return the corrected top edge when hitting a ceiling */
    private static float snapBottom(float nextTop, float dy) {
        int row = (int) Math.floor(nextTop / Level.TILE_SIZE);
        return (row + 1) * Level.TILE_SIZE;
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

    /** @return true exactly once after damage was taken, for one-shot reactions such as sound */
    boolean consumeHurt() {
        if (hurtPending) {
            hurtPending = false;
            return true;
        }
        return false;
    }

    /**
     * Costs one life and grants the temporary invulnerability window.
     *
     * <p>Does not move the player. The caller decides whether to respawn at the start
     * (a hit) or simply reset the stage timer (running out of time).</p>
     */
    void loseLife() {
        lives--;
        invulnerable = true;
        invulnerableTimer = INVULNERABLE_TIME;
        jumpInProgress = false;
        hurtPending = true;
        deathCount++;
    }

    /** @return how many times the player has died, so the view can react to each death */
    int getDeathCount() {
        return deathCount;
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

    float getVelocityX() {
        return velocityX;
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

    /** @return true while the player is braking against held input in the opposite direction */
    boolean isSkidding() {
        return onGround && velocityX > 0.6f && inputLeft
                || onGround && velocityX < -0.6f && inputRight;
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

    /**
     * @return the current run-cycle step, 0..3, advancing with distance travelled so the
     *         animation speeds up and slows down with the player
     */
    int getRunStep() {
        return ((int) runAnimTimer / 8) % 4;
    }
}
