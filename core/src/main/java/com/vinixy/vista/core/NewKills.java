package com.vinixy.vista.core;

import static com.vinixy.vista.core.Scene.ease;
import static com.vinixy.vista.core.Scene.hold;
import static com.vinixy.vista.core.Scene.lerp;
import static com.vinixy.vista.core.Scene.out;
import static com.vinixy.vista.core.Scene.pop;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.PixelModel.Place;
import java.util.ArrayList;
import java.util.List;

/** Kill effects that only exist in this client. */
final class NewKills {
    static final double GOLDEN = 2.399963;
    static final double QUARTER = Math.PI / 2;

    private NewKills() {
    }

    static void draw(KillEffect effect, Scene s, double t) {
        switch (effect) {
            case LIGHT_PILLAR -> lightPillar(s, t);
            case GALAXY -> galaxy(s, t);
            case BUTTERFLIES -> CreatureKills.butterflies(s, t);
            case BATS -> CreatureKills.bats(s, t);
            case COIN_RAIN -> PropKills.coinRain(s, t);
            case HEARTBREAK -> PropKills.heartbreak(s, t);
            case MUSIC -> PropKills.music(s, t);
            case ROSES -> PropKills.roses(s, t);
            case SWORD_RAIN -> PropKills.swordRain(s, t);
            case SKULL -> CreatureKills.skull(s, t);
            case DRAGON -> SerpentDragon.draw(s, t);
            case PIXELATE -> ScreenKills.pixelate(s, t);
            case GLITCH -> ScreenKills.glitch(s, t);
            case SLIME -> CreatureKills.slime(s, t);
            default -> {
            }
        }
    }

