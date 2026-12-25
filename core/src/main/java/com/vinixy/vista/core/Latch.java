package com.vinixy.vista.core;

/** A key that stays pressed until it is pressed again. */
public final class Latch {
    private boolean on;
    private boolean wasDown;

    /** Returns whether the key counts as pressed. */
    public boolean press(boolean down, boolean toggle) {
        if (down && !wasDown) {
            on = !on;
        }
        wasDown = down;
        if (!toggle) {
            on = false;
        }
        return toggle ? on : down;
    }

    public void release() {
        on = false;
    }

    public boolean on() {
        return on;
    }
}
