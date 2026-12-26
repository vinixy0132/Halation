package com.vinixy.vista.core;

import com.vinixy.vista.core.Weapons.Kind;
import java.util.Arrays;

/** Paints a knife as a picture for the menu, the way the game draws it. See-through around the knife. */
public final class KnifePicture {
    /** The colours of a knife at one moment: the blade with its pattern, and all other parts. */
    public record Paint(FinishPaint.Picture blade, FinishPaint.Picture body) {
        /** soft: for small pictures. */
        public static Paint of(Knife knife, Finish finish, int seed, double wear, boolean soft) {
            FinishPaint paint = FinishPaint.knife(knife, finish, seed, wear, soft);
            return new Paint(paint.dressed(paint.at(0)), paint.body());
        }
    }

    /** Pixels are painted this many times finer in both directions, for soft edges. */
    private static final int FINE = 2;
    private static final int[] ROOM = KnifeShine.pixels();

    private final Knife knife;
    private final Paint paint;
    /** What is being drawn right now. */
    private FinishPaint.Picture skin;
    private final int width;
    private final int height;
    private final int[] pixels;
    private final double[] depth;
    private final double zoom;

    private KnifePicture(Knife knife, Paint paint, int width, int height, double zoom) {
        this.knife = knife;
        this.paint = paint;
        this.width = width * FINE;
        this.height = height * FINE;
        this.zoom = zoom;
        pixels = new int[this.width * this.height];
        depth = new double[pixels.length];
        Arrays.fill(depth, Double.MAX_VALUE);
    }

    /** The open knife from the side, filling the picture. turn is a few degrees that move the light on it. */
    public static int[] tile(Knife knife, Paint paint, double turn, int width, int height) {
        double[] b = KnifeModel.bounds(knife);
        KnifePicture p = new KnifePicture(knife, paint, width, height, Math.min(width, height) * FINE * 1.55);
        double[] m = moved(0, 0, -2);
        m = times(m, turned(1, 14 + turn));
        m = times(m, turned(0, 8));
        m = times(m, turned(2, -45));
        m = times(m, sized(1 / 96.0));
        p.draw(times(m, moved(-(b[0] + b[3]) / 2, -(b[1] + b[4]) / 2, 0)), new double[2]);
        return p.smooth();
    }

    /** What you see in the game that many seconds after you began to inspect. */
    public static int[] inspect(Knife knife, Paint paint, Inspect.Style style, double seconds, int width, int height) {
        KnifePicture p = new KnifePicture(knife, paint, width, height, height * FINE / 2.0 / Math.tan(Math.toRadians(35)));
        InspectPose pose = Inspect.pose(style, Kind.SWORD, knife, seconds).plus(KnifeMoves.rest(knife), 1);
        double[] grip = WeaponPivot.of(Kind.SWORD);
        double[] r = pose.matrix();
        double[] m = moved(0.56 + pose.x() + grip[0], -0.52 + pose.y() + grip[1], -0.72 + pose.z() + grip[2]);
        m = times(m, new double[] {r[0], r[1], r[2], 0, r[3], r[4], r[5], 0, r[6], r[7], r[8], 0, 0, 0, 0, 1});
        m = times(m, moved(-grip[0], -grip[1], -grip[2]));
        // The place that the game's own models give a sword in the hand.
        m = times(m, moved(1.13 / 16, 3.2 / 16, 1.13 / 16));
        m = times(m, turned(1, -90));
        m = times(m, turned(2, 25));
        m = times(m, sized(0.68));
        double[] at = KnifeModel.place(knife, true, 1);
        m = times(m, moved(at[3] - 0.5, at[4] - 0.5, 0));
        m = times(m, turned(2, -45));
        m = times(m, sized(at[0]));
        m = times(m, moved(-at[1], -at[2], 0));
        double[] hinges = Inspect.hinges(style, knife, seconds);
        p.draw(m, hinges);
        if (knife == Knife.DAGGERS) {
            // The other fist is the mirror image. Both sides of the blade are alike, so nothing has to be turned inside out.
            for (int i = 0; i < 3; i++) {
                m[i] = -m[i];
            }
            m[3] = -m[3];
            for (int i = 0; i < 3; i++) {
                m[i * 4 + 2] = -m[i * 4 + 2];
            }
            p.draw(m, hinges);
        }
        return p.smooth();
    }

    private void draw(double[] view, double[] hinges) {
        double[][] placed = knife.placed(hinges[0], hinges[1]);
        for (int j = 0; j < placed.length; j++) {
            double[] q = placed[j];
            double[] m = times(view, new double[] {q[0], -q[1], 0, q[2], q[1], q[0], 0, q[3], 0, 0, 1, 0, 0, 0, 0, 1});
            skin = paint.blade;
            draw(m, KnifeModel.of(knife).blade(j).all());
            skin = paint.body;
            draw(m, KnifeModel.of(knife).body(j).all());
        }
    }

    private void draw(double[] m, float[] part) {
        double[][] corner = new double[4][];
        for (int i = 0; i < part.length; i += KnifeMesh.STRIDE) {
            corner[i / KnifeMesh.STRIDE % 4] = seen(m, part, i);
            if (i / KnifeMesh.STRIDE % 4 == 3) {
                side(corner[0], corner[1], corner[2]);
                side(corner[0], corner[2], corner[3]);
            }
        }
    }

