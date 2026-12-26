package com.vinixy.vista.core;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.ref.SoftReference;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;

/**
 * A smooth model with a sharp picture on it. The models are made by the program in art/sculpt, which works out every
 * small dent and hair and then puts them into the picture, so that the model itself stays light.
 */
final class Sculpt {
    /** Units of the file in one block. */
    private static final float SCALE = 1 / (480F * 32);
    private static final Map<String, SoftReference<Raw>> LOADED = new ConcurrentHashMap<>();

    /**
     * What the file holds. corners has four points, four normals and the place in the picture for each quad. faces has only
     * the first eight, as places in the lists of numbers, and shared and fours are what a {@link Mould} has. polish is null
     * or has, for each quad, how much of its own colour is in what it reflects and how much each corner reflects. borrows
     * marks the slivers that take the light of the surface they lie in, and so must not turn it.
     */
    private record Raw(int w, int h, float[] points, int normals, int[] corners, int[] faces, int[] shared, int[] fours,
            boolean[] borrows, int[] art, Glow glow, byte[] polish) {
        static final int ROW = 12;
        static final int BORROWS = 0x8000;

        int quads() {
            return corners.length / ROW;
        }
    }

    /** The light of the parts that shine, at half the size. at has left, top, width and height for each quad, or no width. */
    private record Glow(int w, int h, int[] art, int[] at) {
    }

    private final Raw raw;
    private final int left;
    private final int top;
    private final int glowLeft;
    private final int glowTop;
    /** The colour of what each quad reflects, or null when nothing on the model is polished. */
    private final int[] metal;
    private final double[] moved;
    private final double[] normal;
    private final Mould mould;
    private final int[] tints;

    private Sculpt(Raw raw, int[] art, Glow glow, Paper paper) {
        this.raw = raw;
        int[] at = paper.place(art, raw.w, raw.h);
        left = at[0];
        top = at[1];
        at = glow == null ? at : paper.place(glow.art, glow.w, glow.h);
        glowLeft = at[0];
        glowTop = at[1];
        metal = raw.polish == null ? null : metal(raw, art);
        moved = new double[raw.points.length];
        normal = new double[raw.normals * 3];
        tints = new int[raw.points.length / 3];
        float[] places = new float[raw.fours.length];
        for (int q = 0; q < raw.quads(); q++) {
            place(left, top, raw.corners, q * Raw.ROW + 8, places, q * 4);
        }
        mould = new Mould(moved, normal, raw.shared, raw.fours, places, raw.polish, metal);
    }

    /** Where a quad finds its part of the picture. A hair inside it, so that no neighbour ever shows at the seams. */
    private static void place(int x0, int y0, int[] from, int at, float[] out, int to) {
        final double in = 0.03;
        out[to] = (float) ((x0 + from[at] + in) / Outfit.SIZE);
        out[to + 1] = (float) ((y0 + from[at + 1] + in) / Outfit.HEIGHT);
        out[to + 2] = (float) ((x0 + from[at] + from[at + 2] - in) / Outfit.SIZE);
        out[to + 3] = (float) ((y0 + from[at + 1] + from[at + 3] - in) / Outfit.HEIGHT);
    }

    static Sculpt of(String name, Dye dye, Paper paper) {
        SoftReference<Raw> kept = LOADED.get(name);
        Raw raw = kept == null ? null : kept.get();
        if (raw == null) {
            raw = read("/vista/sculpts/" + name + ".gz");
            LOADED.put(name, new SoftReference<>(raw));
        }
        int[] art = raw.art.clone();
        for (int i = 0; i < art.length; i++) {
            // One step below solid marks what takes the player's colour.
            if (art[i] >>> 24 == 254) {
                art[i] = 0xFF000000 | (dye.own() ? art[i] : dye.over(art[i]));
            }
        }
        Glow glow = raw.glow;
        if (glow != null && !dye.own()) {
            int[] light = glow.art.clone();
            for (int i = 0; i < light.length; i++) {
                light[i] = 0xFF000000 | dye.over(light[i]);
            }
            glow = new Glow(glow.w, glow.h, light, glow.at);
        }
        return new Sculpt(raw, art, glow, paper);
    }

