package com.vinixy.vista.core;

import com.vinixy.vista.core.Inspect.Flight;
import com.vinixy.vista.core.Inspect.Plan;
import com.vinixy.vista.core.Inspect.Style;
import com.vinixy.vista.core.Inspect.Swish;
import java.util.List;

/**
 * How the knives are drawn, looked at and used. The rows are those of {@link Inspect} with two more numbers for the hinges,
 * see {@link Knife#placed}. The butterfly knife is open at 0 and 0 and closed at -180 and -180.
 */
public final class KnifeMoves {
    // time, x, y, z, yaw, pitch, roll, hinge a, hinge b
    private static final Plan BUTTERFLY_DRAW = new Plan(new double[][] {
        {0, 0.06, -0.50, 0.05, 30, -10, -60, -180, -180},
        {0.16, -0.18, 0.05, 0.19, 34, 0, -20, -180, -180},
        {0.30, -0.24, 0.15, 0.26, 46, 0, 30, -78, -205},
        {0.42, -0.25, 0.16, 0.26, 48, 0, 58, 0, -176},
        {0.54, -0.24, 0.16, 0.26, 46, 0, 40, -10, -58},
        {0.64, -0.22, 0.14, 0.24, 40, 0, 14, 4, 0},
        {0.74, -0.17, 0.11, 0.16, 22, 2, 10, 0, -14},
        {0.98, 0, -0.02, 0, -2, 0, -2, 0, 0},
        {1.12, 0, 0, 0, 0, 0, 0, 0, 0}}, -1, List.of(), List.of(new Swish(0.2, 1.7, 0.7), new Swish(0.44, 2, 0.8),
            new Swish(0.62, 1.5, 0.6)));

