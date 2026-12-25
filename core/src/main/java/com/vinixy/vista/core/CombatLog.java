package com.vinixy.vista.core;

/** Counts the player's own hits in a row and remembers how far the last one reached. */
public final class CombatLog {
    private static final long MEMORY = 3000;
    private int combo;
    private long hits;
    private double reach;
    private long lastHit = -MEMORY;

    public void hit(double distance, long now) {
        combo = now - lastHit < MEMORY ? combo + 1 : 1;
        reach = distance;
        hits++;
        lastHit = now;
    }

    /** All hits since the game was started. */
    public long hits() {
        return hits;
    }

    /** Being hit ends the row. */
    public void hurt() {
        combo = 0;
    }

    public int combo(long now) {
        return now - lastHit < MEMORY ? combo : 0;
    }

    /** Blocks from the eyes to the target, or -1 when the last hit is long ago. */
    public double reach(long now) {
        return now - lastHit < MEMORY ? reach : -1;
    }
}
