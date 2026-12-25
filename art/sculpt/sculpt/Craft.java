package sculpt;

import static sculpt.Shapes.*;

/** Surfaces and ornaments that many models share. */
final class Craft {
    static final int GOLD = 0xF0A41E;

    private Craft() {
    }

    static void gold(Spot s) {
        s.metal(GOLD, 0.9);
        // Dust in the corners of old gold.
        s.light(0.94 + 0.12 * cloud(s.x * 0.8, s.y * 0.8, s.z * 0.8, 11));
    }

    static void silver(Spot s, int rgb) {
        s.metal(rgb, 0.9);
        s.light(0.95 + 0.08 * cloud(s.x * 0.8, s.y * 0.8, s.z * 0.8, 12));
    }

    /** Clear stone: dark and full of colour inside, with cut faces that catch the light one by one. */
    static void gem(Spot s, int deep, int bright, double mx, double my, double mz) {
        double up = -s.ny;
        double turn = Math.atan2(s.nx, s.nz);
        double face = random((int) Math.round(turn * 5), (int) Math.round(up * 5), 0, 21);
        s.color(deep).over(bright, 0.45 + 0.55 * face * (0.7 + 0.3 * up));
        double in = length(s.x - mx, s.y - my, s.z - mz);
        s.over(0xFFFFFF, 0.18 * smooth(0.35, 0.9, noise(s.x * 2.2, s.y * 2.2, s.z * 2.2, 22)) + (face > 0.8 ? 0.35 : 0));
        s.gloss = 0.9;
        s.wear = 0.8;
        s.shade = 0.55;
        s.light(1 - 0.02 * in);
    }

    /** A cut stone that points to -z, with a flat table on top. */
    static double cut(double x, double y, double z, double r, double high, int sides) {
        double a = Math.atan2(y, x);
        double p = Math.hypot(x, y);
        double q = p * Math.cos(fold(a, sides));
        double q2 = p * Math.cos(fold(a + Math.PI / sides, sides));
        double top = -z;
        double crown = (q - r + top * r / high * 0.75) * 0.8;
        double star = (q2 - r * 0.98 + top * r / high * 0.95) * 0.75;
        return Math.max(Math.max(crown, star), Math.max(q - r, Math.max(top - high * 0.72, z - high)));
    }

    /** Twisted cord: how far the surface at this angle around the cord and this place along it is raised. */
    static double rope(double around, double along, double deep) {
        return deep * (Math.abs(Math.sin((around + along) * 1.0)) - 0.5);
    }

    /** Distance to a vine that winds along u between v = -1 and 1, with a curl in every bend. One wave is 4 long. */
    static double vine(double u, double v) {
        double stem = Math.abs(v - 0.62 * Math.sin(u * Math.PI / 2)) * 0.72;
        double half = Math.floor(u / 2);
        double side = Math.floorMod((int) half, 2) == 0 ? 1 : -1;
        double cu = u - half * 2 - 1.05;
        double cv = v * side + 0.12;
        double r = Math.hypot(cu, cv);
        double a = Math.atan2(cv, cu);
        // A curl that winds once and a half inwards.
        double curl = 9;
        for (int k = 0; k < 3; k++) {
            double turn = a + Math.PI + k * Math.TAU;
            if (turn < 9.5) {
                curl = Math.min(curl, Math.abs(r - 0.1 - turn * 0.052));
            }
        }
        double leaf = Math.hypot((u - half * 2 - 0.15) * 0.7, (v * side - 0.72) * 1.3) - 0.17;
        return Math.min(Math.min(stem, curl), Math.max(leaf, 0));
    }

    /** Short soft hair that runs along (dx, dy, dz): raised by up to one. */
    static double fur(double x, double y, double z, double dx, double dy, double dz, double fine, int salt) {
        // Locks lean a little to one side or the other, so the hairs never line up like a grid.
        double sway = 0.9 * noise(x * 0.35, y * 0.35, z * 0.35, salt + 5);
        double along = x * dx + y * dy + z * dz;
        double qx = x - dx * along * 0.93 + sway;
        double qy = y - dy * along * 0.93;
        double qz = z - dz * along * 0.93 + sway * 0.6;
        // Thin crests side by side look like hairs, more than soft lumps do.
        double a = 1 - Math.abs(2 * noise(qx * fine, qy * fine, qz * fine, salt) - 1);
        double b = 1 - Math.abs(2 * noise(qx * fine * 2.1 + 9, qy * fine * 2.1, qz * fine * 2.1, salt + 1) - 1);
        double lump = noise(x * fine * 0.3, y * fine * 0.3, z * fine * 0.3, salt + 2);
        return 0.45 * a + 0.33 * b + 0.22 * lump;
    }

    /** Hair colours: hair is the height from fur(). */
    static void coat(Spot s, double hair, int deep, int middle, int light) {
        s.color(middle).over(deep, 0.6 * smooth(0.6, 0.3, hair)).over(light, 0.65 * smooth(0.58, 0.85, hair));
        s.shade = 0.6;
        s.gloss = 0.08;
    }

    /** A flat petal or leaf that grows from the middle along u: its distance, with v beside its middle line. */
    static double petal(double u, double v, double out, double from, double to, double wide, double bend, double thick) {
        double t = clamp((u - from) / (to - from), 0, 1);
        double half = wide * Math.pow(Math.sin(Math.PI * Math.pow(t * 0.95 + 0.05, 0.72)), 0.75);
        double plan = Math.max((Math.abs(v) - half) * 0.88, Math.max(from - u, u - to));
        return slab(plan, out + bend * t * t - 0.1 * v * v / Math.max(0.3, wide), thick, thick * 0.7);
    }

    /** Fine woven cloth. */
    static double weave(double u, double v) {
        int i = (int) Math.floor(u);
        int j = (int) Math.floor(v);
        boolean over = (i + j & 1) == 0;
        double a = u - i - 0.5;
        double b = v - j - 0.5;
        return over ? Math.cos(a * 2.6) * (0.75 + 0.25 * Math.cos(b * 3)) : Math.cos(b * 2.6) * (0.75 + 0.25 * Math.cos(a * 3));
    }

    /** Distance to a star with n points on a plane, one of them at the top (-y). */
    static double star(double x, double y, int n, double r, double inner) {
        double a = fold(Math.atan2(x, -y), n);
        double p = Math.hypot(x, y);
        double px = p * Math.cos(a);
        double py = Math.abs(p * Math.sin(a));
        double part = Math.PI / n;
        double bx = inner * Math.cos(part);
        double by = inner * Math.sin(part);
        // The side from the tip (r, 0) to the notch (bx, by).
        double ex = bx - r;
        double l = Math.hypot(ex, by);
        return ((px - r) * by - py * ex) / l;
    }
}
