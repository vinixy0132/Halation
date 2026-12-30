package com.vinixy.vista.core;

/** Where something is on the way around the head, for headbands on which a light or a flower moves along. */
final class LivingBands {
    private static final double U = Voxels.UNIT;
    /** Half as wide as the band is on every side of the head. */
    private static final double HALF = 9.5 * U;

    private LivingBands() {
    }

    static double around(double x, double z) {
        double a = HALF;
        double way = Math.abs(z) >= Math.abs(x) ? z < 0 ? x + a : 5 * a - x : x > 0 ? 3 * a + z : 7 * a - z;
        return Math.clamp(way / (8 * a), 0, 1);
    }

    /** From 0 to 1 and back within width on both sides of the middle, and once around the head is the same place again. */
    static double near(double around, double middle, double width) {
        double d = Math.abs(((around - middle) % 1 + 1.5) % 1 - 0.5);
        return d > width ? 0 : 0.5 + 0.5 * Math.cos(Math.PI * d / width);
    }
}
