package com.vinixy.vista.core;

/** Which colours a piece gets: its own, or the one the player picked. */
record Dye(boolean own, int color) {
    /** Tones from dark to light for the main part of a piece, which would be natural on its own. */
    int[] main(int natural, int tones) {
        return Pix.ramp(own ? natural : color & 0xFFFFFF, tones);
    }

    /** The bright colour for light that belongs to the piece. */
    int light(int natural) {
        return 0xFF000000 | (own ? natural : color & 0xFFFFFF);
    }
}
