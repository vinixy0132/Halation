package com.vinixy.vista.core;

import com.vinixy.vista.core.Motes.Speck;
import java.util.Arrays;
import java.util.List;

/**
 * Paints hit effects. Everything is laid out as the player sees the target: x to the right, y up, z towards the player,
 * with 0, 0, 0 in the middle of the target. The middle of the view is clear again after a moment, so none of them hides
 * who you are fighting.
 */
public final class HitEffects {
    /** The size of a pixel in most of the pictures. */
    private static final double PIXEL = 0.045;

    private static final int[] GOLD = {0xFF5A2A12, 0xFFA85A18, 0xFFE08E1E, 0xFFFFC83A, 0xFFFFE98A, 0xFFFFFFFF};
    private static final int[] BLOOD = {0xFF3A0612, 0xFF6A0A18, 0xFF9C1220, 0xFFCF2230, 0xFFF25A56, 0xFFFFB0A0};
    private static final int[] INK = {0xFF07060D, 0xFF14111F, 0xFF241F3A, 0xFF3F3A66, 0xFF7C7CB8, 0xFFD8DCFF};
    private static final int[] VOID = {0xFF0A0414, 0xFF2A0E4C, 0xFF5A1E9A, 0xFF9A3CE8, 0xFFD884FF, 0xFFFFE4FF};
    private static final int[] SOUL = {0xFF0A4650, 0xFF178A8C, 0xFF38CEC4, 0xFF84F4E6, 0xFFCFFFF6, 0xFFFFFFFF};
    private static final int[] VOLT = {0xFF1E3C9A, 0xFF3F86F0, 0xFF8FD0FF, 0xFFFFE65A, 0xFFFFFBD0, 0xFFFFFFFF};
    private static final int[] SOUND = {0xFF0A3A50, 0xFF14708A, 0xFF24B0C0, 0xFF6CECE6, 0xFFD2FFFA};
    private static final int[] COMIC = {0xFF1A1020, 0xFFD8262C, 0xFFFF8A1E, 0xFFFFD22E, 0xFFFFF6C8, 0xFFE0202E, 0xFF7A0F24};
    private static final int[] TUNES = {0xFF4FC3FF, 0xFFFF6FB0, 0xFFFFD04A, 0xFF7CE66A, 0xFFB58CFF};

    /** A spark in three drawings: it jumps open, reaches out and breaks up. */
    private static final Speck[] BANG = {
        new Speck(0,
                "...2...",
                "...1...",
                "..101..",
                "2100012",
                "..101..",
                "...1...",
                "...2..."),
        new Speck(0,
                "......3......",
                "......2......",
                "..3...2...3..",
                "...2.111.2...",
                "....11011....",
                "....10001....",
                "322110001223.",
                "....10001....",
                "....11011....",
                "...2.111.2...",
                "..3...2...3..",
                "......2......",
                "......3......"),
        new Speck(0,
                "......4......",
                ".............",
                ".4....3....4.",
                "..3...2...3..",
                ".............",
                ".............",
                "4.32.....23.4",
                ".............",
                ".............",
                "..3...2...3..",
                ".4....3....4.",
                ".............",
                "......4......")};

    private static final Speck NOTE = Speck.outlined(1, 1,
            "...332.",
            "...3.32",
            "...3..2",
            "...3..2",
            "...3...",
            ".443...",
            "4333...",
            "3322...",
            ".22....");
    private static final Speck NOTES = Speck.outlined(1, 1,
            "..3333333",
            "..3222223",
            "..3.....3",
            "..3.....3",
            "..3.....3",
            ".43....43",
            "432...432",
            "322...322",
            ".2.....2.");
    private static final Speck GHOST = Speck.outlined(1.4, 1,
            "..443..",
            ".44433.",
            "4443332",
            "4004003",
            "4504503",
            "4433332",
            "4330332",
            ".33322.",
            ".3322..",
            "..22...",
            "...1...");
    private static final Speck COIN = Speck.outlined(1.6, 1,
            "..4443..",
            ".433332.",
            "43355332",
            "43544232",
            "43542232",
            "43322332",
            ".332222.",
            "..2222..");
    private static final Speck[] SPLINTERS = {
        new Speck(1, "....5", "...54", "..543", ".5431", "54321", ".4321", "..21.", "...1."),
        new Speck(1, "5...", "54..", "543.", ".543", ".542", "..42", "..31", "...1"),
        new Speck(1, "..5.", ".541", "5421", ".321", "..1.")};
    private static final Speck[] WORDS = {
        shout("1111...111...11...11..11", "11.11.11.11..11...11..11", "11.11.11.11..11.1.11..11", "1111..11.11..1111111..11",
                "11....11.11..111.111....", "11.....111...11...11..11"),
        shout("1111...111...11...11..11", "11.11.11.11..111.111..11", "1111..11.11..1111111..11", "11.11.11111..11.1.11..11",
                "11.11.11.11..11...11....", "1111..11.11..11...11..11"),
        shout("11111..111...1111...11", "...11.11.11..11.11..11", "..11..11.11..11.11..11", ".11...11111..1111...11",
                "11....11.11..11.......", "11111.11.11..11.....11")};

    private HitEffects() {
    }

    static void draw(HitEffect effect, Scene world, double t) {
        double turn = Math.atan2(-world.viewer[0], world.viewer[2]);
        Scene s = new Scene(world.solid.placed(0, 0, 0, turn, 0), world.glow.placed(0, 0, 0, turn, 0), world.width,
                world.height, world.viewer, world.color, (long) (world.rnd(0, 0) * 100_000));
        // Just outside the target, where the weapon lands.
        double[] at = {0, 0.1, s.width + 0.08};
        switch (effect) {
            case NONE, RANDOM -> {
            }
            case SPARKS -> sparks(s, t, at);
            case SLASH -> slash(s, t, at);
            case STARS -> stars(s, t, at);
            case BLOOD -> blood(s, t, at);
            case THUNDER -> thunder(s, t, at);
            case HEARTS -> hearts(s, t, at);
            case NOTES -> notes(s, t);
            case PETALS -> petals(s, t, at);
            case FLAMES -> flames(s, t, at);
            case SNOW -> snow(s, t, at);
            case INK -> ink(s, t, at);
            case VOID -> rift(s, t, at);
            case SOULS -> souls(s, t, at);
            case COINS -> coins(s, t, at);
            case COMIC -> comic(s, t, at);
            case SHARDS -> shards(s, t, at);
            case SONIC -> sonic(s, t, at);
            case PIXELS -> pixels(s, t, at);
        }
    }

    /** Quiet, because they play on top of the game's own hit sound. */
    public static List<Cue> cues(HitEffect effect) {
        return switch (effect) {
            case NONE, RANDOM, BLOOD -> List.of();
            case SPARKS -> List.of(new Cue(0, "block.anvil.land", 0.1, 1.9));
            case SLASH -> List.of(new Cue(0, "entity.player.attack.sweep", 0.25, 1.5));
            case STARS -> List.of(new Cue(0, "block.amethyst_block.chime", 0.35, 1.5));
            case THUNDER -> List.of(new Cue(0, "entity.lightning_bolt.impact", 0.15, 1.9));
            case HEARTS -> List.of(new Cue(0, "block.note_block.bell", 0.2, 1.2),
                    new Cue(0.1, "block.note_block.bell", 0.15, 1.6));
            case NOTES -> List.of(new Cue(0, "block.note_block.pling", 0.2, 1),
                    new Cue(0.12, "block.note_block.pling", 0.2, 1.5));
            case PETALS -> List.of(new Cue(0, "block.cherry_leaves.break", 0.35, 1.2));
            case FLAMES -> List.of(new Cue(0, "item.firecharge.use", 0.2, 1.4));
            case SNOW -> List.of(new Cue(0, "block.powder_snow.break", 0.35, 1.1));
            case INK -> List.of(new Cue(0, "entity.squid.squirt", 0.25, 1.2));
            case VOID -> List.of(new Cue(0, "entity.illusioner.mirror_move", 0.25, 1.4));
            case SOULS -> List.of(new Cue(0, "particle.soul_escape", 0.35, 1.2));
            case COINS -> List.of(new Cue(0, "entity.experience_orb.pickup", 0.12, 1.8),
                    new Cue(0.35, "block.chain.hit", 0.2, 1.9));
            case COMIC -> List.of(new Cue(0, "entity.chicken.egg", 0.3, 0.8));
            case SHARDS -> List.of(new Cue(0, "block.glass.break", 0.18, 1.7));
            case SONIC -> List.of(new Cue(0, "entity.warden.sonic_boom", 0.12, 1.8));
            case PIXELS -> List.of(new Cue(0, "block.note_block.bit", 0.2, 1.4));
        };
    }

