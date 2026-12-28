package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Headgear.Place;
import com.vinixy.vista.core.Headgear.Spine;

/** Small things that fly next to the player. Sizes in the shapes are cubes. */
final class Companions {
    private static final double U = Voxels.UNIT;

    private Companions() {
    }

    static Piece make(Visuals.Companion kind, Dye dye, Paper paper) {
        return switch (kind) {
            case WISP -> wisp(dye, paper);
            case PLANET -> planet(dye, paper);
            case CRYSTAL -> crystal(dye, paper);
            case GHOST -> ghost(dye, paper);
            case MINI_DRAGON -> dragon(dye, paper);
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

    /** Looks ahead most of the time and turns around to the viewer behind the player for a while. */
    private static double look(double time) {
        double t = time % 11;
        double back = ease((t - 5) / 0.9) - ease((t - 9) / 0.9);
        double glance = 0.42 * (ease((t - 1.6) / 0.3) - ease((t - 2.8) / 0.3))
                - 0.5 * (ease((t - 3.2) / 0.35) - ease((t - 4.4) / 0.4))
                + 0.35 * (ease((t - 6.6) / 0.3) - ease((t - 7.6) / 0.3));
        return 2.75 * back + glance;
    }

    private static double ease(double t) {
        double x = Math.clamp(t, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** How far eyes are open: they close for a moment every few seconds. */
    private static double open(double time) {
        return 1 - 0.9 * Math.max(Headgear.flick(time, 3.7, 0.2, 0), Headgear.flick(time, 9.1, 0.18, 0.6));
    }

    /** An eye or a mouth on a front that looks to -z. High from 0 to 1 closes it. */
    private static void feature(Sculpt part, Brush brush, double x, double y, double z, double yaw, double pitch, double wide,
            double high, Voxels.Bend on) {
        Place at = new Place(x * U, y * U, z * U).yaw(yaw).pitch(pitch).size(wide, high, wide);
        part.draw(brush, p -> {
            at.at(p);
            on.at(p);
        });
    }

    private static void spark(Brush soft, double x, double y, double z, double size, int color) {
        soft.billboard(Sprite.GLOW, x, y, z, size, 0, color);
    }

    // ------------------------------------------------------------------------------------------------ wisp

    private static Piece wisp(Dye dye, Paper paper) {
        int light = dye.light(0xFF5FC8FF);
        double fine = 0.68;
        Sculpt fire = Sculpt.of("wisp", dye, paper);
        Sculpt hand = Sculpt.of("wisp-hand", dye, paper);
        Sculpt eye = Sculpt.of("pal-eye", dye, paper);
        Sculpt mouth = Sculpt.of("pal-mouth", dye, paper);
        return (pose, on) -> {
            double t = pose.time;
            double look = look(t);
            double lean = Math.max(-0.1, pose.swayZ) * 2.4;
            Place body = hover(pose, 0.025, 1.9).pitch(-lean).roll(pose.swayX * 1.6).yaw(look).size(fine);
            double squash = 1 + 0.035 * Math.sin(t * 3.8);
            Voxels.Bend shape = p -> {
                p[0] /= squash;
                p[1] *= squash;
                p[2] /= squash;
                body.at(p);
            };
            // Waves climb up the flame, and its point whips from side to side.
            Voxels.Bend burn = p -> {
                double up = Math.max(0, 2 * U - p[1]) / 0.5;
                double side = Math.atan2(p[2], p[0]);
                double wave = 1 + 0.1 * Math.min(1, up * 3) * Math.sin(side * 2 + up * 9 - t * 7);
                p[0] = p[0] * wave + up * up * 0.075 * Math.sin(t * 4.2 - up * 4.5);
                p[2] = p[2] * wave + up * up * 0.05 * Math.sin(t * 3.4 - up * 4 + 1);
                p[1] -= up * up * 0.03 * (1 + Math.sin(t * 6.3));
                shape.at(p);
            };
            fire.draw(on.solid(), burn);
            fire.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.55 + 0.35 * Math.sin(y * 16 + t * 6 + Math.atan2(z, x) * 2)));
            double open = open(t);
            for (int i = -1; i <= 1; i += 2) {
                feature(eye, on.solid(), i * 2.15, 0.7, -5.1, i * -0.32, 0, 0.92, 0.92 * open, shape);
                eye.glow(on.shine(), null);
                int side = i;
                double wave = Math.sin(t * 2.6 + i);
                Place arm = new Place(i * 0.25, 0.05 + 0.03 * wave, -0.03 + 0.02 * wave).roll(i * (0.4 + 0.25 * wave));
                hand.mirrored(i < 0).draw(on.solid(), p -> {
                    double up = Math.max(0, -p[1]) / 0.16;
                    p[0] = p[0] * side + up * up * 0.012 * Math.sin(t * 7 - up * 2);
                    arm.at(p);
                    body.at(p);
                });
                hand.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.7));
            }
            feature(mouth, on.solid(), 0, 3, -5.35, 0, 0.1, 0.8, 0.5 + 0.35 * Math.sin(t * 1.3), shape);
            double[] c = {0, 0, 0};
            body.at(c);
            spark(on.soft(), c[0], c[1], c[2], 0.4, Colors.fade(light, 0.34 + 0.05 * Math.sin(t * 7)));
            for (int i = 0; i < 9; i++) {
                double life = (t * 0.6 + i * 0.382) % 1;
                double a = i * 2.4;
                double x = c[0] + Math.sin(a) * 0.1 + 0.04 * Math.sin(life * 6 + i) - pose.swayX * life * 0.8;
                double y = c[1] - 0.12 - life * 0.36 - pose.swayY * life;
                double z = c[2] + Math.cos(a) * 0.09 + pose.swayZ * life * 2.2;
                double much = Math.min(1, life * 7) * (1 - life);
                spark(on.soft(), x, y, z, 0.085 * much, Colors.fade(light, 0.7 * much));
                spark(on.soft(), x, y, z, 0.03 * much, Colors.fade(Colors.WHITE, much));
            }
        };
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

    // ------------------------------------------------------------------------------------------------ ghost

    private static Piece ghost(Dye dye, Paper paper) {
        int warm = 0xFFFFC45A;
        double fine = 0.76;
        Sculpt body = Sculpt.of("ghost", dye, paper);
        Sculpt hand = Sculpt.of("ghost-arm", dye, paper);
        Sculpt lantern = Sculpt.of("ghost-lantern", dye, paper);
        Sculpt eye = Sculpt.of("pal-eye", dye, paper);
        Sculpt mouth = Sculpt.of("pal-mouth", dye, paper);
        return (pose, on) -> {
            double t = pose.time;
            double look = look(t);
            Place all = hover(pose, 0.035, 1.6).pitch(-Math.max(-0.1, pose.swayZ) * 2).roll(pose.swayX * 1.5
                    + 0.05 * Math.sin(t * 1.1))
                    .yaw(look).size(fine);
            // The hem waves, more the lower it hangs, and is blown back in a run.
            Voxels.Bend cloth = p -> {
                double low = Math.max(0, p[1] / U + 2) / 9;
                p[0] += low * low * 0.022 * Math.sin(t * 3.2 + p[1] * 14);
                p[2] += low * low * (0.02 * Math.cos(t * 2.7 + p[1] * 12) + 0.015);
                p[1] += low * 0.012 * Math.sin(t * 4 + p[0] * 26) - low * pose.swayY * 0.3;
                all.at(p);
            };
            body.draw(on.solid(), cloth);
            body.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.7 + 0.3 * Math.sin(t * 1.7 + y * 8)));
            // The eyes look where it turns next, a moment before the body follows.
            double ahead = Math.clamp((look(t + 0.25) - look) * 1.6, -1, 1);
            double open = open(t);
            for (int i = -1; i <= 1; i += 2) {
                double x = i * 2 + ahead;
                feature(eye, on.solid(), x, -1.6, -Math.sqrt(5.3 * 5.3 - x * x) + 0.25, -x * 0.16, 0, 0.88, 0.95 * open, all);
                eye.glow(on.shine(), null);
                double lift = i < 0 ? -0.15 + 0.05 * Math.sin(t * 1.6) : 0.25 + 0.35 * Math.sin(t * 2.1);
                Place joint = new Place(i * 4.6 * U, 0.6 * U, -1.2 * U).yaw(i > 0 ? 0.5 : Math.PI - 0.5).roll(i > 0 ? -lift
                        : lift);
                hand.draw(on.solid(), p -> {
                    joint.at(p);
                    all.at(p);
                });
                hand.glow(on.shine(), null);
            }
            double mx = ahead * 0.9;
            feature(mouth, on.solid(), mx, 0.9, -Math.sqrt(5.45 * 5.45 - mx * mx) - 0.2, -mx * 0.17, 0, 0.7,
                    0.62 + 0.2 * Math.sin(t * 1.4), all);
            // It carries a small lantern that swings from its hand.
            double swing = 0.16 * Math.sin(t * 1.9 - 0.6) + pose.swayX * 1.2;
            Place grip = new Place(-7.6 * U, 1.2 * U, -4 * U).roll(swing).pitch(pose.swayZ * 1.5);
            lantern.draw(on.solid(), p -> {
                p[0] *= 0.72;
                p[1] = p[1] * 0.72 + 3.4 * U;
                p[2] *= 0.72;
                grip.at(p);
                all.at(p);
            });
            double flicker = 0.42 + 0.06 * Math.sin(t * 9) + 0.05 * Math.sin(t * 14 + 1);
            lantern.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, flicker * 1.7));
            double[] c = {0, 4.4 * U, 0};
            grip.at(c);
            all.at(c);
            spark(on.soft(), c[0], c[1], c[2], 0.24, Colors.fade(warm, flicker));
            double[] m = {0, 0, 0};
            all.at(m);
            spark(on.soft(), m[0], m[1], m[2], 0.34, Colors.fade(dye.light(0xFF9DB8FF), 0.16));
        };
    }

    // ------------------------------------------------------------------------------------------------ small dragon

    private static Piece dragon(Dye dye, Paper paper) {
        double fine = 0.53;
        Sculpt body = Sculpt.of("drake-body", dye, paper);
        Sculpt head = Sculpt.of("drake-head", dye, paper);
        Sculpt eye = Sculpt.of("drake-eye", dye, paper);
        Sculpt tail = Sculpt.of("drake-tail", dye, paper);
        Sculpt foot = Sculpt.of("drake-foot", dye, paper);
        Sculpt wing = Sculpt.of("drake-wing", dye, paper);
        double tailLong = 17;
        Spine spine = new Spine(7);
        return (pose, on) -> {
            double t = pose.time;
            double beat = t * 7.5 + pose.run * 2;
            double look = look(t + 3);
            Place all = hover(pose, 0.018, 1.3).yaw(look).pitch(-0.12 - pose.swayZ).roll(pose.swayX * 1.4).size(fine);
            // Each downward beat lifts the body.
            double heave = 0.022 * Math.sin(beat + 0.9);
            Voxels.Bend trunk = p -> {
                p[1] += heave;
                all.at(p);
            };
            body.draw(on.solid(), trunk);
            double ahead = Math.clamp((look(t + 3.3) - look) * 0.9, -0.7, 0.7);
            Place neck = new Place(0, -4.6 * U, -6.4 * U).yaw(ahead + 0.12 * Math.sin(t * 0.9)).pitch(0.1
                    + 0.1 * Math.sin(t * 1.3) - heave * 3);
            Voxels.Bend skull = p -> {
                neck.at(p);
                trunk.at(p);
            };
            head.draw(on.solid(), skull);
            double open = open(t + 1);
            for (int i = -1; i <= 1; i += 2) {
                int side = i;
                feature(eye, on.solid(), i * 3.35, -0.7, -3.75, i * -0.62, 0, 1.02, 1.02 * open, skull);
                eye.glow(on.shine(), null);
                double angle = 0.25 + 0.75 * Math.sin(beat);
                double late = 0.15 + 0.85 * Math.sin(beat - 0.95);
                Place shoulder = new Place(side * 2.4 * U, -2.6 * U, -1.5 * U).yaw(side * -0.25);
                wing.mirrored(side < 0).draw(on.solid(), p -> {
                    // The outer half folds and follows the inner half a moment later.
                    double span = p[0];
                    double hinge = 7 * U;
                    double inner = Math.min(span, hinge);
                    double outer = Math.max(0, span - hinge);
                    double thick = p[1];
                    p[0] = side * (inner * Math.cos(angle) + outer * Math.cos(angle * 0.4 + late)
                            - thick * Math.sin(angle) * 0.7);
                    p[1] = -inner * Math.sin(angle) - outer * Math.sin(angle * 0.4 + late) + thick;
                    p[2] += outer * 0.25 * Math.max(0, -late);
                    shoulder.at(p);
                    trunk.at(p);
                });
                for (int j = 0; j < 2; j++) {
                    double kick = 0.35 + 0.18 * Math.sin(beat * 0.5 + j * 2 + i) + pose.swayZ;
                    Place hip = new Place(side * 2.6 * U, 2.2 * U, (j == 0 ? -3.2 : 3.2) * U).pitch(-kick).size(0.95);
                    foot.draw(on.solid(), p -> {
                        hip.at(p);
                        trunk.at(p);
                    });
                }
            }
            for (int i = 0; i < 7; i++) {
                double k = i / 6.0;
                spine.joint[i][0] = 0.15 * k * k * Math.sin(t * 2.2 - k * 2.6) + pose.swayX * k * 0.5;
                spine.joint[i][1] = 0.02 + 0.1 * Math.sin(k * 2.6) - 0.16 * k * k + 0.03 * k * Math.sin(beat - k * 2);
                spine.joint[i][2] = 5 * U + k * tailLong * U * 0.86;
            }
            spine.aim();
            tail.draw(on.solid(), p -> {
                spine.put(-p[1] / tailLong / U, p[0], p[2], p);
                trunk.at(p);
            });
            breath(pose, on, skull);
        };
    }

    /** Now and then a puff of smoke rises from its nose, and every other time a small flame follows. */
    private static void breath(Motion.Pose pose, Piece.Layers on, Voxels.Bend skull) {
        double t = pose.time % 6.4;
        boolean fire = (int) (pose.time / 6.4) % 2 == 0;
        int count = fire ? 18 : 10;
        for (int i = 0; i < count; i++) {
            double life = (t - 0.6 - i * 0.04) / (fire ? 0.55 : 1.3);
            if (life <= 0 || life >= 1) {
                continue;
            }
            double spread = 0.4 + life * (fire ? 2.4 : 2);
            double[] at = {spread * (Noise.at(i, 551) * 2 - 1) * U,
                (2.1 + spread * (Noise.at(i, 552) * 2 - 1) - (fire ? life * life * 1.5 : life * life * 7)) * U,
                (-8.6 - life * (fire ? 11 : 4.5)) * U};
            skull.at(at);
            if (fire) {
                double much = Math.sin(Math.PI * Math.sqrt(life));
                int color = Colors.mix(life < 0.35 ? 0xFFFFD050 : 0xFFFF8A2A, 0xFFE8401A, Math.max(0, life * 1.5 - 0.5));
                spark(on.soft(), at[0], at[1], at[2], 0.03 + 0.09 * much, Colors.fade(color, 0.75 * much));
                spark(on.soft(), at[0], at[1], at[2], 0.045 * much * (1 - life), Colors.fade(0xFFFFF6D0, much));
            } else {
                spark(on.soft(), at[0], at[1], at[2], 0.03 + 0.07 * life, Colors.fade(0xFF9A98AC, 0.3 * Math.sin(Math.PI * life)));
            }
        }
    }
}
