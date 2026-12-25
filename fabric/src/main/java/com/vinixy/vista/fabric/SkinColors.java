package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import java.awt.Color;

/** The few colours everything in the dressed-up interface is mixed from. */
record SkinColors(int accent, int surface, int text) {
    private static final int BLACK = 0xFF000000;

    /** The surface, lit. Raised things such as buttons and edges. */
    int raise(double amount) {
        return Colors.mix(surface, Colors.WHITE, amount);
    }

    /** The surface, in shade. Hollows such as slots and text fields. */
    int sink(double amount) {
        return Colors.mix(surface, BLACK, amount);
    }

    /** The surface with a share of the accent in it. */
    int tint(double amount) {
        return Colors.mix(surface, accent, amount);
    }

    int edge() {
        return raise(0.2);
    }

    /** Arrows and other signs printed on a panel. */
    int sign() {
        return raise(0.34);
    }

    /** For things drawn on top of the accent colour. */
    int onAccent() {
        return sink(0.3);
    }

    /**
     * A colour that keeps its meaning but leans towards the theme: its hue may turn by at most "degrees" on the way to
     * the accent's. A theme without a hue of its own leaves it alone.
     */
    int lean(int rgb, double degrees) {
        float[] own = hsb(rgb);
        float[] goal = hsb(accent);
        if (goal[1] < 0.15) {
            return BLACK | rgb;
        }
        double way = goal[0] - own[0];
        way -= Math.rint(way);
        double turn = Math.clamp(way, -degrees / 360, degrees / 360);
        return BLACK | Color.HSBtoRGB((float) (own[0] + turn), own[1], own[2]);
    }

    /** Tones from dark to light. Shadows turn towards violet and lights towards yellow, as in hand-made pixel art. */
    static int[] ramp(int rgb, int tones) {
        float[] hsb = hsb(rgb);
        int[] out = new int[tones];
        for (int i = 0; i < tones; i++) {
            double t = 2.0 * i / (tones - 1) - 1;
            double goal = (t < 0 ? 0.72 : 0.13) - hsb[0];
            goal -= Math.rint(goal);
            double hue = hsb[0] + goal * Math.abs(t) * 0.16;
            double saturation = t < 0 ? Math.min(1, hsb[1] * (1 - t * 0.2)) : hsb[1] * (1 - t * 0.6);
            double light = t < 0 ? hsb[2] * (1 + t * 0.66) : hsb[2] + (1 - hsb[2]) * t * 0.9;
            out[i] = BLACK | Color.HSBtoRGB((float) hue, (float) saturation, (float) light);
        }
        return out;
    }

    private static float[] hsb(int rgb) {
        return Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
    }
}
