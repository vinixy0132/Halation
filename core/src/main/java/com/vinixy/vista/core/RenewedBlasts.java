package com.vinixy.vista.core;

import static com.vinixy.vista.core.NewKills.GOLDEN;
import static com.vinixy.vista.core.NewKills.QUARTER;
import static com.vinixy.vista.core.NewKills.figure;
import static com.vinixy.vista.core.NewKills.front;
import static com.vinixy.vista.core.NewKills.tile;
import static com.vinixy.vista.core.NewKills.tones;
import static com.vinixy.vista.core.RenewedModels.BESIDE;
import static com.vinixy.vista.core.RenewedModels.TOP;
import static com.vinixy.vista.core.Scene.ease;
import static com.vinixy.vista.core.Scene.hold;
import static com.vinixy.vista.core.Scene.lerp;
import static com.vinixy.vista.core.Scene.out;
import static com.vinixy.vista.core.Scene.pop;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.KillModels.Figure;
import com.vinixy.vista.core.PixelModel.Place;
import com.vinixy.vista.core.RenewedModels.Mosaic;
import java.util.List;

/** Kill effects that gather into one thing and let go of it: the crown of blood, the galaxy and the last pixel. */
final class RenewedBlasts {
    private RenewedBlasts() {
    }

    // ---- blood

    private static final int[] BLOOD = ClassicBlasts.BLOOD;
    /** What lies under the drop before it falls. */
    private static final int[] SHADE = {BLOOD[0], BLOOD[0], BLOOD[0], BLOOD[1], BLOOD[1], BLOOD[1], BLOOD[2]};
    /** When the great drop lets go and when it hits the floor. */
    private static final double LOOSE = 0.66;
    private static final double SPLASH = 0.92;
    private static final int COLUMNS = 48;
    private static final int ROWS = 6;
    private static final int POINTS = 12;

    static void bloodCues(List<Cue> c) {
        c.add(new Cue(0, "entity.player.attack.sweep", 0.8, 0.7));
        c.add(new Cue(0.06, "entity.player.hurt_sweet_berry_bush", 0.8, 0.8));
        c.add(new Cue(0.3, "entity.warden.heartbeat", 0.6, 1.1));
        c.add(new Cue(SPLASH, "block.honey_block.break", 0.8, 0.5));
        c.add(new Cue(SPLASH, "entity.generic.splash", 0.5, 0.6));
        c.add(new Cue(SPLASH + 1.02, "block.pointed_dripstone.drip_water", 0.7, 0.6));
    }

    /** One cut. What it draws gathers in a great drop, which falls and throws up a crown. */
    static void blood(Scene s, double t) {
        cut(s, t);
        double own = t - SPLASH;
        ClassicBlasts.pool(s, own, 1.5, 1.86);
        if (own < 0) {
            drop(s, t);
            return;
        }
        s.flash(own, 0, 0.3, 0, 1.5, 0.22, 0xFFFF5A4A);
        ripple(s, own, 1.9, 0.62, 0.15);
        crown(s, own);
        jet(s, own - 0.42);
    }

    /** A crescent that sweeps through the body from the upper left and thins out behind its tip. */
    private static void cut(Scene s, double t) {
        if (t > 0.36) {
            return;
        }
        Place at = Place.at(0, 1.05, 0, front(s), 0, -0.6, 1);
        double head = lerp(-1.02, 1.02, out(t, -0.03, 0.15));
        double tail = lerp(-1.1, 1.02, ease(t, 0.07, 0.28));
        int parts = 34;
        for (int i = 0; i < parts; i++) {
            double u = -1 + 2 * (i + 0.5) / parts;
            if (u > head || u < tail) {
                continue;
            }
            double thick = 0.34 * Math.pow(Math.cos(u * QUARTER), 0.8) * (1 - ease(t, 0.12, 0.24));
            double x = u * 1.6;
            double y = 0.62 * (1 - u * u) - 0.3;
            plate(s, at, x, y, 0.42, 0.1, thick + 0.07, BLOOD[0]);
            plate(s, at, x, y, 0.45, 0.1, thick, BLOOD[4]);
            plate(s, at, x, y + thick * 0.24, 0.48, 0.1, thick * 0.42, BLOOD[6]);
            plate(s, at, x, y + thick * 0.38, 0.51, 0.1, thick * 0.16, 0xFFFFEDE6);
        }
    }

