package com.vinixy.vista.core;

import static com.vinixy.vista.core.NewKills.GOLDEN;
import static com.vinixy.vista.core.NewKills.front;
import static com.vinixy.vista.core.RenewedModels.PAPER;
import static com.vinixy.vista.core.Scene.ease;
import static com.vinixy.vista.core.Scene.out;
import static com.vinixy.vista.core.Scene.pop;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.PixelModel.Place;
import java.util.List;

/** Kill effects for a feast: the paper star that is beaten open and the great firework. */
final class RenewedParty {
    private RenewedParty() {
    }

    // ---- confetti

    /** When the star is struck. The last blow opens it. */
    private static final double[] BLOWS = {0.36, 0.7, 1.04};
    private static final double OPEN = BLOWS[2];
    private static final double HANGS = 1.95;
    private static final double CELL = 0.066;
    private static final int FLAKES = 380;
    private static final int LINKS = 15;

    static void confettiCues(List<Cue> c) {
        c.add(new Cue(0, "block.wool.place", 0.7, 1.2));
        for (int i = 0; i < BLOWS.length; i++) {
            c.add(new Cue(BLOWS[i], "block.wood.hit", 0.8, 0.8 + 0.15 * i));
            c.add(new Cue(BLOWS[i], "block.note_block.bell", 0.5, 1 + 0.26 * i));
        }
        c.add(new Cue(OPEN, "entity.firework_rocket.blast", 0.8, 1));
        c.add(new Cue(OPEN + 0.05, "entity.firework_rocket.twinkle", 0.7, 1.1));
        double[] pitches = {1.26, 1.5, 2};
        for (int i = 0; i < pitches.length; i++) {
            c.add(new Cue(OPEN + 0.12 + 0.12 * i, "block.note_block.bell", 0.7, pitches[i]));
        }
    }

    /** A star of paper drops in on a rope, is struck three times and bursts over the floor. */
    static void confetti(Scene s, double t) {
        double swing = 0;
        double nod = 0;
        double dent = 0;
        for (int i = 0; i < BLOWS.length; i++) {
            double own = t - BLOWS[i];
            if (own > 0) {
                double side = i % 2 == 0 ? 1 : -1;
                swing += side * (0.42 + 0.1 * i) * Math.exp(-3.4 * own) * Math.sin(own * 11);
                nod += side * 0.7 * Math.exp(-3 * own) * Math.sin(own * 9);
                dent += 0.24 * Math.exp(-9 * own) * Math.cos(own * 26);
            }
        }
        double drop = 1 - pop(t, 0, 0.32);
        double y = HANGS + 2.6 * drop;
        double facing = front(s);
        Place rope = Place.at(0, y + 2.6, 0, facing, 0, swing, 1);
        if (t < OPEN) {
            star(s, t, rope.with(Place.at(0, -2.6, 0, nod, 0, 0, CELL * Math.min(1, 0.4 + t * 5)))
                    .stretched(1 + dent * 0.6, 1 - dent, 1 + dent * 0.6));
        }
        // The rope runs up into nothing, and jumps back up when the star is gone.
        double up = 2.4 * ease(t, OPEN, 0.24);
        for (int k = 0; k < 9 && up < 2.3; k++) {
            double h = -2.6 + 1.02 + k * 0.18 + up;
            double w = 0.055 * (1 - k / 9.0) * (1 - up / 2.4);
            s.box(rope.x(0, h, 0), rope.y(0, h, 0), rope.z(0, h, 0), w, 0.18, w, facing + k * 0.8, 0, swing,
                    k % 2 == 0 ? 0xFFE8D3A0 : 0xFFB58E54, s.solid);
        }
        for (int i = 0; i < BLOWS.length; i++) {
            blow(s, t - BLOWS[i], i, facing);
        }
        burst(s, t - OPEN, facing);
    }

    private static void star(Scene s, double t, Place at) {
        RenewedModels.BALL.draw(s.solid, at);
        for (int i = 0; i < 5; i++) {
            Place arm = arm(at, i);
            RenewedModels.ARMS[i].draw(s.solid, arm);
            tassel(s, t, arm, i);
        }
    }

    private static Place arm(Place at, int i) {
        return at.with(Place.at(0, 0, 0, 0, 0, -Math.TAU * i / 5, 1)).with(Place.at(0, 3.4, 0, 0.4 * i, 0, 0, 1));
    }