    // ---- shared pieces

    private static double floor(Scene s) {
        return -s.height / 2;
    }

    /** Something light that the air slows down. It ends within speed / drag of its start and stays above the floor. */
    private static double[] drift(Scene s, double t, double[] at, double vx, double vy, double vz, double drag,
            double pull) {
        double own = Math.max(0, t);
        double far = (1 - Math.exp(-drag * own)) / drag;
        return new double[] {at[0] + vx * far, Math.max(floor(s) + 0.02, at[1] + vy * far - pull * own * own / 2),
                at[2] + vz * far};
    }

    /** Something heavy: it falls, bounces once and lies still. The last number is how long ago it landed. */
    private static double[] toss(Scene s, double t, double[] at, double vx, double vy, double vz, double half) {
        double pull = 15;
        double low = floor(s) + half;
        double land = (vy + Math.sqrt(vy * vy + 2 * pull * Math.max(0, at[1] - low))) / pull;
        double run = Math.min(t, land) + 0.4 * Math.clamp(t - land, 0, 0.18);
        double hop = t - land;
        double y = hop < 0 ? at[1] + vy * t - pull / 2 * t * t : low + Math.max(0, hop * 1.35 - pull / 2 * hop * hop);
        return new double[] {at[0] + vx * run, Math.max(low, y), at[2] + vz * run, hop};
    }

    /** A piece that also shines by itself, so it stays bright at night. */
    static void hot(Scene s, double x, double y, double z, double size, double yaw, double pitch, int argb) {
        s.cube(x, y, z, size, yaw, pitch, argb);
        s.box(x, y, z, size * 1.7, size * 1.7, size * 1.7, yaw, pitch, 0, Colors.fade(argb, 0.22), s.glow);
    }

    private static void streak(Scene s, double[] from, double[] to, double thick, int argb) {
        s.bar(from[0], from[1], from[2], to[0], to[1], to[2], thick, argb, s.solid);
        s.bar(from[0], from[1], from[2], to[0], to[1], to[2], thick * 2.2, Colors.fade(argb, 0.25), s.glow);
    }

    /** The flash in the first tenth of a second, drawn like a spark in an old fighting game. */
    private static void bang(Scene s, double t, double x, double y, double z, double pixel, double roll, int... tones) {
        if (t < 0 || t >= 0.13) {
            return;
        }
        Speck frame = BANG[t < 0.03 ? 0 : t < 0.08 ? 1 : 2];
        double size = pixel * (1 + 1.5 * t);
        frame.draw(s.solid, x, y, z, size, 0, 0, roll, tones);
        s.light(Atlas.Sprite.GLOW, x, y, z + 0.02, pixel * 11, 0, Colors.fade(tones[2], 0.5 * (1 - t / 0.13)));
    }

    /** From white hot to burnt out. */
    static int[] tones(int color) {
        int[] dark = Pix.ramp(color & 0xFFFFFF, 6);
        return new int[] {Colors.WHITE, Colors.mix(color, Colors.WHITE, 0.7), Colors.mix(color, Colors.WHITE, 0.25), color,
            dark[1], dark[0]};
    }

    /** For something clear: bright facets with a little of the chosen colour. */
    private static int[] glass(int color) {
        return new int[] {Pix.ramp(color & 0xFFFFFF, 6)[2], color, Colors.mix(color, Colors.WHITE, 0.3),
            Colors.mix(color, Colors.WHITE, 0.55), Colors.mix(color, Colors.WHITE, 0.8), Colors.WHITE};
    }

    // ---- the effects

    /** Metal on metal: hot streaks that cool down as they fall, and chips that bounce. */
    private static void sparks(Scene s, double t, double[] at) {
        double z = at[2];
        int[] heat = tones(s.color);
        bang(s, t, 0, 0.1, z + 0.12, PIXEL, 0, heat);
        for (int i = 0; i < 24; i++) {
            double life = s.rnd(i, 30, 0.2, 0.6);
            if (t >= life) {
                continue;
            }
            double angle = i * 2.399963 + s.rnd(i, 31);
            double speed = s.rnd(i, 32, 2.8, 7);
            double vx = Math.cos(angle) * speed;
            double vy = Math.sin(angle) * speed * 0.85 + 1;
            double vz = s.rnd(i, 33, 0, 1.4);
            double age = t / life;
            double[] head = drift(s, t, at, vx, vy, vz, 7, 5);
            double[] end = drift(s, t - 0.07, at, vx, vy, vz, 7, 5);
            // A thin tail and a bright head.
            streak(s, end, head, 0.018 * (1.2 - age), heat[Math.min(5, 1 + (int) (age * 4.5))]);
            hot(s, head[0], head[1], head[2], 0.04 * (1 - age * age), 0, 0, heat[Math.min(5, (int) (age * 5))]);
        }
        for (int i = 0; i < 7; i++) {
            double angle = i * 2.4 + 1;
            double[] p = toss(s, t, at, Math.cos(angle) * 1.5, s.rnd(i, 34, 1.2, 3), 0.3 + 0.5 * s.rnd(i, 35), 0.025);
            double left = 1 - Scene.ease(t, 0.42, 0.22);
            hot(s, p[0], p[1], p[2], 0.05 * left, t * 14 + i, t * 11, heat[2 + i % 2]);
        }
    }

    /** One wide cut and a thin one across it. */
    private static void slash(Scene s, double t, double[] at) {
        double z = at[2];
        boolean flip = s.rnd(1, 40) > 0.5;
        double lean = s.rnd(2, 40, 0.45, 0.95);
        double base = flip ? Math.PI - lean : lean;
        int[] c = tones(s.color);
        blade(s, t, z + 0.2, base, flip ? 1 : -1, 0.94, 0.3, c);
        blade(s, t - 0.11, z + 0.12, Math.PI - base + 0.25, flip ? -1 : 1, 0.74, 0.16, c);
    }

    /** A crescent made of pixels. Its front sweeps along an arc and its end follows and crumbles. */
    private static void blade(Scene s, double t, double z, double base, int way, double r, double thick, int[] c) {
        if (t < 0) {
            return;
        }
        double half = 1.3;
        double head = Scene.out(t, 0, 0.13);
        double tail = Scene.ease(t, 0.06, 0.26);
        double cx = -Math.cos(base) * r * 0.66;
        double cy = 0.1 - Math.sin(base) * r * 0.66;
        double wide = thick * (1 - 0.5 * tail);
        int reach = (int) Math.ceil(r / PIXEL);
        for (int j = -reach; j <= reach; j++) {
            for (int i = -reach; i <= reach; i++) {
                double far = Math.hypot(i, j) * PIXEL;
                if (far > r || far < r - thick) {
                    continue;
                }
                double off = Math.IEEEremainder(Math.atan2(j, i) - base, Math.TAU) / half * way;
                double u = off / 2 + 0.5;
                double depth = (r - far) / (wide * Math.pow(Math.max(0, 1 - off * off), 0.7));
                if (u < tail || u > head || !(depth <= 1)) {
                    continue;
                }
                double fresh = (u - tail) / 0.3;
                if (fresh < Noise.at(i * 131 + j, 41)) {
                    continue;
                }
                int tone = depth < 0.2 ? 2 : depth < 0.42 ? 0 : depth < 0.58 ? 1 : depth < 0.82 ? 3 : 4;
                tone = Math.min(5, tone + (fresh < 1.2 ? 1 : 0));
                double x = cx + i * PIXEL;
                double y = cy + j * PIXEL;
                // The ends bend back around the target.
                double deep = z - 0.35 * off * off;
                tile(s.solid, x, y, deep, PIXEL, c[tone]);
                if (tone < 3) {
                    tile(s.glow, x, y, deep + 0.01, PIXEL * 1.5, Colors.fade(c[3], 0.2));
                }
            }
        }
        for (int i = 0; i < 12; i++) {
            double u = s.rnd(i, 42, 0.15, 1);
            double own = t - 0.13 * u;
            double life = s.rnd(i, 43, 0.18, 0.34);
            if (own < 0 || own > life) {
                continue;
            }
            double angle = base + (u * 2 - 1) * half * way;
            double out = r - thick * 0.4 + own * s.rnd(i, 44, 0.3, 1.1);
            double along = way * own * 1.3;
            hot(s, cx + Math.cos(angle) * out - Math.sin(angle) * along, cy + Math.sin(angle) * out + Math.cos(angle) * along
                    - 2 * own * own, z - 0.35 * (u * 2 - 1) * (u * 2 - 1), PIXEL * (1 - own / life), 0, 0, c[1 + i % 3]);
        }
    }

