package com.vinixy.vista.core;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * The surfaces of one knife, made in Blender by art/blender/knives.py. y runs from the handle to the tip, the edge is on
 * the side of negative x and the flat sides look along z. The files hold no colours, only what each spot is made of and
 * how light it is; {@link FinishKnife} paints it in the colours of a skin.
 */
public final class KnifeMesh {
    /**
     * Numbers for each corner: x y z, nx ny nz, u v, how much of the surroundings it mirrors, and the way straight up
     * from the surface, which is the same for all surfaces that meet there.
     */
    public static final int STRIDE = 12;
    private static final float SCALE = 1 / 240F;

    /**
     * Surfaces with four corners each, one after another in all. Most corners belong to several surfaces, so whoever has work
     * to do for each corner can go through firsts, which says where every different one begins. same says for the corners of
     * all surfaces which of them they are. Only their places in the picture still differ.
     */
    public record Part(float[] all, int[] same, int[] firsts) {
    }

    /** What a surface is made of, in the order of art/blender/steel.py. */
    enum Stuff {
        BLADE, EDGE, METAL, GRIP, ACCENT, STEEL, DARK
    }

    /** One file, the joint it hangs on, where its middle lies there, and whether its other side looks forward. */
    record Piece(String file, int joint, double x, double y, boolean turned) {
        Piece(String file, int joint) {
            this(file, joint, 0, 0, false);
        }
    }

    /** All pieces that share a picture: the blade, or everything else. */
    static final class Sheet {
        int width;
        int height;
        byte[] stuff;
        byte[] tone;
        /** Left, top, width and height in the picture of each surface. */
        int[] places;
        /** For each pixel where it is on the straightened blade. Only the blade has it. */
        float[] straight;
        final Part[] corners;
        /** The surfaces that can shine by themselves: a ground edge stays bare steel. */
        final Part[] lit;

        Sheet(int joints) {
            corners = new Part[joints];
            lit = new Part[joints];
        }

        /** Every surface blurred on its own, for a knife that is seen from far away. */
        int[] softened(int[] argb, int reach) {
            int[] half = new int[argb.length];
            int[] out = new int[argb.length];
            for (int q = 0; q < places.length; q += 4) {
                blur(argb, half, q, reach, 1, width);
                blur(half, out, q, reach, width, 1);
            }
            return out;
        }

        private void blur(int[] from, int[] to, int q, int reach, int step, int other) {
            boolean across = step == 1;
            int length = across ? places[q + 2] : places[q + 3];
            int lines = across ? places[q + 3] : places[q + 2];
            int first = places[q + 1] * width + places[q];
            for (int line = 0; line < lines; line++) {
                int at = first + line * other;
                int a = 0;
                int r = 0;
                int g = 0;
                int b = 0;
                // The sums move along: one pixel comes in ahead and one goes out behind.
                for (int k = 0; k < length + reach; k++) {
                    for (int side = 0; side < 2; side++) {
                        int j = side == 0 ? k : k - 2 * reach - 1;
                        if (j >= 0 && j < length) {
                            int c = from[at + j * step];
                            int alpha = side == 0 ? c >>> 24 : -(c >>> 24);
                            a += alpha;
                            r += (c >> 16 & 255) * alpha;
                            g += (c >> 8 & 255) * alpha;
                            b += (c & 255) * alpha;
                        }
                    }
                    int i = k - reach;
                    if (i >= 0) {
                        int count = Math.min(length - 1, k) - Math.max(0, i - reach) + 1;
                        to[at + i * step] = a == 0 ? 0 : a / count << 24 | r / a << 16 | g / a << 8 | b / a;
                    }
                }
            }
        }
    }

    /** What a file holds. rows has four points, four normals, the place in the picture, the main stuff and four mirrors. */
    private record Raw(int width, int height, float[][] points, float[][] normals, float[][] up, int[] rows, byte[] stuff,
                       byte[] tone, boolean blade) {
        static final int ROW = 17;
    }

    final Sheet blade;
    final Sheet body;

    KnifeMesh(int joints, List<Piece> pieces) {
        List<String> files = pieces.stream().map(Piece::file).distinct().toList();
        List<Raw> all = files.stream().map(KnifeMesh::read).toList();
        blade = sheet(joints, pieces, files, all, true);
        body = sheet(joints, pieces, files, all, false);
    }

    /** The blade on a joint. */
    public Part blade(int joint) {
        return blade.corners[joint];
    }

