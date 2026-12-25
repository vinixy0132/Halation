package com.vinixy.vista.core;

/** Eases the field of view in and out. The speed does not depend on the frame rate. */
public final class Zoom {
    private static final double SPEED = 14;
    private double progress;

    public void advance(boolean held, double seconds) {
        double target = held ? 1 : 0;
        progress += (target - progress) * (1 - Math.exp(-SPEED * Math.max(0, seconds)));
        if (Math.abs(target - progress) < 0.001) {
            progress = target;
        }
    }

    /** Divides a field of view or a mouse movement by the current magnification. */
    public double apply(double value, double strength) {
        return value / (1 + (Math.max(1, strength) - 1) * progress);
    }

    public boolean active() {
        return progress > 0;
    }
}
