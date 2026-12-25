package com.vinixy.vista.core;

import com.vinixy.vista.core.KnifeMesh.Stuff;
import java.util.Arrays;

/** Builds the knives. One unit is about a hundredth of an item. */
public final class KnifeModel {
    /** Half the distance between the two hinges of the butterfly knife. */
    static final double PIN = 5.4;
    static final double RING_X = 5.4;
    static final double RING_Y = -58;

    private static final KnifeMesh[] MESHES = new KnifeMesh[Knife.values().length];
    private static final double[][] BOUNDS = new double[MESHES.length][];

    // The butterfly knife's blade: at each y how far its edge and its back are from the middle.
    private static final double[][] EDGE = {{-5, -5.6}, {-3, -7.6}, {0, -8.6}, {8, -8.6}, {10.5, -6.9}, {13, -8.7}, {24, -9.2},
        {38, -9}, {48, -7}, {56, -3.4}, {61, 0.6}, {63, 2.6}};
    private static final double[][] BACK = {{-5, 5.6}, {-3, 7.6}, {0, 8.6}, {8, 8.6}, {13, 7.4}, {24, 6.6}, {34, 7.2},
        {37, 7.4}, {44, 5.6}, {52, 4.2}, {59, 3.4}, {63, 2.8}};

    private static final double CLAW = 66;

    private KnifeModel() {
    }

    public static KnifeMesh of(Knife knife) {
        KnifeMesh known = MESHES[knife.ordinal()];
        if (known == null) {
            known = switch (knife) {
                case BUTTERFLY -> butterfly();
                case KARAMBIT -> karambit();
                case NONE -> new KnifeMesh(0);
                default -> KnifeShapes.build(knife);
            };
            MESHES[knife.ordinal()] = known.done();
        }
        return known;
    }

    /** From where to where the painted blade reaches along the knife, as if it was straight. */
    static double[] reach(Knife knife) {
        return switch (knife) {
            case KARAMBIT -> new double[] {-2, CLAW};
            case BUTTERFLY, NONE -> new double[] {-5, 63};
            default -> KnifeShapes.reach(knife);
        };
    }