    private static void plate(Scene s, Place at, double x, double y, double z, double w, double h, int argb) {
        for (int c = 0; c < 4; c++) {
            double px = c == 1 || c == 2 ? x + w / 2 : x - w / 2;
            double py = c >= 2 ? y + h / 2 : y - h / 2;
            s.solid.point(s.solid.plain, at.x(px, py, z), at.y(px, py, z), at.z(px, py, z), 0.5, 0.5, argb);
        }
    }

    private static void drop(Scene s, double t) {
        double grown = out(t, 0.08, 0.5);
        double fall = Math.max(0, t - LOOSE) / (SPLASH - LOOSE);
        double y = 2.25 + 0.16 * ease(t, 0.3, 0.35) - 2.15 * fall * fall;
        double beat = 0.09 * Math.sin((t - 0.1) * 21) * hold(t, 0.12, 0.1, LOOSE, 0.1);
        double tall = 1 + beat + 0.55 * fall - 0.16 * hold(t, 0.52, 0.12, LOOSE, 0.06);
        double size = 0.088 * grown;
        if (size > 0.002) {
            Place at = Place.at(0, y, 0, front(s), 0, 0, size).stretched(1 / Math.sqrt(tall), tall, 1 / Math.sqrt(tall));
            RenewedModels.DROP.draw(s.solid, at, BLOOD);
            // While it falls the drop draws a tail behind it.
            for (int k = 0; k < 5 && fall > 0; k++) {
                double w = size * (8.6 - k * 1.7) * Math.min(1, 0.4 + fall * 3);
                double step = size * (0.6 + 2.4 * fall) * tall;
                s.box(0, y + size * 4.3 * tall + step * (k + 0.5), 0, w, step * 1.08, w, front(s), 0, 0,
                        BLOOD[k < 2 ? 3 : 4], s.solid);
            }
        }
        // The blood does not fall: it is drawn up along two threads that wind around each other.
        for (int i = 0; i < 74; i++) {
            double start = 0.03 + 0.34 * s.rnd(i, 850);
            double p = (t - start) / (0.2 + 0.12 * s.rnd(i, 851));
            if (p <= 0 || p >= 1) {
                continue;
            }
            double a = i % 2 * Math.PI + p * 4.4 + 0.7 * s.rnd(i, 852);
            double r = (0.25 + 0.75 * s.rnd(i, 853)) * Math.sin(Math.PI * Math.min(1, 0.32 + p * 0.68));
            double from = 0.25 + 1.3 * s.rnd(i, 854);
            double cube = (0.07 + 0.09 * s.rnd(i, 855)) * Math.min(1, p * 5) * (1 - 0.5 * p);
            s.box(Math.cos(a) * r, lerp(from, 2.25, p * p), Math.sin(a) * r, cube, cube * (1 + p), cube, a, 0, 0,
                    BLOOD[2 + i % 4], s.solid);
        }
        NewKills.blot(s, front(s), 0.034 * grown * (0.7 + 0.3 * fall), SHADE);
    }

