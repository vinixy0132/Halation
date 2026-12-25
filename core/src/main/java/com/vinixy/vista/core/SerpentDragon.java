package com.vinixy.vista.core;

import static com.vinixy.vista.core.Scene.ease;
import static com.vinixy.vista.core.Scene.hold;
import static com.vinixy.vista.core.Scene.lerp;
import static com.vinixy.vista.core.Scene.out;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.PixelModel.Place;
import java.util.List;

/** The dragon kill effect: a serpent coils up out of the floor, roars fire and dives back down through its own coils. */
final class SerpentDragon {
    private static final int[] FIRE = {0xFFFFF3B0, 0xFFFFD04A, 0xFFFF9A2A, 0xFFF2601C, 0xFFB8321A};
    private static final int[] BURNT = {0xFF120C12, 0xFF1C1216, 0xFF2A181A, 0xFF3A1E1A, 0xFF5A2A1A, 0xFF8A3C18, 0xFFC8581C};
    private static final double STEP = 0.05;
    private static final int PARTS = 34;
    private static final double SPACING = 0.194;
    /** The way it takes: x, y and z for every STEP blocks. It starts under the floor and ends there. */
    private static final double[] WAY = way();

    private SerpentDragon() {
    }

    private static double[] way() {
        int n = 640;
        double[] out = new double[n * 3];
        double angle = 0;
        double y = -0.75;
        double before = radius(0);
        for (int i = 0; i < n; i++) {
            double u = i * STEP;
            double r = radius(u);
            double climb = lerp(lerp(0.25, 0.75, ease(u, 9.4, 1.4)), -0.9, ease(u, 11.4, 2));
            out[i * 3] = Math.cos(angle) * r;
            out[i * 3 + 1] = y;
            out[i * 3 + 2] = Math.sin(angle) * r;
            double inward = (r - before) / STEP;
            before = r;
            // What is left of each step after climbing goes around the circle, so every step is equally long.
            angle += Math.sqrt(Math.max(0.01, 1 - climb * climb - inward * inward)) * STEP / r;
            y += climb * STEP;
        }
        return out;
    }

    private static double radius(double u) {
        return lerp(lerp(0.95, 1.3, ease(u, 0, 8)), 0.4, ease(u, 10.2, 3.2));
    }

    private static void at(double u, double[] p) {
        double i = Math.clamp(u / STEP, 0, WAY.length / 3.0 - 2);
        int k = (int) i;
        for (int c = 0; c < 3; c++) {
            p[c] = lerp(WAY[k * 3 + c], WAY[k * 3 + 3 + c], i - k);
        }
    }

    /** How far the head has come: a fast climb, a slow moment at the top for the roar, then the dive. */
    private static double head(double t) {
        double climb = 9.3 * (1 - Math.pow(1 - Math.min(1, t / 1.6), 1.5));
        double dive = Math.max(0, t - 1.95);
        double fast = Math.min(0.6, dive);
        return 1.9 + climb + 0.9 * ease(t, 1.35, 0.75) + 8 * fast * fast + 9.6 * (dive - fast);
    }

    static void cues(List<Cue> c) {
        c.add(new Cue(0, "entity.dragon_fireball.explode", 0.5, 0.9));
        c.add(new Cue(0.1, "entity.ender_dragon.flap", 0.8, 0.7));
        c.add(new Cue(0.7, "entity.ender_dragon.flap", 0.7, 0.9));
        c.add(new Cue(1.32, "entity.ender_dragon.growl", 0.8, 1.2));
        c.add(new Cue(1.45, "entity.blaze.shoot", 0.6, 0.7));
        c.add(new Cue(2.2, "entity.phantom.swoop", 0.8, 0.6));
        c.add(new Cue(2.62, "item.firecharge.use", 0.7, 0.6));
    }

    static void draw(Scene s, double t) {
        double u = head(t);
        double[] p = new double[3];
        double[] q = new double[3];
        for (int i = PARTS; i > 0; i--) {
            segment(s, t, u - 0.1 - i * SPACING, i, p, q);
        }
        double roar = hold(t, 1.34, 0.16, 1.9, 0.18);
        headAt(s, t, u, roar, p, q);
        embers(s, t, u, p, q);
        portal(s, t);
    }

