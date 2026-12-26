package com.vinixy.vista.core;

/** What the picture does for a moment after a heavy blow: a push, a short shake and a glow at the edges. */
public final class Impact {
    /** Milliseconds until everything is calm again. */
    public static final int LASTS = 620;
    private static final double PUSH = 0.13;
    private static final double TILT = 2.6;

    private long began = -LASTS;
    private double strength;
    private int side = 1;

    /** strength from 0 to 1. A weaker blow never cuts off a stronger one that is still going on. */
    public void hit(double power, long now) {
        if (power <= 0 || left(now) * strength > power) {
            return;
        }
        strength = Math.min(1, power);
        began = now;
        side = -side;
    }

    private double left(long now) {
        return Math.clamp(1 - (double) (now - began) / LASTS, 0, 1);
    }

    public boolean active(long now) {
        return left(now) > 0 && strength > 0;
    }

    /** What to multiply the field of view with: in at once, then out a little too far, then still. */
    public double fov(long now) {
        double l = left(now);
        return 1 - PUSH * strength * l * l * l * Math.cos((1 - l) * Math.PI * 2.2);
    }

    /** Degrees around the way you look. */
    public double roll(long now) {
        double l = left(now);
        return side * TILT * strength * l * l * Math.sin((1 - l) * Math.PI * 5);
    }

    /** Degrees up and down. The picture drops first. */
    public double pitch(long now) {
        double l = left(now);
        return TILT * 0.8 * strength * l * l * l * Math.sin((1 - l) * Math.PI * 4);
    }

    /** How strongly the edges glow, from 0 to 1. */
    public double glow(long now) {
        double l = left(now);
        double in = Math.min(1, (1 - l) * LASTS / 45);
        return strength * in * l * l;
    }
}
