package com.vinixy.vista.core;

/** One swing of the arm after another. Times are in seconds. */
public final class ArmSwing {
    private double start;
    private double length;

    /** Like in the game, a new swing waits until the running one is half over. Returns whether it began. */
    public boolean begin(double now, double seconds) {
        double at = at(now);
        if (at > 0 && at <= 0.5) {
            return false;
        }
        start = now;
        length = seconds;
        return true;
    }

    /** How far the swing is, from 0 to 1. It is 0 when the arm rests. */
    public double at(double now) {
        double part = length <= 0 ? 0 : (now - start) / length;
        return part >= 0 && part < 1 ? Math.max(part, 1e-4) : 0;
    }
}
