package com.vinixy.vista.core;

import static com.vinixy.vista.core.NewKills.GOLDEN;
import static com.vinixy.vista.core.NewKills.QUARTER;
import static com.vinixy.vista.core.NewKills.front;
import static com.vinixy.vista.core.NewKills.puffs;
import static com.vinixy.vista.core.RenewedModels.CANE;
import static com.vinixy.vista.core.Scene.ease;
import static com.vinixy.vista.core.Scene.lerp;
import static com.vinixy.vista.core.Scene.out;
import static com.vinixy.vista.core.Scene.pop;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.PixelModel.Place;
import java.util.List;

/** Kill effects that grow or fly: the great rose, the butterfly that breaks into many and the bat made of bats. */
final class RenewedNature {
    private RenewedNature() {
    }

    // ---- roses

    private static final int CLIMBERS = 8;
    private static final int CANES = 17;
    private static final int KNOTS = 12;
    private static final double BLOOM = 1.12;
    private static final double WITHER = 2.75;
    private static final double TOP = 2.2;
    /** For each ring of petals: how many, how far it leans when it is open, where its feet are. */
    private static final int[] MANY = {3, 4, 5, 6, 7};
    private static final double[] LEAN = {0.16, 0.5, 0.86, 1.2, 1.52};
    private static final double[] FOOT = {0.5, 1.3, 2, 2.6, 3};
    private static final double[] LIFT = {3, 2.2, 1.4, 0.6, 0};

    static void rosesCues(List<Cue> c) {
        c.add(new Cue(0, "block.vine.place", 0.8, 0.7));
        c.add(new Cue(0.3, "block.azalea.place", 0.7, 0.8));
        c.add(new Cue(0.7, "block.vine.step", 0.7, 0.8));
        c.add(new Cue(BLOOM, "block.spore_blossom.place", 0.8, 0.9));
        c.add(new Cue(BLOOM + 0.2, "block.amethyst_block.chime", 0.6, 1.1));
        c.add(new Cue(2.3, "block.cherry_leaves.fall", 0.7, 0.9));
        c.add(new Cue(WITHER, "block.azalea_leaves.break", 0.6, 0.6));
    }

    /** Thorny canes knot themselves into a bush, on top of which one great rose opens, sheds its petals and withers. */
    static void roses(Scene s, double t) {
        double dry = ease(t, WITHER - 0.2, 0.5);
        double[][] room = {new double[3], new double[3], new double[12], new double[12]};
        for (int i = 0; i < CANES; i++) {
            cane(s, t, i, dry, room);
        }
        bloom(s, t);
        // Pollen and a wreath of loose petals mark the moment it opens.
        double own = t - BLOOM - 0.1;
        s.flash(own, 0, TOP, 0, 1.5, 0.4, 0xFFFF7A8E);
        for (int i = 0; i < 46 && own > 0; i++) {
            double life = 0.9 + 0.7 * s.rnd(i, 930);
            double p = own / life;
            if (p >= 1) {
                continue;
            }
            double turn = i * GOLDEN;
            double r = 0.4 + (1 + 0.6 * s.rnd(i, 931)) * out(p, 0, 1);
            double y = TOP - 0.1 + 0.7 * out(p, 0, 0.5) * s.rnd(i, 932) - 1.7 * p * p;
            double angle = turn + p * 1.6;
            if (i % 2 == 0) {
                double size = 0.045 * (1 - ease(p, 0.7, 0.3));
                RenewedModels.FALLEN.draw(s.solid, Place.at(Math.cos(angle) * r, y, Math.sin(angle) * r, turn + p * 5, p * 6 + i,
                        p * 3, size));
            } else {
                double size = 0.05 * (1 - p);
                s.box(Math.cos(angle) * r, y + 0.4 * p, Math.sin(angle) * r, size, size, size, turn, p * 4, 0, 0xFFFFD35A,
                        i % 4 == 1 ? s.glow : s.solid);
            }
        }
    }

