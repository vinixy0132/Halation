package com.vinixy.vista.core;

import com.vinixy.vista.core.KnifeMesh.Piece;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * A hand in a glove, around a knife or empty, and the bare arm behind it. Made in Blender by art/blender/hands.py with the
 * fingers closed around the handle of each knife, and measured like the knife itself. The end of the glove bends with the
 * arm, so the two never come apart.
 */
public final class KnifeHand {
    /** For each stuff: its colour, and how much of the light on it turns white. Leather and skin have their own colours. */
    private static final int LEATHER = 1;
    private static final int SKIN = 7;
    private static final int[] COLORS = {0, 0, 0x33313B, 0xC6C7D0, 0x8D8D98, 0xE2E2EA, 0x1B1A20, 0};
    private static final double[] GLEAM = {0, 0.34, 0.14, 0.30, 0.2, 0.3, 0.1, 0.26};

    /** A knife unit in blocks. */
    public static final double UNIT = 0.68 / 104;
    /** Knife units from the wrist to the elbow: the elbow rests up to the first, and no arm gets longer than the second. */
    private static final double EASY = 131;
    private static final double LONGEST = 162;
    /** How soon the elbow follows, and how far to the middle, down and forward it goes. It stays beside the screen. */
    private static final double SOFT = 60;
    private static final double[] ALONG = {0.22, 0.10, 0.26};

    /** How far below the middle of the screen a hand that reaches out may be, at a distance of 1. */
    private static final double LOW = 0.2;
    /** Degrees that a wrist bends easily, and how many more it can be forced to. */
    private static final double BENDS = 58;
    private static final double STIFF = 22;

    /** Between these distances from the wrist, towards the arm, the glove goes over from the way of the hand to that of the arm. */
    private static final double HAND_ENDS = -3;
    private static final double ARM_BEGINS = 8;
    /** A finger that moves less than this is not placed again. */
    private static final double UNSEEN = 0.002;

    public final int width;
    public final int height;
    private final KnifeMesh.Sheet sheet;
    private final Side right;
    private final Side left;

    private KnifeHand(String file, Knife knife, float size) {
        KnifeMesh mesh = new KnifeMesh(1, List.of(new Piece(file, 0)));
        sheet = mesh.body;
        KnifeMesh.Part part = mesh.body(0);
        for (int i = 0; i < part.all().length; i++) {
            part.all()[i] *= i % KnifeMesh.STRIDE < 3 ? size : 1;
        }
        right = new Side(part, knife, false);
        left = new Side(mirrored(part), knife, true);
        width = sheet.width;
        height = sheet.height;
    }

    /**
     * Reads the hand around a knife, or without a knife the empty one. That takes a moment, so it is not for the drawing
     * thread.
     */
    public static KnifeHand of(Knife knife) {
        return new KnifeHand("hand-" + (knife == Knife.NONE ? "free" : knife.name().toLowerCase(Locale.ROOT)), knife, 1);
    }

    /** Reads the bare arm: x out of its back, y from the wrist to the elbow. */
    public static KnifeHand arm() {
        // It is too long for the numbers in a file, so it is only half as large there.
        return new KnifeHand("arm", null, 2);
    }

    /** The surfaces the picture lies on. */
    public KnifeMesh.Part part(boolean leftHand) {
        return (leftHand ? left : right).part;
    }

    /**
     * Turns the end of the glove to where the arm comes from, and bends the fingers.
     *
     * @param towards the way from the wrist to the elbow, on the knife, with a length of 1
     * @param open for each finger and the thumb: 0 as it holds the knife, 1 stretched out
     * @return whether any corner has moved
     */
    public boolean bend(boolean leftHand, double[] towards, double[] open) {
        Side side = leftHand ? left : right;
        return side.bend(towards) | side.open(open);
    }

    /** The colour of a glove that suits a colour of the menu: as strong as dyed leather, not as bright as light. */
    public static int leather(int accent) {
        double r = accent >> 16 & 255;
        double g = accent >> 8 & 255;
        double b = accent & 255;
        double most = Math.max(r, Math.max(g, b));
        double least = Math.min(r, Math.min(g, b));
        // Away from grey, then down to the light of a cloth.
        double grey = least * 0.62;
        double much = Math.min(1, 218 / Math.max(1, most));
        return (int) Math.round((r - grey) * much) << 16 | (int) Math.round((g - grey) * much) << 8
                | (int) Math.round((b - grey) * much);
    }