    /** Three strips of paper that hang from a tip and trail behind its movement. */
    private static void tassel(Scene s, double t, Place arm, int i) {
        if (i == 0) {
            return;
        }
        double x = arm.x(0, 15, 0);
        double y = arm.y(0, 15, 0);
        double z = arm.z(0, 15, 0);
        for (int k = 0; k < 3; k++) {
            double a = k * 2.1 + i;
            double wave = 0.05 * Math.sin(t * 9 + i * 2 + k);
            for (int part = 0; part < 3; part++) {
                double low = 0.06 + part * 0.1;
                s.box(x + Math.cos(a) * 0.04 * part + wave * part, y - low, z + Math.sin(a) * 0.04 * part, 0.05, 0.1, 0.02, a, 0,
                        0, PAPER[(i + k * 2) % PAPER.length], s.solid);
            }
        }
    }

    /** Where a blow lands a jagged flash stands for a moment and the first bits of paper fall. */
    private static void blow(Scene s, double t, int i, double facing) {
        if (t < 0 || t > 1.1) {
            return;
        }
        double side = i % 2 == 0 ? -1 : 1;
        Place at = Place.at(0, HANGS, 0, facing, 0, 0, 1);
        double x = side * 0.62;
        double size = 0.03 * pop(t, -0.02, 0.09) * (1 - ease(t, 0.09, 0.09));
        if (size > 0.001) {
            RenewedModels.SMACK.draw(s.solid, at.with(Place.at(x, 0.05, 0.72, 0, 0, 0.3 * side + i, size)));
        }
        for (int k = 0; k < 14 + 8 * i; k++) {
            double a = k * GOLDEN + i;
            double fast = 0.5 + 1.3 * s.rnd(k + i * 40, 900);
            double px = at.x(x, 0, 0.4) + Math.cos(a) * fast * out(t, 0, 0.6) * 0.7;
            double pz = at.z(x, 0, 0.4) + Math.sin(a) * fast * out(t, 0, 0.6) * 0.7;
            double py = HANGS - 0.2 + 0.5 * out(t, 0, 0.3) * s.rnd(k, 901) - 1.8 * t * t - 0.4 * t;
            paper(s, px, Math.max(0.02 + 0.001 * k, py), pz, 0.05 * (1 - ease(t, 0.8, 0.3)), t * 9 + k, k, PAPER[k % PAPER.length]);
        }
    }

    /** One bit of paper that turns over and over. */
    private static void paper(Scene s, double x, double y, double z, double half, double turn, int i, int argb) {
        if (half < 0.003) {
            return;
        }
        double c = Math.cos(turn) * half * 1.5;
        double n = Math.sin(turn) * half * 1.5;
        double ax = Math.cos(i * 1.7) * half;
        double az = Math.sin(i * 1.7) * half;
        double bx = -Math.sin(i * 1.7) * c;
        double bz = Math.cos(i * 1.7) * c;
        s.solid.point(s.solid.plain, x - ax - bx, y - n, z - az - bz, 0.5, 0.5, argb);
        s.solid.point(s.solid.plain, x + ax - bx, y - n, z + az - bz, 0.5, 0.5, argb);
        s.solid.point(s.solid.plain, x + ax + bx, y + n, z + az + bz, 0.5, 0.5, argb);
        s.solid.point(s.solid.plain, x - ax + bx, y + n, z - az + bz, 0.5, 0.5, argb);
    }

    private static void burst(Scene s, double t, double facing) {
        if (t < 0) {
            return;
        }
        ClassicKit.flash(s, t, 0, HANGS, 0, 1.7, 0.22, 0xFFFFF0C0);
        // The arms fly off the way they pointed.
        Place whole = Place.at(0, HANGS, 0, facing, 0, 0, CELL);
        double left = 1 - ease(t, 0.62, 0.4);
        for (int i = 0; i < 5 && left > 0.01; i++) {
            Place arm = arm(whole, i);
            double x = arm.x(0, 6, 0);
            double y = arm.y(0, 6, 0);
            double z = arm.z(0, 6, 0);
            double go = 2.6 * out(t, 0, 0.9);
            double floor = Math.max(0.12, y + (y - HANGS) * go + 1.9 * t - 5.4 * t * t);
            RenewedModels.ARMS[i].draw(s.solid, Place.at(x + x * go + 0.5 * Math.sin(facing) * go * 0.5, floor,
                    z + z * go + 0.5 * Math.cos(facing) * go * 0.5, facing + t * 3 * (i % 2 == 0 ? 1 : -1), t * 7,
                    -Math.TAU * i / 5 + t * 4, CELL * left).with(Place.at(0, -6, 0, 0, 0, 0, 1)));
        }
        for (int i = 0; i < 12; i++) {
            streamer(s, t, i);
        }
        double go = 1 - Math.exp(-t * 7.5);
        for (int i = 0; i < FLAKES; i++) {
            flake(s, t, i, go);
        }
    }

