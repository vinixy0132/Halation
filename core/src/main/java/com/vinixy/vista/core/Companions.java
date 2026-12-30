package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Headgear.Place;

/** Small things that fly next to the player. Sizes in the shapes are cubes. */
final class Companions {
    private static final double U = Voxels.UNIT;

    private Companions() {
    }

    static Piece make(Visuals.Companion kind, Dye dye, Paper paper) {
        return switch (kind) {
            case BALLOON -> PetStar.make(dye, paper);
            case WISP -> PetWisp.make(dye, paper);
            case PLANET -> planet(dye, paper);
            case CRYSTAL -> crystal(dye, paper);
            case GHOST -> PetGhost.make(dye, paper);
            case MINI_DRAGON -> PetDragon.make(dye, paper);
            case SPIRIT_KOI -> Regalia.koi(dye, paper);
            case NONE -> (pose, on) -> {
            };
        };
    }

    /** Where a companion floats: beside the head, bobbing, and a little late when the player moves. */
    private static Place hover(Motion.Pose pose, double bob, double speed) {
        double t = pose.time;
        return new Place(0.77 + pose.swayX * (pose.swayX < 0 ? 0.45 : 0.8) + 0.018 * Math.sin(t * 0.83),
                -0.33 + bob * Math.sin(t * speed) + pose.swayY * 0.65 + 0.04 * pose.crouch,
                0.05 + Math.max(-0.05, pose.swayZ) * 1.5 + 0.02 * Math.sin(t * 0.61 + 1));
    }

    private static void spark(Brush soft, double x, double y, double z, double size, int color) {
        soft.billboard(Sprite.GLOW, x, y, z, size, 0, color);
    }

    // ------------------------------------------------------------------------------------------------ planet

