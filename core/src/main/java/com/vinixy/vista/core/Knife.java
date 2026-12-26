package com.vinixy.vista.core;

/** What the sword in your hand looks like. The shapes are models of their own and only seen on your screen. */
public enum Knife {
    NONE("Normal Sword", 0, 0, 0),
    BUTTERFLY("Butterfly Knife", 3, KnifeModel.PIN, -34),
    KARAMBIT("Karambit", 1, 0, -26),
    BAYONET("Bayonet", 1, 0, -28),
    FLIP("Flip Knife", 2, 0, -34),
    HUNTING("Hunting Knife", 1, 0, -30),
    KUNAI("Kunai", 1, 0, -26),
    DAGGERS("Push Daggers", 1, 0, KnifeShapes.FIST_Y);

    public final String title;
    /** Parts that move on their own. */
    public final int joints;
    /** The point that lies in the hand. */
    final double gripX;
    final double gripY;

    Knife(String title, int joints, double gripX, double gripY) {
        this.title = title;
        this.joints = joints;
        this.gripX = gripX;
        this.gripY = gripY;
    }

    /**
     * Where the parts are when the hinges are turned by a and b degrees. Each row belongs to one part and holds the cosine
     * and sine of its turn and where it is moved: x' = c x - s y + tx, y' = s x + c y + ty.
     */
    public double[][] placed(double a, double b) {
        double[][] out = new double[joints][];
        double[] still = {1, 0, 0, 0};
        switch (this) {
            case NONE -> {
            }
            case BUTTERFLY -> {
                // The hand holds one handle, the blade hangs on that and the other handle hangs on the blade.
                out[0] = still;
                out[1] = about(out[0], KnifeModel.PIN, 0, a);
                out[2] = about(out[1], -KnifeModel.PIN, 0, b);
            }
            case FLIP -> {
                // The whole knife turns in the hand by b, and the blade in its handle by a. It is shut at 180.
                out[0] = about(still, 0, -30, b);
                out[1] = about(out[0], 0, 0, a);
            }
            // These go round a finger in their ring.
            case KARAMBIT -> out[0] = about(still, KnifeModel.RING_X, KnifeModel.RING_Y, a);
            // In the air the kunai turns around its middle instead, by b.
            case KUNAI -> out[0] = about(about(still, 0, KnifeShapes.LOOP_Y, a), 0, -4, b);
            // And these over the back of the hand, close to where they are in balance.
            case BAYONET, HUNTING -> out[0] = about(still, 0, -8, a);
            case DAGGERS -> out[0] = about(still, 0, KnifeShapes.FIST_Y, a);
        }
        return out;
    }

    /** The part that carries the plate with the number of kills. */
    public int plateJoint() {
        return this == BUTTERFLY ? 1 : 0;
    }

    /** The middle of the plate, how far it is from the middle of the knife, its length and the height it can have. */
    public double[] plate() {
        return switch (this) {
            case BUTTERFLY -> new double[] {-2.9, 25, 1.42, 19, 6.4};
            case FLIP -> new double[] {0.9, -36, 4.52, 17, 7.4};
            case BAYONET -> new double[] {-3.4, 22, 1.62, 17, 6};
            case HUNTING -> new double[] {-3.4, 27, 1.82, 20, 7};
            case KUNAI -> new double[] {0, 19, 2.42, 15, 7};
            case DAGGERS -> new double[] {0, 17, 2.02, 17, 6.4};
            default -> new double[] {KnifeModel.gripMiddle(-15.5) - 0.2, -15.5, 4.72, 13.4, 7};
        };
    }

    private static double[] about(double[] m, double x, double y, double degrees) {
        double c = Math.cos(Math.toRadians(degrees));
        double s = Math.sin(Math.toRadians(degrees));
        double tx = x - c * x + s * y;
        double ty = y - s * x - c * y;
        return new double[] {m[0] * c - m[1] * s, m[1] * c + m[0] * s, m[0] * tx - m[1] * ty + m[2],
            m[1] * tx + m[0] * ty + m[3]};
    }
}
