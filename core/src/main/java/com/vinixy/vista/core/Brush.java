package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;

/** Places atlas sprites in the world as quads. */
public final class Brush {
    /** Receives four corners per quad. */
    @FunctionalInterface
    public interface Sink {
        void vertex(double x, double y, double z, float u, float v, int argb);

        /** The same with the direction the surface faces there, which makes round things look round. */
        default void vertex(double x, double y, double z, float u, float v, int argb, double nx, double ny, double nz) {
            vertex(x, y, z, u, v, argb);
        }

        /** The next corner throws back this much of the world, from 0 to 1, in this colour. */
        default void polished(float much, int color) {
        }

        /**
         * A whole model at once, white or with a colour for each point. Returns false without drawing when it has to come
         * corner by corner.
         */
        default boolean mould(Mould model, int[] tint) {
            return false;
        }
    }

    /** Corners of plain pieces that are as thin as paper have this u. */
    public static final float THIN = Sprite.SOLID.u(Motes.Speck.THIN);

    private final Sink sink;
    /** A plain white spot of the texture, for shapes that bring their own colours. */
    final Region plain;
    private double rightX = 1;
    private double rightZ;
    private double upX;
    private double upY = 1;
    private double upZ;

    /** For the atlas of soft sprites. */
    public Brush(Sink sink) {
        this(sink, Sprite.SOLID);
    }

    public Brush(Sink sink, Region plain) {
        this.sink = sink;
        this.plain = plain;
    }

    /** The same brush with everything shifted. */
    public Brush moved(double dx, double dy, double dz) {
        return through((x, y, z, u, v, argb) -> sink.vertex(x + dx, y + dy, z + dz, u, v, argb));
    }

    /** The same brush with everything made smaller and then shifted. */
    Brush moved(double dx, double dy, double dz, double size) {
        return size == 1 ? moved(dx, dy, dz)
                : through((x, y, z, u, v, argb) -> sink.vertex(x * size + dx, y * size + dy, z * size + dz, u, v, argb));
    }

    /** The same view and texture, but everything goes to this sink. */
    Brush through(Sink other) {
        Brush b = new Brush(other, plain);
        b.rightX = rightX;
        b.rightZ = rightZ;
        b.upX = upX;
        b.upY = upY;
        b.upZ = upZ;
        return b;
    }

    /** Yaw and pitch of the camera in degrees, as Minecraft counts them. Billboards then face the viewer. */
    public Brush facing(float yaw, float pitch) {
        double a = Math.toRadians(yaw);
        double b = Math.toRadians(pitch);
        rightX = -Math.cos(a);
        rightZ = -Math.sin(a);
        upX = -Math.sin(a) * Math.sin(b);
        upY = Math.cos(b);
        upZ = Math.cos(a) * Math.sin(b);
        return this;
    }

    /** How much a wall that looks this way is seen from the side: 0 from its front or back, 1 along it. */
    double beside(double x, double z) {
        return Math.min(1, Math.abs(x * rightX + z * rightZ));
    }

    void raw(double x, double y, double z, float u, float v, int argb) {
        sink.vertex(x, y, z, u, v, argb);
    }

    /** A corner of something round, with the direction it faces. */
    void smooth(double x, double y, double z, float u, float v, int argb, double nx, double ny, double nz) {
        sink.vertex(x, y, z, u, v, argb, nx, ny, nz);
    }

    void polished(float much, int color) {
        sink.polished(much, color);
    }

    boolean mould(Mould model, int[] tint) {
        return sink.mould(model, tint);
    }

    public void point(Region s, double x, double y, double z, double u, double v, int argb) {
        sink.vertex(x, y, z, s.u(u), s.v(v), argb);
    }

    public void billboard(Region s, double x, double y, double z, double size, double turn, int argb) {
        if (argb >>> 24 < 3 || size <= 0) {
            return;
        }
        double c = Math.cos(turn) * size;
        double n = Math.sin(turn) * size;
        corner(s, x, y, z, -c + n, -n - c, 0, 1, argb);
        corner(s, x, y, z, c + n, n - c, 1, 1, argb);
        corner(s, x, y, z, c - n, n + c, 1, 0, argb);
        corner(s, x, y, z, -c - n, -n + c, 0, 0, argb);
    }

    private void corner(Region s, double x, double y, double z, double right, double up, double u, double v, int argb) {
        point(s, x + rightX * right + upX * up, y + upY * up, z + rightZ * right + upZ * up, u, v, argb);
    }

    /** Like a billboard, but it stays upright and may be higher than wide. */
    public void streak(Region s, double x, double y, double z, double wide, double high, int argb) {
        if (argb >>> 24 < 3) {
            return;
        }
        double rx = rightX * wide;
        double rz = rightZ * wide;
        point(s, x - rx, y - high, z - rz, 0, 1, argb);
        point(s, x + rx, y - high, z + rz, 1, 1, argb);
        point(s, x + rx, y + high, z + rz, 1, 0, argb);
        point(s, x - rx, y + high, z - rz, 0, 0, argb);
    }

