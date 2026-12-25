package com.vinixy.vista.core;

import com.vinixy.vista.core.Piece.Layers;

/** Wings and other things on the back. */
final class Wings {
    /** The size of a painted pixel in blocks. */
    private static final double PX = 1 / 32.0;

    private Wings() {
    }

    static Piece make(Visuals.BackCosmetic kind, Dye dye, Paper paper) {
        return switch (kind) {
            case FEATHER_WINGS -> new Feathered(dye, paper);
            case PHOENIX_WINGS -> new Burning(dye, paper);
            case VOID_WINGS -> new Ragged(dye, paper);
            case CRYSTAL_WINGS -> new Frozen(dye, paper);
            case DRAGON_WINGS -> new Leathery(dye, paper);
            case BUTTERFLY_WINGS -> new Fluttering(dye, paper);
            case MECHA_WINGS -> new Mechanical(dye, paper);
            case KATANAS -> new Swords(dye);
            default -> (pose, on) -> {
            };
        };
    }

    /**
     * The bones of a pair of wings in this moment. A wing is laid out in its own plane, "out" from the body and "up",
     * and then turned at the shoulder; the tip turns later than the shoulder, which bends the whole wing.
     * Everything hangs on the arm at a place f, from 0 at the body to 1 at the last finger.
     */
    private static final class Rig {
        private static final int STEPS = 48;
        /** Upper arm, forearm, hand, last feather, first feather, lift, sweep to the back, lean of the feathers. */
        private static final double[] REST = {8, 60, -30, -64, -98, 3, 17, 6};
        private static final double[] RUN = {14, 36, -14, -28, -84, 6, 60, 20};
        private static final double[] FLY = {24, 36, 18, 27, -88, 12, 14, 26};
        private static final double[] GLIDE = {17, 25, 6, 13, -92, 7, 9, 40};
        private static final double[] CROUCH = {-4, 48, -50, -80, -100, -4, 12, 3};

        final double[] bones;
        /** How f is spread over the arm: the share of f that belongs to the arm before the hand. */
        final double arm;
        final double curve;
        private final double[] key = new double[8];
        /** For each step of f: place out and up, and the direction things point there. */
        private final double[][] line = new double[STEPS + 1][4];
        private final double[] joint = new double[8];
        private final double[] free = new double[4];
        double side;
        double beat;
        double air;
        double strokes;
        double sway;
        double drag;
        /** Bending of the wing is measured here instead of at each point, so that hard things stay straight. */
        double stiffAt = -1;

        Rig(double upper, double fore, double hand, double arm, double curve) {
            bones = new double[] {upper, fore, hand};
            this.arm = arm;
            this.curve = curve;
        }

        void design() {
            System.arraycopy(FLY, 0, key, 0, key.length);
            layout(0, 0);
        }

        void set(Motion.Pose p) {
            double calm = (1 - p.speed) * (1 - p.air);
            // Now and then a wing is stretched while nothing happens.
            double stretch = 0.34 * calm * bump((p.time % 17 - 9) / 2.6);
            for (int i = 0; i < key.length; i++) {
                double open = Math.max(p.open[i < 4 ? i : 0], 0) + stretch;
                double low = REST[i] + (CROUCH[i] - REST[i]) * p.crouch;
                low += (RUN[i] - low) * p.speed;
                double high = FLY[i] + (GLIDE[i] - FLY[i]) * p.fall;
                key[i] = low + (high - low) * open;
            }
            beat = p.beat;
            air = p.air;
            strokes = p.air * (1 - 0.85 * p.fall);
            sway = p.swayX;
            drag = p.swayY;
            // On the way up the hand folds in a little to let the air pass.
            double fold = strokes * Math.max(0, Math.cos(beat - 0.5));
            key[2] -= 20 * fold;
            key[3] -= 26 * fold;
            key[4] += 5 * fold;
            key[6] += 26 * p.speed * p.air;
            double shake = calm * bump((p.time % 7.3 - 3) / 0.9);
            layout(shake * 5, p.time * 34);
        }

        private void layout(double shake, double wave) {
            double x = 0;
            double y = 0;
            for (int i = 0; i < 3; i++) {
                double a = Math.toRadians(key[i]);
                joint[i * 2] = x;
                joint[i * 2 + 1] = y;
                x += Math.cos(a) * bones[i];
                y += Math.sin(a) * bones[i];
            }
            joint[6] = x;
            joint[7] = y;
            for (int i = 0; i <= STEPS; i++) {
                double f = (double) i / STEPS;
                // Averaging rounds off the joints.
                double s = f < arm ? f / arm * 2 : 2 + (f - arm) / (1 - arm);
                double[] to = line[i];
                to[0] = 0;
                to[1] = 0;
                for (int k = -1; k <= 1; k++) {
                    double at = Math.clamp(s + k * 0.22, 0, 3);
                    int j = Math.min(2, (int) at);
                    to[0] += (joint[j * 2] + (joint[j * 2 + 2] - joint[j * 2]) * (at - j)) / 3;
                    to[1] += (joint[j * 2 + 1] + (joint[j * 2 + 3] - joint[j * 2 + 1]) * (at - j)) / 3;
                }
                double angle = Math.toRadians(key[4] + (key[3] - key[4]) * Math.pow(f, curve)
                        + shake * Math.sin(wave - f * 9));
                to[2] = Math.cos(angle);
                to[3] = Math.sin(angle);
            }
        }

        /** The place on the arm (out, up) and the direction there, for f from 0 to 1. */
        void root(double f, double[] out) {
            double at = Math.clamp(f, 0, 1) * STEPS;
            int i = Math.min(STEPS - 1, (int) at);
            for (int k = 0; k < 4; k++) {
                out[k] = line[i][k] + (line[i + 1][k] - line[i][k]) * (at - i);
            }
        }

        /** Puts a point of the wing's plane into the model. back is the distance from the plane. */
        void at(double out, double up, double back, double[] to) {
            double far = Math.min(1.4, stiffAt >= 0 ? stiffAt : Math.sqrt(out * out + up * up));
            double phase = beat - far * 0.95;
            double lift = Math.toRadians(key[5] + 34 * strokes * Math.sin(phase) + 3.2 * (1 - air) * Math.sin(phase)
                    + (4 * air - 42 * drag) * far + side * sway * 60 * far);
            double sweep = Math.toRadians(Math.max(4, key[6] + 13 * strokes * Math.cos(phase)
                    + 1.8 * (1 - air) * Math.sin(phase + 1) - side * sway * 55 * far));
            double lean = Math.toRadians(key[7]);
            double c = Math.cos(lean);
            double n = Math.sin(lean);
            double z = -up * n + back * c;
            double h = up * c + back * n;
            c = Math.cos(lift);
            n = Math.sin(lift);
            double x = out * c - h * n;
            h = out * n + h * c;
            c = Math.cos(sweep);
            n = Math.sin(sweep);
            double side0 = 0.06 + x * c - z * n;
            double y = 0.16 - h;
            double deep = 0.2 + x * n + z * c;
            to[0] = side * side0;
            to[1] = y;
            // All layers move by the same amount, so they stay apart.
            to[2] = back + room(side0, y, deep - back);
        }

        /** A place on the wing without its beating, for things that come off it: at f, some pixels from the arm. */
        void loose(double f, double along, double[] to) {
            double was = strokes;
            strokes = 0;
            root(f, free);
            at(free[0] + free[2] * along * PX, free[1] + free[3] * along * PX, 0.02, to);
            strokes = was;
        }

        /** How fast the wing moves up at a distance from the body, for everything that bends against the air. */
        double rising(double far) {
            return strokes * Math.cos(beat - far * 0.95 - 0.35);
        }
    }

    /** Moves a point back, if it has to be, to leave room for the head and the swinging arms. */
    private static double room(double x, double y, double z) {
        double head = smooth(0.2, 0, y) * smooth(0.55, 0.3, x);
        double floor = 0.2 + 0.17 * head - 0.7 * smooth(0.55, 0.85, x);
        double gap = z - floor;
        return floor + 0.5 * (gap + Math.sqrt(gap * gap + 0.0012));
    }