    static List<Cue> cues(KillEffect effect) {
        List<Cue> c = new ArrayList<>();
        switch (effect) {
            case LIGHT_PILLAR -> {
                c.add(new Cue(0, "block.enchantment_table.use", 0.6, 0.8));
                c.add(new Cue(0.3, "block.beacon.activate", 0.8, 1.3));
                c.add(new Cue(1.75, "block.beacon.deactivate", 0.6, 1.6));
                c.add(new Cue(2.2, "block.amethyst_block.chime", 0.8, 1.4));
            }
            case GALAXY -> {
                c.add(new Cue(0, "block.respawn_anchor.charge", 0.6, 0.6));
                c.add(new Cue(0.45, "entity.firework_rocket.large_blast", 0.6, 0.6));
                c.add(new Cue(0.55, "block.amethyst_block.resonate", 0.8, 0.7));
                c.add(new Cue(1.5, "block.amethyst_block.chime", 0.6, 1.2));
                c.add(new Cue(2.7, "block.amethyst_block.chime", 0.5, 0.7));
            }
            case BUTTERFLIES -> {
                c.add(new Cue(0, "block.azalea_leaves.break", 0.7, 1.4));
                c.add(new Cue(0.3, "entity.parrot.fly", 0.5, 1.6));
                c.add(new Cue(0.7, "block.amethyst_block.chime", 0.6, 1.5));
                c.add(new Cue(1.2, "entity.parrot.fly", 0.4, 1.9));
                c.add(new Cue(1.9, "block.amethyst_block.chime", 0.4, 1.9));
            }
            case BATS -> {
                c.add(new Cue(0, "entity.breeze.wind_burst", 0.5, 0.6));
                c.add(new Cue(0.15, "entity.bat.takeoff", 0.7, 0.8));
                c.add(new Cue(0.4, "entity.bat.ambient", 0.5, 0.9));
                c.add(new Cue(0.7, "entity.bat.takeoff", 0.5, 1.1));
                c.add(new Cue(1.3, "entity.bat.ambient", 0.4, 1.2));
            }
            case COIN_RAIN -> {
                c.add(new Cue(0.02, "block.wood.place", 0.8, 0.8));
                c.add(new Cue(0.42, "block.chest.open", 0.8, 1.1));
                for (int i = 0; i < 9; i++) {
                    c.add(new Cue(0.6 + i * 0.17, i % 3 == 0 ? "entity.experience_orb.pickup" : "block.chain.place",
                            0.35, 1.3 + 0.08 * i));
                }
            }
            case HEARTBREAK -> {
                c.add(new Cue(0.36, "entity.warden.heartbeat", 0.8, 1.2));
                c.add(new Cue(0.72, "entity.warden.heartbeat", 0.8, 1.4));
                c.add(new Cue(1, "block.glass.hit", 0.8, 0.6));
                c.add(new Cue(1.3, "block.glass.break", 0.7, 0.7));
                c.add(new Cue(1.66, "block.glass.break", 0.8, 1.2));
            }
            case MUSIC -> {
                double[] tune = {0.707, 0.891, 1.059, 1.414, 1.189, 1.414, 1.059, 1.414, 1.782, 1.414};
                for (int i = 0; i < tune.length; i++) {
                    double at = PropKills.BEAT_START + i * PropKills.BEAT / 2;
                    if (i % 2 == 0) {
                        c.add(new Cue(at, "block.note_block.basedrum", 0.8, 1));
                    } else {
                        c.add(new Cue(at, "block.note_block.hat", 0.5, 1.2));
                    }
                    c.add(new Cue(at, i % 4 == 0 ? "block.note_block.pling" : "block.note_block.bit", 0.5, tune[i]));
                }
            }
            case ROSES -> {
                c.add(new Cue(0, "block.vine.place", 0.8, 0.7));
                c.add(new Cue(0.4, "block.azalea.place", 0.7, 0.8));
                c.add(new Cue(0.8, "block.vine.step", 0.7, 0.8));
                c.add(new Cue(1.1, "block.spore_blossom.place", 0.8, 1));
                c.add(new Cue(1.4, "block.amethyst_block.chime", 0.5, 1.1));
                c.add(new Cue(2.2, "block.cherry_leaves.fall", 0.7, 0.9));
            }
            case SWORD_RAIN -> {
                c.add(new Cue(0, "block.amethyst_block.resonate", 0.7, 1.3));
                for (int i = 0; i < PropKills.SWORDS; i += 2) {
                    c.add(new Cue(PropKills.fall(i) + 0.1, "item.trident.hit_ground", 0.5, 1.2 + i * 0.04));
                }
                c.add(new Cue(PropKills.BIG_FALL + 0.12, "item.mace.smash_ground", 0.7, 1.1));
                c.add(new Cue(2.35, "block.amethyst_block.chime", 0.6, 1.5));
            }
            case SKULL -> {
                c.add(new Cue(0, "block.fire.extinguish", 0.4, 0.6));
                c.add(new Cue(0.1, "entity.wither_skeleton.ambient", 0.8, 0.6));
                c.add(new Cue(0.9, "entity.witch.celebrate", 0.8, 0.6));
                c.add(new Cue(1.85, "item.firecharge.use", 0.6, 0.7));
                c.add(new Cue(CreatureKills.BONES, "entity.skeleton.death", 0.8, 0.7));
            }
            case DRAGON -> SerpentDragon.cues(c);
            case PIXELATE -> {
                for (int i = 0; i < 12; i++) {
                    c.add(new Cue(0.1 + i * 0.14, "block.note_block.bit", 0.35, 0.6 + i * 0.11));
                }
                c.add(new Cue(1.85, "block.note_block.pling", 0.5, 0.6));
            }
            case GLITCH -> {
                double[] at = {0, 0.12, 0.3, 0.78, 0.86, 1.1, 1.46, 1.54, 1.62};
                for (int i = 0; i < at.length; i++) {
                    c.add(new Cue(at[i], i % 3 == 0 ? "block.note_block.snare" : "block.note_block.bit", 0.4, 0.5
                            + (i * 7 % 5) * 0.35));
                }
                c.add(new Cue(ScreenKills.CUT, "block.conduit.deactivate", 0.7, 1.8));
            }
            case SLIME -> {
                c.add(new Cue(CreatureKills.LANDED, "entity.slime.squish", 0.8, 0.6));
                c.add(new Cue(CreatureKills.LANDED + 0.05, "block.slime_block.fall", 0.8, 0.7));
                c.add(new Cue(CreatureKills.BURST, "entity.slime.death", 0.8, 0.8));
                for (int i = 1; i < 4; i++) {
                    c.add(new Cue(CreatureKills.BURST + i * 0.3, "entity.slime.jump_small", 0.4, 1 + i * 0.15));
                }
            }
            default -> {
            }
        }
        return c;
    }