    private static final Plan BUTTERFLY_CLASSIC = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.12, 0.01, -0.04, 0.01, -5, -4, -6, 0, 0},
        {0.46, -0.34, 0.27, 0.42, 62, 2, 46, 0, 0},
        // Closed with a flick of the wrist and open again.
        {0.62, -0.34, 0.26, 0.42, 62, 0, 58, 0, -20},
        {0.78, -0.33, 0.29, 0.42, 62, 0, 20, -70, -176},
        {0.92, -0.32, 0.30, 0.42, 60, 0, -8, -180, -196},
        {1.02, -0.32, 0.29, 0.42, 58, 0, 0, -172, -180},
        {1.20, -0.33, 0.28, 0.42, 60, 0, 40, -70, -196},
        {1.34, -0.34, 0.28, 0.42, 62, 0, 66, 0, -120},
        {1.46, -0.34, 0.28, 0.42, 62, 0, 56, 0, 0},
        {1.62, -0.35, 0.30, 0.42, 58, 4, 50, 0, 0},
        {2.05, -0.36, 0.31, 0.42, 50, 6, 52, 0, 0},
        {2.13, -0.36, 0.31, 0.42, 50, 6, 52, 0, 0},
        {2.42, -0.33, 0.28, 0.42, -18, 10, 34, 0, 0},
        {2.72, -0.36, 0.31, 0.43, -124, 0, 58, 0, 0},
        {3.20, -0.36, 0.32, 0.43, -112, 4, 54, 0, 0},
        {3.52, -0.22, 0.19, 0.22, -58, -8, 6, 0, 0},
        {3.80, 0.005, -0.04, 0.01, 4, 2, 4, 0, 0},
        {4.02, 0, 0, 0, 0, 0, 0, 0, 0}}, 2.09, List.of(), List.of(new Swish(0.2, 1.2, 0.4), new Swish(0.68, 1.8, 0.7),
            new Swish(0.9, 1.4, 0.6), new Swish(1.12, 1.9, 0.7), new Swish(1.38, 1.5, 0.7), new Swish(2.3, 1.2, 0.4),
            new Swish(3.4, 1.2, 0.5)));

    /** The handle in the hand goes round and round while the rest swings after it. */
    private static final Plan BUTTERFLY_SPIN = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.12, 0.01, -0.04, 0, -4, -5, -8, 0, 0},
        {0.42, -0.33, 0.29, 0.45, 62, 0, 40, 0, 0},
        {0.60, -0.33, 0.29, 0.46, 62, 0, -60, -50, -150},
        {0.78, -0.33, 0.30, 0.46, 62, 0, -180, -170, -200},
        {0.96, -0.33, 0.29, 0.46, 62, 0, -300, -80, -190},
        {1.12, -0.33, 0.29, 0.46, 62, 0, -400, 0, -90},
        {1.28, -0.33, 0.30, 0.46, 62, 0, -510, -60, -60},
        {1.46, -0.33, 0.29, 0.46, 62, 0, -640, -176, -190},
        {1.64, -0.33, 0.29, 0.46, 62, 0, -740, -70, -200},
        {1.80, -0.34, 0.29, 0.45, 62, 0, -690, 0, -70},
        {1.92, -0.34, 0.30, 0.45, 60, 2, -664, 6, 0},
        {2.02, -0.35, 0.31, 0.43, 58, 3, -668, 0, 0},
        {2.40, -0.36, 0.31, 0.43, 52, 5, -670, 0, 0},
        {2.48, -0.36, 0.31, 0.43, 52, 5, -670, 0, 0},
        {2.80, -0.24, 0.21, 0.26, 8, -8, -700, 0, 0},
        {3.06, 0.01, -0.04, 0.01, -4, 3, -726, 0, 0},
        {3.30, 0, 0, 0, 0, 0, -720, 0, 0}}, 2.44, List.of(), List.of(new Swish(0.5, 1.6, 0.6), new Swish(0.78, 1.9, 0.7),
            new Swish(1.06, 1.7, 0.7), new Swish(1.34, 2, 0.7), new Swish(1.62, 1.8, 0.7), new Swish(1.86, 1.4, 0.7),
            new Swish(2.8, 1.1, 0.4)));

    /** Open, shut, open, shut, faster than the eye. */
    private static final Plan BUTTERFLY_FLIP = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.10, 0.01, -0.04, 0, -4, -6, -8, 0, 0},
        {0.34, -0.31, 0.27, 0.43, 58, 0, 30, 0, 0},
        {0.48, -0.32, 0.28, 0.43, 60, 0, -6, -100, -170},
        {0.58, -0.32, 0.28, 0.43, 60, 0, -14, -180, -186},
        {0.72, -0.32, 0.28, 0.43, 60, 0, 40, -60, -200},
        {0.84, -0.32, 0.29, 0.43, 60, 0, 62, 0, -130},
        {0.94, -0.32, 0.29, 0.43, 60, 0, 48, 0, -20},
        {1.06, -0.32, 0.29, 0.43, 92, 0, 0, -110, -150},
        {1.18, -0.32, 0.29, 0.43, 172, 0, -10, -180, -184},
        {1.32, -0.32, 0.29, 0.43, 248, 0, 44, -60, -204},
        {1.44, -0.33, 0.29, 0.43, 246, 0, 66, 0, -120},
        {1.54, -0.34, 0.30, 0.43, 242, 0, 54, 0, 4},
        {1.70, -0.35, 0.31, 0.43, 244, 2, 56, 0, 0},
        {2.16, -0.35, 0.31, 0.43, 252, 4, 54, 0, 0},
        {2.24, -0.35, 0.31, 0.43, 252, 4, 54, 0, 0},
        {2.56, -0.22, 0.20, 0.24, 302, -8, 14, 0, 0},
        {2.80, 0.01, -0.04, 0.01, 362, 3, -4, 0, 0},
        {3.02, 0, 0, 0, 360, 0, 0, 0, 0}}, 2.20, List.of(), List.of(new Swish(0.4, 1.8, 0.7), new Swish(0.6, 1.5, 0.6),
            new Swish(0.8, 2, 0.7), new Swish(1.02, 1.8, 0.7), new Swish(1.2, 1.5, 0.6), new Swish(1.42, 2, 0.8),
            new Swish(2.6, 1.1, 0.4)));

    private static final Plan KARAMBIT_DRAW = new Plan(new double[][] {
        {0, 0.06, -0.50, 0.05, 30, -10, -40, -420, 0},
        {0.18, -0.30, 0.17, 0.22, 42, 0, 0, -330, 0},
        {0.52, -0.22, 0.11, 0.24, 50, 0, 10, -30, 0},
        {0.64, -0.21, 0.10, 0.22, 42, 0, 16, 8, 0},
        {0.94, 0, -0.02, 0, -2, 0, -2, 0, 0},
        {1.08, 0, 0, 0, 0, 0, 0, 0, 0}}, -1, List.of(), List.of(new Swish(0.12, 1.5, 0.7), new Swish(0.4, 1.7, 0.7)));

    private static final Plan KARAMBIT_CLASSIC = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.13, 0.01, -0.04, 0.01, -5, -4, -6, 0, 0},
        {0.56, -0.34, 0.32, 0.42, 66, 4, 52, 0, 0},
        {0.74, -0.33, 0.31, 0.42, 60, 2, 46, 0, 0},
        {1.26, -0.34, 0.32, 0.42, 52, 6, 48, 0, 0},
        {1.34, -0.34, 0.32, 0.42, 52, 6, 48, 0, 0},
        // Twice around the finger, then the other side.
        {1.48, -0.33, 0.30, 0.42, 58, 0, 54, -30, 0},
        {1.78, -0.43, 0.52, 0.05, 62, 0, 30, 300, 0},
        {2.10, -0.43, 0.52, 0.05, 62, 0, 40, 690, 0},
        {2.22, -0.33, 0.31, 0.42, 52, 0, 46, 726, 0},
        {2.32, -0.33, 0.31, 0.42, 32, 2, 44, 720, 0},
        {2.66, -0.35, 0.33, 0.43, -124, 0, 58, 720, 0},
        {3.16, -0.35, 0.34, 0.43, -112, 4, 54, 720, 0},
        {3.48, -0.21, 0.22, 0.21, -54, -8, 4, 720, 0},
        {3.76, 0.005, -0.04, 0.01, 4, 2, 4, 720, 0},
        {3.98, 0, 0, 0, 0, 0, 0, 720, 0}}, 1.30, List.of(), List.of(new Swish(0.2, 1.2, 0.5), new Swish(1.5, 1.6, 0.7),
            new Swish(1.82, 1.8, 0.7), new Swish(2.08, 1.5, 0.6), new Swish(2.5, 1.2, 0.4), new Swish(3.4, 1.2, 0.5)));

    private static final Plan KARAMBIT_SPIN = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.12, 0.01, -0.04, 0, -4, -5, -8, 0, 0},
        {0.40, -0.32, 0.28, 0.43, 62, 0, 30, -24, 0},
        {0.66, -0.42, 0.50, 0.05, 62, 0, 10, 240, 0},
        {0.94, -0.42, 0.50, 0.05, 62, -6, 0, 640, 0},
        {1.24, -0.42, 0.50, 0.05, 62, -14, 0, 1080, 0},
        {1.54, -0.42, 0.50, 0.05, 62, -6, 10, 1520, 0},
        {1.84, -0.42, 0.50, 0.05, 62, 0, 34, 1780, 0},
        {1.96, -0.33, 0.31, 0.43, 60, 2, 52, 1808, 0},
        {2.08, -0.34, 0.32, 0.42, 58, 4, 48, 1800, 0},
        {2.44, -0.34, 0.32, 0.42, 52, 5, 48, 1800, 0},
        {2.52, -0.34, 0.32, 0.42, 52, 5, 48, 1800, 0},
        {2.84, -0.22, 0.24, 0.24, 8, -8, 14, 1800, 0},
        {3.08, 0.01, -0.04, 0.01, -4, 3, -4, 1800, 0},
        {3.30, 0, 0, 0, 0, 0, 0, 1800, 0}}, 2.48, List.of(), List.of(new Swish(0.44, 1.4, 0.6), new Swish(0.72, 1.6, 0.6),
            new Swish(0.96, 1.8, 0.7), new Swish(1.2, 1.9, 0.7), new Swish(1.44, 1.8, 0.7), new Swish(1.7, 1.5, 0.6),
            new Swish(2.8, 1.1, 0.4)));

    /** Between the forward and the reverse grip and back. */
    private static final Plan KARAMBIT_FLIP = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.10, 0.01, -0.04, 0, -4, -6, -8, 0, 0},
        {0.36, -0.32, 0.30, 0.43, 60, 0, 34, 20, 0},
        {0.58, -0.42, 0.54, 0.05, 62, 0, 20, -150, 0},
        {0.68, -0.42, 0.54, 0.05, 62, 0, 26, -136, 0},
        {0.90, -0.42, 0.50, 0.05, 62, 0, 40, 60, 0},
        {1.06, -0.42, 0.52, 0.05, 64, 0, 30, 230, 0},
        {1.16, -0.42, 0.53, 0.05, 72, 0, 24, 222, 0},
        {1.42, -0.33, 0.32, 0.43, 242, 0, 50, 366, 0},
        {1.54, -0.33, 0.32, 0.43, 246, 2, 56, 360, 0},
        {2.10, -0.34, 0.33, 0.43, 252, 4, 54, 360, 0},
        {2.18, -0.34, 0.33, 0.43, 252, 4, 54, 360, 0},
        {2.50, -0.22, 0.24, 0.24, 302, -8, 14, 360, 0},
        {2.74, 0.01, -0.04, 0.01, 362, 3, -4, 360, 0},
        {2.96, 0, 0, 0, 360, 0, 0, 360, 0}}, 2.14, List.of(), List.of(new Swish(0.42, 1.6, 0.7), new Swish(0.74, 1.8, 0.7),
            new Swish(0.94, 1.6, 0.6), new Swish(1.24, 1.8, 0.7), new Swish(2.5, 1.1, 0.4)));

    /** The blade snaps out of the handle with a flick. */
    private static final Plan FLIP_DRAW = new Plan(new double[][] {
        {0, 0.06, -0.50, 0.05, 30, -10, -50, 180, 0},
        {0.16, -0.18, 0.05, 0.19, 34, 0, -34, 180, 0},
        {0.30, -0.24, 0.15, 0.26, 46, 0, -10, 170, 0},
        {0.42, -0.25, 0.16, 0.26, 48, 0, 50, 26, 0},
        {0.48, -0.24, 0.16, 0.26, 46, 0, 56, -7, 0},
        {0.56, -0.23, 0.15, 0.25, 44, 0, 42, 2, 0},
        {0.66, -0.20, 0.13, 0.20, 34, 1, 26, 0, 0},
        {0.92, 0, -0.02, 0, -2, 0, -2, 0, 0},
        {1.06, 0, 0, 0, 0, 0, 0, 0, 0}}, -1, List.of(), List.of(new Swish(0.1, 1.2, 0.5), new Swish(0.38, 2, 0.9)));

    private static final Plan FLIP_CLASSIC = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.13, 0.01, -0.04, 0.01, -5, -4, -6, 0, 0},
        {0.52, -0.34, 0.31, 0.42, 64, 4, 50, 0, 0},
        {0.70, -0.34, 0.30, 0.42, 58, 2, 45, 0, 0},
        {1.20, -0.35, 0.31, 0.42, 50, 6, 48, 0, 0},
        {1.28, -0.35, 0.31, 0.42, 50, 6, 48, 0, 0},
        // Folded by the other hand's thumb, then out again.
        {1.46, -0.34, 0.33, 0.42, 58, 0, 34, 30, 0},
        {1.78, -0.35, 0.36, 0.42, 62, 0, 18, 172, 0},
        {1.86, -0.35, 0.36, 0.42, 62, 0, 14, 180, 0},
        {2.10, -0.35, 0.36, 0.42, 60, 0, 6, 180, 0},
        {2.24, -0.35, 0.33, 0.42, 60, 0, 56, 22, 0},
        {2.31, -0.35, 0.32, 0.42, 60, 0, 62, -8, 0},
        {2.42, -0.35, 0.31, 0.42, 56, 0, 50, 0, 0},
        {2.78, -0.35, 0.33, 0.43, -122, 0, 58, 0, 0},
        {3.26, -0.35, 0.33, 0.43, -112, 4, 54, 0, 0},
        {3.58, -0.21, 0.22, 0.21, -54, -8, 4, 0, 0},
        {3.84, 0.005, -0.04, 0.01, 4, 2, 4, 0, 0},
        {4.06, 0, 0, 0, 0, 0, 0, 0, 0}}, 1.24, List.of(), List.of(new Swish(0.2, 1.2, 0.5), new Swish(1.6, 0.9, 0.5),
            new Swish(2.2, 2, 0.9), new Swish(2.56, 1.2, 0.4), new Swish(3.5, 1.2, 0.5)));

    /** Shut it goes round in the palm, and opens in the last turn. */
    private static final Plan FLIP_SPIN = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.12, 0.01, -0.04, 0, -4, -5, -8, 0, 0},
        {0.40, -0.33, 0.31, 0.43, 60, 0, 40, 20, 0},
        {0.62, -0.33, 0.33, 0.42, 62, 0, 20, 178, -20},
        {0.72, -0.33, 0.33, 0.42, 62, 0, 20, 180, 0},
        {1.02, -0.33, 0.33, 0.42, 62, 0, 20, 180, 330},
        {1.36, -0.33, 0.33, 0.42, 62, -6, 20, 180, 780},
        {1.62, -0.33, 0.33, 0.42, 62, 0, 30, 170, 1040},
        {1.76, -0.34, 0.32, 0.42, 62, 0, 56, 20, 1086},
        {1.84, -0.34, 0.32, 0.42, 60, 2, 58, -8, 1080},
        {1.94, -0.34, 0.31, 0.42, 58, 4, 50, 0, 1080},
        {2.40, -0.35, 0.32, 0.42, 52, 5, 48, 0, 1080},
        {2.48, -0.35, 0.32, 0.42, 52, 5, 48, 0, 1080},
        {2.80, -0.22, 0.22, 0.24, 8, -8, 14, 0, 1080},
        {3.04, 0.01, -0.04, 0.01, -4, 3, -4, 0, 1080},
        {3.26, 0, 0, 0, 0, 0, 0, 0, 1080}}, 2.44, List.of(), List.of(new Swish(0.46, 1.1, 0.6), new Swish(0.86, 1.5, 0.6),
            new Swish(1.12, 1.7, 0.6), new Swish(1.4, 1.6, 0.6), new Swish(1.7, 2, 0.9), new Swish(2.74, 1.1, 0.4)));

    /** Out, in, out, in, out, turned over on the way. */
    private static final Plan FLIP_FLIP = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.10, 0.01, -0.04, 0, -4, -6, -8, 0, 0},
        {0.34, -0.32, 0.31, 0.43, 60, 0, 40, 10, 0},
        {0.50, -0.33, 0.34, 0.43, 60, 0, 8, 176, 0},
        {0.58, -0.33, 0.34, 0.43, 60, 0, 6, 180, 0},
        {0.72, -0.33, 0.32, 0.43, 60, 0, 58, 10, 0},
        {0.80, -0.33, 0.32, 0.43, 60, 0, 54, -6, 0},
        {0.98, -0.33, 0.34, 0.43, 110, 0, 14, 150, 0},
        {1.08, -0.33, 0.34, 0.43, 170, 0, 6, 180, 0},
        {1.28, -0.33, 0.33, 0.43, 246, 0, 40, 120, 0},
        {1.40, -0.33, 0.32, 0.43, 250, 0, 64, -8, 0},
        {1.52, -0.34, 0.32, 0.43, 246, 2, 54, 0, 0},
        {2.06, -0.34, 0.33, 0.43, 252, 4, 54, 0, 0},
        {2.14, -0.34, 0.33, 0.43, 252, 4, 54, 0, 0},
        {2.46, -0.22, 0.22, 0.24, 302, -8, 14, 0, 0},
        {2.70, 0.01, -0.04, 0.01, 362, 3, -4, 0, 0},
        {2.92, 0, 0, 0, 360, 0, 0, 0, 0}}, 2.10, List.of(), List.of(new Swish(0.42, 1.2, 0.6), new Swish(0.66, 2, 0.8),
            new Swish(0.94, 1.2, 0.6), new Swish(1.34, 2, 0.9), new Swish(2.44, 1.1, 0.4)));

    /** One turn over the back of the hand on the way up. */
    private static final Plan BAYONET_DRAW = new Plan(new double[][] {
        {0, 0.06, -0.50, 0.05, 30, -10, -30, -360, 0},
        {0.16, -0.20, 0.10, 0.20, 40, 0, -6, -330, 0},
        {0.44, -0.27, 0.22, 0.18, 50, 0, 10, -30, 0},
        {0.54, -0.24, 0.16, 0.24, 46, 0, 30, 6, 0},
        {0.64, -0.21, 0.13, 0.21, 38, 0, 24, 0, 0},
        {0.92, 0, -0.02, 0, -2, 0, -2, 0, 0},
        {1.06, 0, 0, 0, 0, 0, 0, 0, 0}}, -1, List.of(), List.of(new Swish(0.1, 1.2, 0.6), new Swish(0.34, 1.6, 0.7)));

    private static final Plan BAYONET_CLASSIC = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.13, 0.01, -0.04, 0.01, -5, -4, -6, 0, 0},
        {0.54, -0.34, 0.30, 0.38, 66, 4, 52, 0, 0},
        {0.72, -0.34, 0.29, 0.38, 58, 2, 46, 0, 0},
        {1.24, -0.35, 0.30, 0.38, 50, 6, 48, 0, 0},
        {1.32, -0.35, 0.30, 0.38, 50, 6, 48, 0, 0},
        // Along the back of the blade towards the ring.
        {1.66, -0.34, 0.24, 0.34, -20, 24, 34, 0, 0},
        {1.98, -0.34, 0.25, 0.34, -32, 20, 30, 0, 0},
        {2.30, -0.35, 0.32, 0.39, -124, 0, 58, 0, 0},
        {2.80, -0.35, 0.32, 0.39, -112, 4, 54, 0, 0},
        {3.02, -0.30, 0.34, 0.24, -70, 0, 40, -60, 0},
        {3.30, -0.22, 0.26, 0.18, -30, -6, 10, -350, 0},
        {3.54, 0.005, -0.04, 0.01, 4, 2, 4, -362, 0},
        {3.76, 0, 0, 0, 0, 0, 0, -360, 0}}, 1.28, List.of(), List.of(new Swish(0.2, 1.1, 0.5), new Swish(1.46, 1.1, 0.4),
            new Swish(2.1, 1.2, 0.4), new Swish(3.06, 1.6, 0.7)));

    private static final Plan BAYONET_SPIN = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.12, 0.01, -0.04, 0, -4, -5, -8, 0, 0},
        {0.42, -0.34, 0.30, 0.36, 62, 0, 36, 24, 0},
        {0.70, -0.38, 0.38, 0.16, 62, 0, 20, -240, 0},
        {1.00, -0.38, 0.38, 0.16, 62, -8, 16, -660, 0},
        {1.30, -0.38, 0.38, 0.16, 62, -4, 20, -1010, 0},
        {1.42, -0.35, 0.33, 0.30, 60, 0, 44, -1090, 0},
        {1.54, -0.34, 0.31, 0.37, 58, 3, 50, -1080, 0},
        {2.02, -0.35, 0.31, 0.38, 52, 5, 48, -1080, 0},
        {2.10, -0.35, 0.31, 0.38, 52, 5, 48, -1080, 0},
        {2.42, -0.22, 0.22, 0.24, 8, -8, 14, -1080, 0},
        {2.66, 0.01, -0.04, 0.01, -4, 3, -4, -1080, 0},
        {2.88, 0, 0, 0, 0, 0, 0, -1080, 0}}, 2.06, List.of(), List.of(new Swish(0.5, 1.4, 0.7), new Swish(0.8, 1.6, 0.7),
            new Swish(1.04, 1.7, 0.7), new Swish(1.26, 1.5, 0.6), new Swish(2.4, 1.1, 0.4)));

    /** Into the reverse grip, turned over and back. */
    private static final Plan BAYONET_FLIP = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.10, 0.01, -0.04, 0, -4, -6, -8, 0, 0},
        {0.36, -0.33, 0.30, 0.36, 60, 0, 40, -16, 0},
        {0.60, -0.36, 0.42, 0.18, 62, 0, 30, 190, 0},
        {0.70, -0.36, 0.42, 0.20, 62, 0, 34, 180, 0},
        {0.98, -0.36, 0.42, 0.20, 150, 0, 34, 180, 0},
        {1.22, -0.36, 0.42, 0.20, 240, 0, 34, 184, 0},
        {1.46, -0.35, 0.33, 0.34, 244, 0, 50, 370, 0},
        {1.58, -0.35, 0.32, 0.38, 246, 2, 56, 360, 0},
        {2.10, -0.35, 0.33, 0.39, 252, 4, 54, 360, 0},
        {2.18, -0.35, 0.33, 0.39, 252, 4, 54, 360, 0},
        {2.50, -0.22, 0.24, 0.24, 302, -8, 14, 360, 0},
        {2.74, 0.01, -0.04, 0.01, 362, 3, -4, 360, 0},
        {2.96, 0, 0, 0, 360, 0, 0, 360, 0}}, 2.14, List.of(), List.of(new Swish(0.42, 1.5, 0.7), new Swish(0.86, 1.2, 0.5),
            new Swish(1.28, 1.6, 0.7), new Swish(2.46, 1.1, 0.4)));

    /** Heavy: pulled from its sheath and swung up. */
    private static final Plan HUNTING_DRAW = new Plan(new double[][] {
        {0, 0.10, -0.55, 0.06, 20, -20, 150},
        {0.22, -0.12, 0.10, 0.10, 34, 0, 128},
        {0.46, -0.27, 0.22, 0.22, 52, 0, 40},
        {0.58, -0.26, 0.19, 0.24, 50, 0, 24},
        {0.72, -0.22, 0.15, 0.22, 42, 0, 30},
        {1.02, 0, -0.03, 0, -2, 0, -3},
        {1.18, 0, 0, 0, 0, 0, 0}}, -1, List.of(), List.of(new Swish(0.04, 0.8, 0.8), new Swish(0.34, 1.1, 0.7)));

    private static final Plan HUNTING_CLASSIC = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0},
        {0.16, 0.01, -0.05, 0.01, -5, -5, -6},
        {0.64, -0.36, 0.29, 0.36, 68, 4, 64},
        {0.84, -0.35, 0.28, 0.36, 60, 2, 56},
        {1.40, -0.36, 0.29, 0.36, 50, 7, 58},
        {1.48, -0.36, 0.29, 0.36, 50, 7, 58},
        // The edge is checked against the light.
        {1.86, -0.34, 0.20, 0.30, 8, 34, 70},
        {2.24, -0.35, 0.21, 0.30, -4, 28, 64},
        {2.62, -0.36, 0.31, 0.37, -122, 0, 66},
        {3.16, -0.36, 0.32, 0.37, -110, 5, 58},
        {3.52, -0.22, 0.21, 0.20, -54, -8, 6},
        {3.84, 0.005, -0.05, 0.01, 4, 3, 4},
        {4.10, 0, 0, 0, 0, 0, 0}}, 1.44, List.of(), List.of(new Swish(0.24, 0.9, 0.6), new Swish(1.6, 0.9, 0.4),
            new Swish(2.4, 1, 0.5), new Swish(3.46, 1, 0.6)));

    /** Too heavy for a finger: it rolls about itself between both palms, then goes once over the back of the hand. */
    private static final Plan HUNTING_SPIN = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.16, 0.01, -0.05, 0.01, -5, -5, -6, 0, 0},
        {0.52, -0.36, 0.27, 0.34, 62, 2, 26, 0, 0},
        {0.70, -0.36, 0.28, 0.34, 34, 0, 10, 0, 0},
        {1.02, -0.36, 0.31, 0.34, 330, 0, 5, 0, 0},
        {1.34, -0.36, 0.31, 0.34, 640, 0, 6, 0, 0},
        {1.62, -0.36, 0.29, 0.34, 778, 0, 22, 26, 0},
        {1.76, -0.36, 0.28, 0.33, 782, 0, 30, 34, 0},
        {2.12, -0.39, 0.39, 0.15, 782, -5, 18, -190, 0},
        {2.36, -0.36, 0.32, 0.29, 780, 0, 48, -376, 0},
        {2.52, -0.36, 0.29, 0.36, 776, 4, 60, -360, 0},
        {2.96, -0.36, 0.30, 0.36, 770, 6, 58, -360, 0},
        {3.04, -0.36, 0.30, 0.36, 770, 6, 58, -360, 0},
        {3.40, -0.22, 0.21, 0.21, 728, -8, 10, -360, 0},
        {3.68, 0.005, -0.05, 0.01, 716, 3, -4, -360, 0},
        {3.94, 0, 0, 0, 720, 0, 0, -360, 0}}, 3.0, List.of(), List.of(new Swish(0.24, 0.9, 0.5), new Swish(0.86, 1.1, 0.5),
            new Swish(1.18, 1.2, 0.6), new Swish(1.92, 0.9, 0.8), new Swish(2.4, 0.8, 0.6), new Swish(3.36, 1, 0.5)));

    /** Thrown up, turned over once and a half and caught blade down; the hand gives way under its weight. Then back. */
    private static final Plan HUNTING_FLIP = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.14, 0.01, -0.05, 0, -4, -6, -8, 0, 0},
        {0.44, -0.35, 0.27, 0.34, 60, 0, 44, 0, 0},
        {0.58, -0.35, 0.18, 0.32, 60, 0, 52, 14, 0},
        {0.70, -0.36, 0.28, 0.24, 62, 0, 40, -40, 0},
        {1.22, -0.36, 0.34, 0.20, 62, 0, 30, -530, 0},
        {1.34, -0.36, 0.26, 0.20, 62, 0, 34, -552, 0},
        {1.52, -0.36, 0.41, 0.16, 66, 0, 26, -540, 0},
        {1.92, -0.36, 0.42, 0.16, 76, 4, 24, -540, 0},
        {2.06, -0.36, 0.30, 0.20, 74, 0, 20, -556, 0},
        {2.16, -0.36, 0.32, 0.26, 70, 0, 26, -520, 0},
        {2.50, -0.36, 0.30, 0.32, 62, 0, 48, -368, 0},
        {2.60, -0.36, 0.22, 0.34, 60, 0, 62, -352, 0},
        {2.78, -0.36, 0.30, 0.36, 56, 4, 58, -360, 0},
        {3.16, -0.36, 0.30, 0.36, 50, 6, 57, -360, 0},
        {3.24, -0.36, 0.30, 0.36, 50, 6, 57, -360, 0},
        {3.58, -0.22, 0.21, 0.21, 8, -8, 12, -360, 0},
        {3.84, 0.01, -0.05, 0.01, -4, 3, -4, -360, 0},
        {4.08, 0, 0, 0, 0, 0, 0, -360, 0}}, 3.2, List.of(new Flight(0.70, 1.22, 0.26, 0, 0), new Flight(2.16, 2.50, 0.13, 0, 0)),
            List.of(new Swish(0.2, 0.9, 0.5), new Swish(0.66, 0.9, 0.8), new Swish(0.94, 1.1, 0.6), new Swish(1.26, 0.7, 0.8),
                    new Swish(2.14, 1, 0.7), new Swish(2.54, 0.7, 0.7), new Swish(3.54, 1, 0.5)));

    private static final Plan KUNAI_DRAW = new Plan(new double[][] {
        {0, 0.06, -0.50, 0.05, 30, -10, -20, 720, 0},
        {0.14, -0.30, 0.17, 0.16, 46, 0, 0, 600, 0},
        {0.48, -0.32, 0.25, 0.12, 54, 0, 10, 60, 0},
        {0.58, -0.24, 0.13, 0.23, 46, 0, 24, -8, 0},
        {0.68, -0.21, 0.11, 0.22, 40, 0, 18, 0, 0},
        {0.94, 0, -0.02, 0, -2, 0, -2, 0, 0},
        {1.08, 0, 0, 0, 0, 0, 0, 0, 0}}, -1, List.of(), List.of(new Swish(0.08, 1.7, 0.6), new Swish(0.24, 1.9, 0.6),
            new Swish(0.42, 1.8, 0.6)));

    private static final Plan KUNAI_CLASSIC = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.12, 0.01, -0.04, 0.01, -5, -4, -6, 0, 0},
        {0.46, -0.34, 0.32, 0.40, 62, 4, 48, 0, 0},
        {0.98, -0.34, 0.32, 0.40, 50, 6, 46, 0, 0},
        {1.06, -0.34, 0.32, 0.40, 50, 6, 46, 0, 0},
        // Hangs from the finger and swings before it goes round.
        {1.34, -0.40, 0.80, 0.10, 60, 0, 0, 196, 0},
        {1.52, -0.40, 0.80, 0.10, 60, 0, 0, 166, 0},
        {1.70, -0.40, 0.80, 0.10, 60, 0, 0, 200, 0},
        {1.96, -0.40, 0.64, 0.12, 62, 0, 10, -200, 0},
        {2.14, -0.34, 0.35, 0.36, 62, 0, 44, -368, 0},
        {2.24, -0.34, 0.33, 0.40, 56, 2, 46, -360, 0},
        {2.56, -0.35, 0.33, 0.41, -124, 0, 56, -360, 0},
        {3.00, -0.35, 0.34, 0.41, -112, 4, 52, -360, 0},
        {3.30, -0.21, 0.22, 0.21, -54, -8, 4, -360, 0},
        {3.56, 0.005, -0.04, 0.01, 4, 2, 4, -360, 0},
        {3.76, 0, 0, 0, 0, 0, 0, -360, 0}}, 1.02, List.of(), List.of(new Swish(0.2, 1.4, 0.5), new Swish(1.16, 1.5, 0.6),
            new Swish(1.78, 1.9, 0.7), new Swish(2.04, 1.7, 0.6), new Swish(3.2, 1.3, 0.5)));

    /** Round the finger and tipped over until it whirls like a propeller, then a dead stop and all the way back. */
    private static final Plan KUNAI_SPIN = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.12, 0.01, -0.04, 0, -4, -5, -8, 0, 0},
        {0.38, -0.34, 0.30, 0.40, 62, 0, 40, 26, 0},
        {0.60, -0.47, 0.56, -0.20, 62, 0, 10, -200, 0},
        {0.84, -0.52, 0.56, -0.50, 56, -24, 0, -700, 0},
        {1.10, -0.53, 0.56, -0.60, 50, -46, 0, -1330, 0},
        {1.32, -0.53, 0.60, -0.55, 54, -28, 0, -1610, 0},
        {1.42, -0.52, 0.60, -0.50, 58, -10, 0, -1624, 0},
        {1.60, -0.51, 0.57, -0.45, 62, 0, 0, -1400, 0},
        {1.84, -0.46, 0.52, -0.15, 62, 0, 10, -900, 0},
        {1.98, -0.35, 0.36, 0.34, 62, 0, 44, -712, 0},
        {2.08, -0.34, 0.32, 0.40, 58, 3, 48, -722, 0},
        {2.18, -0.34, 0.32, 0.40, 56, 4, 46, -720, 0},
        {2.56, -0.34, 0.32, 0.40, 50, 6, 46, -720, 0},
        {2.64, -0.34, 0.32, 0.40, 50, 6, 46, -720, 0},
        {2.94, -0.22, 0.23, 0.23, 8, -8, 12, -720, 0},
        {3.18, 0.01, -0.04, 0.01, -4, 3, -4, -720, 0},
        {3.38, 0, 0, 0, 0, 0, 0, -720, 0}}, 2.60, List.of(), List.of(new Swish(0.48, 1.6, 0.6), new Swish(0.72, 1.8, 0.7),
            new Swish(0.92, 2, 0.7), new Swish(1.1, 2, 0.8), new Swish(1.5, 1.8, 0.7), new Swish(1.72, 1.7, 0.7),
            new Swish(1.96, 1.4, 0.6), new Swish(2.9, 1.2, 0.4)));

    /** Blade down with a flick, then let go: it turns over in the air and lands with its ring on the finger again. */
    private static final Plan KUNAI_FLIP = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.10, 0.01, -0.04, 0, -4, -6, -8, 0, 0},
        {0.34, -0.34, 0.31, 0.40, 60, 0, 42, -14, 0},
        {0.54, -0.40, 0.66, 0.12, 62, 0, 10, 192, 0},
        {0.64, -0.40, 0.66, 0.12, 62, 0, 10, 180, 0},
        {0.76, -0.40, 0.60, 0.14, 62, 0, 14, 172, 0},
        {0.84, -0.39, 0.64, 0.14, 62, 0, 14, 190, 0},
        {1.32, -0.36, 0.38, 0.28, 62, 0, 34, 360, 720},
        {1.42, -0.35, 0.27, 0.38, 62, 0, 54, 368, 720},
        {1.54, -0.35, 0.32, 0.40, 66, 0, 46, 360, 720},
        {1.74, -0.36, 0.34, 0.38, 160, 0, 40, 330, 720},
        {1.96, -0.36, 0.34, 0.36, 240, 0, 40, 160, 720},
        {2.14, -0.35, 0.33, 0.40, 248, 0, 56, -10, 720},
        {2.24, -0.35, 0.32, 0.40, 246, 2, 52, 0, 720},
        {2.62, -0.35, 0.33, 0.40, 252, 4, 50, 0, 720},
        {2.70, -0.35, 0.33, 0.40, 252, 4, 50, 0, 720},
        {3.00, -0.22, 0.23, 0.23, 302, -8, 12, 0, 720},
        {3.24, 0.01, -0.04, 0.01, 362, 3, -4, 0, 720},
        {3.44, 0, 0, 0, 360, 0, 0, 0, 720}}, 2.66, List.of(new Flight(0.84, 1.32, 0.20, 0, 0)), List.of(
            new Swish(0.4, 1.7, 0.7), new Swish(0.86, 1.6, 0.7), new Swish(1.04, 1.9, 0.6), new Swish(1.34, 1.3, 0.6),
            new Swish(1.98, 1.9, 0.7), new Swish(2.12, 1.5, 0.5), new Swish(2.96, 1.2, 0.4)));

    /** Both fists come up and turn their blades over. The other fist always does the same mirrored. */
    private static final Plan DAGGERS_DRAW = new Plan(new double[][] {
        {0, 0.10, -0.55, 0.10, 0, 0, 0, 200, 0},
        {0.18, -0.10, 0.04, 0.06, 10, 10, 0, 170, 0},
        {0.40, -0.14, 0.12, 0.02, 14, 20, 0, 10, 0},
        {0.50, -0.12, 0.10, 0.00, 10, 14, 0, -8, 0},
        {0.62, -0.08, 0.06, -0.10, 4, -4, 0, 0, 0},
        {0.82, 0, -0.02, 0, 0, 2, 0, 0, 0},
        {0.94, 0, 0, 0, 0, 0, 0, 0, 0}}, -1, List.of(), List.of(new Swish(0.08, 1.4, 0.6), new Swish(0.3, 1.8, 0.7)));

    private static final Plan DAGGERS_CLASSIC = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.14, 0.01, -0.04, 0.02, -4, -4, 0, 0, 0},
        // Side by side with the flat sides to the eye, then crossed.
        {0.56, -0.10, 0.16, 0.26, 0, 44, 6, 0, 0},
        {1.10, -0.11, 0.17, 0.26, -6, 40, 2, 0, 0},
        {1.18, -0.11, 0.17, 0.26, -6, 40, 2, 0, 0},
        {1.50, -0.30, 0.14, 0.24, 0, 40, 40, 0, 0},
        {1.62, -0.28, 0.14, 0.24, 0, 40, 36, 0, 0},
        {2.00, -0.29, 0.15, 0.24, -4, 42, 38, 0, 0},
        {2.22, -0.08, 0.16, 0.26, 0, 40, -14, 0, 0},
        {2.52, -0.10, 0.16, 0.26, 0, 40, 0, 200, 0},
        {2.76, -0.10, 0.15, 0.26, 0, 36, 0, 366, 0},
        {3.06, -0.02, 0.02, 0.00, 0, -5, 0, 360, 0},
        {3.28, 0, 0, 0, 0, 0, 0, 360, 0}}, 1.14, List.of(), List.of(new Swish(0.2, 1.2, 0.5), new Swish(1.4, 1.5, 0.8),
            new Swish(2.1, 1.7, 0.7), new Swish(2.5, 1.8, 0.7)));

    private static final Plan DAGGERS_SPIN = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.12, 0.01, -0.04, 0.02, -4, -4, 0, 0, 0},
        {0.42, -0.10, 0.17, 0.24, 0, 42, 0, -20, 0},
        {0.74, -0.10, 0.18, 0.24, 0, 42, 0, 280, 0},
        {1.10, -0.10, 0.18, 0.24, 0, 42, 0, 760, 0},
        {1.40, -0.10, 0.18, 0.24, 0, 42, 0, 1090, 0},
        {1.52, -0.10, 0.17, 0.25, 0, 42, 0, 1080, 0},
        {2.00, -0.11, 0.17, 0.26, -6, 40, 2, 1080, 0},
        {2.08, -0.11, 0.17, 0.26, -6, 40, 2, 1080, 0},
        {2.38, -0.02, 0.02, 0.00, 0, -5, 0, 1080, 0},
        {2.60, 0, 0, 0, 0, 0, 0, 1080, 0}}, 2.04, List.of(), List.of(new Swish(0.5, 1.5, 0.6), new Swish(0.84, 1.7, 0.7),
            new Swish(1.1, 1.8, 0.7), new Swish(1.34, 1.6, 0.6)));

    private static final Plan DAGGERS_FLIP = new Plan(new double[][] {
        {0, 0, 0, 0, 0, 0, 0, 0, 0},
        {0.10, 0.01, -0.04, 0.02, -4, -4, 0, 0, 0},
        {0.36, -0.10, 0.16, 0.26, 0, 42, 0, 0, 0},
        {0.70, -0.10, 0.18, 0.26, 180, 40, 0, 0, 0},
        {1.10, -0.10, 0.17, 0.26, 360, 40, 0, 0, 0},
        {1.34, -0.30, 0.15, 0.24, 360, 40, 40, 0, 0},
        {1.46, -0.28, 0.15, 0.24, 360, 40, 36, 0, 0},
        {1.90, -0.29, 0.15, 0.24, 356, 42, 38, 0, 0},
        {1.98, -0.29, 0.15, 0.24, 356, 42, 38, 0, 0},
        {2.30, -0.04, 0.04, 0.00, 360, -5, -6, 0, 0},
        {2.54, 0, 0, 0, 360, 0, 0, 0, 0}}, 1.94, List.of(), List.of(new Swish(0.44, 1.4, 0.6), new Swish(0.84, 1.6, 0.6),
            new Swish(1.26, 1.5, 0.8), new Swish(2.1, 1.6, 0.6)));

    /** Fists forward, so the blades point away from you. */
    private static final InspectPose DAGGERS_REST = new InspectPose(-0.10, 0.16, -0.14, 74, 0, 42);

    private static final InspectPose BUTTERFLY_REST = new InspectPose(-0.10, 0.12, -0.02, 38, -4, 14);
    private static final InspectPose KARAMBIT_REST = new InspectPose(-0.10, 0.12, -0.02, 38, -4, 14);

    private KnifeMoves() {
    }

    /** A look made for this knife, or null when the common one is used. hand: whether a hand is seen around it. */
    static Plan plan(Knife knife, Style style, boolean hand) {
        return hand && knife == Knife.KARAMBIT ? KarambitMoves.plan(style) : switch (knife) {
            case NONE -> null;
            case BUTTERFLY -> switch (style) {
                case CLASSIC, RANDOM -> BUTTERFLY_CLASSIC;
                case SPIN -> BUTTERFLY_SPIN;
                case FLIP -> BUTTERFLY_FLIP;
                case TOSS, SHOWCASE -> null;
            };
            case KARAMBIT -> switch (style) {
                case CLASSIC, RANDOM -> KARAMBIT_CLASSIC;
                case SPIN -> KARAMBIT_SPIN;
                case FLIP -> KARAMBIT_FLIP;
                case TOSS, SHOWCASE -> null;
            };
            case FLIP -> switch (style) {
                case CLASSIC, RANDOM -> FLIP_CLASSIC;
                case SPIN -> FLIP_SPIN;
                case FLIP -> FLIP_FLIP;
                case TOSS, SHOWCASE -> null;
            };
            case BAYONET -> switch (style) {
                case CLASSIC, RANDOM -> BAYONET_CLASSIC;
                case SPIN -> BAYONET_SPIN;
                case FLIP -> BAYONET_FLIP;
                case TOSS, SHOWCASE -> null;
            };
            case HUNTING -> switch (style) {
                case CLASSIC, RANDOM -> HUNTING_CLASSIC;
                case SPIN -> HUNTING_SPIN;
                case FLIP -> HUNTING_FLIP;
                case TOSS, SHOWCASE -> null;
            };
            case KUNAI -> switch (style) {
                case CLASSIC, RANDOM -> KUNAI_CLASSIC;
                case SPIN -> KUNAI_SPIN;
                case FLIP -> KUNAI_FLIP;
                case TOSS, SHOWCASE -> null;
            };
            // The common ones are made for one hand.
            case DAGGERS -> switch (style) {
                case SPIN -> DAGGERS_SPIN;
                case FLIP, TOSS -> DAGGERS_FLIP;
                default -> DAGGERS_CLASSIC;
            };
        };
    }

    static Plan draw(Knife knife, boolean hand) {
        return hand && knife == Knife.KARAMBIT ? KarambitMoves.DRAW : switch (knife) {
            case NONE -> null;
            case BUTTERFLY -> BUTTERFLY_DRAW;
            case KARAMBIT -> KARAMBIT_DRAW;
            case BAYONET -> BAYONET_DRAW;
            case FLIP -> FLIP_DRAW;
            case HUNTING -> HUNTING_DRAW;
            case KUNAI -> KUNAI_DRAW;
            case DAGGERS -> DAGGERS_DRAW;
        };
    }

    /** A knife is held differently from a sword: closer, turned so that you see its side. Added to every pose. */
    public static InspectPose rest(Knife knife) {
        return switch (knife) {
            case NONE -> InspectPose.REST;
            case BUTTERFLY -> BUTTERFLY_REST;
            case KARAMBIT -> KARAMBIT_REST;
            case DAGGERS -> DAGGERS_REST;
            default -> KARAMBIT_REST;
        };
    }

    /**
     * How a knife is held when nothing happens, with a hand around it or alone. Its tip points into the picture. With a hand
     * it is further away, so that the arm behind it is seen too.
     */
    static InspectPose idle(Knife knife, boolean hand) {
        return switch (knife) {
            case NONE -> InspectPose.REST;
            case BUTTERFLY -> hand ? new InspectPose(-0.387, 0.240, -0.229, 65.6, -35.9, 46.2)
                    : new InspectPose(-0.200, 0.144, -0.008, 61.5, -35.8, 40.4);
            case KARAMBIT -> hand ? KarambitMoves.IDLE
                    : new InspectPose(-0.187, 0.159, -0.009, 56.1, -37.6, 31.4);
            case BAYONET -> hand ? new InspectPose(-0.397, 0.232, -0.231, 66.6, -36.4, 54.3)
                    : new InspectPose(-0.206, 0.140, -0.010, 61.2, -37.2, 45.4);
            case FLIP -> hand ? new InspectPose(-0.388, 0.237, -0.232, 60.9, -38.7, 47.2)
                    : new InspectPose(-0.201, 0.142, -0.011, 59.0, -38.1, 41.6);
            case HUNTING -> hand ? new InspectPose(-0.387, 0.225, -0.226, 70.9, -32.7, 53.5)
                    : new InspectPose(-0.203, 0.142, -0.009, 65.5, -35.4, 43.6);
            case KUNAI -> hand ? new InspectPose(-0.402, 0.230, -0.239, 70.8, -41.1, 54.2)
                    : new InspectPose(-0.213, 0.138, 0.004, 66.8, -39.8, 45.9);
            case DAGGERS -> hand ? new InspectPose(-0.310, 0.265, -0.430, 99.5, -44.6, 54.0)
                    : new InspectPose(-0.265, 0.202, -0.048, 96.5, -40.9, 46.3);
        };
    }

    /**
     * The pose that moves are added to. They start from {@link #rest}, so the more of a move there is the closer it is to
     * that.
     */
    public static InspectPose held(Knife knife, boolean hand, double moving) {
        InspectPose still = idle(knife, hand);
        return hand && knife == Knife.KARAMBIT ? still : InspectPose.REST.plus(still, 1 - moving).plus(rest(knife), moving);
    }

    /** The butterfly knife turns in circles in its spin. A hand flicks to and fro instead, and the handles do the rest. */
    static InspectPose wrist(Knife knife, Style style, InspectPose p) {
        if (knife != Knife.BUTTERFLY || style != Style.SPIN || p.roll() > -10) {
            return p;
        }
        double u = (-10 - p.roll()) / 660;
        double roll = u >= 1 ? p.roll() + 720 : -10 + 60 * u - 26 * Math.sin(4 * Math.PI * u);
        return new InspectPose(p.x(), p.y(), p.z(), p.yaw(), p.pitch(), roll);
    }

    /** Slow at the beginning and at the end. */
    public static double eased(double t) {
        return KnifeModel.soft(t);
    }

    /** How far an attack has taken the knife away from the way it is held, from 0 to 1. swing is from 0 to 1. */
    public static double reach(double swing) {
        return swing <= 0 || swing >= 1 ? 0 : Math.sin(Math.PI * Math.sqrt(swing));
    }

    /** Whether the attacks of a knife are made for an arm that the game does not swing as well. */
    public static boolean ownSwing(Knife knife, boolean hand) {
        return hand && knife == Knife.KARAMBIT;
    }

    /** What an attack adds: two slashes that take turns. swing is from 0 to 1. */
    public static InspectPose slash(Knife knife, boolean hand, double swing, boolean back) {
        if (knife == Knife.NONE || swing <= 0 || swing >= 1) {
            return InspectPose.REST;
        }
        if (ownSwing(knife, hand)) {
            return KarambitMoves.slash(swing, back);
        }
        double reach = reach(swing);
        double sweep = Math.sin(Math.PI * 2 * Math.sqrt(swing));
        return switch (knife) {
            // Straight punches. The game moves only the arm that really strikes, the other one goes all the way by itself.
            case DAGGERS -> back ? new InspectPose(-0.26 * reach, 0.16 * reach, -0.50 * reach, 0, -22 * reach, -14 * reach)
                    : new InspectPose(0.06 * reach, 0.52 * reach, -0.20 * reach, 0, 58 * reach, -14 * reach);
            // A stab comes after the cut.
            case BAYONET, KUNAI, FLIP -> back ? new InspectPose(-0.10 * reach, 0.44 * reach, -0.16 * reach, 34 * reach, 0, 40 * reach)
                    : new InspectPose(-0.02 * reach - 0.20 * sweep, 0.26 * reach, 0.1 * reach, 30 * reach, 0, 50 * reach);
            // Down from above, then across.
            case HUNTING -> back ? new InspectPose(-0.16 * reach + 0.22 * sweep, 0.26 * reach, 0.1 * reach, 30 * reach, 0, 112 * reach)
                    : new InspectPose(-0.10 * reach, 0.34 * reach - 0.16 * sweep, 0.06 * reach, 24 * reach, 0, 74 * reach);
            default -> back ? new InspectPose(-0.16 * reach + 0.22 * sweep, 0.26 * reach, 0.1 * reach, 30 * reach, 0, 112 * reach)
                    : new InspectPose(-0.02 * reach - 0.20 * sweep, 0.26 * reach, 0.1 * reach, 30 * reach, 0, 50 * reach);
        };
    }
}
