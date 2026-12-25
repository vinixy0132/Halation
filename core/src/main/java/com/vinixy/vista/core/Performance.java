package com.vinixy.vista.core;

/** Settings that trade detail or background work for frame rate. */
public final class Performance {
    /** Frame limit while another window is in front. 0 leaves the game's own limit alone. */
    public int unfocusedFps = 15;
    /** Share of particles that are kept, from 0 to 100. */
    public int particlePercent = 100;

    public int limitFps(int gameLimit, boolean focused) {
        return focused || unfocusedFps <= 0 ? gameLimit : Math.min(gameLimit, unfocusedFps);
    }

    /** roll is a random number from 0 (inclusive) to 1 (exclusive). */
    public boolean keepsParticle(double roll) {
        return roll * 100 < particlePercent;
    }
}
