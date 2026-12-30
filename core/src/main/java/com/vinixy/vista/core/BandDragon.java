package com.vinixy.vista.core;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Headgear.Place;

/** An azure dragon of light that winds around the head, chases a pearl and dives behind the clouds on black silk. */
final class BandDragon {
    private static final double U = Voxels.UNIT;
    /** Once around the band, half of one side, and how far before a corner things begin to turn. */
    private static final double AROUND = 76;
    private static final double SIDE = 9;
    private static final double TURN = 2.6;
    private static final double LAP = 15;
    /** From the neck back to the end of the tail. */
    private static final double LONG = 58;
    /** The dragon is drawn larger than it is worn, and its head a little less so than its body. */
    private static final double BODY = 0.8;
    private static final double HEAD = 0.86;
    /** How low the path of the dragon lies and how far it stands out, at even steps around the band. */
    private static final double[] LOW = {0.4, 0.6, -0.9, -0.9, 0.4, 1.0, -0.6, -1.3, 0.2, 0.7, -0.1, -0.9, 0.2, 1.1, -0.5, -1.0};
    private static final double[] OUT = {0.5, -1.6, 0.8, 1.1, 0.9, -1.6, 0.8, 0.9, 0.3, -0.9, -1.4, -0.2, 0.8, -1.6, 0.8, 1.0};

    private BandDragon() {
    }