    private static double smooth(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** One soft rise and fall between 0 and 1. */
    private static double bump(double t) {
        return t <= 0 || t >= 1 ? 0 : Math.pow(Math.sin(Math.PI * t), 2);
    }

    /** A picture stretched over a few points in space. It keeps its thickness. */
    private static final class Cloth implements Sheet.Bend {
        final int across;
        final int down;
        private final double[] p;
        /** Thicker in the middle and thinner at the sides, from 0 to 1. */
        double bevel;
        /** -1 swaps front and back. Together with a negative thickness it leaves out the edges. */
        private double turned = 1;
        private double w;
        private double h;

        Cloth(int across, int down) {
            this.across = across;
            this.down = down;
            p = new double[(across + 1) * (down + 1) * 6];
        }

        void put(int i, int j, double[] point) {
            System.arraycopy(point, 0, p, (j * (across + 1) + i) * 6, 3);
        }

        /** Finds which way the cloth faces. Call it after all points are put. */
        private void over(Pix art) {
            w = art.w;
            h = art.h;
            int row = across + 1;
            for (int j = 0; j <= down; j++) {
                for (int i = 0; i <= across; i++) {
                    int a = (j * row + Math.max(0, i - 1)) * 6;
                    int b = (j * row + Math.min(across, i + 1)) * 6;
                    int c = (Math.max(0, j - 1) * row + i) * 6;
                    int d = (Math.min(down, j + 1) * row + i) * 6;
                    double ax = p[b] - p[a];
                    double ay = p[b + 1] - p[a + 1];
                    double az = p[b + 2] - p[a + 2];
                    double bx = p[d] - p[c];
                    double by = p[d + 1] - p[c + 1];
                    double bz = p[d + 2] - p[c + 2];
                    double nx = ay * bz - az * by;
                    double ny = az * bx - ax * bz;
                    double nz = ax * by - ay * bx;
                    double length = Math.max(1e-9, Math.sqrt(nx * nx + ny * ny + nz * nz));
                    int to = (j * row + i) * 6;
                    p[to + 3] = nx / length;
                    p[to + 4] = ny / length;
                    p[to + 5] = nz / length;
                }
            }
        }

        void draw(Sheet sheet, Brush brush, double thick, int tint) {
            over(sheet.art);
            sheet.draw(brush, thick, tint, this);
        }

        /** Only the two faces, for light that lies on something solid. */
        void drawFaces(Sheet sheet, Brush brush, double thick, int tint) {
            over(sheet.art);
            turned = -1;
            sheet.draw(brush, -thick, tint, this);
            turned = 1;
        }

        @Override
        public void at(double x, double y, double depth, double[] out) {
            depth *= turned * (1 + bevel * (1 - 2 * Math.abs(2 * x / w - 1)));
            double fx = x / w * across;
            double fy = y / h * down;
            int i = Math.clamp((int) fx, 0, across - 1);
            int j = Math.clamp((int) fy, 0, down - 1);
            fx -= i;
            fy -= j;
            int a = (j * (across + 1) + i) * 6;
            int b = a + (across + 1) * 6;
            for (int k = 0; k < 3; k++) {
                double top = mix(p[a + k] + p[a + k + 3] * depth, p[a + k + 6] + p[a + k + 9] * depth, fx);
                double low = mix(p[b + k] + p[b + k + 3] * depth, p[b + k + 6] + p[b + k + 9] * depth, fx);
                out[k] = mix(top, low, fy);
            }
        }
    }

    private static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** A picture painted in the plane of the spread wing. It follows the bones when they move. */
    private static final class Skin {
        final Pix art;
        private final double left;
        private final double top;
        private final Cloth cloth;
        private final double[][] hold;
        private final double[] r = new double[4];
        private final double[] point = new double[3];
        private Sheet sheet;
        /** How far a membrane is blown to the back between the bones, and small waves running over it. */
        double puff;
        double ripple;
        double wave;

        /** left and top say where the picture lies, in pixels: out from the shoulder and down from it. */
        Skin(Rig design, int left, int top, int w, int h, int step) {
            art = new Pix(w, h);
            this.left = left;
            this.top = top;
            cloth = new Cloth((w + step - 1) / step, (h + step - 1) / step);
            hold = new double[(cloth.across + 1) * (cloth.down + 1)][];
            for (int i = 0; i < hold.length; i++) {
                double x = left + (double) (i % (cloth.across + 1)) * w / cloth.across;
                double y = top + (double) (i / (cloth.across + 1)) * h / cloth.down;
                hold[i] = find(design, x * PX, -y * PX);
            }
        }

        /** Where a point belongs on the arm: f, the distance along the feathers there, and what is left to the side. */
        static double[] find(Rig rig, double out, double up) {
            double[] r = new double[4];
            double[] best = new double[3];
            double least = 1e9;
            for (int i = 0; i < 49; i++) {
                // First in large steps over the whole arm, then in small ones around the best place.
                double f = i <= 32 ? i / 32.0 : best[0];
                if (i > 32) {
                    double step = (i % 2 == 0 ? 1 : -1) / 64.0 / (1 << (i - 33) / 2);
                    f = Math.clamp(f + step, 0, 1);
                }
                rig.root(f, r);
                double dx = out - r[0];
                double dy = up - r[1];
                double along = dx * r[2] + dy * r[3];
                double off = dy * r[2] - dx * r[3];
                double miss = Math.abs(off) + Math.max(0, -along) * 0.9;
                if (miss < least) {
                    least = miss;
                    best[0] = f;
                    best[1] = along;
                    best[2] = off;
                }
            }
            return best;
        }

        /** The same for the middle of a pixel, with the distances in pixels. */
        double[] place(Rig design, int x, int y) {
            double[] at = find(design, (left + x + 0.5) * PX, -(top + y + 0.5) * PX);
            at[1] /= PX;
            at[2] /= PX;
            return at;
        }

        double x(double out) {
            return out / PX - left;
        }

        double y(double up) {
            return -up / PX - top;
        }

        Skin done(Paper paper, int cell) {
            sheet = paper.sheet(art, cell);
            return this;
        }

        Skin shape(Rig rig, double back) {
            for (int i = 0; i < hold.length; i++) {
                double[] h = hold[i];
                rig.root(h[0], r);
                double off = back;
                if (puff != 0) {
                    double loose = Leathery.between(h[0]) * Math.min(1, Math.max(0, h[1]) * 2)
                            * smooth(0.12, 0.5, r[0] + r[2] * h[1]);
                    off += loose * (puff + ripple * Math.sin(h[1] * 9 - wave + h[0] * 12));
                }
                rig.at(r[0] + r[2] * h[1] - r[3] * h[2], r[1] + r[3] * h[1] + r[2] * h[2], off, point);
                cloth.put(i % (cloth.across + 1), i / (cloth.across + 1), point);
            }
            return this;
        }

        void draw(Rig rig, Brush brush, double back, double thick, int tint) {
            shape(rig, back).cloth.draw(sheet, brush, thick, tint);
        }

        void light(Rig rig, Brush brush, double back, double thick, int tint) {
            shape(rig, back).cloth.drawFaces(sheet, brush, thick, tint);
        }
    }

    /** One long feather, blade or flame that is held by the arm and bends on its own. */
    private static final class Plume {
        final Sheet sheet;
        final double f;
        /** Distance from the arm to its root, in pixels. */
        double from;
        double back;
        /** How far its tip gives way to the air, in blocks. */
        double flex = 0.12;
        /** Curves towards the body, in pixels at the tip. */
        double hook;
        double twist = 0.012;
        /** Turned away from the direction of the feathers, in radians towards the leading edge. */
        double turn;
        /** Stays straight and is cut like a blade. */
        boolean hard;

        Plume(Sheet sheet, double f) {
            this.sheet = sheet;
            this.f = f;
        }
    }

    /** Draws plumes; shared so that a frame needs no new objects. */
    private static final class Quill {
        private final Cloth cloth = new Cloth(2, 5);
        private final double[] r = new double[4];
        private final double[] point = new double[3];

        void draw(Rig rig, Plume p, Brush brush, double thick, int tint) {
            shape(rig, p).draw(p.sheet, brush, thick, tint);
        }

        void light(Rig rig, Plume p, Brush brush, double thick, int tint) {
            shape(rig, p).drawFaces(p.sheet, brush, thick, tint);
        }

        /** Where a pixel of the last plume came to lie. */
        void spot(double x, double y, double depth, double[] out) {
            cloth.at(x, y, depth, out);
        }

        /** Where the tip of the last plume came to lie. */
        void tip(double[] out) {
            System.arraycopy(cloth.p, (cloth.down * (cloth.across + 1) + 1) * 6, out, 0, 3);
        }

        private Cloth shape(Rig rig, Plume p) {
            rig.root(p.f, r);
            double dx = r[2] * Math.cos(p.turn) - r[3] * Math.sin(p.turn);
            double dy = r[3] * Math.cos(p.turn) + r[2] * Math.sin(p.turn);
            rig.stiffAt = p.hard ? Math.hypot(r[0], r[1]) + p.sheet.art.h * PX * 0.4 : -1;
            cloth.bevel = p.hard ? 0.7 : 0;
            double push = -p.flex * rig.rising(Math.hypot(r[0], r[1]) + p.sheet.art.h * PX) - p.flex * 1.2 * rig.drag;
            for (int j = 0; j <= cloth.down; j++) {
                double t = (double) j / cloth.down;
                double along = (p.from + t * p.sheet.art.h) * PX;
                for (int i = 0; i <= 2; i++) {
                    double off = ((i - 1) * 0.5 * p.sheet.art.w - p.hook * t * t) * PX;
                    double back = p.back + push * t * t + (i - 1) * p.twist;
                    rig.at(r[0] + dx * along - dy * off, r[1] + dy * along + dx * off, back, point);
                    cloth.put(i, j, point);
                }
            }
            rig.stiffAt = -1;
            return cloth;
        }
    }

    // ---- feathers ----

    /**
     * A feather that hangs from the top of its own picture, its leading edge on the right. Barbs run from the shaft
     * towards the tip, and so does the border where the colour turns from near to far.
     */
    private static Pix feather(int w, int h, int[] near, int[] far, double turn, int seed) {
        Pix p = new Pix(w, h);
        int shaft = w - 3;
        for (int y = 0; y < h; y++) {
            double t = (y + 0.5) / h;
            double wide = w * 0.5 * Math.min(1, 0.6 + t * 2.4) * Math.sqrt(1 - Math.pow(t, 6));
            for (int x = 0; x < w; x++) {
                double s = x + 0.5 - w * 0.5;
                int dx = Math.abs(x - shaft);
                int barb = y - dx;
                // The trailing side splits here and there.
                boolean split = x < 2 && t > 0.4 && t < 0.85 && Noise.at(Math.floorDiv(barb, 3), 500 + seed) > 0.8;
                if (Math.abs(s) > wide || split) {
                    continue;
                }
                double tone = x < shaft ? 0.7 - 0.045 * dx : 0.8;
                int line = Math.floorMod(barb + seed, 5);
                tone += line == 0 ? -0.13 : line == 1 && x < shaft ? 0.09 : 0;
                if (x == shaft) {
                    tone = t < 0.85 ? 0.95 : 0.7;
                } else if (x == shaft - 1) {
                    tone -= 0.12;
                }
                double below = w * 0.5 * Math.sqrt(1 - Math.pow(Math.min(1, t + 1.0 / h), 6));
                if (wide - Math.abs(s) < 1 || Math.abs(s) > below) {
                    tone = s < 0 ? 0.3 : 0.48;
                }
                tone -= 0.3 * Math.max(0, 1 - t * 4.5);
                double past = barb - turn * h;
                if (past >= 0) {
                    p.set(x, y, Pix.tone(far, past < 1 ? 0.95 : tone + 0.06 - 0.24 * past / (h * (1 - turn))));
                } else {
                    p.set(x, y, Pix.tone(near, past >= -1 && tone > 0.5 ? tone - 0.15 : tone));
                }
            }
        }
        return p;
    }

    /** A short feather lying anywhere in a picture, with a dark rim around its rounded end. */
    private static void scale(Pix p, double x0, double y0, double dx, double dy, double length, double half, double light,
                              int[] ramp) {
        for (int y = 0; y < p.h; y++) {
            for (int x = 0; x < p.w; x++) {
                double along = (x + 0.5 - x0) * dx + (y + 0.5 - y0) * dy;
                double across = (y + 0.5 - y0) * dx - (x + 0.5 - x0) * dy;
                double end = along - (length - half);
                double in = half - (end > 0 ? Math.hypot(end, across) : Math.abs(across));
                if (along < 0 || in < 0) {
                    continue;
                }
                double tone = light - 0.05 * across / half + (Math.abs(across) < 0.5 ? 0.1 : 0)
                        - 0.14 * Math.max(0, 1 - along / 3);
                if (in < 0.95) {
                    tone = light - (end > -0.5 ? 0.42 : 0.26);
                } else if (in < 1.9 && end > 0) {
                    tone += 0.14;
                }
                p.set(x, y, Pix.tone(ramp, tone));
            }
        }
    }

    /** Three overlapping rows of short feathers along the arm, from the longest to the shortest. */
    private static void scales(Rig rig, Skin on, int[]... ramps) {
        double[] r = new double[4];
        for (int row = 0; row < 3; row++) {
            int count = 9 + 2 * row;
            double from = 3.5 - 2.6 * row;
            double length = 11.5 - 3.3 * row;
            for (int i = count - 1; i >= 0; i--) {
                double f = (i + 0.35 + row * 0.2) / count;
                rig.root(f, r);
                scale(on.art, on.x(r[0]) + r[2] * from, on.y(r[1]) - r[3] * from, r[2], -r[3],
                        length * (0.85 + 0.3 * f), 2.7 - row * 0.35, 0.66 + row * 0.07, ramps[row]);
            }
        }
    }

    private static void cube(Brush b, double x, double y, double z, double half, int argb) {
        for (int side = 0; side < 6; side++) {
            double d = side % 2 == 0 ? half : -half;
            int shade = side == 2 ? Colors.mix(argb, argb & 0xFF000000, 0.4) : argb;
            for (int c = 0; c < 4; c++) {
                double e = c == 0 || c == 3 ? -d : d;
                double g = c < 2 ? -half : half;
                double px = side < 2 ? d : side < 4 ? g : e;
                double py = side < 2 ? e : side < 4 ? d : g;
                double pz = side < 2 ? g : side < 4 ? e : d;
                b.point(Outfit.WHITE, x + px, y + py, z + pz, 0.5, 0.5, shade);
            }
        }
    }

    /** A cut stone with a point at the top and at the bottom, turned around its long axis. */
    private static void stone(Brush b, double x, double y, double z, double length, double wide, double turn, int argb) {
        for (int i = 0; i < 8; i++) {
            double a = turn + i % 4 * Math.PI / 2;
            double end = i < 4 ? -length * 0.4 : length * 0.6;
            int shade = i % 4 == 0 ? Colors.mix(argb, argb | 0xFFFFFF, 0.4)
                    : Colors.mix(argb, argb & 0xFF000000, i % 4 * 0.14);
            for (int c = 0; c < 4; c++) {
                double at = c == 0 ? a : a + Math.PI / 2;
                double r = c < 2 ? wide : 0;
                b.point(Outfit.WHITE, x + Math.cos(at) * r, y + (c < 2 ? 0 : end), z + Math.sin(at) * r, 0.5, 0.5, shade);
            }
        }
    }

    private static void glow(Brush b, double x, double y, double z, double size, int argb) {
        b.billboard(Atlas.Sprite.GLOW, x, y, z, size, 0, argb);
    }

    private static void spark(Brush b, double x, double y, double z, double size, int argb) {
        b.billboard(Atlas.Sprite.SPARK, x, y, z, size, 0, argb);
    }

    /** A stone cut like a kite in a metal setting, pointing along dx, dy. */
    private static void jewel(Pix p, double cx, double cy, double dx, double dy, double size, int[] metal, int[] stone) {
        for (int y = 0; y < p.h; y++) {
            for (int x = 0; x < p.w; x++) {
                double along = (x + 0.5 - cx) * dx + (y + 0.5 - cy) * dy;
                double across = (y + 0.5 - cy) * dx - (x + 0.5 - cx) * dy;
                double d = Math.abs(across) * 1.35 + (along > 0 ? along * 0.72 : -along * 1.25);
                double light = across > 0 ? 0.25 : -0.05;
                if (d < size * 0.56) {
                    p.set(x, y, Pix.tone(stone, 0.45 + light + (along < 0 ? 0.3 : 0)));
                } else if (d < size) {
                    p.set(x, y, Pix.tone(metal, d > size - 0.95 ? 0.3 : 0.6 + light));
                }
            }
        }
    }

    /** Large layered feathers with gold along the arm. */
    private static final class Feathered implements Piece {
        private static final int COUNT = 17;
        private final Rig rig = new Rig(0.24, 0.28, 0.16, 0.6, 1.9);
        private final Quill quill = new Quill();
        private final Plume[] plumes = new Plume[COUNT];
        private final Skin coverts;
        private final Skin gold;
        private final Sheet down;
        private final double[] at = new double[4];

        Feathered(Dye dye, Paper paper) {
            int[] main = dye.main(0xEFE4D2, 8);
            int[] warm = dye.own() ? Pix.ramp(0xE0A65C, 8) : dye.main(0, 8);
            int[] metal = Pix.ramp(0xE8AE3A, 8);
            for (int i = 0; i < COUNT; i++) {
                double f = (i + 0.5) / COUNT;
                boolean hand = f > 0.5;
                int length = (int) Math.round(hand ? 24 + 13 * Math.sin((f - 0.5) * 4.2) : 18 + 11 * f);
                Pix art = feather(hand ? 7 : 8, length, main, warm, hand ? 0.62 : 0.7, i * 7);
                Plume p = new Plume(paper.sheet(art, 4), f);
                p.from = 2;
                p.back = 0.036 - i * 0.0045;
                p.hook = hand ? 2.5 : 1;
                plumes[i] = p;
            }
            rig.design();
            coverts = new Skin(rig, -3, -18, 32, 30, 3);
            scales(rig, coverts, main, main, main);
            coverts.done(paper, 3);
            gold = new Skin(rig, 2, -18, 26, 24, 3);
            paintGold(metal, Pix.ramp(0x35B8E8, 6));
            gold.done(paper, 3);
            down = paper.sheet(feather(5, 11, main, warm, 0.45, 3), 3);
        }

        /** An armlet along the front edge with a stone where the hand begins. */
        private void paintGold(int[] ramp, int[] stone) {
            double[] r = new double[4];
            Pix p = gold.art;
            rig.root(0.62, r);
            double wx = gold.x(r[0]) + 0.5;
            double wy = gold.y(r[1]) + 0.5;
            for (int k = -2; k <= 2; k++) {
                double a = Math.atan2(-r[3], r[2]) + k * 0.42;
                double long2 = 9.5 - Math.abs(k) * 1.6;
                p.stroke(wx, wy, wx + Math.cos(a) * long2, wy + Math.sin(a) * long2, 1.3, 0.5, ramp);
            }
            for (int y = 0; y < p.h; y++) {
                for (int x = 0; x < p.w; x++) {
                    double[] at = gold.place(rig, x, y);
                    if (Math.abs(at[2]) < 0.8 && at[1] > -3 && at[1] < 0.6 && at[0] > 0.14 && at[0] < 0.97) {
                        int bead = Math.floorMod((int) Math.round(at[0] * 34), 4);
                        double tone = at[1] < -2 ? 0.9 : at[1] < -1 ? 0.7 : at[1] < -0.2 ? 0.52 : 0.2;
                        p.set(x, y, Pix.tone(ramp, tone - (bead == 0 ? 0.28 : 0)));
                    }
                }
            }
            jewel(p, wx, wy - 0.6, r[2], -r[3], 5, ramp, stone);
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            rig.set(pose);
            for (int side = -1; side <= 1; side += 2) {
                rig.side = side;
                for (Plume p : plumes) {
                    quill.draw(rig, p, on.solid(), 0.02, Colors.WHITE);
                }
                coverts.draw(rig, on.solid(), 0.052, 0.016, Colors.WHITE);
                coverts.draw(rig, on.solid(), -0.052, 0.016, 0xFFE6E2EA);
                gold.draw(rig, on.solid(), 0, 0.15, Colors.WHITE);
                double turn = (pose.time + side) % 4 / 0.7;
                if (turn < 1) {
                    rig.root(0.62, at);
                    rig.at(at[0], at[1] + 0.03, 0.09, at);
                    spark(on.soft(), at[0], at[1], at[2], 0.26 * bump(turn), 0xFFFFE9B0);
                }
            }
            for (int i = 0; i < 2; i++) {
                lost(pose, on, i);
            }
        }

        /** A small feather that came loose and rocks to the ground. */
        private void lost(Motion.Pose pose, Layers on, int i) {
            double age = pose.time / 6.3 + i * 0.4;
            int round = (int) age * 7 + i;
            double t = (age - Math.floor(age)) * 2;
            if (t >= 1) {
                return;
            }
            rig.side = round % 2 == 0 ? 1 : -1;
            rig.loose(0.2 + 0.7 * Noise.at(round, 510), 14, at);
            double rock = Math.sin(t * 13 + round);
            double x = at[0] + 0.14 * rock + rig.side * 0.1 * t;
            double y = at[1] + 1.25 * t * t + 0.35 * t - 0.03 * Math.abs(rock);
            double z = at[2] + 0.1 + 0.15 * t + 1.4 * pose.speed * t;
            double size = PX * Math.min(1, Math.min(t * 8, (1 - t) * 6));
            double lean = 1.1 * Math.cos(t * 13 + round);
            double c = Math.cos(lean) * size;
            double n = Math.sin(lean) * size;
            double turned = round + t * 3;
            down.draw(on.solid(), 0.014, Colors.WHITE, (px, py, depth, to) -> {
                double a = (px - 2.5) * c - (py - 5.5) * n;
                to[0] = x + a * Math.cos(turned) - depth * Math.sin(turned);
                to[1] = y + (px - 2.5) * n + (py - 5.5) * c;
                to[2] = z + a * Math.sin(turned) + depth * Math.cos(turned);
            });
        }
    }

    // ---- fire ----

    /** Which pixels a flame shaped feather covers: a wavy blade with small tongues along its sides. */
    private static boolean flame(int w, int h, int x, int y, int seed) {
        double t = (y + 0.5) / h;
        double middle = w * 0.5 + 1.3 * Math.sin(t * 5 + seed) * t;
        double wide = (w * 0.5 - 0.7) * Math.min(1, 0.6 + t * 2) * Math.pow(1 - Math.pow(t, 2.6), 0.8);
        double tongue = t > 0.3 ? 1.6 * (1 - (y + seed * 3 + (x < middle ? 0 : 3)) % 6 / 5.0) : 0;
        return Math.abs(x + 0.5 - middle) < wide + tongue * (1 - t);
    }

    /** Feathers that burn from the arm to the tip and lose embers. */
    private static final class Burning implements Piece {
        private static final int COUNT = 14;
        private static final int EMBERS = 13;
        private final Rig rig = new Rig(0.25, 0.3, 0.17, 0.6, 1.8);
        private final Quill quill = new Quill();
        private final Plume[] plumes = new Plume[COUNT];
        private final boolean[][] shape = new boolean[COUNT][];
        private final Plume[] tongues = new Plume[COUNT];
        private final Sheet[] tongue = new Sheet[3];
        private final Skin coverts;
        private final int[] fire;
        private final int light;
        private final double[] at = new double[3];

        Burning(Dye dye, Paper paper) {
            fire = dye.own() ? new int[] {0xFF34081A, 0xFF6A1020, 0xFFA81C1E, 0xFFDC3E18, 0xFFF6741A, 0xFFFFA62C, 0xFFFFD65C,
                0xFFFFF4C0} : dye.main(0, 8);
            light = dye.light(0xFF7A24);
            for (int k = 0; k < tongue.length; k++) {
                Pix full = new Pix(11, 20);
                full.rect(0, 0, 11, 20, Colors.WHITE);
                tongue[k] = paper.sheet(full, 5);
            }
            for (int i = 0; i < COUNT; i++) {
                double f = (i + 0.5) / COUNT;
                int h = (int) Math.round(f > 0.5 ? 25 + 12 * Math.sin((f - 0.5) * 4.4) : 19 + 10 * f);
                Pix art = new Pix(9, h);
                boolean[] in = new boolean[9 * h];
                for (int k = 0; k < in.length; k++) {
                    in[k] = flame(9, h, k % 9, k / 9, i);
                    art.c[k] = in[k] ? Colors.WHITE : 0;
                }
                shape[i] = in;
                Plume p = new Plume(paper.sheet(art, 3), f);
                p.from = 2;
                p.back = 0.036 - i * 0.0055;
                p.hook = f > 0.5 ? 3 : 1;
                p.flex = 0.16;
                plumes[i] = p;
                Plume t = new Plume(tongue[i % 3], f);
                t.from = h - 10;
                t.back = p.back;
                t.hook = 3;
                t.flex = 0.3;
                tongues[i] = t;
            }
            rig.design();
            coverts = new Skin(rig, -3, -20, 34, 32, 3);
            scales(rig, coverts, fire, fire, dye.own() ? Pix.ramp(0xE8AE3A, 8) : fire);
            coverts.done(paper, 3);
            repaint(0, paper);
        }

        @Override
        public void repaint(double time, Paper paper) {
            for (int i = 0; i < COUNT; i++) {
                Pix art = plumes[i].sheet.art;
                for (int k = 0; k < shape[i].length; k++) {
                    if (shape[i][k]) {
                        int x = k % art.w;
                        int y = k / art.w;
                        int barb = y - Math.abs(x - 5);
                        double t = (double) barb / art.h;
                        double heat = 0.24 + 0.62 * t + 0.5 * (Noise.flat(x * 0.5 + i * 9, y * 0.3 - time * 5, 520) - 0.5);
                        // Bright waves run along the barbs to the tip.
                        heat += 0.2 * Math.max(0, Math.sin(barb * 0.5 - time * 8 + i * 1.9));
                        heat += x == 5 ? 0.22 : x == 4 ? -0.08 : 0;
                        boolean rim = x == 0 || x == art.w - 1 || !shape[i][k - 1] || !shape[i][k + 1];
                        heat -= rim ? 0.26 * (1 - t) : 0;
                        art.c[k] = Pix.tone(fire, heat - 0.3 * Math.max(0, 1 - y / 6.0));
                    }
                }
                paper.paint(plumes[i].sheet);
            }
            for (int k = 0; k < tongue.length; k++) {
                Pix art = tongue[k].art;
                for (int y = 0; y < art.h; y++) {
                    double t = (y + 0.5) / art.h;
                    for (int x = 0; x < art.w; x++) {
                        double lick = Noise.flat(x * 0.42 + k * 20, y * 0.22 - time * 6, 530);
                        double middle = 5.5 + 2.2 * Math.sin(y * 0.4 - time * 9 + k * 2) * t;
                        double in = 1 - Math.abs(x + 0.5 - middle) / (5 * Math.min(1, t * 4) * (1.15 - t)) - 0.9 * lick * t
                                - 0.25 * t - 0.8 * t * t * t;
                        int color = Pix.tone(fire, 0.45 + 0.5 * in);
                        art.c[y * art.w + x] = in < 0.08 ? 0 : Colors.fade(color, in < 0.3 ? 0.4 : 0.75);
                    }
                }
                paper.paint(tongue[k]);
            }
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            rig.set(pose);
            for (int side = -1; side <= 1; side += 2) {
                rig.side = side;
                for (int i = 0; i < COUNT; i++) {
                    quill.draw(rig, plumes[i], on.solid(), 0.02, Colors.WHITE);
                    if (i % 3 == 1) {
                        quill.spot(4.5, plumes[i].sheet.art.h - 7, 0, at);
                        glow(on.soft(), at[0], at[1], at[2], 0.36, Colors.fade(light, 0.2));
                    }
                    quill.light(rig, tongues[i], on.shine(), 0.004, i < 4 ? 0x60FFFFFF : 0xB0FFFFFF);
                }
                coverts.draw(rig, on.solid(), 0.055, 0.016, Colors.WHITE);
                coverts.draw(rig, on.solid(), -0.055, 0.016, Colors.WHITE);
                int pulse = Colors.fade(Colors.WHITE, 0.28 + 0.14 * Math.sin(pose.time * 3));
                coverts.light(rig, on.shine(), 0.055, 0.02, pulse);
                embers(pose, on, side);
            }
        }

        private void embers(Motion.Pose pose, Layers on, int side) {
            for (int i = 0; i < EMBERS; i++) {
                int id = i + (side > 0 ? 50 : 0);
                double age = pose.time / (1.3 + Noise.at(id, 540)) + Noise.at(id, 541);
                int round = (int) age * 37 + id;
                double t = age - Math.floor(age);
                double f = 0.15 + 0.85 * Noise.at(round, 542);
                rig.loose(f, 12 + 18 * Noise.at(round, 543), at);
                double x = at[0] + side * 0.12 * t + 0.05 * Math.sin(t * 9 + id);
                double y = at[1] + 0.12 * t + 0.55 * t * t - 0.4 * t * pose.air * pose.fall;
                double z = at[2] + 0.06 + 0.12 * t + 1.1 * pose.speed * t;
                double size = 0.017 * Math.min(1, t * 8) * (1 - t * t);
                cube(on.solid(), x, y, z, size, Pix.tone(fire, 0.95 - 0.6 * t));
                glow(on.soft(), x, y, z, 0.07 * (1 - t), Colors.fade(light, 0.6 * (1 - t)));
            }
        }
    }

    // ---- void ----

    /** Torn dark feathers with a piece of the night sky inside. */
    private static final class Ragged implements Piece {
        private static final int COUNT = 10;
        private static final int SHARDS = 9;
        private final Rig rig = new Rig(0.25, 0.3, 0.18, 0.56, 1.7);
        private final Quill quill = new Quill();
        private final Plume[] plumes = new Plume[COUNT];
        /** How far each pixel is from the edge of its feather, or 0 outside. */
        private final int[][] depth = new int[COUNT][];
        private final Skin coverts;
        private final int[] dark;
        private final int[] edge;
        private final int light;
        private final double[] at = new double[3];
        private final double[] free = new double[4];

        Ragged(Dye dye, Paper paper) {
            dark = night(dye, 0xFF07040F, 0xFF0E0820, 0xFF170E33, 0xFF24144C, 0xFF35206C, 0xFF4C3092);
            edge = dye.main(0x9A3CFF, 6);
            light = dye.light(0x9A4CFF);
            for (int i = 0; i < COUNT; i++) {
                double f = (i + 0.5) / COUNT;
                int h = (int) Math.round(f > 0.45 ? 24 + 15 * Math.sin((f - 0.45) * 4) : 17 + 13 * f);
                Plume p = new Plume(paper.sheet(torn(12, h, i), 3), f);
                depth[i] = depth(p.sheet.art);
                p.from = 2;
                p.back = 0.036 - i * 0.006;
                p.hook = f > 0.45 ? 5 : 2;
                p.flex = 0.14;
                plumes[i] = p;
            }
            rig.design();
            coverts = new Skin(rig, -3, -22, 34, 34, 3);
            int[] mantle = night(dye, 0xFF0A0616, 0xFF120A28, 0xFF1C1140, 0xFF2A1A5C, 0xFF3E287E, 0xFF5A40A8, 0xFF7C5CD0);
            scales(rig, coverts, mantle, mantle, mantle);
            coverts.done(paper, 3);
            repaint(0, paper);
        }

        /** The dark tones lean towards the picked colour as they get lighter. */
        private static int[] night(Dye dye, int... tones) {
            for (int i = 0; !dye.own() && i < tones.length; i++) {
                tones[i] = Colors.mix(0xFF07050C, dye.light(0), 0.04 + 0.5 * i * i / (tones.length * tones.length));
            }
            return tones;
        }

        /** A pointed feather with gashes in its trailing side. */
        private static Pix torn(int w, int h, int seed) {
            Pix p = new Pix(w, h);
            for (int y = 0; y < h; y++) {
                double t = (y + 0.5) / h;
                double wide = w * Math.min(1, 0.6 + t * 1.6) * Math.pow(1 - Math.pow(t, 2.2), 0.75);
                double gash = Noise.at((y + seed) / 4, 550 + seed) > 0.45 && t > 0.25 ? (y + seed) % 4 * 1.1 : 0;
                for (int x = 0; x < w; x++) {
                    // The leading edge on the right stays whole.
                    double in = w - 0.5 - x + (t > 0.6 ? (t - 0.6) * 5 : 0);
                    if (in < wide - gash && x < w - Math.max((t - 0.75) * 12, (0.16 - t) * 45)) {
                        p.set(x, y, Colors.WHITE);
                    }
                }
            }
            return p;
        }

        private static int[] depth(Pix art) {
            int[] out = new int[art.w * art.h];
            for (int i = 0; i < out.length; i++) {
                int x = i % art.w;
                int y = i / art.w;
                int d = 0;
                while (d < 4 && art.solid(x - d, y) && art.solid(x + d, y) && art.solid(x, y - d) && art.solid(x, y + d)) {
                    d++;
                }
                out[i] = art.solid(x, y) ? Math.max(1, d) : 0;
            }
            return out;
        }

        @Override
        public void repaint(double time, Paper paper) {
            for (int i = 0; i < COUNT; i++) {
                Pix art = plumes[i].sheet.art;
                for (int k = 0; k < depth[i].length; k++) {
                    int in = depth[i][k];
                    if (in == 0) {
                        continue;
                    }
                    int x = k % art.w;
                    int y = k / art.w;
                    double t = (double) y / art.h;
                    if (in == 1) {
                        // Light runs down the leading edge; the torn side only glimmers.
                        double run = Math.max(0, Math.sin(y * 0.3 - time * 2.6 + i * 0.8));
                        boolean lead = x > art.w - 5 && !art.solid(x + 1, y);
                        double glow = lead ? 0.24 + 0.5 * Math.pow(run, 6) : 0.05;
                        art.c[k] = y < 3 ? dark[0] : Pix.tone(edge, glow + 0.24 * t);
                        continue;
                    }
                    double haze = Noise.cloud(x * 0.16 + i * 0.9, y * 0.11 - time * 0.22, 560);
                    int color = Pix.tone(dark, 0.1 + 1.6 * (haze - 0.32) + (in == 2 ? 0.1 : 0)
                            - 0.2 * Math.max(0, 1 - y / 7.0));
                    // Stars drift towards the tips and twinkle.
                    int sy = (int) Math.floor(y - time * 3.2);
                    double star = Noise.at(x * 131 + sy * 7 + i * 977, 570);
                    if (star > 0.962) {
                        double shine = 0.55 + 0.45 * Math.sin(time * 5 + star * 900);
                        color = Colors.mix(color, star > 0.985 ? 0xFFFFFFFF : star > 0.973 ? 0xFFBFD4FF : 0xFFF0A8FF, shine);
                    }
                    art.c[k] = color;
                }
                paper.paint(plumes[i].sheet);
            }
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            rig.set(pose);
            for (int side = -1; side <= 1; side += 2) {
                rig.side = side;
                for (int i = 0; i < COUNT; i++) {
                    quill.draw(rig, plumes[i], on.solid(), 0.02, Colors.WHITE);
                    quill.light(rig, plumes[i], on.shine(), 0.024, 0x70FFFFFF);
                    if (i % 4 == 2) {
                        quill.spot(6, plumes[i].sheet.art.h - 8, 0, at);
                        glow(on.soft(), at[0], at[1], at[2], 0.34, Colors.fade(light, 0.16));
                    }
                }
                coverts.draw(rig, on.solid(), 0.055, 0.016, Colors.WHITE);
                coverts.draw(rig, on.solid(), -0.055, 0.016, Colors.WHITE);
                // A crown of splinters floats over the wrist.
                for (int i = 0; i < 4; i++) {
                    rig.root(0.5 + i * 0.13, free);
                    double hover = 0.05 + 0.02 * Math.sin(pose.time * 1.7 + i * 1.3);
                    rig.at(free[0] - free[2] * hover, free[1] - free[3] * hover, 0.01 * (i % 2), at);
                    stone(on.solid(), at[0], at[1], at[2], 0.3 - 0.045 * Math.abs(i - 1), 0.045, pose.time * 0.4 + i,
                            i == 1 ? edge[3] : dark[4]);
                }
                shards(pose, on, side);
            }
        }

        private void shards(Motion.Pose pose, Layers on, int side) {
            for (int i = 0; i < SHARDS; i++) {
                int id = i + (side > 0 ? 50 : 0);
                double age = pose.time / (2.6 + 1.6 * Noise.at(id, 580)) + Noise.at(id, 581);
                int round = (int) age * 41 + id;
                double t = age - Math.floor(age);
                rig.loose(0.2 + 0.8 * Noise.at(round, 582), 16 + 16 * Noise.at(round, 583), at);
                double x = at[0] + side * 0.3 * t;
                double y = at[1] - 0.3 * t + 0.03 * Math.sin(t * 7 + id);
                double z = at[2] + 0.05 + 0.14 * t + 0.9 * pose.speed * t;
                double size = Math.min(1, t * 5) * Math.min(1, (1 - t) * 3) * (0.6 + 0.6 * Noise.at(round, 584));
                stone(on.solid(), x, y, z, 0.13 * size, 0.026 * size, pose.time * 1.6 + id, i % 3 == 0 ? edge[3] : dark[4]);
                glow(on.soft(), x, y, z, 0.1 * size, Colors.fade(light, 0.35));
            }
        }
    }

    // ---- ice ----

    /** Loose ice crystals that keep the order of feathers. */
    private static final class Frozen implements Piece {
        private static final int LONG = 8;
        private static final int SHORT = 6;
        private final Rig rig = new Rig(0.25, 0.3, 0.16, 0.56, 1.7);
        private final Quill quill = new Quill();
        private final Plume[] blades = new Plume[LONG + SHORT];
        private final int[] ice;
        private final int light;
        private final double[] at = new double[4];

        Frozen(Dye dye, Paper paper) {
            ice = dye.own() ? new int[] {0xFF1B3F8A, 0xFF2A66B8, 0xFF3F92DA, 0xFF63B8EE, 0xFF93DAF8, 0xFFC6F1FD, 0xFFF4FEFF}
                    : dye.main(0, 7);
            light = dye.light(0x8FE0FF);
            for (int i = 0; i < blades.length; i++) {
                boolean main = i < LONG;
                double f = main ? (i + 0.6) / LONG : (i - LONG + 0.5) / SHORT;
                int h = main ? (int) Math.round(f > 0.45 ? 25 + 15 * Math.sin((f - 0.45) * 3.9) : 18 + 14 * f)
                        : 11 + (int) (4 * f) + i % 2 * 2;
                Pix art = new Pix(main ? 12 : 8, h);
                paint(art, i, -1);
                Plume p = new Plume(paper.sheet(art, art.w / 4), f);
                p.hard = true;
                p.twist = 0.02;
                p.back = main ? 0.085 - i * 0.0135 : 0;
                blades[i] = p;
            }
        }

        /** Four cut faces per crystal. The bright band is a reflection that moves to the tip. */
        private void paint(Pix p, int seed, double band) {
            double mid = p.w * 0.5;
            double knee = p.h * (0.62 + 0.12 * Noise.at(seed, 590));
            double chip = p.h * 0.16;
            for (int y = 0; y < p.h; y++) {
                double wide = y < chip ? 0.35 + 0.65 * y / chip : y < knee ? 1 : 1 - (y + 0.5 - knee) / (p.h - knee);
                wide *= mid * (0.8 + 0.2 * Math.min(1, y / knee));
                for (int x = 0; x < p.w; x++) {
                    double s = x + 0.5 - mid;
                    if (Math.abs(s) > wide) {
                        p.set(x, y, 0);
                        continue;
                    }
                    double tone = (s > 0 ? 0.48 : 0.24) + 0.13 * Math.sin(seed * 2.6);
                    // Inner facets meet in a line that is not quite in the middle.
                    double inner = wide * (0.42 + 0.2 * Math.sin(seed * 2.3 + (s > 0 ? 1 : 0)));
                    tone += Math.abs(s) < inner ? 0.12 : 0;
                    tone += y > knee ? (s > 0 ? -0.22 : 0.2) : y < chip ? 0.16 : 0;
                    double cut = Math.floorMod((int) (y * 0.55 + s * (s > 0 ? 1.2 : -0.8)) + seed * 3, 9);
                    tone += cut == 0 ? 0.14 : cut == 5 ? -0.1 : 0;
                    if (s > 0 && s < 1) {
                        tone = (y + seed) % 7 < 5 ? 0.86 : 0.7;
                    } else if (wide - Math.abs(s) < 1) {
                        tone = s < 0 ? 0.05 : y < knee ? 0.62 : 0.86;
                    }
                    double past = Math.abs(y + s * 0.8 - band * p.h);
                    tone += past < 1.6 ? 0.45 : past < 3 ? 0.2 : 0;
                    p.set(x, y, Pix.tone(ice, tone));
                }
            }
        }

        private static double band(double time, int i) {
            double t = time / 3.6 - i * 0.07;
            return (t - Math.floor(t)) * 3.2 - 0.3;
        }

        @Override
        public void repaint(double time, Paper paper) {
            for (int i = 0; i < blades.length; i++) {
                paint(blades[i].sheet.art, i, band(time, i));
                paper.paint(blades[i].sheet);
            }
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            rig.set(pose);
            for (int side = -1; side <= 1; side += 2) {
                rig.side = side;
                for (int i = 0; i < blades.length; i++) {
                    Plume p = blades[i];
                    boolean main = i < LONG;
                    // The crystals drift apart and close up again, one after the other.
                    double drift = 0.5 + 0.5 * Math.sin(pose.time * 1.3 - p.f * 4) + 0.6 * pose.air * rig.rising(0.6);
                    p.from = main ? 5 + 3.2 * drift : -2.5 + 1.1 * drift;
                    if (!main) {
                        for (int face = -1; face <= 1; face += 2) {
                            p.back = 0.043 + face * (0.083 + 0.006 * (i % 2));
                            quill.draw(rig, p, on.solid(), 0.026, Colors.WHITE);
                        }
                        continue;
                    }
                    quill.draw(rig, p, on.solid(), 0.03, Colors.WHITE);
                    quill.light(rig, p, on.shine(), 0.036, 0x1CFFFFFF);
                    double band = band(pose.time, i);
                    if (band > 0.7 && band < 1.5) {
                        quill.tip(at);
                        double shine = bump((band - 0.7) / 0.8);
                        spark(on.soft(), at[0], at[1], at[2], 0.2 * shine, Colors.fade(light, shine));
                    }
                }
                rig.root(rig.arm + 0.04, at);
                rig.at(at[0], at[1] + 0.02, 0, at);
                stone(on.solid(), at[0], at[1], at[2], 0.36, 0.13, 0.5, ice[4]);
                glow(on.soft(), at[0], at[1], at[2], 0.4, Colors.fade(light, 0.3));
            }
        }
    }

    // ---- leather ----

    /** Finger bones with claws and a membrane between them that fills with air. */
    private static final class Leathery implements Piece {
        private static final double[] FINGERS = {0.44, 0.63, 0.82, 1};
        private static final double[] LENGTHS = {31, 36, 41, 45};
        private final Rig rig = new Rig(0.27, 0.34, 0.03, 0.44, 1.25);
        private final Quill quill = new Quill();
        private final Skin membrane;
        private final Skin arm;
        private final Plume[] fingers = new Plume[FINGERS.length];
        private final Plume thumb;

        Leathery(Dye dye, Paper paper) {
            int[] hide = dye.main(0xB02A35, 8);
            int[] bone = Pix.ramp(0x4C3A42, 8);
            int[] claw = Pix.ramp(0xE6D3A8, 6);
            rig.design();
            membrane = new Skin(rig, -4, -40, 60, 72, 3);
            paintMembrane(hide);
            membrane.done(paper, 3);
            arm = new Skin(rig, -4, -24, 30, 30, 3);
            for (int y = 0; y < arm.art.h; y++) {
                for (int x = 0; x < arm.art.w; x++) {
                    double[] at = arm.place(rig, x, y);
                    double thick = 3.4 - 2.2 * at[0] / rig.arm + 1.2 * bump((at[0] / rig.arm - 0.3) / 0.4);
                    if (at[0] < rig.arm && Math.abs(at[2]) < 0.9 && Math.abs(at[1] + 0.5) < thick) {
                        double tone = 0.5 - 0.32 * (at[1] + 0.5) / thick - ((int) (at[0] * 60) % 5 == 0 ? 0.16 : 0);
                        arm.art.set(x, y, Pix.tone(bone, tone + 0.12 * (Noise.at(x * 31 + y, 610) - 0.5)));
                    }
                }
            }
            arm.art.rim(0.45);
            arm.done(paper, 3);
            for (int i = 0; i < fingers.length; i++) {
                fingers[i] = new Plume(paper.sheet(finger((int) LENGTHS[i] + 3, bone, claw), 5), FINGERS[i]);
                fingers[i].flex = 0.1;
                fingers[i].hook = 2.5;
                fingers[i].twist = 0;
            }
            thumb = new Plume(paper.sheet(finger(10, bone, claw), 5), 0.6);
            thumb.hard = true;
            thumb.turn = 2.1;
            thumb.from = 1;
        }

        /** A thin bone with two knuckles that ends in a claw. */
        private static Pix finger(int h, int[] bone, int[] claw) {
            Pix p = new Pix(5, h);
            for (int y = 0; y < h; y++) {
                double t = (double) y / h;
                boolean nail = y >= h - 4;
                double knuckle = bump((t + 0.09) / 0.18) + bump((t - 0.36) / 0.1) + bump((t - 0.68) / 0.08);
                double wide = nail ? (h - y) * 0.42 : 1.35 - 0.55 * t + 0.95 * knuckle;
                double middle = 2.5 - (nail ? (y - h + 4) * 0.3 : 0);
                for (int x = 0; x < 5; x++) {
                    double s = (x + 0.5 - middle) / wide;
                    if (Math.abs(s) <= 1) {
                        double tone = 0.55 + 0.3 * s + 0.2 * knuckle - (s < -0.7 ? 0.25 : 0);
                        p.set(x, y, Pix.tone(nail ? claw : bone, tone));
                    }
                }
            }
            return p;
        }

        /** How far the membrane reaches at f, in pixels: it is stretched between the fingers and hangs in between. */
        private static double reach(double f) {
            if (f < FINGERS[0]) {
                double t = f / FINGERS[0];
                return 25 + (LENGTHS[0] - 25) * t - 5 * Math.sin(Math.PI * t);
            }
            for (int i = 1; i < FINGERS.length; i++) {
                if (f <= FINGERS[i]) {
                    double t = (f - FINGERS[i - 1]) / (FINGERS[i] - FINGERS[i - 1]);
                    return LENGTHS[i - 1] + (LENGTHS[i] - LENGTHS[i - 1]) * t - 6 * Math.pow(Math.sin(Math.PI * t), 0.8);
                }
            }
            return LENGTHS[LENGTHS.length - 1];
        }

        /** 0 on a finger or on the arm's end, 1 in the middle between two. */
        private static double between(double f) {
            double before = 0;
            for (double next : FINGERS) {
                if (f <= next) {
                    return Math.sin(Math.PI * (f - before) / (next - before));
                }
                before = next;
            }
            return 0;
        }

        private void paintMembrane(int[] hide) {
            Pix p = membrane.art;
            for (int y = 0; y < p.h; y++) {
                for (int x = 0; x < p.w; x++) {
                    double[] at = membrane.place(rig, x, y);
                    double f = at[0];
                    double r = at[1];
                    double reach = reach(f);
                    double torn = 1.6 * Noise.flat(f * 46, 0, 620) + (Noise.at((int) (f * 40), 621) > 0.9 ? 4 : 0);
                    if (Math.abs(at[2]) > 0.8 || r < -1 || r > reach - torn) {
                        continue;
                    }
                    double open = between(f);
                    double t = r / reach;
                    // Light shines through where the skin is thin.
                    double tone = 0.34 + 0.3 * open * Math.min(1, t * 1.6) - 0.12 * Math.max(0, 1 - r / 5);
                    tone += 0.16 * (Noise.cloud(x * 0.1, y * 0.1, 622) - 0.5);
                    // Folds run along with the fingers, veins branch off towards the edge.
                    double fold = Math.sin(f * 52 + 0.6 * Math.sin(r * 0.15));
                    tone += fold > 0.55 && t > 0.2 ? 0.12 : 0;
                    double width = r * 1.6 + 6;
                    double vein = Math.abs(Math.sin((f * 11 + 0.25 * Math.sin(r * 0.25 + f * 20)) * Math.PI)) * width / 22;
                    double twig = Math.abs(r - open * 6 - Math.round((r - open * 6) / 9) * 9);
                    boolean grown = Noise.at((int) (f * 11 + 0.5) + (int) (r / 9) * 9, 623) > 0.45;
                    if (vein < 0.09 && t > 0.12 || twig < 0.5 && t > 0.25 && grown) {
                        tone -= 0.2;
                    }
                    double rim = reach - torn - r;
                    tone += rim < 1 ? -0.24 : rim < 2 ? 0.16 : 0;
                    p.set(x, y, Pix.tone(hide, tone));
                }
            }
            // A few old holes.
            for (double[] h : new double[][] {{0.55, 0.7, 1.3}, {0.73, 0.55, 0.8}, {0.24, 0.68, 1}}) {
                double[] r = new double[4];
                rig.root(h[0], r);
                double d = reach(h[0]) * h[1];
                double cx = membrane.x(r[0]) + r[2] * d;
                double cy = membrane.y(r[1]) - r[3] * d;
                p.disc(cx, cy, h[2] + 1, Pix.tone(hide, 0.16));
                p.disc(cx, cy, h[2], 0);
            }
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            rig.set(pose);
            for (int side = -1; side <= 1; side += 2) {
                rig.side = side;
                double puff = 0.05 + 0.03 * Math.sin(pose.time * 1.7 + side) + 0.05 * pose.fall + 0.05 * pose.speed;
                membrane.puff = puff - 0.13 * rig.rising(0.7);
                membrane.ripple = 0.012 + 0.02 * pose.speed + 0.012 * pose.air;
                membrane.wave = pose.time * (5 + 6 * pose.speed);
                membrane.draw(rig, on.solid(), 0, 0.014, Colors.WHITE);
                arm.draw(rig, on.solid(), 0, 0.11, Colors.WHITE);
                for (Plume p : fingers) {
                    quill.draw(rig, p, on.solid(), 0.06, Colors.WHITE);
                }
                quill.draw(rig, thumb, on.solid(), 0.08, Colors.WHITE);
            }
        }
    }

    // ---- scales of a butterfly ----

    private static final class Fluttering implements Piece {
        private static final double[][] FORE = {{0, 3}, {7, 14}, {17, 26}, {29, 34}, {38, 35}, {42, 29}, {40, 21}, {36, 13},
            {31, 6}, {22, 0}, {10, -3}, {0, -2}};
        private static final double[][] HIND = {{0, 2}, {12, 3}, {24, 1}, {32, -5}, {34, -13}, {31, -20}, {27, -24},
            {27, -31}, {29, -37}, {26, -41}, {22, -37}, {21, -29}, {15, -29}, {7, -25}, {2, -15}};
        private final Cloth cloth = new Cloth(9, 9);
        private final Pix[] wings = new Pix[2];
        private final Sheet[] sheets = new Sheet[2];
        private final Voxels body;
        private final int light;
        private final double[] point = new double[3];
        private double side;
        private double bank;
        private double speed;

        Fluttering(Dye dye, Paper paper) {
            light = dye.light(0x7FE6FF);
            int[] inner = dye.main(0x2FC4E8, 8);
            int[] outer = dye.own() ? Pix.ramp(0x7A3FE0, 8) : dye.main(0, 8);
            int[] fur = Pix.ramp(0x3A2C66, 7);
            body = Voxels.of(-3, 1, 4, 3, 15, 8, (x, y, z) -> thorax(x, y, z, fur));
            for (int i = 0; i < 2; i++) {
                wings[i] = paint(i == 0 ? FORE : HIND, i == 0, inner, outer);
                sheets[i] = paper.sheet(wings[i], 5);
            }
        }

        /** The furry part of the back that carries the wings. */
        private static int thorax(double x, double y, double z, int[] fur) {
            double d = Math.hypot(x / 2.4, Math.hypot((y - 7) / 6.5, (z - 4) / 3.4));
            double tuft = Noise.at((int) Math.floor(x) * 7 + (int) Math.floor(z) * 31 + (int) Math.floor(y), 630);
            double tone = 0.62 - 0.04 * y + 0.35 * (tuft - 0.5) + (Math.floor(y) % 4 == 0 ? 0.2 : 0);
            return d > 0.85 + 0.3 * tuft ? 0 : Pix.tone(fur, tone);
        }

        /** Rounds a shape off by cutting its corners. */
        private static double[][] rounded(double[][] p) {
            double[][] out = new double[p.length * 2][];
            for (int i = 0; i < p.length; i++) {
                double[] a = p[i];
                double[] b = p[(i + 1) % p.length];
                out[i * 2] = new double[] {mix(a[0], b[0], 0.25), mix(a[1], b[1], 0.25)};
                out[i * 2 + 1] = new double[] {mix(a[0], b[0], 0.75), mix(a[1], b[1], 0.75)};
            }
            return out;
        }

        private static double border(double[][] p, double x, double y) {
            double least = 1e9;
            for (int i = 0; i < p.length; i++) {
                double[] a = p[i];
                double[] b = p[(i + 1) % p.length];
                double dx = b[0] - a[0];
                double dy = b[1] - a[1];
                double t = Math.clamp(((x - a[0]) * dx + (y - a[1]) * dy) / Math.max(1e-9, dx * dx + dy * dy), 0, 1);
                double ox = x - a[0] - dx * t;
                double oy = y - a[1] - dy * t;
                least = Math.min(least, ox * ox + oy * oy);
            }
            return Math.sqrt(least);
        }

        private static Pix paint(double[][] corners, boolean fore, int[] inner, int[] outer) {
            double[][] shape = rounded(rounded(corners));
            Pix p = new Pix(43, fore ? 40 : 45);
            int top = fore ? 36 : 3;
            int[] ink = {0xFF0A0716, 0xFF140E28, 0xFF21183E, 0xFF322656};
            int[] gold = Pix.ramp(0xFFB13C, 6);
            double[] veins = fore ? new double[] {-4, 8, 19, 29, 39, 49, 60}
                    : new double[] {-74, -61, -50, -40, -29, -17, -4};
            for (int y = 0; y < p.h; y++) {
                for (int x = 0; x < p.w; x++) {
                    double out = x + 0.5;
                    double up = top - y - 0.5;
                    if (!Pix.inside(shape, out, up)) {
                        continue;
                    }
                    double rim = border(shape, out, up);
                    double r = Math.hypot(out, up);
                    double angle = Math.toDegrees(Math.atan2(up, out + 1));
                    int cell = 0;
                    double line = 99;
                    for (int k = 0; k < veins.length; k++) {
                        cell += angle > veins[k] ? 1 : 0;
                        line = Math.min(line, Math.abs(angle - veins[k]) * Math.PI / 180 * r);
                    }
                    // The dark margin is wide on the outside and thin along the front and towards the body.
                    double wide = 4 * smooth(14, 26, r) + 1.1;
                    double middle = cell < veins.length && cell > 0 ? (veins[cell] + veins[cell - 1]) / 2 : 99;
                    double off = Math.abs(angle - middle) * Math.PI / 180 * r;
                    double bow = off * off * 0.12;
                    int color;
                    if (rim < 1) {
                        color = ink[0];
                    } else if (rim < wide - bow + 1.2) {
                        double dot = Math.hypot(off, rim - 2.9);
                        color = dot < 1.15 && r > 17 ? 0xFFFFF6E0 : rim > wide - bow ? ink[2] : ink[1];
                        if (!fore && dot < 1.5 && r > 17) {
                            color = Pix.tone(gold, dot < 0.8 ? 0.95 : 0.6);
                        }
                    } else if (line < 0.55 && r > 9) {
                        color = r > 15 ? ink[1] : Pix.tone(inner, 0.22);
                    } else {
                        double t = r / (fore ? 44 : 36);
                        // Each cell is brightest in its middle and turns from one colour to the other in steps.
                        double tone = 0.78 - 0.1 * off - 0.42 * Math.max(0, 1 - r / 9) + (((x + y) & 3) == 0 ? -0.06 : 0);
                        tone += rim - wide + bow < 3 ? 0.16 : 0;
                        double turn = t + 0.035 * ((x + y * 2) % 4 - 1.5) + 0.05 * Math.sin(cell * 2.4);
                        color = Pix.tone(turn > 0.62 ? outer : inner, tone - (turn > 0.5 && turn < 0.62 ? 0.2 : 0));
                    }
                    // A golden drop at the end of each cell's light part.
                    double drop = Math.hypot(off, (r - (fore ? 24 : 20)) * 0.7);
                    if (cell > 0 && cell < veins.length && rim > wide + 0.5 && drop < 2) {
                        color = drop < 1.2 ? Pix.tone(gold, 0.95 - 0.3 * drop) : ink[2];
                    }
                    p.set(x, y, color);
                }
            }
            return p;
        }

        private void at(boolean fore, double out, double up, double turn, double fold, double drop, double back,
                        double[] to) {
            double far = Math.hypot(out, up);
            double c = Math.cos(turn);
            double n = Math.sin(turn);
            double x = out * c - up * n;
            double y = out * n + up * c;
            // The outer part follows a moment later.
            double a = fold - drop * far * far;
            double beside = 0.045 + x * Math.cos(a);
            to[0] = side * (beside - back * Math.sin(a));
            to[1] = (fore ? 0.2 : 0.25) - y - bank * side * x;
            // The long lower ends trail behind the legs.
            double trail = Math.max(0, to[1] - 0.45) * (0.12 + 0.75 * speed);
            to[2] = back * Math.cos(a) + trail + room(beside, to[1], 0.18 + x * Math.sin(a));
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            double open = Math.max(0, pose.open[1]);
            double calm = (1 - pose.speed) * (1 - pose.air);
            // Slow breathing on the ground with a quick double beat now and then, a light flutter in the air.
            double twitch = calm * bump((pose.time % 5.3 - 2) / 0.8) * Math.sin(pose.time * 19);
            double phase = pose.beat * 1.7;
            bank = pose.swayX * 0.9;
            speed = pose.speed;
            body.draw(on.solid(), null);
            for (int s = -1; s <= 1; s += 2) {
                side = s;
                for (int i = 0; i < 2; i++) {
                    boolean fore = i == 0;
                    double later = phase - (fore ? 0 : 0.7);
                    double flap = pose.air * (1 - 0.75 * pose.fall);
                    double fold = mix(mix(38, 64, pose.speed), mix(26, 16, pose.fall), Math.min(1, open))
                            + 34 * flap * Math.sin(later) + 7 * calm * Math.sin(pose.time * 1.1) + 16 * twitch
                            + (4 + 5 * pose.speed) * (1 - pose.air) * Math.sin(later) - 40 * side * pose.swayX;
                    double drop = Math.toRadians(17 * flap * Math.cos(later) + 5 * twitch + 25 * pose.swayY);
                    double turn = fore ? mix(-30, 2, Math.min(1.1, open)) - 6 * pose.speed + 5 * flap * Math.sin(later)
                            : mix(-9, 3, open) - 3 * flap * Math.sin(later);
                    fold = Math.toRadians(Math.max(8, fold));
                    turn = Math.toRadians(turn + 9 * pose.fall - 10 * pose.crouch);
                    int top = fore ? 36 : 3;
                    for (int k = 0; k < (cloth.across + 1) * (cloth.down + 1); k++) {
                        int cx = k % (cloth.across + 1);
                        int cy = k / (cloth.across + 1);
                        double out = (double) cx / cloth.across * wings[i].w * PX;
                        double up = (top - (double) cy / cloth.down * wings[i].h) * PX;
                        at(fore, out, up, turn, fold, drop, fore ? 0.012 : -0.012, point);
                        cloth.put(cx, cy, point);
                    }
                    cloth.draw(sheets[i], on.solid(), 0.018, Colors.WHITE);
                    cloth.drawFaces(sheets[i], on.shine(), 0.022, 0x30FFFFFF);
                }
                dust(pose, on);
            }
        }

        private void dust(Motion.Pose pose, Layers on) {
            for (int i = 0; i < 8; i++) {
                int id = i + (side > 0 ? 50 : 0);
                double age = pose.time / (1.6 + Noise.at(id, 640)) + Noise.at(id, 641);
                int round = (int) age * 43 + id;
                double t = age - Math.floor(age);
                double x = side * (0.3 + 0.6 * Noise.at(round, 642)) + 0.05 * Math.sin(t * 8 + id);
                double y = -0.1 + 0.8 * Noise.at(round, 643) + 0.45 * t;
                double z = 0.35 + 0.35 * Noise.at(round, 644) + 0.9 * pose.speed * t;
                double shine = bump(t) * (0.6 + 0.4 * Math.sin(pose.time * 14 + id));
                spark(on.soft(), x, y, z, 0.07, Colors.fade(light, shine));
            }
        }
    }

    // ---- metal ----

    /** Armoured plates on a folding frame, with engines. */
    private static final class Mechanical implements Piece {
        private static final int COUNT = 6;
        private final Rig rig = new Rig(0.28, 0.3, 0.1, 0.5, 1.35);
        private final Quill quill = new Quill();
        private final Plume[] plates = new Plume[COUNT];
        private final int[] lengths = {18, 23, 28, 33, 37, 34};
        private final Sheet[] grooves = new Sheet[COUNT];
        private final Skin frame;
        private final Voxels pack;
        private final Voxels nozzle;
        private final Sheet jet;
        private final int light;
        private final int[] beam;
        private final double[] at = new double[4];

        Mechanical(Dye dye, Paper paper) {
            int[] shell = dye.main(0xD9E0EA, 8);
            int[] steel = Pix.ramp(0x56606F, 8);
            int[] mark = Pix.ramp(0xFF8A2A, 6);
            light = 0xFF4FE3FF;
            beam = new int[] {0xFF0E3C78, 0xFF1C78C8, 0xFF38C0F0, 0xFF9CF2FF, 0xFFFFFFFF};
            for (int i = 0; i < COUNT; i++) {
                plates[i] = new Plume(paper.sheet(plate(12, lengths[i], i, shell, steel, mark), 3), (i + 0.7) / COUNT);
                plates[i].hard = true;
                plates[i].twist = 0.016;
                plates[i].back = 0.04 - i * 0.018;
                Pix line = new Pix(12, lengths[i]);
                line.rect(8, 7, 1, lengths[i] - 13, Colors.WHITE);
                grooves[i] = paper.sheet(line, 3);
            }
            rig.design();
            frame = new Skin(rig, -4, -20, 32, 28, 3);
            for (int y = 0; y < frame.art.h; y++) {
                for (int x = 0; x < frame.art.w; x++) {
                    double[] p = frame.place(rig, x, y);
                    double along = p[0] < rig.arm ? p[0] / rig.arm * 2 : 2 + (p[0] - rig.arm);
                    double joint = Math.min(Math.abs(along - 1), Math.min(Math.abs(along - 1.95), along));
                    double wide = joint < 0.17 ? 3.3 : 2.1;
                    if (Math.abs(p[2]) > 0.8 || Math.abs(p[1]) > wide || p[0] > 0.93) {
                        continue;
                    }
                    double tone = 0.5 - 0.28 * p[1] / wide;
                    boolean seam = Math.floorMod((int) Math.round(along * 14), 5) == 0;
                    int color = Pix.tone(joint < 0.17 ? steel : shell, tone + (joint < 0.17 ? 0 : 0.1) - (seam ? 0.25 : 0));
                    if (joint < 0.07 && Math.abs(p[1]) < 1) {
                        color = Pix.tone(mark, 0.7);
                    }
                    frame.art.set(x, y, color);
                }
            }
            frame.art.rim(0.5);
            frame.done(paper, 3);
            pack = Voxels.of(-6, 1, 4, 6, 15, 10, (x, y, z) -> pack(x, y, z, shell, steel));
            nozzle = Voxels.of(-3, 0, -3, 3, 5, 3, (x, y, z) -> {
                double r = Math.hypot(x, z);
                double wide = y < 1 ? 1.6 : 1.7 + y * 0.28;
                return r > wide || y > 3 && r < 1.7 ? 0
                        : y > 3 && r < 2.2 ? beam[2]
                        : Voxels.grain(steel, 0.62 - 0.07 * y + (y % 2 < 1 ? 0.12 : -0.05), x, y, z, 0.05);
            });
            Pix full = new Pix(9, 20);
            full.rect(0, 0, 9, 20, Colors.WHITE);
            jet = paper.sheet(full, 5);
        }

        private static int pack(double x, double y, double z, int[] shell, int[] steel) {
            double side = Math.abs(x);
            double cut = Math.max(side + Math.max(0, 3 - y) * 0.8, side + Math.max(0, y - 11) * 0.7);
            double deep = 9.6 - Math.max(0, side - 2) * 0.9;
            if (cut > 5.6 || z > deep) {
                return 0;
            }
            boolean panel = side > 2.2 && y > 3 && y < 12;
            double r = Math.hypot(x, y - 6);
            if (z > deep - 1.2 && r < 2.2) {
                return r < 1.3 ? 0xFFB6F6FF : 0xFF2A9AD8;
            }
            double tone = 0.66 - 0.03 * y + (z > deep - 1 ? 0.1 : 0) - (Math.floor(y) == 8 ? 0.22 : 0);
            return Voxels.grain(panel ? shell : steel, tone, x, y, z, 0.06);
        }

        /** A long armour plate: slanted end, a dark groove for the light, panel lines, rivets and a warning mark. */
        private static Pix plate(int w, int h, int seed, int[] shell, int[] steel, int[] mark) {
            Pix p = new Pix(w, h);
            int groove = w - 4;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    // The end is cut at a slant and the root is narrower.
                    if (y > h - 1 - (w - 1 - x) * 0.9 || y < 4 && (x < 2 || x > w - 3) || x == 0 && y > h * 0.6) {
                        continue;
                    }
                    double tone = 0.72 - 0.035 * Math.abs(x - 7) - 0.1 * y / h;
                    int[] ramp = shell;
                    boolean seam = y == h / 3 || y == h / 3 + 9 && x < groove;
                    if (y < 5) {
                        ramp = steel;
                        tone = 0.5 + (y % 2 == 0 ? 0.14 : -0.1);
                    } else if (x == groove && y > 6 && y < h - 6) {
                        ramp = steel;
                        tone = 0.05;
                    } else if (seam) {
                        tone = 0.3;
                    } else if (y == h / 3 + 1 || y == h / 3 + 10 && x < groove) {
                        tone += 0.2;
                    } else if (y > h / 3 + 2 && y < h / 3 + 6 && x > 1 && x < groove - 1) {
                        ramp = (x + y) % 4 < 2 ? mark : steel;
                        tone = ramp == mark ? 0.7 : 0.15;
                    }
                    if ((y == h / 3 + 12 || y == h / 3 - 2) && x == 3 && ramp == shell) {
                        tone = 0.36;
                    }
                    p.set(x, y, Pix.tone(ramp, tone + 0.05 * (Noise.at(x / 2 * 31 + y / 3 + seed * 99, 650) - 0.5)));
                }
            }
            p.rim(0.45);
            return p;
        }

