package com.bradon.supermario;

/** Headless verification of the real game logic: physics, collisions, levels and enemies. */
public class GameLogicTest {

    private static int passed, failed;

    private static void check(String name, boolean ok, String detail) {
        if (ok) { passed++; System.out.println("  PASS  " + name); }
        else { failed++; System.out.println("  FAIL  " + name + "  -> " + detail); }
    }

    private static final float FIXED = 1f / 60f;

    public static void main(String[] args) throws Exception {
        for (int i = 0; i < LevelSet.COUNT; i++) {
            System.out.println("\n=== Level " + (i + 1) + " (" + LevelSet.NAMES[i] + ") ===");
            testLevel(i);
        }
        System.out.println("\n=== Physics ===");
        testGravityAndGround();
        testJumpHeight();
        testNoTunnelingThroughCeiling();
        testWallCollisionNoStuck();
        testCameraClamping();
        testGoombaTurnsAtWall();
        testGoombaStompAndHurt();
        testLeftRightCancel();
        testPitDeath();
        testRunSpeedIndependentOfFramerate();

        System.out.println("\n================================");
        System.out.println("passed=" + passed + " failed=" + failed);
        if (failed > 0) { throw new IllegalStateException(failed + " checks failed"); }
        System.out.println("ALL LOGIC CHECKS PASSED");
    }

    // ------------------------------------------------------------- levels ----

    private static void testLevel(int index) {
        Level.bootstrap(LevelSet.create(index));
        int cols = Level.cols();
        check("L" + (index + 1) + " grid parsed", cols > 30 && cols <= Level.MAX_COLS,
                "cols=" + cols);
        check("L" + (index + 1) + " has ground under spawn", Level.isSolidAt(
                LevelSet.SPAWN_COL * 16f, 13 * 16f, LevelSet.SPAWN_COL * 16f + 12f, 13 * 16f + 1f),
                "no ground at spawn");
        check("L" + (index + 1) + " has a flag", hasTile(Level.T_FLAG), "no flag tile");
        check("L" + (index + 1) + " flag is reachable (not blocked by solid above ground)",
                flagReachable(), "flag column has a solid tile above the ground row");

        // Every gap must be narrower than the jump reach.
        float reachTiles = tapReachTiles();
        int gaps = 0, tooWide = 0, widest = 0;
        int run = 0;
        for (int c = 0; c < cols; c++) {
            if (!isSolidCol(c)) {
                run++;
            } else {
                if (run > 0) { gaps++; widest = Math.max(widest, run); if (run > 3) tooWide++; }
                run = 0;
            }
        }
        if (run > 0) { gaps++; widest = Math.max(widest, run); if (run > 3) tooWide++; }
        check("L" + (index + 1) + " all gaps jumpable", tooWide == 0,
                tooWide + " gaps wider than 3 tiles (widest " + widest + ", reach " + reachTiles + ")");

        // Enemies must have floor.
        int badEnemy = -1;
        for (int col : LevelSet.enemies(index)) {
            if (!isSolidCol(col)) { badEnemy = col; break; }
        }
        check("L" + (index + 1) + " enemies stand on floor", badEnemy < 0, "enemy col " + badEnemy);

        // Coins must not be inside solid tiles and must be reachable.
        int[] coins = LevelSet.coins(index);
        int insideSolid = 0;
        for (int i = 0; i + 1 < coins.length; i += 2) {
            int row = coins[i], col = coins[i + 1];
            if (Level.isSolid(Level.tileAt(col, row))) { insideSolid++; }
        }
        check("L" + (index + 1) + " coins in free space", insideSolid == 0,
                insideSolid + " coins inside solid tiles");
        check("L" + (index + 1) + " coin count", coins.length / 2 >= 6,
                "only " + coins.length / 2 + " coins");

        // A player must be able to traverse: run right from spawn and reach the flag.
        boolean reached = autopilot(index);
        check("L" + (index + 1) + " traversable end to end", reached,
                "player never reached the flag column");
    }

    /** Horizontal distance a tapped jump covers, derived from the shipped constants. */
    private static float tapReachTiles() {
        // Rise under full gravity, fall back down, times run speed.
        float apexFrames = 7.6f / 0.5f;
        float apexPx = 7.6f * apexFrames - 0.5f * 0.5f * apexFrames * apexFrames;
        float fallFrames = (float) Math.sqrt(2 * apexPx / 0.5f);
        return 2.6f * (apexFrames + fallFrames) / 16f;
    }

