package com.vinixy.vista.core;

/** How the hand moves when you hit. Only the picture of your own hand: when a hit counts is up to the game. */
public enum SwingStyle {
    NORMAL, SMOOTH, SLASH, SWEEP, CHOP, UPSWING, THRUST, SPIN, FLICK, PUNCH;

    /** Where the hand is and how it is turned, in blocks and degrees, for a right hand. */
    public record Pose(double x, double y, double z, double yaw, double roll, double pitch) {
    }

    private static final double TURN = 360;

    /** at runs from 0 to 1 while the hand swings. Every style starts and ends at rest. */
    public Pose pose(double at) {
        double t = Math.clamp(at, 0, 1);
        double hit = strike(t, 0.32);
        double through = pass(t);
        return switch (this) {
            case NORMAL -> {
                double root = Math.sin(Math.sqrt(t) * Math.PI);
                yield new Pose(-0.4 * root, 0.2 * Math.sin(Math.sqrt(t) * Math.PI * 2), -0.2 * Math.sin(t * Math.PI),
                        -20 * Math.sin(t * t * Math.PI), -20 * root, -80 * root);
            }
            case SMOOTH -> {
                double s = Math.sin(t * Math.PI);
                double soft = s * s;
                yield new Pose(-0.26 * soft, 0.04 * soft, -0.16 * soft, -12 * soft, -14 * soft, -58 * soft);
            }
            case SLASH -> new Pose(0.10 * hit - 0.62 * through, 0.22 * hit - 0.42 * through, -0.22 * hit,
                    -18 * through, 26 * hit - 62 * through, -48 * hit - 34 * through);
            case SWEEP -> new Pose(0.16 * hit - 0.86 * through, -0.02 * hit, -0.28 * hit,
                    46 * hit - 96 * through, -58 * hit, -34 * hit);
            case CHOP -> new Pose(-0.16 * hit, 0.30 * hit - 0.52 * through, -0.20 * hit, 0, -4 * hit, 14 * hit - 118 * through);
            case UPSWING -> new Pose(-0.34 * hit, -0.34 * hit + 0.62 * through, -0.22 * hit,
                    -10 * hit, 18 * hit - 30 * through, -86 * hit + 92 * through);
            case THRUST -> new Pose(-0.22 * hit, 0.10 * hit, -0.62 * hit, 4 * hit, 6 * hit, -52 * hit);
            case SPIN -> {
                double round = smooth(t / 0.86);
                yield new Pose(-0.18 * hit, 0.12 * hit, -0.16 * hit, 0, -10 * hit, -TURN * (round < 1 ? round : 0));
            }
            case FLICK -> {
                double quick = strike(t, 0.2);
                yield new Pose(-0.06 * quick, 0.03 * quick, -0.08 * quick, -6 * quick, -22 * quick, -34 * quick);
            }
            case PUNCH -> {
                double back = strike(t, 0.26);
                yield new Pose(-0.10 * back, 0.06 * back, -0.44 * back, -8 * back, 0, -12 * back);
            }
        };
    }

    /** Out quickly until the turning point, back slowly. */
    private static double strike(double t, double turn) {
        if (t < turn) {
            double left = 1 - t / turn;
            return 1 - left * left * left;
        }
        return 1 - smooth((t - turn) / (1 - turn));
    }

    /** Lags behind the strike, so that the hand goes through on the other side and not back the way it came. */
    private static double pass(double t) {
        return t < 0.14 ? 0 : t < 0.46 ? smooth((t - 0.14) / 0.32) : 1 - smooth((t - 0.46) / 0.54);
    }

    private static double smooth(double t) {
        double s = Math.clamp(t, 0, 1);
        return s * s * (3 - 2 * s);
    }
}