    static Piece make(Dye dye, Paper paper) {
        Sculpt silk = Sculpt.of("px-band-dragon", dye, paper);
        Sculpt clouds = Sculpt.of("px-dragon-clouds", dye, paper);
        Sculpt body = Sculpt.of("px-dragon-body", dye, paper);
        Sculpt flame = Sculpt.of("px-dragon-flame", dye, paper);
        Sculpt head = Sculpt.of("px-dragon-head", dye, paper);
        Sculpt jaw = Sculpt.of("px-dragon-jaw", dye, paper);
        Sculpt mane = Sculpt.of("px-dragon-mane", dye, paper);
        Sculpt pearl = Sculpt.of("px-dragon-pearl", dye, paper);
        Sculpt[] whiskers = {Sculpt.of("px-dragon-whisker", dye, paper), Sculpt.of("px-dragon-whisker", dye, paper)};
        Sculpt[] legs = {Sculpt.of("px-dragon-leg", dye, paper), Sculpt.of("px-dragon-leg", dye, paper)};
        Sculpt[] ends = {Sculpt.of("px-band-dragon-left", dye, paper), Sculpt.of("px-band-dragon-right", dye, paper)};
        Place tied = new Place(0, -11.6 * U, 0).pitch(-0.07);
        int light = dye.light(0xFF3C8CFF);
        int warm = 0xFFFFC870;
        return (pose, on) -> {
            double t = pose.time;
            // It takes its time on the forehead and hurries at the back.
            double lap = Math.TAU * t / LAP;
            double neck = 5 + AROUND * (t / LAP % 1 + 0.085 * Math.sin(lap + 2.6));
            double breath = Math.TAU * t / 3;
            double nod = 0.05 * Math.sin(breath);
            Path path = new Path(neck, t, nod);

            silk.draw(on.solid(), p -> lay(tied, p, p[0] / U + AROUND / 2, p[1] / U, -p[2] / U));
            clouds.draw(on.solid(), p -> lay(tied, p, p[0] / U + AROUND / 2, p[1] / U, -p[2] / U));
            Voxels.Light near = (argb, x, y, z) -> {
                double behind = Math.IEEEremainder(neck + 6 - AROUND / 2 - x / U, AROUND);
                double lit = behind > 0 ? Math.exp(-behind / 16) : Math.exp(behind / 4);
                return Colors.fade(argb, 0.12 + 0.88 * lit);
            };
            silk.glow(on.shine(), near);
            clouds.glow(on.shine(), near);

            Voxels.Bend winds = p -> along(tied, p, path, p[0] / U, p[1] / U, -p[2] / U);
            body.draw(on.solid(), winds);
            // Light runs through it from the tail to the head.
            Voxels.Light runs = (argb, x, y, z) -> Colors.fade(argb, 0.50 + 0.5 * Math.pow(0.5 + 0.5 * Math.sin(x / U * 0.21 - breath), 3));
            body.glow(on.shine(), runs);
            flame.draw(on.solid(), p -> {
                double x = p[0] / U;
                double loose = Math.clamp(-x / 8, 0, 1);
                along(tied, p, path, x - LONG + 1, p[1] / U + 0.9 * loose * Math.sin(x * 0.55 + t * Math.TAU * 0.8), -p[2] / U);
            });
            flame.glow(on.shine(), null);
            for (int i = 0; i < 2; i++) {
                double at = i == 0 ? -11 : -35;
                double reach = Math.sin(breath + i * 2.2);
                legs[i].draw(on.solid(), p -> {
                    double x = p[0] / U;
                    double y = p[1] / U;
                    double a = 0.16 * reach;
                    along(tied, p, path, at + x * Math.cos(a) - y * Math.sin(a), -0.35 + x * Math.sin(a) + y * Math.cos(a), -p[2] / U);
                });
                legs[i].glow(on.shine(), null);
            }

            mane.draw(on.solid(), p -> {
                double x = p[0] / U;
                double loose = Math.clamp((1 - x) / 9, 0, 1);
                double y = p[1] / U + 0.75 * loose * Math.sin(x * 0.6 + p[1] / U * 0.5 + t * Math.TAU * 0.6);
                face(tied, p, path, x, y, -p[2] / U - 0.4 * loose);
            });
            mane.glow(on.shine(), null);
            head.draw(on.solid(), p -> face(tied, p, path, p[0] / U, p[1] / U, -p[2] / U));
            head.glow(on.shine(), null);
            double open = 0.04 + 0.10 * Math.sin(breath);
            jaw.draw(on.solid(), p -> {
                double x = p[0] / U - 1.6;
                double y = p[1] / U - 1;
                face(tied, p, path, 1.6 + x - y * open, 1 + y + x * open, -p[2] / U);
            });
            jaw.glow(on.shine(), null);
            for (int i = 0; i < 2; i++) {
                int up = i == 0 ? -1 : 1;
                whiskers[i].draw(on.solid(), p -> {
                    double s = -p[0] / U;
                    double wave = Math.sin(s * 0.62 - t * Math.TAU * 0.5 + up);
                    double x = up < 0 ? 9.2 + 1.5 * Math.sin(s * 0.5) * Math.exp(-s * 0.18) - s * 0.86 : 8.8 + 0.9 * Math.sin(s * 0.7) * Math.exp(-s * 0.3) - s * 0.72;
                    double y = up < 0 ? -0.9 - 2.4 * (1 - Math.exp(-s * 0.35)) : 0.2 + 3.3 * (1 - Math.exp(-s * 0.42));
                    face(tied, p, path, x, y + p[1] / U + wave * 0.07 * s, 1.6 - p[2] / U - s * 0.05);
                });
                whiskers[i].glow(on.shine(), null);
            }

            // The pearl slips away each time the dragon comes close.
            double ahead = 13.4 + 1.3 * Math.sin(lap * 3);
            double hop = 0.5 * Math.sin(lap * 5) - 0.3;
            double[] ball = new double[3];
            double way = neck + ahead * BODY;
            // It hops over the knot, which stands out further than the clouds.
            double over = Math.IEEEremainder(way - 47.5, AROUND) / 4.5;
            lay(tied, ball, way, path.low(way) + hop, 1.35 + 1.3 * Math.exp(-over * over));
            pearl.draw(on.solid(), p -> {
                p[0] = p[0] * BODY + ball[0];
                p[1] = p[1] * BODY + ball[1];
                p[2] = p[2] * BODY + ball[2];
            });
            pearl.glow(on.shine(), null);
            on.soft().billboard(Sprite.GLOW, ball[0], ball[1], ball[2], 0.11 + 0.01 * Math.sin(breath * 2), 0, Colors.fade(warm, 0.38 - 0.16 * Math.sin(lap * 3)));
            double[] chin = new double[3];
            along(tied, chin, path, 4, 0, 1);
            on.soft().billboard(Sprite.GLOW, chin[0], chin[1], chin[2], 0.34, 0, Colors.fade(light, 0.28));

            streamers(pose, on, ends);
        };
    }

    /** A smooth value between even steps around the band. */
    private static double ring(double[] steps, double way) {
        double at = way / AROUND * steps.length;
        int i = (int) Math.floor(at);
        double f = at - i;
        double a = steps[Math.floorMod(i - 1, steps.length)];
        double b = steps[Math.floorMod(i, steps.length)];
        double c = steps[Math.floorMod(i + 1, steps.length)];
        double d = steps[Math.floorMod(i + 2, steps.length)];
        return ((1 - f) * (1 - f) * (1 - f) * a + (3 * f * f * f - 6 * f * f + 4) * b + (-3 * f * f * f + 3 * f * f + 3 * f + 1) * c + f * f * f * d) / 6;
    }

    /** The way of the dragon in one moment, worked out at a few places as so many corners ask for it. */
    private static final class Path {
        private static final int PLACES = 304;
        private final double neck;
        private final double cos;
        private final double sin;
        private final double[] low = new double[PLACES];
        private final double[] out = new double[PLACES];

