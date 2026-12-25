package com.vinixy.vista.core;

import java.util.ArrayDeque;

/** Counts real clicks over the last second. It never produces clicks. */
public final class ClickCounter {
    private static final long WINDOW_MILLIS = 1000;
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean wasDown;

    public void update(boolean down, long nowMillis) {
        if (down && !wasDown) {
            clicks.add(nowMillis);
        }
        wasDown = down;
    }

    public int perSecond(long nowMillis) {
        while (!clicks.isEmpty() && nowMillis - clicks.peek() >= WINDOW_MILLIS) {
            clicks.remove();
        }
        return clicks.size();
    }
}