    private static Piece planet(Dye dye, Paper paper) {
        double fine = 0.72;
        Sculpt ball = Sculpt.of("planet", dye, paper);
        Sculpt ring = Sculpt.of("planet-ring", dye, paper);
        Sculpt moon = Sculpt.of("planet-moon", dye, paper);
        int air = dye.light(0xFFFFB36B);
        return (pose, on) -> {
            double t = pose.time;
            Place all = hover(pose, 0.02, 1.2).roll(-0.38 + pose.swayX * 1.2).pitch(0.34 - pose.swayZ * 1.2).size(fine);
            Place day = new Place(0, 0, 0).yaw(-t * 0.35);
            ball.draw(on.solid(), p -> {
                day.at(p);
                all.at(p);
            });
            Place turn = new Place(0, 0, 0).yaw(t * 0.25);
            ring.draw(on.solid(), p -> {
                turn.at(p);
                all.at(p);
            });
            // The ice in the ring glitters, one part after the other.
            ring.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, Math.max(0, Math.sin(Math.atan2(z, x) * 5 - t * 2.3))));
            double a = t * 0.9;
            // The moon's path is tilted against the ring, so it passes in front of it and behind it.
            double mx = Math.cos(a) * 13 * U;
            double mz = Math.sin(a) * 13 * U;
            Place far = new Place(mx, -mx * 0.62 - 0.02, mz).yaw(t * 0.5).size(0.85);
            moon.draw(on.solid(), p -> {
                far.at(p);
                all.at(p);
            });
            double[] c = {0, 0, 0};
            all.at(c);
            spark(on.soft(), c[0], c[1], c[2], 0.36, Colors.fade(air, 0.24));
            for (int i = 0; i < 4; i++) {
                double wink = Headgear.flick(t, 2.9, 0.9, i * 0.72);
                int round = (int) ((t + i * 0.72) / 2.9) * 4 + i;
                double b = Math.TAU * Noise.at(round, 541);
                double r = 0.2 + 0.07 * Noise.at(round, 542);
                on.soft().billboard(Sprite.SPARK, c[0] + Math.cos(b) * r, c[1] + Math.sin(b) * r,
                        c[2] + 0.1 * (Noise.at(round, 543) - 0.5),
                        0.075 * wink, 0.3 * i, Colors.fade(0xFFFFF4D8, wink));
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ crystal

    private static Piece crystal(Dye dye, Paper paper) {
        int light = dye.light(0xFFE39BFF);
        double fine = 0.68;
        Sculpt big = Sculpt.of("pal-shard", dye, paper);
        Sculpt small = Sculpt.of("pal-splint", dye, paper);
        Sculpt core = Sculpt.of("pal-core", dye, paper);
        Sculpt band = Sculpt.of("pal-band", dye, paper);
        return (pose, on) -> {
            double t = pose.time;
            double breath = 0.5 + 0.5 * Math.sin(t * 1.4);
            double flash = Math.pow(breath, 4);
            Place all = hover(pose, 0.02, 1.4).roll(0.1 * Math.sin(t * 0.7)
                    + pose.swayX * 1.4).pitch(-pose.swayZ * 1.4).size(fine);
            Place turn = new Place(0, 0, 0).yaw(t * 0.7);
            core.draw(on.solid(), p -> {
                turn.at(p);
                all.at(p);
            });
            core.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.6 + 0.4 * flash));
            for (int i = 0; i < 11; i++) {
                // A long one up and a shorter one down, the others point outwards in turn above and below the middle.
                double tilt = i == 0 ? 0 : i == 1 ? Math.PI : i % 2 == 0 ? 0.95 : 1.9;
                double size = i == 0 ? 1 : i == 1 ? 0.8 : 0.72 + 0.4 * Noise.at(i, 544);
                double gap = 1.9 + 1.3 * breath;
                Place at = new Place(0, 0, 0).yaw(i * 2.4 + 0.3).pitch(tilt);
                Sculpt stone = i < 2 ? big : small;
                int id = i;
                stone.draw(on.solid(), p -> {
                    p[0] *= size;
                    p[1] = p[1] * size - gap * U;
                    p[2] *= size;
                    at.at(p);
                    turn.at(p);
                    all.at(p);
                });
                stone.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                        0.3 + 0.5 * flash + 0.2 * Math.sin(t * 2.2 - y * 9 + id * 1.7)));
                stone.gleam(on.shine(), (argb, x, y, z) -> Headgear.sun(x * 3 - y * 2.4, t + id * 0.31, 2.6));
            }
            // A golden band with shining signs runs around it the other way.
            Place orbit = new Place(0, 0, 0).roll(0.5 + 0.12 * Math.sin(t * 0.5)).pitch(0.2).yaw(-t * 0.8);
            band.draw(on.solid(), p -> {
                orbit.at(p);
                all.at(p);
            });
            band.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.55 + 0.45 * Math.sin(Math.atan2(z, x) * 3 + t * 3)));
            band.gleam(on.shine(), (argb, x, y, z) -> Headgear.sun(0.5 + x * 1.6, t, 3.3));
            double[] c = {0, 0, 0};
            all.at(c);
            spark(on.soft(), c[0], c[1], c[2], 0.36 + 0.08 * flash, Colors.fade(light, 0.3 + 0.35 * flash));
            on.soft().billboard(Sprite.SPARK, c[0], c[1], c[2], 0.3 * flash, 0, Colors.fade(Colors.WHITE, 0.8 * flash));
            for (int i = 0; i < 7; i++) {
                double life = (t * 0.4 + i * 0.382) % 1;
                double a = i * 2.4 + t;
                double r = 0.08 + 0.2 * life;
                double much = Math.sin(Math.PI * life);
                double x = c[0] + Math.cos(a) * r;
                double y = c[1] + 0.14 * Math.sin(i * 1.9) - 0.1 * life;
                double z = c[2] + Math.sin(a) * r + pose.swayZ * life;
                spark(on.soft(), x, y, z, 0.05 * much, Colors.fade(light, 0.8 * much));
                spark(on.soft(), x, y, z, 0.018 * much, Colors.fade(Colors.WHITE, much));
            }
        };
    }
}