    /** A place on a cane, u from its root to its tip. The first ones climb to the bloom, the others bow outwards. */
    private static void along(Scene s, int i, double u, double[] at) {
        double a;
        double r;
        if (i < CLIMBERS) {
            a = Math.TAU * i / CLIMBERS + 0.5 * s.rnd(i, 940) + (i % 2 == 0 ? 2.5 : -2.1) * u;
            r = lerp(1.02, 0.1, ease(u, 0, 1)) + 0.13 * Math.sin(u * 8 + i * 2) * (1 - u);
            at[1] = (TOP - 0.12) * u * Math.sqrt(Math.sqrt(u));
        } else {
            a = Math.TAU * (i + 0.5 * s.rnd(i, 940)) / (CANES - CLIMBERS) + (i % 2 == 0 ? 0.9 : -0.9) * u;
            r = 0.25 + (1 + 0.45 * s.rnd(i, 941)) * u;
            at[1] = (1.05 + 0.75 * s.rnd(i, 942)) * Math.sin(Math.PI * Math.sqrt(u) * Math.sqrt(Math.sqrt(u)) * 0.78);
        }
        at[0] = Math.cos(a) * r;
        at[2] = Math.sin(a) * r;
    }

    private static void cane(Scene s, double t, int i, double dry, double[][] room) {
        double start = 0.02 * i + (i < CLIMBERS ? 0 : 0.16);
        double grown = out(t, start, 0.95) * (1 - ease(t, WITHER + 0.02 * (i % 5), 0.62));
        if (grown <= 0.01) {
            return;
        }
        double[] a = room[0];
        double[] b = room[1];
        double[] low = room[2];
        double[] high = room[3];
        double root = i < CLIMBERS ? 0.15 : 0.11;
        double part = grown / KNOTS;
        double young = Math.min(1, grown * 2.5);
        along(s, i, 0, a);
        for (int k = 0; k < KNOTS; k++) {
            along(s, i, part * (k + 1), b);
            double left = 1 - (double) k / KNOTS;
            double w = (0.035 + root * left * 0.75) * young;
            if (k == 0) {
                RenewedModels.around(a, b[0] - a[0], b[1] - a[1], b[2] - a[2], w * 1.1, low);
            }
            RenewedModels.around(b, b[0] - a[0], b[1] - a[1], b[2] - a[2], k == KNOTS - 1 ? w * 0.3 : w * 0.94, high);
            int argb = Colors.mix(CANE[2 + (i + k) % 2 + (k > 8 ? 1 : 0)], 0xFF5A3A26, dry);
            RenewedModels.tube(s, low, high, argb);
            double turn = i * 2.3 + k * GOLDEN;
            thorn(s, a, b, turn, w, 0.085 + 0.07 * left, Colors.mix(0xFFC98A6A, 0xFF5A3A26, dry * 0.7));
            if ((k + i) % 3 == 0 && k > 0) {
                double unfold = pop(t, start + 0.18 + 0.055 * k, 0.3) * (1 - ease(t, WITHER + 0.03 * k, 0.4));
                double size = 0.062 * unfold * (0.8 + 0.5 * s.rnd(i * 20 + k, 943));
                if (size > 0.002) {
                    RenewedModels.LEAF.draw(s.solid, Place.at(b[0], b[1], b[2], turn, 0.9 + 0.35 * Math.sin(t * 2 + k + i),
                            0.3 * Math.sin(t * 2.6 + i), size), null,
                            dry == 0 ? null : (own, x, y, z) -> Colors.mix(own, 0xFF6B4A2A, dry * 0.8));
                }
            }
            System.arraycopy(b, 0, a, 0, 3);
            System.arraycopy(high, 0, low, 0, 12);
        }
        if (i >= CLIMBERS) {
            double open = pop(t, 0.82 + 0.05 * (i - CLIMBERS), 0.35) * (1 - ease(t, WITHER - 0.05 + 0.03 * i, 0.3));
            if (open > 0.02) {
                double turn = Math.atan2(b[0], b[2]);
                RenewedModels.ROSELET.draw(s.solid, Place.at(b[0], b[1] - 0.03, b[2], turn, 0.55 + 0.1 * Math.sin(t * 2.3 + i), 0,
                        0.058 * open));
            }
        }
    }