        Path(double neck, double time, double nod) {
            this.neck = neck;
            for (int i = 0; i < PLACES; i++) {
                double way = i * AROUND / PLACES;
                low[i] = 1.25 * ring(LOW, way) - 0.55 + 0.22 * Math.sin(way * Math.TAU * 5 / AROUND - time * Math.TAU / 5);
                out[i] = 0.8 + ring(OUT, way);
            }
            double lean = 0.6 * Math.atan((low(neck + 2) - low(neck - 2)) / 4) + nod;
            cos = Math.cos(lean);
            sin = Math.sin(lean);
        }

        private static double at(double[] from, double way) {
            double at = way * PLACES / AROUND;
            int i = (int) Math.floor(at);
            return from[Math.floorMod(i, PLACES)] * (i + 1 - at) + from[Math.floorMod(i + 1, PLACES)] * (at - i);
        }

        double low(double way) {
            return at(low, way);
        }

        double out(double way) {
            return at(out, way);
        }
    }

    /** Puts something at a place along the dragon. It leans with the path there. */
    private static void along(Place tied, double[] p, Path path, double back, double down, double out) {
        double y = down * BODY;
        double way = path.neck + back * BODY;
        double rise = path.low(way + 0.5) - path.low(way - 0.5);
        double c = 1 / Math.sqrt(1 + rise * rise);
        // The thin end of the tail would sink into the cloth where the body dives behind a cloud.
        double thin = Math.clamp((-back - 34) / 14, 0, 0.8);
        double far = path.out(way);
        lay(tied, p, way - y * rise * c, path.low(way) + y * c, far + (0.85 - far) * thin + out * BODY);
    }

    /** The same for the head, which leans as a whole and stays stiff. */
    private static void face(Place tied, double[] p, Path path, double ahead, double down, double out) {
        double x = ahead * HEAD;
        double y = down * HEAD;
        lay(tied, p, path.neck + x * path.cos - y * path.sin, path.low(path.neck) + x * path.sin + y * path.cos, path.out(path.neck + x * 0.5) + out * HEAD);
    }

    /** From a place on the band laid out flat to the one around the head. The cloth has sharp corners, what lies on it round ones. */
    private static void lay(Place tied, double[] p, double way, double y, double out) {
        double w = (way % AROUND + AROUND) % AROUND;
        int side = (int) (w / 19) & 3;
        double s = w - side * 19 - 9.5;
        double turn = Math.signum(s) * Math.max(0, Math.abs(s) - 9.5 + TURN) / TURN * Math.PI / 4;
        double cloth = Math.min(out, 0.5);
        double off = SIDE + cloth + (out - cloth) * Math.cos(turn);
        double k = s * SIDE / 9.5 + cloth * Math.tan(turn) + (out - cloth) * Math.sin(turn);
        p[0] = (side == 0 ? k : side == 1 ? off : side == 2 ? -k : -off) * U;
        p[2] = (side == 0 ? -off : side == 1 ? k : side == 2 ? off : -k) * U;
        p[1] = y * U;
        tied.at(p);
    }

    /** The ends of the cloth. They hang, wave and stream out behind a player who runs. */
    private static void streamers(Motion.Pose pose, Piece.Layers on, Sculpt[] ends) {
        double length = 17 * U;
        for (int i = -1; i <= 1; i += 2) {
            int hand = i;
            double wave = pose.time * Math.TAU * 0.4 + pose.run * 9 + (i > 0 ? 0 : 1.9);
            // Even at a sprint their weight keeps them below the height of the knot. Only a fall lifts them above it.
            double wind = 0.34 + 0.78 * pose.speed * pose.speed + 0.6 * pose.swayZ + 0.9 * pose.fall;
            // They hang from a head that nods, but never into it.
            double angle = Math.clamp(wind - pose.nod, 0.3, 2.3);
            double sin = Math.sin(angle);
            double cos = Math.cos(angle);
            double high = 0.014 + 0.036 * pose.speed + 0.02 * pose.air;
            Sculpt end = ends[i > 0 ? 0 : 1];
            end.draw(on.solid(), p -> {
                double t = p[1] / length;
                double twist = hand * 0.25 * t + (0.14 + 0.35 * pose.speed) * t * Math.sin(wave * 0.7 - t * 2.6);
                double wide = p[0] * Math.cos(twist) - p[2] * Math.sin(twist);
                double off = p[0] * Math.sin(twist) + p[2] * Math.cos(twist) + high * t * Math.sin(wave - t * 4.5);
                double down = p[1];
                p[0] = hand * (0.035 + 0.12 * t) + wide + pose.swayX * 1.1 * t + high * 0.5 * t * Math.sin(wave * 0.8 - t * 3);
                p[1] = -11.6 * U + down * cos - off * sin + pose.swayY * 0.5 * t;
                p[2] = 10.6 * U + down * sin + off * cos;
            });
            end.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.35 + 0.35 * Math.sin(pose.time * Math.TAU * 0.4 - y / length * 5)));
        }
    }
}