    /** The sides of the straightened blade at a place along it. */
    static double[] sides(Knife knife, double y) {
        if (knife == Knife.KARAMBIT) {
            double w = clawWidth(Math.clamp(y / CLAW, 0, 1));
            return new double[] {-w, w};
        }
        return knife == Knife.BUTTERFLY ? new double[] {curve(EDGE, y), curve(BACK, y)} : KnifeShapes.sides(knife, y);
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

    // ---- Butterfly knife

    private static KnifeMesh butterfly() {
        KnifeMesh mesh = new KnifeMesh(3);
        handle(mesh, 0, PIN, false);
        blade(mesh);
        handle(mesh, 2, -PIN, true);
        return mesh;
    }

    private static void blade(KnifeMesh mesh) {
        mesh.bar(1, steps(-5, 12, 14), y -> cut(y, 1), null, 1, true, Stuff.BLADE);
        Stuff[] stuff = new Stuff[18];
        Arrays.fill(stuff, Stuff.BLADE);
        stuff[0] = Stuff.EDGE;
        stuff[16] = Stuff.EDGE;
        mesh.bar(1, joined(steps(12, 40, 22), steps(41, 63, 20)), y -> cut(y, Math.clamp((15 - y) / 3, 0, 1)), null, 1,
                false, stuff);
    }

    /** The blade cut through at y. blunt is 1 where it is not ground to an edge. */
    private static double[][] cut(double y, double blunt) {
        double e = curve(EDGE, y);
        double b = curve(BACK, y);
        double t = 1.3 * (1 - 0.75 * soft((y - 38) / 25));
        double groove = 0.5 * soft((y - 15) / 1.6) * soft((35 - y) / 1.6);
        double clip = soft((y - 36) / 5);
        double[][] half = {{0, t * blunt}, {0.17, t * (0.3 + 0.7 * blunt)}, {0.5, t}, {0.62, t}, {0.665, t * (1 - groove)},
            {0.795, t * (1 - groove)}, {0.84, t}, {0.95 - 0.22 * clip, t}, {1, t * (0.6 - 0.45 * clip)}};
        return mirrored(half, w -> new double[] {e + (b - e) * w, y});
    }

    interface Across {
        double[] at(double w);
    }

    /** Turns the points of one side, each across and up, into a closed ring. */
    static double[][] mirrored(double[][] half, Across across) {
        double[][] out = new double[half.length * 2][];
        for (int i = 0; i < half.length; i++) {
            double[] p = across.at(half[i][0]);
            out[i] = new double[] {p[0], p[1], half[i][1]};
            out[out.length - 1 - i] = new double[] {p[0], p[1], -half[i][1]};
        }
        return out;
    }

    /** How far a handle reaches to each side at y, seen from its hinge. */
    private static double handleHalf(double y) {
        double end = -y < 65 ? 1 : Math.sqrt(Math.max(0, 1 - Math.pow((-y - 65) / 4, 2)));
        double start = y < 0 ? 1 : Math.sqrt(Math.max(0, 1 - Math.pow(y / 4.8, 2)));
        double body = 4.75 + 0.35 * Math.cos((y + 8) / 60 * Math.PI * 2) + 0.35 * soft((-y - 50) / 12);
        return Math.max(0.25, body * end * start);
    }

    /** Half the width of the long holes in the handles. */
    private static double hole(double y) {
        for (double from = -9; from > -50; from -= 17) {
            double r = 2.45;
            double middle = from - 6.8;
            double off = Math.abs(y - middle);
            double straight = 6.8 - r;
            if (off < straight + r) {
                return off < straight ? r : Math.sqrt(Math.max(0, r * r - (off - straight) * (off - straight)));
            }
        }
        return 0;
    }

    private static void handle(KnifeMesh mesh, int joint, double x, boolean latch) {
        double[] places = new double[121];
        for (int i = 0; i <= 120; i++) {
            places[i] = i / 120.0;
        }
        for (int face = -1; face <= 1; face += 2) {
            for (int side = -1; side <= 1; side += 2) {
                double f = face;
                double g = side;
                mesh.bar(joint, places, s -> {
                    double y = 4.75 - 73.7 * s;
                    double o = handleHalf(y);
                    double h = Math.min(hole(y), o - 0.1);
                    double c = Math.min(0.9, o * 0.4);
                    double d = Math.min(h, 0.45);
                    return new double[][] {{x + g * o, y, f * 1.95}, {x + g * o, y, f * 3.1}, {x + g * (o - c), y, f * 3.8},
                        {x + g * (h + d), y, f * 3.8}, {x + g * h, y, f * (3.8 - d)}, {x + g * h, y, f * 1.95}};
                }, null, 1, false, Stuff.METAL);
                // A coloured layer lies under the metal and looks out of the holes.
                mesh.bar(joint, places, s -> {
                    double y = 4.3 - 72.8 * s;
                    double o = Math.max(0.2, handleHalf(y) - 0.45);
                    double h = Math.clamp(hole(y) - 0.95, 0, o - 0.1);
                    return new double[][] {{x + g * o, y, f * 1.45}, {x + g * o, y, f * 2.2}, {x + g * h, y, f * 2.2},
                        {x + g * h, y, f * 1.45}};
                }, null, 0.95, false, Stuff.ACCENT);
            }
        }
        // The block that keeps both sides apart, and the screws.
        mesh.bar(joint, steps(-68.4, -59.5, 10), y -> box(x, y, handleHalf(y) - 0.3, 1.7), null, 0.7, true, Stuff.GRIP);
        screw(mesh, joint, x, 0, 2.5, 4.35);
        screw(mesh, joint, x, -63, 1.7, 4.1);
        if (latch) {
            mesh.bar(joint, steps(-73, -67.5, 5), y -> box(x + 2.2 - (y + 73) * 0.12, y, 1.5, 1.2), null, 0.95, true,
                    Stuff.METAL);
            mesh.bar(joint, steps(-75.4, -73, 4), y -> box(x + 2.8, y, y < -75 || y > -73.3 ? 3.2 : 3.8, 2.3), null, 1, true,
                    Stuff.METAL);
        }
    }

    private static double[][] box(double x, double y, double half, double z) {
        double c = Math.min(0.5, half * 0.3);
        return new double[][] {{x - half, y, z - c}, {x - half + c, y, z}, {x + half - c, y, z}, {x + half, y, z - c},
            {x + half, y, c - z}, {x + half - c, y, -z}, {x - half + c, y, -z}, {x - half, y, c - z}};
    }

    /** A round head on both sides with a sunken middle. */
    static void screw(KnifeMesh mesh, int joint, double x, double y, double r, double z) {
        int sides = 14;
        for (int face = -1; face <= 1; face += 2) {
            double[][] line = {{r, 0.55 * z}, {r, z - 0.35}, {r - 0.4, z}, {r * 0.55, z}, {r * 0.45, z - 0.5}, {0.02, z - 0.5}};
            double f = face;
            mesh.bar(joint, steps(0, line.length - 1, line.length - 1), s -> {
                double[] p = line[(int) Math.round(s)];
                double[][] ring = new double[sides][];
                for (int k = 0; k < sides; k++) {
                    double a = Math.PI * 2 * k / sides;
                    ring[k] = new double[] {x + p[0] * Math.cos(a), y + p[0] * Math.sin(a), f * p[1]};
                }
                return ring;
            }, null, 1, false, Stuff.METAL);
        }
    }

    // ---- Karambit

    private static double clawWidth(double s) {
        return 8.6 * Math.pow(1 - s, 0.62) * (1 + 0.16 * Math.sin(Math.PI * Math.min(1, s * 1.5))) + 0.05;
    }

    /** The middle line of the claw at s from 0 to 1: x, y and the direction in which it runs. */
    private static double[] claw(double s) {
        double x = 0;
        double y = 0;
        int n = 60;
        double turn = 0;
        for (int i = 0; i < n; i++) {
            double t = s * (i + 0.5) / n;
            turn = clawTurn(t);
            x -= Math.sin(turn) * CLAW * s / n;
            y += Math.cos(turn) * CLAW * s / n;
        }
        return new double[] {x, y, clawTurn(s)};
    }

    private static double clawTurn(double s) {
        return Math.toRadians(-8 + 116 * Math.pow(s, 1.12));
    }

    private static double[][] clawCut(double s, double blunt) {
        double[] c = claw(s);
        double w = clawWidth(s);
        double nx = -Math.cos(c[2]);
        double ny = -Math.sin(c[2]);
        double t = 1.6 * (1 - 0.8 * soft((s - 0.35) / 0.65));
        double back = soft((s - 0.3) / 0.12);
        double groove = 0.45 * soft((s - 0.12) / 0.03) * soft((0.52 - s) / 0.05);
        double[][] half = {{0, t * blunt}, {0.2, t * (0.3 + 0.7 * blunt)}, {0.56, t}, {0.64, t}, {0.68, t * (1 - groove)},
            {0.78, t * (1 - groove)}, {0.82, t}, {0.94 - 0.14 * back, t}, {1, t * (0.7 - 0.5 * back)}};
        return mirrored(half, v -> new double[] {c[0] + nx * w * (1 - 2 * v), c[1] + ny * w * (1 - 2 * v)});
    }

    private static final double[] ACROSS = {0, 0.2, 0.56, 0.64, 0.68, 0.78, 0.82, 0.9, 1};

    private static double[] clawFlat(double s, int k) {
        double w = clawWidth(s);
        return new double[] {w * (2 * ACROSS[k < 9 ? k : 17 - k] - 1), s * CLAW};
    }

    /** The middle of the handle at y from 0 down to the ring. */
    static double gripMiddle(double y) {
        double t = Math.clamp(-y / 50, 0, 1.2);
        return 1.2 * Math.sin(t * Math.PI) * -1 + 5.4 * t * t;
    }

    private static double gripFront(double y) {
        // Room for three fingers, with a point between them.
        double t = Math.clamp((-y - 3) / 42, 0, 1);
        return gripMiddle(y) - 8.4 + 2.1 * Math.abs(Math.sin(t * Math.PI * 3)) + 1.6 * soft((-y - 38) / 10);
    }

    private static double gripBack(double y) {
        return gripMiddle(y) + 7.8 - 1.3 * soft((-y - 6) / 14) + 0.6 * soft((-y - 26) / 12) - 1.6 * soft((-y - 40) / 9);
    }

    private static KnifeMesh karambit() {
        KnifeMesh mesh = new KnifeMesh(1);
        Stuff[] stuff = new Stuff[18];
        Arrays.fill(stuff, Stuff.BLADE);
        stuff[0] = Stuff.EDGE;
        stuff[16] = Stuff.EDGE;
        mesh.bar(0, steps(-0.03, 0.09, 4), s -> clawCut(Math.max(s, 0), 1), (s, k, p) -> clawFlat(Math.max(0, s), k), 1, true,
                Stuff.BLADE);
        mesh.bar(0, steps(0.09, 1, 54), s -> clawCut(s, Math.clamp((0.13 - s) / 0.04, 0, 1)), (s, k, p) -> clawFlat(s, k), 1,
                false, stuff);
        // The steel goes on through the handle, a little wider than the grip on it.
        mesh.bar(0, steps(0, 1, 60), s -> {
            double y = 2.5 - 53 * s;
            return bar(gripFront(y) - 0.25, gripBack(y) + 0.25, y, 1.7, 0.4);
        }, null, 1, true, Stuff.METAL);
        for (int face = -1; face <= 1; face += 2) {
            double f = face;
            mesh.bar(0, steps(0, 1, 64), s -> {
                double y = -1.5 - 46.5 * s;
                double round = Math.sqrt(Math.max(0.0, 1 - Math.pow(Math.max(0, Math.abs(2 * s - 1) - 0.93) / 0.07, 2)));
                double a = gripFront(y) + 0.5 + (1 - round) * 2.5;
                double b = gripBack(y) - 0.5 - (1 - round) * 2.5;
                double z = 4.6 - 0.5 * soft((s - 0.6) / 0.4);
                return new double[][] {{a, y, f * 1.6}, {a, y, f * (z - 1.9)}, {a + 1, y, f * (z - 0.8)},
                    {a + 2.6, y, f * z}, {b - 2.6, y, f * z}, {b - 1, y, f * (z - 0.8)}, {b, y, f * (z - 1.9)},
                    {b, y, f * 1.6}};
            }, null, 1, true, Stuff.GRIP);
        }
        for (double y : new double[] {-7, -24, -41}) {
            screw(mesh, 0, gripMiddle(y), y, 1.9, 5 - (y < -40 ? 0.5 : 0));
        }
        ring(mesh);
        return mesh;
    }

    private static double[][] bar(double a, double b, double y, double z, double c) {
        return new double[][] {{a, y, z - c}, {a + c, y, z}, {b - c, y, z}, {b, y, z - c}, {b, y, c - z}, {b - c, y, -z},
            {a + c, y, -z}, {a, y, c - z}};
    }

    /** The ring for the finger at the end of the handle. */
    private static void ring(KnifeMesh mesh) {
        double[][] cut = {{6.4, -1.2}, {6.4, 1.2}, {7.1, 2}, {9.4, 2}, {10.2, 1.2}, {10.2, -1.2}, {9.4, -2}, {7.1, -2}};
        mesh.bar(0, steps(0, 1, 40), s -> {
            double a = Math.PI * 2 * s;
            double[][] out = new double[cut.length][];
            for (int k = 0; k < out.length; k++) {
                out[k] = new double[] {RING_X + cut[k][0] * Math.cos(a), RING_Y + cut[k][0] * Math.sin(a), cut[k][1]};
            }
            return out;
        }, null, 1, false, Stuff.METAL);
    }

    // ---- Help with numbers

    static double[] steps(double from, double to, int count) {
        double[] out = new double[count + 1];
        for (int i = 0; i <= count; i++) {
            out[i] = from + (to - from) * i / count;
        }
        return out;
    }

    private static double[] joined(double[] a, double[] b) {
        double[] out = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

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
    public static double[] bounds(Knife knife) {
        return BOUNDS[knife.ordinal()] == null ? BOUNDS[knife.ordinal()] = measured(knife) : BOUNDS[knife.ordinal()];
    }

    private static double[] measured(Knife knife) {
        double[] out = {1e9, 1e9, 1e9, -1e9, -1e9, -1e9};
        for (int j = 0; j < knife.joints; j++) {
            float[] all = of(knife).part(j);
            for (int i = 0; i < all.length; i++) {
                int axis = i % KnifeMesh.STRIDE;
                if (axis < 3) {
                    out[axis] = Math.min(out[axis], all[i]);
                    out[axis + 3] = Math.max(out[axis + 3], all[i]);
                }
            }
        }
        return out;
    }
}