    private static void segment(Scene s, double t, double u, int i, double[] p, double[] q) {
        if (u < 0) {
            return;
        }
        at(u - 0.08, p);
        at(u + 0.08, q);
        if (p[1] < -0.55) {
            return;
        }
        double along = (double) i / PARTS;
        double thick = 0.052 * Math.min(1, 0.72 + along * 2) * Math.pow(1 - Math.pow(along, 2.4), 0.8) + 0.008;
        double dx = q[0] - p[0];
        double dy = q[1] - p[1];
        double dz = q[2] - p[2];
        double yaw = Math.atan2(dx, dz);
        double pitch = -Math.atan2(dy, Math.hypot(dx, dz));
        // Odd rows are a little smaller, so that no two surfaces share a plane where they overlap.
        double size = thick * (i % 2 == 0 ? 1 : 0.965);
        Place at = Place.at((p[0] + q[0]) / 2, (p[1] + q[1]) / 2, (p[2] + q[2]) / 2, yaw, pitch,
                0.12 * Math.sin(t * 6 - i * 0.5), size)
                .stretched(1, 1, 0.0494 / size);
        KillModels.SCALES[i % 2].draw(s.solid, at);
        if (i == 5 || i == 20) {
            for (int side = -1; side <= 1; side += 2) {
                double swing = 0.5 + 0.45 * Math.sin(t * 9 + i + side);
                KillModels.CLAW.draw(s.solid, at.with(Place.at(side * 4.6, -1, 0, 0, swing, side * 0.45, 1.15)));
            }
        }
        if (i == PARTS) {
            for (int k = 0; k < 7; k++) {
                double flick = Math.sin(t * 14 + k * 2) * 0.05;
                double cube = 0.17 * (1 - k / 8.0);
                s.box(p[0] - dx * k * 0.55 + flick, p[1] - dy * k * 0.55 + k * 0.03, p[2] - dz * k * 0.55 - flick, cube,
                        cube * 1.3, cube, yaw, k * 0.4, 0,
                        FIRE[Math.min(4, k / 2 + 1)], s.solid);
            }
        }
    }

    private static void headAt(Scene s, double t, double u, double roar, double[] p, double[] q) {
        at(u - 0.2, p);
        at(u + 0.12, q);
        if (q[1] < -0.7) {
            return;
        }
        double dx = q[0] - p[0];
        double dz = q[2] - p[2];
        double yaw = Math.atan2(dx, dz);
        double pitch = -Math.atan2(q[1] - p[1], Math.hypot(dx, dz));
        // It turns towards whoever watches, as far as its neck allows.
        double to = Math.IEEEremainder(Math.atan2(s.viewer[0] - q[0], s.viewer[2] - q[2]) - yaw, Math.TAU);
        yaw += Math.clamp(to, -1.4, 1.4) * roar;
        pitch = lerp(pitch, -0.1 + 0.12 * Math.sin(t * 26) * roar, roar);
        double size = 0.056;
        Place at = Place.at(q[0], q[1] + roar * 0.08, q[2], yaw, pitch, 0.1 * Math.sin(t * 5), size);
        KillModels.DRAGON_HEAD.draw(s.solid, at);
        double gape = 0.12 + 0.62 * roar + 0.12 * ease(t, 2.1, 0.2);
        KillModels.DRAGON_JAW.draw(s.solid, at.with(Place.at(0, -1.6, 5.5, 0, gape, 0, 1)));
        for (int side = -1; side <= 1; side += 2) {
            s.light(Sprite.GLOW, at.x(side * 5.2, 2, 4.5), at.y(side * 5.2, 2, 4.5), at.z(side * 5.2, 2, 4.5),
                    0.2 + 0.12 * roar, 0, 0xB0FFC830);
            // Long whiskers that trail behind the snout.
            double x = side * 2.5;
            double y = 0;
            double z = 14;
            for (int k = 0; k < 6; k++) {
                double nx = x + side * (1.5 - k * 0.12);
                double ny = y + 0.9 * Math.sin(t * 8 - k * 0.9 + side) - 0.15;
                double nz = z - 1.6 - k * 0.2;
                s.bar(at.x(x, y, z), at.y(x, y, z), at.z(x, y, z), at.x(nx, ny, nz), at.y(nx, ny, nz), at.z(nx, ny, nz),
                        size * (0.8 - k * 0.09),
                        KillModels.GOLD[5 - k / 2], s.solid);
                x = nx;
                y = ny;
                z = nz;
            }
        }
        if (roar > 0.05) {
            breath(s, t, at);
        }
    }

    /** A widening jet of fire from the mouth. */
    private static void breath(Scene s, double t, Place at) {
        for (int i = 0; i < 46; i++) {
            double p = (i / 46.0 + t * 1.7) % 1;
            // Only what left the mouth while it was open exists.
            double left = t - p * 0.55;
            if (left < 1.42 || left > 1.98) {
                continue;
            }
            double a = i * 2.399963;
            double wide = (0.6 + 5.5 * p) * Math.sqrt(s.rnd(i, 300));
            double far = 15 + 21 * p;
            double x = Math.cos(a) * wide;
            double y = -2.5 + Math.sin(a) * wide + 3 * p * p;
            double size = (0.07 + 0.2 * p) * (1 - p * p * 0.75) * (0.7 + 0.6 * s.rnd(i, 301));
            s.box(at.x(x, y, far), at.y(x, y, far), at.z(x, y, far), size, size, size, a + t * 5, a, 0,
                    FIRE[Math.min(4, (int) (p * 4.2 + s.rnd(i, 302)))],
                    i % 3 == 0 ? s.glow : s.solid);
        }
        s.light(Sprite.GLOW, at.x(0, -2, 17), at.y(0, -2, 17), at.z(0, -2, 17), 0.75, 0, 0xB0FF9A30);
    }