    private static final double HALF = Math.sqrt(3) / 2;
    /** The three corners of the foot of a thorn and the first one again, each with its cosine and sine. */
    private static final double[] THIRDS = {1, 0, -0.5, HALF, -0.5, -HALF, 1, 0};

    /** A pyramid that stands off the side of a cane. */
    private static void thorn(Scene s, double[] a, double[] b, double turn, double w, double length, int argb) {
        double dx = b[0] - a[0];
        double dy = b[1] - a[1];
        double dz = b[2] - a[2];
        double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (far < 0.02) {
            return;
        }
        double c = Math.cos(turn);
        double n = Math.sin(turn);
        double foot = w * 0.3;
        double tx = b[0] + c * (w * 0.4 + length) - dx / far * length * 0.35;
        double ty = b[1] - dy / far * length * 0.35 + length * 0.1;
        double tz = b[2] + n * (w * 0.4 + length) - dz / far * length * 0.35;
        double x = b[0] + c * w * 0.35;
        double z = b[2] + n * w * 0.35;
        Brush brush = s.solid;
        for (int side = 0; side < 3; side++) {
            double pc = THIRDS[side * 2];
            double ps = THIRDS[side * 2 + 1];
            double qc = THIRDS[side * 2 + 2];
            double qs = THIRDS[side * 2 + 3];
            brush.point(brush.plain, x - n * pc * foot, b[1] + ps * foot, z + c * pc * foot, 0.5, 0.5,
                    argb);
            brush.point(brush.plain, x - n * qc * foot, b[1] + qs * foot, z + c * qc * foot, 0.5, 0.5,
                    argb);
            brush.point(brush.plain, tx, ty, tz, 0.5, 0.5, argb);
            brush.point(brush.plain, tx, ty, tz, 0.5, 0.5, argb);
        }
    }

    /** The great rose. It looks up at first and bows to the player while its rings of petals fold out one by one. */
    private static void bloom(Scene s, double t) {
        double size = 0.074 * pop(t, 0.72, 0.42);
        if (size < 0.002) {
            return;
        }
        double facing = front(s);
        double bow = 0.35 + 0.6 * ease(t, BLOOM - 0.1, 0.6);
        double breath = 1 + 0.03 * Math.sin(t * 3.4);
        double sink = 0.5 * ease(t, WITHER + 0.2, 0.5);
        Place at = Place.at(0, TOP - sink, 0, facing + 0.05 * Math.sin(t * 1.7), bow, 0.05 * Math.sin(t * 2.1), size);
        double green = 1 - ease(t, WITHER + 0.1, 0.45);
        for (int k = 0; k < 5 && green > 0.02; k++) {
            RenewedModels.LEAF.draw(s.solid, at.with(Place.at(0, 0, 0, Math.TAU * k / 5 + 0.3, 0, 0, 1))
                    .with(Place.at(0, -0.5, 1.5, 0, 1.75, 0, 1.7 * green)));
        }
        for (int ring = 0; ring < MANY.length; ring++) {
            double open = out(t, BLOOM + 0.07 * (MANY.length - 1 - ring), 0.62);
            for (int k = 0; k < MANY[ring]; k++) {
                int id = ring * 10 + k;
                double go = t - (2.32 + 0.13 * (MANY.length - 1 - ring) + 0.12 * s.rnd(id, 950));
                double around = Math.TAU * (k + 0.5 * (ring % 2)) / MANY[ring] + ring * 0.35 + 0.5 * (1 - open);
                double lean = lerp(0.02 + ring * 0.035, LEAN[ring] * breath, open) + 0.05 * Math.sin(id * 3.1);
                Place foot = Place.at(0, LIFT[ring] * open, 0, around, 0, 0, 1)
                        .with(Place.at(0, 0, FOOT[ring] * (0.45 + 0.55 * open), 0, lean, 0, 0.86 + 0.05 * ring));
                Place own = at.with(foot);
                if (go > 0) {
                    own = loose(s, own, go, id, size * (0.86 + 0.05 * ring));
                    if (own == null) {
                        continue;
                    }
                }
                RenewedModels.PETALS[ring].draw(s.solid, own);
            }
        }
        double dew = ease(t, BLOOM + 0.5, 0.2) * (1 - ease(t, 2.2, 0.2));
        s.light(Sprite.SPARK, at.x(4, 7, 5), at.y(4, 7, 5), at.z(4, 7, 5), 0.3 * dew * (0.6 + 0.4 * Math.sin(t * 9)), 0, 0xFFFFE6EC);
    }

