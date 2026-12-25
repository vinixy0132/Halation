package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;

/** The menu's small line drawings. Each one is a formula, so it is sharp at every size. */
enum MenuIcon {
    THEMES {
        @Override
        double shape(double x, double y) {
            double hills = Math.max(Math.min(slope(x, y, -0.3, -0.12, 1.05), slope(x, y, 0.32, 0.1, 1.2)), y - 0.66);
            hills = Math.max(hills, Math.abs(x) - 0.8);
            return min(frame(x, y, 0, 0, 0.88, 0.72, 0.24), hills, disc(x, y, 0.36, -0.3, 0.14));
        }
    },
    SKY {
        @Override
        double shape(double x, double y) {
            double moon = Math.max(disc(x, y, -0.12, 0.08, 0.74), -disc(x, y, 0.24, -0.16, 0.62));
            return Math.min(moon, spark(x, y, 0.5, -0.36, 0.42));
        }
    },
    WEAR {
        private static final double[] SHIRT = {-0.34, -0.74, -0.16, -0.6, 0.16, -0.6, 0.34, -0.74, 0.94, -0.36, 0.7, 0.06,
            0.5, -0.06, 0.5, 0.76, -0.5, 0.76, -0.5, -0.06, -0.7, 0.06, -0.94, -0.36};

        @Override
        double shape(double x, double y) {
            return Math.abs(polygon(x, y, SHIRT)) - LINE;
        }
    },
    EFFECTS {
        @Override
        double shape(double x, double y) {
            return min(spark(x, y, -0.18, 0.12, 0.8), spark(x, y, 0.6, -0.54, 0.38), spark(x, y, 0.62, 0.62, 0.3));
        }
    },
    WEAPONS {
        private static final double[] BLADE = {-0.12, 0.06, -0.12, -0.14, 0.34, -0.72, 0.86, -0.9, 0.62, -0.36, 0.12, 0.16};

        @Override
        double shape(double x, double y) {
            return min(Math.abs(polygon(x, y, BLADE)) - LINE * 0.9, line(x, y, -0.16, 0.02, -0.84, 0.5),
                    line(x, y, 0.04, 0.2, -0.38, 0.88));
        }
    },
    PVP {
        @Override
        double shape(double x, double y) {
            return Math.min(sword(x, y), sword(-x, y));
        }

        private static double sword(double x, double y) {
            return min(line(x, y, -0.42, 0.42, 0.78, -0.78), line(x, y, -0.66, 0.14, -0.14, 0.66),
                    line(x, y, -0.4, 0.4, -0.76, 0.76));
        }
    },
    HUD {
        @Override
        double shape(double x, double y) {
            return min(frame(x, y, 0, 0, 0.88, 0.72, 0.22), line(x, y, -0.5, -0.32, -0.1, -0.32),
                    line(x, y, -0.5, 0, -0.28, 0),
                    line(x, y, 0.2, 0.34, 0.5, 0.34));
        }
    },
    CROSSHAIR {
        @Override
        double shape(double x, double y) {
            double a = Math.max(Math.abs(x), Math.abs(y));
            double b = Math.min(Math.abs(x), Math.abs(y));
            return min(Math.abs(Math.hypot(x, y) - 0.62) - LINE, line(a, b, 0.42, 0, 0.92, 0), disc(x, y, 0, 0, 0.1));
        }
    },
    VIEW {
        @Override
        double shape(double x, double y) {
            double lens = Math.hypot(x, Math.abs(y) + 0.62) - 1.12;
            return Math.min(Math.abs(lens) - LINE, disc(x, y, 0, 0, 0.26));
        }
    },
    SPEED {
        private static final double[] BOLT = {0.26, -0.92, -0.6, 0.16, -0.06, 0.16, -0.26, 0.92, 0.6, -0.18, 0.08, -0.18};

        @Override
        double shape(double x, double y) {
            return polygon(x, y, BOLT) - 0.03;
        }
    },
    MOVE {
        @Override
        double shape(double x, double y) {
            double a = Math.max(Math.abs(x), Math.abs(y));
            double b = Math.min(Math.abs(x), Math.abs(y));
            return Math.min(line(a, b, 0, 0, 0.8, 0), line(a, b, 0.84, 0, 0.58, 0.26));
        }
    },
    NONE {
        @Override
        double shape(double x, double y) {
            return Math.min(Math.abs(Math.hypot(x, y) - 0.76) - LINE, line(x, y, -0.52, 0.52, 0.52, -0.52));
        }
    },
    RANDOM {
        @Override
        double shape(double x, double y) {
            double dots = disc(Math.abs(x), Math.abs(y), 0.34, 0.34, 0.13);
            return min(frame(x, y, 0, 0, 0.78, 0.78, 0.26), dots, disc(x, y, 0, 0, 0.13));
        }
    },
    CHECK {
        @Override
        double shape(double x, double y) {
            return Math.min(line(x, y, -0.6, 0.04, -0.16, 0.48), line(x, y, -0.16, 0.48, 0.64, -0.44)) - 0.05;
        }
    },
    TOOLS {
        @Override
        double shape(double x, double y) {
            return min(line(x, y, -0.8, -0.54, 0.8, -0.54), line(x, y, -0.8, 0, 0.8, 0), line(x, y, -0.8, 0.54, 0.8, 0.54),
                    disc(x, y, -0.3, -0.54, 0.24), disc(x, y, 0.4, 0, 0.24), disc(x, y, -0.08, 0.54, 0.24));
        }
    },
    WIFI {
        @Override
        double shape(double x, double y) {
            double r = Math.hypot(x, y - 0.8);
            double arcs = min(r - 0.42, Math.abs(r - 0.81) - 0.16, Math.abs(r - 1.33) - 0.16);
            return Math.max(arcs, (Math.abs(x) - (0.8 - y)) * 0.707);
        }
    };

