package com.vinixy.vista.core;

import com.vinixy.vista.core.KnifeMesh.Piece;
import java.util.List;

/** Puts the knives together from their pieces. One unit is about a hundredth of an item. */
public final class KnifeModel {
    /** Half the distance between the two hinges of the butterfly knife. */
    static final double PIN = 5.4;
    static final double RING_X = 5.4;
    static final double RING_Y = -58;
    /** How long the karambit's blade is along its bend. */
    private static final double CLAW = 66;

    private static final KnifeMesh[] MESHES = new KnifeMesh[Knife.values().length];
    private static final double[][] BOUNDS = new double[MESHES.length][];

    private KnifeModel() {
    }

    /** Skins are painted in the background while the game draws, so two may ask at the same time. */
    public static synchronized KnifeMesh of(Knife knife) {
        KnifeMesh known = MESHES[knife.ordinal()];
        if (known == null) {
            known = new KnifeMesh(knife.joints, pieces(knife));
            MESHES[knife.ordinal()] = known;
        }
        return known;
    }

    private static List<Piece> pieces(Knife knife) {
        return switch (knife) {
            case NONE -> List.of();
            case BUTTERFLY -> List.of(new Piece("butterfly-handle", 0, PIN, 0, false), new Piece("butterfly-blade", 1),
                    new Piece("butterfly-handle", 2, -PIN, 0, true), new Piece("butterfly-latch", 2, -PIN, -69, false));
            case FLIP -> List.of(new Piece("flip-handle", 0), new Piece("flip-blade", 1), new Piece("flip-stud", 1));
            default -> {
                String name = knife.name().toLowerCase(java.util.Locale.ROOT);
                yield List.of(new Piece(name + "-blade", 0), new Piece(name + "-handle", 0));
            }
        };
    }

    /** From where to where the painted blade reaches along the knife, as if it was straight. */
    static double[] reach(Knife knife) {
        return knife == Knife.KARAMBIT ? new double[] {-2, CLAW} : KnifeShapes.reach(knife);
    }

    /** The sides of the straightened blade at a place along it. */
    static double[] sides(Knife knife, double y) {
        if (knife == Knife.KARAMBIT) {
            double w = clawWidth(Math.clamp(y / CLAW, 0, 1));
            return new double[] {-w, w};
        }
        return KnifeShapes.sides(knife, y);
    }

    private static double clawWidth(double s) {
        return 8.6 * Math.pow(1 - s, 0.62) * (1 + 0.16 * Math.sin(Math.PI * Math.min(1, s * 1.5))) + 0.05;
    }

    /**
     * Where the knife lies in the square of an item, tip to the upper right like a sword: scale, and the point of the knife
     * that lies at x and y of the item. In a hand it is held by its handle, as an icon it fills the square.
     */
    public static double[] place(Knife knife, boolean hand, double size) {
        double[] b = bounds(knife);
        return hand ? new double[] {size / (knife == Knife.DAGGERS ? 80 : 104), knife.gripX, knife.gripY, 0.2, 0.2}
                : new double[] {size / 112.0, (b[0] + b[3]) / 2, (b[1] + b[4]) / 2, 0.5, 0.5};
    }

    /**
     * How you hold a knife when you see yourself from outside: how far it is tipped down, out and around its own length in
     * degrees, and its size. Straight ahead only its thin edge and the end of the handle would show from behind.
     */
    public static double[] hold(Knife knife, boolean leftHand) {
        double[] h = switch (knife) {
            // Blade down, the finger in the ring.
            case KARAMBIT -> new double[] {130, -25, 140, 0.85};
            case KUNAI -> new double[] {140, -28, -40, 0.85};
            // Out of the fist, along the arm.
            case DAGGERS -> new double[] {65, -10, 30, 0.68};
            default -> new double[] {-35, -32, -35, 0.78};
        };
        int side = leftHand ? -1 : 1;
        return new double[] {h[0], side * h[1], side * h[2], h[3]};
    }

    /** The middle of the karambit's handle at y from 0 down to the ring. */
    static double gripMiddle(double y) {
        double t = Math.clamp(-y / 50, 0, 1.2);
        return 1.2 * Math.sin(t * Math.PI) * -1 + 5.4 * t * t;
    }

    // ---- Help with numbers

    static double soft(double t) {
        double s = Math.clamp(t, 0, 1);
        return s * s * (3 - 2 * s);
    }

    /** A smooth line through points that are sorted by their first number. */
    static double curve(double[][] p, double at) {
        int i = 0;
        while (i < p.length - 2 && at > p[i + 1][0]) {
            i++;
        }
        double h = p[i + 1][0] - p[i][0];
        double s = Math.clamp((at - p[i][0]) / h, 0, 1);
        double a = slope(p, i) * h;
        double b = slope(p, i + 1) * h;
        return p[i][1] * (1 + 2 * s) * (1 - s) * (1 - s) + a * s * (1 - s) * (1 - s) + p[i + 1][1] * s * s * (3 - 2 * s)
                + b * s * s * (s - 1);
    }

    private static double slope(double[][] p, int i) {
        int a = Math.max(0, i - 1);
        int b = Math.min(p.length - 1, i + 1);
        return (p[b][1] - p[a][1]) / (p[b][0] - p[a][0]);
    }

    /** The corners of the box around the open knife. */
    public static synchronized double[] bounds(Knife knife) {
        return BOUNDS[knife.ordinal()] == null ? BOUNDS[knife.ordinal()] = measured(knife) : BOUNDS[knife.ordinal()];
    }

    private static double[] measured(Knife knife) {
        double[] out = {1e9, 1e9, 1e9, -1e9, -1e9, -1e9};
        for (int j = 0; j < knife.joints; j++) {
            for (float[] all : new float[][] {of(knife).blade(j).all(), of(knife).body(j).all()}) {
                for (int i = 0; i < all.length; i++) {
                    int axis = i % KnifeMesh.STRIDE;
                    if (axis < 3) {
                        out[axis] = Math.min(out[axis], all[i]);
                        out[axis + 3] = Math.max(out[axis + 3], all[i]);
                    }
                }
            }
        }
        return out;
    }
}