    /** A corner on the screen: x, y, distance, u, v, light, and where and how strongly it mirrors. Null behind the eye. */
    private double[] seen(double[] m, float[] p, int i) {
        double x = m[0] * p[i] + m[1] * p[i + 1] + m[2] * p[i + 2] + m[3];
        double y = m[4] * p[i] + m[5] * p[i + 1] + m[6] * p[i + 2] + m[7];
        double z = m[8] * p[i] + m[9] * p[i + 1] + m[10] * p[i + 2] + m[11];
        if (z > -0.05) {
            return null;
        }
        double nx = m[0] * p[i + 3] + m[1] * p[i + 4] + m[2] * p[i + 5];
        double ny = m[4] * p[i + 3] + m[5] * p[i + 4] + m[6] * p[i + 5];
        double nz = m[8] * p[i + 3] + m[9] * p[i + 4] + m[10] * p[i + 5];
        double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= l;
        ny /= l;
        nz /= l;
        double light = 0.4 + 0.6 * (Math.max(0, nx * 0.16 + ny * 0.8 - nz * 0.57) + Math.max(0, -nx * 0.16 + ny * 0.8 + nz * 0.57));
        float[] uv = new float[2];
        KnifeShine.place((float) x, (float) y, (float) z, (float) nx, (float) ny, (float) nz, uv);
        return new double[] {width / 2.0 - x / z * zoom, height / 2.0 + y / z * zoom, -z, p[i + 6], p[i + 7],
            Math.min(1, light), uv[0], uv[1], p[i + 8] * 0.9};
    }

    private void side(double[] a, double[] b, double[] c) {
        if (a == null || b == null || c == null) {
            return;
        }
        double area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
        if (area > -1e-9) {
            return;
        }
        int x0 = (int) Math.max(0, Math.floor(Math.min(a[0], Math.min(b[0], c[0]))));
        int x1 = (int) Math.min(width - 1, Math.max(a[0], Math.max(b[0], c[0])));
        int y0 = (int) Math.max(0, Math.floor(Math.min(a[1], Math.min(b[1], c[1]))));
        int y1 = (int) Math.min(height - 1, Math.max(a[1], Math.max(b[1], c[1])));
        double[] v = new double[9];
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                double px = x + 0.5;
                double py = y + 0.5;
                double wa = ((b[0] - px) * (c[1] - py) - (b[1] - py) * (c[0] - px)) / area;
                double wb = ((c[0] - px) * (a[1] - py) - (c[1] - py) * (a[0] - px)) / area;
                double wc = 1 - wa - wb;
                if (wa < -1e-6 || wb < -1e-6 || wc < -1e-6) {
                    continue;
                }
                double z = 1 / (wa / a[2] + wb / b[2] + wc / c[2]);
                if (z < depth[y * width + x]) {
                    depth[y * width + x] = z;
                    for (int k = 3; k < 9; k++) {
                        v[k] = (wa * a[k] / a[2] + wb * b[k] / b[2] + wc * c[k] / c[2]) * z;
                    }
                    pixels[y * width + x] = color(v);
                }
            }
        }
    }

    private int color(double[] v) {
        int at = pick(v[3], v[4], skin.size(), skin.rows());
        int own = Colors.mix(0xFF000000, skin.color()[at], Math.min(1, v[5]));
        int glow = skin.glow()[at];
        own = Colors.mix(own, glow | 0xFF000000, (glow >>> 24) / 255.0);
        double shine = (ROOM[pick(v[6], v[7], KnifeShine.SIZE, KnifeShine.SIZE)] >>> 24) * v[8];
        int out = 255;
        for (int shift = 16; shift >= 0; shift -= 8) {
            out = out << 8 | (int) Math.min(255, (own >> shift & 255) + shine);
        }
        return out;
    }

    private static int pick(double u, double v, int wide, int high) {
        return Math.clamp((int) (v * high), 0, high - 1) * wide + Math.clamp((int) (u * wide), 0, wide - 1);
    }

    private int[] smooth() {
        int w = width / FINE;
        int[] out = new int[w * (height / FINE)];
        for (int i = 0; i < out.length; i++) {
            int a = 0;
            int r = 0;
            int g = 0;
            int b = 0;
            for (int k = 0; k < FINE * FINE; k++) {
                int c = pixels[(i / w * FINE + k / FINE) * width + i % w * FINE + k % FINE];
                if (c != 0) {
                    a++;
                    r += c >> 16 & 255;
                    g += c >> 8 & 255;
                    b += c & 255;
                }
            }
            out[i] = a == 0 ? 0 : a * 255 / (FINE * FINE) << 24 | r / a << 16 | g / a << 8 | b / a;
        }
        return out;
    }

    private static double[] times(double[] a, double[] b) {
        double[] out = new double[16];
        for (int i = 0; i < 16; i++) {
            for (int k = 0; k < 4; k++) {
                out[i] += a[i / 4 * 4 + k] * b[k * 4 + i % 4];
            }
        }
        return out;
    }

    private static double[] moved(double x, double y, double z) {
        return new double[] {1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z, 0, 0, 0, 1};
    }

    private static double[] sized(double s) {
        return new double[] {s, 0, 0, 0, 0, s, 0, 0, 0, 0, s, 0, 0, 0, 0, 1};
    }

    /** Around x, y or z. */
    private static double[] turned(int axis, double degrees) {
        double c = Math.cos(Math.toRadians(degrees));
        double s = Math.sin(Math.toRadians(degrees));
        return axis == 0 ? new double[] {1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0, 0, 0, 0, 1}
                : axis == 1 ? new double[] {c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0, 0, 0, 0, 1}
                : new double[] {c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
    }
}