    public int[] pixels(int leather, int skin) {
        int[] out = new int[width * height];
        for (int i = 0; i < out.length; i++) {
            int stuff = sheet.stuff[i];
            int color = stuff == LEATHER ? leather : stuff == SKIN ? skin : COLORS[stuff];
            double tone = sheet.tone[i] / 127.0;
            double dark = Math.min(1, tone * 2);
            double white = Math.max(0, tone - 0.5) * 2 * GLEAM[stuff];
            int rgb = 0xFF;
            for (int shift = 16; shift >= 0; shift -= 8) {
                double c = (color >> shift & 255) * dark;
                rgb = rgb << 8 | (int) Math.round(c + (255 - c) * white);
            }
            out[i] = rgb;
        }
        return out;
    }

    /** The surfaces of a right or a left hand. */
    private static final class Side {
        final KnifeMesh.Part part;
        /** How they are when the hand rests, where the corners that bend begin, and how far each of them goes along. */
        private final float[] still;
        private final int[] bending;
        private final double[] much;
        private final double[] wrist;
        private final double[] rest;
        private double[] now;
        private final FingerJoints fingers;
        private double[] opened = new double[FingerJoints.FINGERS];

        Side(KnifeMesh.Part part, Knife knife, boolean leftHand) {
            this.part = part;
            wrist = knife == null ? null : wrist(knife, leftHand);
            rest = knife == null ? null : towards(knife, leftHand);
            now = rest;
            still = knife == null ? null : part.all().clone();
            int[] corners = new int[knife == null ? 0 : part.firsts().length];
            double[] far = new double[corners.length];
            int n = 0;
            for (int c = 0; c < corners.length; c++) {
                int i = part.firsts()[c];
                double along = 0;
                for (int k = 0; k < 3; k++) {
                    along += (still[i + k] - wrist[k]) * rest[k];
                }
                if (along > HAND_ENDS) {
                    far[n] = KnifeModel.soft(Math.min(1, (along - HAND_ENDS) / (ARM_BEGINS - HAND_ENDS)));
                    corners[n++] = i;
                }
            }
            bending = Arrays.copyOf(corners, n);
            much = Arrays.copyOf(far, n);
            fingers = knife == null ? null : new FingerJoints(part, knife, leftHand, wrist);
        }

        boolean open(double[] open) {
            double most = 0;
            for (int f = 0; f < opened.length; f++) {
                most = Math.max(most, Math.abs(open[f] - opened[f]));
            }
            if (fingers == null || most < UNSEEN) {
                return false;
            }
            opened = open.clone();
            fingers.bend(part.all(), opened);
            return true;
        }

        boolean bend(double[] towards) {
            if (now == null || Arrays.equals(now, towards)) {
                return false;
            }
            now = towards.clone();
            double[] axis = {rest[1] * now[2] - rest[2] * now[1], rest[2] * now[0] - rest[0] * now[2],
                rest[0] * now[1] - rest[1] * now[0]};
            double length = Math.sqrt(axis[0] * axis[0] + axis[1] * axis[1] + axis[2] * axis[2]);
            double angle = Math.atan2(length, rest[0] * now[0] + rest[1] * now[1] + rest[2] * now[2]);
            for (int k = 0; k < 3; k++) {
                axis[k] /= Math.max(1e-9, length);
            }
            float[] all = part.all();
            for (int n = 0; n < bending.length; n++) {
                double s = Math.sin(angle * much[n]);
                double c = Math.cos(angle * much[n]);
                turn(all, bending[n], wrist, axis, s, c);
                turn(all, bending[n] + 3, null, axis, s, c);
                turn(all, bending[n] + 9, null, axis, s, c);
            }
            return true;
        }

        private void turn(float[] all, int i, double[] middle, double[] axis, double s, double c) {
            double x = still[i] - (middle == null ? 0 : middle[0]);
            double y = still[i + 1] - (middle == null ? 0 : middle[1]);
            double z = still[i + 2] - (middle == null ? 0 : middle[2]);
            double along = (axis[0] * x + axis[1] * y + axis[2] * z) * (1 - c);
            all[i] = (float) (x * c + (axis[1] * z - axis[2] * y) * s + axis[0] * along + (middle == null ? 0 : middle[0]));
            all[i + 1] = (float) (y * c + (axis[2] * x - axis[0] * z) * s + axis[1] * along + (middle == null ? 0 : middle[1]));
            all[i + 2] = (float) (z * c + (axis[0] * y - axis[1] * x) * s + axis[2] * along + (middle == null ? 0 : middle[2]));
        }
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

