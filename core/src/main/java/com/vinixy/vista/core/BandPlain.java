package com.vinixy.vista.core;

import com.vinixy.vista.core.Headgear.Place;

/** The plain cloth headbands: a folded band, a knot at the back and two ends that hang from it. */
final class BandPlain {
    private static final double U = Voxels.UNIT;
    private static final double KNOT_Y = -11.2 * U;
    private static final double KNOT_Z = 10.0 * U;
    private static final int JOINTS = 25;

    private BandPlain() {
    }

    static Piece make(String name, Dye dye, Paper paper) {
        Sculpt band = Sculpt.of("px-band-" + name, dye, paper);
        Tail left = new Tail(Sculpt.of("px-band-" + name + "-left", dye, paper), 1, 0, 19.5 * U);
        Tail right = new Tail(Sculpt.of("px-band-" + name + "-right", dye, paper), -1, 1.9, 15 * U);
        // A little lower at the back, as the knot pulls it down.
        Place worn = new Place(0, 0, 0).pitch(-0.035);
        return (pose, on) -> {
            band.draw(on.solid(), worn);
            left.draw(pose, on.solid());
            right.draw(pose, on.solid());
        };
    }

    /** One end of the cloth. It leaves the knot to its side and then follows its weight and the wind. */
    private static final class Tail {
        private final Sculpt cloth;
        private final int hand;
        private final double late;
        private final double length;
        /** For each joint its place, how far it is turned to the back and to the side, and its twist. */
        private final double[][] joint = new double[JOINTS][6];

        Tail(Sculpt cloth, int hand, double late, double length) {
            this.cloth = cloth;
            this.hand = hand;
            this.late = late;
            this.length = length;
        }

        void draw(Motion.Pose pose, Brush brush) {
            move(pose);
            cloth.draw(brush, this::bend);
        }

        private void move(Motion.Pose pose) {
            double wave = pose.time * 2.1 + pose.run * 8.5 + late;
            double fast = pose.speed * pose.speed;
            double wind = 0.10 + 1.12 * fast + 0.6 * pose.swayZ + 1.3 * pose.fall;
            // The head nods, its cloth still hangs straight down, but never into the neck.
            double hang = Math.clamp(wind - pose.nod, 0.06, 2.2);
            double flutter = 0.07 + 0.36 * pose.speed + 0.12 * pose.air;
            // With the head bent down there is less room to swing before the neck.
            double swing = Math.min(flutter, hang + 0.08);
            double step = length / (JOINTS - 1);
            double x = hand * 0.15 * U;
            double y = KNOT_Y;
            double z = KNOT_Z;
            for (int i = 0; i < JOINTS; i++) {
                double t = (double) i / (JOINTS - 1);
                double stiff = Math.exp(-t * length / (3.2 * U));
                double loose = 1 - stiff;
                double back = hang + (0.95 - hang) * stiff + swing * loose * Math.sin(wave - t * 5.2);
                double side = hand * (0.10 + 0.75 * stiff) + pose.swayX * 1.4 * loose
                        + flutter * 0.45 * loose * Math.sin(wave * 0.73 - t * 3.7 + 1);
                double twist = (0.10 + 0.55 * pose.speed) * loose * Math.sin(wave * 0.61 - t * 2.9 + hand) - hand * 0.25 * stiff;
                double[] j = joint[i];
                j[0] = x;
                j[1] = y;
                j[2] = z;
                j[3] = back;
                j[4] = side;
                j[5] = twist;
                x += step * Math.sin(side);
                y += step * Math.cos(side) * Math.cos(back);
                z += step * Math.cos(side) * Math.sin(back);
            }
        }

        private void bend(double[] p) {
            double at = p[1] / length * (JOINTS - 1);
            int i = Math.clamp((int) Math.floor(at), 0, JOINTS - 2);
            double f = at - i;
            double[] a = joint[i];
            double[] b = joint[i + 1];
            double back = a[3] + (b[3] - a[3]) * f;
            double side = a[4] + (b[4] - a[4]) * f;
            double twist = a[5] + (b[5] - a[5]) * f;
            double wide = p[0] * Math.cos(twist) - p[2] * Math.sin(twist);
            double off = p[0] * Math.sin(twist) + p[2] * Math.cos(twist);
            p[0] = a[0] + (b[0] - a[0]) * f + wide * Math.cos(side);
            p[1] = a[1] + (b[1] - a[1]) * f - wide * Math.sin(side) * Math.cos(back) - off * Math.sin(back);
            p[2] = a[2] + (b[2] - a[2]) * f - wide * Math.sin(side) * Math.sin(back) + off * Math.cos(back);
        }
    }
}
