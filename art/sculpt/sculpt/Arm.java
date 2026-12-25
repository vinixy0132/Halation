package sculpt;

import sculpt.Shapes.Shape;

/**
 * The spread wing as the game lays it out (Wings.Rig, with the same numbers). Things that lie on it are made in its
 * plane: x to the outside, y down, z to the back, with the shoulder in the middle.
 */
final class Arm {
    private static final double[] FLY = {24, 36, 18, 27, -88};
    private static final int STEPS = 48;
    final double part;
    final double[][] line = new double[STEPS + 1][4];
    /** Shoulder, elbow, wrist and tip. */
    final double[][] joints = new double[4][2];

    Arm(double upper, double fore, double hand, double part, double curve) {
        this.part = part;
        double[] bones = {upper, fore, hand};
        for (int i = 0; i < 3; i++) {
            double a = Math.toRadians(FLY[i]);
            joints[i + 1][0] = joints[i][0] + Math.cos(a) * bones[i] * 32;
            joints[i + 1][1] = joints[i][1] - Math.sin(a) * bones[i] * 32;
        }
        for (int i = 0; i <= STEPS; i++) {
            double f = (double) i / STEPS;
            double s = f < part ? f / part * 2 : 2 + (f - part) / (1 - part);
            for (int k = -1; k <= 1; k++) {
                double at = Shapes.clamp(s + k * 0.22, 0, 3);
                int j = Math.min(2, (int) at);
                line[i][0] += Shapes.mix(joints[j][0], joints[j + 1][0], at - j) / 3;
                line[i][1] += Shapes.mix(joints[j][1], joints[j + 1][1], at - j) / 3;
            }
            double a = Math.toRadians(FLY[4] + (FLY[3] - FLY[4]) * Math.pow(f, curve));
            line[i][2] = Math.cos(a);
            line[i][3] = -Math.sin(a);
        }
    }

    /** The place on the arm (x, y) and the direction of the feathers there. */
    double[] root(double f) {
        double at = Shapes.clamp(f, 0, 1) * STEPS;
        int i = Math.min(STEPS - 1, (int) at);
        double[] out = new double[4];
        for (int k = 0; k < 4; k++) {
            out[k] = Shapes.mix(line[i][k], line[i + 1][k], at - i);
        }
        return out;
    }

    /** A chain of points along the arm for Shapes.along: moved by off across the feathers' roots, with a radius at both ends. */
    double[][] chain(double from, double to, double off, double z, double r0, double r1, int n) {
        double[][] p = new double[n + 1][];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double[] r = root(from + (to - from) * t);
            p[i] = new double[] {r[0] + r[2] * off, r[1] + r[3] * off, z, r0 + (r1 - r0) * t};
        }
        return p;
    }

    interface Local {
        double at(double u, double v, double z);
    }

    /** Puts a shape that hangs down from the origin at a place on the arm. */
    static Shape hung(double[] r, double from, Local shape) {
        double x0 = r[0] + r[2] * from;
        double y0 = r[1] + r[3] * from;
        return (x, y, z) -> {
            double dx = x - x0;
            double dy = y - y0;
            return shape.at(dx * r[3] - dy * r[2], dx * r[2] + dy * r[3], z);
        };
    }

    static double[] local(double[] r, double from, double x, double y) {
        double dx = x - r[0] - r[2] * from;
        double dy = y - r[1] - r[3] * from;
        return new double[] {dx * r[3] - dy * r[2], dx * r[2] + dy * r[3]};
    }
}
