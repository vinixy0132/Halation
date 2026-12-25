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
            case WISP -> wisp(dye);
            case PLANET -> planet(dye);
            case CRYSTAL -> crystal(dye);
            case GHOST -> ghost(dye);
            case MINI_DRAGON -> dragon(dye);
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

    // ------------------------------------------------------------------------------------------------ wisp

    private static Piece wisp(Dye dye) {
        int[] fire = dye.main(0x2F8FF0, 9);
        int light = dye.light(0xFF5FC8FF);
        int pale = Colors.mix(fire[8], Colors.WHITE, 0.55);
        int ink = Colors.mix(fire[0], 0xFF0A0C24, 0.6);
        double fine = 0.68;
        // The flame is drawn like pixel animation: eight pictures that loop.
        Voxels[] frames = new Voxels[8];
        for (int f = 0; f < frames.length; f++) {
            double phase = Math.TAU * f / frames.length;
            frames[f] = Voxels.of(-9, -15, -9, 9, 7, 9, (x, y, z) -> {
                double up = 6 - y;
                double t = up / 20;
                double cx = 3.4 * t * t * Math.sin(phase - t * 5);
                double cz = 2 * t * t * Math.cos(phase - t * 4);
                double a = Math.atan2(z - cz, x - cx);
                double r = Math.hypot(x - cx, z - cz);
                // Tongues of fire climb around it.
                double tongue = t < 0.25 ? 0 : 2.6 * Math.sin(Math.PI * Math.min(1, (t - 0.25) * 1.7))
                        * Math.pow(Math.max(0, Math.sin(a * 1.5 + t * 5 - phase / 2)), 2);
                double wide = 6 * Math.pow(Math.sin(Math.PI * Math.pow(Math.clamp(t, 0, 1), 0.54)), 1.05) + tongue;
                if (r > wide || t < 0) {
                    return 0;
                }
                double lick = 0.5 + 0.5 * Math.sin(a * 3 + t * 6.5 - phase);
                double tone = 1.12 - t * 1.0 - 0.2 * lick * Math.min(1, t * 3) - (t < 0.1 ? 0.35 : 0);
                // The face is a pale spot at the front.
                double face = Math.hypot(x / 4.6, (y - 1.2) / 3.6);
                if (z < 0 && face < 1) {
                    return face < 0.8 ? pale : fire[8];
                }
                return Voxels.grain(fire, tone, x, y, z, 0.1);
            });
        }
        Voxels eye = Voxels.of(-1, -2, -1, 1, 2, 0, (x, y, z) -> ink);
        Voxels glint = Voxels.of(0, -2, -1, 1, -1, 0, (x, y, z) -> Colors.WHITE);
        Voxels mouth = Voxels.of(-1, -1, -1, 1, 1, 0, (x, y, z) -> y < 0 ? ink : Colors.mix(ink, 0xFFFF6A8A, 0.5));
        Voxels hand = Voxels.of(-3, -5, -3, 3, 3, 3, (x, y, z) -> {
            double t = (2 - y) / 6;
            return t < 0 || Math.hypot(x, z) > 2.4 * Math.pow(Math.sin(Math.PI * Math.pow(Math.min(1, t), 0.6)), 0.8) ? 0
                    : Voxels.grain(fire, 1 - 0.75 * t, x, y, z, 0.12);
        });
        return (pose, on) -> {
            double t = pose.time;
            double look = look(t);
            double lean = Math.max(-0.1, pose.swayZ) * 2.4;
            Place body = hover(pose, 0.025, 1.9).pitch(-lean).roll(pose.swayX * 1.6).yaw(look).size(fine);
            double squash = 1 + 0.035 * Math.sin(t * 3.8);
            Voxels now = frames[(int) (t * 11) % frames.length];
            Voxels.Bend shape = p -> {
                p[0] /= squash;
                p[1] *= squash;
                p[2] /= squash;
                body.at(p);
            };
            now.draw(on.solid(), shape);
            now.draw(on.shine(), p -> {
                p[0] *= 1.16;
                p[1] = p[1] * 1.12 - 0.012;
                p[2] *= 1.16;
                shape.at(p);
            }, (argb, x, y, z) -> Colors.fade(light, 0.07));
            double open = open(t);
            for (int i = -1; i <= 1; i += 2) {
                int side = i;
                Voxels.Bend at = p -> {
                    p[0] = p[0] * 0.8 + side * 2.1 * U;
                    p[1] = p[1] * open * 0.8 + 0.8 * U;
                    p[2] -= 5.35 * U;
                    shape.at(p);
                };
                eye.draw(on.solid(), at);
                if (open > 0.6) {
                    glint.draw(on.solid(), p -> {
                        p[0] -= 0.4 * U;
                        p[1] += 0.3 * U;
                        p[2] -= 0.35 * U;
                        at.at(p);
                    });
                }
                double wave = Math.sin(t * 2.6 + i);
                Place arm = new Place(i * 0.25, 0.05 + 0.03 * wave, -0.03 + 0.02 * wave).roll(i * (0.4 + 0.25 * wave));
                hand.draw(on.solid(), p -> {
                    arm.at(p);
                    body.at(p);
                });
            }
            double talk = 0.5 + 0.35 * Math.sin(t * 1.3);
            mouth.draw(on.solid(), p -> {
                p[0] *= 0.8;
                p[1] = p[1] * talk + 3 * U;
                p[2] -= 5.1 * U;
                shape.at(p);
            });
            double[] c = {0, 0, 0};
            body.at(c);
            on.soft().billboard(Sprite.GLOW, c[0], c[1], c[2], 0.34, 0, Colors.fade(light, 0.32 + 0.05 * Math.sin(t * 7)));
            for (int i = 0; i < 8; i++) {
                double life = (t * 0.7 + i * 0.382) % 1;
                double a = i * 2.4;
                double s = 0.018 * (1 - life) + 0.004;
                on.shine().billboard(Outfit.WHITE, c[0] + Math.sin(a) * 0.08 + 0.03 * Math.sin(life * 6 + i)
                        - pose.swayX * life * 0.8,
                        c[1] - 0.12 - life * 0.3 - pose.swayY * life, c[2] + Math.cos(a) * 0.07 + pose.swayZ * life * 2.2,
                        s, life * 2 + i, Colors.fade(Colors.mix(Colors.WHITE, light, life * 1.6), 1 - life));
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ planet

    private static Piece planet(Dye dye) {
        int[] main = dye.main(0xE08A4A, 9);
        int[] sand = Pix.ramp(0xF2D9A6, 7);
        int[] storm = Pix.ramp(0xC2453A, 6);
        int[] ice = Pix.ramp(0x7FA6D8, 7);
        int[] rock = Pix.ramp(0xA9A4B8, 7);
        double fine = 0.72;
        Voxels ball = Voxels.of(-7, -7, -7, 7, 7, 7, (x, y, z) -> x * x + y * y + z * z > 6.2 * 6.2 ? 0 : Colors.WHITE);
        Voxels ring = Voxels.of(-12, 0, -12, 12, 1, 12, (x, y, z) -> {
            double r = Math.hypot(x, z);
            if (r < 7.6 || r > 11.3 || r > 9.3 && r < 9.9) {
                return 0;
            }
            double spots = Noise.at((int) Math.floor((Math.atan2(z, x) + 4) * 4) + (int) r * 97, 521);
            return Pix.tone(r > 9.6 ? ice : sand, 0.42 + 0.14 * ((int) r % 2) + 0.35 * (spots - 0.5));
        });
        Voxels moon = Voxels.of(-3, -3, -3, 3, 3, 3, (x, y, z) -> x * x + y * y + z * z > 6.4 ? 0
                : Voxels.grain(rock, 0.58 - 0.08 * y - 0.06 * x, x, y, z, 0.4));
        return (pose, on) -> {
            double t = pose.time;
            Place all = hover(pose, 0.02, 1.2).roll(-0.38 + pose.swayX * 1.2).pitch(0.34 - pose.swayZ * 1.2).size(fine);
            // The ball stands still and its clouds drift around it, each band at its own speed.
            ball.draw(on.solid(), all, (argb, x, y, z) -> {
                double cx = x / U + (x > 0 ? -0.5 : 0.5);
                double cy = y / U + (y > 0 ? -0.5 : 0.5);
                double cz = z / U + (z > 0 ? -0.5 : 0.5);
                double angle = Math.atan2(cz, cx) + Math.PI;
                int row = (int) Math.floor(cy + 7);
                double drift = angle + t * (0.35 + 0.12 * Math.sin(row * 2.1));
                double curl = Noise.smooth(drift * 24 / Math.TAU, 24, 530 + row);
                double band = Math.sin(cy * 1.7 + 0.9 + curl * 1.4);
                double shade = 0.56 - cy * 0.035 - cx * 0.03;
                double eye = Math.hypot((Math.IEEEremainder(angle + t * 0.35, Math.TAU)) * 1.5, (cy - 2.2) * 0.62);
                if (eye < 1.15) {
                    return Pix.tone(storm, shade + (eye < 0.5 ? 0.3 : 0));
                }
                return band > 0.5 ? Pix.tone(sand, shade + 0.05)
                        : Pix.tone(main, shade + (band > 0.1 ? 0.14 : band > -0.6 ? -0.02 : -0.2));
            });
            Place turn = new Place(0, 0, 0).yaw(t * 0.25);
            ring.draw(on.solid(), p -> {
                p[1] -= U / 2;
                turn.at(p);
                all.at(p);
            });
            double a = t * 0.9;
            // The moon's path is tilted against the ring, so it passes in front of it and behind it.
            double mx = Math.cos(a) * 11.5 * U;
            double mz = Math.sin(a) * 11.5 * U;
            Place far = new Place(mx, -mx * 0.62 - 0.02, mz).yaw(t * 0.5);
            moon.draw(on.solid(), p -> {
                far.at(p);
                all.at(p);
            });
            double[] c = {0, 0, 0};
            all.at(c);
            on.soft().billboard(Sprite.GLOW, c[0], c[1], c[2], 0.3, 0, Colors.fade(dye.light(0xFFFFB36B), 0.16));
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

    private static Piece crystal(Dye dye) {
        int[] stone = dye.main(0xA457E8, 9);
        int[] gold = Pix.ramp(0xE4A93A, 7);
        int light = dye.light(0xFFE39BFF);
        double fine = 0.68;
        Voxels[] cut = {Headgear.crystal(stone, 13, 2.7), Headgear.crystal(stone, 9, 2.1), Headgear.crystal(stone, 7, 1.7)};
        Voxels core = Voxels.of(-3, -3, -3, 3, 3, 3, (x, y, z) -> Math.abs(x) + Math.abs(y) + Math.abs(z) > 3.6 ? 0
                : Colors.mix(light, Colors.WHITE, 0.55 - 0.12 * y));
        Voxels link = Voxels.of(-2, -1, -1, 2, 1, 1, (x, y, z) -> Math.abs(x) > 1 && y < 0 ? 0
                : Pix.tone(gold, 0.58 - 0.16 * y + (Math.abs(x) < 1 ? 0.16 : -0.12)));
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
            for (int i = 0; i < 9; i++) {
                // One up, one down, and seven pointing out in turn above and below the middle.
                int kind = i == 0 ? 0 : i % 2 == 1 ? 1 : 2;
                double tilt = i == 0 ? 0 : i == 1 ? Math.PI : i % 2 == 0 ? 1.05 : 1.95;
                double gap = (kind == 0 ? 6.4 : kind == 1 ? 5.4 : 4.8) + 1.3 * breath;
                Place at = new Place(0, 0, 0).yaw(i * 2.4 + 0.3).pitch(tilt);
                double sweep = (t * 0.5 + i * 0.17) % 1 * 2.4 - 0.8;
                cut[kind].draw(on.solid(), p -> {
                    p[1] -= gap * U;
                    at.at(p);
                    turn.at(p);
                    all.at(p);
                }, (argb, x, y, z) -> Math.abs(x * 3 - y * 2.4 + 0.3 - sweep) < 0.08 ? Colors.mix(argb, Colors.WHITE, 0.75)
                        : Colors.mix(argb, light, y > 0 ? 0.25 + 0.4 * flash : 0));
            }
            // A gold band of small links runs around it the other way.
            Place orbit = new Place(0, 0, 0).roll(0.5 + 0.12 * Math.sin(t * 0.5)).pitch(0.2).yaw(-t * 0.8);
            for (int i = 0; i < 18; i++) {
                double a = Math.TAU * i / 18;
                Place at = new Place(Math.sin(a) * 9.7 * U, 0, -Math.cos(a) * 9.7 * U).yaw(a).size(0.8);
                link.draw(on.solid(), p -> {
                    at.at(p);
                    orbit.at(p);
                    all.at(p);
                });
            }
            double[] c = {0, 0, 0};
            all.at(c);
            on.soft().billboard(Sprite.GLOW, c[0], c[1], c[2], 0.3 + 0.07 * flash, 0,
                    Colors.fade(light, 0.3 + 0.35 * flash));
            on.soft().billboard(Sprite.SPARK, c[0], c[1], c[2], 0.3 * flash, 0, Colors.fade(Colors.WHITE, 0.8 * flash));
            for (int i = 0; i < 5; i++) {
                double life = (t * 0.5 + i * 0.2) % 1;
                double a = i * 2.4 + t;
                on.shine().billboard(Outfit.WHITE, c[0] + Math.cos(a) * (0.08 + 0.17 * life),
                        c[1] + 0.12 * Math.sin(i * 1.9) - 0.1 * life,
                        c[2] + Math.sin(a) * (0.08 + 0.17 * life) + pose.swayZ * life, 0.01 * Math.sin(Math.PI * life),
                        t * 2 + i,
                        Colors.fade(light, 0.9));
            }
        };
    }

    // ------------------------------------------------------------------------------------------------ ghost

    private static Piece ghost(Dye dye) {
        int[] sheet = dye.main(0xD9E2F6, 8);
        int[] gold = Pix.ramp(0xD99A35, 6);
        int ink = 0xFF1C1A33;
        int warm = 0xFFFFC45A;
        double fine = 0.76;
        Voxels body = Voxels.of(-8, -9, -8, 8, 9, 8, (x, y, z) -> {
            double r = Math.hypot(x, z);
            double a = Math.atan2(z, x);
            double wide = y < -1.5 ? Math.sqrt(Math.max(0, 1 - Math.pow((y + 1.5) / 6.7, 2))) * 5.4 : 5.4 + 0.12 * (y + 1.5)
                    + 0.5 * Math.cos(a * 6) * Math.max(0, y) / 7;
            double hem = 6 + 1.7 * Math.cos(a * 6 + 0.5);
            if (r > wide || y > hem) {
                return 0;
            }
            double fold = Math.cos(a * 6) * Math.max(0, y + 1) / 7;
            double tone = 0.6 - 0.045 * y + 0.2 * fold - (y > hem - 1.2 ? 0.2 : 0);
            return Voxels.grain(sheet, tone, x, y, z, 0.1);
        });
        Voxels eye = Voxels.of(-1, -2, -1, 1, 1, 0, (x, y, z) -> x > 0 && y < -1 ? Colors.WHITE : ink);
        Voxels cheek = Voxels.of(-1, 0, -1, 1, 1, 0, (x, y, z) -> 0xFFF3A0B4);
        Voxels mouth = Voxels.of(-1, -1, -1, 1, 1, 0, (x, y, z) -> y > 0 ? 0xFFD0587A : ink);
        Voxels arm = Voxels.of(-2, -2, -2, 5, 2, 2, (x, y, z) -> Math.hypot(y, z) > 1.9 - Math.max(0, x - 3) * 0.8 ? 0
                : Voxels.grain(sheet, 0.66 - 0.1 * y, x, y, z, 0.06));
        Voxels lantern = Voxels.of(-3, -4, -3, 3, 5, 3, (x, y, z) -> {
            double a = Math.max(Math.abs(x), Math.abs(z));
            if (y < -3) {
                return a > 1 && Math.abs(z) < 1 && Math.abs(x) < 2 || a < 1 ? 0 : Math.abs(z) < 1 ? gold[2] : 0;
            }
            if (y < -1 || y > 3) {
                return a > (y < -2 ? 1.9 : y > 4 ? 1.9 : 2.9) ? 0 : Pix.tone(gold, 0.62 - 0.06 * y - 0.05 * x);
            }
            boolean post = Math.abs(x) > 1.9 && Math.abs(z) > 1.9;
            return a > 2.9 ? 0 : post ? gold[2] : a > 1.9
                    ? Colors.mix(0xFFFFF3B0, 0xFFFFA63A, 0.3 * Math.abs(y - 1) + 0.2 * Math.min(Math.abs(x), Math.abs(z)))
                    : warm;
        });
        Voxels glass = Voxels.of(-3, -1, -3, 3, 3, 3, (x, y, z) -> Math.max(Math.abs(x), Math.abs(z)) > 2.9 ? 0
                : 0x66FFB040);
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
            // The eyes look where it turns next, a moment before the body follows.
            double ahead = Math.clamp((look(t + 0.25) - look) * 1.6, -1, 1);
            double open = open(t);
            for (int i = -1; i <= 1; i += 2) {
                int side = i;
                eye.draw(on.solid(), p -> {
                    p[0] = p[0] * 0.85 + (side * 2 + ahead) * U;
                    p[1] = p[1] * open * 1.1 - 1.6 * U;
                    p[2] -= 4.6 * U;
                    all.at(p);
                });
                cheek.draw(on.solid(), p -> {
                    p[0] += (side * 3.4 + ahead * 0.7) * U;
                    p[1] += 0.1 * U;
                    p[2] -= 3.75 * U;
                    all.at(p);
                });
                double lift = i < 0 ? -0.15 + 0.05 * Math.sin(t * 1.6) : 0.25 + 0.35 * Math.sin(t * 2.1);
                Place joint = new Place(i * 4.6 * U, 0.6 * U, -1.2 * U).yaw(i > 0 ? 0.5 : Math.PI - 0.5).roll(i > 0 ? -lift
                        : lift);
                arm.draw(on.solid(), p -> {
                    joint.at(p);
                    all.at(p);
                });
            }
            mouth.draw(on.solid(), p -> {
                p[0] = p[0] * 0.7 + ahead * 0.9 * U;
                p[1] = p[1] * (0.65 + 0.2 * Math.sin(t * 1.4)) + 0.7 * U;
                p[2] -= 4.75 * U;
                all.at(p);
            });
            // It carries a small lantern that swings from its hand.
            double swing = 0.16 * Math.sin(t * 1.9 - 0.6) + pose.swayX * 1.2;
            Place grip = new Place(-7.6 * U, 1.2 * U, -4 * U).roll(swing).pitch(pose.swayZ * 1.5);
            lantern.draw(on.solid(), p -> {
                p[0] *= 0.72;
                p[1] = p[1] * 0.72 + 3 * U;
                p[2] *= 0.72;
                grip.at(p);
                all.at(p);
            });
            glass.draw(on.shine(), p -> {
                p[0] *= 0.74;
                p[1] = p[1] * 0.74 + 3 * U;
                p[2] *= 0.74;
                grip.at(p);
                all.at(p);
            });
            double[] c = {0, 4 * U, 0};
            grip.at(c);
            all.at(c);
            double flicker = 0.42 + 0.06 * Math.sin(t * 9) + 0.05 * Math.sin(t * 14 + 1);
            on.soft().billboard(Sprite.GLOW, c[0], c[1], c[2], 0.2, 0, Colors.fade(warm, flicker));
            double[] m = {0, 0, 0};
            all.at(m);
            on.soft().billboard(Sprite.GLOW, m[0], m[1], m[2], 0.3, 0, Colors.fade(dye.light(0xFF9DB8FF), 0.13));
        };
    }

    // ------------------------------------------------------------------------------------------------ small dragon

    private static Piece dragon(Dye dye) {
        int[] scale = dye.main(0x2FA98C, 9);
        int[] belly = Pix.ramp(0xF0D6A0, 7);
        int[] horn = Pix.ramp(0xE8B04A, 6);
        int[] skin = Pix.ramp(0xE8743C, 7);
        int ink = 0xFF1B1626;
        double fine = 0.53;
        Voxels body = Voxels.of(-5, -7, -7, 5, 6, 7, (x, y, z) -> {
            double r = Math.sqrt(Math.pow(x / 4, 2) + Math.pow(y / 3.9, 2) + Math.pow(z / 6.4, 2));
            boolean spike = Math.abs(x) < 1 && y < -2 && y > -5.6 + Math.abs(z % 3.4) * 0.8 && Math.abs(z) < 5;
            if (r > 1) {
                return spike ? Pix.tone(horn, 0.7) : 0;
            }
            if (y > 0.6 && Math.abs(x) < 2.6) {
                return Pix.tone(belly, (int) Math.floor(z + 20) % 2 == 0 ? 0.7 : 0.46);
            }
            return scales(scale, 0.58 - 0.07 * y, x, y, z);
        });
        Voxels head = Voxels.of(-6, -9, -11, 6, 5, 6, (x, y, z) -> {
            double a = Math.abs(x);
            boolean skull = Math.pow(Math.pow(a / 4.7, 4) + Math.pow(Math.abs(y) / 4, 4)
                    + Math.pow(Math.abs(z + 0.5) / 4.2, 4), 0.25) < 1;
            boolean snout = z < -3 && z > -8.4 && a < 3.3 - (z < -7 ? 0.8 : 0) && y > -0.4 + (z < -6 ? 0 : -0.6) && y < 3.6;
            boolean tusk = a > 1.9 && a < 3 && y > 3 && y < 4.4 && z > -7.6 && z < -6.6;
            // Horns sweep back, small fins grow from the cheeks.
            double back = z - 1;
            boolean horns = back > -1 && back < 6 && Math.hypot(a - 2.6 - back * 0.22, y + 3.4 + back * 0.75) < 1.35
                    - back * 0.13;
            boolean fin = a > 4 && a < 6 && z > 0 && z < 4 && Math.abs(y - 0.5 + z * 0.3) < 2.2 - (a - 4) * 0.7;
            if (tusk) {
                return belly[6];
            }
            if (skull || snout) {
                boolean nostril = z < -7 && y < 0.7 && a > 1 && a < 2;
                boolean lips = z < -3 && y > 1.7 && y < 2.6;
                if (nostril) {
                    return ink;
                }
                return lips ? scale[1] : y > 2.5 ? Pix.tone(belly, 0.62) : a < 1 && y < -2.6 ? Pix.tone(horn, 0.55)
                        : scales(scale, 0.64 - 0.05 * y + (snout && !skull ? 0.06 : 0), x, y, z);
            }
            return horns ? Pix.tone(horn, 0.5 + back * 0.08) : fin ? Pix.tone(skin, a > 5 ? 0.75 : 0.5) : 0;
        });
        Voxels eye = Voxels.of(-1, -2, -1, 1, 2, 1, (x, y, z) -> y > 1 ? 0xFFC9701E : x > 0 && y < -1 ? Colors.WHITE : y < 1
                && x < 0 ? ink : 0xFFFFC23A);
        double tailLong = 17;
        Voxels tail = Voxels.of(-4, (int) -tailLong - 1, -4, 4, 1, 4, (x, y, z) -> {
            double t = -y / tailLong;
            double r = Math.hypot(x, z);
            // z looks up when the tail points backwards.
            boolean spade = t > 0.76 && Math.abs(z) < 0.99
                    && Math.abs(x) < 3.9 * (1 - (t - 0.76) / 0.3) * Math.min(1, (t - 0.72) * 9);
            boolean spike = Math.abs(x) < 1 && z < 0 && z > -r - 1 && (int) Math.floor(-y) % 4 == 1 && z > -4 + 3 * t
                    && t < 0.74;
            if (spade) {
                return Pix.tone(skin, Math.abs(x) < 1 ? 0.8 : 0.5);
            }
            return r < 3 * (1 - t) + 0.7 ? z > 0.9 ? Pix.tone(belly, (int) Math.floor(-y) % 2 == 0 ? 0.65 : 0.45)
                    : scales(scale, 0.55 - 0.05 * z, x, y, z) : spike ? Pix.tone(horn, 0.7) : 0;
        });
        Voxels foot = Voxels.of(-2, 0, -3, 2, 5, 2, (x, y, z) -> y < 3 && Math.abs(x) < 1.6 && Math.abs(z) < 1.7
                ? scales(scale, 0.5 - 0.06 * y, x, y, z)
                : y > 3 && y < 4 && z < 1.2 ? z < -1 && (int) Math.floor(x + 10) % 2 == 0 ? belly[6] : scale[3] : 0);
        Voxels wing = Voxels.of(0, 0, -7, 17, 1, 10, (x, y, z) -> wing(x, z, scale, skin, horn));
        Voxels cube = Voxels.of(-1, -1, -1, 1, 1, 1, (x, y, z) -> Colors.WHITE);
        Spine spine = new Spine(7);
        return (pose, on) -> {
            double t = pose.time;
            double beat = t * (7.5 + 2 * pose.speed);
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
                eye.draw(on.solid(), p -> {
                    p[0] = p[0] * 0.95 + side * 3.55 * U;
                    p[1] = p[1] * open * 0.95 - 0.9 * U;
                    p[2] = p[2] * 0.5 - 4.35 * U;
                    skull.at(p);
                });
                double angle = 0.25 + 0.75 * Math.sin(beat);
                double late = 0.15 + 0.85 * Math.sin(beat - 0.95);
                Place shoulder = new Place(side * 2.4 * U, -2.6 * U, -1.5 * U).yaw(side * -0.25);
                wing.draw(on.solid(), p -> {
                    // The outer half folds and follows the inner half a moment later.
                    double span = p[0];
                    double hinge = 7 * U;
                    double inner = Math.min(span, hinge);
                    double outer = Math.max(0, span - hinge);
                    double thick = p[1] - U / 2;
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
            breath(pose, on, cube, skull);
        };
    }

    private static int scales(int[] ramp, double tone, double x, double y, double z) {
        int a = (int) Math.floor(x + z + 40);
        int b = (int) Math.floor(y - z * 0.5 + 40);
        return Voxels.grain(ramp, tone + ((a + b) % 3 == 0 ? -0.13 : 0.03), x, y, z, 0.07);
    }

    /** One wing lying flat: x from the shoulder outwards, z to the back. 0 where there is nothing. */
    private static int wing(double x, double z, int[] scale, int[] skin, int[] horn) {
        double front = -4.5 * Math.sin(Math.PI * Math.pow(Math.min(1, x / 17), 0.75)) + 1.5;
        if (z < front || x > 16.5) {
            return z > front - 1.4 && x > 6.4 && x < 7.6 ? Pix.tone(horn, 0.8) : 0;
        }
        // Three fingers fan out from the elbow and the skin hangs between their tips.
        double best = 9;
        double near = 0;
        for (int i = 0; i < 3; i++) {
            double fx = new double[] {16, 11.5, 5.5}[i];
            double fz = new double[] {4.5, 8, 8.5}[i];
            double hx = i == 2 ? 2 : 6.5;
            double hz = i == 2 ? 0 : -2.5;
            double s = Math.clamp(((x - hx) * (fx - hx) + (z - hz) * (fz - hz)) / ((fx - hx) * (fx - hx)
                    + (fz - hz) * (fz - hz)), 0, 1.02);
            double d = Math.hypot(x - hx - (fx - hx) * s, z - hz - (fz - hz) * s);
            if (d < best) {
                best = d;
                near = s;
            }
        }
        double hem = x > 11.5 ? 8 - (x - 11.5) * 0.78 - 1.9 * Math.sin(Math.PI * (x - 11.5) / 4.5)
                : x > 5.5 ? 8.4 - 2.3 * Math.sin(Math.PI * (x - 5.5) / 6)
                : 8.5 - 1.8 * Math.sin(Math.PI * Math.min(1, x / 5.5)) - (5.5 - x) * 0.7;
        if (z < front + 1.5) {
            return Pix.tone(scale, 0.55 - 0.01 * x);
        }
        if (z > hem) {
            return best < 0.7 && near < 1 ? Pix.tone(scale, 0.5) : 0;
        }
        return best < 0.65 ? Pix.tone(scale, 0.42) : Pix.tone(skin, 0.72 - 0.035 * (z + 2) + (best < 1.6 ? -0.14 : 0));
    }

    /** Now and then a puff of smoke rises from its nose, and every other time a small flame follows. */
    private static void breath(Motion.Pose pose, Piece.Layers on, Voxels cube, Voxels.Bend skull) {
        double t = pose.time % 6.4;
        boolean fire = (int) (pose.time / 6.4) % 2 == 0;
        for (int i = 0; i < 9; i++) {
            double life = (t - 0.6 - i * 0.05) / (fire ? 0.55 : 1.1);
            if (life <= 0 || life >= 1) {
                continue;
            }
            double spread = life * (fire ? 2.6 : 1.8);
            double x = spread * (Noise.at(i, 551) * 2 - 1);
            double y = 1.5 + spread * (Noise.at(i, 552) * 2 - 1) - (fire ? 0 : life * life * 7);
            double z = -8.5 - life * (fire ? 10 : 4.5);
            double size = (fire ? 1.5 * Math.sin(Math.PI * Math.sqrt(life)) : 0.5 + 1.3 * Math.sin(Math.PI * life)) * 0.9;
            int color = fire ? life < 0.3 ? 0xFFFFF0A8 : life < 0.6 ? 0xFFFFB52E : 0xFFF0561C
                    : Colors.mix(0xFF8A8796, 0xFF5B5868, Noise.at(i, 553));
            Place at = new Place(x * U, y * U, z * U).roll(i + life * 2).yaw(i * 0.7).size(size);
            Voxels.Bend bend = p -> {
                at.at(p);
                skull.at(p);
            };
            cube.draw(on.solid(), bend, (argb, a, b, c) -> color);
            if (fire) {
                cube.draw(on.shine(), bend, (argb, a, b, c) -> Colors.fade(color, 0.3));
            }
            if (fire && i % 3 == 0) {
                double[] c = {0, 0, 0};
                bend.at(c);
                on.soft().billboard(Sprite.GLOW, c[0], c[1], c[2], 0.12 * (1 - life), 0, Colors.fade(0xFFFF8A2A, 0.6));
            }
        }
    }
}
