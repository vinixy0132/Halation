package com.vinixy.vista.core;

import com.vinixy.vista.core.Weapons.Kind;
import java.util.List;

/** The ways to look at a weapon, each a pure function of time. */
public final class Inspect {
    public enum Style {
        CLASSIC("Classic"), SPIN("Finger Spin"), TOSS("Toss and Catch"), FLIP("Quick Flips"), SHOWCASE("Slow Showcase"),
        RANDOM("Surprise Me");

        public final String title;

        Style(String title) {
            this.title = title;
        }
    }

    /** A soft swish at a moment, in seconds. */
    public record Swish(double at, double pitch, double volume) {
    }

    /** The weapon flies on its own for a while: up and down, and around itself. */
    record Flight(double from, double to, double height, double pitch, double roll) {
    }

    /** Moments and poses in seconds; the look is held at one of them for as long as the key stays down. */
    record Plan(double[][] keys, double hold, List<Flight> flights, List<Swish> swishes) {
        double length() {
            return keys[keys.length - 1][0];
        }
    }

    // Each row: time, x, y, z, yaw, pitch, roll.
    private static final Plan CLASSIC = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0},
        {0.13, 0.015, -0.045, 0.01, -5, -4, -5},
        {0.62, -0.32, 0.31, -0.30, 97, 4, 58},
        {0.80, -0.30, 0.29, -0.29, 88, 2, 51},
        {1.30, -0.31, 0.30, -0.30, 80, 6, 54},
        {1.38, -0.31, 0.30, -0.30, 80, 6, 54},
        {1.62, -0.28, 0.24, -0.26, 20, 14, 38},
        {1.95, -0.33, 0.31, -0.32, -98, -3, 64},
        {2.12, -0.32, 0.30, -0.31, -90, 0, 58},
        {2.55, -0.32, 0.31, -0.31, -82, 3, 60},
        {2.72, -0.27, 0.27, -0.26, -74, 12, 74},
        {3.02, -0.10, 0.12, -0.10, -10, -16, -14},
        {3.24, 0.01, -0.05, 0.02, 4, 3, 5},
        {3.50, 0, 0, 0, 0, 0, 0}}, 1.34, List.of(), List.of(
            new Swish(0.2, 1.1, 0.5), new Swish(1.5, 1.25, 0.6), new Swish(2.75, 1.4, 0.8)));

    private static final Plan SPIN = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0},
        {0.12, 0.01, -0.04, 0, -4, -5, -8},
        {0.48, -0.30, 0.27, -0.30, 88, 0, 22},
        {0.62, -0.30, 0.26, -0.31, 90, 0, 40},
        {0.98, -0.31, 0.30, -0.33, 90, 0, -200},
        {1.34, -0.31, 0.30, -0.33, 90, 0, -500},
        {1.68, -0.30, 0.27, -0.31, 88, 2, -700},
        {1.84, -0.30, 0.29, -0.30, 86, 3, -662},
        {2.28, -0.30, 0.30, -0.30, 82, 5, -668},
        {2.36, -0.30, 0.30, -0.30, 82, 5, -668},
        {2.66, -0.20, 0.20, -0.20, 40, -10, -690},
        {2.92, 0.01, -0.05, 0.01, -5, 4, -728},
        {3.18, 0, 0, 0, 0, 0, -720}}, 2.32, List.of(), List.of(
            new Swish(0.66, 1.3, 0.7), new Swish(1.0, 1.4, 0.7), new Swish(1.34, 1.3, 0.6),
            new Swish(2.7, 1.1, 0.4)));

    private static final Plan TOSS = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0},
        {0.34, -0.24, 0.16, -0.30, 34, 6, 10},
        {0.52, -0.25, 0.04, -0.32, 40, 10, 14},
        {0.64, -0.26, 0.14, -0.34, 42, 2, 12},
        {1.34, -0.28, 0.12, -0.34, 80, 0, 24},
        {1.46, -0.29, 0.00, -0.33, 88, 5, 34},
        {1.72, -0.31, 0.30, -0.31, 96, 3, 58},
        {2.30, -0.31, 0.30, -0.30, 84, 5, 53},
        {2.38, -0.31, 0.30, -0.30, 84, 5, 53},
        {2.72, -0.20, 0.17, -0.18, 34, -8, 18},
        {2.96, 0.01, -0.05, 0.01, -4, 3, -4},
        {3.22, 0, 0, 0, 0, 0, 0}}, 2.34, List.of(new Flight(0.64, 1.34, 0.42, 0, 720)),
            List.of(new Swish(0.6, 1.2, 0.8), new Swish(0.95, 1.5, 0.5), new Swish(1.36, 0.8, 0.7),
                    new Swish(2.7, 1.1, 0.4)));

    private static final Plan FLIP = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0},
        {0.10, 0.01, -0.04, 0, -4, -6, -8},
        {0.36, -0.24, 0.22, -0.30, 84, 0, 20},
        {0.62, -0.32, 0.26, -0.32, 90, 0, 196},
        {0.74, -0.32, 0.26, -0.32, 92, 0, 184},
        {0.98, -0.24, 0.26, -0.33, 270, 0, 190},
        {1.08, -0.24, 0.26, -0.33, 268, 0, 180},
        {1.36, -0.32, 0.30, -0.32, 270, 0, 400},
        {1.48, -0.32, 0.29, -0.32, 270, 0, 388},
        {1.76, -0.27, 0.28, -0.32, 450, 0, 402},
        {1.90, -0.30, 0.30, -0.31, 440, 4, 416},
        {2.38, -0.30, 0.30, -0.30, 443, 5, 413},
        {2.46, -0.30, 0.30, -0.30, 443, 5, 413},
        {2.76, -0.18, 0.18, -0.18, 396, -9, 384},
        {3.00, 0.01, -0.05, 0.01, 356, 3, 355},
        {3.24, 0, 0, 0, 360, 0, 360}}, 2.42, List.of(), List.of(
            new Swish(0.4, 1.4, 0.7), new Swish(0.8, 1.6, 0.6), new Swish(1.12, 1.35, 0.7),
            new Swish(1.54, 1.65, 0.6), new Swish(2.8, 1.15, 0.4)));

    private static final Plan SHOWCASE = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0},
        {0.18, 0.01, -0.04, 0, -4, -3, -4},
        {0.95, -0.40, 0.30, -0.36, 90, 2, 96},
        {1.30, -0.42, 0.31, -0.37, 92, 4, 92},
        {2.30, -0.46, 0.32, -0.36, 78, 8, 88},
        {2.40, -0.46, 0.32, -0.36, 78, 8, 88},
        {3.30, -0.42, 0.32, -0.36, -60, -4, 86},
        {4.10, -0.36, 0.31, -0.34, -98, -4, 74},
        {4.70, -0.34, 0.31, -0.32, -90, 0, 62},
        {5.30, -0.12, 0.12, -0.12, -24, -6, 14},
        {5.58, 0.005, -0.035, 0.01, 3, 2, -3},
        {5.90, 0, 0, 0, 0, 0, 0}}, 2.35, List.of(), List.of(
            new Swish(0.3, 0.9, 0.5), new Swish(2.7, 1.0, 0.4), new Swish(4.9, 1.0, 0.5)));

    /** A quick flourish when a weapon is taken into the hand. */
    private static final Plan DRAW = new Plan(new double[][] {
        {0, 0.10, -0.55, 0.10, 0, -30, -46},
        {0.24, -0.12, 0.10, -0.12, 22, 8, 22},
        {0.36, -0.10, 0.09, -0.10, 16, 4, 12},
        {0.56, 0, -0.025, 0, -2, 0, -2},
        {0.70, 0, 0, 0, 0, 0, 0}}, -1, List.of(), List.of(new Swish(0.05, 1.2, 0.6)));

    /** How much of the way back in the plans is really made: raised weapons stay close to the eye. */
    private static final double NEAR = 0.3;

    /** How far the hand goes down while the weapon it threw is in the air. */
    private static final double DIP = 0.2;

    private Inspect() {
    }

    private static Plan plan(Style style, Knife knife) {
        Plan own = KnifeMoves.plan(knife, style);
        return own != null ? own : switch (style) {
            case CLASSIC, RANDOM -> CLASSIC;
            case SPIN -> SPIN;
            case TOSS -> TOSS;
            case FLIP -> FLIP;
            case SHOWCASE -> SHOWCASE;
        };
    }

    /** Any but RANDOM. choice is from 0 to 1. */
    static Style pick(double choice) {
        return Style.values()[Math.clamp((int) (choice * Style.RANDOM.ordinal()), 0, Style.RANDOM.ordinal() - 1)];
    }

    /** How much longer everything takes with a heavy weapon. */
    static double weight(Kind kind) {
        return switch (kind) {
            case SWORD -> 1;
            case BOW -> 1.08;
            case TOOL, SPEAR -> 1.14;
            case TRIDENT -> 1.2;
            case AXE, CROSSBOW -> 1.26;
            case MACE -> 1.5;
        };
    }

    public static double seconds(Style style, Kind kind) {
        return seconds(style, kind, Knife.NONE);
    }

    public static double seconds(Style style, Kind kind, Knife knife) {
        return plan(style, knife).length() * weight(kind);
    }

    static double drawSeconds(Kind kind, Knife knife) {
        return drawPlan(knife).length() * weight(kind);
    }

    /** The moment at which the weapon stays raised while the key is held. */
    static double hold(Style style, Kind kind, Knife knife) {
        return plan(style, knife).hold * weight(kind);
    }

    static List<Swish> swishes(Style style, Kind kind, Knife knife) {
        double slow = weight(kind);
        return plan(style, knife).swishes.stream().map(s -> new Swish(s.at * slow, s.pitch / Math.sqrt(slow), s.volume)).toList();
    }

    static List<Swish> drawSwishes(Kind kind, Knife knife) {
        return knife != Knife.NONE ? drawPlan(knife).swishes : List.of(new Swish(0.05, 1.2 / Math.sqrt(weight(kind)), 0.6));
    }

    public static InspectPose pose(Style style, Kind kind, double seconds) {
        return pose(style, kind, Knife.NONE, seconds);
    }

    public static InspectPose pose(Style style, Kind kind, Knife knife, double seconds) {
        return pose(plan(style, knife), kind, seconds / weight(kind));
    }

    static InspectPose draw(Kind kind, Knife knife, double seconds) {
        return pose(drawPlan(knife), kind, seconds / weight(kind));
    }

    private static Plan drawPlan(Knife knife) {
        Plan own = KnifeMoves.draw(knife);
        return own != null ? own : DRAW;
    }

    /** How far the hinges of a knife are turned, in degrees. */
    public static double[] hinges(Style style, Knife knife, double seconds) {
        return hinges(plan(style, knife), seconds);
    }

    static double[] drawHinges(Knife knife, double seconds) {
        return hinges(drawPlan(knife), seconds);
    }

    private static double[] hinges(Plan plan, double t) {
        return plan.keys[0].length < 9 || t < 0 || t >= plan.length() ? new double[2]
                : new double[] {channel(plan.keys, 7, t), channel(plan.keys, 8, t)};
    }

    /** How far a weapon that flies on its own is from the hand, which goes down and waits for it. */
    static InspectPose air(Style style, Kind kind, Knife knife, double seconds) {
        double t = seconds / weight(kind);
        InspectPose out = InspectPose.REST;
        for (Flight f : plan(style, knife).flights) {
            double s = (t - f.from) / (f.to - f.from);
            if (s > 0 && s < 1) {
                double turn = turned(s);
                double height = f.height * (heavy(kind) ? 0.55 : 1) + DIP;
                out = out.plus(new InspectPose(0, 4 * height * s * (1 - s), 0, 0, f.pitch * turn,
                        f.roll * turn * (heavy(kind) ? 0.5 : 1)), 1);
            }
        }
        return out;
    }

    private static double turned(double s) {
        return 0.75 * s + 0.25 * s * s * (3 - 2 * s);
    }

    private static InspectPose pose(Plan plan, Kind kind, double t) {
        if (t >= plan.length() - 1e-9 || t < 0 || t == 0 && plan.hold >= 0) {
            return InspectPose.REST;
        }
        double[] v = new double[6];
        for (int i = 0; i < 6; i++) {
            v[i] = channel(plan.keys, i + 1, t);
        }
        // Whole turns a heavy weapon does not make: it swings through one where a sword makes two.
        double turns = heavy(kind) && Math.abs(plan.keys[plan.keys.length - 1][6]) > 700 ? 0.5 : 1;
        v[5] *= turns;
        for (Flight f : plan.flights) {
            double s = Math.clamp((t - f.from) / (f.to - f.from), 0, 1);
            double height = f.height * (heavy(kind) ? 0.55 : 1);
            v[1] += 4 * height * s * (1 - s);
            double turn = turned(s);
            v[4] += f.pitch * turn;
            v[5] += f.roll * turn * (heavy(kind) ? 0.5 : 1);
        }
        return fitted(kind, v);
    }

    private static boolean heavy(Kind kind) {
        return kind == Kind.MACE || kind == Kind.AXE || kind == Kind.SPEAR || kind == Kind.TRIDENT || kind == Kind.CROSSBOW;
    }

    /** Long and wide weapons are held further away, and a crossbow is shown from above, not from the side. */
    private static InspectPose fitted(Kind kind, double[] v) {
        double raised = Math.clamp(-v[2] / 0.3, 0, 1.3);
        double z = v[2] * NEAR;
        return switch (kind) {
            case SPEAR -> new InspectPose(v[0], v[1] + 0.12 * raised, z - 0.5 * raised, v[3], v[4], v[5]);
            case TRIDENT -> new InspectPose(v[0], v[1] + 0.1 * raised, z - 0.7 * raised, v[3], v[4], v[5]);
            case MACE -> new InspectPose(v[0], v[1], z - 0.2 * raised, v[3], v[4], v[5]);
            case CROSSBOW -> new InspectPose(v[0], v[1] + 0.05 * raised, z - 0.1 * raised, 0,
                    v[4] + v[3] - 16 * Math.sin(Math.toRadians(v[3])), v[5]);
            case BOW -> new InspectPose(v[0], v[1] + 0.05 * raised, z - 0.12 * raised, v[3], v[4], v[5]);
            default -> new InspectPose(v[0], v[1] + 0.02 * raised, z, v[3], v[4], v[5]);
        };
    }

    /** A smooth curve through all moments that never swings past them, so every pose is met exactly. */
    private static double channel(double[][] k, int c, double t) {
        int i = 0;
        while (i < k.length - 2 && t > k[i + 1][0]) {
            i++;
        }
        double h = k[i + 1][0] - k[i][0];
        double s = Math.clamp((t - k[i][0]) / h, 0, 1);
        double a = k[i][c];
        double b = k[i + 1][c];
        double s2 = s * s;
        double s3 = s2 * s;
        return a * (2 * s3 - 3 * s2 + 1) + slope(k, c, i) * h * (s3 - 2 * s2 + s) + b * (3 * s2 - 2 * s3)
                + slope(k, c, i + 1) * h * (s3 - s2);
    }

    private static double slope(double[][] k, int c, int i) {
        if (i == 0 || i == k.length - 1) {
            return 0;
        }
        double h0 = k[i][0] - k[i - 1][0];
        double h1 = k[i + 1][0] - k[i][0];
        double d0 = (k[i][c] - k[i - 1][c]) / h0;
        double d1 = (k[i + 1][c] - k[i][c]) / h1;
        if (d0 * d1 <= 0) {
            return 0;
        }
        double w0 = 2 * h1 + h0;
        double w1 = h1 + 2 * h0;
        return (w0 + w1) / (w0 / d0 + w1 / d1);
    }
}