    private static void tile(Brush brush, double x, double y, double z, double size, int argb) {
        double h = size / 2;
        brush.point(brush.plain, x - h, y + h, z, 0.5, 0.5, argb);
        brush.point(brush.plain, x - h, y - h, z, 0.5, 0.5, argb);
        brush.point(brush.plain, x + h, y - h, z, 0.5, 0.5, argb);
        brush.point(brush.plain, x + h, y + h, z, 0.5, 0.5, argb);
    }

    /** Chunky stars jump out in a fan and roll away. */
    private static void stars(Scene s, double t, double[] at) {
        double z = at[2];
        int[] c = Motes.bright(s.color);
        int[] light = tones(s.color);
        bang(s, t, 0, 0.1, z + 0.1, PIXEL, Math.PI / 4, light);
        for (int i = 0; i < 6; i++) {
            // None goes straight up, because it would fall back through the middle.
            double angle = 0.1 + (i + (i < 3 ? 0 : 1) + 0.4 * s.rnd(i, 50)) * 0.47;
            double speed = s.rnd(i, 51, 3.4, 4.8);
            double[] p = drift(s, t, at, Math.cos(angle) * speed * 1.1, Math.sin(angle) * speed + 0.4, 0.8 * s.rnd(i, 52), 5,
                    3.4);
            double size = (i % 2 == 0 ? 0.036 : 0.025) * Scene.pop(t, 0, 0.14) * (1 - Scene.ease(t, 0.5 + 0.03 * i, 0.12));
            double way = Math.cos(angle) > 0 ? -1 : 1;
            Motes.STAR.draw(s.solid, p[0], p[1], p[2], size, 0.4 * Math.sin(t * 9 + i), 0, way * (1 - Math.exp(-3 * t)) * 5,
                    c);
            s.light(Atlas.Sprite.GLOW, p[0], p[1], p[2] - 0.04, size * 9, 0, Colors.fade(s.color, 0.3));
        }
        glints(s, t, 11, 0.5, light);
    }

    /** Small crosses that light up around the target one after the other. */
    private static void glints(Scene s, double t, int count, double last, int[] tones) {
        for (int i = 0; i < count; i++) {
            double shine = Math.sin(Math.PI * Math.clamp((t - last * (i + s.rnd(i, 53)) / count) / 0.2, 0, 1));
            double angle = i * 2.399963 + s.rnd(1, 54);
            double far = s.width + s.rnd(i, 55, 0.12, 0.6);
            Motes.GLINT.draw(s.solid, Math.cos(angle) * far, 0.1 + Math.sin(angle) * far * 0.9, s.width, 0.032 * shine, 0, 0,
                    0, tones);
        }
    }

    /** Drops fly off along the blow, stretch while they are fast and leave flat spots on the floor. */
    private static void blood(Scene s, double t, double[] at) {
        double z = at[2];
        double side = s.rnd(0, 60) > 0.5 ? 1 : -1;
        if (t < 0.15) {
            for (int i = 0; i < 11; i++) {
                double angle = Math.TAU * (i + 0.7 * s.rnd(i, 61)) / 11;
                double far = s.rnd(i, 62, 0.14, 0.4) * Scene.out(t, 0, 0.1);
                double near = far * Scene.ease(t, 0.04, 0.11);
                s.bar(Math.cos(angle) * near, 0.1 + Math.sin(angle) * near, z, Math.cos(angle) * far,
                        0.1 + Math.sin(angle) * far, z + 0.05, 0.05 * (1 - t / 0.2), BLOOD[1 + i % 4], s.solid);
            }
        }
        for (int i = 0; i < 26; i++) {
            double angle = s.rnd(i, 63, -0.5, 1.2);
            double speed = s.rnd(i, 64, 1.3, 2.6);
            double vx = Math.cos(angle) * speed * (i % 4 == 0 ? -side : side) * 0.75;
            double vy = Math.sin(angle) * speed * 1.1 + 0.6;
            double vz = s.rnd(i, 65, -0.2, 1);
            double size = s.rnd(i, 66, 0.03, 0.085);
            double[] p = toss(s, t, at, vx, vy, vz, 0.01);
            int color = BLOOD[1 + (int) (4 * s.rnd(i, 67))];
            double left = 1 - Scene.ease(t, 0.6, 0.19);
            if (p[3] > 0) {
                // Spread out where it fell.
                double wide = size * (1.4 + 1.2 * Scene.out(p[3], 0, 0.12)) * left;
                s.box(p[0], floor(s) + 0.012 + i * 0.0008, p[2], wide, 0.02, wide * 0.8, angle, 0, 0, color, s.solid);
                continue;
            }
            double[] q = toss(s, Math.max(0, t - 0.035), at, vx, vy, vz, 0.01);
            s.bar(q[0], q[1], q[2], p[0], p[1], p[2], size * left, color, s.solid);
            s.cube(p[0], p[1], p[2], size * 1.25 * left, angle, angle + t * 6, color);
            s.cube(p[0] - size * 0.35, p[1] + size * 0.4, p[2] + size * 0.45, size * 0.4 * left, 0, 0, BLOOD[5]);
        }
    }

    /** A small bolt strikes from above, then charge crawls over the target and jumps to the floor. */
    private static void thunder(Scene s, double t, double[] at) {
        double z = at[2];
        int shape = (int) (t / 0.06);
        if (shape < 2) {
            bolt(s, shape, 0, z + 0.05, 2);
        } else if (shape == 3) {
            // A last thin one hits the shoulder.
            bolt(s, shape, s.width * (s.rnd(0, 70) > 0.5 ? 1 : -1), 0, 1);
        }
        bang(s, t - 0.02, 0, 0.1, z + 0.14, PIXEL * 0.9, 0.4, VOLT[5], VOLT[4], VOLT[3], VOLT[2], VOLT[1]);
        for (int i = 0; i < 10; i++) {
            double own = t - 0.05 - i * 0.04;
            if (own >= 0 && own < 0.11) {
                arc(s, i * 31 + (own > 0.055 ? 500 : 0), s.rnd(i, 70, -1.9, 1.9), s.rnd(i, 71, -0.42, 0.42) * s.height);
            }
        }
        for (int i = 0; i < 14; i++) {
            double angle = i * 2.399963;
            double[] p = toss(s, t, at, Math.cos(angle) * s.rnd(i, 75, 0.8, 2.4), s.rnd(i, 76, 1, 3.4),
                    Math.sin(angle) * 0.7, 0.02);
            double left = (1 - Scene.ease(t, 0.3 + 0.015 * i, 0.12)) * (s.rnd(i + shape * 17, 77) > 0.3 ? 1 : 0.5);
            hot(s, p[0], p[1], p[2], 0.045 * left, t * 9, t * 12, VOLT[1 + i % 3]);
        }
        // Forks of light run over the floor.
        double low = floor(s) + 0.03;
        for (int i = 0; i < 6; i++) {
            double angle = Math.TAU * (i + 0.5 * s.rnd(i, 78)) / 6;
            double x = 0;
            double w = 0;
            for (int part = 0; part < 5; part++) {
                double grown = Scene.out(t, 0.06 + part * 0.025, 0.05);
                double thick = 0.03 * (1 - part * 0.13) * (1 - Scene.ease(t, 0.28 + part * 0.04, 0.12));
                double turn = angle + (part % 2 == 0 ? 1 : -1) * s.rnd(i * 5 + part, 74, 0.35, 0.8);
                double nx = x + Math.cos(turn) * 0.19 * grown;
                double nw = w + Math.sin(turn) * 0.19 * grown;
                if (grown > 0) {
                    s.bar(x, low, w, nx, low, nw, thick, VOLT[4], s.solid);
                    s.bar(x, low, w, nx, low, nw, thick * 3, Colors.fade(VOLT[1], 0.4), s.glow);
                }
                x = nx;
                w = nw;
            }
        }
    }