    /** A petal that has let go: the wind turns it over and carries it down around the bush. Null when it is gone. */
    private static Place loose(Scene s, Place from, double t, int id, double size) {
        double left = 1 - ease(t, 0.36 + 0.14 * s.rnd(id, 951), 0.34);
        if (left < 0.02) {
            return null;
        }
        double x = from.x(0, 5, 2);
        double y = from.y(0, 5, 2);
        double z = from.z(0, 5, 2);
        double turn = Math.atan2(z, x) + 1.7 * t * t;
        double r = Math.hypot(x, z) + 1.1 * t;
        double down = Math.max(0.06, y + 0.35 * t - 1.9 * t * t);
        return Place.at(Math.cos(turn) * r, down, Math.sin(turn) * r, id + t * 3, 0.8 + t * 5, 0.6 * Math.sin(t * 7 + id), size * left)
                .with(Place.at(0, -5, -2, 0, 0, 0, 1));
    }

    // ---- butterflies

    private static final double HATCH = 0.46;
    private static final double BREAKS = 1.72;
    private static final double PIXEL = 0.045;

    static void butterfliesCues(List<Cue> c) {
        c.add(new Cue(0, "block.azalea_leaves.place", 0.7, 0.8));
        c.add(new Cue(0.26, "block.azalea_leaves.break", 0.6, 1.4));
        c.add(new Cue(HATCH, "block.amethyst_block.chime", 0.7, 1.1));
        c.add(new Cue(1.02, "entity.ender_dragon.flap", 0.3, 1.6));
        c.add(new Cue(1.5, "entity.ender_dragon.flap", 0.3, 1.8));
        c.add(new Cue(BREAKS + 0.05, "block.amethyst_block.chime", 0.6, 1.6));
        c.add(new Cue(BREAKS + 0.15, "entity.parrot.fly", 0.5, 1.6));
        c.add(new Cue(BREAKS + 0.7, "entity.parrot.fly", 0.4, 1.9));
    }

