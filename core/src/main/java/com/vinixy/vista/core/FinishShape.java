package com.vinixy.vista.core;

import com.vinixy.vista.core.Weapons.Kind;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Understands the picture of an item, whoever drew it: where its blade, guard and grip are, how far every pixel is from
 * the edge and which way it faces. Finishes are painted on a grid four times finer than the game's own items.
 */
final class FinishShape {
    static final byte EMPTY = 0;
    /** The part that shows the pattern: a blade, a head or the limbs of a bow. */
    static final byte BLADE = 1;
    static final byte GUARD = 2;
    static final byte GRIP = 3;
    /** Strings and loaded arrows stay as they are. */
    static final byte PLAIN = 4;

    private static final int FINE = 64;
    private static final int REACH = 6;

    final Kind kind;
    final int size;
    /** Grid pixels for one unit, in which all patterns are measured. An item is 64 units wide. */
    final double scale;
    /** The item itself, enlarged. */
    final int[] item;
    final byte[] part;
    /** How light the item's own pixel is within its part, from 0 to 1. */
    final double[] tone;
    /** Units to the nearest see-through pixel, at most 6. */
    final double[] edge;
    /** Which way an edge faces, 0 in the middle of a surface. */
    final double[] faceX;
    final double[] faceY;
    /** The item points to the upper left instead of the upper right. */
    final boolean mirrored;
    /** Where the pattern begins and ends along the weapon and across it. */
    double from = Double.MAX_VALUE;
    double to = -Double.MAX_VALUE;
    double left = Double.MAX_VALUE;
    double right = -Double.MAX_VALUE;
    /** The middle of the guard along the weapon. */
    double guard;

    /** The item stands upright in its picture instead of lying on the diagonal. */
    private final boolean upright;

    FinishShape(int[] source, int width, Kind kind) {
        this(source, width, kind, null);
    }

    /** given are the parts of an item that stands upright, or null to find them out. */
    FinishShape(int[] source, int width, Kind kind, byte[] given) {
        this.kind = kind;
        upright = given != null;
        mirrored = !upright && mirrored(source, width, kind);
        // The long picture of a held spear is shown twice as large as other items.
        int goal = kind == Kind.SPEAR && mirrored || upright ? FINE * 2 : FINE;
        int times = Math.max(1, goal / width);
        size = width * times;
        scale = (double) size / goal;
        item = new int[size * size];
        for (int i = 0; i < item.length; i++) {
            item[i] = source[i / size / times * width + i % size / times];
        }
        byte[] parts = upright ? given : kind == Kind.BOW || kind == Kind.CROSSBOW ? launcher(source, width)
                : tool(source, width);
        part = new byte[item.length];
        for (int i = 0; i < part.length; i++) {
            part[i] = parts[i / size / times * width + i % size / times];
        }
        tone = tones();
        edge = new double[item.length];
        faceX = new double[item.length];
        faceY = new double[item.length];
        measure();
        double sum = 0;
        int count = 0;
        for (int i = 0; i < part.length; i++) {
            if (part[i] == BLADE) {
                from = Math.min(from, along(i));
                to = Math.max(to, along(i));
                left = Math.min(left, across(i));
                right = Math.max(right, across(i));
            } else if (part[i] == GUARD) {
                sum += along(i);
                count++;
            }
        }
        guard = count == 0 ? -100 : sum / count;
    }

    static boolean solid(int argb) {
        return argb >>> 24 > 24;
    }

    /** Units from the lower end of the grip towards the tip. */
    double along(int i) {
        if (upright) {
            return (size - 1 - i / size) / scale;
        }
        return ((mirrored ? size - 1 - i % size : i % size) + size - 1 - i / size) / scale / Math.sqrt(2);
    }

    /** Units from the middle line, positive on the side away from the light. */
    double across(int i) {
        if (upright) {
            return (i % size + 0.5 - size * 0.516) / scale;
        }
        return ((mirrored ? size - 1 - i % size : i % size) - (size - 1 - i / size)) / scale / Math.sqrt(2);
    }

    /** Long things lie on one of the two diagonals. */
    private static boolean mirrored(int[] source, int width, Kind kind) {
        if (kind == Kind.BOW) {
            return false;
        }
        int rising = 0;
        int falling = 0;
        int near = Math.max(1, width / 16);
        for (int i = 0; i < width * width; i++) {
            if (solid(source[i])) {
                int x = i % width;
                int y = i / width;
                rising += Math.abs(x + y - width + 1) <= near ? 1 : 0;
                falling += Math.abs(x - y) <= near ? 1 : 0;
            }
        }
        return falling > rising * 1.3;
    }

