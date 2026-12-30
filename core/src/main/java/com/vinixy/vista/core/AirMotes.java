package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;

/**
 * What floats in the air around the camera. Each speck's place depends only on its number and the time, wrapped into a box
 * around the camera, so nothing is stored and any moment can be drawn. Many small ones fill a wide box and a few large ones
 * a small box close by, which gives depth. Those behind the camera are skipped, and close to the camera the middle of the
 * view stays free.
 */
final class AirMotes {
    private static final double WIDE = 24;
    private static final double CLOSE = 11;

    /** The wind always blows the same way, or everything in the air would turn at once. */
    private static final double WIND_X = 0.88;
    private static final double WIND_Z = 0.47;
    /** Two trains of gusts whose lengths never line up. */
    private static final double GUST = Math.TAU / 12.7;
    private static final double SWELL = Math.TAU / 20.3;
    /** A gust reaches one part of the air after the other. */
    private static final int BANDS = 16;
    private static final double LAG = 0.13;

    private static final int POLLEN = 0xFFFFD35E;
    private static final int[] SNOW = {0xFF7FA6D2, 0xFFA5C6E6, 0xFFC9E0F3, 0xFFE2F0FA, 0xFFF4FAFF, 0xFFFFFFFF, 0xFFFFFFFF};

    private final Brush brush;
    private final AirShape.View view;
    private final AirShape.Shades shades = new AirShape.Shades();
    private final AirShape.Pose pose = new AirShape.Pose();
    private final AirShape.Pose part = new AirShape.Pose();
    private final double t;
    private final double camX;
    private final double camY;
    private final double camZ;
    private final int color;
    /** For each band how far the wind has carried things, and how hard it blows now. */
    private final double[] carried = new double[BANDS];
    private final double[] blow = new double[BANDS];

    /** The speck that is drawn now: its place from the camera, how much of it is left, and its random numbers. */
    private double x;
    private double y;
    private double z;
    private double distance;
    private double left;
    private double r1;
    private double r2;
    private double r3;
    private double r4;
    private int number;
    private double phase;
    private double wind;
    private double gust;

    private AirMotes(long millis, double camX, double camY, double camZ, int color, Brush brush) {
        this.brush = brush;
        this.camX = camX;
        this.camY = camY;
        this.camZ = camZ;
        this.color = color;
        view = new AirShape.View(brush);
        t = millis / 1000.0;
        for (int i = 0; i < BANDS; i++) {
            double a = t * GUST - i * LAG;
            double b = t * SWELL - i * LAG + 1;
            carried[i] = blown(a) / GUST + 0.8 * blown(b) / SWELL;
            blow[i] = strength(a) + 0.8 * strength(b);
        }
    }

    static void draw(Visuals.Ambience style, long millis, double camX, double camY, double camZ, int color, Brush brush) {
        if (style == Visuals.Ambience.NONE) {
            return;
        }
        AirMotes air = new AirMotes(millis, camX, camY, camZ, color, brush);
        switch (style) {
            case NONE -> {
            }
            case FIREFLIES -> air.fireflies();
            case EMBERS -> air.embers();
            case STARDUST -> air.stardust();
            case PETALS -> air.petals();
            case SNOW -> air.snow();
            case LEAVES -> air.leaves();
        }
    }

    /** Calm most of the time, then a push that comes and goes softly. From 0 to 1. */
    private static double strength(double a) {
        double c = 0.5 + 0.5 * Math.cos(a);
        return c * c * c * c;
    }

    /** The sum of strength up to now, so a speck's place is known without having followed it. */
    private static double blown(double a) {
        return 35 * a / 128 + 7 * Math.sin(a) / 16 + 7 * Math.sin(2 * a) / 64 + Math.sin(3 * a) / 48 + Math.sin(4 * a) / 512;
    }

    private void pick(int i) {
        number = i;
        r1 = Noise.at(i, 1);
        r2 = Noise.at(i, 2);
        r3 = Noise.at(i, 3);
        r4 = Noise.at(i, 5);
        phase = r4 * Math.TAU;
        int band = (int) (r1 * BANDS);
        wind = carried[band];
        gust = blow[band];
    }