    /** The same without the ground edge. */
    public Part lit(int joint) {
        return blade.lit[joint];
    }

    /** All other parts on a joint. */
    public Part body(int joint) {
        return body.corners[joint];
    }

    /** Puts the pictures of all files below each other. */
    private static Sheet sheet(int joints, List<Piece> pieces, List<String> files, List<Raw> all, boolean blade) {
        Sheet out = new Sheet(joints);
        int[] top = new int[all.size()];
        int quads = 0;
        for (int i = 0; i < all.size(); i++) {
            Raw r = all.get(i);
            top[i] = out.height;
            if (r.blade == blade) {
                out.width = Math.max(out.width, r.width);
                out.height += r.height;
                quads += r.rows.length / Raw.ROW;
            }
        }
        out.stuff = new byte[out.width * out.height];
        out.tone = new byte[out.stuff.length];
        out.places = new int[quads * 4];
        out.straight = blade ? new float[out.stuff.length * 2] : null;
        int place = 0;
        for (int i = 0; i < all.size(); i++) {
            Raw r = all.get(i);
            if (r.blade != blade) {
                continue;
            }
            for (int y = 0; y < r.height; y++) {
                System.arraycopy(r.stuff, y * r.width, out.stuff, (top[i] + y) * out.width, r.width);
                System.arraycopy(r.tone, y * r.width, out.tone, (top[i] + y) * out.width, r.width);
            }
            for (int q = 0; q < r.rows.length; q += Raw.ROW) {
                out.places[place++] = r.rows[q + 8];
                out.places[place++] = top[i] + r.rows[q + 9];
                out.places[place++] = r.rows[q + 10];
                out.places[place++] = r.rows[q + 11];
                if (blade) {
                    straighten(out, r, q, top[i]);
                }
            }
        }
        List<List<float[]>> corners = new ArrayList<>();
        List<List<float[]>> lit = new ArrayList<>();
        for (int j = 0; j < joints; j++) {
            corners.add(new ArrayList<>());
            lit.add(new ArrayList<>());
        }
        for (Piece p : pieces) {
            int i = files.indexOf(p.file);
            Raw r = all.get(i);
            for (int q = 0; r.blade == blade && q < r.rows.length; q += Raw.ROW) {
                for (int k = 0; k < 4; k++) {
                    float[] c = corner(out, r, q, k, top[i], p);
                    corners.get(p.joint).add(c);
                    if (r.rows[q + 12] == Stuff.BLADE.ordinal()) {
                        lit.get(p.joint).add(c);
                    }
                }
            }
        }
        for (int j = 0; j < joints; j++) {
            out.corners[j] = flat(corners.get(j));
            out.lit[j] = flat(lit.get(j));
        }
        return out;
    }

    private static Part flat(List<float[]> all) {
        // Everything but the place in the picture.
        record Corner(float x, float y, float z, float nx, float ny, float nz, float mirror, float upX, float upY, float upZ) {
        }
        Map<Corner, Integer> known = new HashMap<>();
        float[] out = new float[all.size() * STRIDE];
        int[] same = new int[all.size()];
        int[] firsts = new int[all.size()];
        for (int i = 0; i < all.size(); i++) {
            float[] c = all.get(i);
            System.arraycopy(c, 0, out, i * STRIDE, STRIDE);
            int number = known.size();
            Integer before = known.putIfAbsent(new Corner(c[0], c[1], c[2], c[3], c[4], c[5], c[8], c[9], c[10], c[11]), number);
            if (before == null) {
                firsts[number] = i * STRIDE;
            }
            same[i] = before == null ? number : before;
        }
        return new Part(out, same, Arrays.copyOf(firsts, known.size()));
    }

    private static float[] corner(Sheet sheet, Raw r, int q, int k, int top, Piece piece) {
        float way = piece.turned ? -1 : 1;
        int p = r.rows[q + k];
        int n = r.rows[q + 4 + k];
        // Half a pixel inside its place, so that a neighbour never shows at the seams.
        float u = r.rows[q + 8] + (k == 1 || k == 2 ? r.rows[q + 10] - 0.5F : 0.5F);
        float v = top + r.rows[q + 9] + (k > 1 ? r.rows[q + 11] - 0.5F : 0.5F);
        return new float[] {r.points[0][p] * way + (float) piece.x, r.points[1][p] + (float) piece.y, r.points[2][p] * way,
            r.normals[0][n] * way, r.normals[1][n], r.normals[2][n] * way, u / sheet.width, v / sheet.height,
            r.rows[q + 13 + k] / 255F, r.up[0][p] * way, r.up[1][p], r.up[2][p] * way};
    }