        @Override
        public void repaint(double time, Paper paper) {
            Pix p = jet.art;
            for (int y = 0; y < p.h; y++) {
                double t = (y + 0.5) / p.h;
                for (int x = 0; x < p.w; x++) {
                    double wide = 4.2 * (1 - t) * (0.85 + 0.15 * Math.sin(y * 1.3 - time * 40));
                    double rough = Noise.at((int) (y * 0.5 - time * 14) * 13 + x, 651);
                    double in = 1 - Math.abs(x - 4) / wide - 0.6 * rough * t - 0.95 * t * t;
                    // Rings of brighter gas, as behind a real engine.
                    double ring = Math.max(0, Math.sin(y * 1.1 - 0.6)) * 0.25;
                    int color = Pix.tone(beam, in * 0.9 + ring + 0.2 * (1 - t));
                    p.c[y * p.w + x] = in < 0.05 ? 0 : Colors.fade(color, 0.35 + 0.5 * in);
                }
            }
            paper.paint(jet);
            // Energy runs through the grooves, one plate after the other.
            for (int i = 0; i < COUNT; i++) {
                Pix line = grooves[i].art;
                for (int y = 7; y < line.h - 6; y++) {
                    double run = Math.max(0, Math.sin(y * 0.24 - time * 4 + i * 0.9));
                    line.set(8, y, Pix.tone(beam, 0.3 + 0.7 * run * run));
                }
                paper.paint(grooves[i]);
            }
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            rig.set(pose);
            pack.draw(on.solid(), null);
            double pulse = 0.5 + 0.5 * Math.sin(pose.time * 2.4);
            glow(on.soft(), 0, 0.19, 0.33, 0.24, Colors.fade(light, 0.3 + 0.2 * pulse));
            double thrust = 0.24 + 0.1 * pulse + 0.7 * Math.max(pose.air * (1 - 0.8 * pose.fall), pose.speed * 0.8);
            for (int side = -1; side <= 1; side += 2) {
                rig.side = side;
                engine(side, thrust, 0.35 + 0.5 * pose.speed, on);
                for (int i = 0; i < COUNT; i++) {
                    Plume p = plates[i];
                    // Folded plates are pulled in; they slide out one after the other.
                    double out = Math.clamp(Math.max(pose.open[Math.min(3, i / 2 + 1)], pose.speed * 0.7), 0, 1.15);
                    p.from = -1 - (i < 4 ? 0 : 5 * (1 - out)) + 3 * out;
                    quill.draw(rig, p, on.solid(), 0.036, Colors.WHITE);
                    quill.cloth.drawFaces(grooves[i], on.shine(), 0.04, Colors.WHITE);
                    lamp(p, pose, on, i);
                }
                frame.draw(rig, on.solid(), 0, 0.17, Colors.WHITE);
            }
        }

