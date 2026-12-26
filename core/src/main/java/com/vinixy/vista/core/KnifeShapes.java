package com.vinixy.vista.core;

/**
 * The outlines of the straight blades, on which the patterns are painted: at each y how far the edge and the back are from
 * the middle. The same numbers are in art/blender/knives.py, which makes the blades.
 */
final class KnifeShapes {
    /** The middle of the kunai's ring. */
    static final double LOOP_Y = -57;
    /** The middle of the push dagger's handle. */
    static final double FIST_Y = -20;

    private record Outline(double[][] edge, double[][] back) {
    }

    private static final Outline BUTTERFLY = new Outline(
            new double[][] {{-5, -5.6}, {-3, -7.6}, {0, -8.6}, {8, -8.6}, {10.5, -6.9}, {13, -8.7}, {24, -9.2}, {38, -9}, {48, -7},
                {56, -3.4}, {61, 0.6}, {63, 2.6}},
            new double[][] {{-5, 5.6}, {-3, 7.6}, {0, 8.6}, {8, 8.6}, {13, 7.4}, {24, 6.6}, {34, 7.2}, {37, 7.4}, {44, 5.6},
                {52, 4.2}, {59, 3.4}, {63, 2.8}});
    private static final Outline BAYONET = new Outline(
            new double[][] {{-3, -7.4}, {0, -8.4}, {8, -8.4}, {40, -8.4}, {54, -7.4}, {65, -4.2}, {74, 0.8}, {78, 3.2}},
            new double[][] {{-3, 6.6}, {0, 7.6}, {8, 7.6}, {40, 7.6}, {46, 7.5}, {53, 5.2}, {62, 3.4}, {70, 3}, {78, 3.5}});
    private static final Outline FLIP = new Outline(
            new double[][] {{-5, -4.6}, {-2, -6.4}, {5, -6.4}, {8, -5}, {10.5, -7}, {28, -7.8}, {40, -7}, {50, -3.4},
                {57, 1.6}, {62, 6.6}},
            new double[][] {{-5, 4.6}, {-2, 6.4}, {8, 6.6}, {18, 5.4}, {34, 4.4}, {46, 4.6}, {55, 6}, {62, 7}});
    private static final Outline HUNTING = new Outline(
            new double[][] {{-3, -7.6}, {0, -8.8}, {7, -8.8}, {10, -7.2}, {13.5, -10.4}, {34, -12}, {50, -11.4}, {62, -7.6},
                {72, -0.8}, {78, 5}},
            new double[][] {{-3, 8}, {0, 9}, {40, 9}, {52, 8.8}, {62, 7.6}, {71, 5.8}, {78, 5.4}});
    private static final Outline KUNAI = new Outline(
            new double[][] {{0, -3.2}, {3, -4}, {7, -8.4}, {13, -12}, {20, -12}, {40, -7.4}, {58, -2.4}, {66, -0.1}},
            new double[][] {{0, 3.2}, {3, 4}, {7, 8.4}, {13, 12}, {20, 12}, {40, 7.4}, {58, 2.4}, {66, 0.1}});
    private static final Outline DAGGER = new Outline(
            new double[][] {{0, -6}, {3, -9}, {7, -10.6}, {24, -10.2}, {38, -7.6}, {50, -3.4}, {58, -0.1}},
            new double[][] {{0, 6}, {3, 9}, {7, 10.6}, {24, 10.2}, {38, 7.6}, {50, 3.4}, {58, 0.1}});

    private KnifeShapes() {
    }

    private static Outline outline(Knife knife) {
        return switch (knife) {
            case BUTTERFLY -> BUTTERFLY;
            case BAYONET -> BAYONET;
            case FLIP -> FLIP;
            case HUNTING -> HUNTING;
            case KUNAI -> KUNAI;
            case DAGGERS -> DAGGER;
            default -> throw new IllegalArgumentException(knife.title);
        };
    }

    static double[] reach(Knife knife) {
        double[][] edge = outline(knife).edge;
        return new double[] {edge[0][0], edge[edge.length - 1][0]};
    }

    static double[] sides(Knife knife, double y) {
        Outline o = outline(knife);
        return new double[] {KnifeModel.curve(o.edge, y), KnifeModel.curve(o.back, y)};
    }
}
