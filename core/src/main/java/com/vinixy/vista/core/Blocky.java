package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Headgear.Place;

/** Pieces made of small cubes with painted pixels, like the game itself. */
final class Blocky {
    private static final double U = Voxels.UNIT;
    /** Small fires have this many pictures and show so many a second. */
    private static final int FRAMES = 6;
    private static final double SPEED = 9;

    private Blocky() {
    }

    private static Sculpt[] film(String name, Dye dye, Paper paper) {
        Sculpt[] all = new Sculpt[FRAMES];
        for (int i = 0; i < FRAMES; i++) {
            all[i] = Sculpt.of("px-" + name + "-" + i, dye, paper);
        }
        return all;
    }

    private static Sculpt now(Sculpt[] film, double time, int late) {
        return film[(int) (time * SPEED + late) % FRAMES];
    }

    // ---- back ----

    /** Large wings that bend while they beat: the tips come after the shoulders. sparks is how many float off each wing. */
    static Piece wings(String name, int spark, int sparks, Dye dye, Paper paper) {
        Sculpt wing = Sculpt.of("px-" + name, dye, paper);
        int light = dye.light(spark);
        double size = 0.62;
        return (pose, on) -> {
            double t = pose.time;
            double open = Math.clamp(pose.open[1], 0, 1.1);
            double tip = Math.clamp(pose.open[3], 0, 1.1);
            double strokes = pose.air * (1 - 0.85 * pose.fall);
            for (int s = -1; s <= 1; s += 2) {
                int side = s;
                double calm = Math.sin(t * 1.25);
                double rest = 34 + 24 * pose.speed + 8 * pose.crouch + 2.5 * calm;
                double sweep = Math.toRadians(Math.clamp(rest + (17 - rest) * Math.min(1, open) + 24 * strokes * Math.sin(pose.beat)
                        - 28 * side * pose.swayX, 6, 74));
                // How much further each block of the wing turns. The air holds the outer half back.
                double bend = Math.toRadians(16 - 26 * tip + 3 * Math.sin(t * 1.25 - 0.9) + 34 * strokes * Math.sin(pose.beat - 1.1)
                        + 16 * pose.speed - 26 * pose.fall);
                double lift = Math.toRadians(1.5 * Math.sin(t * 1.25 + 0.8) - 9 * pose.speed - 12 * pose.crouch + 6 * open
                        + 13 * strokes * Math.cos(pose.beat) + 10 * pose.fall - 22 * pose.swayY);
                double k = Math.abs(bend) < 1e-3 ? 1e-3 : bend;
                double cl = Math.cos(lift);
                double sl = Math.sin(lift);
                Voxels.Bend shape = p -> {
                    double out = (p[0] * cl + p[1] * sl) * size;
                    double down = (p[1] * cl - p[0] * sl) * size;
                    double back = p[2] * size;
                    double turn = sweep + k * out;
                    p[0] = side * (0.05 + (Math.sin(turn) - Math.sin(sweep)) / k - back * Math.sin(turn));
                    p[1] = 0.21 + down;
                    p[2] = 0.2 + (Math.cos(sweep) - Math.cos(turn)) / k + back * Math.cos(turn);
                };
                wing.mirrored(side < 0).draw(on.solid(), shape);
                wing.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.5 + 0.2 * Math.sin(x * 7 - t * 3.1) * Math.sin(y * 6 + t * 2.3)));
                double[] at = new double[3];
                for (int i = 0; i < sparks; i++) {
                    double life = (t * 0.35 + i * 0.618 + side * 0.23) % 1;
                    double f = (i * 0.754 + Math.floor(t * 0.35 + i * 0.618 + side * 0.23) * 0.37) % 1;
                    at[0] = 0.5 + 1.2 * f;
                    at[1] = 0.55 - 1.3 * f * f;
                    at[2] = 0;
                    shape.at(at);
                    double much = Math.min(1, life * 6) * (1 - life);
                    double x = at[0] - pose.swayX * life + 0.05 * Math.sin(life * 7 + i);
                    double y = at[1] - life * 0.5 - pose.swayY * life;
                    double z = at[2] + 0.05 + pose.swayZ * life * 2;
                    on.soft().billboard(Sprite.GLOW, x, y, z, 0.075 * much, 0, Colors.fade(light, 0.8 * much));
                    on.soft().billboard(Sprite.SOLID, x, y, z, 0.013 * much + 0.004, 0, Colors.fade(light, much));
                }
            }
        };
    }

    /** A lantern worn like a rucksack, with something alive in it. */
    static Piece lantern(Dye dye, Paper paper) {
        Sculpt frame = Sculpt.of("px-lantern", dye, paper);
        Sculpt[] soul = film("soul", dye, paper);
        int light = dye.light(0xFF9A5CFF);
        return (pose, on) -> {
            double swing = 0.10 * pose.speed * Math.sin(pose.time * 9) + pose.swayX * 0.4;
            Voxels.Bend at = p -> {
                // It hangs a little loose: the lower end swings.
                double low = Math.max(0, p[1]) / (22 * U);
                double free = Math.clamp((p[2] - 5 * U) / (3 * U), 0, 1);
                p[0] += swing * low * free * 0.4;
                p[2] += free * low * (0.05 * pose.speed + Math.max(0, pose.swayZ) * 0.3);
            };
            frame.draw(on.solid(), at);
            Sculpt fire = now(soul, pose.time, 0);
            fire.draw(on.solid(), at);
            fire.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.6));
            double flicker = 0.9 + 0.1 * Math.sin(pose.time * 7) * Math.sin(pose.time * 3.7);
            on.soft().billboard(Sprite.GLOW, swing * 0.2, 11 * U, 0.36, 0.44, 0, Colors.fade(light, 0.34 * flicker));
        };
    }

    // ---- head ----

    static Piece horns(Dye dye, Paper paper) {
        Sculpt horns = Sculpt.of("px-horns", dye, paper);
        return (pose, on) -> {
            horns.draw(on.solid(), null);
            horns.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.5 + 0.25 * Math.sin(pose.time * 2 + y * 9)));
        };
    }

    static Piece headset(Dye dye, Paper paper) {
        Sculpt set = Sculpt.of("px-headset", dye, paper);
        return (pose, on) -> {
            set.draw(on.solid(), null);
            set.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.45 + 0.2 * Math.sin(pose.time * 1.8)));
        };
    }

    /** Eyes of light on dark glass. They blink, and change with what the player does. */
    static Piece visor(Dye dye, Paper paper) {
        Sculpt visor = Sculpt.of("px-visor", dye, paper);
        Sculpt open = Sculpt.of("px-face-open", dye, paper);
        Sculpt shut = Sculpt.of("px-face-shut", dye, paper);
        Sculpt glad = Sculpt.of("px-face-glad", dye, paper);
        Sculpt mean = Sculpt.of("px-face-mean", dye, paper);
        Sculpt love = Sculpt.of("px-face-love", dye, paper);
        return (pose, on) -> {
            double t = pose.time % 17;
            Sculpt eyes = pose.speed > 0.75 || pose.air > 0.6 ? mean
                    : t > 6 && t < 8 ? glad : t > 13 && t < 14.6 ? love : t % 3.7 < 0.13 ? shut : open;
            // They look around in whole pixels.
            double look = eyes == open ? Math.round(1.2 * Math.sin(pose.time * 0.9) * Math.sin(pose.time * 0.37)) * U : 0;
            visor.draw(on.solid(), null);
            visor.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.5));
            eyes.draw(on.solid(), p -> p[0] += look);
            eyes.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.6));
        };
    }

    // ---- body ----

    static Piece neck(Dye dye, Paper paper) {
        Sculpt chain = Sculpt.of("px-chain", dye, paper);
        return (pose, on) -> {
            double hop = Math.max(0, pose.swayY) * 0.4 + 0.012 * pose.speed * Math.abs(Math.sin(pose.time * 9));
            chain.draw(on.solid(), p -> {
                // The lower end swings to the sides and off the chest.
                double low = Math.clamp(p[1] / (15 * U), 0, 1);
                p[0] += low * low * (pose.swayX * 0.35 + 0.012 * pose.speed * Math.sin(pose.time * 9));
                p[1] -= low * hop * 0.4;
                p[2] -= low * hop + 0.012;
            });
        };
    }

    /** Called for each leg on its own. */
    static Piece feet(Visuals.Feet kind, Dye dye, Paper paper) {
        Sculpt[] fire = film(kind == Visuals.Feet.SOUL_STEPS ? "soulfire" : "fire", dye, paper);
        int light = dye.light(kind == Visuals.Feet.SOUL_STEPS ? 0xFF8447F5 : 0xFFFF7A14);
        return (pose, on) -> {
            Sculpt f = now(fire, pose.time, 0);
            // Flames stay behind when the player runs.
            Voxels.Bend at = p -> {
                double up = Math.clamp((24 * U - p[1]) / (16 * U), 0, 1);
                p[2] += up * up * (0.16 * pose.speed + Math.max(0, pose.swayZ) * 0.3);
            };
            f.draw(on.solid(), at);
            f.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.45));
            on.soft().billboard(Sprite.GLOW, 0, 21 * U, 0, 0.42, 0, Colors.fade(light, 0.28 + 0.04 * Math.sin(pose.time * 11)));
        };
    }
}