        private void engine(int side, double thrust, double lean, Layers on) {
            Brush b = on.solid().placed(side * 0.13, 0.44, 0.235, 0, -side * 0.12);
            nozzle.draw(b, q -> {
                double y = q[1];
                q[1] = y * Math.cos(lean) - q[2] * Math.sin(lean);
                q[2] = y * Math.sin(lean) + q[2] * Math.cos(lean);
            });
            for (int k = 0; k < 2; k++) {
                int across = 2 * k - 1;
                jet.draw(on.shine().placed(side * 0.13, 0.44, 0.235, 0, -side * 0.12), 0, 0xD0FFFFFF, (x, y, depth, to) -> {
                    double wide = (x - 4.5) * PX * 0.9;
                    double y0 = 0.14 + y * PX * thrust;
                    double z0 = wide * across * 0.7;
                    to[0] = wide * 0.7;
                    to[1] = y0 * Math.cos(lean) - z0 * Math.sin(lean);
                    to[2] = y0 * Math.sin(lean) + z0 * Math.cos(lean);
                });
            }
            double end = 0.16 + 0.2 * thrust;
            glow(on.soft(), side * (0.13 + 0.12 * end), 0.44 + end * Math.cos(lean), 0.235 + end * Math.sin(lean),
                    0.16 + 0.2 * thrust, Colors.fade(light, 0.55));
        }

