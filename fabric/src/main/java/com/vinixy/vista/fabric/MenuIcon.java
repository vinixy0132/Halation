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
    LOCK {
        @Override
        double shape(double x, double y) {
            double arch = Math.max(ring(x, y, 0, -0.3, 0.44), y + 0.2);
            return min(Math.max(Math.abs(x) - 0.66, Math.abs(y - 0.36) - 0.5), arch);
        }
    },
    PLUS {
        @Override
        double shape(double x, double y) {
            return min(ring(x, y, 0, 0, 0.82), line(x, y, -0.36, 0, 0.36, 0), line(x, y, 0, -0.36, 0, 0.36));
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
    },
    SEARCH((x, y) -> Math.min(ring(x, y, -0.16, -0.16, 0.56), line(x, y, 0.26, 0.26, 0.76, 0.76))),
    GET((x, y) -> min(line(x, y, 0, -0.84, 0, 0.2), path(x, y, -0.42, -0.2, 0, 0.24, 0.42, -0.2),
            path(x, y, -0.8, 0.3, -0.8, 0.78, 0.8, 0.78, 0.8, 0.3))),
    DOWN((x, y) -> path(x, y, -0.56, -0.28, 0, 0.28, 0.56, -0.28)),
    BACK((x, y) -> path(x, y, 0.28, -0.6, -0.32, 0, 0.28, 0.6)),
    CLOSE((x, y) -> Math.min(line(x, y, -0.6, -0.6, 0.6, 0.6), line(x, y, -0.6, 0.6, 0.6, -0.6))),
    SLIDERS((x, y) -> min(line(x, y, -0.84, -0.42, 0.02, -0.42), ring(x, y, 0.32, -0.42, 0.24), line(x, y, 0.62, -0.42, 0.84, -0.42),
            line(x, y, -0.84, 0.42, -0.62, 0.42), ring(x, y, -0.32, 0.42, 0.24), line(x, y, -0.02, 0.42, 0.84, 0.42))),
    MENU((x, y) -> min(frame(x, y, 0, 0, 0.88, 0.76, 0.22), line(x, y, -0.3, -0.7, -0.3, 0.7), line(x, y, 0.06, -0.24, 0.5, -0.24),
            line(x, y, 0.06, 0.2, 0.5, 0.2))),
    WHEEL((x, y) -> {
        double angle = Math.atan2(y, x);
        double turned = (angle + Math.PI / 6 + Math.TAU) % (Math.PI / 3) - Math.PI / 6;
        double r = Math.hypot(x, y);
        return min(ring(x, y, 0, 0, 0.8), ring(x, y, 0, 0, 0.28), line(r * Math.cos(turned), r * Math.sin(turned), 0.32, 0, 0.76, 0));
    }),
    PRESETS((x, y) -> frame(Math.abs(x), Math.abs(y), 0.46, 0.46, 0.34, 0.34, 0.12)),
    SUN((x, y) -> {
        double turned = (Math.atan2(y, x) + Math.PI / 8 + Math.TAU) % (Math.PI / 4) - Math.PI / 8;
        double r = Math.hypot(x, y);
        return Math.min(ring(x, y, 0, 0, 0.36), line(r * Math.cos(turned), r * Math.sin(turned), 0.66, 0, 0.84, 0));
    }),
    CUBE((x, y) -> Math.min(outline(x, y, 0, -0.88, 0.76, -0.46, 0.76, 0.42, 0, 0.88, -0.76, 0.42, -0.76, -0.46),
            min(path(x, y, -0.76, -0.46, 0, -0.04, 0.76, -0.46), line(x, y, 0, -0.04, 0, 0.88)))),
    CROWN((x, y) -> Math.min(outline(x, y, -0.84, -0.5, -0.42, -0.02, 0, -0.74, 0.42, -0.02, 0.84, -0.5, 0.66, 0.62, -0.66, 0.62),
            line(x, y, -0.4, 0.3, 0.4, 0.3))),
    WINGS((x, y) -> min(outline(Math.abs(x), y, 0.12, -0.24, 0.5, -0.74, 0.92, -0.62, 0.84, 0.08, 0.58, 0.24, 0.46, 0.62, 0.14, 0.34),
            line(Math.abs(x), y, 0.44, -0.2, 0.56, -0.2))),
    CAPE((x, y) -> min(outline(x, y, -0.42, -0.78, 0.42, -0.78, 0.76, 0.72, 0.36, 0.56, 0, 0.8, -0.36, 0.56, -0.76, 0.72),
            line(x, y, -0.12, -0.3, -0.2, 0.3), line(x, y, 0.12, -0.3, 0.2, 0.3))),
    TAIL((x, y) -> path(x, y, -0.8, 0.7, -0.2, 0.76, 0.34, 0.56, 0.6, 0.14, 0.5, -0.3, 0.14, -0.5, -0.2, -0.36, -0.24, -0.02, 0.02, 0.1)),
    GHOST((x, y) -> min(outline(x, y, -0.64, 0.8, -0.64, -0.22, -0.44, -0.68, 0, -0.88, 0.44, -0.68, 0.64, -0.22, 0.64, 0.8, 0.32, 0.54,
            0, 0.8, -0.32, 0.54), disc(x, y, -0.24, -0.18, 0.12), disc(x, y, 0.24, -0.18, 0.12))),
    NECK((x, y) -> min(path(x, y, -0.72, -0.82, -0.58, -0.2, -0.26, 0.2, 0, 0.3, 0.26, 0.2, 0.58, -0.2, 0.72, -0.82), ring(x, y, 0, 0.58, 0.22))),
    FEET((x, y) -> outline(x, y, -0.5, -0.8, 0.14, -0.8, 0.14, 0.02, 0.76, 0.24, 0.8, 0.7, -0.5, 0.7)),
    AURA((x, y) -> min((Math.abs(Math.hypot(x, (y - 0.5) * 2.4) - 0.84) - 0.12) * 0.7, spark(x, y, 0, -0.3, 0.6),
            spark(x, y, 0.62, -0.56, 0.26), spark(x, y, -0.62, -0.3, 0.26))),
    COLOUR((x, y) -> min(ring(x, y, 0, 0, 0.82), disc(x, y, -0.36, -0.24, 0.16), disc(x, y, 0.16, -0.42, 0.16),
            disc(x, y, 0.44, 0.06, 0.16))),
    HIT((x, y) -> min(spark(x, y, 0, 0, 0.62), line(Math.abs(x), Math.abs(y), 0.5, 0.5, 0.74, 0.74))),
    KILL((x, y) -> min(Math.max(ring(x, y, 0, -0.16, 0.66), y - 0.36), path(x, y, -0.36, 0.38, -0.36, 0.78, 0.36, 0.78, 0.36, 0.38),
            disc(x, y, -0.26, -0.1, 0.16), disc(x, y, 0.26, -0.1, 0.16), line(x, y, 0, 0.56, 0, 0.74))),
    JUMP((x, y) -> Math.min(path(x, y, -0.6, -0.06, 0, -0.62, 0.6, -0.06), path(x, y, -0.6, 0.62, 0, 0.06, 0.6, 0.62))),
    TRAIL((x, y) -> min(line(x, y, -0.8, -0.5, 0.3, -0.5), line(x, y, -0.4, 0, 0.8, 0), line(x, y, -0.8, 0.5, 0.1, 0.5))),
    SNOW((x, y) -> {
        double turned = (Math.atan2(y, x) + Math.PI / 6 + Math.TAU) % (Math.PI / 3) - Math.PI / 6;
        double r = Math.hypot(x, y);
        double a = r * Math.cos(turned);
        double b = Math.abs(r * Math.sin(turned));
        return Math.min(line(a, b, 0, 0, 0.84, 0), line(a, b, 0.42, 0, 0.66, 0.24));
    }),
    SOUND((x, y) -> min(outline(x, y, -0.8, -0.26, -0.46, -0.26, -0.06, -0.64, -0.06, 0.64, -0.46, 0.26, -0.8, 0.26),
            Math.max(ring(x, y, -0.06, 0, 0.44), 0.16 - x), Math.max(ring(x, y, -0.06, 0, 0.82), 0.36 - x))),
    FIRE((x, y) -> Math.min(outline(x, y, 0.06, -0.9, 0.36, -0.46, 0.64, 0.06, 0.62, 0.48, 0.32, 0.82, -0.32, 0.82, -0.62, 0.48,
            -0.6, 0.06, -0.34, -0.26, -0.14, -0.06), line(x, y, -0.02, 0.36, 0.02, 0.5))),
    SHIELD((x, y) -> outline(x, y, -0.7, -0.6, 0, -0.86, 0.7, -0.6, 0.64, 0.22, 0.36, 0.62, 0, 0.88, -0.36, 0.62, -0.64, 0.22)),
    TOTEM((x, y) -> min(outline(x, y, -0.32, -0.86, 0.32, -0.86, 0.32, -0.34, 0.8, -0.34, 0.8, 0.06, 0.32, 0.06, 0.32, 0.86, -0.32, 0.86,
            -0.32, 0.06, -0.8, 0.06, -0.8, -0.34, -0.32, -0.34), line(x, y, -0.02, 0.3, 0.02, 0.3))),
    HEART((x, y) -> outline(x, y, 0, 0.78, -0.76, 0.06, -0.84, -0.32, -0.6, -0.66, -0.24, -0.66, 0, -0.38, 0.24, -0.66, 0.6, -0.66,
            0.84, -0.32, 0.76, 0.06)),
    CRYSTAL((x, y) -> min(outline(x, y, 0, -0.9, 0.62, -0.14, 0, 0.9, -0.62, -0.14), path(x, y, -0.62, -0.14, 0, 0.12, 0.62, -0.14))),
    BOOM((x, y) -> {
        double turned = Math.abs((Math.atan2(y, x) + Math.PI / 8 + Math.TAU) % (Math.PI / 4) - Math.PI / 8);
        double r = Math.hypot(x, y);
        return line(r * Math.cos(turned), r * Math.sin(turned), 0.88, 0, 0.52 * Math.cos(Math.PI / 8), 0.52 * Math.sin(Math.PI / 8));
    }),
    SHAKE((x, y) -> min(path(x, y, -0.86, 0.1, -0.5, -0.4, -0.2, 0.5, 0.16, -0.5, 0.46, 0.4, 0.8, -0.1))),
    DROP((x, y) -> outline(x, y, 0, -0.88, 0.32, -0.36, 0.56, 0.1, 0.54, 0.46, 0.3, 0.76, 0, 0.86, -0.3, 0.76, -0.54, 0.46, -0.56, 0.1,
            -0.32, -0.36)),
    HAND((x, y) -> min(line(x, y, -0.42, -0.44, -0.42, 0.2), line(x, y, -0.13, -0.78, -0.13, 0.06), line(x, y, 0.16, -0.74, 0.16, 0.06),
            line(x, y, 0.45, -0.46, 0.45, 0.3), path(x, y, -0.8, 0.02, -0.42, 0.46, -0.2, 0.8, 0.22, 0.8, 0.45, 0.3))),
    RUN((x, y) -> min(disc(x, y, 0.3, -0.7, 0.2), path(x, y, -0.4, -0.34, 0.1, -0.36, 0.36, -0.06, 0.7, -0.16),
            path(x, y, 0.06, -0.3, -0.06, 0.16, 0.3, 0.4, 0.16, 0.86), path(x, y, -0.08, 0.2, -0.34, 0.5, -0.74, 0.5))),
    CLOCK((x, y) -> Math.min(ring(x, y, 0, 0, 0.8), path(x, y, 0, -0.42, 0, 0.04, 0.32, 0.22))),
    WARN((x, y) -> min(outline(x, y, 0, -0.78, 0.86, 0.7, -0.86, 0.7), line(x, y, 0, -0.24, 0, 0.16), disc(x, y, 0, 0.44, 0.11))),
    KEYS((x, y) -> min(frame(x, y, 0, -0.42, 0.28, 0.28, 0.1), frame(Math.abs(x), y, 0.62, 0.34, 0.25, 0.28, 0.1),
            frame(x, y, 0, 0.34, 0.26, 0.28, 0.1))),
    COMPASS((x, y) -> Math.min(ring(x, y, 0, 0, 0.82), polygon(x, y, new double[] {0.4, -0.42, 0.14, 0.14, -0.4, 0.42, -0.14, -0.14}))),
    MUSIC((x, y) -> min(disc(x, y, -0.48, 0.58, 0.26), disc(x, y, 0.46, 0.42, 0.26), path(x, y, -0.3, 0.56, -0.3, -0.58, 0.64, -0.78, 0.64, 0.4))),
    WORDS((x, y) -> min(line(x, y, -0.8, -0.5, 0.8, -0.5), line(x, y, -0.8, 0, 0.3, 0), line(x, y, -0.8, 0.5, 0.56, 0.5))),
    POTION((x, y) -> min(ring(x, y, 0, 0.28, 0.54), Math.max(line(Math.abs(x), y, 0.2, -0.3, 0.2, -0.7), y - 0),
            line(x, y, -0.3, -0.78, 0.3, -0.78), line(x, y, -0.28, 0.34, 0.28, 0.34))),
    BOW((x, y) -> min(path(x, y, -0.4, -0.86, 0.3, -0.56, 0.5, 0, 0.3, 0.56, -0.4, 0.86), line(x, y, -0.4, -0.86, -0.4, 0.86),
            line(x, y, -0.8, 0, 0.8, 0))),
    MACE((x, y) -> min(frame(x, y, 0.34, -0.34, 0.42, 0.42, 0.16), line(x, y, -0.02, 0.02, -0.8, 0.8))),
    LIST((x, y) -> min(frame(x, y, 0, 0, 0.66, 0.86, 0.18), line(x, y, -0.28, -0.4, 0.28, -0.4), line(x, y, -0.28, 0, 0.28, 0),
            line(x, y, -0.28, 0.4, 0.1, 0.4))),
    BAR((x, y) -> min(frame(x, y, 0, 0, 0.88, 0.34, 0.2), line(x, y, -0.54, 0, 0.16, 0))),
    NAME((x, y) -> min(disc(x, y, 0, 0.12, 0.26), Math.max(ring(x, y, 0, 0.98, 0.54), y - 0.8), frame(x, y, 0, -0.62, 0.62, 0.2, 0.12))),
    PUMPKIN((x, y) -> min(ring(x, y * 1.2, 0, 0.16, 0.74), line(x, y, 0, -0.54, 0.14, -0.82),
            polygon(Math.abs(x), y, new double[] {0.14, 0.04, 0.28, -0.2, 0.42, 0.04}), path(x, y, -0.36, 0.3, 0, 0.44, 0.36, 0.3))),
    PACK((x, y) -> min(outline(x, y, -0.76, -0.5, -0.12, -0.5, 0.08, -0.28, 0.76, -0.28, 0.76, 0.64, -0.76, 0.64), line(x, y, -0.4, 0.2, 0.4, 0.2)));

    private static final double LINE = 0.095;

    private interface Shape {
        double at(double x, double y);
    }

    private final Shape drawing;

    MenuIcon() {
        this(null);
    }

    MenuIcon(Shape drawing) {
        this.drawing = drawing;
    }

    /** Signed distance to the drawing, negative inside. Both axes go from -1 to 1. */
    double shape(double x, double y) {
        return drawing.at(x, y);
    }

    private static double ring(double x, double y, double cx, double cy, double r) {
        return Math.abs(disc(x, y, cx, cy, r)) - LINE;
    }

    private static double outline(double x, double y, double... corners) {
        return Math.abs(polygon(x, y, corners)) - LINE;
    }

    /** Lines from point to point. */
    private static double path(double x, double y, double... points) {
        double least = 9;
        for (int i = 2; i < points.length; i += 2) {
            least = Math.min(least, line(x, y, points[i - 2], points[i - 1], points[i], points[i + 1]));
        }
        return least;
    }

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