    /** Lies flat, visible from above. */
    public void ground(Region s, double x, double y, double z, double size, double turn, int argb) {
        if (argb >>> 24 < 3) {
            return;
        }
        double c = Math.cos(turn) * size;
        double n = Math.sin(turn) * size;
        point(s, x - c + n, y, z - n - c, 0, 0, argb);
        point(s, x - c - n, y, z - n + c, 0, 1, argb);
        point(s, x + c - n, y, z + n + c, 1, 1, argb);
        point(s, x + c + n, y, z + n - c, 1, 0, argb);
    }

    /** A ring of plain quads joining two circles around the vertical axis. */
    public void lathe(int sides, double r1, double y1, double r2, double y2, int c1, int c2) {
        for (int i = 0; i < sides; i++) {
            double a = Math.TAU * i / sides;
            double b = Math.TAU * (i + 1) / sides;
            point(Sprite.SOLID, Math.cos(a) * r1, y1, Math.sin(a) * r1, 0.5, 0.5, c1);
            point(Sprite.SOLID, Math.cos(b) * r1, y1, Math.sin(b) * r1, 0.5, 0.5, c1);
            point(Sprite.SOLID, Math.cos(b) * r2, y2, Math.sin(b) * r2, 0.5, 0.5, c2);
            point(Sprite.SOLID, Math.cos(a) * r2, y2, Math.sin(a) * r2, 0.5, 0.5, c2);
        }
    }

    /** A flat card facing any way: yaw turns it around the vertical axis, tilt leans it over. */
    public void card(Region s, double x, double y, double z, double size, double yaw, double tilt, int argb) {
        if (argb >>> 24 < 3) {
            return;
        }
        double rx = Math.cos(yaw) * size;
        double rz = Math.sin(yaw) * size;
        double ux = -Math.sin(yaw) * Math.sin(tilt) * size;
        double uy = Math.cos(tilt) * size;
        double uz = Math.cos(yaw) * Math.sin(tilt) * size;
        point(s, x - rx - ux, y - uy, z - rz - uz, 0, 1, argb);
        point(s, x + rx - ux, y - uy, z + rz - uz, 1, 1, argb);
        point(s, x + rx + ux, y + uy, z + rz + uz, 1, 0, argb);
        point(s, x - rx + ux, y + uy, z - rz + uz, 0, 0, argb);
    }

    /** A ball of light that needs no viewing direction: soft cards crossing in the middle. */
    public void orb(double x, double y, double z, double size, int argb) {
        for (int i = 0; i < 4; i++) {
            card(Sprite.GLOW, x, y, z, size, Math.PI * i / 4, 0, Colors.fade(argb, 0.4));
        }
        ground(Sprite.GLOW, x, y, z, size, 0, Colors.fade(argb, 0.4));
    }

    /** A round tube. Each point is x, y, z and radius; each colour belongs to the point with the same number. */
    public void tube(Region s, double[][] path, int[] colors, int sides) {
        double[] n = null;
        double[][] before = null;
        for (int i = 0; i < path.length; i++) {
            double[] a = path[Math.max(0, i - 1)];
            double[] b = path[Math.min(path.length - 1, i + 1)];
            double[] t = unit(b[0] - a[0], b[1] - a[1], b[2] - a[2]);
            if (n == null) {
                n = Math.abs(t[1]) < 0.9 ? new double[] {0, 1, 0} : new double[] {1, 0, 0};
            }
            // Carrying the previous direction along keeps the tube from twisting.
            double along = n[0] * t[0] + n[1] * t[1] + n[2] * t[2];
            n = unit(n[0] - t[0] * along, n[1] - t[1] * along, n[2] - t[2] * along);
            double[] m = {t[1] * n[2] - t[2] * n[1], t[2] * n[0] - t[0] * n[2], t[0] * n[1] - t[1] * n[0]};
            double[][] ring = new double[sides + 1][];
            for (int k = 0; k <= sides; k++) {
                double angle = Math.TAU * k / sides;
                double c = Math.cos(angle) * path[i][3];
                double d = Math.sin(angle) * path[i][3];
                ring[k] = new double[] {path[i][0] + n[0] * c + m[0] * d, path[i][1] + n[1] * c + m[1] * d,
                    path[i][2] + n[2] * c + m[2] * d};
            }
            join(s, before, ring, i, path.length, i == 0 ? 0 : colors[i - 1], colors[i]);
            before = ring;
        }
    }

