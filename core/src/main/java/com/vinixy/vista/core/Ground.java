package com.vinixy.vista.core;

/** What the world is like around an effect. All places are in the world. */
public interface Ground {
    Ground LEVEL = new Ground() {
        @Override
        public double top(double x, double y, double z) {
            return y;
        }

        @Override
        public double room(double x, double y, double z) {
            return Double.POSITIVE_INFINITY;
        }
    };

    /** How far above and below a place its floor is looked for. */
    double ABOVE = 1.05;
    double BELOW = 2.1;

    /** The height of the floor at x, z that is near y. NaN inside a wall, minus infinity where it is further down. */
    double top(double x, double y, double z);

    /** How much is free above this place on the floor. */
    double room(double x, double y, double z);
}
