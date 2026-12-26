package com.vinixy.vista.core;

/** A value that follows another one quickly and softly, the same way at every frame rate. */
public final class Glide {
    private final double speed;
    private double at;
    private long last;
    private boolean known;

    /** speed: how many times a second the rest of the way gets about three times shorter. */
    public Glide(double speed) {
        this.speed = speed;
    }

    public double follow(double target, long now) {
        double seconds = (now - last) / 1000.0;
        last = now;
        // After a pause nobody saw where it was.
        if (!known || seconds > 0.5 || seconds < 0) {
            known = true;
            at = target;
        } else {
            at += (target - at) * (1 - Math.exp(-speed * seconds));
            if (Math.abs(target - at) < 0.02) {
                at = target;
            }
        }
        return at;
    }

    /** Puts it somewhere else, from where it goes on following. */
    public void push(double away, long now) {
        at += away;
        last = now;
        known = true;
    }
}
