package com.vinixy.vista.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Bends the fingers of a hand at their joints. They are made closed around the handle, each as a piece of its own, and open
 * from there. The palm goes along a little where a finger begins.
 */
final class FingerJoints {
    static final int FINGERS = 5;
    static final int THUMB = 4;
    /** How far around a joint the glove bends, on the knife. */
    private static final double SOFT = 4.5;
    /** Which share of its bend a joint gives up when a finger opens, and how far that turns the knuckle, for 1 degree there. */
    private static final double OPENS = 0.76;
    private static final double KNUCKLE = 0.36;
    /** Degrees that open fingers spread, from one to the next. */
    private static final double SPREAD = 5;
    /** Degrees that the thumb turns away at its two joints. */
    private static final double[] THUMB_OPENS = {24, 30};
    /** A corner this close to a wrist belongs to the palm. */
    private static final double AT_WRIST = 14;
    private static final int STEPS = 16;

    /** A corner of a finger, how much each joint turns it, and how many of them turn it all the way. */
    private record Bent(int at, int finger, double[] much, int full) {
    }

    /** A corner of the palm that goes along with a finger. */
    private record Pulled(int at, int finger, double much) {
    }

    /** One finger: where its joints are, what they turn around and how far they do when it is all open. */
    private record Finger(double[][] at, double[][] axes, double[] angles) {
    }

    private final Finger[] fingers = new Finger[FINGERS];
    private final Bent[] bent;
    private final Pulled[] pulled;
    private final float[] still;

    FingerJoints(KnifeMesh.Part part, Knife knife, boolean leftHand, double[] wrist) {
        still = part.all().clone();
        double[][][] joints = joints(knife, leftHand);
        double[] row = minus(joints[0][0], joints[3][0]);
        for (int f = 0; f < FINGERS; f++) {
            fingers[f] = finger(joints[f], f, row);
        }
        int[] pieces = pieces(part, joints, wrist);
        Stream.Builder<Bent> ends = Stream.builder();
        Stream.Builder<Pulled> palm = Stream.builder();
        for (int c = 0; c < pieces.length; c++) {
            double[] p = place(still, part.firsts()[c]);
            int f = pieces[c];
            if (f >= 0) {
                double[] much = along(joints[f], p, f);
                int full = 0;
                while (full < much.length && much[full] == 1) {
                    full++;
                }
                ends.add(new Bent(part.firsts()[c], f, much, full));
            } else {
                pull(palm, joints, part.firsts()[c], p);
            }
        }
        bent = ends.build().toArray(Bent[]::new);
        pulled = palm.build().toArray(Pulled[]::new);
    }

    /** How many corners each finger has, for tests. */
    int[] corners() {
        int[] out = new int[FINGERS];
        for (Bent b : bent) {
            out[b.finger]++;
        }
        return out;
    }

    /** Four joints for each finger from its knuckle to its tip. The thumb begins below its first joint. */
    static double[][][] joints(Knife knife, boolean leftHand) {
        double[] row = All.ROWS.get(knife == Knife.NONE ? "free" : knife.name().toLowerCase(Locale.ROOT));
        double[][][] out = new double[FINGERS][4][3];
        for (int i = 0; i < row.length; i++) {
            out[i / 12][i / 3 % 4][i % 3] = leftHand && i % 3 == 2 ? -row[i] : row[i];
        }
        return out;
    }

    /** Written by art/blender/hands.py: a name and 60 numbers in each line. */
    private static final class All {
        static final Map<String, double[]> ROWS = new HashMap<>();