    /** The wall thrown up around the place of the splash: it flares, tears into points and falls back. */
    private static void crown(Scene s, double t) {
        double rise = 1.38 * Math.sin(Math.PI * Math.pow(Math.min(1, t / 0.82), 0.62));
        double radius = 0.42 + 0.82 * out(t, 0, 0.7);
        double thin = 1 - ease(t, 0.5, 0.32);
        if (t < 0.82) {
            double light = front(s) - 0.7;
            double torn = ease(t, 0.02, 0.24);
            double[] low = new double[12];
            double[] high = new double[12];
            for (int i = 0; i < COLUMNS; i++) {
                double a = Math.TAU * i / COLUMNS;
                double point = Math.pow(0.5 + 0.5 * Math.cos(a * POINTS), 1.6);
                double tall = rise * (1 - torn * 0.46 * (1 - point)) * (0.86 + 0.28 * s.rnd(i * POINTS / COLUMNS, 856));
                double glint = Math.cos(QUARTER - a - light);
                double ca = Math.cos(a);
                double sa = Math.sin(a);
                for (int k = 0; k <= ROWS; k++) {
                    double v = (double) k / ROWS;
                    double r = radius * (0.7 + 0.3 * v + 0.16 * v * v * torn);
                    double wide = Math.PI * r / COLUMNS * (1.06 - 0.36 * torn * Math.max(0, v - 0.5) / 0.5 * (1.2 - point));
                    double thick = (0.09 - 0.045 * v) * thin + 0.01;
                    for (int c = 0; c < 4; c++) {
                        double far = c < 2 ? r + thick : r - thick;
                        double side = c == 0 || c == 3 ? -wide : wide;
                        high[c * 3] = ca * far - sa * side;
                        high[c * 3 + 1] = tall * v;
                        high[c * 3 + 2] = sa * far + ca * side;
                    }
                    if (k > 0) {
                        // Folds run down the sheet, its lip is bright, and wet spots sit where it faces the light.
                        double tone = 0.4 + 0.12 * v + 0.12 * glint + 0.16 * (point - 0.5) + (k == ROWS ? 0.2 : 0);
                        boolean wet = glint > 0.55 && k > 1 && k < 5 && s.rnd(i * 7 + k, 862) > 0.72;
                        int argb = wet ? BLOOD[6] : Pix.tone(BLOOD, Math.min(0.84, tone));
                        // Low down the columns touch, so only the outside and the inside can be seen.
                        for (int c = 0; c < 4; c += k * 2 > ROWS ? 1 : 2) {
                            RenewedModels.wall(s, low, high, c, argb);
                        }
                    }
                    System.arraycopy(high, 0, low, 0, 12);
                }
                for (int c = 0; c < 4; c++) {
                    s.solid.point(s.solid.plain, high[c * 3], high[c * 3 + 1], high[c * 3 + 2], 0.5, 0.5, BLOOD[5]);
                }
            }
        }
        // Each point ends in a bead, which flies on when the wall gives way.
        for (int i = 0; i < POINTS; i++) {
            double a = Math.TAU * i / POINTS;
            double part = 0.3 + 0.08 * s.rnd(i, 857);
            double own = t - part;
            double tip = 0.86 + 0.28 * s.rnd(i, 856);
            double r = radius * 1.16;
            double y = rise * tip + 0.05;
            if (own > 0) {
                double held = Math.sin(Math.PI * Math.pow(part / 0.82, 0.62)) * 1.38 * tip;
                r = 1.16 * (0.42 + 0.82 * out(part, 0, 0.7)) + (1.1 + 0.9 * s.rnd(i, 858)) * own;
                y = held + 0.05 + 1.5 * own - 7 * own * own;
            }
            double size = 0.15 * ease(t, 0.06, 0.16) * (0.8 + 0.5 * s.rnd(i, 859));
            if (y > size * 0.3) {
                s.box(Math.cos(a) * r, y, Math.sin(a) * r, size, size * 1.15, size, -a, 0, own * 3, BLOOD[4], s.solid);
                s.box(Math.cos(a) * r, y + size * 0.42, Math.sin(a) * r, size * 0.5, size * 0.4, size * 0.5, -a, 0, own * 3,
                        BLOOD[6], s.solid);
            } else {
                double left = 1 - ease(t, 1.32 + 0.12 * s.rnd(i, 860), 0.3);
                double land = Math.min(1, (own - 0.3) * 9);
                double spot = 0.3 * left * Math.max(0, land);
                r = Math.min(r, 2.1 + 0.4 * s.rnd(i, 861));
                if (spot > 0.01) {
                    Place flat = Place.at(Math.cos(a) * r, 0.016, Math.sin(a) * r, -a, 0, 0, 1);
                    RenewedModels.box(s, flat, spot * 1.5, 0.02, spot, TOP, BLOOD[2]);
                    RenewedModels.box(s, flat, spot, 0.036, spot * 0.6, TOP, BLOOD[4]);
                }
            }
        }
        s.burst(t, 28, 0, 0.1, 0, 3, 5.4, 0.12, 0.9, s.solid, BLOOD[3], BLOOD[4], BLOOD[2], BLOOD[5]);
    }

