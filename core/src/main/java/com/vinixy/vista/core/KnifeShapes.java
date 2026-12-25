package com.vinixy.vista.core;

import static com.vinixy.vista.core.KnifeModel.curve;
import static com.vinixy.vista.core.KnifeModel.soft;
import static com.vinixy.vista.core.KnifeModel.steps;

import com.vinixy.vista.core.KnifeMesh.Stuff;
import java.util.Arrays;

/** The knives with straight blades: bayonet, flip knife, hunting knife, kunai and push daggers. */
final class KnifeShapes {
    /** The middle of the kunai's ring. */
    static final double LOOP_Y = -57;
    /** The middle of the push dagger's handle. */
    static final double FIST_Y = -20;

    /**
     * A ground blade: at each y how far its edge and its back are from the middle, half its thickness, where it begins to
     * be sharp and where it ends, the groove along it, and from where on the back is ground too. twin blades have two edges.
     */
    private record Blade(double[][] edge, double[][] back, double thick, double sharp, double tip, double grooveFrom,
                         double grooveTo, double clip, boolean twin) {
        double[][] cut(double y, double blunt) {
            double e = curve(edge, y);
            double b = side(this, y);
            double t = thick * (1 - 0.75 * soft((y - tip * 0.6) / (tip * 0.4)));
            double groove = 0.4 * soft((y - grooveFrom) / 1.6) * soft((grooveTo - y) / 1.6);
            double ground = soft((y - clip) / 5);
            // Both edges rise to a flat ridge in the middle.
            double[][] half = twin ? new double[][] {{0, t * blunt}, {0.13, t * (0.3 + 0.7 * blunt)}, {0.34, t}, {0.44, t},
                {0.47, t * (1 - groove)}, {0.53, t * (1 - groove)}, {0.56, t}, {0.66, t}, {0.87, t * (0.3 + 0.7 * blunt)},
                {1, t * blunt}}
                    : new double[][] {{0, t * blunt}, {0.19, t * (0.3 + 0.7 * blunt)}, {0.5, t}, {0.62, t},
                        {0.665, t * (1 - groove)}, {0.795, t * (1 - groove)}, {0.84, t}, {0.95 - 0.22 * ground, t},
                        {1, t * (0.6 - 0.45 * ground)}};
            return KnifeModel.mirrored(half, w -> new double[] {e + (b - e) * w, y});
        }

        void build(KnifeMesh mesh, int joint) {
            double from = edge[0][0];
            mesh.bar(joint, steps(from, sharp, 12), y -> cut(y, 1), null, 1, true, Stuff.BLADE);
            Stuff[] stuff = new Stuff[twin ? 20 : 18];
            Arrays.fill(stuff, Stuff.BLADE);
            for (int k : twin ? new int[] {0, 8, 10, 18} : new int[] {0, 16}) {
                stuff[k] = Stuff.EDGE;
            }
            mesh.bar(joint, steps(sharp, tip, 72), y -> cut(y, Math.clamp((sharp + 3 - y) / 3, 0, 1)), null, 1, false, stuff);
        }
    }

    private static final Blade BAYONET = new Blade(
            new double[][] {{-3, -7.4}, {0, -8.4}, {8, -8.4}, {40, -8.4}, {54, -7.4}, {65, -4.2}, {74, 0.8}, {78, 3.2}},
            new double[][] {{-3, 6.6}, {0, 7.6}, {8, 7.6}, {40, 7.6}, {46, 7.5}, {53, 5.2}, {62, 3.4}, {70, 3}, {78, 3.5}},
            1.5, 9, 78, 13, 46, 44, false);
    private static final Blade FLIP = new Blade(
            new double[][] {{-5, -4.6}, {-2, -6.4}, {5, -6.4}, {8, -5}, {10.5, -7}, {28, -7.8}, {40, -7}, {50, -3.4},
                {57, 1.6}, {62, 6.6}},
            new double[][] {{-5, 4.6}, {-2, 6.4}, {8, 6.6}, {18, 5.4}, {34, 4.4}, {46, 4.6}, {55, 6}, {62, 7}},
            1.15, 10, 62, 14, 40, 36, false);
    private static final Blade HUNTING = new Blade(
            new double[][] {{-3, -7.6}, {0, -8.8}, {7, -8.8}, {10, -7.2}, {13.5, -10.4}, {34, -12}, {50, -11.4}, {62, -7.6},
                {72, -0.8}, {78, 5}},
            new double[][] {{-3, 8}, {0, 9}, {40, 9}, {52, 8.8}, {62, 7.6}, {71, 5.8}, {78, 5.4}},
            1.7, 12, 78, 41, 56, 48, false);
    private static final Blade KUNAI = new Blade(
            new double[][] {{0, -3.2}, {3, -4}, {7, -8.4}, {13, -12}, {20, -12}, {40, -7.4}, {58, -2.4}, {66, -0.1}},
            new double[][] {{0, 3.2}, {3, 4}, {7, 8.4}, {13, 12}, {20, 12}, {40, 7.4}, {58, 2.4}, {66, 0.1}},
            2.3, 7, 66, 99, 99, 99, true);
    private static final Blade DAGGER = new Blade(
            new double[][] {{0, -6}, {3, -9}, {7, -10.6}, {24, -10.2}, {38, -7.6}, {50, -3.4}, {58, -0.1}},
            new double[][] {{0, 6}, {3, 9}, {7, 10.6}, {24, 10.2}, {38, 7.6}, {50, 3.4}, {58, 0.1}},
            1.9, 5, 58, 8, 40, 99, true);