        /** The glowing groove of a plate and the lamp at its end, which blink one after the other. */
        private void lamp(Plume p, Motion.Pose pose, Layers on, int i) {
            quill.spot(8.5, p.sheet.art.h - 7, 0, at);
            double turn = (pose.time * 0.8 - i * 0.09) % 1;
            double blink = turn < 0.12 ? 1 : 0.12;
            cube(on.solid(), at[0], at[1], at[2], 0.03, Colors.mix(0xFF6B8794, 0xFFD8FBFF, blink));
            glow(on.soft(), at[0], at[1], at[2], 0.13, Colors.fade(light, blink * 0.7));
        }
    }

    // ---- swords ----

    /** Two sheathed swords crossed on the back. */
    private static final class Swords implements Piece {
        private final Voxels sword;
        private final Voxels tassel;
        private final Voxels strap;
        /** The line a soft thing hangs along: x, y, z and how far it is lifted to the back. */
        private final double[][] path = new double[9][4];

        Swords(Dye dye) {
            int[] lacquer = dye.main(0x9A1B2E, 8);
            int[] wrap = Pix.ramp(0x2B2A3A, 7);
            int[] skin = Pix.ramp(0xE8E0CC, 6);
            int[] gold = Pix.ramp(0xE0A83A, 7);
            sword = Voxels.of(-5, -15, -4, 7, 34, 4, (x, y, z) -> sword(x, y, z, lacquer, wrap, skin, gold));
            tassel = Voxels.of(-2, 0, -2, 2, 13, 2, (x, y, z) -> {
                double r = Math.hypot(x, z);
                if (y < 5) {
                    return r < 0.8 ? Pix.tone(gold, 0.5 + (Math.floor(y) % 2 == 0 ? 0.15 : -0.15)) : 0;
                }
                if (y < 7) {
                    return r < 1.7 ? Pix.tone(gold, 0.75 - 0.12 * (y - 5)) : 0;
                }
                boolean strand = Noise.at((int) Math.floor(x) * 7 + (int) Math.floor(z), 660) * 3 > y - 10;
                return r < 1.7 && strand ? Voxels.grain(lacquer, 0.72 - 0.06 * (y - 7), x, y / 4, z, 0.3) : 0;
            });
            strap = Voxels.of(-9, 2, 4, 9, 22, 7, (x, y, z) -> {
                double across = Math.abs(Math.abs(x) - Math.abs(y - 12));
                double r = Math.hypot(x, y - 12);
                if (r < 3.4) {
                    return r < 1.6 ? 0 : Pix.tone(gold, 0.6 - 0.1 * (y - 12) / 3);
                }
                return z < 5 && across < 1.6 && Math.abs(x) < 8 ? Voxels.grain(wrap, 0.55 - 0.1 * across, x, y, z, 0.12) : 0;
            });
        }

        private static int sword(double x, double y, double z, int[] lacquer, int[] wrap, int[] skin, int[] gold) {
            double bow = 0.0035 * (y - 6) * (y - 6);
            double s = x - bow;
            double wide = Math.abs(s);
            double deep = Math.abs(z);
            double light = 0.62 - 0.1 * s + 0.05 * z;
            if (y < -1) {
                if (wide > 1.7 || deep > 1.2) {
                    return 0;
                }
                if (y < -13 || y > -3) {
                    return Pix.tone(gold, light + 0.12);
                }
                // The wrapping leaves small diamonds open.
                double thread = Math.floorMod((int) Math.floor(y + s), 2) == 0 ? 0.1 : -0.08;
                double knot = Math.abs(Math.floorMod((int) Math.floor(y), 4) - 1.5) + wide * 0.9;
                return knot < 1.6 && deep > 0.5 ? Pix.tone(skin, light + 0.15)
                        : Voxels.grain(wrap, light + thread, s, y, z, 0.05);
            }
            if (y < 0) {
                double r = Math.hypot(s, z * 1.5);
                return r > 4 ? 0 : Pix.tone(gold, r > 3 ? 0.85 : Math.abs(r - 2.3) < 0.5 ? 0.2 : 0.55);
            }
            if (wide > 1.9 || deep > 1.3 || y > 33) {
                return 0;
            }
            if (y < 2 || y > 30 || y > 8 && y < 9 || y > 11 && y < 12) {
                return Pix.tone(gold, light + 0.1);
            }
            if (y > 9 && y < 11) {
                return Pix.tone(wrap, light + 0.1);
            }
            // Golden petals scattered on the lacquer.
            int row = Math.floorMod((int) Math.floor(y), 6);
            boolean petal = y > 13 && (row == 1 && wide < 0.6 || row == 2 && wide < 1.4 && wide > 0.4 || row == 4 && s > 1);
            return petal ? Pix.tone(gold, 0.8)
                    : Voxels.grain(lacquer, light - 0.006 * y + (s > 0.8 ? 0.12 : 0), s, y, z, 0.05);
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            strap.draw(on.solid(), null);
            sword(pose, on, -1);
            sword(pose, on, 1);
        }

        private void sword(Motion.Pose pose, Layers on, int side) {
            double rattle = pose.speed * 1.6 * Math.sin(pose.beat * 2 + side) + 1.2 * Math.sin(pose.time * 1.1 + side);
            double angle = side * Math.toRadians(46 + rattle - 5 * pose.crouch - 26 * pose.swayY) + pose.swayX * 0.3;
            double c = Math.cos(angle);
            double n = Math.sin(angle);
            double middle = 9 * PX;
            double hop = 0.37 - 0.12 * pose.swayY;
            // At a run the whole sword tips over, so that its lower end stays behind the arms.
            double lean = Math.min(0.42, 0.04 + 0.36 * pose.speed + 0.26 * pose.fall);
            double depth = (side > 0 ? 0.36 : 0.27) + 0.16 * lean;
            sword.draw(on.solid(), p -> {
                double x = p[0] * side;
                double y = p[1] - middle;
                p[0] = x * c - y * n;
                p[1] = hop + x * n + y * c;
                p[2] += depth + lean * (x * n + y * c);
            });
            double top = -15.5 * PX - middle;
            double low = 17 * PX - middle;
            hang(pose, on, top, 1, side, c, n, hop, depth + lean * top * c);
            hang(pose, on, low, 0.8, side + 5, c, n, hop, depth + 0.07 + lean * low * c);
        }

        /** Ties a tassel to a place along the sword. */
        private void hang(Motion.Pose pose, Layers on, double along, double size, int seed, double c, double n, double hop,
                          double depth) {
            swing(pose, -along * n, hop + along * c, depth, 0.4 * size, seed);
            tassel.draw(on.solid(), p -> beside(p[1] / 0.4, p[0] * size, p[2] * size, p));
        }

        /** Lets something soft hang from a point: it gives way to the wind and to its own weight, the end most of all. */
        private void swing(Motion.Pose pose, double x, double y, double z, double length, int seed) {
            double step = length / (path.length - 1);
            double back = 4.5 * Math.max(-0.05, pose.swayZ) + 5 * Math.max(0, -pose.swayY) - 1.5 * Math.max(0, pose.swayY);
            for (int i = 0; i < path.length; i++) {
                double t = (double) i / (path.length - 1);
                double a = 0.05 + back * (0.55 + 0.45 * t) + 0.09 * Math.sin(pose.time * 1.9 - t * 2.4 + seed)
                        + (0.2 * pose.speed + 0.25 * pose.fall) * t * Math.sin(pose.time * 13 - t * 6 + seed);
                double b = 2.4 * pose.swayX * (0.4 + 0.6 * t) + 0.1 * Math.sin(pose.time * 1.4 - t * 2 + seed * 2);
                double[] p = path[i];
                p[0] = x;
                p[1] = y;
                p[2] = z;
                p[3] = Math.clamp(a, -0.1, 2.5);
                x += Math.sin(b) * step;
                y += Math.cos(b) * Math.cos(p[3]) * step;
                z += Math.cos(b) * Math.sin(p[3]) * step;
            }
        }

        /** A point next to the path: how far along it from 0 to 1, to the side, and to the back. */
        private void beside(double t, double across, double back, double[] to) {
            double at = Math.clamp(t, 0, 1) * (path.length - 1);
            int i = Math.min(path.length - 2, (int) at);
            double[] a = path[i];
            double[] b = path[i + 1];
            at -= i;
            double turn = mix(a[3], b[3], at);
            to[0] = mix(a[0], b[0], at) + across;
            to[1] = mix(a[1], b[1], at) - Math.sin(turn) * back;
            to[2] = mix(a[2], b[2], at) + Math.cos(turn) * back;
        }
    }
}