    /** Stacked level ellipses. Each ring is centre x, y, centre z, radius along x, radius along z. */
    public void loft(Region s, double[][] rings, int[] colors, int sides) {
        double[][] before = null;
        for (int i = 0; i < rings.length; i++) {
            double[] r = rings[i];
            double[][] ring = new double[sides + 1][];
            for (int k = 0; k <= sides; k++) {
                double angle = Math.TAU * k / sides;
                ring[k] = new double[] {r[0] + Math.cos(angle) * r[3], r[1], r[2] + Math.sin(angle) * r[4]};
            }
            join(s, before, ring, i, rings.length, i == 0 ? 0 : colors[i - 1], colors[i]);
            before = ring;
        }
    }

    private void join(Region s, double[][] a, double[][] b, int index, int count, int colorA, int colorB) {
        if (a == null) {
            return;
        }
        int sides = a.length - 1;
        double va = (index - 1.0) / (count - 1);
        double vb = (double) index / (count - 1);
        for (int k = 0; k < sides; k++) {
            double ua = (double) k / sides;
            double ub = (k + 1.0) / sides;
            point(s, a[k][0], a[k][1], a[k][2], ua, va, colorA);
            point(s, a[k + 1][0], a[k + 1][1], a[k + 1][2], ub, va, colorA);
            point(s, b[k + 1][0], b[k + 1][1], b[k + 1][2], ub, vb, colorB);
            point(s, b[k][0], b[k][1], b[k][2], ua, vb, colorB);
        }
    }

    /** A long crystal: pointed at both ends, thickest a third of the way along. */
    public void shard(double x, double y, double z, double dx, double dy, double dz, double length, double radius,
                      int argb) {
        double[] t = unit(dx, dy, dz);
        double[] n = Math.abs(t[1]) < 0.9 ? unit(-t[2], 0, t[0]) : new double[] {1, 0, 0};
        double[] m = {t[1] * n[2] - t[2] * n[1], t[2] * n[0] - t[0] * n[2], t[0] * n[1] - t[1] * n[0]};
        int sides = 5;
        double waist = length * 0.34;
        for (int k = 0; k < sides; k++) {
            double a = Math.TAU * k / sides;
            double b = Math.TAU * (k + 1) / sides;
            // Each face gets its own shade, which is what makes it read as cut stone.
            int face = Colors.mix(argb, k % 2 == 0 ? argb | 0xFFFFFF : argb & 0xFF000000, k % 2 == 0 ? 0.45 : 0.12);
            for (int end = 0; end <= 1; end++) {
                int tint = end == 0 ? Colors.mix(face, face & 0xFF000000, 0.22) : face;
                for (int c = 0; c < 4; c++) {
                    double angle = c == 0 ? a : b;
                    boolean tip = c >= 2;
                    double r = tip ? 0 : radius;
                    double at = tip ? end * length : waist;
                    point(Sprite.SOLID, x + t[0] * at + (n[0] * Math.cos(angle) + m[0] * Math.sin(angle)) * r,
                            y + t[1] * at + (n[1] * Math.cos(angle) + m[1] * Math.sin(angle)) * r,
                            z + t[2] * at + (n[2] * Math.cos(angle) + m[2] * Math.sin(angle)) * r, 0.5, 0.5, tint);
                }
            }
        }
    }

    private static double[] unit(double x, double y, double z) {
        double length = Math.max(1e-9, Math.sqrt(x * x + y * y + z * z));
        return new double[] {x / length, y / length, z / length};
    }

    /** A brush for something small that is turned around the vertical axis, then leaned over, then put in its place. */
    public Brush placed(double x, double y, double z, double turn, double lean) {
        double c = Math.cos(turn);
        double n = Math.sin(turn);
        double lc = Math.cos(lean);
        double ln = Math.sin(lean);
        return new Brush(new Sink() {
            @Override
            public void vertex(double px, double py, double pz, float u, float v, int argb) {
                double ax = px * c - pz * n;
                sink.vertex(x + ax * lc - py * ln, y + ax * ln + py * lc, z + px * n + pz * c, u, v, argb);
            }

            @Override
            public void vertex(double px, double py, double pz, float u, float v, int argb, double nx, double ny, double nz) {
                double ax = px * c - pz * n;
                double anx = nx * c - nz * n;
                sink.vertex(x + ax * lc - py * ln, y + ax * ln + py * lc, z + px * n + pz * c, u, v, argb,
                        anx * lc - ny * ln, anx * ln + ny * lc, nx * n + nz * c);
            }

            @Override
            public void polished(float much, int color) {
                sink.polished(much, color);
            }
        }, plain);
    }

    /** A flat ring around the vertical axis. */
    public void disc(int sides, double inner, double outer, double y, int c1, int c2) {
        lathe(sides, inner, y, outer, y, c1, c2);
    }
}