    /** The pool springs back in the middle: a column rises, lets one bead go and catches it again. */
    private static void jet(Scene s, double t) {
        double p = t / 0.62;
        if (p > 0 && p < 1) {
            double high = 1.05 * Math.sin(Math.PI * Math.pow(p, 0.75));
            for (int k = 0; k < 7; k++) {
                double v = (k + 0.5) / 7;
                double w = 0.44 * Math.pow(1 - v, 1.5) + 0.1;
                s.box(0, high * v, 0, w, high / 7 * 1.03, w, 0.4 + k * 0.12, 0, 0, BLOOD[Math.min(5, 2 + k / 2)], s.solid);
            }
        }
        double bead = t - 0.12;
        double y = 0.75 + 4 * bead - 7.8 * bead * bead;
        if (bead > 0 && y > 0.05) {
            double size = 0.026 * Math.min(1, bead * 8);
            RenewedModels.DROP.draw(s.solid, Place.at(0, y, 0, front(s), 0, 0, size), BLOOD);
        }
        ripple(s, t - 0.66, 1.1, 0.4, 0.09);
    }

    private static void ripple(Scene s, double t, double far, double life, double high) {
        double left = 1 - t / life;
        if (t <= 0 || left <= 0) {
            return;
        }
        int parts = 30;
        double r = 0.2 + far * out(t, 0, life);
        double thick = 0.16 * left;
        double length = 2 * (r + thick / 2) * Math.tan(Math.PI / parts);
        for (int k = 0; k < parts; k++) {
            double a = Math.TAU * k / parts;
            RenewedModels.box(s, Place.at(Math.cos(a) * r, 0.05, Math.sin(a) * r, -a, 0, 0, 1), thick, high * left, length,
                    BESIDE | TOP, BLOOD[k % 3 == 2 ? 6 : 5 - k % 3]);
        }
    }

    // ---- galaxy

    private static final double IGNITE = 0.42;
    private static final double SHRINK = 2.1;
    private static final double NOVA = 2.52;
    private static final double HEART = 1.85;

    static void galaxyCues(List<Cue> c) {
        c.add(new Cue(0, "block.respawn_anchor.charge", 0.6, 0.6));
        c.add(new Cue(IGNITE, "entity.firework_rocket.large_blast", 0.5, 0.6));
        c.add(new Cue(IGNITE + 0.1, "block.amethyst_block.resonate", 0.8, 0.7));
        c.add(new Cue(1.3, "block.amethyst_block.chime", 0.6, 0.9));
        c.add(new Cue(SHRINK, "block.beacon.deactivate", 0.5, 1.7));
        c.add(new Cue(NOVA, "entity.firework_rocket.large_blast", 0.6, 1.3));
        c.add(new Cue(NOVA + 0.08, "block.amethyst_block.chime", 0.8, 1.6));
    }

    /** Dust falls together and lights up, unwinds into a spiral, and winds up again into a single star. */
    static void galaxy(Scene s, double t) {
        dust(s, t);
        s.flash(t - IGNITE, 0, HEART, 0, 1.7, 0.3, 0xFFFFE2C0);
        double open = out(t, IGNITE, 0.75);
        double shut = ease(t, SHRINK, NOVA - SHRINK);
        double size = open * (1 - 0.93 * shut * shut);
        // The disc leans towards the player, so that its arms can be made out from every side.
        double lean = 0.98 + 0.05 * Math.sin(t * 1.3);
        double tilt = 0.24 * (1 - shut);
        double wound = 1.55 * (1 - open) + 2.2 * shut * shut;
        double spin = 0.95 * (t - IGNITE) + 7 * shut * shut * shut;
        if (t > IGNITE && t < NOVA + 0.02) {
            Place disc = Place.at(0, HEART, 0, front(s), lean, tilt, 1.82 * size);
            disc(s, t, disc, spin, wound, open);
            RenewedModels.BULGE.draw(s.solid, disc.with(Place.at(0, 0.02, 0, -spin, 0, 0, 0.036)));
            s.light(Sprite.GLOW, 0, HEART, 0, 0.95 * size + 0.35 * shut, 0, 0x80FFC890);
            s.glow.ground(Sprite.GLOW, 0, 0.03, 0, 2, 0, Colors.fade(0xFF7A5CFF, 0.4 * size));
        }
        star(s, t - NOVA);
    }

