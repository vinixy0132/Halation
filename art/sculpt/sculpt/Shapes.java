package sculpt;

/** Distances to simple shapes, negative inside. All sizes are in 1/32 block, and y points down like in the game's models. */
final class Shapes {
    interface Shape {
        double at(double x, double y, double z);
    }

    private Shapes() {
    }

    static double length(double x, double y, double z) {
        return Math.sqrt(x * x + y * y + z * z);
    }

    static double clamp(double v, double low, double high) {
        return v < low ? low : v > high ? high : v;
    }

    static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    static double smooth(double from, double to, double v) {
        double t = clamp((v - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Joins two shapes with a soft seam of width k. */
    static double join(double a, double b, double k) {
        double h = Math.max(0, k - Math.abs(a - b)) / k;
        return Math.min(a, b) - h * h * k / 4;
    }

    /** What two shapes have in common, with a rounded edge. */
    static double both(double a, double b, double k) {
        return -join(-a, -b, k);
    }

    static double ball(double x, double y, double z, double r) {
        return length(x, y, z) - r;
    }

    static double egg(double x, double y, double z, double a, double b, double c) {
        double k0 = length(x / a, y / b, z / c);
        double k1 = length(x / a / a, y / b / b, z / c / c);
        return k1 < 1e-9 ? -Math.min(a, Math.min(b, c)) : k0 * (k0 - 1) / k1;
    }

    static double box(double x, double y, double z, double a, double b, double c, double round) {
        double dx = Math.abs(x) - a + round;
        double dy = Math.abs(y) - b + round;
        double dz = Math.abs(z) - c + round;
        return length(Math.max(0, dx), Math.max(0, dy), Math.max(0, dz)) + Math.min(0, Math.max(dx, Math.max(dy, dz))) - round;
    }

    static double box2(double x, double y, double a, double b) {
        double dx = Math.abs(x) - a;
        double dy = Math.abs(y) - b;
        return Math.hypot(Math.max(0, dx), Math.max(0, dy)) + Math.min(0, Math.max(dx, dy));
    }

    /** Around the y axis. */
    static double ring(double x, double y, double z, double big, double small) {
        return Math.hypot(Math.hypot(x, z) - big, y) - small;
    }

    /** Between two points, with its own radius at each. */
    static double rod(double x, double y, double z, double[] a, double[] b, double ra, double rb) {
        double bx = b[0] - a[0];
        double by = b[1] - a[1];
        double bz = b[2] - a[2];
        double px = x - a[0];
        double py = y - a[1];
        double pz = z - a[2];
        double t = clamp((px * bx + py * by + pz * bz) / Math.max(1e-9, bx * bx + by * by + bz * bz), 0, 1);
        return length(px - bx * t, py - by * t, pz - bz * t) - ra - (rb - ra) * t;
    }

    /** The place along a chain of points (each x, y, z, radius) that is closest: distance to its skin and how far along, 0 to 1. */
    static double[] along(double x, double y, double z, double[][] way) {
        double least = 1e9;
        double at = 0;
        for (int i = 0; i + 1 < way.length; i++) {
            double[] a = way[i];
            double[] b = way[i + 1];
            double bx = b[0] - a[0];
            double by = b[1] - a[1];
            double bz = b[2] - a[2];
            double t = clamp(((x - a[0]) * bx + (y - a[1]) * by + (z - a[2]) * bz) / Math.max(1e-9, bx * bx + by * by + bz * bz), 0, 1);
            double d = length(x - a[0] - bx * t, y - a[1] - by * t, z - a[2] - bz * t) - a[3] - (b[3] - a[3]) * t;
            if (d < least) {
                least = d;
                at = (i + t) / (way.length - 1);
            }
        }
        return new double[] {least, at};
    }

    /** A smooth curve through points of any number of values. */
    static double[][] curve(double[][] p, int steps) {
        double[][] out = new double[steps + 1][p[0].length];
        for (int i = 0; i <= steps; i++) {
            double at = (double) i / steps * (p.length - 1);
            int k = Math.min(p.length - 2, (int) at);
            double t = at - k;
            double[] a = p[Math.max(0, k - 1)];
            double[] b = p[k];
            double[] c = p[k + 1];
            double[] d = p[Math.min(p.length - 1, k + 2)];
            for (int j = 0; j < b.length; j++) {
                out[i][j] = 0.5 * (2 * b[j] + (c[j] - a[j]) * t + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * t * t
                        + (3 * b[j] - a[j] - 3 * c[j] + d[j]) * t * t * t);
            }
        }
        return out;
    }

    /** Distance to a closed outline on a plane. */
    static double outline(double x, double y, double[][] p) {
        double least = 1e18;
        boolean in = false;
        for (int i = 0, j = p.length - 1; i < p.length; j = i++) {
            double ex = p[j][0] - p[i][0];
            double ey = p[j][1] - p[i][1];
            double wx = x - p[i][0];
            double wy = y - p[i][1];
            double t = clamp((wx * ex + wy * ey) / Math.max(1e-12, ex * ex + ey * ey), 0, 1);
            double dx = wx - ex * t;
            double dy = wy - ey * t;
            least = Math.min(least, dx * dx + dy * dy);
            if (p[i][1] > y != p[j][1] > y && x < ex * (y - p[i][1]) / ey + p[i][0]) {
                in = !in;
            }
        }
        return in ? -Math.sqrt(least) : Math.sqrt(least);
    }

    /** Gives an outline thickness, with rounded edges. */
    static double slab(double outline, double z, double half, double round) {
        double dx = outline + round;
        double dz = Math.abs(z) - half + round;
        return Math.hypot(Math.max(0, dx), Math.max(0, dz)) + Math.min(0, Math.max(dx, dz)) - round;
    }

    /** Distance from the middle for outlines between a circle (n = 2) and a square (large n). */
    static double squarish(double x, double z, double n) {
        x = Math.abs(x);
        z = Math.abs(z);
        double m = Math.max(x, z);
        return m < 1e-9 ? 0 : m * Math.pow(Math.pow(x / m, n) + Math.pow(z / m, n), 1 / n);
    }

    static double[] turn(double x, double y, double angle) {
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        return new double[] {x * c + y * s, y * c - x * s};
    }

    /** The angle folded into one of n equal parts, counted from the middle of that part. */
    static double fold(double angle, int n) {
        double part = Math.TAU / n;
        return angle - Math.round(angle / part) * part;
    }

    // Noise

    static double random(int x, int y, int z, int salt) {
        long h = x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L;
        h = (h ^ h >>> 29) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 32) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) / (double) (1L << 53);
    }

    /** Soft blotches from 0 to 1. */
    static double noise(double x, double y, double z, int salt) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fy = y - iy;
        double fz = z - iz;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        fz = fz * fz * (3 - 2 * fz);
        double sum = 0;
        for (int i = 0; i < 8; i++) {
            double w = ((i & 1) == 0 ? 1 - fx : fx) * ((i & 2) == 0 ? 1 - fy : fy) * ((i & 4) == 0 ? 1 - fz : fz);
            sum += w * random(ix + (i & 1), iy + (i >> 1 & 1), iz + (i >> 2), salt);
        }
        return sum;
    }

    static double cloud(double x, double y, double z, int salt) {
        double sum = 0;
        double weight = 0.5;
        for (int i = 0; i < 4; i++) {
            sum += weight * noise(x, y, z, salt + i);
            x = x * 2.03 + 17.1;
            y = y * 2.03 + 9.7;
            z = z * 2.03 + 3.3;
            weight /= 2;
        }
        return sum / 0.9375;
    }

    /** Cells around scattered points: distance to the nearest and to the second nearest, and a number for the cell. */
    static double[] cells(double x, double y, double z, int salt) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        int iz = (int) Math.floor(z);
        double first = 9;
        double second = 9;
        double id = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                for (int k = -1; k <= 1; k++) {
                    double dx = ix + i + random(ix + i, iy + j, iz + k, salt) - x;
                    double dy = iy + j + random(ix + i, iy + j, iz + k, salt + 1) - y;
                    double dz = iz + k + random(ix + i, iy + j, iz + k, salt + 2) - z;
                    double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (d < first) {
                        second = first;
                        first = d;
                        id = random(ix + i, iy + j, iz + k, salt + 3);
                    } else if (d < second) {
                        second = d;
                    }
                }
            }
        }
        return new double[] {first, second, id};
    }
}