    /** A short crooked line of charge close to the target's skin. */
    private static void arc(Scene s, int shape, double angle, double y) {
        double far = s.width + 0.08;
        double px = Math.sin(angle) * far;
        double pz = Math.cos(angle) * far;
        double way = shape % 2 == 0 ? 1 : -1;
        for (int part = 1; part <= 5; part++) {
            int k = shape + part;
            angle += s.rnd(k, 72, 0.08, 0.3) * way;
            double out = far + 0.16 * s.rnd(k, 73) * Math.sin(part * 0.6);
            double nx = Math.sin(angle) * out;
            double ny = y + (part % 2 == 0 ? 1 : -1) * s.rnd(k, 74, 0.03, 0.15);
            double nz = Math.cos(angle) * out;
            s.bar(px, y, pz, nx, ny, nz, 0.022, VOLT[4], s.solid);
            s.bar(px, y, pz, nx, ny, nz, 0.075, Colors.fade(VOLT[1], 0.35), s.glow);
            px = nx;
            y = ny;
            pz = nz;
        }
    }

    /** Lightning drawn row by row, so that it steps like pixels do: long slants with short jumps back between them. */
    private static void bolt(Scene s, int shape, double side, double z, int thick) {
        double low = side == 0 ? 0.1 : s.height * 0.25;
        int rows = (int) Math.round((s.height / 2 + 0.85 - low) / PIXEL);
        double way = shape % 2 == 0 ? 1 : -1;
        int before = 0;
        // Built from the bottom, so that every shape ends where the hit landed.
        for (int r = 0; r < rows; r++) {
            double leg = r / 11.0 + 0.55;
            double p = leg % 1;
            double x = way * ((p < 0.76 ? p / 0.76 : (1 - p) / 0.24) - 0.4) * (6 + 5 * s.rnd((int) leg + shape * 13, 79));
            int next = (int) Math.round(x * Math.min(1, r / 6.0));
            int from = Math.min(before, next);
            int cells = Math.abs(before - next) + thick;
            double y = low + (r + 0.5) * PIXEL;
            double middle = side + (from + (cells - thick) / 2.0) * PIXEL;
            s.box(middle, y, z - 0.01, (cells + 2) * PIXEL, PIXEL, 0.02, 0, 0, 0, VOLT[1], s.solid);
            s.box(middle, y, z, cells * PIXEL, PIXEL, 0.03, 0, 0, 0, VOLT[3], s.solid);
            s.box(middle, y, z + 0.01, (cells - 1) * PIXEL, PIXEL, 0.04, 0, 0, 0, VOLT[5], s.solid);
            s.box(middle, y, z, (cells + 5) * PIXEL, PIXEL, 0.05, 0, 0, 0, Colors.fade(VOLT[1], 0.22), s.glow);
            before = next;
        }
    }

    /** Hearts pop out one after the other, beat twice and float up. */
    private static void hearts(Scene s, double t, double[] at) {
        double z = at[2];
        if (t < 0.12) {
            Motes.HEART.draw(s.solid, 0, 0.1, z + 0.1, 0.05 * Scene.pop(t, 0, 0.08) * (1 - Scene.ease(t, 0.08, 0.04)), 0, 0,
                    0, Motes.ROSE);
        }
        for (int i = 0; i < 7; i++) {
            double own = t - 0.03 - i * 0.035;
            if (own < 0) {
                continue;
            }
            double side = i % 2 == 0 ? 1 : -1;
            double[] p = drift(s, own, at, side * (i < 2 ? 2.4 : s.rnd(i, 80, 1.4, 4.2)),
                    (i - 2) * 0.9 + s.rnd(i, 81, -0.4, 0.4), s.rnd(i, 82, -1.2, 0.8), 5.5, 0);
            double beat = 1 + 0.16 * Math.max(0, Math.sin(own * 17)) * Math.exp(-3 * own);
            double size = s.rnd(i, 83, 0.022, 0.036) * Scene.pop(own, 0, 0.16) * beat
                    * (1 - Scene.ease(t, 0.62 + 0.026 * i, 0.12));
            // The later ones appear beside the middle, which has to be free again by then.
            double x = p[0] + (i < 2 ? 0 : side * 0.24) + 0.06 * Math.sin(own * 7 + i);
            Motes.HEART.draw(s.solid, x, p[1] + 0.55 * own * own + 0.15 * own, p[2], size,
                    0.35 * Math.sin(own * 6 + i), 0, -side * 0.2 + 0.12 * Math.sin(own * 7 + i), Motes.ROSE);
        }
        for (int i = 0; i < 10; i++) {
            double angle = i * 2.399963;
            double[] p = drift(s, t, at, Math.cos(angle) * 4, Math.sin(angle) * 3 + 0.6, 0, 6, 0);
            double left = 1 - Scene.ease(t, 0.2 + 0.03 * i, 0.15);
            hot(s, p[0], p[1] + 0.3 * t, p[2], 0.036 * left, 0, 0, Motes.ROSE[3 + i % 2]);
        }
    }

