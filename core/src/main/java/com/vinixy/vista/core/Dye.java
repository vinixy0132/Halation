package com.vinixy.vista.core;

/** Which colours a piece gets: its own, or the one the player picked. */
record Dye(boolean own, int color) {
    /** Tones from dark to light for the main part of a piece, which would be natural on its own. */
    int[] main(int natural, int tones) {
        return Pix.ramp(own ? natural : color & 0xFFFFFF, tones);
    }

    /** A painted colour in the player's colour, as light or dark as it was. White nearly stays white. */
    int over(int argb) {
        double light = ((argb >> 16 & 255) * 0.3 + (argb >> 8 & 255) * 0.59 + (argb & 255) * 0.11) / 255;
        int full = 0xFF000000 | color;
        int out = light < 0.55 ? Colors.mix(0xFF000000, full, light / 0.55)
                : Colors.mix(full, 0xFFFFFFFF, (light - 0.55) / 0.45 * 0.9);
        return argb & 0xFF000000 | out & 0xFFFFFF;
    }

    /** The bright colour for light that belongs to the piece. */
    int light(int natural) {
        return 0xFF000000 | (own ? natural : color & 0xFFFFFF);
    }
}