    /** A shell splits and one great butterfly unfolds. After two slow beats its wings come apart into a flock. */
    static void butterflies(Scene s, double t) {
        shell(s, t);
        s.flash(t - HATCH, 0, 1.2, 0, 1.6, 0.35, 0xFF7CC8FF);
        if (t < HATCH) {
            return;
        }
        double here = 1 - ease(t, BREAKS + 0.4, 0.3);
        if (here > 0.02) {
            Place body = great(s, t);
            RenewedModels.INSECT.draw(s.solid, body.stretched(here, here, here));
            for (int side = -1; side <= 1; side += 2) {
                feeler(s, t, body, side, here);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            Place wing = wing(s, t, side);
            for (int k = 0; k < RenewedModels.WING_PIECES; k++) {
                double x = RenewedModels.PIECE_X[k];
                double y = RenewedModels.PIECE_Y[k];
                // It begins at the tips and runs towards the body.
                double leave = BREAKS + 0.5 * (1 - Math.hypot(x, y) / 36) + 0.12 * s.rnd(k + side * 20, 960);
                double own = t - leave;
                if (own < 0) {
                    RenewedModels.WING[k].draw(s.solid, wing);
                    continue;
                }
                double left = 1 - ease(own, 0, 0.2);
                if (left > 0.02) {
                    Place piece = wing.with(Place.at(x, y, 6 * out(own, 0, 0.2), 0, own * 3, 0, left))
                            .with(Place.at(-x, -y, 0, 0, 0, 0, 1));
                    int glow = Colors.fade(Colors.WHITE, 0.4 * left);
                    RenewedModels.WING[k].draw(s.solid, piece);
                    RenewedModels.WING[k].draw(s.glow, piece, null, (argb, px, py, pz) -> glow);
                }
                small(s, wing(s, leave, side), k, side, own, x, y);
            }
        }
    }

    private static void shell(Scene s, double t) {
        double left = 1 - ease(t, HATCH + 0.22, 0.34);
        if (left <= 0.01) {
            return;
        }
        double size = 0.066 * pop(t, -0.05, 0.22) * left;
        double shake = ease(t, 0.18, 0.26) * (t < HATCH ? 1 : 0);
        double open = out(t, HATCH, 0.4);
        Place at = Place.at(0.03 * shake * Math.sin(t * 75), 0.08 - 0.05 * open, 0, front(s), 0, 0.07 * shake * Math.sin(t * 52), size);
        for (int side = -1; side <= 1; side += 2) {
            double split = 0.35 * shake + 3 * open;
            RenewedModels.SHELL.draw(s.solid, at.with(Place.at(side * split, 0, 0, 0, 0, -side * 1.15 * open, 1)).stretched(side, 1, 1));
        }
        // Light comes through the seam before it gives way.
        double light = shake * (0.6 + 0.4 * Math.sin(t * 40));
        s.box(0, 0.95, 0, 0.09 * light, 1.5 * light, 0.09 * light, front(s), 0, 0, 0xFFBDEBFF, s.glow);
        s.light(Sprite.GLOW, 0, 0.95, 0, 1.1, 0, Colors.fade(0xFF5CB8FF, 0.6 * light));
    }

    private static Place great(Scene s, double t) {
        double open = out(t, HATCH, 0.5);
        double y = 1.05 + 0.72 * open + 0.1 * Math.sin((t - 0.85) * 6.2) + 0.18 * ease(t, 1.1, 0.8);
        return Place.at(0, y, 0, front(s) + 0.12 * Math.sin(t * 1.9), -0.16, 0.05 * Math.sin(t * 2.7), PIXEL * (0.4 + 0.6 * open));
    }

    /** The place of one wing: crumpled at first, then wide open, then two deep beats. */
    private static Place wing(Scene s, double t, int side) {
        double open = pop(t, HATCH + 0.02, 0.5);
        double beat = Math.sin((t - 0.94) * Math.TAU / 0.48);
        double fold = lerp(1.35, 0.32 + 0.62 * Math.max(-0.35, beat) * ease(t, 0.94, 0.1), Math.min(1, open));
        return great(s, t).with(Place.at(side * 1.4, 0, 0.6, -side * fold, 0, side * 0.1 * beat, 1))
                .stretched(side * (0.25 + 0.75 * open), 0.3 + 0.7 * open, 1);
    }

    private static void feeler(Scene s, double t, Place body, int side, double here) {
        double x = side * 0.8;
        double y = 11.5;
        double z = 1;
        for (int k = 0; k < 6; k++) {
            double nx = x + side * (0.5 + 0.2 * k) * here;
            double ny = y + (1.7 - 0.17 * k) * here;
            double nz = z + 0.35 * Math.sin(t * 7 + k * 0.6 + side) * here;
            double w = PIXEL * (k == 5 ? 1.5 : 0.7) * here;
            s.bar(body.x(x, y, z), body.y(x, y, z), body.z(x, y, z), body.x(nx, ny, nz), body.y(nx, ny, nz), body.z(nx, ny, nz), w,
                    k == 5 ? 0xFF7C6FA8 : 0xFF2B2342, s.solid);
            x = nx;
            y = ny;
            z = nz;
        }
    }

    /** What a piece of the wing turns into. It leaves from where the piece was. */
    private static void small(Scene s, Place wing, int k, int side, double own, double x, double y) {
        int id = k + (side > 0 ? 40 : 0);
        double size = (0.03 + 0.012 * s.rnd(id, 961)) * pop(own, 0.02, 0.24) * (1 - ease(own, 0.78 + 0.2 * s.rnd(id, 962), 0.3));
        if (size < 0.002) {
            return;
        }
        double[] at = new double[3];
        double[] next = new double[3];
        flight(s, wing, id, own, x, y, at);
        flight(s, wing, id, own + 0.03, x, y, next);
        double beat = own * (4.4 + 1.6 * s.rnd(id, 963)) * Math.TAU + id;
        double flap = 0.4 + 0.85 * Math.sin(beat);
        Place body = Place.at(at[0], at[1] - 0.04 * Math.sin(beat - 0.6), at[2], Math.atan2(next[0] - at[0], next[2] - at[2]),
                -0.75, 0.3 * Math.sin(own * 5 + id), size);
        PixelModel model = KillModels.WINGS[id % 5 == 0 ? 0 : id % 4 == 1 ? 4 : 1];
        for (int half = -1; half <= 1; half += 2) {
            model.draw(s.solid, body.with(Place.at(half * 0.4, 0, 0, 0, 0, half * flap, 1)).with(Place.at(0, 0, 0, 0, QUARTER, 0, 1))
                    .stretched(half, 1, 1));
        }
        KillModels.BUTTERFLY.draw(s.solid, body.stretched(1.7, 1.7, 1));
        for (int n = 1; n < 5; n++) {
            double before = own - n * 0.05;
            if (before > 0) {
                flight(s, wing, id, before, x, y, next);
                double dust = 0.04 * (1 - n / 6.0) * (1 - ease(own, 0.7, 0.3));
                s.box(next[0], next[1] - 0.03 * n, next[2], dust, dust, dust, n + own * 5, 0.6, 0, n % 2 == 0 ? 0xFF9FE0FF : 0xFFFFFFFF,
                        n % 2 == 0 ? s.glow : s.solid);
            }
        }
    }

    private static void flight(Scene s, Place wing, int id, double own, double x, double y, double[] at) {
        double px = wing.x(x, y, 4);
        double pz = wing.z(x, y, 4);
        double turn = Math.atan2(pz, px) + (id % 2 == 0 ? 0.9 : -0.9) * own * (0.6 + own) + 0.25 * Math.sin(own * 5 + id);
        double r = Math.hypot(px, pz) + 0.75 * own + 0.5 * own * own;
        at[0] = Math.cos(turn) * r;
        at[1] = wing.y(x, y, 4) + (0.35 + 0.75 * s.rnd(id, 964)) * own + 0.1 * Math.sin(own * 8 + id) * Math.min(1, own * 3);
        at[2] = Math.sin(turn) * r;
    }

    // ---- bats

    private static final double WHOLE = 0.98;
    private static final double SCATTER = 1.78;
    private static final double MIDDLE = 1.85;
    /** Skin of the wings in three depths and the fur. */
    private static final int[] SKIN = {0xFF241634, 0xFF3B2150, 0xFF5A2F66, 0xFF85426F};

    static void batsCues(List<Cue> c) {
        c.add(new Cue(0, "entity.breeze.wind_burst", 0.5, 0.6));
        c.add(new Cue(0.05, "entity.bat.takeoff", 0.7, 0.8));
        c.add(new Cue(0.35, "entity.bat.takeoff", 0.5, 1.1));
        c.add(new Cue(WHOLE, "entity.ender_dragon.flap", 0.5, 0.8));
        c.add(new Cue(WHOLE + 0.4, "entity.ender_dragon.flap", 0.5, 0.7));
        c.add(new Cue(SCATTER - 0.2, "entity.bat.death", 0.6, 0.5));
        c.add(new Cue(SCATTER, "entity.bat.takeoff", 0.7, 0.9));
        c.add(new Cue(SCATTER + 0.3, "entity.bat.ambient", 0.4, 1.2));
    }

    /** Bats pour out of the floor in a whirl, fly together as one great bat, which beats its wings twice and bursts. */
    static void bats(Scene s, double t) {
        puffs(s, t, 12, 0.1, 0.8, 0.5, 0.5, 0.7, KillModels.DUSK);
        s.ring(t, 0.03, 0.3, 2.2, 0.5, 0xFF8A4CE0);
        s.flash(t - SCATTER, 0, MIDDLE, 0, 1.9, 0.25, 0xFFB04CFF);
        double[] at = new double[3];
        double[] next = new double[3];
        for (int i = 0; i < RenewedModels.SWARM; i++) {
            double born = 0.42 * i / RenewedModels.SWARM;
            double size = pop(t, born, 0.16) * (1 - ease(t, SCATTER + 0.42 + 0.22 * s.rnd(i, 970), 0.34));
            if (size < 0.02) {
                continue;
            }
            place(s, t, i, at);
            place(s, t + 0.02, i, next);
            double together = ease(t, WHOLE - 0.2, 0.2) * (1 - ease(t, SCATTER, 0.12));
            double yaw = Math.atan2(next[0] - at[0], next[2] - at[2]);
            // In the shape all look at the player, on the way each looks where it flies.
            yaw += Math.IEEEremainder(front(s) - yaw, Math.TAU) * together;
            double rise = Math.clamp((next[1] - at[1]) * 14, -0.6, 0.6) * (1 - together);
            double beat = Math.sin(t * (30 + 12 * s.rnd(i, 971)) + i * 2.4);
            bat(s, at, yaw, -rise, beat, (0.15 + 0.05 * s.rnd(i, 972)) * size * (1 + 0.12 * together), i);
        }
        face(s, t);
    }

    /** How the great bat holds its wings: positive is up. */
    private static double stroke(double t) {
        return 0.05 + 0.55 * Math.cos((t - WHOLE) * Math.TAU / 0.4) * ease(t, WHOLE - 0.1, 0.15);
    }

    private static double lunge(double t) {
        return ease(t, SCATTER - 0.26, 0.24);
    }

    private static void place(Scene s, double t, int i, double[] at) {
        // The whirl: a funnel that gets wider towards the top.
        double own = Math.max(0, t - 0.42 * i / RenewedModels.SWARM);
        double up = 1 - Math.exp(-2.6 * own);
        double wide = (0.2 + 1.25 * up) * (0.65 + 0.5 * s.rnd(i, 973));
        double turn = i * GOLDEN + 7.5 * own;
        double x = Math.cos(turn) * wide;
        double y = 0.1 + 2.7 * up * (0.75 + 0.35 * s.rnd(i, 974));
        double z = Math.sin(turn) * wide;
        double to = ease(t, 0.5 + 0.2 * s.rnd(i, 975), WHOLE - 0.72);
        if (to > 0) {
            shape(s, Math.min(t, SCATTER), i, at);
            double free = t - SCATTER;
            if (free > 0) {
                double fast = (2.1 + 1.8 * s.rnd(i, 976)) * (1 - Math.exp(-2.2 * free)) / 1.6;
                double way = Math.atan2(at[2], at[0]) + (s.rnd(i, 977) - 0.5) * 1.8;
                double curl = way + (i % 2 == 0 ? 1.3 : -1.3) * free;
                at[0] += Math.cos(curl) * fast;
                at[1] += (at[1] - MIDDLE) * fast * 0.5 + (0.5 * s.rnd(i, 978)) * fast + 0.12 * Math.sin(free * 11 + i);
                at[2] += Math.sin(curl) * fast;
                return;
            }
            x = lerp(x, at[0], to);
            y = lerp(y, at[1], to);
            z = lerp(z, at[2], to);
        }
        at[0] = x;
        at[1] = y;
        at[2] = z;
    }

    private static void shape(Scene s, double t, int i, double[] at) {
        double x = RenewedModels.SWARM_X[i];
        double y = RenewedModels.SWARM_Y[i];
        double side = Math.signum(x);
        double arm = Math.max(0, Math.abs(x) - 0.22);
        double lift = stroke(t);
        // The hand follows the arm a little later.
        double hand = Math.max(0, arm - 0.8);
        double bend = stroke(t - 0.07);
        double out = Math.min(arm, 0.8) * Math.cos(lift) + hand * Math.cos(bend);
        double high = Math.min(arm, 0.8) * Math.sin(lift) + hand * Math.sin(bend * 1.25);
        double grow = 1 + 0.14 * lunge(t);
        double px = side * (Math.min(Math.abs(x), 0.22) + out) * grow;
        double py = MIDDLE + (y + high) * grow - 0.12 * lift + 0.02 * Math.sin(t * 9 + i);
        double pz = (0.35 * lunge(t) + 0.12 * (s.rnd(i, 979) - 0.5) - 0.18 * arm * Math.sin(lift) + (Math.abs(x) < 0.4 ? 0.12 : 0)) * grow;
        double facing = front(s);
        at[0] = px * Math.cos(facing) + pz * Math.sin(facing);
        at[1] = py;
        at[2] = pz * Math.cos(facing) - px * Math.sin(facing);
    }

    /** One small bat: a body with ears and two wings of an arm and a hand each. */
    private static void bat(Scene s, double[] p, double yaw, double pitch, double beat, double size, int i) {
        Place at = Place.at(p[0], p[1], p[2], yaw, pitch, 0, size);
        int fur = SKIN[i % 3 == 0 ? 1 : 0];
        int near = SKIN[1 + i % 2];
        int far = SKIN[2 + i % 2];
        s.box(p[0], p[1], p[2], size * 0.42, size * 0.62, size * 0.5, yaw, pitch, 0, fur, s.solid);
        for (int side = -1; side <= 1; side += 2) {
            corner(s, at, side * 0.2, 0.28, 0.1, fur);
            corner(s, at, side * 0.02, 0.3, 0.1, fur);
            corner(s, at, side * 0.2, 0.66, 0.12, fur);
            corner(s, at, side * 0.2, 0.66, 0.12, fur);
            double y = 0.62 * beat;
            double tip = y + 0.55 * Math.sin(beat * 1.6 - 0.7);
            corner(s, at, side * 0.18, 0.3, 0, near);
            corner(s, at, side * 0.95, 0.42 + y, 0, near);
            corner(s, at, side * 0.8, -0.42 + y * 0.7, 0, near);
            corner(s, at, side * 0.18, -0.25, 0, near);
            corner(s, at, side * 0.95, 0.42 + y, 0, far);
            corner(s, at, side * 1.72, 0.2 + tip, 0, far);
            corner(s, at, side * 1.5, -0.44 + tip * 0.8, 0, far);
            corner(s, at, side * 0.98, -0.12 + y * 0.8, 0, far);
        }
    }

    private static void corner(Scene s, Place at, double x, double y, double z, int argb) {
        s.solid.point(s.solid.plain, at.x(x, y, z), at.y(x, y, z), at.z(x, y, z), 0.5, 0.5, argb);
    }

    /** Eyes and fangs light up in the head while the shape holds. */
    private static void face(Scene s, double t) {
        double lit = ease(t, WHOLE - 0.06, 0.16) * (1 - ease(t, SCATTER, 0.08));
        if (lit <= 0.01) {
            return;
        }
        double grow = 1 + 0.14 * lunge(t);
        double y = MIDDLE + 0.68 * grow - 0.12 * stroke(t);
        Place head = Place.at(0, y, 0, front(s), 0, 0, 0.05 * grow);
        double z = 7 + 7 * lunge(t);
        for (int side = -1; side <= 1; side += 2) {
            s.box(head.x(side * 2.7, 0.6, z), head.y(side * 2.7, 0.6, z), head.z(side * 2.7, 0.6, z), 0.13 * lit, 0.075 * lit, 0.03,
                    front(s), 0, side * 0.45, 0xFFFF4A3C, s.solid);
            s.box(head.x(side * 2.5, 0.6, z + 0.6), head.y(side * 2.5, 0.6, z + 0.6), head.z(side * 2.5, 0.6, z + 0.6), 0.05 * lit,
                    0.05 * lit, 0.03, front(s), 0, 0, 0xFFFFE9A0, s.solid);
            s.light(Sprite.GLOW, head.x(side * 2.7, 0.6, z + 1), head.y(side * 2.7, 0.6, z + 1), head.z(side * 2.7, 0.6, z + 1),
                    0.34 * lit, 0, 0xA0FF3020);
            double fang = lit * ease(t, SCATTER - 0.3, 0.12);
            s.box(head.x(side * 1.3, -3.4, z), head.y(side * 1.3, -3.4, z), head.z(side * 1.3, -3.4, z), 0.05 * fang, 0.15 * fang, 0.03,
                    front(s), 0, 0, 0xFFFFF3DC, s.solid);
        }
    }
}