    /** The middle of the wrist, on the knife. The numbers here and below come from art/blender/hands.py. */
    public static double[] wrist(Knife knife, boolean leftHand) {
        return of(leftHand, switch (knife) {
            case NONE -> new double[3];
            case BUTTERFLY -> new double[] {33.0, -58.5, -5.3};
            case KARAMBIT -> new double[] {61.3, -28.2, 5.5};
            case BAYONET -> new double[] {33.0, -60.5, -6.7};
            case FLIP -> new double[] {33.0, -58.5, -5.9};
            case HUNTING -> new double[] {33.0, -59.5, -6.7};
            case KUNAI -> new double[] {33.0, -52.5, -5.2};
            case DAGGERS -> new double[] {3.5, -60.0, 6.3};
        });
    }

    /** From the wrist to the elbow when the hand rests, on the knife. */
    public static double[] towards(Knife knife, boolean leftHand) {
        return of(leftHand, unit(switch (knife) {
            case NONE -> new double[] {-0.991, -0.011, 0.136};
            case BUTTERFLY -> new double[] {0.519, -0.855, 0.008};
            case KARAMBIT -> new double[] {0.792, 0.508, -0.338};
            case BAYONET -> new double[] {0.381, -0.923, 0.054};
            case FLIP -> new double[] {0.440, -0.896, -0.063};
            case HUNTING -> new double[] {0.413, -0.898, 0.156};
            case KUNAI -> new double[] {0.336, -0.940, -0.055};
            case DAGGERS -> new double[] {0.139, -0.969, -0.205};
        }));
    }

    /** Out of the back of the wrist when the hand rests, on the knife. */
    private static double[] back(Knife knife, boolean leftHand) {
        return of(leftHand, switch (knife) {
            case NONE -> new double[] {0.136, 0.002, 0.991};
            case BUTTERFLY -> new double[] {0.147, 0.080, -0.986};
            case KARAMBIT -> new double[] {0.338, 0.096, 0.936};
            case BAYONET -> new double[] {0.195, 0.023, -0.981};
            case FLIP -> new double[] {0.131, 0.133, -0.982};
            case HUNTING -> new double[] {0.217, -0.069, -0.974};
            case KUNAI -> new double[] {0.158, 0.114, -0.981};
            case DAGGERS -> new double[] {0.005, -0.206, 0.978};
        });
    }

    /** Out of the back of an arm that comes from another way: turned along with the end of the glove. */
    public static double[] back(Knife knife, boolean leftHand, double[] towards) {
        double[] from = towards(knife, leftHand);
        double[] b = back(knife, leftHand);
        // The shortest turn from one direction to the other.
        double sum = 1 + from[0] * towards[0] + from[1] * towards[1] + from[2] * towards[2];
        double[] both = {from[0] + towards[0], from[1] + towards[1], from[2] + towards[2]};
        double much = (b[0] * both[0] + b[1] * both[1] + b[2] * both[2]) / Math.max(1e-6, sum);
        double own = 2 * (b[0] * from[0] + b[1] * from[1] + b[2] * from[2]);
        double[] out = new double[3];
        for (int k = 0; k < 3; k++) {
            out[k] = b[k] - much * both[k] + own * towards[k];
        }
        return unit(out);
    }

    private static double[] of(boolean leftHand, double[] v) {
        return leftHand ? new double[] {v[0], v[1], -v[2]} : v;
    }

    private static double[] unit(double[] v) {
        double length = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return new double[] {v[0] / length, v[1] / length, v[2] / length};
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

    /** Where the knuckles are when the wrist is straight, on the knife. */
    public static double[] straight(Knife knife, boolean leftHand) {
        return of(leftHand, switch (knife) {
            case NONE -> new double[] {1, 0, 0};
            case KARAMBIT -> new double[] {-0.937, -0.299, 0.184};
            case DAGGERS -> new double[] {-0.143, 0.979, 0.147};
            default -> new double[] {-0.725, 0.675, -0.138};
        });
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
        return knife == Knife.KUNAI ? new double[] {0, (KnifeShapes.LOOP_Y + 14) * loose} : new double[2];
    }
}