    /** The body turns into a piece of night sky, which is drawn out into a thread and wound up in one point. */
    private static void dust(Scene s, double t) {
        if (t < IGNITE) {
            Mosaic m = RenewedModels.MOSAICS[0];
            Place body = figure(s, 0, 1, 1);
            for (int i = 0; i < m.count; i++) {
                double x = (m.x[i] + 0.5) * m.size - 8;
                double y = (m.y[i] + 0.5) * m.size;
                double z = (m.z[i] + 0.5) * m.size - 4;
                double wx = body.x(x, y, z);
                double wy = body.y(x, y, z);
                double wz = body.z(x, y, z);
                // What is nearest to the point goes first.
                double start = 0.02 + 0.13 * Math.abs(wy - HEART) / HEART + 0.05 * s.rnd(i, 870);
                double p = Math.clamp((t - start) / (IGNITE - start), 0, 1);
                double go = p * p * p;
                double a = Math.atan2(wz, wx) + 7 * go + 1.4 * p;
                double far = Math.hypot(wx, wz) + 0.75 * Math.sin(Math.PI * Math.pow(p, 0.7)) * (0.5 + 0.8 * s.rnd(i, 872));
                double size = 0.112 * (1 - 0.75 * go);
                int tone = s.rnd(i, 873) > 0.9 ? 7 : 1 + (int) (3.4 * s.rnd(i, 874) + 0.6 * p);
                s.box(Math.cos(a) * far * (1 - go), lerp(wy, HEART, go), Math.sin(a) * far * (1 - go), size, size,
                        size * (1 + 1.8 * p), p == 0 ? front(s) : lerp(front(s), -a, Math.min(1, p * 3)), 0, 0,
                        Colors.mix(RenewedModels.SPACE[tone], 0xFFFFE6AE, go), s.solid);
            }
        }
        double heat = hold(t, 0.1, 0.32, IGNITE + 0.04, 0.1);
        s.light(Sprite.GLOW, 0, HEART, 0, 0.35 + 0.35 * heat, 0, Colors.fade(0xFFFFB8A0, heat));
    }

    /** The disc is a grid of squares that stands still while the picture on it turns, the inner part ahead of the outer. */
    private static void disc(Scene s, double t, Place at, double spin, double wound, double open) {
        int n = 24;
        double half = 0.5 / n;
        for (int i = -n; i < n; i++) {
            for (int j = -n; j < n; j++) {
                double x = (i + 0.5) / n;
                double z = (j + 0.5) / n;
                double r = Math.hypot(x, z);
                if (r >= 1) {
                    continue;
                }
                double phase = Math.atan2(z, x) + spin + (3.1 + wound) * Math.log(r + 0.12);
                int ring = (int) (r * RenewedModels.RINGS);
                int turn = Math.floorMod((int) Math.floor(phase / Math.TAU * RenewedModels.TURNS), RenewedModels.TURNS);
                int tone = RenewedModels.SPIRAL[ring * RenewedModels.TURNS + turn];
                if (tone == 0) {
                    continue;
                }
                int argb = RenewedModels.SPACE[tone];
                flat(s.solid, at, x, z, half, 0, argb);
                if (tone > 5) {
                    double blink = 0.75 + 0.25 * Math.sin(t * 8 + i * 5 + j * 11);
                    flat(s.glow, at, x, z, half * (tone == 7 || tone == 8 ? 1.9 : 1.2), 0.012, Colors.fade(argb, 0.36 * blink));
                }
            }
        }
        // Clusters that stand out of the disc and turn with it.
        for (int i = 0; i < 46; i++) {
            double r = 0.3 + 0.72 * Math.sqrt(s.rnd(i, 875));
            double a = i % 2 * Math.PI - spin - (3.1 + wound) * Math.log(r + 0.12) + (s.rnd(i, 876) - 0.5) * 0.9;
            double x = Math.cos(a) * r;
            double y = 0.03 + 0.13 * s.rnd(i, 877);
            double z = Math.sin(a) * r;
            double size = (0.03 + 0.035 * s.rnd(i, 878)) * open;
            int argb = i % 3 == 0 ? 0xFFFFFFFF : i % 3 == 1 ? 0xFFBFE2FF : 0xFFFFC7E6;
            s.box(at.x(x, y, z), at.y(x, y, z), at.z(x, y, z), size, size, size, a, 0.6, 0, argb, s.solid);
            if (i % 4 == 0) {
                s.light(Sprite.SPARK, at.x(x, y, z), at.y(x, y, z), at.z(x, y, z),
                        0.3 * open * Math.pow(0.5 + 0.5 * Math.sin(t * 7 + i), 2), 0, argb);
            }
        }
    }

