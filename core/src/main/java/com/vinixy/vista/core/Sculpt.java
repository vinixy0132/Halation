package com.vinixy.vista.core;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.ref.SoftReference;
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

    /** What the file holds. corners has four points, four normals and the place in the picture for each quad. */
    private record Raw(int w, int h, float[] points, int normals, int[] corners, int[] art, Glow glow) {
        static final int ROW = 12;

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
    private final double[] moved;
    private final double[] normal;
    /** 1, or -1 for the left one of a pair, which is turned inside out by its bend. */
    private int hand = 1;

    private Sculpt(Raw raw, int[] art, Glow glow, Paper paper) {
        this.raw = raw;
        int[] at = paper.place(art, raw.w, raw.h);
        left = at[0];
        top = at[1];
        at = glow == null ? at : paper.place(glow.art, glow.w, glow.h);
        glowLeft = at[0];
        glowTop = at[1];
        moved = new double[raw.points.length];
        normal = new double[raw.normals * 3];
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
            int[] art = picture(in, w, h, corners, true);
            return new Raw(w, h, p, normals, corners, art, glows ? glow(picture(in, w, h, corners, false), w, corners) : null);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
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
        java.util.Arrays.fill(out, 0xFF000000);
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
        hand = yes ? -1 : 1;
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
        java.util.Arrays.fill(normal, 0);
        int[] c = raw.corners;
        for (int q = 0; q < c.length; q += Raw.ROW) {
            int a = c[q] * 3;
            int b = c[q + 1] * 3;
            int d = c[q + 2] * 3;
            int e = c[q + 3] * 3;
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
                int n = c[q + i] * 3;
                normal[n] += nx;
                normal[n + 1] += ny;
                normal[n + 2] += nz;
            }
        }
        for (int i = 0; i < normal.length; i += 3) {
            double l = Math.sqrt(normal[i] * normal[i] + normal[i + 1] * normal[i + 1] + normal[i + 2] * normal[i + 2]);
            double k = l < 1e-30 ? 0 : hand / l;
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
        int[] c = raw.corners;
        float[] rest = raw.points;
        int[] tint = new int[4];
        // A hair inside the picture's part, so that no neighbour ever shows at the seams.
        final double in = 0.03;
        for (int q = 0; q < c.length; q += Raw.ROW) {
            int[] from = parts == null ? c : parts;
            int at = parts == null ? q + 8 : q / Raw.ROW * 4;
            if (from[at + 2] == 0) {
                continue;
            }
            int seen = 0;
            for (int i = 0; i < 4; i++) {
                int p = c[q + i] * 3;
                tint[i] = light == null ? Colors.WHITE : light.at(Colors.WHITE, rest[p], rest[p + 1], rest[p + 2]);
                seen = Math.max(seen, tint[i] >>> 24);
            }
            if (seen < 3) {
                continue;
            }
            double u0 = (x0 + from[at] + in) / Outfit.SIZE;
            double v0 = (y0 + from[at + 1] + in) / Outfit.HEIGHT;
            double u1 = (x0 + from[at] + from[at + 2] - in) / Outfit.SIZE;
            double v1 = (y0 + from[at + 1] + from[at + 3] - in) / Outfit.HEIGHT;
            for (int k = 0; k < 4; k++) {
                int i = k * hand & 3;
                int p = c[q + i] * 3;
                int n = c[q + 4 + i] * 3;
                brush.smooth(moved[p], moved[p + 1], moved[p + 2], (float) (i == 1 || i == 2 ? u1 : u0), (float) (i >= 2 ? v1 : v0),
                        tint[i], normal[n], normal[n + 1], normal[n + 2]);
            }
        }
    }
}