    /** A staff of five lines sweeps around the target and drops its notes. */
    private static void notes(Scene s, double t) {
        double r = s.width + 0.36;
        double head = Scene.out(t, 0, 0.4) * 5.2;
        double tail = Scene.ease(t, 0.22, 0.45) * 5.2;
        int parts = 26;
        for (int i = 0; i < parts; i++) {
            double from = Math.max(tail, 5.2 * i / parts);
            double to = Math.min(head, 5.2 * (i + 1) / parts);
            if (to <= from) {
                continue;
            }
            double a = from - 1.9;
            double b = to - 1.9;
            for (int line = 0; line < 5; line++) {
                double y = 0.02 + line * 0.065;
                double thick = 0.014;
                int color = Colors.mix(TUNES[0], TUNES[4], (double) i / parts);
                s.bar(Math.sin(a) * r, y + staff(from), Math.cos(a) * r, Math.sin(b) * r, y + staff(to), Math.cos(b) * r,
                        thick, Colors.mix(color, Colors.WHITE, 0.5), s.solid);
                if (line % 2 == 0) {
                    s.bar(Math.sin(a) * r, y + staff(from), Math.cos(a) * r, Math.sin(b) * r, y + staff(to), Math.cos(b) * r,
                            thick * 4, Colors.fade(color, 0.3), s.glow);
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            double place = 0.5 + i * 0.86;
            // Each note rides on the front of the staff until its place, then hops off.
            double start = 0.4 * (1 - Math.cbrt(1 - place / 5.2));
            double own = t - start;
            if (own < 0) {
                continue;
            }
            double angle = place - 1.9;
            double out = r + 0.42 * Scene.out(own, 0, 0.5);
            double y = 0.12 + staff(place) + 0.05 * (i % 3) + 1.9 * own - 2.3 * own * own;
            double size = 0.03 * Scene.pop(own, 0, 0.14) * (1 - Scene.ease(t, 0.73 + 0.03 * i, 0.1));
            double sway = 0.3 * Math.sin(own * 10 + i);
            (i % 2 == 0 ? NOTE : NOTES).draw(s.solid, Math.sin(angle) * out, y, Math.cos(angle) * out, size,
                    0.3 * Math.sin(angle), 0, sway, Motes.painted(TUNES[i % TUNES.length]));
        }
    }

    private static double staff(double along) {
        return 0.1 * Math.sin(along * 2.1) + 0.05 * along;
    }

    /** A blossom opens, bursts into petals, and they sail down. */
    private static void petals(Scene s, double t, double[] at) {
        double z = at[2];
        if (t < 0.13) {
            Motes.FLOWER.draw(s.solid, 0, 0.1, z + 0.1, PIXEL * Scene.pop(t, 0, 0.1) * (1 - Scene.ease(t, 0.1, 0.03)), 0, 0,
                    5 * t, Motes.BLOSSOM);
        }
        for (int i = 0; i < 28; i++) {
            double own = t - 0.06 * s.rnd(i, 90);
            if (own < 0) {
                continue;
            }
            double angle = i * 2.399963;
            double speed = s.rnd(i, 91, 2, 5.4);
            double[] p = drift(s, own, at, Math.cos(angle) * speed, Math.sin(angle) * speed * 0.8 + 1.1,
                    s.rnd(i, 92, -1, 1.2), 6.5, 0);
            double fall = Math.max(0, own - 0.12);
            double sway = Math.sin(own * 6 + i) * Math.min(1, own * 3);
            double left = Scene.out(own, 0, 0.1) * (1 - Scene.ease(t, 0.7 + 0.011 * i, 0.09));
            Motes.PETAL.draw(s.solid, p[0] + 0.07 * sway, Math.max(floor(s) + 0.03, p[1] - 0.62 * fall - 0.2 * fall * fall),
                    p[2], s.rnd(i, 93, 0.024, 0.036) * left, i + sway, 0.9 + own * (3 + 3 * s.rnd(i, 94)), sway * 0.8 + i,
                    i % 3 == 0 ? Motes.PALE : Motes.BLOSSOM);
        }
        for (int i = 0; i < 2; i++) {
            double own = t - 0.05;
            double[] p = drift(s, own, at, i == 0 ? 3.6 : -3, i == 0 ? 1.6 : 2.8, 0, 6, 1.6);
            Motes.FLOWER.draw(s.solid, p[0], p[1], p[2], 0.022 * Scene.pop(own, 0, 0.15)
                    * (1 - Scene.ease(t, 0.84 + 0.1 * i, 0.12)), 0.5 * Math.sin(own * 5 + i), 0.3, own * (i == 0 ? -4 : 4),
                    Motes.BLOSSOM);
        }
    }

    /** Tongues of fire jump up around the target, tear off and leave embers and smoke. */
    private static void flames(Scene s, double t, double[] at) {
        double z = at[2];
        bang(s, t, 0, 0.05, z + 0.12, PIXEL, 0.4, Motes.FIRE[5], Motes.FIRE[4], Motes.FIRE[3], Motes.FIRE[2], Motes.FIRE[1]);
        for (int i = 0; i < 11; i++) {
            double own = t - 0.02 * (i % 4);
            double life = s.rnd(i, 100, 0.42, 0.66);
            if (own < 0 || own > life) {
                continue;
            }
            double angle = Math.TAU * (i + 0.4 * s.rnd(i, 101)) / 11;
            double r = s.width + 0.16 + 0.3 * Scene.out(own, 0, 0.5);
            double tall = s.rnd(i, 102, 0.6, 1) * Scene.pop(own, 0, 0.13) * (1 - Scene.ease(own, life * 0.55, life * 0.45));
            double lift = floor(s) * (0.35 + 0.4 * s.rnd(i, 103)) + 0.95 * Scene.ease(own, 0.08, life);
            Speck frame = Motes.FLAMES[(int) (own * 16 + i) % 3];
            double size = 0.052 * tall;
            double y = lift + frame.height * size / 2;
            double x = Math.sin(angle) * r;
            double w = Math.cos(angle) * r;
            // Turned halfway to the player, so none is seen edge-on.
            double yaw = Math.sin(angle) * 0.6;
            frame.draw(s.solid, x, y, w, size, yaw, 0, 0, Motes.FIRE);
            s.light(Atlas.Sprite.GLOW, x, y - size * 2, w + 0.01, size * 9, 0, Colors.fade(Motes.FIRE[2], 0.4));
        }
        for (int i = 0; i < 16; i++) {
            double angle = i * 2.399963;
            double life = s.rnd(i, 104, 0.35, 0.75);
            double[] p = drift(s, t, at, Math.cos(angle) * s.rnd(i, 105, 2, 5), s.rnd(i, 106, -1, 4), Math.sin(angle) * 1.2,
                    4.5, -1.4);
            double left = 1 - Math.min(1, t / life);
            hot(s, p[0] + 0.05 * Math.sin(t * 15 + i), p[1], p[2], 0.055 * left, t * 5, 0,
                    Motes.FIRE[left > 0.6 ? 4 : left > 0.3 ? 3 : 1]);
        }
        for (int i = 0; i < 6; i++) {
            double own = t - 0.26 - 0.03 * i;
            double p = Math.clamp(own / 0.36, 0, 1);
            double angle = i * 2.4;
            double size = 0.13 * Math.sin(Math.PI * Math.sqrt(p));
            s.cube(Math.cos(angle) * (0.4 + 0.2 * p), 0.45 + 0.5 * p, Math.sin(angle) * 0.4, size, angle, 0,
                    i % 2 == 0 ? 0xFF3A3238 : 0xFF58505A);
        }
    }

    /** A snowball bursts: lumps, flakes that hang in the air and a frosty print on the floor. */
    private static void snow(Scene s, double t, double[] at) {
        double z = at[2];
        if (t < 0.14) {
            Motes.FLAKE.draw(s.solid, 0, 0.1, z + 0.14, 0.055 * Scene.pop(t, 0, 0.09) * (1 - Scene.ease(t, 0.1, 0.04)), 0, 0,
                    3 * t, Motes.ICE);
        }
        for (int i = 0; i < 20; i++) {
            double angle = i * 2.399963;
            double speed = s.rnd(i, 110, 0.6, 1.9);
            double size = s.rnd(i, 111, 0.05, 0.12);
            double[] p = toss(s, t, at, (i % 2 == 0 ? 1 : -1) * speed, s.rnd(i, 112, -1, 2.6), s.rnd(i, 116, -0.4, 1),
                    size * 0.3);
            double melt = 1 - Scene.ease(t, 0.55, 0.3);
            if (p[3] > 0) {
                double flat = Scene.out(p[3], 0, 0.1);
                s.box(p[0], floor(s) + size * 0.2 * melt, p[2], size * (1 + 0.5 * flat) * melt,
                        size * (1 - 0.6 * flat) * melt, size * (1 + 0.3 * flat) * melt, angle, 0, 0,
                        Motes.FROST[1 + i % 3], s.solid);
            } else {
                s.cube(p[0], p[1], p[2], size, angle + t * 5, t * 7, Motes.FROST[1 + i % 4]);
            }
        }
        for (int i = 0; i < 8; i++) {
            double angle = i * 2.399963 + 0.7;
            double[] p = drift(s, t, at, Math.cos(angle) * s.rnd(i, 113, 2.4, 4.6), Math.sin(angle) * 3 + 1.4,
                    s.rnd(i, 114, -1, 1), 6, 0);
            double size = s.rnd(i, 115, 0.02, 0.032) * Scene.pop(t, 0.02 * i, 0.15)
                    * (1 - Scene.ease(t, 0.6 + 0.03 * i, 0.09));
            Motes.FLAKE.draw(s.solid, p[0] + 0.04 * Math.sin(t * 6 + i), p[1] - 0.45 * t * t, p[2], size,
                    0.4 * Math.sin(t * 4 + i), 0, t * (i % 2 == 0 ? 2 : -2) + i, Motes.ICE);
        }
        for (int i = 0; i < 7; i++) {
            double p = Math.clamp((t - 0.01 * i) / 0.32, 0, 1);
            double angle = i * 2.4;
            double far = 0.15 + 0.45 * Scene.out(p, 0, 1);
            s.cube(Math.cos(angle) * far, 0.12 + Math.sin(angle) * far * 0.8, z, 0.15 * Math.sin(Math.PI * Math.pow(p, 0.4)),
                    angle, p, Motes.FROST[3]);
        }
    }

    /** Arms of ink reach out, let go of their tips and blot the floor. */
    private static void ink(Scene s, double t, double[] at) {
        double z = at[2];
        for (int i = 0; i < 8; i++) {
            double angle = Math.TAU * (i + 0.5 * s.rnd(i, 120)) / 8;
            double far = s.rnd(i, 121, 0.55, 0.95);
            double curl = s.rnd(i, 122, -0.7, 0.7);
            double head = Scene.out(t, 0, 0.2);
            double tail = Scene.ease(t, 0.05, 0.24);
            int beads = 9;
            for (int k = 0; k < beads; k++) {
                double u = (k + 0.5) / beads;
                if (u > head || u < tail) {
                    continue;
                }
                double a = angle + curl * u;
                double drop = 3.2 * Math.pow(Math.max(0, t - 0.1), 2) * (0.4 + u);
                double size = 0.16 * (1 - 0.62 * u) * (1 - 0.7 * tail);
                double x = Math.cos(a) * far * u;
                double y = 0.1 + Math.sin(a) * far * u * 0.85 - drop;
                double w = z + 0.12 * Math.sin(u * Math.PI);
                s.cube(x, y, w, size, 0, 0, INK[(k + i) % 3]);
                if (k % 2 == 0) {
                    s.cube(x - size * 0.22, y + size * 0.25, w + size * 0.42, size * 0.34, 0, 0, INK[k % 4 == 0 ? 5 : 4]);
                }
            }
            // The tip lets go, falls and becomes a blot.
            double own = t - 0.16;
            if (own < 0) {
                continue;
            }
            double a = angle + curl;
            double[] p = toss(s, own, new double[] {Math.cos(a) * far, 0.1 + Math.sin(a) * far * 0.85, z}, Math.cos(a) * 0.5,
                    0.3, 0.1, 0.01);
            double size = s.rnd(i, 123, 0.07, 0.12) * (1 - Scene.ease(t, 0.72, 0.17));
            if (p[3] > 0) {
                double wide = size * (1.2 + 1.8 * Scene.out(p[3], 0, 0.12));
                double y = floor(s) + 0.012 + i * 0.001;
                s.box(p[0], y, p[2], wide, 0.02, wide * 0.7, 0, 0, 0, INK[1 + i % 2], s.solid);
                s.box(p[0], y + 0.0004, p[2], wide * 0.6, 0.02, wide * 1.1, 0, 0, 0, INK[1 + i % 2], s.solid);
                s.box(p[0] - wide * 0.15, y + 0.005, p[2] + wide * 0.1, wide * 0.25, 0.02, wide * 0.12, 0, 0, 0, INK[4],
                        s.solid);
            } else {
                s.box(p[0], p[1], p[2], size * 0.8, size * 1.3, size * 0.8, 0, 0, 0, INK[1], s.solid);
                s.cube(p[0] - size * 0.2, p[1] + size * 0.3, p[2] + size * 0.35, size * 0.3, 0, 0, INK[5]);
            }
        }
        for (int i = 0; i < 14; i++) {
            double angle = i * 2.399963;
            double[] p = toss(s, t, at, Math.cos(angle) * s.rnd(i, 124, 0.7, 2), s.rnd(i, 125, 0.4, 3),
                    Math.sin(angle) * 0.6, 0.015);
            double size = s.rnd(i, 126, 0.025, 0.05) * (1 - Scene.ease(t, 0.6, 0.25));
            s.cube(p[0], p[1], p[2], size, 0, 0, INK[i % 4]);
        }
    }

    /** A tear opens for a moment, pulls pieces in from all around and snaps shut. */
    private static void rift(Scene s, double t, double[] at) {
        double z = at[2];
        double open = Scene.out(t, 0, 0.05) * (1 - Scene.ease(t, 0.09, 0.07));
        if (open > 0) {
            for (int row = -9; row <= 9; row++) {
                double u = row / 9.5;
                double wide = 0.13 * open * Math.pow(1 - u * u, 0.8) * (0.8 + 0.5 * s.rnd(row + 20, 130));
                double x = 0.05 * Math.sin(row * 0.9) + 0.12 * u;
                double y = 0.1 + row * PIXEL;
                double cells = Math.max(1, Math.round(wide / PIXEL * 2)) * PIXEL;
                s.box(x, y, z + 0.1, cells + 2 * PIXEL, PIXEL, 0.02, 0, 0, 0, VOID[3 + Math.floorMod(row, 2)], s.solid);
                s.box(x, y, z + 0.11, cells, PIXEL, 0.03, 0, 0, 0, VOID[row % 4 == 0 ? 1 : 0], s.solid);
            }
            s.light(Atlas.Sprite.GLOW, 0, 0.1, z + 0.14, 0.6, 0, Colors.fade(VOID[3], 0.5 * open));
        }
        double snap = 0.36;
        for (int i = 0; i < 34; i++) {
            // Pieces spiral in around the target, faster the closer they get.
            double own = Math.clamp((t - 0.1 * s.rnd(i, 131)) / (snap - 0.1 * s.rnd(i, 131)), 0, 1);
            if (own <= 0 || own >= 1) {
                continue;
            }
            double in = own * own;
            double angle = i * 2.399963 + 5 * in;
            double r = Scene.lerp(s.width + s.rnd(i, 132, 0.4, 0.75), s.width * 0.8, in);
            double y = Scene.lerp(s.rnd(i, 133, -0.45, 0.6) * s.height, 0.1, in);
            double size = s.rnd(i, 134, 0.04, 0.1) * Math.min(1, own * 6) * (1 - 0.6 * in);
            s.box(Math.sin(angle) * r, y, Math.cos(angle) * r, size * (1 + 2.4 * in), size, size, angle, 0, 0, VOID[i % 4],
                    s.solid);
            if (i % 2 == 0) {
                s.box(Math.sin(angle) * r, y, Math.cos(angle) * r, size * (1.6 + 2.4 * in), size * 1.6, size * 1.6, angle, 0,
                        0, Colors.fade(VOID[3], 0.25), s.glow);
            }
        }
        // Two leaning rings mark the pull.
        for (int k = 0; k < 2; k++) {
            double p = Math.clamp((t - 0.03 - 0.07 * k) / 0.32, 0, 1);
            double out = Math.clamp((t - snap) / 0.36, 0, 1);
            boolean back = t > snap;
            if (!back && (p <= 0 || p >= 1) || back && k == 1 || out >= 1) {
                continue;
            }
            double r = back ? s.width + 0.05 + 0.6 * Scene.out(out, 0, 1) : s.width + 0.6 - 0.5 * p * p;
            double thick = back ? 0.05 * (1 - out) : 0.045 * Math.sin(Math.PI * Math.sqrt(p));
            double lean = back ? 0.12 : k == 0 ? 0.4 : -0.35;
            int parts = 28;
            for (int i = 0; i < parts; i++) {
                if (!back && i % 7 == 6) {
                    continue;
                }
                double a = Math.TAU * i / parts + (back ? 0 : t * 9 * (k == 0 ? 1 : -1));
                double b = a + Math.TAU / parts;
                double y = 0.1;
                s.bar(Math.sin(a) * r, y + Math.sin(a) * r * lean, Math.cos(a) * r, Math.sin(b) * r,
                        y + Math.sin(b) * r * lean, Math.cos(b) * r, thick, VOID[back ? 4 : 2 + i % 3], s.solid);
                s.bar(Math.sin(a) * r, y + Math.sin(a) * r * lean, Math.cos(a) * r, Math.sin(b) * r,
                        y + Math.sin(b) * r * lean, Math.cos(b) * r, thick * 2.6, Colors.fade(VOID[3], 0.28), s.glow);
            }
        }
        for (int i = 0; i < 16; i++) {
            double own = t - snap;
            double life = s.rnd(i, 135, 0.2, 0.42);
            if (own < 0 || own > life) {
                continue;
            }
            double angle = i * 2.399963;
            double[] p = drift(s, own, new double[] {Math.sin(angle) * s.width, 0.1, Math.cos(angle) * s.width},
                    Math.sin(angle) * 3.4, s.rnd(i, 136, -2, 3.4), Math.cos(angle) * 3.4, 6, 1);
            hot(s, p[0], p[1], p[2], 0.06 * (1 - own / life), own * 8, own * 6, VOID[3 + i % 3]);
        }
    }

    /** Small ghosts slip out of the target and wind upwards. */
    private static void souls(Scene s, double t, double[] at) {
        double z = at[2];
        bang(s, t, 0, 0.1, z + 0.1, PIXEL * 0.8, Math.PI / 4, SOUL[5], SOUL[4], SOUL[3], SOUL[2], SOUL[1]);
        for (int i = 0; i < 4; i++) {
            double own = t - 0.02 - i * 0.05;
            if (own < 0) {
                continue;
            }
            double side = i % 2 == 0 ? 1 : -1;
            double out = Scene.out(own, 0, 0.45);
            double x = side * (0.12 + (s.width + s.rnd(i, 140, 0.05, 0.42)) * out) + 0.07 * Math.sin(own * 8 + i * 2);
            double y = s.rnd(i, 141, -0.35, 0.1) + 1.15 * own * (0.6 + 0.4 * s.rnd(i, 142));
            double w = z + s.rnd(i, 143, -0.5, 0.15) * out;
            double gone = Scene.ease(t, 0.72 + 0.03 * i, 0.16);
            double size = s.rnd(i, 144, 0.03, 0.044) * Scene.pop(own, 0, 0.18) * (1 - gone);
            double lean = 0.25 * Math.cos(own * 8 + i * 2);
            GHOST.draw(s.solid, x, y, w, size, 0.3 * lean, 0, -lean * 0.8, SOUL);
            s.light(Atlas.Sprite.GLOW, x, y, w - 0.05, size * 10, 0, Colors.fade(SOUL[3], 0.35));
            for (int k = 1; k <= 4; k++) {
                double late = own - k * 0.055;
                if (late < 0.05) {
                    break;
                }
                double o = Scene.out(late, 0, 0.45);
                hot(s, side * (0.12 + (s.width + s.rnd(i, 140, 0.05, 0.42)) * o) + 0.07 * Math.sin(late * 8 + i * 2),
                        s.rnd(i, 141, -0.35, 0.1) + 1.15 * late * (0.6 + 0.4 * s.rnd(i, 142)) - size * 5, w,
                        (0.05 - 0.009 * k) * (1 - gone), 0, 0, SOUL[Math.max(1, 4 - k)]);
            }
        }
        for (int i = 0; i < 14; i++) {
            double life = s.rnd(i, 145, 0.35, 0.8);
            double angle = i * 2.399963;
            double[] p = drift(s, t, at, Math.cos(angle) * 3, Math.sin(angle) * 2, s.rnd(i, 146, -1, 1), 5, -1.6);
            hot(s, p[0], p[1], p[2], 0.045 * (1 - Math.min(1, t / life)), 0, 0, SOUL[2 + i % 3]);
        }
    }

    /** Coins fly up, flip in the air, bounce and glint. */
    private static void coins(Scene s, double t, double[] at) {
        double z = at[2];
        bang(s, t, 0, 0.1, z + 0.1, PIXEL * 0.9, 0, GOLD[5], GOLD[4], GOLD[3], GOLD[2], GOLD[1]);
        for (int i = 0; i < 9; i++) {
            double[] p = toss(s, t, at, 0, s.rnd(i, 152, 1.9, 4), s.rnd(i, 153, -0.3, 0.8), 0.045);
            // To the sides at once, so the middle of the screen is free again.
            p[0] = (i % 2 == 0 ? 1 : -1) * s.rnd(i, 151, 0.36, 0.95) * (1 - Math.exp(-9 * t));
            double size = s.rnd(i, 154, 0.021, 0.028) * Scene.out(t, 0, 0.08) * (1 - Scene.ease(t, 0.8 + 0.01 * i, 0.09));
            double calm = Scene.ease(p[3], 0.05, 0.16);
            double flip = t * (9 + 5 * s.rnd(i, 155)) + i;
            // In the air it turns around its upright axis, on the floor it falls flat.
            COIN.draw(s.solid, p[0], Scene.lerp(p[1] + size * 3, floor(s) + 0.03, calm), p[2], size, flip * (1 - calm),
                    -Math.PI / 2 * calm, 0.3 * i, GOLD);
            double shine = Math.sin(Math.PI * Math.clamp((t - 0.12 - 0.07 * i) / 0.2, 0, 1));
            Motes.GLINT.draw(s.solid, p[0] + 0.05, p[1] + 0.12, p[2] + 0.08, 0.022 * shine, 0, 0, 0, GOLD[5], GOLD[4],
                    GOLD[3]);
        }
        for (int i = 0; i < 10; i++) {
            double angle = i * 2.399963;
            double[] p = drift(s, t, at, Math.cos(angle) * 4, Math.sin(angle) * 3, 0.5, 7, 3);
            hot(s, p[0], p[1], p[2], 0.035 * (1 - Scene.ease(t, 0.12, 0.25)), 0, 0, GOLD[3 + i % 2]);
        }
    }

    /** A shout in a jagged bubble next to the target, with small lines where it was hit. */
    private static void comic(Scene s, double t, double[] at) {
        double z = at[2];
        if (t < 0.16) {
            for (int i = 0; i < 10; i++) {
                double angle = Math.TAU * (i + 0.5) / 10;
                double far = (i % 2 == 0 ? 0.62 : 0.44) * Scene.out(t, 0, 0.1);
                double near = far * (0.45 + 0.55 * Scene.ease(t, 0.05, 0.11));
                double cos = Math.cos(angle);
                double sin = Math.sin(angle);
                s.bar(cos * near, 0.08 + sin * near, z + 0.05, cos * far, 0.08 + sin * far, z + 0.05, 0.075, COMIC[0],
                        s.solid);
                s.bar(cos * near, 0.08 + sin * near, z + 0.08, cos * far * 0.97, 0.08 + sin * far * 0.97, z + 0.08, 0.036,
                        COMIC[i % 2 == 0 ? 4 : 3], s.solid);
            }
        }
        double side = s.rnd(0, 160) > 0.5 ? 1 : -1;
        double jump = Scene.pop(t, 0, 0.12);
        double gone = Scene.ease(t, 0.52, 0.16);
        // It rattles at first and then stands still.
        double shake = 0.02 * Math.sin(t * 70) * (1 - Scene.ease(t, 0.1, 0.2));
        double x = side * Scene.lerp(0.1, s.width + 0.34, Scene.out(t, 0, 0.09)) + shake;
        double y = Scene.lerp(0.15, s.height * 0.32 + 0.16, Scene.out(t, 0, 0.09)) + 0.06 * t;
        WORDS[(int) (s.rnd(1, 160) * WORDS.length)].draw(s.solid, x, y, z + 0.06, 0.027 * jump * (1 - gone), -side * 0.12, 0,
                -side * 0.1 + shake * 3 + side * gone * 0.8, COMIC);
        for (int i = 0; i < 5; i++) {
            double angle = s.rnd(i, 161, 0.1, 1);
            double way = i % 2 == 0 ? -side : side;
            double[] p = drift(s, t, at, way * Math.cos(angle) * 4.2, Math.sin(angle) * 3, 0.5, 5, 5);
            Motes.STAR.draw(s.solid, p[0], p[1], p[2], 0.018 * Scene.pop(t, 0, 0.12)
                    * (1 - Scene.ease(t, 0.36 + 0.04 * i, 0.12)), 0, 0, t * 8 + i, COMIC[0], COMIC[1], COMIC[2], COMIC[3],
                    COMIC[4], Colors.WHITE);
        }
    }

    /** Puts a word of thick letters into a jagged star with printed dots. */
    private static Speck shout(String... word) {
        int w = 37;
        int h = 23;
        int left = (w - word[0].length()) / 2;
        int top = (h - word.length) / 2;
        String[] rows = new String[h];
        for (int y = 0; y < h; y++) {
            StringBuilder line = new StringBuilder();
            for (int x = 0; x < w; x++) {
                double dx = (x + 0.5 - w / 2.0) / (w / 2.0);
                double dy = (y + 0.5 - h / 2.0) / (h / 2.0);
                double turn = (Math.atan2(dy, dx) / Math.TAU + 1) * 13 % 13;
                double spike = Math.abs(turn % 1 * 2 - 1);
                double rim = 0.66 + (0.2 + 0.14 * Noise.at((int) Math.round(turn) % 13, 162)) * spike;
                double d = Math.hypot(dx, dy) / rim;
                boolean dot = (x + y * 2) % 4 == 0;
                int tone = d > 1 ? -1 : d > 0.9 ? 1 : d > 0.78 ? 2 : d > 0.6 || dot && d > 0.4 ? 3 : 4;
                boolean ink = letter(word, x - left, y - top);
                boolean shade = letter(word, x - left - 1, y - top - 1);
                line.append(ink ? "5" : shade ? "0" : tone < 0 ? "." : String.valueOf(tone));
            }
            rows[y] = line.toString();
        }
        return Speck.outlined(1.5, 0, rows);
    }

    private static boolean letter(String[] word, int x, int y) {
        return y >= 0 && y < word.length && x >= 0 && x < word[y].length() && word[y].charAt(x) == '1';
    }

    /** Crystal shoots out of the place that was hit and breaks into splinters. */
    private static void shards(Scene s, double t, double[] at) {
        double z = at[2];
        int[] c = glass(s.color);
        int[] light = tones(s.color);
        int[] shine = new int[c.length];
        Arrays.fill(shine, Colors.fade(s.color, 0.2));
        if (t < 0.15) {
            for (int i = 0; i < 9; i++) {
                double angle = Math.TAU * (i + 0.6 * s.rnd(i, 170)) / 9;
                double far = s.rnd(i, 171, 0.35, 0.72) * Scene.out(t, 0, 0.07);
                double thin = 1 - Scene.ease(t, 0.1, 0.05);
                // Three steps, each thinner, make a point.
                for (int part = 0; part < 3; part++) {
                    double from = 0.06 + far * part / 3;
                    double to = 0.06 + far * (part + 1) / 3;
                    s.bar(Math.cos(angle) * from, 0.1 + Math.sin(angle) * from, z + from * 0.3, Math.cos(angle) * to,
                            0.1 + Math.sin(angle) * to, z + to * 0.3, 0.1 * (1 - part * 0.3) * thin,
                            c[2 + part + (i % 2 == 0 ? 0 : -1)], s.solid);
                }
            }
        }
        bang(s, t - 0.05, 0, 0.1, z + 0.25, PIXEL * 0.8, Math.PI / 4, light);
        for (int i = 0; i < 16; i++) {
            double own = t - 0.07;
            if (own < 0) {
                break;
            }
            double angle = i * 2.399963;
            double start = 0.12 + 0.3 * s.rnd(i, 172);
            double speed = s.rnd(i, 173, 0.6, 1.5);
            double[] p = toss(s, own, new double[] {Math.cos(angle) * start, 0.1 + Math.sin(angle) * start, z + 0.05},
                    Math.cos(angle) * speed, Math.sin(angle) * speed + 1.2, s.rnd(i, 174, 0, 0.9), 0.03);
            double size = s.rnd(i, 175, 0.02, 0.032) * (1 - Scene.ease(t, 0.55 + 0.01 * i, 0.09));
            double spin = Math.min(own, own - Math.max(0, p[3]));
            double pitch = spin * 7 * (s.rnd(i, 176) - 0.3);
            SPLINTERS[i % 3].draw(s.solid, p[0], p[1], p[2], size, i + spin * 8, pitch, i + spin * 5, c);
            SPLINTERS[i % 3].draw(s.glow, p[0], p[1], p[2], size * 1.08, i + spin * 8, pitch, i + spin * 5, shine);
        }
        glints(s, t, 12, 0.55, light);
    }

    /** Rings of sound run through the target, one behind the other, and spread around it. */
    private static void sonic(Scene s, double t, double[] at) {
        double z = at[2];
        for (int k = 0; k < 4; k++) {
            double own = t - k * 0.075;
            double life = 0.38;
            if (own < 0 || own > life) {
                continue;
            }
            double p = own / life;
            double r = Scene.lerp(0.12, s.width + 0.62 - 0.07 * k, Scene.out(p, 0, 1));
            double w = z + 0.25 - 0.3 * k - 0.35 * p;
            double thick = 0.075 * (1 - p) * (k == 0 ? 1 : 0.8) + 0.008;
            int parts = 28;
            for (int i = 0; i < parts; i++) {
                double a = Math.TAU * i / parts;
                double b = Math.TAU * (i + 0.86) / parts;
                // The ring trembles like a struck glass.
                double q = r * (1 + 0.035 * Math.sin(a * 7 + t * 60) * (1 - p));
                double y0 = 0.05 + Math.sin(a) * q * 1.12;
                double y1 = 0.05 + Math.sin(b) * q * 1.12;
                int tone = p < 0.25 ? 4 : p < 0.55 ? 3 : 2;
                s.bar(Math.cos(a) * q, y0, w, Math.cos(b) * q, y1, w, thick, SOUND[tone - i % 2], s.solid);
                s.bar(Math.cos(a) * q, y0, w - 0.02, Math.cos(b) * q, y1, w - 0.02, thick * 2.4,
                        Colors.fade(SOUND[2], 0.3 * (1 - p)), s.glow);
            }
        }
        // Short lines are pushed outwards by the wave.
        for (int i = 0; i < 18; i++) {
            double angle = Math.TAU * (i + 0.6 * s.rnd(i, 163)) / 18;
            double own = Math.clamp((t - s.rnd(i, 164, 0.05, 0.24)) / 0.3, 0, 1);
            double near = s.width + 0.1 + 0.55 * Scene.out(own, 0, 1);
            double length = s.rnd(i, 165, 0.06, 0.16) * Math.sin(Math.PI * own);
            double w = 0.1 - 0.3 * s.rnd(i, 166);
            s.bar(Math.cos(angle) * near, 0.1 + Math.sin(angle) * near, w, Math.cos(angle) * (near + length),
                    0.1 + Math.sin(angle) * (near + length), w, 0.03 * (1 - own), SOUND[2 + i % 3], s.solid);
        }
    }

    /** The picture itself breaks: squares on a grid light up in a growing diamond, and some fall out. */
    private static void pixels(Scene s, double t, double[] at) {
        double z = at[2];
        int[] c = Motes.painted(s.color);
        double cell = 0.105;
        for (int gy = -9; gy <= 9; gy++) {
            for (int gx = -9; gx <= 9; gx++) {
                int far = Math.abs(gx) + Math.abs(gy);
                int id = (gy + 9) * 19 + gx + 9;
                if (far > 9 || s.rnd(id, 180) < 0.2 + far * 0.055) {
                    continue;
                }
                double own = (t - Math.max(0, far - 2) * 0.028) / 0.17;
                if (own < 0 || own >= 1) {
                    continue;
                }
                // Four sizes instead of a smooth change, like frames of a sprite.
                double size = cell * (own < 0.2 ? 0.55 : own < 0.5 ? 0.94 : own < 0.75 ? 0.6 : 0.3);
                int tone = Math.clamp(5 - far / 2 + (int) (s.rnd(id, 181) * 3) - 1, 1, 5);
                double x = gx * cell;
                double y = 0.1 + gy * cell;
                double w = z + 0.04 * (1 - far / 9.0) + own * 0.12;
                s.box(x, y, w, size, size, size * 0.5, 0, 0, 0, c[tone], s.solid);
                if (tone > 2) {
                    s.box(x, y, w, size * 1.5, size * 1.5, size * 0.5, 0, 0, 0, Colors.fade(c[3], 0.22), s.glow);
                }
            }
        }
        for (int i = 0; i < 20; i++) {
            double start = s.rnd(i, 182, 0.04, 0.18);
            double angle = i * 2.399963;
            double far = start * 3.4;
            double own = t - start;
            if (own < 0) {
                continue;
            }
            double[] p = toss(s, own, new double[] {Math.cos(angle) * far, 0.1 + Math.sin(angle) * far, z},
                    Math.cos(angle) * 0.9, s.rnd(i, 183, 0.4, 2.2), 0.4, 0.04);
            // Places jump from cell to cell of the same grid, only finer.
            double step = cell / 3;
            double size = s.rnd(i, 184) > 0.5 ? cell * 0.66 : cell * 0.4;
            size *= Math.ceil(4 * (1 - Scene.ease(t, 0.48 + 0.01 * i, 0.12))) / 4;
            s.cube(Math.round(p[0] / step) * step, Math.max(floor(s) + size / 2, Math.round(p[1] / step) * step),
                    Math.round(p[2] / step) * step, size, 0, 0, c[1 + i % 5]);
        }
    }
}