    // ---- shared

    /** The direction from which the player looks on, for things that have a front. */
    static double front(Scene s) {
        return Math.atan2(s.viewer[0], s.viewer[2]);
    }

    /** Six tones of the picked colour, dark to light. */
    static int[] tones(Scene s) {
        return Pix.ramp(s.color & 0xFFFFFF, 7);
    }

    /** Where the body stands: as tall as whoever fell and about as broad, y above the floor. */
    static Place figure(Scene s, double y, double wide, double tall) {
        double broad = Math.clamp(s.width / 0.3 * 1.8 / s.height, 0.8, 1.6);
        return Place.at(0, y, 0, front(s), 0, 0, s.height / 32).stretched(broad * wide, tall, 1);
    }

    /** Lumps of smoke that swell while they rise and spread. */
    static void puffs(Scene s, double t, int count, double y, double spread, double rise, double size, double life,
            int[] ramp) {
        for (int i = 0; i < count && t > 0 && t < life; i++) {
            double own = Math.clamp(t / life * 1.3 - 0.3 * s.rnd(i, 90), 0, 1);
            double a = i * GOLDEN;
            double r = spread * Math.sqrt(s.rnd(i, 91)) * (0.35 + 0.65 * out(own, 0, 1));
            double cell = size / 6 * (0.6 + 0.7 * s.rnd(i, 92)) * Math.sin(Math.PI * Math.pow(own, 0.5));
            if (cell > 0.002) {
                KillModels.PUFF.draw(s.solid, Place.at(Math.cos(a) * r, y + rise * own * (0.3 + s.rnd(i, 93))
                        + cell * 2.5, Math.sin(a) * r,
                        a + own, 0.3 * Math.sin(i + own * 2), 0, cell), ramp);
            }
        }
    }

    /** The same ragged spot in another size and other tones. */
    static void blot(Scene s, double turn, double cell, int[] ramp) {
        if (cell > 0.001) {
            KillModels.BLOT.draw(s.solid, Place.at(0, 0.014, 0, turn, -QUARTER, 0, cell), ramp);
        }
    }

    /** A square of light that lies flat. */
    static void tile(Scene s, double x, double y, double z, double half, double turn, int argb) {
        s.glow.ground(s.glow.plain, x, y, z, half, turn, argb);
    }

    // ---- light pillar