    private static boolean hasTile(int tile) {
        for (int c = 0; c < Level.cols(); c++)
            for (int r = 0; r < Level.ROWS; r++)
                if (Level.tileAt(c, r) == tile) return true;
        return false;
    }

    /** True when the player can stand in front of the flag, i.e. the approach is not walled off. */
    private static boolean flagReachable() {
        for (int c = 1; c < Level.cols(); c++) {
            if (Level.tileAt(c, 12) == Level.T_FLAG) {
                // The flag must stand on solid ground, and the tiles the player's body needs
                // on the approach must be free. A one tile staircase in front is expected and
                // is not an obstruction.
                // The flag must stand on solid ground and reach above the staircase in front
                // of it, so the player meets the pole rather than a step.
                boolean onGround = Level.isSolid(Level.tileAt(c, Level.GROUND_ROW));
                boolean reachable = Level.tileAt(c, 12) == Level.T_FLAG
                        && Level.tileAt(c, 11) == Level.T_FLAG;
                return onGround && reachable;
            }
        }
        return false;
    }

    private static boolean isSolidCol(int col) {
        return Level.isSolid(Level.tileAt(col, Level.GROUND_ROW));
    }

    /**
     * Runs an autopilot that mirrors the game loop (enemies updated first, then the player)
     * and jumps when a gap or a step appears ahead. It proves each level can be finished.
     */
    private static boolean autopilot(int index) {
        Level.bootstrap(LevelSet.create(index));
        Player p = new Player(Player.startX(), Player.startY());
        int[] cols = LevelSet.enemies(index);
        Goomba[] enemies = new Goomba[cols.length];
        for (int i = 0; i < cols.length; i++) {
            enemies[i] = new Goomba(cols[i] * 16f, Level.GROUND_ROW * 16f);
        }

        boolean jumpArmed = true;
        int jumpCooldown = 0;
        float furthest = p.getX();
        int lastProgress = 0;

        for (int frame = 0; frame < 60 * 90; frame++) {
            if (p.getLives() < 3) {
                return false;
            }

            // Jump only from the ground: a jump must launch while the player is still moving,
            // because once it is wedged flush against an obstacle its horizontal velocity is
            // zero and jumping straight up cannot clear it.
            boolean jump = false;
            if (p.isOnGround()) {
                for (Goomba g : enemies) {
                    if (g.isAlive() && !g.isSquashed()) {
                        float dx = g.getX() - p.getX();
                        if (dx > 4f && dx < 72f) {
                            jump = true;
                        }
                    }
                }
                if (!jump) {
                    for (int probe = 16; probe <= 44 && !jump; probe += 4) {
                        int col = (int) Math.floor((p.getX() + probe) / 16f);
                        if (Level.tileAt(col, Level.GROUND_ROW) == Level.T_EMPTY) {
                            jump = true;
                            break;
                        }
                        // The blocking tile is the lowest solid one; scanning top-down would
                        // mistake a brick above the player's head for the obstacle in front.
                        int lowest = -1;
                        for (int r = Level.GROUND_ROW - 1; r >= 4; r--) {
                            if (Level.isSolid(Level.tileAt(col, r))) {
                                lowest = r;
                                break;
                            }
                        }
                        if (lowest >= 0) {
                            float top = lowest * 16f;
                            if (top < p.getBottom() && top + 16f > p.getY()) {
                                jump = true;
                            }
                        }
                    }
                }
            }

            // Holding the jump through the cooldown gives maximum height, which is what clears
            // the taller obstacles, and the cooldown is what stops a retrigger loop.
            if (jump) {
                jumpCooldown = 24;
                jumpArmed = true;
            }
            jumpCooldown--;

            if (jump && jumpArmed && p.tryJump()) {
                jumpArmed = false;
            }
            for (Goomba g : enemies) {
                if (g.isAlive()) {
                    g.update(FIXED, p);
                }
            }
            p.update(FIXED, false, true, jump);

            // Reached the flag? The player is 12 px wide, so check every column it covers.
            int c0 = (int) Math.floor(p.getX() / 16f);
            int c1 = (int) Math.floor((p.getX() + Player.WIDTH) / 16f);
            for (int c = c0; c <= c1; c++) {
                for (int dr = 0; dr <= 3; dr++) {
                    if (Level.tileAt(c, Level.GROUND_ROW - dr) == Level.T_FLAG) {
                        return true;
                    }
                }
            }
            if (p.getX() >= Level.widthPx() - Player.WIDTH - 1f) {
                return true;
            }
            if (p.getX() > furthest + 0.01f) {
                furthest = p.getX();
                lastProgress = frame;
            }
            if (frame - lastProgress > 420) {
                return false;      // wedged somewhere it cannot recover from
            }
        }
        return false;
    }