    /** Sparks that peel off the body and hang in the air for a moment. */
    private static void embers(Scene s, double t, double u, double[] p, double[] q) {
        for (int i = 0; i < 90; i++) {
            double life = 0.55 + 0.35 * s.rnd(i, 310);
            double own = (t / life + s.rnd(i, 311)) % 1;
            double born = t - own * life;
            if (born < 0 || born > 3) {
                continue;
            }
            double where = head(born) - 0.3 - 7.2 * s.rnd(i, 312);
            if (where < 0) {
                continue;
            }
            at(where, p);
            if (p[1] < 0) {
                continue;
            }
            double a = i * 2.399963;
            double r = 0.22 + 0.25 * own;
            double size = (0.05 + 0.08 * s.rnd(i, 313)) * (1 - own * 0.6)
                    * Math.sin(Math.PI * Math.min(1, own * 1.6 + 0.2) * 0.98);
            s.box(p[0] + Math.cos(a) * r, p[1] + 0.1 + own * (0.3 + 0.6 * s.rnd(i, 314)), p[2] + Math.sin(a) * r, size,
                    size, size, a + own * 4, own * 3, 0,
                    FIRE[Math.min(4, (int) (own * 3 + 2 * s.rnd(i, 315)))], i % 3 == 0 ? s.glow : s.solid);
        }
    }

    /** Fire bursts from the floor where the dragon comes out and where it goes back in. */
    private static void portal(Scene s, double t) {
        NewKills.blot(s, 0.7, 0.115 * out(t, 0, 0.3) * (1 - ease(t, 3.4, 0.36)), BURNT);
        s.cracks(t, 7, 1.9, 0.07, 3.7, 0xFFF2701C, s.glow);
        s.glow.ground(Sprite.GLOW, 0, 0.05, 0, 2.3, 0, Colors.fade(0xFFFF7A22, 0.5 * hold(t, 0, 0.2, 3.2, 0.5)));
        double[] p = new double[3];
        at(2.8, p);
        for (int i = 0; i < 24; i++) {
            double own = t - 0.05 * s.rnd(i, 320);
            double q = own / 0.7;
            if (q > 0 && q < 1) {
                double a = i * 2.399963;
                double r = 0.2 + 0.7 * out(q, 0, 1) * s.rnd(i, 321);
                double size = 0.2 * (1 - q) * (0.6 + 0.7 * s.rnd(i, 322));
                s.box(p[0] + Math.cos(a) * r, 0.1 + 1.6 * out(q, 0, 1) * s.rnd(i, 323), p[2] + Math.sin(a) * r, size,
                        size, size, a, q * 4, 0,
                        FIRE[Math.min(4, (int) (q * 3 + s.rnd(i, 324) * 2))], i % 3 == 0 ? s.glow : s.solid);
            }
        }
        double dive = t - 2.62;
        s.flash(dive, 0, 0.5, 0, 2.6, 0.5, 0xFFFF9A3C);
        s.ring(dive, 0.04, 0.3, 2.7, 0.6, 0xFFFFA040);
        s.wave(dive, 26, 0.4, 2.3, 0.2, 0.75, s.solid, FIRE[1], FIRE[2], FIRE[3], FIRE[4]);
        // A crown of flames around the hole while the tail follows.
        for (int i = 0; i < 40; i++) {
            double a = Math.TAU * i / 40 + s.rnd(i, 325) * 0.3;
            double beat = (t * 2.4 + s.rnd(i, 326)) % 1;
            double strength = hold(dive, 0.02 * s.rnd(i, 327), 0.15, 0.62, 0.36);
            double r = 0.55 + 0.35 * s.rnd(i, 328);
            double size = 0.2 * (1 - beat) * strength;
            s.box(Math.cos(a) * r * (1 - beat * 0.3), size / 2 + beat * (0.5 + 0.9 * s.rnd(i, 329)) * strength,
                    Math.sin(a) * r * (1 - beat * 0.3), size, size * 1.3,
                    size, a, 0, 0, FIRE[Math.min(4, (int) (beat * 3.4 + s.rnd(i, 330)))], i % 4 == 0 ? s.glow : s.solid);
        }
    }
}