    /** Swords and tools: how wide the item is at each step along the diagonal tells its parts apart. */
    private byte[] tool(int[] source, int width) {
        byte[] out = new byte[source.length];
        double unit = width / 16.0;
        int steps = 2 * width - 1;
        double[] wide = new double[steps];
        int first = steps;
        int last = 0;
        for (int i = 0; i < source.length; i++) {
            if (solid(source[i])) {
                int a = step(i, width);
                wide[a] = Math.max(wide[a], Math.abs(off(i, width)) / unit);
                first = Math.min(first, a);
                last = Math.max(last, a);
            }
        }
        int length = Math.max(1, last - first);
        // The guard of a sword is the widest place in its lower half; the head of a tool starts where it gets wider.
        int guardAt = first;
        int headAt = last;
        for (int a = first; a <= last; a++) {
            if (a < first + length * 0.6 && wide[a] > wide[guardAt]) {
                guardAt = a;
            }
            if (a > first + length * 0.25 && headAt == last && wide[a] > (kind == Kind.TOOL ? 2.6 : 1.9)) {
                headAt = a;
            }
        }
        boolean sword = kind == Kind.SWORD;
        boolean guarded = sword && wide[guardAt] > 2.6;
        int guardFrom = guardAt;
        int guardTo = guardAt;
        while (guarded && guardFrom > first + 1 && Math.max(wide[guardFrom - 1], wide[guardFrom - 2]) > 2.1) {
            guardFrom--;
        }
        while (guarded && guardTo < last - 1 && Math.max(wide[guardTo + 1], wide[guardTo + 2]) > 2.1) {
            guardTo++;
        }
        Set<Integer> stick = new HashSet<>();
        for (int i = 0; i < source.length; i++) {
            // Nearly black pixels are outlines, which handles and heads share.
            if (!sword && solid(source[i]) && light(source[i]) > 0.13 && step(i, width) < headAt
                    && step(i, width) > first + length * 0.12) {
                stick.add(source[i]);
            }
        }
        int head = 0;
        int alike = 0;
        for (int i = 0; i < source.length; i++) {
            if (solid(source[i]) && step(i, width) >= headAt) {
                head++;
                alike += stick.contains(source[i]) ? 1 : 0;
            }
        }
        boolean sameWood = alike > head * 0.5;
        for (int i = 0; i < source.length; i++) {
            if (!solid(source[i])) {
                continue;
            }
            int a = step(i, width);
            if (sword) {
                int pommel = first + (int) (length * 0.09);
                out[i] = guarded ? a >= guardFrom && a <= guardTo || a <= pommel ? GUARD : a < guardFrom ? GRIP : BLADE
                        : a < first + length * 0.28 ? GRIP : BLADE;
            } else if (a >= headAt) {
                out[i] = !sameWood && stick.contains(source[i]) ? GRIP : BLADE;
            } else {
                boolean foot = a < first + length * (kind == Kind.SPEAR ? 0.05 : 0.09);
                boolean collar = kind == Kind.SPEAR && a >= headAt - 2 * unit;
                out[i] = foot || collar ? GUARD : GRIP;
            }
        }
        return out;
    }

    private int step(int i, int width) {
        return (mirrored ? width - 1 - i % width : i % width) + width - 1 - i / width;
    }

    private int off(int i, int width) {
        return (mirrored ? width - 1 - i % width : i % width) - (width - 1 - i / width);
    }

    /** Bows and crossbows: grey pixels in thin lines are the string, grey ones in a clump are fittings. */
    private byte[] launcher(int[] source, int width) {
        byte[] out = new byte[source.length];
        for (int i = 0; i < source.length; i++) {
            if (!solid(source[i])) {
                continue;
            }
            int x = i % width;
            int y = i / width;
            float[] hsv = java.awt.Color.RGBtoHSB(source[i] >> 16 & 255, source[i] >> 8 & 255, source[i] & 255, null);
            double px = (x + 0.5) * 16 / width;
            double py = (y + 0.5) * 16 / width;
            boolean grey = hsv[1] < 0.16;
            if (kind == Kind.BOW) {
                // The limbs bend around the upper left corner; an arrow lies on the diagonal through the middle.
                boolean arrow = Math.abs(px - py) < 1.6 && (px + py > 11.5 || grey && px + py < 7.5);
                boolean fitting = grey && px + py < 13 && !arrow;
                out[i] = fitting ? GUARD : grey || arrow ? PLAIN : BLADE;
            } else {
                boolean loaded = !grey && hsv[2] > 0.3 && hsv[0] > 0.105 && hsv[0] < 0.17 || hsv[2] > 0.8;
                boolean stirrup = grey && px + py < 9;
                out[i] = stirrup ? GUARD : grey || loaded ? PLAIN : BLADE;
            }
        }
        return out;
    }