    /** Puts the speck into a box around the camera. Returns whether there is anything to see of it. */
    private boolean place(double box, double wx, double wy, double wz) {
        double high = r2 * box + wy;
        y = wrap(high - camY, box);
        // Whenever one leaves at the bottom, another comes in at the top somewhere else.
        int floor = (int) Math.round((camY + y - high) / box);
        x = wrap((r1 + Noise.at(number + floor * 1009, 6)) * box + wx - camX, box);
        z = wrap((r3 + Noise.at(number + floor * 1009, 7)) * box + wz - camZ, box);
        distance = Math.sqrt(x * x + y * y + z * z);
        double ahead = x * view.ahead[0] + y * view.ahead[1] + z * view.ahead[2];
        // Even the widest view does not reach further to the side than this.
        if (distance > box / 2 || ahead < distance * 0.15 - 0.3) {
            return false;
        }
        left = Math.min(1, (box / 2 - distance) / (box * 0.12)) * Math.clamp((distance - 1.1) / 1.4, 0, 1);
        double side = Math.sqrt(Math.max(0, distance * distance - ahead * ahead)) / Math.max(0.01, ahead);
        double far = smooth(3.5, 7.5, distance);
        left *= far + (1 - far) * smooth(0.26, 0.6, side);
        return left > 0.004;
    }

    private static double wrap(double value, double box) {
        return value - Math.floor(value / box + 0.5) * box;
    }