    /** Gold throws back a golden world and dark iron a dim one, while lacquer and glass leave its colours alone. */
    private static int[] metal(Raw raw, int[] art) {
        int[] out = new int[raw.quads()];
        for (int q = 0; q < out.length; q++) {
            int c = q * Raw.ROW + 8;
            double red = 0;
            double green = 0;
            double blue = 0;
            for (int i = 0; i < 16; i++) {
                int x = raw.corners[c] + raw.corners[c + 2] * (2 * (i & 3) + 1) / 8;
                int y = raw.corners[c + 1] + raw.corners[c + 3] * (2 * (i >> 2) + 1) / 8;
                int color = art[y * raw.w + x];
                red += color >> 16 & 255;
                green += color >> 8 & 255;
                blue += color & 255;
            }
            double most = Math.max(1, Math.max(red, Math.max(green, blue)));
            double own = (raw.polish[q] & 255) / 255.0;
            double dim = 1 - own * 0.4 * (1 - most / (16 * 255));
            out[q] = tone(red / most, own, dim) << 16 | tone(green / most, own, dim) << 8 | tone(blue / most, own, dim);
        }
        return out;
    }

    private static int tone(double pure, double own, double dim) {
        return (int) Math.round(255 * dim * (1 - own * 0.8 * (1 - pure)));
    }