    private double[] tones() {
        double[] out = new double[item.length];
        double[] low = {1, 1, 1, 1, 1};
        double[] high = new double[5];
        for (int i = 0; i < item.length; i++) {
            out[i] = light(item[i]);
            if (part[i] != EMPTY) {
                low[part[i]] = Math.min(low[part[i]], out[i]);
                high[part[i]] = Math.max(high[part[i]], out[i]);
            }
        }
        for (int i = 0; i < item.length; i++) {
            double range = high[part[i]] - low[part[i]];
            out[i] = range < 0.02 ? 0.5 : (out[i] - low[part[i]]) / range;
        }
        return out;
    }

    static double light(int argb) {
        return ((argb >> 16 & 255) * 0.3 + (argb >> 8 & 255) * 0.59 + (argb & 255) * 0.11) / 255;
    }

    private void measure() {
        // On a very fine grid every other pixel around one is near enough.
        int step = scale > 4 ? 2 : 1;
        int reach = (int) Math.ceil(REACH * scale) / step * step;
        // With a margin all around, looking as far as that never leads out of the picture.
        int wide = size + 2 * reach;
        boolean[] clear = new boolean[wide * wide];
        Arrays.fill(clear, true);
        for (int i = 0; i < part.length; i++) {
            clear[(i / size + reach) * wide + i % size + reach] = part[i] == EMPTY;
        }
        int count = 2 * reach / step + 1;
        int[] offset = new int[count * count];
        double[] far = new double[offset.length];
        double[] pullX = new double[offset.length];
        double[] pullY = new double[offset.length];
        int near = 0;
        for (int k = 0; k < offset.length; k++) {
            int ox = k % count * step - reach;
            int oy = k / count * step - reach;
            double d = Math.hypot(ox, oy) / scale;
            if (d < REACH) {
                double weight = d < 4.6 ? 1 / (1 + d * d) / Math.max(0.5, d) / scale : 0;
                offset[near] = oy * wide + ox;
                far[near] = d;
                pullX[near] = ox * weight;
                pullY[near] = oy * weight;
                near++;
            }
        }
        for (int i = 0; i < item.length; i++) {
            if (part[i] == EMPTY) {
                continue;
            }
            int at = (i / size + reach) * wide + i % size + reach;
            double nearest = REACH;
            double sx = 0;
            double sy = 0;
            for (int k = 0; k < near; k++) {
                if (clear[at + offset[k]]) {
                    nearest = Math.min(nearest, far[k]);
                    sx += pullX[k];
                    sy += pullY[k];
                }
            }
            edge[i] = nearest;
            double length = Math.hypot(sx, sy);
            double strength = Math.clamp((4.6 - nearest) / 2.2, 0, 1);
            faceX[i] = length < 1e-6 ? 0 : sx / length * strength;
            faceY[i] = length < 1e-6 ? 0 : sy / length * strength;
        }
    }

    /**
     * Where a plate of this many units fits on the blade, as close to the guard as possible: x and y of its middle in
     * parts of the item's width and the size it can have, from 1 down to a third. Null when there is no room at all.
     */
    double[] plate(double wide, double high) {
        double r = Math.sqrt(0.5);
        for (double fit = 1; fit > 0.3; fit -= 0.12) {
            double best = Double.MAX_VALUE;
            double[] at = null;
            for (int i = 0; i < part.length; i += 1) {
                double cost = along(i) + Math.abs(across(i)) * 0.8;
                if (part[i] != BLADE || cost >= best) {
                    continue;
                }
                boolean room = true;
                for (int k = 0; k < 15 && room; k++) {
                    double a = (k % 5 - 2) / 4.0 * wide * fit * scale;
                    double b = (k / 5 - 1) / 2.0 * high * fit * scale;
                    double px = upright ? b : (mirrored ? -1 : 1) * (a + b) * r;
                    double py = upright ? -a : (b - a) * r;
                    int x = (int) Math.round(i % size + px);
                    int y = (int) Math.round(i / size + py);
                    room = !empty(x, y) && part[y * size + x] == BLADE;
                }
                if (room) {
                    best = cost;
                    at = new double[] {(i % size + 0.5) / size, (i / size + 0.5) / size, fit};
                }
            }
            if (at != null) {
                return at;
            }
        }
        return null;
    }

    private boolean empty(int x, int y) {
        return x < 0 || y < 0 || x >= size || y >= size || part[y * size + x] == EMPTY;
    }
}