    /** One of the many: shot out to a ball of paper, held up by the air, swaying down, lying on the floor. */
    private static void flake(Scene s, double t, int i, double go) {
        double h = 1 - 2 * (i + 0.5) / FLAKES;
        double flat = Math.sqrt(1 - h * h);
        double a = i * GOLDEN;
        double far = (i % 3 == 0 ? 1.15 : 1.9) * (0.86 + 0.24 * s.rnd(i, 902));
        double sink = Math.max(0, t - 0.22);
        double slow = 1.15 + 0.7 * s.rnd(i, 903);
        double y = HANGS + h * far * go * 0.85 + 0.25 * go - slow * sink * (0.35 + 0.65 * Math.min(1, sink * 1.6));
        double air = Math.clamp((y - 0.02) * 4, 0, 1);
        double sway = 0.14 * Math.sin(t * (4 + 2 * s.rnd(i, 904)) + i) * Math.min(1, sink * 2) * air;
        double r = flat * far * go * (1 + 0.12 * Math.min(1, sink));
        double x = Math.cos(a) * r + sway;
        double z = Math.sin(a) * r - sway;
        // The feast is swept away from the middle outwards.
        double gone = ease(t, 1.5 + 0.2 * Math.hypot(x, z) + 0.1 * s.rnd(i, 905), 0.2);
        double half = (0.036 + 0.028 * s.rnd(i, 906)) * (1 - gone);
        double turn = (t * (7 + 6 * s.rnd(i, 907)) + i) * air;
        int argb = PAPER[(i % 3 == 0 ? 1 : 0) + (int) (s.rnd(i, 908) * (PAPER.length - 1))];
        paper(s, x, Math.max(0.018 + 0.00004 * i, y), z, half, turn, i, Math.cos(turn) < -0.2
                ? Colors.mix(argb, 0xFF3A1450, 0.25) : argb);
    }

    /** A ribbon that shoots out, uncoils and comes down in loops. */
    private static void streamer(Scene s, double t, int i) {
        double gone = 1 - ease(t, 1.7 + 0.03 * i, 0.3);
        if (gone < 0.02) {
            return;
        }
        double a = Math.TAU * i / 12 + 0.4 * s.rnd(i, 909);
        double ca = Math.cos(a);
        double sa = Math.sin(a);
        double far = 1.3 + 0.9 * s.rnd(i, 910);
        double top = i % 2 == 0 ? 1.75 : 1.05;
        int argb = PAPER[i % PAPER.length];
        int dark = Colors.mix(argb, 0xFF3A1450, 0.32);
        double half = 0.065 * gone;
        double px = 0;
        double py = 0;
        double pz = 0;
        double pw = 0;
        for (int k = 0; k <= LINKS; k++) {
            double own = Math.max(0, t - k * 0.028);
            double go = 1 - Math.exp(-4.6 * own);
            double sink = Math.max(0, own - 0.3);
            double curl = 0.15 * Math.min(1, own * 2.2);
            double w = k * 0.85 - t * 4 + i;
            double r = far * go;
            double x = ca * r - sa * Math.cos(w) * curl;
            double z = sa * r + ca * Math.cos(w) * curl;
            double y = HANGS + top * go - 1.45 * sink - 0.8 * sink * sink + Math.sin(w) * curl;
            y = Math.max(0.03 + 0.004 * (i + k % 2), y);
            double wide = k == LINKS ? half * 0.4 : half;
            if (k > 0) {
                // The loops lie across the way it flew, so its width runs along that way.
                int tone = Math.sin(w) > 0.2 ? dark : argb;
                Brush b = s.solid;
                b.point(b.plain, px - ca * pw, py, pz - sa * pw, 0.5, 0.5, tone);
                b.point(b.plain, px + ca * pw, py, pz + sa * pw, 0.5, 0.5, tone);
                b.point(b.plain, x + ca * wide, y, z + sa * wide, 0.5, 0.5, tone);
                b.point(b.plain, x - ca * wide, y, z - sa * wide, 0.5, 0.5, tone);
            }
            px = x;
            py = y;
            pz = z;
            pw = wide;
        }
    }

    // ---- firework

