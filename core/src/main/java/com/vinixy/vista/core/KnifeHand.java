package com.vinixy.vista.core;

import com.vinixy.vista.core.KnifeMesh.Piece;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The hand in a glove that holds a knife, and the sleeve it comes out of. Made in Blender by art/blender/hands.py with its
 * fingers closed around the handle of each knife, and measured like the knife itself.
 */
public final class KnifeHand {
    /** For each stuff: its colour, and how much of the light on it turns white. */
    private static final int[] COLORS = {0, 0x34323D, 0x434050, 0x2F2C36, 0x6A45CC, 0x63616F, 0x27252D};
    private static final double[] GLEAM = {0, 0.62, 0.16, 0.42, 0.3, 0.2, 0.34};

    /** A knife unit in blocks. */
    private static final double UNIT = 0.68 / 104;
    /** Knife units from the wrist to the elbow: the elbow rests up to the first, and no arm gets longer than the second. */
    private static final double EASY = 108;
    private static final double LONGEST = 145;
    /** How soon the elbow follows, and how far to the middle, down and forward it goes. It stays beside the screen. */
    private static final double SOFT = 60;
    private static final double[] ALONG = {0.22, 0.10, 0.26};

    /** How far below the middle of the screen a hand that reaches out may be, at a distance of 1. */
    private static final double LOW = 0.2;
    /** Degrees that a wrist bends easily, and how many more it can be forced to. */
    private static final double BENDS = 75;
    private static final double STIFF = 22;

    /** A picture and the surfaces it lies on, for the right and for the left hand. */
    public final KnifeMesh.Part right;
    public final KnifeMesh.Part left;
    public final int width;
    public final int height;
    private final KnifeMesh.Sheet sheet;

    private KnifeHand(String file, float size) {
        KnifeMesh mesh = new KnifeMesh(1, List.of(new Piece(file, 0)));
        sheet = mesh.body;
        right = mesh.body(0);
        for (int i = 0; i < right.all().length; i++) {
            right.all()[i] *= i % KnifeMesh.STRIDE < 3 ? size : 1;
        }
        left = mirrored(right);
        width = sheet.width;
        height = sheet.height;
    }

    /** Reads the hand of a knife, or without a knife the sleeve. That takes a moment, so it is not for the drawing thread. */
    public static KnifeHand of(Knife knife) {
        // The sleeve is too long for the numbers in a file, so it is only half as large there.
        return knife == Knife.NONE ? new KnifeHand("sleeve", 2)
                : new KnifeHand("hand-" + knife.name().toLowerCase(Locale.ROOT), 1);
    }

    public int[] pixels() {
        int[] out = new int[width * height];
        for (int i = 0; i < out.length; i++) {
            int stuff = sheet.stuff[i];
            double tone = sheet.tone[i] / 127.0;
            double dark = Math.min(1, tone * 2);
            double white = Math.max(0, tone - 0.5) * 2 * GLEAM[stuff];
            int rgb = 0xFF;
            for (int shift = 16; shift >= 0; shift -= 8) {
                double c = (COLORS[stuff] >> shift & 255) * dark;
                rgb = rgb << 8 | (int) Math.round(c + (255 - c) * white);
            }
            out[i] = rgb;
        }
        return out;
    }

    /** Along z, with the corners the other way around so that the outside stays outside. */
    private static KnifeMesh.Part mirrored(KnifeMesh.Part part) {
        float[] all = new float[part.all().length];
        int[] same = new int[part.same().length];
        int[] firsts = new int[part.firsts().length];
        Arrays.fill(firsts, -1);
        for (int i = 0; i < same.length; i++) {
            // The surface is still split between its first and its third corner.
            int from = i / 4 * 4 + (4 - i % 4) % 4;
            System.arraycopy(part.all(), from * KnifeMesh.STRIDE, all, i * KnifeMesh.STRIDE, KnifeMesh.STRIDE);
            for (int z : new int[] {2, 5, 11}) {
                all[i * KnifeMesh.STRIDE + z] *= -1;
            }
            same[i] = part.same()[from];
            if (firsts[same[i]] < 0) {
                firsts[same[i]] = i * KnifeMesh.STRIDE;
            }
        }
        return new KnifeMesh.Part(all, same, firsts);
    }

    /** The middle of the wrist, on the knife. The numbers come from art/blender/hands.py. */
    public static double[] wrist(Knife knife, boolean leftHand) {
        double[] at = switch (knife) {
            case NONE -> new double[3];
            case BUTTERFLY -> new double[] {26.5, -53.5, -5.8};
            case KARAMBIT -> new double[] {26.5, -50.5, -7};
            case BAYONET -> new double[] {26.5, -55.5, -7.2};
            case FLIP -> new double[] {26.5, -53.5, -6.4};
            case HUNTING -> new double[] {26.5, -54.5, -7.2};
            case KUNAI -> new double[] {26.5, -47.5, -5.8};
            case DAGGERS -> new double[] {20, -46.5, 6.8};
        };
        return leftHand ? new double[] {at[0], at[1], -at[2]} : at;
    }

    /** Out of the back of the hand, on the knife. */
    public static double[] back(Knife knife, boolean leftHand) {
        return new double[] {0, 0, knife == Knife.DAGGERS != leftHand ? 1 : -1};
    }

    /**
     * Keeps an arm at a natural length however far a move takes the hand: the elbow comes along, and what is still missing
     * is taken off the reach. All places are in blocks from the eye.
     *
     * @return where the elbow is, and after that how far the hand and the knife are moved
     */
    public static double[] arm(double[] elbow, double[] wrist) {
        double far = distance(elbow, wrist) / UNIT - EASY;
        if (far <= 0) {
            return new double[] {elbow[0], elbow[1], elbow[2], 0, 0, 0};
        }
        double t = 1 - Math.exp(-far / SOFT);
        double[] out = {elbow[0] - Math.signum(elbow[0]) * ALONG[0] * t, elbow[1] - ALONG[1] * t, elbow[2] - ALONG[2] * t,
                0, 0, 0};
        // Seen from the eye a far hand is low on the screen, and an attack should not happen below it.
        double[] to = {wrist[0], wrist[1] + t * Math.max(0, -wrist[1] + LOW * wrist[2]), wrist[2]};
        double now = distance(out, to);
        double back = 1 - Math.min(1, (EASY + (LONGEST - EASY) * t) * UNIT / now);
        for (int i = 0; i < 3; i++) {
            out[i + 3] = to[i] + (out[i] - to[i]) * back - wrist[i];
        }
        return out;
    }

    /** Out of a straight arm, on the knife. */
    public static double[] straight(Knife knife) {
        return knife == Knife.DAGGERS ? new double[] {0, 1, 0} : new double[] {-0.857, 0.515, 0};
    }

    /** How far to turn a hand back, in degrees, when a move bends its wrist by so many. */
    public static double unbent(double degrees) {
        double much = degrees - BENDS;
        return much <= 0 ? 0 : much - STIFF * (1 - Math.exp(-much / STIFF));
    }

    private static double distance(double[] a, double[] b) {
        return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
    }

    /** Where the hand goes along the knife when that turns freely: down until the first finger is in the ring. */
    public static double[] slide(Knife knife, double loose) {
        return switch (knife) {
            case KARAMBIT -> new double[] {KnifeModel.RING_X * loose, (KnifeModel.RING_Y + 17) * loose};
            case KUNAI -> new double[] {0, (KnifeShapes.LOOP_Y + 14) * loose};
            default -> new double[2];
        };
    }
}