    private static Raw read(String path) {
        try (InputStream file = Sculpt.class.getResourceAsStream(path)) {
            if (file == null) {
                throw new IllegalStateException("There is no model " + path);
            }
            DataInputStream in = new DataInputStream(new java.io.ByteArrayInputStream(new GZIPInputStream(file).readAllBytes()));
            int w = in.readUnsignedShort();
            int h = in.readUnsignedShort();
            int points = in.readUnsignedShort();
            int normals = in.readUnsignedShort();
            int quads = in.readUnsignedShort();
            boolean glows = in.readByte() != 0;
            float[] p = new float[points * 3];
            for (int k = 0; k < 3; k++) {
                for (int i = 0; i < points; i++) {
                    p[i * 3 + k] = in.readShort() * SCALE;
                }
            }
            int[] corners = new int[quads * Raw.ROW];
            for (int i = 0; i < corners.length; i++) {
                corners[i] = i % Raw.ROW < 10 ? in.readUnsignedShort() : in.readUnsignedByte();
            }
            boolean[] borrows = new boolean[quads];
            for (int q = 0; q < quads; q++) {
                borrows[q] = (corners[q * Raw.ROW + 4] & Raw.BORROWS) != 0;
                corners[q * Raw.ROW + 4] &= ~Raw.BORROWS;
            }
            int[] art = picture(in, w, h, corners, true);
            Glow glow = glows ? glow(picture(in, w, h, corners, false), w, corners) : null;
            byte[] polish = in.readAllBytes();
            int[] faces = new int[quads * 8];
            for (int i = 0; i < faces.length; i++) {
                faces[i] = corners[i / 8 * Raw.ROW + i % 8] * 3;
            }
            int[] each = new int[quads * 4];
            return new Raw(w, h, p, normals, corners, faces, shared(faces, each), each, borrows, art, glow,
                    polish.length == quads * 5 ? polish : null);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Lists every pair of a point and a direction once, and writes for each quad which four of them it has. */
    private static int[] shared(int[] faces, int[] quads) {
        Map<Long, Integer> known = new HashMap<>();
        int[] out = new int[faces.length];
        for (int i = 0; i < quads.length; i++) {
            int point = faces[i / 4 * 8 + i % 4];
            int normal = faces[i / 4 * 8 + 4 + i % 4];
            int number = known.size();
            Integer before = known.putIfAbsent((long) point << 32 | normal, number);
            if (before == null) {
                out[number * 2] = point;
                out[number * 2 + 1] = normal;
            }
            quads[i] = before == null ? number : before;
        }
        return Arrays.copyOf(out, known.size() * 2);
    }

    /** Leaves out what stays dark, and halves the rest, as light is soft anyway. */
    private static Glow glow(int[] full, int w, int[] corners) {
        int quads = corners.length / Raw.ROW;
        int[] at = new int[quads * 4];
        java.util.List<Integer> lit = new java.util.ArrayList<>();
        int area = 0;
        for (int q = 0; q < quads; q++) {
            int c = q * Raw.ROW + 8;
            boolean shines = false;
            for (int i = 0; i < corners[c + 2] * corners[c + 3] && !shines; i++) {
                shines = (full[(corners[c + 1] + i / corners[c + 2]) * w + corners[c] + i % corners[c + 2]] & 0xE0E0E0) != 0;
            }
            if (shines) {
                at[q * 4 + 2] = (corners[c + 2] + 1) / 2;
                at[q * 4 + 3] = (corners[c + 3] + 1) / 2;
                area += at[q * 4 + 2] * at[q * 4 + 3];
                lit.add(q);
            }
        }
        // The highest ones first, row by row.
        lit.sort((a, b) -> at[b * 4 + 3] - at[a * 4 + 3]);
        int wide = Math.max(8, (int) Math.sqrt(area * 1.08) + 4);
        int x = 0;
        int y = 0;
        int row = 0;
        for (int q : lit) {
            if (x + at[q * 4 + 2] > wide) {
                x = 0;
                y += row;
                row = 0;
            }
            at[q * 4] = x;
            at[q * 4 + 1] = y;
            x += at[q * 4 + 2];
            row = Math.max(row, at[q * 4 + 3]);
        }
        int high = Math.max(1, y + row);
        int[] out = new int[wide * high];
        Arrays.fill(out, 0xFF000000);
        for (int q : lit) {
            int c = q * Raw.ROW + 8;
            for (int j = 0; j < at[q * 4 + 3]; j++) {
                for (int i = 0; i < at[q * 4 + 2]; i++) {
                    int red = 0;
                    int green = 0;
                    int blue = 0;
                    for (int k = 0; k < 4; k++) {
                        int px = Math.min(corners[c + 2] - 1, i * 2 + (k & 1));
                        int py = Math.min(corners[c + 3] - 1, j * 2 + (k >> 1));
                        int color = full[(corners[c + 1] + py) * w + corners[c] + px];
                        red += color >> 16 & 255;
                        green += color >> 8 & 255;
                        blue += color & 255;
                    }
                    out[(at[q * 4 + 1] + j) * wide + at[q * 4] + i] = 0xFF000000 | red / 4 << 16 | green / 4 << 8 | blue / 4;
                }
            }
        }
        return new Glow(wide, high, out, at);
    }

    /** Every quad on its own: green, how red and blue differ from it, and what takes the player's colour. */
    private static int[] picture(DataInputStream in, int w, int h, int[] corners, boolean marks) throws IOException {
        int[] out = new int[w * h];
        int[] part = new int[w * h];
        for (int k = 0; k < (marks ? 4 : 3); k++) {
            for (int q = 8; q < corners.length; q += Raw.ROW) {
                int wide = corners[q + 2];
                byte[] bytes = in.readNBytes(wide * corners[q + 3]);
                for (int i = 0; i < bytes.length; i++) {
                    int x = i % wide;
                    int y = i / wide;
                    int at = (corners[q + 1] + y) * w + corners[q] + x;
                    int left = x > 0 ? part[at - 1] : 0;
                    int up = y > 0 ? part[at - w] : 0;
                    int both = x > 0 && y > 0 ? part[at - w - 1] : 0;
                    int guess = x == 0 ? up : y == 0 ? left
                            : Math.max(Math.min(left, up), Math.min(Math.max(left, up), left + up - both));
                    part[at] = (byte) (guess + bytes[i]);
                    int green = out[at] >> 8 & 255;
                    out[at] |= switch (k) {
                        case 0 -> 0xFF000000 | part[at] * 3 << 8;
                        case 1 -> green + part[at] * 3 << 16;
                        case 2 -> green + part[at] * 3;
                        default -> 0;
                    };
                    if (k == 3 && part[at] != 0) {
                        out[at] -= 1 << 24;
                    }
                }
            }
        }
        return out;
    }

    int quads() {
        return raw.quads();
    }

    /** Tells that the bend turns the model into its mirror image from now on. */
    Sculpt mirrored(boolean yes) {
        mould.hand = yes ? -1 : 1;
        return this;
    }

    /** Moves the model to where it is in this moment. Everything drawn afterwards is there. */
    Sculpt at(Voxels.Bend bend) {
        double[] p = new double[3];
        float[] from = raw.points;
        for (int i = 0; i < from.length; i += 3) {
            p[0] = from[i];
            p[1] = from[i + 1];
            p[2] = from[i + 2];
            if (bend != null) {
                bend.at(p);
            }
            moved[i] = p[0];
            moved[i + 1] = p[1];
            moved[i + 2] = p[2];
        }
        Arrays.fill(normal, 0);
        int[] c = raw.faces;
        for (int q = 0; q < c.length; q += 8) {
            if (raw.borrows[q / 8]) {
                continue;
            }
            int a = c[q];
            int b = c[q + 1];
            int d = c[q + 2];
            int e = c[q + 3];
            double ax = moved[d] - moved[a];
            double ay = moved[d + 1] - moved[a + 1];
            double az = moved[d + 2] - moved[a + 2];
            double bx = moved[e] - moved[b];
            double by = moved[e + 1] - moved[b + 1];
            double bz = moved[e + 2] - moved[b + 2];
            double nx = ay * bz - az * by;
            double ny = az * bx - ax * bz;
            double nz = ax * by - ay * bx;
            for (int i = 4; i < 8; i++) {
                int n = c[q + i];
                normal[n] += nx;
                normal[n + 1] += ny;
                normal[n + 2] += nz;
            }
        }
        for (int i = 0; i < normal.length; i += 3) {
            double l = Math.sqrt(normal[i] * normal[i] + normal[i + 1] * normal[i + 1] + normal[i + 2] * normal[i + 2]);
            double k = l < 1e-30 ? 0 : mould.hand / l;
            normal[i] *= k;
            normal[i + 1] *= k;
            normal[i + 2] *= k;
        }
        return this;
    }

    void draw(Brush brush, Voxels.Bend bend) {
        at(bend).show(brush, left, top, null, null);
    }

    /** The same as draw, but every point gets its own colour, which darkens the picture. */
    void draw(Brush brush, Voxels.Bend bend, Voxels.Light light) {
        at(bend).show(brush, left, top, light, null);
    }

    /** Light from the parts that shine, on top of the model where it was drawn last. */
    void glow(Brush shine, Voxels.Light light) {
        if (raw.glow != null) {
            show(shine, glowLeft, glowTop, light, raw.glow.at);
        }
    }

    /** Light that lies on the model where it was drawn last and shows its picture, like the sun wandering over gold. */
    void gleam(Brush shine, Voxels.Light light) {
        show(shine, left, top, light, null);
    }

    /** parts has its own places in the picture for each quad, or is null for the usual ones. */
    private void show(Brush brush, int x0, int y0, Voxels.Light light, int[] parts) {
        float[] rest = raw.points;
        for (int p = 0; light != null && p < tints.length; p++) {
            tints[p] = light.at(Colors.WHITE, rest[p * 3], rest[p * 3 + 1], rest[p * 3 + 2]);
        }
        if (parts == null && brush.mould(mould, light == null ? null : tints)) {
            return;
        }
        int[] c = raw.faces;
        int[] tint = new int[4];
        float[] place = new float[4];
        for (int q = 0; q < raw.quads(); q++) {
            if (parts != null && parts[q * 4 + 2] == 0) {
                continue;
            }
            int seen = 0;
            for (int i = 0; i < 4; i++) {
                tint[i] = light == null ? Colors.WHITE : tints[c[q * 8 + i] / 3];
                seen = Math.max(seen, tint[i] >>> 24);
            }
            if (seen < 3) {
                continue;
            }
            if (parts == null) {
                System.arraycopy(mould.places, q * 4, place, 0, 4);
            } else {
                place(x0, y0, parts, q * 4, place, 0);
            }
            for (int k = 0; k < 4; k++) {
                int i = k * mould.hand & 3;
                int p = c[q * 8 + i];
                int n = c[q * 8 + 4 + i];
                if (metal != null) {
                    brush.polished(mould.polished(q, i), metal[q]);
                }
                brush.smooth(moved[p], moved[p + 1], moved[p + 2], place[i == 1 || i == 2 ? 2 : 0], place[i >= 2 ? 3 : 1], tint[i],
                        normal[n], normal[n + 1], normal[n + 2]);
            }
        }
    }
}
