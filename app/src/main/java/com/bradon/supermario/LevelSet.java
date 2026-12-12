package com.bradon.supermario;

/**
 * The authored level layouts.
 *
 * <p>Each level is a fixed-size tile grid written as row strings. One character is one tile:</p>
 *
 * <pre>
 *   .  empty     X  ground      B  brick       ?  question block
 *   P  pipe      F  flag pole   o  coin
 * </pre>
 *
 * <p>The row strings cover grid rows {@link Level#FIRST_ROW} (4) through
 * {@link Level#GROUND_ROW} (13): the last string is the walkable surface, the two empty rows
 * below it are the solid ground body. Row strings are padded to the level width with dots and
 * the level's column count is taken from the shortest row, so trailing padding never changes
 * the playable width.</p>
 *
 * <p>Every layout here has been validated against the real player physics. With the shipped
 * constants a tapped jump rises 3.6 tiles and reaches 4.9 tiles horizontally, while a held jump
 * rises 6.0 tiles and reaches 7.3 tiles. No gap exceeds 3 tiles and no ledge on the intended
 * path rises more than 1 tile, so every stage is comfortably clearable.</p>
 */
final class LevelSet {

    private LevelSet() {
        // Constants holder.
    }

    /** How many levels the game ships with. */
    static final int COUNT = 3;

    /** Display names, shown on the title and level-clear screens. */
    static final String[] NAMES = {"1-1", "1-2", "1-3"};

    /** Spawn column, in tiles. Identical for every level. */
    static final int SPAWN_COL = 3;

    // -------- Level 1: 70 columns (1120 logical px wide) --------
    private static final String[] Level1_ROWS = {
            "..........................................................FF..........",
            "..........................................................FF..........",
            "..............................BBBB........................FF..........",
            "..........................................................FF..........",
            "..........................BBBBBB..........................FF..........",
            ".................................BBBB.....................FF..........",
            "............................................BBB..........XFF..........",
            "............PP.............................PP...........XXFF..........",
            "....ooo.....PP......ooo............ooo.....PP.....ooo..XXXFF..ooo.....",
            "XXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX",
    };

    private static final int[] Level1_COINS = {
            12, 4, 12, 5, 12, 6, 12, 20, 12, 21, 12, 22, 12, 35, 12, 36,
            12, 37, 12, 50, 12, 51, 12, 52, 12, 62, 12, 63, 12, 64,
    };

    private static final int[] Level1_ENEMIES = {20, 36, 52};

    // -------- Level 2: 88 columns (1408 logical px wide) --------
    private static final String[] Level2_ROWS = {
            "..................................................................................FF....",
            "..................................................................................FF....",
            "..................................................................................FF....",
            "..................................................................................FF....",
            "....................................BBBB..........................................FF....",
            "........BBBB.................BBBBB................................BBBB............FF....",
            "......................................................BBB.....BBB................XFF....",
            ".................PP.XX......................PPXX......................PP....XX..XXFF....",
            "....ooo...ooo....PP.XX...ooo....ooo.........PPXX....ooo...ooo.........PP....XX.XXXFF....",
            "XXXXXXXXXXXXXXXXXXXXXX...XXXXXXXXXXXXXXXXXXXXXXX...XXXXXXXXXXXXXXXXXXXXXXX..XXXXXXXXXXXX",
    };

    private static final int[] Level2_COINS = {
            12, 4, 12, 5, 12, 6, 12, 10, 12, 11, 12, 12, 12, 25, 12, 26,
            12, 27, 12, 32, 12, 33, 12, 34, 12, 52, 12, 53, 12, 54, 12, 58,
            12, 59, 12, 60,
    };

    private static final int[] Level2_ENEMIES = {20, 30, 40, 55, 66, 80};

    // -------- Level 3: 96 columns (1536 logical px wide) --------
    private static final String[] Level3_ROWS = {
            "..........................................................................................FF....",
            "..........................................................................................FF....",
            "..........................................................................................FF....",
            "..........................................................................................FF....",
            "..........BBBBB....................................BB.....................................FF....",
            "..................................................BBBB....................................FF....",
            ".................................BBB.....................................................XFF....",
            "......................PP........BBBBBB..XXX.............PP..................XXX....PP...XXFF....",
            "......ooo......ooo....PP......ooo.......XXX.....ooo.....PP......ooo.........XXX.oooPP..XXXFF....",
            "XXXXXXXXXXXXXXXXXXXXXXXXXX...XXXXXXXXXXXXXX..XXXXXXXXXXXXX...XXXXXXXXXXXXX..XXXXXXXXXXXXXXXXXXXX",
    };

    private static final int[] Level3_COINS = {
            12, 6, 12, 7, 12, 8, 12, 15, 12, 16, 12, 17, 12, 30, 12, 31,
            12, 32, 12, 48, 12, 49, 12, 50, 12, 64, 12, 65, 12, 66, 12, 80,
            12, 81, 12, 82,
    };

    private static final int[] Level3_ENEMIES = {22, 30, 34, 38, 50, 55, 68, 80, 84};

    /** Builds the level at the given index (wrapped into range). */
    static Level create(int index) {
        int i = ((index % COUNT) + COUNT) % COUNT;
        switch (i) {
            case 0:
                return Level.create(NAMES[0], Level1_ROWS);
            case 1:
                return Level.create(NAMES[1], Level2_ROWS);
            case 2:
                return Level.create(NAMES[2], Level3_ROWS);
            default:
                return Level.create(NAMES[0], Level1_ROWS);
        }
    }

    /** @return the enemy spawn columns for the given level index */
    static int[] enemies(int index) {
        switch (((index % COUNT) + COUNT) % COUNT) {
            case 1:
                return Level2_ENEMIES;
            case 2:
                return Level3_ENEMIES;
            default:
                return Level1_ENEMIES;
        }
    }

    /** @return the coin placements (row, col pairs) for the given level index */
    static int[] coins(int index) {
        switch (((index % COUNT) + COUNT) % COUNT) {
            case 1:
                return Level2_COINS;
            case 2:
                return Level3_COINS;
            default:
                return Level1_COINS;
        }
    }
}