    /** A seal opens on the floor, a square column of light climbs out of it, thins to a line and snaps. */
    private static void lightPillar(Scene s, double t) {
        int[] c = tones(s);
        double shut = ease(t, 1.7, 0.42);
        double gone = ease(t, 2.2, 0.35);
        double grown = out(t, 0, 0.5) * 30;
        double turn = 0.5 + t * 0.5 + shut * shut * 1.5;
        PixelModel seal = KillModels.SEAL;
        seal.draw(s.glow, Place.at(0, 0.03, 0, turn, -QUARTER, 0, 0.066 * (1 - 0.6 * gone)), c, (argb, x, y, z) -> {
            double r = Math.hypot(x, y);
            double wave = Math.max(0, 1 - Math.abs(r - (t * 26) % 40) / 5);
            return r > grown ? 0 : Colors.fade(Colors.mix(argb, Colors.WHITE, wave * 0.7),
                    (0.62 + 0.38 * wave) * (1 - gone));
        });
        s.glow.ground(Sprite.GLOW, 0, 0.02, 0, 2.4, 0, Colors.fade(s.color, 0.5 * hold(t, 0.1, 0.3, 2.1, 0.4)));

        double up = out(t, 0.28, 0.5);
        double tall = 4.1 * up;
        double half = 0.66 * pop(t, 0.26, 0.4) * (1 - shut) + 0.03 * ease(t, 1.9, 0.2);
        double alive = 1 - ease(t, 2.12, 0.06);
        if (up > 0 && alive > 0) {
            shaft(s, t, c, half, tall, alive);
        }
        for (int i = 0; i < 4; i++) {
            double a = turn + QUARTER * i + Math.PI / 4;
            double p = pop(t, 0.08 + i * 0.05, 0.35);
            double r = lerp(1.32, 0.1, shut * shut);
            double y = 0.05 + 0.12 * ease(t, 0.4, 0.5) * (1 + 0.5 * Math.sin(t * 5 + i)) + shut * 0.7;
            double size = 0.062 * p * (1 - ease(t, 1.95, 0.2));
            if (size > 0) {
                KillModels.PYLON.draw(s.solid, Place.at(Math.cos(a) * r, y, -Math.sin(a) * r, a, 0, 0, size), c);
                s.light(Sprite.GLOW, Math.cos(a) * r, y + size * 11, -Math.sin(a) * r, 0.3 * p, 0,
                        Colors.fade(s.color, 0.6 * (1 - shut)));
            }
        }
        // Loose pieces of light.
        for (int i = 0; i < 54; i++) {
            double start = 0.35 + 1.35 * s.rnd(i, 101);
            double p = (t - start) / (0.6 + 0.5 * s.rnd(i, 102));
            if (p <= 0 || p >= 1 || t > 2.4) {
                continue;
            }
            double a = i * GOLDEN + p * 1.2;
            double r = (0.35 + 1.15 * Math.sqrt(s.rnd(i, 103))) * (1 - shut);
            double size = (0.05 + 0.07 * s.rnd(i, 104)) * Math.sin(Math.PI * Math.pow(p, 0.6));
            double y = 0.1 + p * p * (2 + 1.8 * s.rnd(i, 105));
            Brush brush = i % 3 == 0 ? s.glow : s.solid;
            s.box(Math.cos(a) * r, y, Math.sin(a) * r, size, size * (1 + p), size, a, 0, 0, c[4 + i % 3], brush);
        }
        // The line that is left shrinks to a point, which bursts.
        double line = 1 - ease(t, 2.12, 0.16);
        if (t > 1.9 && line > 0) {
            double low = lerp(1.5, 0, line);
            double high = lerp(1.5, 4.1, line);
            double bright = ease(t, 1.95, 0.15);
            s.box(0, (low + high) / 2, 0, 0.05, high - low, 0.05, turn, 0, 0, Colors.fade(Colors.WHITE, bright), s.glow);
            s.box(0, (low + high) / 2, 0, 0.13, high - low, 0.13, turn, 0, 0, Colors.fade(s.color, 0.7 * bright), s.glow);
        }
        double after = t - 2.24;
        s.flash(after, 0, 1.5, 0, 1.3, 0.3, Colors.mix(s.color, Colors.WHITE, 0.4));
        if (after > 0) {
            for (int i = 0; i < 16; i++) {
                double a = i * GOLDEN;
                double h = 1 - 2 * (i + 0.5) / 16;
                double r = Math.sqrt(1 - h * h) * 1.5 * out(after, 0, 0.34);
                double size = 0.09 * (1 - ease(after, 0.05, 0.29));
                s.box(Math.cos(a) * r, 1.5 + h * 1.5 * out(after, 0, 0.34), Math.sin(a) * r, size, size, size, a, a, 0,
                        c[4 + i % 3], s.solid);
            }
            s.ring(after, 0.04, 0.3, 2.3, 0.34, s.color);
        }
    }

