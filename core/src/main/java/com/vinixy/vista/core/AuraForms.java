package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;

/**
 * What surrounds the player, drawn around the place between their feet. Every aura has one form that can be read from any
 * side and one slow rhythm; the few loose parts follow from that form.
 */
final class AuraForms {
    private static final double GOLDEN = 2.399963;

    private final Brush brush;
    private final AirShape.View view;
    private final double t;
    private final int color;
    private final int[] ramp;

    private AuraForms(long millis, int color, Brush brush) {
        this.brush = brush;
        this.color = color;
        view = new AirShape.View(brush);
        t = millis / 1000.0;
        ramp = Pix.ramp(color, AirShape.TONES);
    }

    static void draw(Visuals.Aura style, long millis, double x, double y, double z, int color, Brush brush) {
        if (style == Visuals.Aura.NONE) {
            return;
        }
        AuraForms a = new AuraForms(millis, color, x == 0 && y == 0 && z == 0 ? brush : brush.moved(x, y, z));
        switch (style) {
            case NONE -> {
            }
            case ORBIT -> a.orbit();
            case RISING -> a.rising();
            case SIGIL -> a.sigil();
            case PETALS -> a.petals();
            case FLAMES -> a.flames();
        }
    }

    private static double smooth(double from, double to, double value) {
        double k = Math.clamp((value - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static double part(double value) {
        return value - Math.floor(value);
    }

    // ---- orbit

    /** Three crossed paths around the body. A comet runs along each, quickly at the bottom and slowly over the top. */
    private void orbit() {
        int steps = 48;
        double[] a = new double[3];
        double[] b = new double[3];
        for (int comet = 0; comet < 3; comet++) {
            double run = t * 1.25 + comet * Math.TAU / 3;
            double head = run + 0.38 * Math.cos(run);
            for (int i = 0; i < steps; i++) {
                // Counted back from the comet: its tail is bright and wide, the rest of the path only a thread.
                double behind = (double) i / steps;
                double next = (i + 1.0) / steps;
                path(a, comet, head - behind * Math.TAU);
                path(b, comet, head - next * Math.TAU);
                double tail = Math.pow(1 - smooth(0, 0.42, behind), 1.6);
                double tail2 = Math.pow(1 - smooth(0, 0.42, next), 1.6);
                if (behind < 0.42) {
                    band(a, b, 0.018 + 0.1 * tail, 0.018 + 0.1 * tail2, Colors.fade(ramp[3], 0.55 * tail),
                            Colors.fade(ramp[3], 0.55 * tail2));
                }
                band(a, b, 0.016 + 0.016 * tail, 0.016 + 0.016 * tail2,
                        Colors.fade(Colors.mix(ramp[3], ramp[6], tail), 0.2 + 0.8 * tail),
                        Colors.fade(Colors.mix(ramp[3], ramp[6], tail2), 0.2 + 0.8 * tail2));
            }
            path(a, comet, head);
            brush.billboard(Sprite.GLOW, a[0], a[1], a[2], 0.26, 0, Colors.fade(ramp[3], 0.7));
            brush.billboard(Sprite.SOLID, a[0], a[1], a[2], 0.036, Math.PI / 4 + run, ramp[6]);
            brush.billboard(Sprite.SPARK, a[0], a[1], a[2], 0.2, 0, Colors.fade(ramp[5], 0.8));
            // Crumbs that the comet has lost sink out of its tail.
            for (int i = 0; i < 9; i++) {
                double life = part(t * 0.45 + i / 9.0 + comet * 0.31);
                double lost = run - life / 0.45 * 1.25;
                path(b, comet, lost + 0.38 * Math.cos(lost));
                double shine = Math.min(1, life * 8) * (1 - life);
                brush.billboard(Sprite.SOLID, b[0] * (1 + 0.12 * life), b[1] - 0.28 * life * life, b[2] * (1 + 0.12 * life),
                        0.013 * (1 - 0.5 * life), i + life * 3, Colors.fade(ramp[5], shine));
            }
        }
    }

    /** A circle around the middle of the body, leaning to one of three sides. */
    private void path(double[] to, int comet, double angle) {
        double r = 0.92 + 0.03 * Math.sin(t * 1.1 + comet);
        double lean = 0.52;
        double turn = comet * Math.TAU / 3 + t * 0.09;
        double u = Math.cos(angle) * r;
        double v = Math.sin(angle) * r;
        to[0] = u * Math.cos(turn) - v * Math.cos(lean) * Math.sin(turn);
        to[1] = 0.95 + v * Math.sin(lean) * 1.25;
        to[2] = u * Math.sin(turn) + v * Math.cos(lean) * Math.cos(turn);
    }

    /** A soft strip between two places that turns its broad side to the viewer. */
    private void band(double[] a, double[] b, double wide, double wide2, int ca, int cb) {
        double dx = b[0] - a[0];
        double dy = b[1] - a[1];
        double dz = b[2] - a[2];
        double[] f = view.ahead;
        double sx = dy * f[2] - dz * f[1];
        double sy = dz * f[0] - dx * f[2];
        double sz = dx * f[1] - dy * f[0];
        double k = 1 / Math.max(1e-6, Math.sqrt(sx * sx + sy * sy + sz * sz));
        brush.point(Sprite.GLOW, a[0] + sx * k * wide, a[1] + sy * k * wide, a[2] + sz * k * wide, 0, 0.5, ca);
        brush.point(Sprite.GLOW, a[0] - sx * k * wide, a[1] - sy * k * wide, a[2] - sz * k * wide, 1, 0.5, ca);
        brush.point(Sprite.GLOW, b[0] - sx * k * wide2, b[1] - sy * k * wide2, b[2] - sz * k * wide2, 1, 0.5, cb);
        brush.point(Sprite.GLOW, b[0] + sx * k * wide2, b[1] + sy * k * wide2, b[2] + sz * k * wide2, 0, 0.5, cb);
    }

    // ---- rising

    /** Rings of light are drawn together on the floor, climb the body and open above the head, one every two seconds. */
    private void rising() {
        brush.ground(Sprite.GLOW, 0, 0.03, 0, 1.25, 0, Colors.fade(ramp[2], 0.5));
        for (int k = 0; k < 2; k++) {
            double life = part(t / 4.4 + k * 0.5);
            double gather = smooth(0, 0.3, life);
            if (life < 0.34) {
                brush.ground(Sprite.RING, 0, 0.035 + 0.002 * k, 0, 1.5 - 0.62 * gather, 0,
                        Colors.fade(ramp[3], 0.85 * Math.min(1, life * 8) * (1 - smooth(0.24, 0.34, life))));
            }
            double climb = smooth(0.2, 0.96, life);
            double shine = smooth(0.2, 0.32, life) * (1 - smooth(0.78, 0.98, life));
            if (shine > 0.01) {
                hoop(climb, shine);
            }
        }
        for (int i = 0; i < 17; i++) {
            double life = part(t * (0.16 + 0.1 * Noise.at(i, 4)) + Noise.at(i, 5));
            double angle = i * GOLDEN + life * 1.2;
            double r = 0.55 + 0.35 * Noise.at(i, 7);
            double shine = Math.sin(life * Math.PI);
            double size = 0.013 + 0.01 * Noise.at(i, 8);
            double x = Math.cos(angle) * r;
            double z = Math.sin(angle) * r;
            double y = 0.05 + life * 2;
            brush.streak(Sprite.GLOW, x, y - 0.07, z, size * 1.3, 0.12, Colors.fade(ramp[3], 0.75 * shine));
            brush.billboard(Sprite.SOLID, x, y, z, size, Math.PI / 4, Colors.fade(ramp[5], shine));
        }
    }

    /** One ring on its way up: a sharp lower edge with light trailing below it. */
    private void hoop(double climb, double shine) {
        int sides = 28;
        double y = 0.06 + 2.02 * climb;
        double r = 0.7 - 0.1 * Math.sin(climb * Math.PI) + 0.25 * smooth(0.75, 1, climb);
        for (int i = 0; i < sides; i++) {
            double a = Math.TAU * i / sides;
            double b = Math.TAU * (i + 1) / sides;
            double ax = Math.cos(a) * r;
            double az = Math.sin(a) * r;
            double bx = Math.cos(b) * r;
            double bz = Math.sin(b) * r;
            int top = Colors.fade(ramp[5], shine);
            int low = Colors.fade(ramp[3], 0.5 * shine * (0.5 + 0.5 * Noise.smooth(i / 3.0 + climb * 6, 12, 9)));
            double tail = 0.42 * smooth(0, 0.2, climb);
            brush.point(Sprite.GLOW, ax, y + 0.035, az, 0, 0.5, top);
            brush.point(Sprite.GLOW, bx, y + 0.035, bz, 0, 0.5, top);
            brush.point(Sprite.GLOW, bx, y - 0.035, bz, 1, 0.5, top);
            brush.point(Sprite.GLOW, ax, y - 0.035, az, 1, 0.5, top);
            brush.point(Sprite.SOLID, ax, y, az, 0.5, 0.5, low);
            brush.point(Sprite.SOLID, bx, y, bz, 0.5, 0.5, low);
            brush.point(Sprite.SOLID, bx, y - tail, bz, 0.5, 0.5, low & 0xFFFFFF);
            brush.point(Sprite.SOLID, ax, y - tail, az, 0.5, 0.5, low & 0xFFFFFF);
        }
    }

    // ---- sigil

    /** The seal turns on by a sixth every few seconds, like a lock. Then its six circles meet the six lights again. */
    private void sigil() {
        double beat = t / 3.6;
        double turned = Math.floor(beat) + smooth(0, 0.3, part(beat));
        double since = part(beat);
        double click = Math.exp(-Math.pow((since - 0.3) / 0.07, 2)) + (since > 0.3 ? 0.55 * Math.exp((0.3 - since) * 7) : 0);
        click = Math.min(1, click);
        double turn = turned * Math.TAU / 6;
        brush.ground(Sprite.GLOW, 0, 0.02, 0, 1.7, 0, Colors.fade(ramp[2], 0.4 + 0.3 * click));
        brush.ground(Sprite.SIGIL, 0, 0.03, 0, 1.35, turn, Colors.mix(color, ramp[5], 0.45 * click));
        double wave = since - 0.3;
        if (wave > 0) {
            brush.ground(Sprite.RING, 0, 0.035, 0, 1.2 + 0.85 * (1 - Math.pow(1 - wave / 0.7, 2)), 0,
                    Colors.fade(ramp[4], 0.55 * Math.min(1, wave * 16) * Math.pow(1 - wave / 0.7, 2)));
        }
        brush.ground(Sprite.DOUBLE_RING, 0, 0.2 + 0.05 * Math.sin(t * 0.9), 0, 0.92, -turn * 0.5,
                Colors.fade(ramp[4], 0.4 + 0.4 * click));
        veil(1.25, 0.34 + 0.34 * click, 0.7 + 0.6 * click);
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.TAU / 6;
            double x = Math.cos(angle) * 0.985;
            double z = Math.sin(angle) * 0.985;
            // One light after the other wakes up on the way to the next turn.
            double lit = Math.max(click, 0.35 + 0.65 * smooth(0.36 + i * 0.08, 0.44 + i * 0.08, since)
                    * (1 - smooth(0.9, 1, since)));
            double y = 0.34 + 0.09 * Math.sin(t * 1.3 + i * 1.05) + 0.14 * click;
            brush.streak(Sprite.GLOW, x, y * 0.5, z, 0.035, y * 0.55, Colors.fade(ramp[3], 0.6 * lit));
            brush.billboard(Sprite.GLOW, x, y, z, 0.17, 0, Colors.fade(ramp[3], 0.6 * lit));
            gem(x, y, z, 0.034, 0.075, Colors.fade(Colors.mix(ramp[4], ramp[6], lit), 0.5 + 0.5 * lit));
        }
        for (int i = 0; i < 14; i++) {
            double life = part(t * 0.22 + Noise.at(i, 10));
            double angle = i * GOLDEN + turn;
            double r = 0.7 + 0.55 * Noise.at(i, 11);
            double shine = Math.min(1, life * 6) * (1 - life);
            brush.billboard(Sprite.SOLID, Math.cos(angle) * r, 0.06 + life * 0.9, Math.sin(angle) * r, 0.012, Math.PI / 4,
                    Colors.fade(ramp[5], shine));
        }
    }

    /** An upright diamond that faces the viewer. */
    private void gem(double x, double y, double z, double wide, double high, int argb) {
        double rx = view.right[0] * wide;
        double rz = view.right[2] * wide;
        brush.point(Sprite.SOLID, x, y - high, z, 0.5, 0.5, argb);
        brush.point(Sprite.SOLID, x + rx, y, z + rz, 0.5, 0.5, argb);
        brush.point(Sprite.SOLID, x, y + high, z, 0.5, 0.5, argb);
        brush.point(Sprite.SOLID, x - rx, y, z - rz, 0.5, 0.5, argb);
    }

    /** A curtain of light standing on a circle. */
    private void veil(double r, double height, double strength) {
        int sides = 48;
        for (int i = 0; i < sides; i++) {
            double a = Math.TAU * i / sides;
            double b = Math.TAU * (i + 1) / sides;
            int ca = Colors.fade(color, strength * sheer(a) * (0.06 + 0.22 * Noise.smooth(i / 3.0 + t * 0.6, 16, 9)));
            int cb = Colors.fade(color, strength * sheer(b) * (0.06 + 0.22 * Noise.smooth((i + 1) / 3.0 + t * 0.6, 16, 9)));
            brush.point(Sprite.SOLID, Math.cos(a) * r, 0.03, Math.sin(a) * r, 0.5, 0.5, ca);
            brush.point(Sprite.SOLID, Math.cos(b) * r, 0.03, Math.sin(b) * r, 0.5, 0.5, cb);
            brush.point(Sprite.SOLID, Math.cos(b) * r, 0.03 + height, Math.sin(b) * r, 0.5, 0.5, cb & 0xFFFFFF);
            brush.point(Sprite.SOLID, Math.cos(a) * r, 0.03 + height, Math.sin(a) * r, 0.5, 0.5, ca & 0xFFFFFF);
        }
    }

    /** Light has no edge, so a curtain is gone where it would be seen from the side. */
    private double sheer(double angle) {
        double beside = brush.beside(Math.cos(angle), Math.sin(angle));
        return Math.pow(1 - beside * beside, 0.75);
    }

    // ---- petals

    /** Two garlands wind up around the body. At the top the petals come loose and sail down on the outside. */
    private void petals() {
        int[] pale = AirMotes.pale(ramp);
        AirShape.Shades shades = new AirShape.Shades();
        AirShape.Pose pose = new AirShape.Pose();
        AirShape.Pose part = new AirShape.Pose();
        int count = 48;
        // Moves on in slow breaths instead of evenly.
        double run = t * 0.075 + 0.012 * Math.sin(t * 1.15);
        for (int i = 0; i < count; i++) {
            int arm = i % 2;
            double life = part(run + (i - arm) / (double) count + 0.012 * Noise.at(i, 11));
            double climb = Math.min(1, life / 0.72);
            double loose = Math.max(0, (life - 0.72) / 0.28);
            double angle = arm * Math.PI + climb * 8.2 + 0.9 * loose + t * 0.25;
            double r = 0.62 + 0.36 * Math.pow(1 - climb, 1.5) + 0.12 * Math.sin(climb * Math.PI) + 0.55 * Math.sqrt(loose)
                    + 0.05 * Math.sin(i * 1.9);
            double x = Math.cos(angle) * r;
            double z = Math.sin(angle) * r;
            double y = 0.08 + 1.95 * climb + 0.22 * Math.sin(Math.PI * Math.min(1, loose * 1.6)) - 1.0 * loose * loose
                    + 0.04 * Math.sin(t * 1.4 + i);
            double size = smooth(0, 0.05, life) * (1 - smooth(0.9, 1, life));
            if (size < 0.03) {
                continue;
            }
            if (i % 12 < 2) {
                pose.turn(angle, -1.05 + 0.25 * Math.sin(t * 1.3 + i), 0.3 * Math.sin(t + i));
                AirMotes.blossom(brush, x, y, z, 0.1 * size, pose, part, i % 24 < 2 ? ramp : pale, shades, view);
                continue;
            }
            double fold = 0.4;
            pose.turn(angle + Math.PI / 2 + 0.5 * Math.sin(t * 1.2 + i), 0.45 + 0.35 * Math.sin(t * 1.7 + i * 2) + loose * 7,
                    0.6 * Math.sin(t * 1.1 + i * 3) - 0.4);
            shades.light(i % 3 == 0 ? ramp : pale, pose, fold, view);
            double big = (0.066 + 0.03 * Noise.at(i, 13)) * size;
            AirShape.sheet(brush, Sprite.PETAL, x, y, z, big, 1, 2, pose, fold, 0.45, 5, 3, shades);
        }
    }

    // ---- flames

    /** A ring of pixel fire. A swell runs around it slowly, and the tongues lean the way it goes. */
    private void flames() {
        brush.ground(Sprite.GLOW, 0, 0.03, 0, 1.5, 0, Colors.fade(ramp[2], 0.6));
        brush.ground(Sprite.RING, 0, 0.035, 0, 1.08 + 0.02 * Math.sin(t * 1.4), 0, Colors.fade(ramp[3], 0.55));
        int tongues = 8;
        int wide = 10;
        double r = 0.86;
        double cell = Math.TAU / (tongues * wide);
        double pixel = cell * r;
        for (int i = 0; i < tongues; i++) {
            double middle = (i + 0.5) * Math.TAU / tongues;
            double swell = 0.5 + 0.5 * Math.sin(middle * 2 - t * 1.1);
            double flicker = Noise.smooth(t * 2.3 + i * 5.3, 1024, 21);
            double high = (0.36 + 0.42 * swell + 0.28 * flicker) * (i % 2 == 0 ? 1 : 0.7);
            double tip = 5.6 + 1.5 * Math.sin(t * 1.9 + i * 1.7);
            for (int k = 0; k < wide; k++) {
                double off = k + 0.5 < tip ? (tip - k - 0.5) / (tip + 0.4) : (k + 0.5 - tip) / (wide - tip + 0.4);
                double tall = high * (1 - Math.pow(off, 0.8))
                        * (0.84 + 0.32 * Noise.smooth(t * 5 + k * 9.1 + i * 17, 4096, 23));
                double a = (i * wide + k) * cell;
                double see = 0.35 + 0.65 * sheer(a + cell / 2);
                // Whole pixels in three flat tones, so the fire steps like a painted one.
                int rows = Math.max(1, (int) Math.round(tall / pixel));
                int hot = (rows + 1) / 3;
                int warm = Math.max(1, (int) Math.round(rows * 0.7));
                column(a, cell, r, 0, hot, pixel, Colors.fade(ramp[5], 0.9 * see));
                column(a, cell, r, hot, warm, pixel, Colors.fade(ramp[4], 0.6 * see));
                column(a, cell, r, warm, rows, pixel, Colors.fade(ramp[2], 0.7 * see));
            }
            // Now and then the tip tears off and rises alone.
            double life = part(t * (0.5 + 0.2 * Noise.at(i, 24)) + Noise.at(i, 25));
            double y = high + 0.1 + life * 0.75;
            double a = middle + 0.12 * Math.sin(life * 6 + i) + 0.3 * life;
            brush.billboard(Sprite.SOLID, Math.cos(a) * (r + 0.05 * life), y, Math.sin(a) * (r + 0.05 * life),
                    0.028 * (1 - life), 0, Colors.fade(ramp[4], Math.min(1, life * 8) * (1 - life)));
        }
        for (int i = 0; i < 22; i++) {
            double life = part(t * (0.26 + 0.12 * Noise.at(i, 18)) + Noise.at(i, 19));
            double a = Noise.at(i, 20) * Math.TAU + life * 1.4;
            double far = 0.84 - 0.1 * life + 0.05 * Math.sin(life * 7 + i);
            brush.billboard(Sprite.SOLID, Math.cos(a) * far, 0.25 + life * 1.6, Math.sin(a) * far,
                    0.014 * (1 - 0.7 * life), life * 5 + i, Colors.fade(ramp[5], Math.min(1, life * 6) * (1 - life)));
        }
    }

    /** Pixels on top of each other on the circle, from one row up to another. */
    private void column(double angle, double wide, double r, int from, int to, double pixel, int argb) {
        if (to <= from) {
            return;
        }
        double ax = Math.cos(angle) * r;
        double az = Math.sin(angle) * r;
        double bx = Math.cos(angle + wide) * r;
        double bz = Math.sin(angle + wide) * r;
        double low = 0.03 + from * pixel;
        double top = 0.03 + to * pixel;
        brush.point(Sprite.SOLID, ax, low, az, 0.5, 0.5, argb);
        brush.point(Sprite.SOLID, bx, low, bz, 0.5, 0.5, argb);
        brush.point(Sprite.SOLID, bx, top, bz, 0.5, 0.5, argb);
        brush.point(Sprite.SOLID, ax, top, az, 0.5, 0.5, argb);
    }
}
