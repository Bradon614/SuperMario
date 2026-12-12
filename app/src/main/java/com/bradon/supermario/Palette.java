package com.bradon.supermario;

/**
 * The game's entire colour vocabulary.
 *
 * <p>Every colour in the game is declared here so the whole presentation stays on one coherent
 * retro palette. Nothing outside this file should hardcode a colour value.</p>
 */
final class Palette {

    private Palette() {
        // Constants holder.
    }

    // ------------------------------------------------------------ sky & water --

    /** Daytime sky, three vertical bands for a soft gradient. */
    static final int SKY_TOP = 0xFF4A7BE0;
    static final int SKY_MID = 0xFF6B8CFF;
    static final int SKY_LOW = 0xFF9DB6FF;
    /** Background hills and the far layer of scenery. */
    static final int HILL_FAR = 0xFF3F8F52;
    static final int HILL_NEAR = 0xFF2F7340;

    // ---------------------------------------------------------------- terrain --

    static final int GROUND = 0xFFC47A3C;
    static final int GROUND_DARK = 0xFF9A5A28;
    static final int GROUND_EDGE = 0xFF7A4418;
    static final int GRASS = 0xFF5CC44A;
    static final int GRASS_DARK = 0xFF3E9A34;
    static final int DIRT_SPECK = 0xFF8A4E20;

    static final int BRICK = 0xFFBE562C;
    static final int BRICK_LIGHT = 0xFFD97545;
    static final int BRICK_MORTAR = 0xFF8A3A18;
    /** Brick blocks that have been knocked and now look cracked and used. */
    static final int BRICK_USED = 0xFFA8763C;
    static final int BRICK_USED_DARK = 0xFF7A5224;

    static final int QUESTION = 0xFFF0BA2A;
    static final int QUESTION_LIGHT = 0xFFFFD85C;
    static final int QUESTION_DARK = 0xFFB07A10;
    static final int BLOCK_USED = 0xFF96693C;
    static final int BLOCK_USED_DARK = 0xFF6B4A26;

    static final int PIPE = 0xFF38B048;
    static final int PIPE_LIGHT = 0xFF7CE07C;
    static final int PIPE_DARK = 0xFF1E6E2C;
    static final int PIPE_RIM = 0xFF174F20;

    // ------------------------------------------------------------------ props --

    static final int FLAG_POLE = 0xFFE8E8E8;
    static final int FLAG_POLE_DARK = 0xFFA0A0A8;
    static final int FLAG_CLOTH = 0xFFE23C3C;
    static final int FLAG_CLOTH_DARK = 0xFFA82222;

    static final int COIN = 0xFFFFD030;
    static final int COIN_LIGHT = 0xFFFFF0A0;
    static final int COIN_DARK = 0xFFC48C10;

    // ----------------------------------------------------------------- player --

    static final int RED = 0xFFE42E26;
    static final int RED_DARK = 0xFFAA1C16;
    static final int BLUE = 0xFF2A46C8;
    static final int BLUE_DARK = 0xFF1A2E90;
    static final int SKIN = 0xFFFFCD9A;
    static final int SKIN_DARK = 0xFFD9A070;
    static final int HAIR = 0xFF4E2C14;
    static final int SHOE = 0xFF3A2410;
    static final int EYE = 0xFF1E1E28;

    // ---------------------------------------------------------------- enemies --

    static final int GOOMBA_BODY = 0xFF9A4E22;
    static final int GOOMBA_LIGHT = 0xFFC07038;
    static final int GOOMBA_DARK = 0xFF5C2C10;
    static final int GOOMBA_FOOT = 0xFF3E1E0A;
    static final int WHITE = 0xFFFFFFFF;

    // ---------------------------------------------------------------- systems --

    /** Dimming layer for menus and overlays. */
    static final int OVERLAY = 0xC0000000;
    /** Semi-transparent white used for the on-screen control buttons. */
    static final int BUTTON = 0x48FFFFFF;
    static final int BUTTON_ACTIVE = 0x78FFFFFF;
    static final int BUTTON_BORDER = 0x96FFFFFF;

    static final int HUD_TEXT = 0xFFFFFFFF;
    static final int HUD_SHADOW = 0xA0000000;
    static final int HUD_ACCENT = 0xFFFFE060;
}