    /** A square in the plane of a place. */
    private static void flat(Brush b, Place at, double x, double z, double half, double y, int argb) {
        for (int c = 0; c < 4; c++) {
            double px = x + (c >= 2 ? half : -half);
            double pz = z + (c == 1 || c == 2 ? half : -half);
            b.point(b.plain, at.x(px, y, pz), at.y(px, y, pz), at.z(px, y, pz), 0.5, 0.5, argb);
        }
    }

    /** The star that is left: it leaps to its full size, throws off a ring and closes like an eye. */
    private static void star(Scene s, double t) {
        if (t < 0) {
            return;
        }
        double size = pop(t, -0.03, 0.2) * (1 - ease(t, 0.42, 0.4));
        Place at = Place.at(0, HEART, 0, front(s), 0, 0.5 * ease(t, 0.3, 0.52), 0.068 * size);
        if (size > 0.01) {
            RenewedModels.NOVA.draw(s.solid, at);
            // In front of the star, or its own points would cut the light in half.
            s.light(Sprite.GLOW, at.x(0, 0, 9), HEART, at.z(0, 0, 9), 1.25 * size, 0, 0x70FFB0C8);
        }
        double far = out(t, 0, 0.6);
        double left = 1 - ease(t, 0.08, 0.55);
        Place ring = Place.at(0, HEART, 0, front(s), 0.98, 0.24, 1);
        int parts = 54;
        for (int i = 0; i < parts && left > 0.01; i++) {
            double a = Math.TAU * i / parts;
            double r = 0.3 + 1.75 * far;
            double x = Math.cos(a) * r;
            double z = Math.sin(a) * r;
            double w = 0.09 * left;
            s.box(ring.x(x, 0, z), ring.y(x, 0, z), ring.z(x, 0, z), w, w, w, a, a, 0,
                    RenewedModels.SPACE[4 + i % 4], i % 3 == 0 ? s.glow : s.solid);
        }
        for (int i = 0; i < 40; i++) {
            double own = t / (0.4 + 0.4 * s.rnd(i, 880));
            if (own >= 1) {
                continue;
            }
            double h = 1 - 2 * (i + 0.5) / 40;
            double a = i * GOLDEN;
            double r = Math.sqrt(1 - h * h) * (0.5 + 1.5 * out(own, 0, 1));
            double cube = 0.085 * (1 - own);
            s.box(Math.cos(a) * r, HEART + h * (0.4 + 1.1 * out(own, 0, 1)), Math.sin(a) * r, cube, cube, cube, a, h, 0,
                    RenewedModels.SPACE[5 + i % 5], s.solid);
        }
    }

    // ---- pixelate

    /** When the picture of the body gets coarser, and when nothing but one pixel is left. */
    private static final double[] COARSER = {0.2, 0.46, 0.7};
    private static final double ONE = 0.94;
    private static final double SPLIT = 1.5;

    static void pixelateCues(List<Cue> c) {
        for (int i = 0; i < COARSER.length; i++) {
            c.add(new Cue(COARSER[i], "block.note_block.bit", 0.5, 1.5 - i * 0.3));
        }
        c.add(new Cue(ONE, "block.note_block.bit", 0.6, 0.6));
        c.add(new Cue(ONE + 0.02, "block.note_block.basedrum", 0.6, 0.8));
        for (int i = 0; i < 4; i++) {
            c.add(new Cue(1.14 + i * 0.09, "block.note_block.bit", 0.3, 0.8 + i * 0.3));
        }
        c.add(new Cue(SPLIT, "block.note_block.pling", 0.6, 1.4));
        c.add(new Cue(SPLIT + 0.17, "block.note_block.pling", 0.5, 1.7));
        c.add(new Cue(SPLIT + 0.34, "block.note_block.pling", 0.4, 2));
    }

    /** The picture of the body gets coarser and coarser until it is one pixel, which breaks down into all its parts. */
    static void pixelate(Scene s, double t) {
        int[] c = tones(s);
        if (t < ONE) {
            mosaic(s, t, c);
        } else if (t < SPLIT) {
            lastPixel(s, t, c);
        } else {
            lattice(s, t - SPLIT, c);
        }
        squares(s, t, c);
    }

