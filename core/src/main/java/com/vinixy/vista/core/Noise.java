package com.vinixy.vista.core;

/** Repeatable randomness: the same pair of numbers always gives the same value from 0 to 1. */
final class Noise {
    private Noise() {
    }

    static double at(int index, int salt) {
        long h = (index * 0x9E3779B97F4A7C15L + salt) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 29) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 32) >>> 11) / (double) (1L << 53);
    }

    /** Values that change gradually and repeat after "period" steps. */
    static double smooth(double position, int period, int salt) {
        int cell = (int) Math.floor(position);
        double t = position - cell;
        t = t * t * (3 - 2 * t);
        return at(Math.floorMod(cell, period), salt) * (1 - t) + at(Math.floorMod(cell + 1, period), salt) * t;
    }

    /** Soft blotches on a plane. */
    static double flat(double x, double y, int salt) {
        int cx = (int) Math.floor(x);
        int cy = (int) Math.floor(y);
        double tx = x - cx;
        double ty = y - cy;
        tx = tx * tx * (3 - 2 * tx);
        ty = ty * ty * (3 - 2 * ty);
        double top = at(cx + cy * 7919, salt) * (1 - tx) + at(cx + 1 + cy * 7919, salt) * tx;
        double low = at(cx + (cy + 1) * 7919, salt) * (1 - tx) + at(cx + 1 + (cy + 1) * 7919, salt) * tx;
        return top * (1 - ty) + low * ty;
    }

    /** Several sizes of blotches on top of each other, like smoke. The average is about a half. */
    static double cloud(double x, double y, int salt) {
        double sum = 0;
        double weight = 0.5;
        for (int i = 0; i < 5; i++) {
            sum += weight * flat(x, y, salt + i);
            x = x * 2.03 + 17.1;
            y = y * 2.03 + 9.7;
            weight *= 0.5;
        }
        return sum / 0.96875;
    }
}