        static {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(
                    FingerJoints.class.getResourceAsStream("/vista/knives/hand-joints.txt"), StandardCharsets.UTF_8))) {
                in.lines().map(line -> line.split(" ")).forEach(words -> ROWS.put(words[0],
                        Arrays.stream(words).skip(1).mapToDouble(Double::parseDouble).toArray()));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    private static Finger finger(double[][] j, int f, double[] row) {
        if (f == THUMB) {
            double[] axis = unit(cross(minus(j[2], j[1]), minus(j[3], j[2])));
            return new Finger(new double[][] {j[1], j[2]}, new double[][] {axis, axis},
                    new double[] {-THUMB_OPENS[0], -THUMB_OPENS[1]});
        }
        double[][] bones = {unit(minus(j[1], j[0])), unit(minus(j[2], j[1])), unit(minus(j[3], j[2]))};
        double[] first = cross(bones[0], bones[1]);
        double[] second = cross(bones[1], bones[2]);
        double[] axis = unit(new double[] {first[0] + second[0], first[1] + second[1], first[2] + second[2]});
        double one = Math.toDegrees(Math.acos(Math.clamp(dot(bones[0], bones[1]), -1, 1)));
        double two = Math.toDegrees(Math.acos(Math.clamp(dot(bones[1], bones[2]), -1, 1)));
        // Around the way out of the back of the hand, to the side of the first finger.
        double[] out = unit(cross(axis, bones[0]));
        double side = Math.signum(dot(cross(out, bones[0]), row));
        return new Finger(new double[][] {j[0], j[1], j[2], j[0]}, new double[][] {axis, axis, axis, out},
                new double[] {-KNUCKLE * one, -OPENS * one, -OPENS * two, side * (1.5 - f) * SPREAD});
    }

    /** How much each joint of a finger turns a corner: nothing before it, all of it behind it. */
    private static double[] along(double[][] j, double[] p, int f) {
        int skip = f == THUMB ? 1 : 0;
        int near = skip;
        for (int k = skip + 1; k < 3; k++) {
            near = away(j[k], j[k + 1], p) < away(j[near], j[near + 1], p) ? k : near;
        }
        double[] out = new double[3 - skip];
        for (int k = skip; k < 3; k++) {
            double[] before = k == 0 ? unit(minus(j[1], j[0])) : unit(minus(j[k], j[k - 1]));
            double[] after = unit(minus(j[k + 1], j[k]));
            double[] both = unit(new double[] {before[0] + after[0], before[1] + after[1], before[2] + after[2]});
            out[k - skip] = near > k ? 1 : near < k - 1 ? 0 : behind(minus(p, j[k]), both);
        }
        return out;
    }

    private static double behind(double[] from, double[] way) {
        return KnifeModel.soft(Math.clamp(dot(from, way) / SOFT / 2 + 0.5, 0, 1));
    }

    /** The palm is pulled by the fingers next to it, more the closer they are. */
    private static void pull(Stream.Builder<Pulled> out, double[][][] joints, int at, double[] p) {
        double[] much = new double[FINGERS];
        double sum = 0;
        for (int f = 0; f < FINGERS; f++) {
            int first = f == THUMB ? 1 : 0;
            double far = Math.max(0, away(joints[f][first], joints[f][first + 1], p) - 5);
            much[f] = 1 / (0.2 + far * far);
            sum += much[f];
        }
        for (int f = 0; f < FINGERS; f++) {
            int first = f == THUMB ? 1 : 0;
            double[] way = unit(minus(joints[f][first + 1], joints[f][first]));
            double far = Math.max(0, away(joints[f][first], joints[f][first + 1], p) - 5);
            double m = much[f] / sum * behind(minus(p, joints[f][first]), way) * Math.max(0, 1 - far / 9);
            if (m > 0.01) {
                out.add(new Pulled(at, f, m));
            }
        }
    }

    /** The finger each corner is on, or -1 for the palm. Pieces that do not touch are told apart by what hangs together. */
    private static int[] pieces(KnifeMesh.Part part, double[][][] joints, double[] wrist) {
        int n = part.firsts().length;
        int[] head = new int[n];
        Map<String, Integer> places = new HashMap<>();
        for (int c = 0; c < n; c++) {
            int i = part.firsts()[c];
            float[] a = part.all();
            head[c] = places.computeIfAbsent(a[i] + " " + a[i + 1] + " " + a[i + 2], k -> places.size());
        }
        int[] own = head.clone();
        int[] group = new int[places.size()];
        Arrays.setAll(group, i -> i);
        for (int q = 0; q < part.same().length; q += 4) {
            for (int k = 1; k < 4; k++) {
                int a = root(group, own[part.same()[q]]);
                int b = root(group, own[part.same()[q + k]]);
                group[Math.max(a, b)] = Math.min(a, b);
            }
        }
        Map<Integer, double[]> far = new HashMap<>();
        for (int c = 0; c < n; c++) {
            double[] p = place(part.all(), part.firsts()[c]);
            double[] sums = far.computeIfAbsent(root(group, own[c]), k -> new double[FINGERS + 1]);
            for (int f = 0; f < FINGERS; f++) {
                double nearest = 1e9;
                for (int k = f == THUMB ? 1 : 0; k < 3; k++) {
                    nearest = Math.min(nearest, away(joints[f][k], joints[f][k + 1], p));
                }
                sums[f] += Math.abs(nearest - 4.6);
            }
            double[] w = minus(p, wrist);
            sums[FINGERS] += dot(w, w) < AT_WRIST * AT_WRIST ? 1 : 0;
        }
        int[] out = new int[n];
        for (int c = 0; c < n; c++) {
            double[] sums = far.get(root(group, own[c]));
            int best = 0;
            for (int f = 1; f < FINGERS; f++) {
                best = sums[f] < sums[best] ? f : best;
            }
            out[c] = sums[FINGERS] > 0 ? -1 : best;
        }
        return out;
    }

    private static int root(int[] group, int i) {
        while (group[i] != i) {
            group[i] = group[group[i]];
            i = group[i];
        }
        return i;
    }

    /** Puts the corners where the fingers are now. open: for each finger 0 around the handle and 1 stretched out. */
    void bend(float[] all, double[] open) {
        double[][][] whole = new double[FINGERS][][];
        double[][] knuckles = new double[FINGERS][];
        double[][][] parts = new double[FINGERS][][];
        for (int f = 0; f < FINGERS; f++) {
            whole[f] = whole(fingers[f], open[f]);
            knuckles[f] = around(fingers[f], 0, open[f]);
            parts[f] = parts(fingers[f], open[f]);
        }
        double[] v = new double[9];
        double[] sine = new double[2];
        for (Bent b : bent) {
            read(v, b.at);
            Finger f = fingers[b.finger];
            // Joints that turn a corner all the way are one move together; only the ones it lies on are worked out here.
            for (int k = b.much.length - 1; k >= b.full; k--) {
                if (b.much[k] > 0) {
                    between(parts[b.finger][k], b.much[k], sine);
                    turn(v, f.at[k], f.axes[k], sine[0], sine[1]);
                }
            }
            if (b.full > 0) {
                move(v, whole[b.finger][b.full - 1]);
            } else if (f.angles.length > 3 && b.much[0] > 0) {
                between(parts[b.finger][3], b.much[0], sine);
                turn(v, f.at[3], f.axes[3], sine[0], sine[1]);
            }
            write(all, b.at, v);
        }
        for (Pulled p : pulled) {
            System.arraycopy(still, p.at, all, p.at, 6);
            System.arraycopy(still, p.at + 9, all, p.at + 9, 3);
        }
        for (Pulled p : pulled) {
            read(v, p.at);
            move(v, knuckles[p.finger]);
            for (int k = 0; k < 9; k++) {
                int at = p.at + (k < 6 ? k : k + 3);
                all[at] += (float) ((v[k] - still[at]) * p.much);
            }
        }
    }

    /** What the first joint, the first two and all of them do together, each as nine numbers for the way and three for the place. */
    private static double[][] whole(Finger f, double open) {
        int joints = Math.min(3, f.angles.length);
        double[] before = f.angles.length > 3 ? around(f, 3, open) : null;
        double[][] out = new double[joints][];
        for (int k = 0; k < joints; k++) {
            double[] one = around(f, k, open);
            before = before == null ? one : after(before, one);
            out[k] = before;
        }
        return out;
    }

    private static double[] around(Finger f, int k, double open) {
        double angle = Math.toRadians(f.angles[k] * open);
        double s = Math.sin(angle);
        double c = Math.cos(angle);
        double[] a = f.axes[k];
        double[] m = f.at[k];
        double[] out = {c + a[0] * a[0] * (1 - c), a[0] * a[1] * (1 - c) - a[2] * s, a[0] * a[2] * (1 - c) + a[1] * s,
            a[1] * a[0] * (1 - c) + a[2] * s, c + a[1] * a[1] * (1 - c), a[1] * a[2] * (1 - c) - a[0] * s,
            a[2] * a[0] * (1 - c) - a[1] * s, a[2] * a[1] * (1 - c) + a[0] * s, c + a[2] * a[2] * (1 - c), 0, 0, 0};
        for (int i = 0; i < 3; i++) {
            out[9 + i] = m[i] - out[i * 3] * m[0] - out[i * 3 + 1] * m[1] - out[i * 3 + 2] * m[2];
        }
        return out;
    }

    /** The move that is one and then the other. */
    private static double[] after(double[] other, double[] one) {
        double[] out = new double[12];
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) {
                out[i * 3 + k] = other[i * 3] * one[k] + other[i * 3 + 1] * one[3 + k] + other[i * 3 + 2] * one[6 + k];
            }
            out[9 + i] = other[i * 3] * one[9] + other[i * 3 + 1] * one[10] + other[i * 3 + 2] * one[11] + other[9 + i];
        }
        return out;
    }

    private static void move(double[] v, double[] m) {
        for (int i = 0; i < 9; i += 3) {
            double x = v[i];
            double y = v[i + 1];
            double z = v[i + 2];
            v[i] = m[0] * x + m[1] * y + m[2] * z + (i == 0 ? m[9] : 0);
            v[i + 1] = m[3] * x + m[4] * y + m[5] * z + (i == 0 ? m[10] : 0);
            v[i + 2] = m[6] * x + m[7] * y + m[8] * z + (i == 0 ? m[11] : 0);
        }
    }

    /** Sine and cosine for steps of a joint's turn, because working them out for each corner is what takes time. */
    private static double[][] parts(Finger f, double open) {
        double[][] out = new double[f.angles.length][2 * STEPS + 2];
        for (int k = 0; k < out.length; k++) {
            for (int i = 0; i <= STEPS; i++) {
                double angle = Math.toRadians(f.angles[k] * open * i / STEPS);
                out[k][2 * i] = Math.sin(angle);
                out[k][2 * i + 1] = Math.cos(angle);
            }
        }
        return out;
    }

    private static void between(double[] steps, double much, double[] out) {
        int i = Math.min(STEPS - 1, (int) (much * STEPS));
        double q = much * STEPS - i;
        out[0] = steps[2 * i] * (1 - q) + steps[2 * i + 2] * q;
        out[1] = steps[2 * i + 1] * (1 - q) + steps[2 * i + 3] * q;
    }

    private void read(double[] v, int at) {
        for (int k = 0; k < 9; k++) {
            v[k] = still[at + (k < 6 ? k : k + 3)];
        }
    }

    private static void write(float[] all, int at, double[] v) {
        for (int k = 0; k < 9; k++) {
            all[at + (k < 6 ? k : k + 3)] = (float) v[k];
        }
    }

    /** A place and two directions around a joint. */
    private static void turn(double[] v, double[] middle, double[] axis, double s, double c) {
        for (int i = 0; i < 9; i += 3) {
            double x = v[i] - (i == 0 ? middle[0] : 0);
            double y = v[i + 1] - (i == 0 ? middle[1] : 0);
            double z = v[i + 2] - (i == 0 ? middle[2] : 0);
            double along = (axis[0] * x + axis[1] * y + axis[2] * z) * (1 - c);
            v[i] = x * c + (axis[1] * z - axis[2] * y) * s + axis[0] * along + (i == 0 ? middle[0] : 0);
            v[i + 1] = y * c + (axis[2] * x - axis[0] * z) * s + axis[1] * along + (i == 0 ? middle[1] : 0);
            v[i + 2] = z * c + (axis[0] * y - axis[1] * x) * s + axis[2] * along + (i == 0 ? middle[2] : 0);
        }
    }

    private static double[] place(float[] all, int i) {
        return new double[] {all[i], all[i + 1], all[i + 2]};
    }

    /** From a point to the line between two others. */
    private static double away(double[] a, double[] b, double[] p) {
        double[] ab = minus(b, a);
        double[] ap = minus(p, a);
        double t = Math.clamp(dot(ap, ab) / dot(ab, ab), 0, 1);
        double[] d = {ap[0] - ab[0] * t, ap[1] - ab[1] * t, ap[2] - ab[2] * t};
        return Math.sqrt(dot(d, d));
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] unit(double[] v) {
        double length = Math.max(1e-9, Math.sqrt(dot(v, v)));
        return new double[] {v[0] / length, v[1] / length, v[2] / length};
    }
}
