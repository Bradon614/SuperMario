package com.bradon.supermario;

/**
 * Shared level layout and tile constants.
 *
 * <p>The level is a fixed tile grid. Each tile is drawn procedurally at
 * {@link #TILE_SIZE} logical pixels, so the whole game is resolution independent:
 * the camera, the player and every entity work in this logical coordinate space.</p>
 */
final class Level {

    private Level() {
        // Constants holder.
    }

    /** Logical size of one tile, in pixels. */
    static final int TILE_SIZE = 16;

    /** Level size, in tiles. */
    static final int COLS = 200;
    static final int ROWS = 15;

    /** Level size, in logical pixels. */
    static final int WIDTH_PX = COLS * TILE_SIZE;
    static final int HEIGHT_PX = ROWS * TILE_SIZE;

    // ---------------------------------------------------------------- tiles --

    static final int T_EMPTY = 0;
    /** Ground / terrain. */
    static final int T_GROUND = 1;
    /** Breakable-looking brick platform. */
    static final int T_BRICK = 2;
    /** Question block holding a coin. */
    static final int T_QUESTION = 3;
    /** Question block that has already been used. */
    static final int T_USED = 4;
    /** Green pipe body. */
    static final int T_PIPE = 5;
    /** Flag pole, touches the goal. */
    static final int T_FLAG = 6;

    /** Row index of the surface the player stands on. */
    static final int GROUND_ROW = 13;

    private static final int[][] LAYOUT = buildLayout();
    private static final int[][] RESET_LAYOUT = copy(LAYOUT);

    /** Restores the level to its original state, undoing used question blocks. */
    static void reload() {
        for (int r = 0; r < ROWS; r++) {
            System.arraycopy(RESET_LAYOUT[r], 0, LAYOUT[r], 0, COLS);
        }
    }

    private static int[][] copy(int[][] source) {
        int[][] target = new int[source.length][];
        for (int r = 0; r < source.length; r++) {
            target[r] = source[r].clone();
        }
        return target;
    }

    private static int[][] buildLayout() {
        int[][] map = new int[ROWS][COLS];

        // Solid ground across the whole level, two rows deep.
        for (int x = 0; x < COLS; x++) {
            map[GROUND_ROW][x] = T_GROUND;
            map[GROUND_ROW + 1][x] = T_GROUND;
        }

        // Floating brick and question block rows.
        for (int i = 0; i < 8; i++) {
            map[9][28 + i] = (i == 2 || i == 5) ? T_QUESTION : T_BRICK;
        }
        for (int i = 0; i < 5; i++) {
            map[6][30 + i] = T_BRICK;
        }
        map[6][32] = T_QUESTION;

        for (int i = 0; i < 4; i++) {
            map[10][46 + i] = (i == 1) ? T_QUESTION : T_BRICK;
        }
        for (int i = 0; i < 6; i++) {
            map[6][60 + i] = T_BRICK;
        }
        map[6][62] = T_QUESTION;
        map[6][64] = T_QUESTION;

        for (int i = 0; i < 5; i++) {
            map[9][80 + i] = T_BRICK;
        }
        map[9][82] = T_QUESTION;

        for (int i = 0; i < 7; i++) {
            map[6][100 + i] = T_BRICK;
        }
        for (int i = 0; i < 3; i++) {
            map[10][110 + i] = T_BRICK;
        }
        map[10][111] = T_QUESTION;

        for (int i = 0; i < 4; i++) {
            map[9][128 + i] = T_BRICK;
        }
        map[9][130] = T_QUESTION;

        for (int i = 0; i < 6; i++) {
            map[6][140 + i] = T_BRICK;
        }
        for (int i = 0; i < 3; i++) {
            map[10][155 + i] = T_BRICK;
        }

        // Small terrain pyramids to jump on.
        for (int step = 0; step < 3; step++) {
            for (int y = GROUND_ROW - 1 - step; y <= GROUND_ROW - 1; y++) {
                map[y][70 + step] = T_GROUND;
            }
            for (int y = GROUND_ROW - 1 - step; y <= GROUND_ROW - 1; y++) {
                map[y][118 + (2 - step)] = T_GROUND;
            }
        }

        // Pipes.
        addPipe(map, 40, 2);
        addPipe(map, 92, 3);
        addPipe(map, 165, 2);

        // Flag pole near the end of the level.
        for (int y = 4; y <= GROUND_ROW - 1; y++) {
            map[y][COLS - 8] = T_FLAG;
        }

        // Make sure the flag base and the last tiles stay walkable.
        for (int y = 4; y <= GROUND_ROW - 1; y++) {
            if (map[y][COLS - 7] == T_GROUND) {
                map[y][COLS - 7] = T_EMPTY;
            }
        }
        return map;
    }

    private static void addPipe(int[][] map, int col, int height) {
        for (int y = GROUND_ROW - height; y <= GROUND_ROW - 1; y++) {
            map[y][col] = T_PIPE;
            map[y][col + 1] = T_PIPE;
        }
    }

    /** @return the tile id at the given tile coordinates, or a solid wall outside the level. */
    static int tileAt(int col, int row) {
        if (col < 0 || col >= COLS) {
            return T_GROUND; // Invisible walls keep the player inside the level.
        }
        if (row < 0 || row >= ROWS) {
            return T_EMPTY; // Open sky above, bottomless below.
        }
        return LAYOUT[row][col];
    }

    static void setTile(int col, int row, int tile) {
        if (col < 0 || col >= COLS || row < 0 || row >= ROWS) {
            return;
        }
        LAYOUT[row][col] = tile;
    }

    /** @return true when the tile blocks movement. */
    static boolean isSolid(int tile) {
        return tile == T_GROUND
                || tile == T_BRICK
                || tile == T_QUESTION
                || tile == T_USED
                || tile == T_PIPE;
    }

    /** @return true when any tile overlapping the given pixel rectangle blocks movement. */
    static boolean isSolidAt(float left, float top, float right, float bottom) {
        int c0 = (int) Math.floor(left / TILE_SIZE);
        int c1 = (int) Math.floor((right - 0.01f) / TILE_SIZE);
        int r0 = (int) Math.floor(top / TILE_SIZE);
        int r1 = (int) Math.floor((bottom - 0.01f) / TILE_SIZE);
        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                if (isSolid(tileAt(c, r))) {
                    return true;
                }
            }
        }
        return false;
    }
}
