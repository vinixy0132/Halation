package com.vinixy.vista.core;

/** Everything that makes up a sky: colours, light in it, what hangs there and what stands on the horizon. */
public record Look(int top, int middle, int horizon, double stars, boolean aurora, int nebula, Body body,
                   Scenery scenery, int land) {
    /** What hangs in the sky. Direction and height are in degrees, size is how much of the view it fills. */
    public enum Body {
        NONE(0, 0, 0, 0xFFFFFF), LOW_SUN(262, 13, 34, 0xFFFFFF), GREAT_MOON(250, 31, 40, 0xFFFFFF),
        RINGED_PLANET(255, 34, 56, 0xFFFFFF), ECLIPSE(262, 27, 46, 0xFFFFFF), PALE_SUN(256, 25, 26, 0xFFE9F0),
        SMALL_MOON(248, 33, 17, 0xF2FFFB);

        public final double direction;
        public final double height;
        public final double size;
        public final int tint;

        Body(double direction, double height, double size, int tint) {
            this.direction = direction;
            this.height = height;
            this.size = size;
            this.tint = tint;
        }

        SkyArt piece() {
            return switch (this) {
                case NONE -> null;
                case LOW_SUN, PALE_SUN -> SkyArt.SUN;
                case GREAT_MOON, SMALL_MOON -> SkyArt.MOON;
                case RINGED_PLANET -> SkyArt.PLANET;
                case ECLIPSE -> SkyArt.ECLIPSE;
            };
        }
    }

    /** Sky colour at a height in degrees, before stars and anything else. */
    int gradient(double degrees) {
        double t = degrees / 90;
        if (t < 0.16) {
            return Colors.mix(horizon, middle, ease(t / 0.16)) & 0xFFFFFF;
        }
        return Colors.mix(middle, top, ease((t - 0.16) / 0.5)) & 0xFFFFFF;
    }

    private static double ease(double t) {
        double c = Math.clamp(t, 0, 1);
        return c * c * (3 - 2 * c);
    }
}