    private static final double BANG = 0.66;
    private static final double SKY = 2.95;
    private static final int RAYS = 98;
    /** How a trail cools from its head to its end. */
    private static final int[] GLEAM = {0xFFFFF6CE, 0xFFFFDC6E, 0xFFFFB42E, 0xFFF9801E, 0xFFD24A1C, 0xFF8A2430};
    private static final int[] CORE = {0xFFE8FDFF, 0xFFA8F2FF, 0xFF62D8FF, 0xFF3A8CF5, 0xFF2A4CC0, 0xFF1C2A78};

    static void fireworkCues(List<Cue> c) {
        c.add(new Cue(0, "entity.firework_rocket.launch", 0.8, 1));
        c.add(new Cue(BANG, "entity.firework_rocket.large_blast", 0.8, 0.9));
        c.add(new Cue(BANG + 0.04, "entity.generic.explode", 0.3, 1.6));
        c.add(new Cue(1.3, "entity.firework_rocket.twinkle", 0.8, 1));
        c.add(new Cue(1.75, "entity.firework_rocket.twinkle", 0.5, 1.3));
    }

    /** One rocket and one shell that fills the sky: a golden flower with a blue heart, whose petals crackle and droop. */
    static void firework(Scene s, double t) {
        rocket(s, t);
        double own = t - BANG;
        if (own < 0) {
            return;
        }
        ClassicKit.flash(s, own, 0, SKY, 0, 2.2, 0.2, 0xFFFFF0C8);
        flower(s, own, RAYS, 1.95, 0.05, 2.25, GLEAM);
        flower(s, own - 0.05, 34, 0.9, 0.05, 1.1, CORE);
        ring(s, own - 0.03);
        for (int i = 0; i < RAYS; i++) {
            crackle(s, own, i);
        }
        s.glow.ground(Sprite.GLOW, 0, 0.03, 0, 3, 0, Colors.fade(0xFFFFB04A, 0.55 * (1 - ease(own, 0.05, 1.1))));
    }

    private static double climb(double t) {
        double p = Math.clamp(t / BANG, 0, 1);
        return 0.5 + (SKY - 0.5) * (1 - Math.pow(1 - p, 1.8)) * (0.35 + 0.65 * p);
    }

    private static void rocket(Scene s, double t) {
        ClassicKit.dust(s, t, 16, 0.25, 1.7, 0.34, 0.7, ClassicKit.CLOUD);
        if (t < BANG) {
            double y = climb(t);
            double sway = 0.06 * Math.sin(t * 22);
            double size = 1.5 * pop(t, 0, 0.12);
            ClassicKit.model(s, ClassicModels.ROCKET, new ClassicKit.Spot(sway, y, 0, t * 8, 0, sway, size));
            // The flame points down and is never longer than the way to the floor.
            double tail = y - 0.2 * size;
            Scene down = ClassicKit.in(s, new ClassicKit.Spot(sway, tail, 0, 0, Math.PI, 0, 1));
            ClassicKit.flame(down, 0, 0, 0, Math.min(tail * 0.6, 0.62 * size * (0.8 + 0.5 * t)), t, 3, ClassicKit.FIRE);
            s.light(Sprite.GLOW, sway, y - 0.6, 0, 0.9, 0, 0xB0FFA030);
        }
        // Smoke marks the way up and drifts off.
        for (int i = 0; i < 15; i++) {
            double born = 0.04 + 0.58 * i / 15;
            double age = (t - born) / 0.8;
            if (age > 0 && age < 1) {
                double a = i * GOLDEN;
                double r = 0.05 + 0.22 * age;
                ClassicKit.puff(s, Math.cos(a) * r, climb(born) - 0.7 + 0.1 * age, Math.sin(a) * r,
                        0.3 * Math.sin(Math.PI * Math.pow(age, 0.5)), a + age, ClassicKit.CLOUD);
            }
        }
    }

    /** Where one of count sparks is that flew r far and has been falling for t seconds. */
    private static void ray(int i, int count, double r, double t, double[] at) {
        double h = 1 - 2 * (i + 0.5) / count;
        double flat = Math.sqrt(1 - h * h) * r;
        double a = i * GOLDEN;
        at[0] = Math.cos(a) * flat;
        at[1] = SKY + h * r - 0.62 * t * t;
        at[2] = Math.sin(a) * flat;
    }

    /** The same for a spark whose place one block out is known, as all points of a trail share the way they flew. */
    private static void along(double[] way, double r, double t, double[] at) {
        at[0] = way[0] * r;
        at[1] = SKY + (way[1] - SKY) * r - 0.62 * t * t;
        at[2] = way[2] * r;
    }