    private KnifeShapes() {
    }

    private static Blade blade(Knife knife) {
        return switch (knife) {
            case BAYONET -> BAYONET;
            case FLIP -> FLIP;
            case HUNTING -> HUNTING;
            case KUNAI -> KUNAI;
            case DAGGERS -> DAGGER;
            default -> throw new IllegalArgumentException(knife.title);
        };
    }

    static double[] reach(Knife knife) {
        Blade b = blade(knife);
        return new double[] {b.edge[0][0], b.tip};
    }

    static double[] sides(Knife knife, double y) {
        Blade b = blade(knife);
        return new double[] {curve(b.edge, y), curve(b.back, y)};
    }

    /** The back with the teeth of the hunting knife. */
    private static double side(Blade b, double y) {
        double back = curve(b.back, y);
        if (b == HUNTING && y > 14 && y < 38) {
            double t = (y - 14) / 4 % 1;
            back -= 2.3 * (t < 0.62 ? t / 0.62 : (1 - t) / 0.38);
        }
        return back;
    }

    static KnifeMesh build(Knife knife) {
        KnifeMesh mesh = new KnifeMesh(knife.joints);
        blade(knife).build(mesh, knife == Knife.FLIP ? 1 : 0);
        switch (knife) {
            case BAYONET -> bayonet(mesh);
            case FLIP -> flip(mesh);
            case HUNTING -> hunting(mesh);
            case KUNAI -> kunai(mesh);
            default -> dagger(mesh);
        }
        return mesh;
    }

    // ---- Handles

    private static void bayonet(KnifeMesh mesh) {
        // The guard with the ring that goes around a barrel.
        block(mesh, -11.5, 12, -5.6, -2, 4.4);
        double[][] cut = {{5.2, -1.9}, {5.9, -2.6}, {7.6, -2.6}, {8.3, -1.9}, {8.3, 1.9}, {7.6, 2.6}, {5.9, 2.6}, {5.2, 1.9}};
        mesh.round(0, steps(0, 1, 32), s -> {
            double a = Math.PI * 2 * s;
            double[][] out = new double[cut.length][];
            for (int k = 0; k < out.length; k++) {
                out[k] = new double[] {18.6 + cut[k][0] * Math.cos(a), -3.8 + cut[k][1], cut[k][0] * Math.sin(a)};
            }
            return out;
        }, Stuff.METAL, false);
        // Rubber with ribs that are thicker where the hand ends.
        mesh.round(0, steps(0, 1, 110), s -> {
            double y = -5.4 - 43 * s;
            double rib = y < -9 && y > -45 ? 0.55 * Math.pow(Math.abs(Math.sin((y + 9) / 3.6 * Math.PI)), 0.6) : 0.3;
            double swell = 0.7 * Math.sin(Math.PI * s) + 0.9 * soft((s - 0.8) / 0.2) + 0.5 * soft((0.1 - s) / 0.1);
            return oval(-0.4, y, 6.2 + swell + rib, 4.5 + 0.6 * swell + rib);
        }, Stuff.GRIP, true);
        block(mesh, -7.6, 7.4, -51.6, -48.2, 5.4);
        block(mesh, -6.6, 6.4, -58.6, -51.6, 4.6);
        block(mesh, -9.8, 6.9, -61.4, -58.6, 5);
        KnifeModel.screw(mesh, 0, 0, -55, 2.1, 5.2);
        KnifeModel.screw(mesh, 0, -8, -3.8, 1.3, 4.8);
    }

    /** The front of the folding handle, where the blade goes in, and its back. */
    private static double flipFront(double y) {
        return -7.4 + 1.5 * Math.sin(Math.clamp((-y - 8) / 54, 0, 1) * Math.PI) - 1.1 * soft((-y - 54) / 10);
    }

    private static double flipBack(double y) {
        return 7.6 + 1.7 * Math.sin(Math.clamp((-y - 2) / 66, 0, 1) * Math.PI) - 0.6 * soft((-y - 50) / 14);
    }