    private static void mosaic(Scene s, double t, int[] c) {
        int level = 0;
        while (level < COARSER.length && t >= COARSER[level]) {
            level++;
        }
        // A bright line runs up the body and leaves the coarser picture behind it.
        double since = level == 0 ? 1 : t - COARSER[level - 1];
        double line = level == 0 ? 40 : 34 * Math.min(1, since / 0.13);
        Place body = figure(s, 0, pop(t, -0.1, 0.2), 1);
        grid(s, body, level - 1, 0, line, c, since);
        if (line < 34) {
            grid(s, body, level - 2, line, 40, c, 1);
            double half = 10.5;
            for (int side = 0; side < 4; side++) {
                double a = side * QUARTER;
                Place edge = body.with(Place.at(Math.sin(a) * half, line, Math.cos(a) * half * 0.62, a, 0, 0, 1));
                KillModels.PLATE.draw(s.solid, edge.stretched(side % 2 == 0 ? 22 : 14, 0.8, 0.8), null,
                        (argb, x, y, z) -> 0xFFFFFFFF);
            }
        }
    }

    /** The part of the body between two heights, in the cubes of a level; -1 is the fine one. */
    private static void grid(Scene s, Place body, int level, double low, double high, int[] c, double since) {
        if (level < 0) {
            for (int i = 0; i < Figure.COUNT; i++) {
                if (Figure.Y[i] >= low && Figure.Y[i] < high) {
                    int argb = Figure.COLOR[i];
                    Figure.cell(s.solid, body, i, 0, argb >>> 24 == 0xFF ? argb : c[argb & 7]);
                }
            }
            return;
        }
        Mosaic m = RenewedModels.MOSAICS[level];
        double fresh = Math.exp(-since * 14);
        for (int i = 0; i < m.count; i++) {
            double y = (m.y[i] + 0.5) * m.size;
            if (y < low || y >= high) {
                continue;
            }
            double cube = m.size * (0.965 + 0.1 * fresh);
            Place at = body.with(Place.at((m.x[i] + 0.5) * m.size - 8, y, (m.z[i] + 0.5) * m.size - 4, 0, 0, 0, cube));
            int argb = Colors.mix(m.color(i, c), Colors.WHITE, 0.6 * fresh);
            KillModels.PLATE.draw(s.solid, at, null, (own, px, py, pz) -> argb);
        }
    }

    /** It hangs in the air, ticks around in steps and shakes harder and harder. */
    private static void lastPixel(Scene s, double t, int[] c) {
        double own = t - ONE;
        double strain = ease(t, 1.14, SPLIT - 1.14);
        int tick = t < 1.14 ? 0 : Math.min(4, 1 + (int) ((t - 1.14) / 0.09));
        double turn = (tick + ease(t, 1.14 + (tick - 1) * 0.09, 0.06) - (tick > 0 ? 1 : 0)) * QUARTER / 2;
        double jolt = strain * strain * 0.05 * Math.sin(t * 90);
        double tall = 1 + 0.35 * Math.exp(-own * 9) * Math.cos(own * 24);
        double size = 0.132 * (1 - 0.14 * strain);
        double y = 1.05 + 0.25 * out(own, 0, 0.4);
        Place at = Place.at(jolt, y, -jolt, front(s) + turn, 0, 0, size).stretched(1 / Math.sqrt(tall), tall, 1 / Math.sqrt(tall));
        double white = 0.7 * Math.exp(-own * 12) + 0.65 * strain * strain;
        RenewedModels.PIXEL.draw(s.solid, at, c, (argb, px, py, pz) -> Colors.mix(argb, Colors.WHITE, white));
        s.light(Sprite.GLOW, 0, y, 0, 1.35, 0, Colors.fade(s.color, 0.35 + 0.45 * strain));
        // Loose pixels hurry in along straight lines.
        for (int i = 0; i < 42; i++) {
            double p = (own - 0.3 * s.rnd(i, 890)) / 0.26;
            if (p <= 0 || p >= 1) {
                continue;
            }
            int axis = i % 3;
            double side = i % 2 == 0 ? 1 : -1;
            double far = side * (0.5 + 1.2 * (1 - p * p));
            double u = Math.round((s.rnd(i, 891) - 0.5) * 7) * 0.13;
            double v = Math.round((s.rnd(i, 892) - 0.5) * 7) * 0.13;
            double cube = 0.1 * Math.min(1, p * 4) * (1 - 0.5 * p);
            s.box(axis == 0 ? far : u, y + (axis == 1 ? far : axis == 0 ? u : v), axis == 2 ? far : v, cube, cube, cube, 0, 0, 0,
                    c[3 + i % 4], s.solid);
        }
    }