    /** The column itself: four thin walls of rising streaks and square frames that climb around them. */
    private static void shaft(Scene s, double t, int[] c, double half, double tall, double strength) {
        int columns = 9;
        double pixel = 2 * half / columns;
        for (int wall = 0; wall < 4; wall++) {
            double a = QUARTER * wall;
            double nx = Math.cos(a);
            double nz = Math.sin(a);
            for (int part = 0; part < 4; part++) {
                wall(s.glow, nx, nz, half, -half, half, tall * part / 4, tall * (part + 1) / 4,
                        Colors.fade(s.color, strength * 0.3 * (1 - part / 4.0)));
            }
            for (int i = 0; i < columns; i++) {
                int id = wall * columns + i;
                double speed = 1.4 + 1.6 * s.rnd(id, 110);
                for (int k = 0; k < 4; k++) {
                    double y = (k * 1.05 + s.rnd(id, 111) * 4 + t * speed) % 4.2;
                    double low = Math.round(y / 0.1) * 0.1;
                    double high = Math.min(tall, low + 0.2 + 0.7 * s.rnd(id * 5 + k, 112));
                    double u = -half + i * pixel;
                    int tone = Colors.mix(c[4 + (id + k) % 3], Colors.WHITE, 0.25);
                    if (high > low) {
                        wall(s.glow, nx, nz, half + 0.004, u, u + pixel * 0.86, low, high,
                                Colors.fade(tone, strength * 0.5 * (1 - low / 4.12)));
                    }
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            double p = (i / 8.0 + t * 0.34) % 1;
            double y = p * 4.1;
            if (y > tall) {
                continue;
            }
            double grow = Math.sin(Math.PI * Math.min(1, p * 1.05));
            double r = half * (1.12 + (i % 2) * 0.16);
            double thick = (i % 2 == 0 ? 0.075 : 0.04) * Math.min(1, half * 3) * strength * grow;
            for (int side = 0; side < 4; side++) {
                double a = QUARTER * side;
                double x = Math.cos(a) * r;
                double z = Math.sin(a) * r;
                s.box(x, y, z, thick, thick * 1.3, 2 * r - thick, -a, 0, 0, i % 2 == 0 ? c[5] : 0xFFFFFFFF, i % 2 == 0
                        ? s.solid : s.glow);
                double cx = (Math.cos(a) - Math.sin(a)) * r;
                double cz = (Math.sin(a) + Math.cos(a)) * r;
                s.box(cx, y, cz, thick * 2.1, thick * 2.3, thick * 2.1, 0, 0, 0, i % 2 == 0 ? KillModels.GOLD[5] : c[6],
                        s.solid);
            }
        }
    }

    /** An upright strip facing nx, nz at some distance from the middle, from u0 to u1 across. */
    private static void wall(Brush b, double nx, double nz, double away, double u0, double u1, double y0, double y1,
            int argb) {
        b.point(b.plain, nx * away - nz * u0, y0, nz * away + nx * u0, 0.5, 0.5, argb);
        b.point(b.plain, nx * away - nz * u1, y0, nz * away + nx * u1, 0.5, 0.5, argb);
        b.point(b.plain, nx * away - nz * u1, y1, nz * away + nx * u1, 0.5, 0.5, argb);
        b.point(b.plain, nx * away - nz * u0, y1, nz * away + nx * u0, 0.5, 0.5, argb);
    }

    // ---- galaxy

    private static final int[] STARS = {0xFFFFF4D2, 0xFFFFD27A, 0xFFFF8FB0, 0xFFC86BE8, 0xFF7A6CF0, 0xFF4FA0F5, 0xFF9FE4FF};

    /** Everything falls into one point, which bursts into a turning galaxy that finally drifts apart. */
    private static void galaxy(Scene s, double t) {
        double middle = 1.75;
        for (int i = 0; i < 70; i++) {
            double p = Math.clamp((t - 0.12 * s.rnd(i, 120)) / 0.38, 0, 1);
            if (p <= 0 || p >= 1) {
                continue;
            }
            double h = 1 - 2 * (i + 0.5) / 70;
            double r = 1.5 * Math.sqrt(1 - h * h) * (1 - p * p * p);
            double a = i * GOLDEN + p * p * 4;
            double size = 0.15 * (1 - 0.7 * p) * Math.min(1, p * 6);
            s.box(Math.cos(a) * r, lerp(middle + h * 1.5, middle, p * p * p), Math.sin(a) * r, size, size,
                    size * (1 + 2 * p), -a, 0, 0,
                    Colors.mix(STARS[i % 7], 0xFF1C1440, 0.45), s.solid);
        }
        s.flash(t - 0.42, 0, middle, 0, 2.6, 0.4, 0xFFE8D8FF);
        s.ring(t - 0.44, 0.03, 0.2, 2.6, 0.6, 0xFF9A7CFF);
        if (t < 0.42) {
            s.light(Sprite.GLOW, 0, middle, 0, 0.2 + t * 1.2, 0, Colors.fade(0xFFB9A2FF, t * 2));
            return;
        }
        double open = out(t, 0.42, 0.75);
        double apart = ease(t, 2.55, 0.85);
        double spin = 1.5 * (t - 0.42) + 2.2 * (1 - open);
        // The disc leans towards the player, so its arms can be made out from every side.
        double lean = 0.6;
        double facing = front(s);
        double fx = Math.sin(facing);
        double fz = Math.cos(facing);
        for (int i = 0; i < 420; i++) {
            double far = Math.pow(s.rnd(i, 121), 0.72);
            boolean main = i % 5 != 0;
            double r = (0.22 + 1.95 * far) * open * (1 + apart * (0.35 + 0.8 * s.rnd(i, 122)));
            double spread = (s.rnd(i, 123) + s.rnd(i, 124) - 1) * (main ? 0.5 : 2.4);
            double a = i % 2 * Math.PI + far * 4.1 + spread - spin - facing;
            double h = (s.rnd(i, 125) - 0.5) * 0.5 * (1.1 - far) * open + apart * (s.rnd(i, 126) - 0.5) * 1.2;
            double near = Math.cos(a) * r;
            double side = Math.sin(a) * r;
            double y = middle + h * Math.cos(lean) - near * Math.sin(lean) + side * 0.2;
            near = near * Math.cos(lean) + h * Math.sin(lean);
            double x = fx * near + fz * side;
            double z = fz * near - fx * side;
            double size = (0.035 + 0.075 * Math.pow(s.rnd(i, 127), 2)) * (1 - ease(t, 2.6 + 0.4 * s.rnd(i, 128), 0.4))
                    * Math.min(1, open * 1.5);
            int color = STARS[Math.clamp((int) (far * 6 + s.rnd(i, 129) * 1.4), 0, 6)];
            s.box(x, y, z, size, size, size, a, 0.6, 0, i % 4 == 0 ? Colors.fade(color, 0.7) : color, i % 4 == 0
                    ? s.glow : s.solid);
            if (i % 14 == 0) {
                double blink = 0.5 + 0.5 * Math.sin(t * 9 + i);
                s.light(Sprite.SPARK, x, y, z, 0.24 * blink * (1 - apart), 0, color);
            } else if (i % 7 == 1) {
                s.light(Sprite.GLOW, x, y, z, 0.55 * open, 0, Colors.fade(STARS[2 + i % 4], 0.13 * (1 - apart)));
            }
        }
        double core = pop(t, 0.42, 0.4) * (1 - ease(t, 2.7, 0.45));
        if (core > 0) {
            KillModels.SUN.draw(s.solid, Place.at(0, middle, 0, spin, 0.4, 0, 0.062 * core * (1 + 0.05 * Math.sin(t * 12))));
            s.light(Sprite.GLOW, 0, middle, 0, 1.15 * core, 0, 0x90FFC870);
        }
        double planet = pop(t, 0.8, 0.4) * (1 - ease(t, 2.85, 0.4));
        if (planet > 0) {
            double a = 2.2 - t * 1.5;
            double r = 1.55 + apart * 1.1;
            double x = Math.cos(a) * r;
            double z = Math.sin(a) * r;
            double y = middle + 0.5 + 0.3 * Math.sin(a + 0.6);
            KillModels.PLANET.draw(s.solid, Place.at(x, y, z, t * 2, 0, 0.35, 0.05 * planet));
            KillModels.BELT.draw(s.solid, Place.at(x, y, z, 0.6, -QUARTER + 0.5, 0, 0.056 * planet));
            double b = t * 5;
            KillModels.MOON.draw(s.solid, Place.at(x + Math.cos(b) * 0.62, y + 0.2 * Math.sin(b), z + Math.sin(b) * 0.62,
                    0, 0, 0, 0.036 * planet));
        }
    }
}