    /** Rounds both ends of the handle. */
    private static double flipEnd(double y) {
        double a = Math.clamp((y - 0.5) / 5.6, 0, 1);
        double b = Math.clamp((-y - 63) / 6.4, 0, 1);
        return Math.max(0.03, Math.sqrt(Math.max(0, 1 - a * a)) * Math.sqrt(Math.max(0, 1 - b * b)));
    }

    private static void flip(KnifeMesh mesh) {
        for (int face = -1; face <= 1; face += 2) {
            double f = face;
            // Steel inside, a bolster around the hinge, the grip and a bolster at the end.
            slab(mesh, f, 6, -69.3, 0, 1.4, 2.3, Stuff.METAL);
            slab(mesh, f, 6, -14, 0.25, 2.2, 4.1, Stuff.METAL);
            slab(mesh, f, -14.4, -15.6, 0.35, 2.2, 3.9, Stuff.ACCENT);
            slab(mesh, f, -16, -56, 0.25, 2.2, 4.4, Stuff.GRIP);
            slab(mesh, f, -56.4, -57.6, 0.35, 2.2, 3.9, Stuff.ACCENT);
            slab(mesh, f, -58, -69.1, 0.25, 2.2, 4.1, Stuff.METAL);
        }
        // The back is closed, the front open for the edge.
        mesh.bar(0, steps(-66.5, -10, 24), y -> bar(flipBack(y) - 1.6, flipBack(y) - 0.4, y, 1.5), null, 0.85, true, Stuff.ACCENT);
        KnifeModel.screw(mesh, 0, 0, 0, 3.4, 4.9);
        KnifeModel.screw(mesh, 0, 0.8, -20.5, 1.3, 4.8);
        KnifeModel.screw(mesh, 0, 0.8, -51.5, 1.3, 4.8);
        KnifeModel.screw(mesh, 0, 0.5, -63, 1.5, 4.6);
        // A stud for the thumb.
        KnifeModel.screw(mesh, 1, 1.4, 9.5, 1.5, 3);
    }

    private static void slab(KnifeMesh mesh, double f, double from, double to, double in, double low, double high, Stuff stuff) {
        mesh.bar(0, steps(from, to, Math.max(2, (int) (Math.abs(to - from) * 1.2))), y -> {
            double end = flipEnd(y);
            double middle = (flipFront(y) + flipBack(y)) / 2;
            double half = (flipBack(y) - flipFront(y)) / 2 * end - in * end;
            double c = Math.min(high - low > 1.5 ? 1.1 : 0.3, half * 0.4);
            return new double[][] {{middle - half, y, f * low}, {middle - half, y, f * (high - c)},
                {middle - half + c * 1.5, y, f * high}, {middle + half - c * 1.5, y, f * high}, {middle + half, y, f * (high - c)},
                {middle + half, y, f * low}};
        }, null, 1, true, stuff);
    }

    private static void hunting(KnifeMesh mesh) {
        // A guard that bends towards the blade at the fingers.
        mesh.bar(0, steps(-13.5, 11.5, 30), x -> {
            double bend = 3.2 * soft((-x - 7) / 7);
            double end = Math.min(1, Math.min(x + 13.5, 11.5 - x) / 1.5 + 0.45);
            double z = 4.7 * end;
            double c = 0.6;
            return new double[][] {{x, -5.2 + bend, z - c}, {x, -5.2 + bend + c, z}, {x, -2 + bend - c, z}, {x, -2 + bend, z - c},
                {x, -2 + bend, c - z}, {x, -2 + bend - c, -z}, {x, -5.2 + bend + c, -z}, {x, -5.2 + bend, c - z}};
        }, null, 1, true, Stuff.METAL);
        mesh.round(0, steps(-7, -5, 3), y -> oval(0.2, y, 7.1, 5), Stuff.ACCENT, true);
        mesh.round(0, steps(0, 1, 90), s -> {
            double y = -6.8 - 47 * s;
            double front = -6.6 + 1.7 * Math.abs(Math.sin(Math.clamp((s - 0.04) / 0.72, 0, 1) * Math.PI * 3)) - 2.4 * soft((s - 0.76) / 0.2);
            double back = 6.8 + 0.9 * Math.sin(s * Math.PI) - 1.2 * soft((s - 0.7) / 0.3);
            return oval((front + back) / 2, y, (back - front) / 2, 4.7 + 0.5 * Math.sin(s * Math.PI));
        }, Stuff.GRIP, true);
        mesh.round(0, steps(-55.4, -53.4, 3), y -> oval(-1.6, y, 7.4, 5), Stuff.ACCENT, true);
        mesh.round(0, steps(0, 1, 16), s -> {
            double end = Math.sqrt(Math.max(0.0004, 1 - Math.pow(Math.max(0, s - 0.35) / 0.65, 2)));
            return oval(-1.8 - 1.2 * s, -55.2 - 7.6 * s, 7.8 * end, 5.3 * end);
        }, Stuff.METAL, true);
        for (double y : new double[] {-15, -30, -45}) {
            KnifeModel.screw(mesh, 0, 0.5, y, 1.7, 5.6);
        }
    }