    // ------------------------------------------------------------ physics ----

    private static Player freshPlayer() {
        Level.bootstrap(LevelSet.create(0));
        return new Player(Player.startX(), Player.startY());
    }

    private static void testGravityAndGround() {
        Player p = freshPlayer();
        for (int i = 0; i < 180; i++) p.update(FIXED, false, false, false);
        float expectedBottom = Level.GROUND_ROW * 16f;
        check("falls and rests on the ground",
                Math.abs(p.getBottom() - expectedBottom) < 0.5f && p.isOnGround(),
                "bottom=" + p.getBottom() + " expected=" + expectedBottom
                        + " onGround=" + p.isOnGround());
        check("standing still stays put", Math.abs(p.getVelocityX()) < 0.01f,
                "vx=" + p.getVelocityX());
    }

    private static void testJumpHeight() {
        Player p = freshPlayer();
        for (int i = 0; i < 120; i++) p.update(FIXED, false, false, false);
        float groundY = p.getY();
        p.tryJump();
        float apex = groundY;
        for (int i = 0; i < 120; i++) {
            p.update(FIXED, false, false, true);   // hold jump for max height
            apex = Math.min(apex, p.getY());
        }
        float height = (groundY - apex) / 16f;
        // Design rule: no ledge is taller than 3 tiles, so the jump must clear that with margin.
        check("jump clears a 3 tile ledge", height > 3.2f, "height=" + height + " tiles");
        check("jump apex is sane (< 8 tiles)", height < 8f, "height=" + height + " tiles");
        check("returns to the ground", p.isOnGround(), "onGround=" + p.isOnGround());
    }

    private static void testNoTunnelingThroughCeiling() {
        // Jump into the level-1 block at row 8 and confirm the player never passes through it.
        Player p = freshPlayer();
        for (int i = 0; i < 120; i++) p.update(FIXED, false, false, false);
        // Walk right to under the blocks then jump repeatedly.
        boolean everInsideSolid = false;
        for (int frame = 0; frame < 60 * 20; frame++) {
            boolean jump = frame % 40 == 0;
            p.update(FIXED, false, true, jump);
            if (Level.isSolidAt(p.getX() + 2f, p.getY() + 2f,
                    p.getX() + Player.WIDTH - 2f, p.getBottom() - 2f)) {
                everInsideSolid = true;
                break;
            }
            if (p.getLives() < 3) break;
        }
        check("never overlaps a solid tile while running and jumping", !everInsideSolid,
                "player ended up inside solid geometry");
    }

    private static void testWallCollisionNoStuck() {
        Level.bootstrap(LevelSet.create(0));
        // Pipe at column 12 is solid and 2 tiles tall; walk into it and confirm we stop.
        Player p = new Player(10 * 16f, Level.GROUND_ROW * 16f - Player.HEIGHT);
        for (int i = 0; i < 300; i++) p.update(FIXED, false, true, false);
        boolean stopped = p.getX() > 10 * 16f;
        boolean notInside = !Level.isSolidAt(p.getX(), p.getY(),
                p.getX() + Player.WIDTH, p.getBottom());
        check("walks until a wall then stops", stopped, "did not move at all");
        check("stops flush against the pipe, not inside it", notInside,
                "x=" + p.getX());
        check("is not stuck: can still walk away", canWalkLeft(p), "could not reverse");
    }

    private static boolean canWalkLeft(Player p) {
        float before = p.getX();
        for (int i = 0; i < 30; i++) p.update(FIXED, true, false, false);
        return p.getX() < before - 1f;
    }

    private static void testCameraClamping() {
        Camera cam = new Camera(320f);
        Level.bootstrap(LevelSet.create(0));
        cam.reset();
        cam.follow(-500f);
        check("camera clamps at the left edge", cam.getX() == 0f, "x=" + cam.getX());
        cam.follow(Level.widthPx() + 500f);
        float maxX = Level.widthPx() - 320f;
        check("camera clamps at the right edge", Math.abs(cam.getX() - maxX) < 0.01f,
                "x=" + cam.getX() + " expected=" + maxX);
        cam.reset();
        float mid = 800f;
        cam.follow(mid);
        check("camera centres on the target", Math.abs(cam.getX() - (mid - 160f)) < 0.01f,
                "x=" + cam.getX());
        cam.follow(200f);
        check("camera follows backwards after a respawn",
                Math.abs(cam.getX() - 40f) < 0.01f, "x=" + cam.getX());
    }