    private static final double LINE = 0.095;

    /** Signed distance to the drawing, negative inside. Both axes go from -1 to 1. */
    abstract double shape(double x, double y);

    /** White pixels with soft edges. */
    int[] paint(int size) {
        int[] out = new int[size * size];
        for (int i = 0; i < out.length; i++) {
            double x = (i % size + 0.5) / size * 2 - 1;
            double y = (i / size + 0.5) / size * 2 - 1;
            out[i] = Colors.fade(Colors.WHITE, Math.clamp(0.5 - shape(x, y) * size / 2, 0, 1));
        }
        return out;
    }

    private static double min(double... all) {
        double least = all[0];
        for (double d : all) {
            least = Math.min(least, d);
        }
        return least;
    }

    private static double disc(double x, double y, double cx, double cy, double r) {
        return Math.hypot(x - cx, y - cy) - r;
    }

    private static double line(double x, double y, double ax, double ay, double bx, double by) {
        double dx = bx - ax;
        double dy = by - ay;
        double t = Math.clamp(((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy), 0, 1);
        return Math.hypot(x - ax - dx * t, y - ay - dy * t) - LINE;
    }

    private static double frame(double x, double y, double cx, double cy, double w, double h, double r) {
        double qx = Math.abs(x - cx) - w + r;
        double qy = Math.abs(y - cy) - h + r;
        return Math.abs(Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - r) - LINE;
    }

    /** A hill with its top at tx, ty. */
    private static double slope(double x, double y, double tx, double ty, double steep) {
        return (Math.abs(x - tx) * steep - (y - ty)) / Math.hypot(steep, 1);
    }

    /** A four-pointed star with hollow sides. */
    private static double spark(double x, double y, double cx, double cy, double r) {
        double a = Math.abs(x - cx) / r;
        double b = Math.abs(y - cy) / r;
        return (Math.sqrt(a) + Math.sqrt(b) - 1) * r * 0.42;
    }

    static double polygon(double x, double y, double[] p) {
        double least = 9;
        boolean inside = false;
        for (int i = 0, j = p.length - 2; i < p.length; j = i, i += 2) {
            least = Math.min(least, line(x, y, p[j], p[j + 1], p[i], p[i + 1]) + LINE);
            if (p[i + 1] > y != p[j + 1] > y && x < (p[j] - p[i]) * (y - p[i + 1]) / (p[j + 1] - p[i + 1]) + p[i]) {
                inside = !inside;
            }
        }
        return inside ? -least : least;
    }
}