    /** Two, four and eight pixels along each side: every split lets the lattice jump further apart. */
    private static void lattice(Scene s, double t, int[] c) {
        s.flash(t, 0, 1.3, 0, 1.6, 0.25, Colors.mix(s.color, Colors.WHITE, 0.45));
        int n = t < 0.16 ? 2 : t < 0.34 ? 4 : 8;
        double wide = 0.62 + 0.4 * out(t, 0, 0.16) + 0.55 * out(t, 0.16, 0.2) + 0.6 * out(t, 0.34, 0.8);
        double own = t - (n == 2 ? 0 : n == 4 ? 0.16 : 0.34);
        double fresh = 0.7 * Math.exp(-own * 13);
        double whole = n == 2 ? 0.44 : n == 4 ? 0.24 : 0.125;
        int[] other = Pix.ramp(turned(s.color, 0.32), 7);
        double turn = front(s) + 0.25 * out(t, 0, 1.1);
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        for (int i = 0; i < n * n * n; i++) {
            double x = (i % n + 0.5) / n * 2 - 1;
            double y = (i / n % n + 0.5) / n * 2 - 1;
            double z = (i / (n * n) + 0.5) / n * 2 - 1;
            double r = Math.sqrt(x * x + y * y + z * z);
            // The corners would make it a box again, so the finest lattice is a ball with a hollow middle.
            if (n == 8 && (r > 1.12 || r < 0.5)) {
                continue;
            }
            double off = 0.42 + 0.38 * r + 0.14 * s.rnd(i, 893);
            double size = whole * (n < 8 ? 1 : 1 - ease(t, off, 0.16));
            if (size < 0.004) {
                continue;
            }
            double px = x * wide;
            double pz = z * wide;
            double py = 1.3 + y * Math.min(wide, 1.22 + 0.1 * wide);
            double tone = 0.5 + 0.34 * y - 0.12 * x + 0.2 * (s.rnd(i, 895) - 0.5);
            // A front of light runs outwards through the lattice, and what it has passed keeps another colour.
            double front = n < 8 ? 9 : r - 0.35 - 1.5 * own;
            int argb = Colors.mix(Pix.tone(front < 0 ? other : c, tone), Colors.WHITE,
                    Math.max(fresh, 0.85 * Math.max(0, 1 - Math.abs(front) / 0.13)));
            s.box(px * cos + pz * sin, py, pz * cos - px * sin, size, size, size, turn, 0, 0, argb, s.solid);
        }
    }

    /** The floor answers with square rings of tiles, one for each step. */
    private static void squares(Scene s, double t, int[] c) {
        double[] at = {COARSER[0], COARSER[1], COARSER[2], ONE, SPLIT, SPLIT + 0.17, SPLIT + 0.34};
        double facing = front(s);
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        for (int k = 0; k < at.length; k++) {
            double own = (t - at[k]) / 0.5;
            if (own <= 0 || own >= 1) {
                continue;
            }
            int reach = 2 + (int) (own * (k < 3 ? 4 : 9));
            int argb = Colors.fade(k < 4 ? c[4] : c[5], 0.75 * (1 - own));
            for (int i = -reach; i < reach; i++) {
                for (int side = 0; side < 4; side++) {
                    double u = side % 2 == 0 ? i : side == 1 ? reach : -reach;
                    double v = side % 2 == 0 ? side == 0 ? reach : -reach : i + 1;
                    double x = u * 0.2;
                    double z = v * 0.2;
                    if (s.rnd(i * 5 + side + k * 90, 897) > 0.25 + 0.4 * own) {
                        tile(s, x * cos + z * sin, 0.016 + k * 0.001, z * cos - x * sin, 0.085, 0, argb);
                    }
                }
            }
        }
    }

    /** A colour some way around the colour wheel. */
    private static int turned(int rgb, double amount) {
        float[] hsv = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        return java.awt.Color.HSBtoRGB(hsv[0] + (float) amount, Math.max(0.6f, hsv[1]), Math.max(0.7f, hsv[2])) & 0xFFFFFF;
    }
}
