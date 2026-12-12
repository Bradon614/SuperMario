package com.bradon.supermario;

/**
 * The active level: a tile grid parsed from a compact text layout.
 *
 * <p>A level is authored as an array of row strings where each character maps to one tile.
 * See {@link LevelSet} for the actual layouts. Rows cover grid rows {@link #FIRST_ROW} to
 * {@link #GROUND_ROW}; everything above is open sky.</p>
 *
 * <p>{@link #bootstrap(Level)} installs the level that the static tile accessors read from,
 * which lets entities query tiles without every call site needing a reference.</p>
 */
final class Level {

    // Instances are only created through create(...); all tile queries go through the
    // static accessors, which resolve against the currently bootstrapped level.

    /** Logical size of one tile, in pixels. */
    static final int TILE_SIZE = 16;

    /** Level height, in tiles. All levels share the same height. */
    static final int ROWS = 15;

    /** Row index of the surface the player stands on. */
    static final int GROUND_ROW = 13;

    /** First grid row covered by a layout's row strings. */
    static final int FIRST_ROW = 4;

    /**
     * Widest level the tile buffer can hold. The immutable grid is rebuilt on every level
     * load, so this only needs to cover the largest authored level plus a safety margin.
     */
    static final int MAX_COLS = 160;

    // ---------------------------------------------------------------- tiles --

    static final int T_EMPTY = 0;
    /** Ground / terrain. */
    static final int T_GROUND = 1;
    /** Brick platform. */
    static final int T_BRICK = 2;
    /** Question block holding a coin. */
    static final int T_QUESTION = 3;
    /** Question block that has already been used. */
    static final int T_USED = 4;
    /** Green pipe body. */
    static final int T_PIPE = 5;
    /** Flag pole: touching it clears the level. */
    static final int T_FLAG = 6;
    /** A fixed decorative coin placed by the layout. */
    static final int T_COIN = 7;

    private static final char C_EMPTY = '.';
    private static final char C_GROUND = 'X';
    private static final char C_BRICK = 'B';
    private static final char C_QUESTION = '?';
    private static final char C_PIPE = 'P';
    private static final char C_FLAG = 'F';
    private static final char C_COIN = 'o';

    // --------------------------------------------------------------- active --

    private static Level current;

    private final int[][] grid;
    private final int cols;
    private final int widthPx;
    private final String name;
    /** Restored on every restart so used question blocks and collected coins come back. */
    private final int[][] resetGrid;

    private Level(String name, int[][] grid, int cols) {
        this.name = name;
        this.grid = grid;
        this.cols = cols;
        this.widthPx = cols * TILE_SIZE;
        this.resetGrid = copy(grid);
    }

    /** Builds a level from its layout rows and installs it as the active level. */
    static Level create(String name, String[] rows) {
        int cols = MAX_COLS;
        for (String row : rows) {
            cols = Math.min(cols, row.length());
        }
        if (cols <= 0) {
            throw new IllegalArgumentException("level '" + name + "' has no layout rows");
        }

        int[][] grid = new int[ROWS][cols];
        for (int i = 0; i < rows.length; i++) {
            int r = FIRST_ROW + i;
            if (r >= ROWS) {
                break;
            }
            String row = rows[i];
            for (int c = 0; c < cols; c++) {
                grid[r][c] = tileFor(row.charAt(c));
            }
        }
        return new Level(name, grid, cols);
    }

    private static int tileFor(char ch) {
        switch (ch) {
            case C_GROUND:
                return T_GROUND;
            case C_BRICK:
                return T_BRICK;
            case C_QUESTION:
                return T_QUESTION;
            case C_PIPE:
                return T_PIPE;
            case C_FLAG:
                return T_FLAG;
            case C_COIN:
                return T_COIN;
            case C_EMPTY:
            default:
                return T_EMPTY;
        }
    }

    private static int[][] copy(int[][] source) {
        int[][] target = new int[source.length][];
        for (int r = 0; r < source.length; r++) {
            target[r] = source[r].clone();
        }
        return target;
    }

    /** Installs the level that the static tile accessors resolve against. */
    static void bootstrap(Level level) {
        current = level;
    }

    static Level current() {
        return current;
    }

    /** Restores the level to its authored state, undoing used blocks and taken coins. */
    static void reload() {
        if (current != null) {
            current.restore();
        }
    }

    private void restore() {
        for (int r = 0; r < ROWS; r++) {
            System.arraycopy(resetGrid[r], 0, grid[r], 0, cols);
        }
    }

    // ------------------------------------------------------------ accessors --

    String getName() {
        return name;
    }

    int getCols() {
        return cols;
    }

    int getWidthPx() {
        return widthPx;
    }

    /** @return the active level's column count */
    static int cols() {
        return current == null ? 0 : current.cols;
    }

    /** @return the active level's width in logical pixels */
    static int widthPx() {
        return current == null ? 0 : current.widthPx;
    }

    /** @return the level height in logical pixels (identical for every level) */
    static int heightPx() {
        return ROWS * TILE_SIZE;
    }

    /** @return the tile id at the given tile coordinates, or a solid wall outside the level. */
    static int tileAt(int col, int row) {
        if (current == null) {
            return T_EMPTY;
        }
        if (col < 0 || col >= current.cols) {
            return T_GROUND; // Invisible walls keep the player inside the level.
        }
        if (row < 0 || row >= ROWS) {
            return T_EMPTY; // Open sky above, bottomless below.
        }
        return current.grid[row][col];
    }

    static void setTile(int col, int row, int tile) {
        if (current == null || col < 0 || col >= current.cols || row < 0 || row >= ROWS) {
            return;
        }
        current.grid[row][col] = tile;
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