    private static void kunai(KnifeMesh mesh) {
        mesh.round(0, steps(0, 1, 8), s -> oval(0, 2.5 - 7 * s, 4.1 + 0.5 * Math.sin(s * Math.PI), 3.6 + 0.5 * Math.sin(s * Math.PI)),
                Stuff.METAL, true);
        // A band wound around the handle.
        mesh.round(0, steps(0, 1, 120), s -> {
            double y = -4.2 - 38 * s;
            return oval(0, y, 3.5 + 0.75 * Math.abs(Math.sin((y + 4.2) / 3.8 * Math.PI)), 3.2 + 0.75
                    * Math.abs(Math.sin((y + 4.2) / 3.8 * Math.PI)));
        }, Stuff.GRIP, true);
        mesh.round(0, steps(0, 1, 6), s -> oval(0, -42 - 4 * s, 4.3, 3.9), Stuff.ACCENT, true);
        double[][] cut = {{6.6, -1.2}, {6.6, 1.2}, {7.4, 2.1}, {9.9, 2.1}, {10.7, 1.2}, {10.7, -1.2}, {9.9, -2.1}, {7.4, -2.1}};
        mesh.round(0, steps(0, 1, 40), s -> {
            double a = Math.PI * 2 * s;
            double[][] out = new double[cut.length][];
            for (int k = 0; k < out.length; k++) {
                out[k] = new double[] {cut[k][0] * Math.cos(a), LOOP_Y + cut[k][0] * Math.sin(a), cut[k][1]};
            }
            return out;
        }, Stuff.METAL, false);
    }

    private static void dagger(KnifeMesh mesh) {
        // The neck between the fingers.
        mesh.bar(0, steps(-18, 1.5, 12), y -> {
            double wide = 4.2 + 3.4 * soft((y + 7) / 7) + 2.4 * soft((-y - 11) / 5);
            return bar(-wide, wide, y, 2.6);
        }, null, 1, true, Stuff.METAL);
        mesh.round(0, steps(0, 1, 80), s -> {
            double x = -20.5 + 41 * s;
            double t = Math.abs(x) / 20.5;
            double finger = 0.7 * Math.abs(Math.cos(x / 10.25 * Math.PI));
            double end = Math.sqrt(Math.max(0.0004, 1 - Math.pow(Math.max(0, t - 0.88) / 0.12, 2) * 0.6));
            return across(x, FIST_Y - 1.2, (4.7 + finger + 1.2 * t * t) * end, (4.2 + finger * 0.7) * end);
        }, Stuff.GRIP, true);
        for (int side = -1; side <= 1; side += 2) {
            double g = side;
            mesh.round(0, steps(0, 1, 8), s -> {
                double end = Math.sqrt(Math.max(0.0004, 1 - Math.pow(Math.max(0, s - 0.4) / 0.6, 2)));
                return across(g * (20 + 4 * s), FIST_Y - 1.2, 5.4 * end, 4.5 * end);
            }, Stuff.METAL, true);
        }
        KnifeModel.screw(mesh, 0, 0, -12, 1.8, 3.4);
    }

    // ---- Cuts

    private static double[][] oval(double x, double y, double wide, double deep) {
        double[][] out = new double[20][];
        for (int k = 0; k < out.length; k++) {
            double a = Math.PI * 2 * k / out.length;
            out[k] = new double[] {x + wide * Math.cos(a), y, deep * Math.sin(a)};
        }
        return out;
    }

    private static double[][] across(double x, double y, double high, double deep) {
        double[][] out = new double[20][];
        for (int k = 0; k < out.length; k++) {
            double a = Math.PI * 2 * k / out.length;
            out[k] = new double[] {x, y + high * Math.cos(a), deep * Math.sin(a)};
        }
        return out;
    }

    private static double[][] bar(double a, double b, double y, double z) {
        double c = 0.5;
        return new double[][] {{a, y, z - c}, {a + c, y, z}, {b - c, y, z}, {b, y, z - c}, {b, y, c - z}, {b - c, y, -z},
            {a + c, y, -z}, {a, y, c - z}};
    }

    /** A steel block with broken edges on all sides. */
    private static void block(KnifeMesh mesh, double left, double right, double low, double high, double z) {
        double c = 0.7;
        mesh.bar(0, new double[] {low, low + c, high - c, high}, y -> {
            double in = y == low || y == high ? c : 0;
            return bar(left + in, right - in, y, z - in);
        }, null, 1, true, Stuff.METAL);
    }
}