    /** The game splits a surface from its first to its third corner, and so does this. */
    private static void straighten(Sheet out, Raw r, int q, int top) {
        int wide = r.rows[q + 10];
        int high = r.rows[q + 11];
        for (int j = 0; j < high; j++) {
            for (int i = 0; i < wide; i++) {
                float a = (i + 0.5F) / wide;
                float b = (j + 0.5F) / high;
                int at = ((top + r.rows[q + 9] + j) * out.width + r.rows[q + 8] + i) * 2;
                for (int k = 0; k < 2; k++) {
                    float[] s = r.points[3 + k];
                    float c0 = s[r.rows[q]];
                    float c1 = s[r.rows[q + 1]];
                    float c2 = s[r.rows[q + 2]];
                    float c3 = s[r.rows[q + 3]];
                    out.straight[at + k] = a >= b ? c0 + a * (c1 - c0) + b * (c2 - c1) : c0 + b * (c3 - c0) + a * (c2 - c3);
                }
            }
        }
    }

    private static Raw read(String name) {
        String path = "/vista/knives/" + name + ".gz";
        try (InputStream file = KnifeMesh.class.getResourceAsStream(path)) {
            if (file == null) {
                throw new IllegalStateException("There is no knife " + path);
            }
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(new GZIPInputStream(file).readAllBytes()));
            int width = in.readUnsignedShort();
            int height = in.readUnsignedShort();
            float[][] points = new float[5][in.readUnsignedShort()];
            float[][] normals = new float[3][in.readUnsignedShort()];
            int[] rows = new int[in.readUnsignedShort() * Raw.ROW];
            for (float[] axis : points) {
                for (int i = 0; i < axis.length; i++) {
                    axis[i] = in.readShort() * SCALE;
                }
            }
            for (float[] axis : normals) {
                for (int i = 0; i < axis.length; i++) {
                    axis[i] = in.readByte();
                }
            }
            unit(normals);
            boolean blade = false;
            for (int i = 0; i < rows.length; i++) {
                rows[i] = i % Raw.ROW < 10 ? in.readUnsignedShort() : in.readUnsignedByte();
                blade |= i % Raw.ROW == 12 && rows[i] == Stuff.BLADE.ordinal();
            }
            float[][] up = new float[3][points[0].length];
            for (int q = 0; q < rows.length; q += Raw.ROW) {
                for (int k = 0; k < 4; k++) {
                    for (int a = 0; a < 3; a++) {
                        up[a][rows[q + k]] += normals[a][rows[q + 4 + k]];
                    }
                }
            }
            unit(up);
            return new Raw(width, height, points, normals, up, rows, plane(in, width, height, rows), plane(in, width, height, rows), blade);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void unit(float[][] v) {
        for (int i = 0; i < v[0].length; i++) {
            float l = (float) Math.sqrt(v[0][i] * v[0][i] + v[1][i] * v[1][i] + v[2][i] * v[2][i]);
            for (int a = 0; a < 3; a++) {
                v[a][i] = l < 1e-6F ? a == 2 ? 1 : 0 : v[a][i] / l;
            }
        }
    }

    /** One number for each pixel, saved surface by surface as the difference to what its neighbours let expect. */
    private static byte[] plane(DataInputStream in, int width, int height, int[] rows) throws IOException {
        byte[] out = new byte[width * height];
        for (int q = 8; q < rows.length; q += Raw.ROW) {
            int wide = rows[q + 2];
            byte[] bytes = in.readNBytes(wide * rows[q + 3]);
            for (int i = 0; i < bytes.length; i++) {
                int x = i % wide;
                int y = i / wide;
                int at = (rows[q + 1] + y) * width + rows[q] + x;
                int left = x > 0 ? out[at - 1] : 0;
                int above = y > 0 ? out[at - width] : 0;
                int both = x > 0 && y > 0 ? out[at - width - 1] : 0;
                int guess = x == 0 ? above : y == 0 ? left
                        : Math.max(Math.min(left, above), Math.min(Math.max(left, above), left + above - both));
                out[at] = (byte) (guess + bytes[i]);
            }
        }
        return out;
    }
}
