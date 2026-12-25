package com.vinixy.vista.core;

/** Joints hanging one after the other, pulled by gravity and wind. Used for everything that swings. */
final class Chain {
    final int joints;
    final double[][] now;
    final double[][] before;
    private final double[][] drawn;
    private final double[][] rest;
    private final double link;
    private final double stiffness;
    private final double gravity;
    private final double drag;
    /** Joints never go closer to the body than this. */
    private final double wall;

    /** rest is the shape it returns to, starting at the joint that is held. stiffness 0 hangs freely. */
    Chain(double[][] rest, double stiffness, double gravity, double drag, double wall) {
        this.rest = rest;
        this.stiffness = stiffness;
        this.gravity = gravity;
        this.drag = drag;
        this.wall = wall;
        joints = rest.length;
        now = copy(rest);
        before = copy(rest);
        drawn = copy(rest);
        link = distance(rest[0], rest[1]);
    }

    /** One game tick. The wind is in blocks per tick, as felt by the player. */
    void tick(double windX, double windY, double windZ) {
        for (int i = 1; i < joints; i++) {
            double t = (double) i / (joints - 1);
            double[] p = now[i];
            double[] old = before[i];
            double[] wind = {windX, windY, windZ};
            for (int k = 0; k < 3; k++) {
                double speed = p[k] - old[k];
                old[k] = p[k];
                // y points down in the model, so gravity adds to it.
                p[k] += speed * (1 - drag) + (wind[k] - speed) * 0.16 * (0.4 + 0.6 * t) + (k == 1 ? gravity : 0)
                        + (rest[i][k] - p[k]) * stiffness * (1.25 - 0.75 * t);
            }
        }
        for (int round = 0; round < 6; round++) {
            for (int i = 1; i < joints; i++) {
                double[] a = now[i - 1];
                double[] b = now[i];
                double d = Math.max(1e-6, distance(a, b));
                double off = (d - link) / d * (i == 1 ? 1 : 0.5);
                for (int k = 0; k < 3; k++) {
                    double move = (b[k] - a[k]) * off;
                    b[k] -= move;
                    if (i > 1) {
                        a[k] += move;
                    }
                }
                b[2] = Math.max(b[2], wall);
            }
        }
        for (int i = 1; i < joints; i++) {
            settle(now[i - 1], now[i]);
        }
    }

    /** Relaxing alone leaves a long chain stretched in strong wind, so the lengths are set once more from the held end. */
    private void settle(double[] a, double[] b) {
        double scale = link / Math.max(1e-6, distance(a, b));
        for (int k = 0; k < 3; k++) {
            b[k] = a[k] + (b[k] - a[k]) * scale;
        }
        if (b[2] < wall) {
            b[2] = wall;
            double flat = Math.sqrt(Math.max(0, link * link - (wall - a[2]) * (wall - a[2])));
            double now = Math.max(1e-6, Math.hypot(b[0] - a[0], b[1] - a[1]));
            b[0] = a[0] + (b[0] - a[0]) * flat / now;
            b[1] = a[1] + (b[1] - a[1]) * flat / now;
        }
    }

    /** Positions between two ticks. */
    double[][] at(double part) {
        for (int i = 0; i < joints; i++) {
            for (int k = 0; k < 3; k++) {
                drawn[i][k] = before[i][k] + (now[i][k] - before[i][k]) * part;
            }
        }
        return drawn;
    }

    private static double[][] copy(double[][] from) {
        double[][] out = new double[from.length][];
        for (int i = 0; i < out.length; i++) {
            out[i] = from[i].clone();
        }
        return out;
    }

    private static double distance(double[] a, double[] b) {
        double x = a[0] - b[0];
        double y = a[1] - b[1];
        double z = a[2] - b[2];
        return Math.sqrt(x * x + y * y + z * z);
    }
}
