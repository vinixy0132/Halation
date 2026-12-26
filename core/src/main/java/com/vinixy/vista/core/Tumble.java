package com.vinixy.vista.core;

/** How one dropped thing turns in the air and comes to lie on the ground. Angles in degrees. */
public final class Tumble {
    private static final double SPIN = 520;
    private static final double SETTLES = 0.22;

    private final double yaw;
    private final double way;
    /** Flat things land on one of two sides, solid ones on one of four. */
    private final int side;
    private double pitch;
    private double from;
    private double to;
    private double since = SETTLES;
    private boolean lies;
    private boolean fresh = true;
    private double seen;

    public Tumble(int seed, boolean flat) {
        side = flat ? 180 : 90;
        yaw = Noise.at(seed, 11) * 360;
        way = Noise.at(seed, 12) < 0.5 ? -1 : 1;
        pitch = Noise.at(seed, 13) * 360;
    }

    /** seconds may be any clock that runs on. rest is whether it lies on the ground or floats. */
    public void advance(double seconds, boolean rest) {
        double step = fresh ? 0 : Math.clamp(seconds - seen, 0, 0.1);
        seen = seconds;
        if (rest && !lies) {
            from = pitch;
            // Over the edge it was already falling to, never back.
            to = way > 0 ? Math.ceil(pitch / side) * side : Math.floor(pitch / side) * side;
            since = fresh ? SETTLES : 0;
        }
        lies = rest;
        fresh = false;
        if (rest) {
            since = Math.min(SETTLES, since + step);
            double t = since / SETTLES;
            pitch = from + (to - from) * (1 - (1 - t) * (1 - t));
        } else {
            pitch += way * SPIN * step;
        }
    }

    public double yaw() {
        return yaw;
    }

    public double pitch() {
        return pitch;
    }

    /** How far the lowest point of a box lies below its middle when it is turned by this much. */
    public static double below(double pitch, double high, double deep) {
        double a = Math.toRadians(pitch);
        return Math.abs(Math.cos(a)) * high / 2 + Math.abs(Math.sin(a)) * deep / 2;
    }
}