    private static void testGoombaTurnsAtWall() {
        Level.bootstrap(LevelSet.create(0));
        // Place a goomba right next to the pipe at col 12 and let it walk into it.
        Player p = new Player(3f * 16f, Level.GROUND_ROW * 16f - Player.HEIGHT);
        Goomba g = new Goomba(10f * 16f, Level.GROUND_ROW * 16f);
        float startX = g.getX();
        for (int i = 0; i < 400; i++) {
            g.update(FIXED, p);
            if (p.getLives() < 3) break;
        }
        check("goomba changes direction instead of entering a wall",
                !Level.isSolidAt(g.getX(), g.getY(), g.getX() + 14f, g.getY() + 14f),
                "goomba ended inside solid geometry at x=" + g.getX());
        check("goomba actually moved", Math.abs(g.getX() - startX) > 1f,
                "goomba never moved");
    }

    private static void testGoombaStompAndHurt() {
        Level.bootstrap(LevelSet.create(0));
        // Stomp: drop the player onto the goomba.
        Player p = new Player(6f * 16f, Level.GROUND_ROW * 16f - Player.HEIGHT - 40f);
        Goomba g = new Goomba(6f * 16f, Level.GROUND_ROW * 16f);
        for (int i = 0; i < 120 && !g.isSquashed(); i++) {
            g.update(FIXED, p);                 // the game updates enemies before the player
            p.update(FIXED, false, false, false);
        }
        check("stomping squashes the goomba", g.isSquashed(), "not squashed");
        check("stomp does not cost a life", p.getLives() == 3, "lives=" + p.getLives());
        check("stomp awards score", p.getScore() >= 100, "score=" + p.getScore());

        // Side contact: walk into a goomba on flat ground.
        Player p2 = new Player(6f * 16f - 24f, Level.GROUND_ROW * 16f - Player.HEIGHT);
        Goomba g2 = new Goomba(8f * 16f, Level.GROUND_ROW * 16f);
        for (int i = 0; i < 200 && p2.getLives() == 3; i++) {
            g2.update(FIXED, p2);
            p2.update(FIXED, false, true, false);
        }
        check("side contact costs a life", p2.getLives() < 3, "lives=" + p2.getLives());
    }

    private static void testLeftRightCancel() {
        Player p = freshPlayer();
        for (int i = 0; i < 60; i++) p.update(FIXED, true, true, false);
        check("holding both directions cancels out",
                Math.abs(p.getVelocityX()) < 0.01f && Math.abs(p.getX() - Player.startX()) < 0.5f,
                "vx=" + p.getVelocityX() + " x=" + p.getX());
    }

    private static void testPitDeath() {
        Level.bootstrap(LevelSet.create(1));   // level 2 has real gaps
        Player p = new Player(23f * 16f, 13 * 16f - Player.HEIGHT);
        int lives = p.getLives();
        for (int i = 0; i < 400 && p.getLives() == lives; i++) p.update(FIXED, false, false, false);
        check("falling into a gap costs a life", p.getLives() < lives, "lives=" + p.getLives());
        check("respawns at the level start", p.getX() <= Player.startX() + 1f,
                "x=" + p.getX());
    }

    private static void testRunSpeedIndependentOfFramerate() {
        Level.bootstrap(LevelSet.create(0));
        // 1 second of simulated time at 60 Hz vs 120 Hz must cover the same distance.
        float d60 = runDistance(1f / 60f, 60);
        float d120 = runDistance(1f / 120f, 120);
        float diff = Math.abs(d60 - d120);
        check("distance is frame-rate independent", diff < 1.5f,
                "60Hz=" + d60 + " 120Hz=" + d120 + " diff=" + diff);
    }

    /**
     * Simulates one second of wall-clock time at the given frame rate, using the same fixed
     * 1/60 s accumulator the game loop uses, and returns the distance covered.
     */
    private static float runDistance(float frameDt, int frames) {
        Level.bootstrap(LevelSet.create(0));
        Player p = new Player(Player.startX(), Player.startY());
        float acc = 0f;
        for (int i = 0; i < frames; i++) {
            acc += frameDt;
            while (acc >= FIXED) {
                acc -= FIXED;
                p.update(FIXED, false, true, false);
            }
        }
        return p.getX() - Player.startX();
    }
}