    /** Trails that reach back to the middle at first, then come loose from it and hang down like a willow. */
    private static void flower(Scene s, double t, int count, double radius, double thick, double life, int[] heat) {
        if (t <= 0 || t >= life) {
            return;
        }
        double[] a = new double[3];
        double[] b = new double[3];
        double[] way = new double[3];
        int parts = 5;
        double left = 1 - Math.pow(t / life, 2.2);
        // A trail lasts longer the older it gets, so the whole flower stays connected for a while.
        double length = Math.min(t, 0.15 + 0.32 * Math.min(1, t * 1.5));
        double[] grown = new double[parts + 1];
        for (int k = 0; k <= parts; k++) {
            grown[k] = 1 - Math.exp(-4.4 * (t - length * k / parts));
        }
        int glow = Colors.fade(heat[2], 0.55);
        for (int i = 0; i < count; i++) {
            double far = radius * (0.9 + 0.16 * s.rnd(i, 920));
            double own = Math.min(1, left * (0.8 + 0.5 * s.rnd(i, 921)));
            double w = thick * 1.4 * Math.sqrt(own);
            ray(i, count, 1, 0, way);
            along(way, far * grown[0], t, a);
            if (a[1] < 0.04) {
                continue;
            }
            RenewedModels.box(s, Place.at(a[0], a[1], a[2], i, i * 0.7, 0, 1), w * 1.3, w * 1.3, w * 1.3, 63,
                    heat[Math.min(5, (int) (t / life * 2.4))]);
            if (i % 2 == 0) {
                s.light(Sprite.GLOW, a[0], a[1], a[2], thick * 4.4 * own, 0, glow);
            }
            for (int k = 0; k < parts; k++) {
                along(way, far * grown[k + 1], t - length * (k + 1) / parts, b);
                // Where all trails meet they would only make a lump, and nothing hangs into the floor.
                if (far * grown[k + 1] < radius * 0.2 && t > 0.08 || b[1] < 0.04) {
                    break;
                }
                double next = w * (k == parts - 1 ? 0.25 : 0.86);
                // Old trails sparkle: parts of them go out for a moment.
                if (t < 0.55 || k < 2 || Noise.at(i * 31 + k * 7 + (int) (t * 20), 922) > 0.3) {
                    RenewedModels.strip(s, a, b, w, next, heat[Math.min(5, k + (int) (t / life * 3.2))]);
                }
                w = next;
                System.arraycopy(b, 0, a, 0, 3);
            }
        }
    }

    /** A belt around the flower that lies askew. */
    private static void ring(Scene s, double t) {
        double left = 1 - t / 0.85;
        if (t <= 0 || left <= 0) {
            return;
        }
        Place belt = Place.at(0, SKY - 0.3 * t * t, 0, front(s), 0.42, 0.35, 2.3 * (1 - Math.exp(-4.2 * t)));
        for (int i = 0; i < 36; i++) {
            double a = Math.TAU * i / 36;
            double x = Math.cos(a);
            double z = Math.sin(a);
            double w = 0.1 * Math.sqrt(left);
            s.box(belt.x(x, 0, z), belt.y(x, 0, z), belt.z(x, 0, z), w, w, w, a, t * 5, 0,
                    i % 2 == 0 ? 0xFFFF5A7A : 0xFFFFD6DE, s.solid);
            if (i % 2 == 0) {
                s.light(Sprite.GLOW, belt.x(x, 0, z), belt.y(x, 0, z), belt.z(x, 0, z), 0.28 * left, 0, 0x90FF4A6E);
            }
        }
    }

    /** Every tip bursts once more into a small cross of light, one after the other. */
    private static void crackle(Scene s, double t, int i) {
        double own = (t - 0.55 - 0.85 * s.rnd(i, 923)) / 0.24;
        if (own <= 0 || own >= 1) {
            return;
        }
        double[] at = new double[3];
        ray(i, RAYS, 1.95 * (0.9 + 0.16 * s.rnd(i, 920)) * (1 - Math.exp(-4.4 * t)), t, at);
        double size = 0.17 * Math.sin(Math.PI * Math.pow(own, 0.5));
        int argb = i % 3 == 0 ? 0xFFFF6A7E : 0xFFFFF6D0;
        s.light(Sprite.SPARK, at[0], at[1], at[2], size * 3, 0, argb);
    }
}