    private static double smooth(double from, double to, double value) {
        double k = Math.clamp((value - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    // ---- matter

    /** Most rock from side to side like a falling sheet of paper, some turn over and over. Wind makes both faster. */
    private void leaves() {
        int[][] ramps = {Pix.ramp(color, AirShape.TONES), Pix.ramp(Colors.mix(color, 0xFFE0482E, 0.72), AirShape.TONES),
            Pix.ramp(Colors.mix(color, 0xFFFFC23E, 0.8), AirShape.TONES)};
        for (int i = 0; i < 520; i++) {
            pick(i);
            boolean large = i < 30;
            boolean middle = i < 130;
            double heavy = large ? 1 : middle ? 0.8 : 0.6;
            double swing = t * (1.9 - 0.6 * heavy + 0.4 * r2) + 1.1 * wind + phase;
            double way = phase * 3 + 0.2 * t;
            double out = (0.22 + 0.2 * r3) * Math.sin(swing);
            double along = 0.3 * t + (1.9 - 0.5 * heavy + 0.4 * r4) * wind;
            if (!place(large ? CLOSE : WIDE, WIND_X * along + Math.cos(way) * out,
                    -t * (0.42 + 0.2 * r4 + 0.12 * heavy) + 0.45 * gust + 0.07 * Math.cos(2 * swing),
                    WIND_Z * along + Math.sin(way) * out)) {
                continue;
            }
            boolean tumbles = i % 3 == 0;
            double pitch = tumbles ? 1.7 * t + 2.6 * wind + phase : 0.35 + 1.05 * Math.cos(swing);
            pose.turn(way, pitch, 0.6 * Math.sin(swing * 0.5 + phase * 5));
            double size = Math.sqrt(left);
            double fold = 0.35 + 0.15 * Math.sin(swing + 1);
            shades.light(ramps[i % 7 % 3], pose, fold, view);
            double big = (large ? 0.14 + 0.06 * r2 : middle ? 0.1 + 0.03 * r2 : 0.06 + 0.035 * r2) * size;
            AirShape.sheet(brush, Sprite.LEAF, x, y, z, big, 0.75 + 0.4 * r4, large ? 3 : middle ? 2 : 1, pose, fold,
                    middle ? 0.25 + 0.35 * Math.sin(swing * 0.7) : 0, 5, 3, shades);
        }
    }

    /** Lighter than leaves: they run far with a gust and spin on their way down in small circles. */
    private void petals() {
        int[] deep = Pix.ramp(color, AirShape.TONES);
        int[] pale = pale(deep);
        for (int i = 0; i < 700; i++) {
            pick(i);
            boolean large = i < 64;
            boolean flower = i < 11;
            boolean middle = i < 300;
            double turn = t * (1.1 + 0.7 * r2) * (i % 2 == 0 ? 1 : -1) + 1.4 * wind + phase;
            double wide = 0.16 + 0.14 * r3;
            double along = 0.42 * t + (2.5 + 0.8 * r4) * wind;
            if (!place(large ? CLOSE : WIDE, WIND_X * along + Math.cos(turn) * wide,
                    -t * (0.3 + 0.2 * r4) + 0.6 * gust + 0.05 * Math.sin(2 * turn), WIND_Z * along + Math.sin(turn) * wide)) {
                continue;
            }
            double size = Math.sqrt(left);
            int[] ramp = i % 3 == 0 ? deep : pale;
            if (flower) {
                pose.turn(turn * 0.8, -0.5 + 0.35 * Math.sin(turn * 0.7), 0.35 * Math.sin(turn));
                blossom(brush, x, y, z, 0.095 * size, pose, part, ramp, shades, view);
                continue;
            }
            // A petal hangs from its heavy base and flips when it runs out of air.
            pose.turn(turn, 0.5 + 0.8 * Math.sin(turn * 1.3 + phase) + (i % 4 == 0 ? 2.2 * wind : 0), 0.7 * Math.cos(turn * 0.9));
            double fold = 0.4;
            shades.light(ramp, pose, fold, view);
            double big = (large ? 0.1 + 0.035 * r2 : middle ? 0.09 + 0.03 * r2 : 0.065 + 0.03 * r2) * size;
            AirShape.sheet(brush, Sprite.PETAL, x, y, z, big, 1, large ? 3 : middle ? 2 : 1, pose, fold,
                    middle ? 0.5 + 0.3 * Math.sin(turn) : 0, 5, 3, shades);
        }
    }

    /** Lighter, but its shadows keep their colour instead of turning grey. */
    static int[] pale(int[] ramp) {
        int[] out = new int[AirShape.TONES];
        for (int i = 0; i < out.length; i++) {
            out[i] = Colors.mix(ramp[Math.min(out.length - 1, i + 1)], Colors.WHITE, 0.3 + 0.04 * i);
        }
        return out;
    }

    /** Five petals like a cup around a yellow heart. */
    static void blossom(Brush brush, double x, double y, double z, double size, AirShape.Pose pose, AirShape.Pose part,
            int[] ramp, AirShape.Shades shades, AirShape.View view) {
        for (int i = 0; i < 5; i++) {
            part.on(pose, i * Math.TAU / 5, 0.4);
            shades.light(ramp, part, 0.3, view);
            double[] m = part.m;
            double out = 0.5 * size;
            AirShape.sheet(brush, Sprite.PETAL, x + m[3] * out, y + m[4] * out, z + m[5] * out, out, 1.05, 1, part, 0.3, 0, 5, 2,
                    shades);
        }
        double[] m = pose.m;
        double up = 0.14 * size;
        AirShape.card(brush, Sprite.DISC, x + m[6] * up, y + m[7] * up, z + m[8] * up, 0.2 * size, pose, POLLEN);
    }

    /** Fine snow is quick and goes with the wind, large flakes sink slowly and turn. */
    private void snow() {
        for (int i = 0; i < 1000; i++) {
            pick(i);
            boolean large = i < 46;
            boolean middle = i < 230;
            double heavy = large ? 0 : middle ? 0.4 : 0.6 + 0.4 * r3;
            double sway = t * (0.7 + 0.5 * r2) + phase;
            double wide = large ? 0.35 : 0.16;
            double along = (0.2 + 0.25 * heavy) * t + (1.2 + 1.7 * heavy) * wind;
            if (!place(large ? CLOSE : WIDE, WIND_X * along + wide * Math.sin(sway),
                    -t * (0.55 + 0.75 * heavy) + 0.3 * gust, WIND_Z * along + wide * Math.cos(sway * 0.8))) {
                continue;
            }
            double size = Math.sqrt(left);
            if (large) {
                // Never quite from the side, where nothing would be left of it.
                facing(phase + 0.3 * t);
                part.on(pose, phase + 0.5 * wind, 0.95 * Math.sin(sway));
                AirShape.card(brush, Sprite.SNOW, x, y, z, (0.085 + 0.05 * r2) * size, part, SNOW[5]);
            } else if (middle) {
                facing(phase + t * (r3 - 0.5));
                double big = (0.045 + 0.02 * r2) * size;
                // Three bars make six arms, which is all one can tell from further away.
                for (int k = 0; k < 3; k++) {
                    bar(k * Math.PI / 3, big, big * 0.16, SNOW[5]);
                }
            } else {
                brush.billboard(Sprite.DISC, x, y, z, (0.022 + 0.022 * r2 * r2 + 0.01 * r4) * size, 0, SNOW[2 + i % 4]);
            }
        }
    }

    /** A strip through the middle of the speck that lies in the plane of the pose. */
    private void bar(double turn, double length, double wide, int argb) {
        double[] m = pose.m;
        double c = Math.cos(turn);
        double n = Math.sin(turn);
        for (int k = 0; k < 4; k++) {
            double a = k == 0 || k == 3 ? -wide : wide;
            double b = k < 2 ? -length : length;
            double u = a * c - b * n;
            double v = a * n + b * c;
            brush.point(brush.plain, x + m[0] * u + m[3] * v, y + m[1] * u + m[4] * v, z + m[2] * u + m[5] * v,
                    Motes.Speck.THIN, 0.5, argb);
        }
    }

    /** Turns the pose towards the viewer. */
    private void facing(double turn) {
        double c = Math.cos(turn);
        double n = Math.sin(turn);
        for (int k = 0; k < 3; k++) {
            pose.m[k] = view.right[k] * c + view.up[k] * n;
            pose.m[3 + k] = view.up[k] * c - view.right[k] * n;
            pose.m[6 + k] = -view.ahead[k];
        }
    }

    /** One pixel that faces the viewer. */
    private void speck(double size, int argb) {
        double[] r = view.right;
        double[] u = view.up;
        for (int c = 0; c < 4; c++) {
            double a = c == 0 || c == 3 ? -size : size;
            double b = c < 2 ? -size : size;
            brush.point(brush.plain, x + r[0] * a + u[0] * b, y + r[1] * a + u[1] * b, z + r[2] * a + u[2] * b,
                    Motes.Speck.THIN, 0.5, argb);
        }
    }

    // ---- light

    /** Each one breathes in, glows, breathes out slowly and rests in the dark while it flies on. */
    private void fireflies() {
        int[] ramp = Pix.ramp(color, AirShape.TONES);
        for (int i = 0; i < 270; i++) {
            pick(i);
            double beat = t / (4.4 + 2.6 * r2) + r4;
            beat -= Math.floor(beat);
            double breath = smooth(0, 0.22, beat) * (1 - smooth(0.42, 0.88, beat));
            boolean large = i < 26;
            if (!place(large ? CLOSE : WIDE, wander(t, 0), wander(t, 1) * 0.7, wander(t, 2))) {
                continue;
            }
            double shine = left * breath;
            double size = (large ? 1 : 0.7 + 0.5 * r3) * (0.7 + 0.3 * breath);
            int halo = i % 3 == 0 ? ramp[4] : i % 3 == 1 ? ramp[3] : Colors.mix(ramp[3], ramp[2], 0.4);
            // A last glimmer stays, so one can follow it to where it lights up again.
            speck(0.011 * size * Math.sqrt(left), Colors.fade(Colors.mix(halo, ramp[6], breath), 0.25 + 0.75 * breath));
            if (shine < 0.03) {
                continue;
            }
            brush.billboard(Sprite.GLOW, x, y, z, 0.3 * size, 0, Colors.fade(halo, 0.42 * shine));
            brush.billboard(Sprite.GLOW, x, y, z, 0.085 * size, 0, Colors.fade(ramp[5], 0.9 * shine));
            // Its light hangs in the air for a moment.
            for (int k = 1; large && k <= 3; k++) {
                double before = t - k * 0.13;
                double left = 1 - k / 4.0;
                brush.billboard(Sprite.GLOW, x + wander(before, 0) - wander(t, 0), y + (wander(before, 1) - wander(t, 1)) * 0.7,
                        z + wander(before, 2) - wander(t, 2), 0.045 * size * (0.4 + 0.6 * left), 0,
                        Colors.fade(halo, 0.7 * shine * left));
            }
        }
    }

    /** Loops that never repeat in the same place, along one axis. */
    private double wander(double at, int axis) {
        double a = at * (0.55 + 0.35 * r3) + phase + axis * 2.1;
        return 0.75 * Math.sin(a) + 0.32 * Math.sin(2.3 * a + phase * (axis + 1)) + 0.1 * Math.sin(5.1 * a);
    }

    /** Sparks of a fire that is out of sight: carried up, bent by the wind, glowing up in a gust and cooling again. */
    private void embers() {
        int[] ramp = Pix.ramp(color, AirShape.TONES);
        for (int i = 0; i < 760; i++) {
            pick(i);
            boolean large = i < 34;
            boolean middle = i < 260;
            double curl = t * (1.3 + r2) + phase;
            double wide = 0.12 + 0.16 * r3;
            double along = 0.25 * t + (1.9 + r4) * wind;
            double rise = 0.42 + 0.5 * r4;
            if (!place(large ? CLOSE : WIDE, WIND_X * along + wide * Math.sin(curl), t * rise + 0.5 * gust,
                    WIND_Z * along + wide * Math.cos(curl))) {
                continue;
            }
            double pulse = 0.5 + 0.5 * Math.sin(t * (0.8 + r3) + phase * 3);
            double heat = Math.clamp(0.25 + 0.45 * pulse + 0.35 * gust + 0.12 * Math.sin(t * 13 + phase * 7), 0, 1);
            int tint = heat > 0.55 ? Colors.mix(ramp[4], ramp[6], (heat - 0.55) * 1.6)
                    : Colors.mix(ramp[3], ramp[4], heat / 0.55);
            double size = (large ? 0.013 + 0.007 * r2 : middle ? 0.021 : 0.014) * (0.75 + 0.35 * heat);
            double shine = left * (0.6 + 0.4 * heat);
            // The tail points back along the way it came.
            double speed = 0.25 + (1.9 + r4) * gust;
            double vx = WIND_X * speed + wide * (1.3 + r2) * Math.cos(curl);
            double vz = WIND_Z * speed - wide * (1.3 + r2) * Math.sin(curl);
            if (large || middle) {
                double tail = large ? 0.2 : 0.13;
                beam(-vx * tail, -rise * tail, -vz * tail, size * 1.7, Colors.fade(ramp[3], 0.8 * shine));
            }
            if (large || number < 170) {
                brush.billboard(Sprite.GLOW, x, y, z, large ? 0.18 : 0.15, 0, Colors.fade(ramp[3], 0.6 * shine));
            }
            double turn = curl * 1.5;
            brush.billboard(large ? Sprite.SOLID : Sprite.GLOW, x, y, z, large ? size : size * 2.4, turn,
                    Colors.fade(tint, shine));
        }
    }

    /** A line of light from the speck to somewhere near it, wide at the speck and gone at the end. */
    private void beam(double dx, double dy, double dz, double wide, int argb) {
        double sx = dy * z - dz * y;
        double sy = dz * x - dx * z;
        double sz = dx * y - dy * x;
        double k = wide / Math.max(1e-6, Math.sqrt(sx * sx + sy * sy + sz * sz));
        sx *= k;
        sy *= k;
        sz *= k;
        int end = argb & 0xFFFFFF;
        brush.point(Sprite.GLOW, x + sx, y + sy, z + sz, 0, 0.5, argb);
        brush.point(Sprite.GLOW, x - sx, y - sy, z - sz, 1, 0.5, argb);
        brush.point(Sprite.GLOW, x + dx - sx * 0.3, y + dy - sy * 0.3, z + dz - sz * 0.3, 1, 0.5, end);
        brush.point(Sprite.GLOW, x + dx + sx * 0.3, y + dy + sy * 0.3, z + dz + sz * 0.3, 0, 0.5, end);
    }

    /** Fine dust that hangs almost still. A slow wave of light runs through it and wakes the stars on its way. */
    private void stardust() {
        int[] ramp = Pix.ramp(Colors.mix(color, Colors.WHITE, 0.25), AirShape.TONES);
        for (int i = 0; i < 760; i++) {
            pick(i);
            boolean large = i < 30;
            boolean middle = i < 210;
            double drift = t * 0.12 + 0.7 * wind;
            double eddy = t * (0.25 + 0.2 * r2) + phase;
            if (!place(large ? CLOSE : WIDE, WIND_X * drift + 0.5 * Math.sin(eddy),
                    -t * (0.07 + 0.08 * r4) + 0.3 * Math.sin(eddy * 1.3), WIND_Z * drift + 0.5 * Math.cos(eddy))) {
                continue;
            }
            double wave = ((x + camX) * 0.62 + (y + camY) * 0.3 + (z + camZ) * 0.5) / 15 - t / 7;
            wave -= Math.floor(wave);
            double woken = Math.exp(-Math.pow((wave - 0.5) / 0.13, 2));
            double twinkle = 0.5 + 0.5 * Math.sin(t * (1.1 + 1.4 * r3) + phase * 5);
            double shine = left * Math.min(1, 0.45 + 0.35 * twinkle * twinkle + 0.6 * woken);
            int tint = i % 4 == 0 ? ramp[6] : i % 4 == 1 ? ramp[3] : ramp[5];
            if (!middle) {
                brush.billboard(Sprite.GLOW, x, y, z, (0.036 + 0.03 * r2) * (0.8 + 0.5 * woken), 0, Colors.fade(tint, shine));
                continue;
            }
            double size = (large ? 0.15 : 0.12 + 0.07 * r2) * (0.4 + 0.75 * shine);
            brush.billboard(Sprite.SPARK, x, y, z, size, 0, Colors.fade(tint, shine));
            if (large) {
                // Second, shorter rays between the first, only while the wave passes.
                brush.billboard(Sprite.SPARK, x, y, z, size * 0.62, Math.PI / 4, Colors.fade(ramp[4], shine * woken));
                brush.billboard(Sprite.GLOW, x, y, z, 0.2, 0, Colors.fade(ramp[3], 0.45 * shine * woken));
            }
        }
    }
}
