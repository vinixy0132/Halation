package com.vinixy.vista.core;

/** Turns the camera while the player keeps facing the same way. Angles are in degrees the way the game counts them. */
public final class FreeLook {
    private boolean active;
    private boolean wasDown;
    private double yaw;
    private double pitch;

    /** Once a tick. Returns whether looking around is on now. */
    public boolean key(boolean down, boolean toggle, boolean allowed, double playerYaw, double playerPitch) {
        boolean pressed = down && !wasDown;
        wasDown = down;
        boolean wanted = allowed && (toggle ? active != pressed : down);
        if (wanted && !active) {
            yaw = playerYaw;
            pitch = playerPitch;
        }
        active = wanted;
        return active;
    }

    /** Mouse movement, in the units of the game's own turning. */
    public void turn(double x, double y) {
        yaw += x * 0.15;
        pitch = Math.clamp(pitch + y * 0.15, -90, 90);
    }

    public boolean active() {
        return active;
    }

    public double yaw() {
        return yaw;
    }

    public double pitch() {
        return pitch;
    }
}
