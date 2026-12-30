package com.vinixy.vista.core;

import com.vinixy.vista.core.Piece.Layers;

/** Wings and other things on the back. */
final class Wings {
    /** Everything here is laid out in 1/32 of a block. */
    private static final double PX = 1 / 32.0;

    private Wings() {
    }

    static Piece make(Visuals.BackCosmetic kind, Dye dye, Paper paper) {
        return switch (kind) {
            case FEATHER_WINGS -> new Feathered(dye, paper);
            case PHOENIX_WINGS -> new Burning(dye, paper);
            case VOID_WINGS -> new Ragged(dye, paper);
            case CRYSTAL_WINGS -> new Frozen(dye, paper);
            case DRAGON_WINGS -> new Leathery("dragon", new double[] {33.5, 39, 44, 48.5}, true, dye, paper);
            case BAT_WINGS -> new Leathery("bat", new double[] {32, 37.5, 42, 46}, false, dye, paper);
            case BUTTERFLY_WINGS -> new Fluttering("butterfly", 0x7FE6FF, dye, paper);
            case MOTH_WINGS -> new Fluttering("moth", 0xA8FFCB, dye, paper);
            case SERAPH_WINGS -> new Seraphic(dye, paper);
            case MECHA_WINGS -> new Mechanical(dye, paper);
            case KATANAS -> new Swords(dye, paper);
            case SCYTHE -> new Scythe(dye, paper);
            case BLADE_WINGS -> Regalia.blades(dye, paper);
            case ANGEL_WINGS -> Blocky.wings("angel", 0xFFFFFFFF, 0, dye, paper);
            case RAVEN_WINGS -> Blocky.wings("raven", 0xFFFFFFFF, 0, dye, paper);
            case DEVIL_WINGS -> Blocky.wings("devil", 0xFFFFFFFF, 0, dye, paper);
            case BONE_WINGS -> Blocky.wings("grave", 0xFFFFFFFF, 0, dye, paper);
            case ASTRAL_WINGS -> Blocky.wings("astral", 0xFFB57CFF, 5, dye, paper);
            case EMBER_WINGS -> Blocky.wings("ember", 0xFFFF8A2A, 9, dye, paper);
            case SOUL_LANTERN -> Blocky.lantern(dye, paper);
            case SLIM_WINGS -> new Plain("slim-wing", 0.86, false, dye, paper);
            case SMALL_WINGS -> new Plain("small-wing", 0.88, false, dye, paper);
            case EDGE_WINGS -> new Plain("edge-wing", 0.9, false, dye, paper);
            case DEMON_WINGS -> new Plain("demon-wing", 0.84, false, dye, paper);
            case LINE_WINGS -> new Plain("line-wing", 0.88, true, dye, paper);
            case PIXEL_WINGS -> new Plain("pixel-wing", 0.88, false, dye, paper);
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
        /** For more than one pair: how large it is, turned up at the shoulder, moved down and moved to the back. */
        double size = 1;
        double tilt;
        double drop;
        double layer;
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
            double tc = Math.cos(tilt) * size;
            double ts = Math.sin(tilt) * size;
            double flat = out * tc - up * ts;
            up = out * ts + up * tc;
            out = flat;
            back += layer;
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
            double y = 0.16 + drop - h;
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

    /** A few points in space with a surface between them. Pictures and models can be laid on it. */
    private static final class Cloth implements Sheet.Bend {
        final int across;
        final int down;
        private final double[] p;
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

        /** Finds which way the cloth faces, for something of this size on it. Call it after all points are put. */
        Cloth over(double w, double h) {
            this.w = w;
            this.h = h;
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
            return this;
        }

        /** Only the two faces, for light that lies on something solid. */
        void drawFaces(Sheet sheet, Brush brush, double thick, int tint) {
            over(sheet.art.w, sheet.art.h);
            turned = -1;
            sheet.draw(brush, -thick, tint, this);
            turned = 1;
        }

        @Override
        public void at(double x, double y, double depth, double[] out) {
            depth *= turned;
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

    /** A model made in the plane of the spread wing. It follows the bones when they move. */
    private static final class Skin implements Voxels.Bend {
        final Sculpt model;
        private final double left;
        private final double top;
        private final double w;
        private final double h;
        private final Cloth cloth;
        private final double[][] hold;
        private final double[] r = new double[4];
        private final double[] point = new double[3];
        private double side;
        /** How far a membrane is blown to the back between the bones, and small waves running over it. */
        double puff;
        double ripple;
        double wave;

        /** left and top say where the part of the plane lies that holds the model: out from the shoulder and down from it. */
        Skin(Rig design, Sculpt model, int left, int top, int w, int h, int step) {
            this.model = model;
            this.left = left;
            this.top = top;
            this.w = w;
            this.h = h;
            cloth = new Cloth((w + step - 1) / step, (h + step - 1) / step);
            hold = new double[(cloth.across + 1) * (cloth.down + 1)][];
            design.design();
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

        /** Moves the model to where the wing is now. */
        Sculpt on(Rig rig) {
            for (int i = 0; i < hold.length; i++) {
                double[] h = hold[i];
                rig.root(h[0], r);
                double off = 0;
                if (puff != 0) {
                    double loose = Leathery.between(h[0]) * Math.min(1, Math.max(0, h[1]) * 2)
                            * smooth(0.12, 0.5, r[0] + r[2] * h[1]);
                    off = loose * (puff + ripple * Math.sin(h[1] * 9 - wave + h[0] * 12));
                }
                rig.at(r[0] + r[2] * h[1] - r[3] * h[2], r[1] + r[3] * h[1] + r[2] * h[2], off, point);
                cloth.put(i % (cloth.across + 1), i / (cloth.across + 1), point);
            }
            cloth.over(w, this.h);
            side = rig.side;
            return model.mirrored(side < 0);
        }

        void draw(Rig rig, Brush brush) {
            on(rig).draw(brush, this);
        }

        @Override
        public void at(double[] p) {
            cloth.at(p[0] / PX - left, p[1] / PX - top, p[2] * side, p);
        }
    }

    /** One long feather, blade or bone that is held by the arm and bends on its own. */
    private static final class Plume {
        final Sculpt model;
        final double f;
        /** How long the model is, and how long and wide it is worn. */
        final double length;
        final double size;
        double wide = 1;
        /** Distance from the arm to its root. */
        double from;
        double back;
        /** How far its tip gives way to the air, in blocks. */
        double flex = 0.12;
        /** Curves towards the body: so much at the tip. */
        double hook;
        double twist = 0.012;
        /** Turned away from the direction of the feathers, in radians towards the leading edge. */
        double turn;
        /** Stays straight. */
        boolean hard;
        /** A little lighter or darker than its neighbours. */
        int tint = Colors.WHITE;

        Plume(Sculpt model, double f, double length, double worn) {
            this.model = model;
            this.f = f;
            this.length = length;
            size = worn / length;
        }
    }

    /** Draws plumes; shared so that a frame needs no new objects. */
    private static final class Quill implements Voxels.Bend {
        private static final double WIDE = 18;
        private static final double ABOVE = 3;
        private final Cloth cloth = new Cloth(2, 7);
        private final double[] r = new double[4];
        private final double[] point = new double[3];
        private double side;
        private double high;
        private double deep;
        private int tint;
        /** The part that lies under other feathers is in their shade. */
        private final Voxels.Light shade = (argb, x, y, z) -> Colors.mix(tint, 0xFF1A1420, 0.5 * smooth(0.42, 0.1, y));

        /** Moves the plume's model to where it is now. */
        Sculpt on(Rig rig, Plume p) {
            rig.root(p.f, r);
            double dx = r[2] * Math.cos(p.turn) - r[3] * Math.sin(p.turn);
            double dy = r[3] * Math.cos(p.turn) + r[2] * Math.sin(p.turn);
            double all = p.length * p.size * PX;
            rig.stiffAt = p.hard ? Math.hypot(r[0], r[1]) + all * 0.4 : -1;
            double push = -p.flex * rig.rising(Math.hypot(r[0], r[1]) + all) - p.flex * 1.2 * rig.drag;
            high = p.length + ABOVE + 2;
            for (int j = 0; j <= cloth.down; j++) {
                double y = high * j / cloth.down - ABOVE;
                double t = Math.max(0, y / p.length);
                double along = (p.from + y * p.size) * PX;
                for (int i = 0; i <= 2; i++) {
                    double off = ((i - 1) * 0.5 * WIDE * p.wide - p.hook * t * t) * PX;
                    double back = p.back + push * t * t + (i - 1) * p.twist * 2;
                    rig.at(r[0] + dx * along - dy * off, r[1] + dy * along + dx * off, back, point);
                    cloth.put(i, j, point);
                }
            }
            rig.stiffAt = -1;
            cloth.over(WIDE, high);
            side = rig.side;
            deep = p.wide;
            tint = p.tint;
            return p.model.mirrored(side < 0);
        }

        void draw(Rig rig, Plume p, Brush brush) {
            on(rig, p).draw(brush, this, p.hard ? null : shade);
        }

        @Override
        public void at(double[] p) {
            cloth.at(p[0] / PX + WIDE / 2, p[1] / PX + ABOVE, p[2] * side * deep, p);
        }

        /** Where a place on the last plume came to lie. */
        void spot(double x, double y, double[] out) {
            cloth.at(x + WIDE / 2, y + ABOVE, 0, out);
        }
    }

    private static void glow(Brush b, double x, double y, double z, double size, int argb) {
        b.billboard(Atlas.Sprite.GLOW, x, y, z, size, 0, argb);
    }

    private static void spark(Brush b, double x, double y, double z, double size, int argb) {
        b.billboard(Atlas.Sprite.SPARK, x, y, z, size, 0, argb);
    }

    /** Puts a small loose thing into the world: its size, turned around two axes, at x, y, z. */
    private static Voxels.Bend loose(double x, double y, double z, double size, double lean, double turn) {
        double c = Math.cos(lean) * size;
        double n = Math.sin(lean) * size;
        double tc = Math.cos(turn);
        double ts = Math.sin(turn);
        return p -> {
            double a = p[0] * c - p[1] * n;
            double b = p[0] * n + p[1] * c;
            double d = p[2] * size;
            p[0] = x + a * tc - d * ts;
            p[1] = y + b;
            p[2] = z + a * ts + d * tc;
        };
    }

    // ---- feathers ----

    /** Large layered feathers with gold along the arm. */
    private static final class Feathered implements Piece {
        private static final int COUNT = 17;
        private final Rig rig = new Rig(0.24, 0.28, 0.16, 0.6, 1.9);
        private final Quill quill = new Quill();
        private final Plume[] plumes = new Plume[COUNT];
        private final Skin coverts;
        private final Skin gold;
        private final Sculpt down;
        private final double[] at = new double[4];

        Feathered(Dye dye, Paper paper) {
            Sculpt[] kinds = new Sculpt[4];
            for (int i = 0; i < 4; i++) {
                kinds[i] = Sculpt.of("feather-" + (char) ('a' + i), dye, paper);
            }
            for (int i = 0; i < COUNT; i++) {
                double f = (i + 0.5) / COUNT;
                boolean hand = f > 0.5;
                double worn = hand ? 25 + 13 * Math.sin((f - 0.5) * 4.2) : 19 + 11 * f;
                Plume p = new Plume(kinds[(hand ? 0 : 2) + i % 2], f, hand ? 36 : 29, worn);
                p.from = 2;
                p.back = 0.036 - i * 0.0045;
                p.hook = hand ? 2.5 : 1;
                p.wide = hand ? 1.12 : 1;
                p.tint = i % 3 == 1 ? 0xFFF1EEF4 : Colors.WHITE;
                plumes[i] = p;
            }
            coverts = new Skin(rig, Sculpt.of("feather-coverts", dye, paper), -4, -22, 41, 36, 3);
            gold = new Skin(rig, Sculpt.of("feather-gold", dye, paper), 0, -20, 30, 28, 3);
            down = Sculpt.of("feather-down", dye, paper);
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            rig.set(pose);
            for (int side = -1; side <= 1; side += 2) {
                rig.side = side;
                for (Plume p : plumes) {
                    quill.draw(rig, p, on.solid());
                }
                coverts.draw(rig, on.solid());
                gold.draw(rig, on.solid());
                // The sun wanders over the gold.
                double sun = pose.time * 0.34 % 1.6 - 0.3;
                gold.model.gleam(on.shine(), (argb, x, y, z) -> Colors.fade(0xFFFFE2A0, 0.6 * bump((x - sun) / 0.3 + 0.5)));
                double turn = (pose.time + side) % 4 / 0.7;
                if (turn < 1) {
                    rig.root(0.62, at);
                    rig.at(at[0], at[1] + 0.06, 0.15, at);
                    spark(on.soft(), at[0], at[1], at[2], 0.3 * bump(turn), 0xFFFFE9B0);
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
            double size = Math.min(1, Math.min(t * 8, (1 - t) * 6));
            down.draw(on.solid(), loose(x, y, z, size, 1.1 * Math.cos(t * 13 + round), round + t * 3));
        }
    }

    // ---- six wings ----

    /** Three pairs of wings, one above the other, and a slowly turning ring of light behind the head. */
    private static final class Seraphic implements Piece {
        private static final double[] SIZE = {0.8, 1, 0.74};
        /** Turned up at the shoulder while standing and while flying. The folded lower pair must not cross. */
        private static final double[] CALM = {0.92, 0.3, -0.16};
        private static final double[] SPREAD = {0.62, 0.06, -0.5};
        private static final double[] DROP = {-0.1, 0.03, 0.2};
        private static final int[] COUNT = {13, 17, 12};
        private final Rig rig = new Rig(0.24, 0.28, 0.16, 0.6, 1.9);
        private final Quill quill = new Quill();
        private final Plume[][] plumes = new Plume[3][];
        private final Skin coverts;
        private final Sculpt ring;
        private final int light;

        Seraphic(Dye dye, Paper paper) {
            Sculpt[] kinds = {Sculpt.of("seraph-a", dye, paper), Sculpt.of("seraph-b", dye, paper)};
            for (int pair = 0; pair < 3; pair++) {
                plumes[pair] = new Plume[COUNT[pair]];
                for (int i = 0; i < COUNT[pair]; i++) {
                    double f = (i + 0.5) / COUNT[pair];
                    boolean hand = f > 0.5;
                    double worn = hand ? 25 + 13 * Math.sin((f - 0.5) * 4.2) : 19 + 11 * f;
                    Plume p = new Plume(kinds[hand ? 0 : 1], f, hand ? 36 : 29, worn);
                    p.from = 2;
                    p.back = 0.03 - 0.06 * f;
                    p.hook = hand ? 2.5 : 1;
                    p.wide = 17.0 / COUNT[pair] * 0.95;
                    p.tint = i % 2 == 1 ? 0xFFEFE9FA : Colors.WHITE;
                    plumes[pair][i] = p;
                }
            }
            coverts = new Skin(rig, Sculpt.of("seraph-coverts", dye, paper), -4, -22, 41, 36, 3);
            ring = Sculpt.of("aureole", dye, paper);
            light = dye.light(0xB88CFF);
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            double t = pose.time;
            rig.set(pose);
            double beat = rig.beat;
            double open = Math.clamp(pose.open[1], 0, 1);
            for (int pair = 0; pair < 3; pair++) {
                rig.size = SIZE[pair];
                rig.tilt = mix(CALM[pair], SPREAD[pair], open);
                rig.drop = DROP[pair];
                // The middle pair lies in front, seen from behind.
                rig.layer = pair == 1 ? 0.07 : pair == 0 ? 0 : 0.035;
                rig.beat = beat - 0.55 * pair;
                for (int side = -1; side <= 1; side += 2) {
                    rig.side = side;
                    for (Plume p : plumes[pair]) {
                        quill.draw(rig, p, on.solid());
                    }
                    coverts.draw(rig, on.solid());
                }
            }
            double turn = t * 0.25;
            double c = Math.cos(turn) * 0.82;
            double n = Math.sin(turn) * 0.82;
            double y0 = -0.5 + 0.012 * Math.sin(t * 1.3) + 0.1 * pose.crouch;
            double z0 = 0.4 + 0.1 * pose.speed;
            ring.draw(on.solid(), p -> {
                double x = p[0];
                p[0] = x * c - p[1] * n + pose.swayX * 0.3;
                p[1] = y0 + x * n + p[1] * c;
                p[2] += z0;
            });
            ring.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                    0.55 + 0.45 * Math.sin(Math.atan2(y, x) * 2 - t * 2.4)));
            glow(on.soft(), pose.swayX * 0.3, y0, z0, 0.6, Colors.fade(light, 0.2 + 0.05 * Math.sin(t * 1.3)));
            for (int i = 0; i < 6; i++) {
                double life = t * 0.3 + i * 0.377;
                int round = (int) life * 11 + i;
                double k = life - Math.floor(life);
                double x = 1.7 * (Noise.at(round, 671) - 0.5);
                double y = 0.7 - 1.1 * k - 0.4 * Noise.at(round, 672);
                spark(on.soft(), x, y, 0.55 + 0.8 * pose.speed * k, 0.08, Colors.fade(light, bump(k)));
            }
        }
    }

    // ---- fire ----

    /** Feathers that burn from the arm to the tip and lose embers. */
    private static final class Burning implements Piece {
        private static final int COUNT = 14;
        private static final int EMBERS = 13;
        private static final int TONGUE_W = 28;
        private static final int TONGUE_H = 56;
        private final Rig rig = new Rig(0.25, 0.3, 0.17, 0.6, 1.8);
        private final Quill quill = new Quill();
        private final Plume[] plumes = new Plume[COUNT];
        private final Sheet[] tongue = new Sheet[3];
        private final Skin coverts;
        private final int[] fire;
        private final int light;
        private final Cloth flame = new Cloth(2, 5);
        private final double[] at = new double[3];

        Burning(Dye dye, Paper paper) {
            fire = dye.own() ? new int[] {0xFF34081A, 0xFF6A1020, 0xFFA81C1E, 0xFFDC3E18, 0xFFF6741A, 0xFFFFA62C, 0xFFFFD65C,
                0xFFFFF4C0} : dye.main(0, 8);
            light = dye.light(0xFF7A24);
            for (int k = 0; k < tongue.length; k++) {
                Pix full = new Pix(TONGUE_W, TONGUE_H);
                full.rect(0, 0, TONGUE_W, TONGUE_H, Colors.WHITE);
                tongue[k] = paper.sheet(full, TONGUE_W / 2);
            }
            Sculpt[] kinds = new Sculpt[3];
            for (int i = 0; i < 3; i++) {
                kinds[i] = Sculpt.of("flame-" + (char) ('a' + i), dye, paper);
            }
            for (int i = 0; i < COUNT; i++) {
                double f = (i + 0.5) / COUNT;
                boolean hand = f > 0.45;
                double worn = f > 0.5 ? 27 + 13 * Math.sin((f - 0.5) * 4.4) : 21 + 11 * f;
                Plume p = new Plume(kinds[hand ? i % 2 : 2], f, hand ? 37 : 27, worn);
                p.from = 2;
                p.back = 0.036 - i * 0.0055;
                p.hook = f > 0.5 ? 3 : 1;
                p.flex = 0.16;
                p.wide = 1.15;
                plumes[i] = p;
            }
            coverts = new Skin(rig, Sculpt.of("flame-coverts", dye, paper), -4, -23, 43, 38, 3);
            repaint(0, paper);
        }

        @Override
        public void repaint(double time, Paper paper) {
            for (int k = 0; k < tongue.length; k++) {
                Pix art = tongue[k].art;
                for (int y = 0; y < art.h; y++) {
                    double t = (y + 0.5) / art.h;
                    for (int x = 0; x < art.w; x++) {
                        double lick = Noise.flat(x * 0.165 + k * 20, y * 0.08 - time * 6, 530);
                        double fine = Noise.flat(x * 0.35 + k * 31, y * 0.16 - time * 9, 531);
                        double middle = 14 + 5.6 * Math.sin(y * 0.14 - time * 9 + k * 2) * t;
                        double in = 1 - Math.abs(x + 0.5 - middle) / (12.8 * Math.min(1, t * 4) * (1.15 - t)) - 0.7 * lick * t
                                - 0.3 * fine * t - 0.2 * t - 0.8 * t * t * t;
                        int color = Pix.tone(fire, 0.45 + 0.5 * in);
                        art.c[y * art.w + x] = in < 0.04 ? 0 : Colors.fade(color, 0.8 * smooth(0, 0.45, in));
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
                    Plume p = plumes[i];
                    int id = i;
                    quill.draw(rig, p, on.solid());
                    // Heat runs along the feathers to their tips.
                    p.model.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                            smooth(0.05, 0.4, y) * (0.5 + 0.5 * Math.sin(y * 9 - pose.time * 6 + id * 1.9 + x * 6))));
                    if (i % 3 == 1) {
                        quill.spot(0, p.length - 6, at);
                        glow(on.soft(), at[0], at[1], at[2], 0.4, Colors.fade(light, 0.2));
                    }
                    if (i % 2 == 1) {
                        lick(p, i, on.shine());
                    }
                }
                coverts.draw(rig, on.solid());
                coverts.model.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                        0.55 + 0.45 * Math.sin(pose.time * 3 - x * 7 - y * 5)));
                embers(pose, on, side);
            }
        }

        /** A flame that leaves the end of the feather drawn last. */
        private void lick(Plume p, int i, Brush shine) {
            for (int j = 0; j <= flame.down; j++) {
                double y = p.length - 10 + 15.0 * j / flame.down;
                for (int k = 0; k <= 2; k++) {
                    quill.spot((k - 1) * 3.6, y, at);
                    flame.put(k, j, at);
                }
            }
            flame.drawFaces(tongue[i % 3], shine, 0.004, i < 4 ? 0x60FFFFFF : 0xA0FFFFFF);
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
                double shine = Math.min(1, t * 8) * (1 - t * t);
                glow(on.soft(), x, y, z, 0.1 * shine, Colors.fade(light, 0.7 * shine));
                glow(on.soft(), x, y, z, 0.035 * shine, Pix.tone(fire, 0.98 - 0.35 * t));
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
        private final Skin coverts;
        private final Sculpt shard;
        private final int light;
        private final double[] at = new double[3];
        private final double[] free = new double[4];

        Ragged(Dye dye, Paper paper) {
            light = dye.light(0x9A4CFF);
            Sculpt[] kinds = new Sculpt[3];
            for (int i = 0; i < 3; i++) {
                kinds[i] = Sculpt.of("night-" + (char) ('a' + i), dye, paper);
            }
            for (int i = 0; i < COUNT; i++) {
                double f = (i + 0.5) / COUNT;
                boolean hand = f > 0.4;
                double worn = f > 0.45 ? 25 + 15 * Math.sin((f - 0.45) * 4) : 18 + 13 * f;
                Plume p = new Plume(kinds[hand ? i % 2 : 2], f, hand ? 39 : 28, worn);
                p.from = 2;
                p.back = 0.036 - i * 0.006;
                p.hook = f > 0.45 ? 5 : 2;
                p.flex = 0.14;
                p.wide = 1.1;
                plumes[i] = p;
            }
            coverts = new Skin(rig, Sculpt.of("night-coverts", dye, paper), -4, -24, 43, 39, 3);
            shard = Sculpt.of("night-shard", dye, paper);
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            rig.set(pose);
            for (int side = -1; side <= 1; side += 2) {
                rig.side = side;
                for (int i = 0; i < COUNT; i++) {
                    Plume p = plumes[i];
                    int id = i;
                    quill.draw(rig, p, on.solid());
                    // Clouds of light drift through the feathers, and a bright one runs down the front.
                    p.model.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.55
                            + 0.3 * Math.sin(y * 7 - pose.time * 1.7 + id * 1.3 + x * 5)
                            + 0.5 * smooth(0.02, 0.1, x) * Math.pow(Math.max(0, Math.sin(y * 4.4 - pose.time * 2.6 + id * 0.8)), 6)));
                    if (i % 4 == 2) {
                        quill.spot(0, p.length - 8, at);
                        glow(on.soft(), at[0], at[1], at[2], 0.4, Colors.fade(light, 0.16));
                    }
                }
                coverts.draw(rig, on.solid());
                coverts.model.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                        0.6 + 0.4 * Math.sin(pose.time * 2 - x * 8)));
                // A crown of splinters floats over the wrist.
                for (int i = 0; i < 4; i++) {
                    rig.root(0.5 + i * 0.13, free);
                    double hover = 0.15 + 0.025 * Math.sin(pose.time * 1.7 + i * 1.3);
                    rig.at(free[0] - free[2] * hover, free[1] - free[3] * hover, 0.01 * (i % 2), at);
                    splinter(on, at[0], at[1], at[2], 0.78 - 0.12 * Math.abs(i - 1), side * (0.5 + 0.12 * i), pose.time * 0.4 + i, pose.time * 2 - i);
                }
                shards(pose, on, side);
            }
        }

        private void splinter(Layers on, double x, double y, double z, double size, double lean, double turn, double beat) {
            double c = Math.cos(turn) * size;
            double n = Math.sin(turn) * size;
            double lc = Math.cos(lean);
            double ls = Math.sin(lean);
            shard.mirrored(false).draw(on.solid(), p -> {
                double a = p[0] * c - p[2] * n;
                double b = -p[1] * size;
                double d = -(p[0] * n + p[2] * c);
                p[0] = x + a * lc - b * ls;
                p[1] = y + a * ls + b * lc;
                p[2] = z + d;
            });
            int pulse = Colors.fade(Colors.WHITE, 0.6 + 0.4 * Math.sin(beat));
            shard.glow(on.shine(), (argb, px, py, pz) -> pulse);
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
                splinter(on, x, y, z, 0.3 * size, pose.time * 0.9 + id, pose.time * 1.6 + id, id);
                glow(on.soft(), x, y, z, 0.12 * size, Colors.fade(light, 0.35));
            }
        }
    }

    // ---- ice ----

    /** Loose ice crystals that keep the order of feathers. */
    private static final class Frozen implements Piece {
        private static final int LONG = 8;
        private static final int SHORT = 6;
        private static final double[] LENGTHS = {38, 33, 27, 15};
        private final Rig rig = new Rig(0.25, 0.3, 0.16, 0.56, 1.7);
        private final Quill quill = new Quill();
        private final Plume[] blades = new Plume[LONG + SHORT];
        private final Sculpt core;
        private final int light;
        private final double[] at = new double[4];

        Frozen(Dye dye, Paper paper) {
            light = dye.light(0x8FE0FF);
            Sculpt[] kinds = new Sculpt[4];
            for (int i = 0; i < 4; i++) {
                kinds[i] = Sculpt.of("ice-" + (char) ('a' + i), dye, paper);
            }
            for (int i = 0; i < blades.length; i++) {
                boolean main = i < LONG;
                double f = main ? (i + 0.6) / LONG : (i - LONG + 0.5) / SHORT;
                double worn = main ? f > 0.45 ? 26 + 15 * Math.sin((f - 0.45) * 3.9) : 19 + 14 * f : 12 + 4 * f + i % 2 * 2;
                int kind = !main ? 3 : worn > 36 ? 0 : worn > 29 ? 1 : 2;
                Plume p = new Plume(kinds[kind], f, LENGTHS[kind], worn);
                p.hard = true;
                p.twist = 0.02;
                p.wide = main ? 1.05 : 0.95 + 0.1 * (i % 2);
                p.back = main ? 0.1 - i * 0.017 : 0;
                blades[i] = p;
            }
            core = Sculpt.of("ice-core", dye, paper);
        }

        private static double band(double time, int i) {
            double t = time / 3.6 - i * 0.07;
            return (t - Math.floor(t)) * 3.2 - 0.3;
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
                    double band = band(pose.time, i) * p.length * PX;
                    Voxels.Light inside = (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                            0.7 + 0.3 * Math.sin(pose.time * 1.6 + p.f * 5));
                    // A reflection moves to the tip.
                    Voxels.Light over = (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.55 * bump((y + x * 0.8 - band) / 0.3 + 0.5));
                    if (!main) {
                        for (int face = -1; face <= 1; face += 2) {
                            p.back = 0.043 + face * (0.12 + 0.008 * (i % 2));
                            quill.draw(rig, p, on.solid());
                            p.model.glow(on.shine(), inside);
                            p.model.gleam(on.shine(), over);
                        }
                        continue;
                    }
                    quill.draw(rig, p, on.solid());
                    p.model.glow(on.shine(), inside);
                    p.model.gleam(on.shine(), over);
                    double t = band(pose.time, i);
                    if (t > 0.7 && t < 1.5) {
                        quill.spot(0, p.length, at);
                        double shine = bump((t - 0.7) / 0.8);
                        spark(on.soft(), at[0], at[1], at[2], 0.24 * shine, Colors.fade(light, shine));
                    }
                }
                rig.root(rig.arm + 0.04, at);
                rig.at(at[0], at[1] + 0.02, 0.043, at);
                double x = at[0];
                double y = at[1];
                double z = at[2];
                core.draw(on.solid(), p -> {
                    p[0] = x + p[0] * 0.95;
                    p[1] = y + p[1] * 0.95;
                    p[2] = z + p[2] * 0.95;
                });
                core.glow(on.shine(), (argb, px, py, pz) -> Colors.fade(Colors.WHITE, 0.6 + 0.4 * Math.sin(pose.time * 2)));
                glow(on.soft(), x, y, z, 0.5, Colors.fade(light, 0.25));
            }
        }
    }

    // ---- leather ----

    /** Finger bones with claws and a membrane between them that fills with air. */
    private static final class Leathery implements Piece {
        private static final double[] FINGERS = {0.44, 0.63, 0.82, 1};
        private final Rig rig = new Rig(0.27, 0.34, 0.03, 0.44, 1.25);
        private final Quill quill = new Quill();
        private final Skin membrane;
        private final Skin arm;
        private final Plume[] fingers = new Plume[FINGERS.length];
        private final Plume thumb;
        /** The hem of the membrane still glows from a fire. */
        private final boolean embers;

        Leathery(String name, double[] lengths, boolean embers, Dye dye, Paper paper) {
            this.embers = embers;
            membrane = new Skin(rig, Sculpt.of(name + "-membrane", dye, paper), -4, -42, 70, 75, 3);
            arm = new Skin(rig, Sculpt.of(name + "-arm", dye, paper), -4, -24, 30, 30, 3);
            Sculpt bone = Sculpt.of(name + "-finger", dye, paper);
            for (int i = 0; i < fingers.length; i++) {
                fingers[i] = new Plume(bone, FINGERS[i], 45, lengths[i] + 5);
                fingers[i].flex = 0.1;
                fingers[i].hook = 2.5;
                fingers[i].twist = 0;
                fingers[i].wide = 0.95 + 0.06 * i;
            }
            thumb = new Plume(Sculpt.of(name + "-thumb", dye, paper), 0.6, 11, 12);
            thumb.hard = true;
            thumb.turn = 2.1;
            thumb.from = 1;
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

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            rig.set(pose);
            for (int side = -1; side <= 1; side += 2) {
                rig.side = side;
                double puff = 0.05 + 0.03 * Math.sin(pose.time * 1.7 + side) + 0.05 * pose.fall + 0.05 * pose.speed;
                membrane.puff = puff - 0.13 * rig.rising(0.7);
                membrane.ripple = 0.012 + 0.02 * pose.speed + 0.012 * pose.air;
                membrane.wave = pose.time * 5 + pose.run * 6;
                membrane.draw(rig, on.solid());
                if (embers) {
                    // They flare up here and there, more so in the wind.
                    double wind = 0.25 * Math.max(pose.air, pose.speed);
                    membrane.model.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, Math.min(1, 0.55 + wind
                            + 0.3 * Math.sin(x * 5 - pose.time * 1.3) * Math.sin(y * 6 + pose.time * 0.9))));
                }
                arm.draw(rig, on.solid());
                for (Plume p : fingers) {
                    quill.on(rig, p).draw(on.solid(), quill);
                }
                quill.draw(rig, thumb, on.solid());
            }
        }
    }

    // ---- small ones for PvP ----

    /** One stiff wing on each side that turns at the shoulder. Small and calm, so that it never gets in the way. */
    private static final class Plain implements Piece {
        private final Sculpt wing;
        private final double size;
        /** Whether it is made of light. */
        private final boolean light;

        Plain(String name, double size, boolean light, Dye dye, Paper paper) {
            wing = Sculpt.of(name, dye, paper);
            this.size = size;
            this.light = light;
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            double open = Math.clamp(pose.open[1], 0, 1.1);
            double strokes = pose.air * (1 - 0.8 * pose.fall);
            for (int s = -1; s <= 1; s += 2) {
                int side = s;
                double rest = 24 + 30 * pose.speed + 6 * pose.crouch + 2 * Math.sin(pose.time * 1.3);
                double sweep = Math.toRadians(Math.clamp(rest + (15 - rest) * Math.min(1, open) + 17 * strokes * Math.sin(pose.beat)
                        - 30 * side * pose.swayX, 6, 72));
                double lift = Math.toRadians(1.5 * Math.sin(pose.time * 1.3 + 0.8) - 7 * pose.speed - 10 * pose.crouch + 9 * open
                        + 10 * strokes * Math.cos(pose.beat) + 8 * pose.fall - 20 * pose.swayY);
                double cs = Math.cos(sweep);
                double ss = Math.sin(sweep);
                double cl = Math.cos(lift);
                double sl = Math.sin(lift);
                wing.mirrored(side < 0).draw(on.solid(), p -> {
                    double out = (p[0] * cl + p[1] * sl) * size;
                    double down = (p[1] * cl - p[0] * sl) * size;
                    double back = p[2] * size;
                    double beside = 0.04 + out * cs - back * ss;
                    p[0] = side * beside;
                    p[1] = 0.2 + down;
                    p[2] = back * cs + room(beside, p[1], 0.24 + out * ss);
                });
                if (light) {
                    wing.glow(on.shine(), (argb, x, y, z) -> Colors.fade(argb, 0.85 + 0.15 * Math.sin(pose.time * 1.6)));
                }
            }
        }
    }

    // ---- scales of a butterfly ----

    private static final class Fluttering implements Piece {
        private final Sculpt[] wings = new Sculpt[2];
        private final Sculpt body;
        private final int light;
        private double side;
        private double bank;
        private double speed;

        Fluttering(String name, int dust, Dye dye, Paper paper) {
            light = dye.light(dust);
            body = Sculpt.of(name + "-body", dye, paper);
            wings[0] = Sculpt.of(name + "-fore", dye, paper);
            wings[1] = Sculpt.of(name + "-hind", dye, paper);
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
            double below = Math.max(0, to[1] - 0.45);
            double trail = (1 - Math.exp(-below * 0.8)) * (0.15 + 0.85 * speed);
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
                    double folded = Math.toRadians(Math.max(8, fold));
                    double turned = Math.toRadians(turn + 9 * pose.fall - 10 * pose.crouch);
                    double layer = fore ? 0.014 : -0.014;
                    wings[i].mirrored(side < 0).draw(on.solid(),
                            p -> at(fore, p[0], -p[1], turned, folded, drop, layer + p[2], p));
                    // Light travels over the scales as over silk.
                    wings[i].glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE,
                            0.6 + 0.4 * Math.sin(Math.hypot(x, y) * 6 - pose.time * 1.9)));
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
        private static final int JET_W = 18;
        private static final int JET_H = 40;
        private final Rig rig = new Rig(0.28, 0.3, 0.1, 0.5, 1.35);
        private final Quill quill = new Quill();
        private final Plume[] plates = new Plume[COUNT];
        private final int[] lengths = {19, 24, 29, 34, 38, 35};
        private final Skin frame;
        private final Sculpt pack;
        private final Sculpt nozzle;
        private final Sheet jet;
        private final int light;
        private final int[] beam;
        private final double[] at = new double[4];

        Mechanical(Dye dye, Paper paper) {
            light = 0xFF4FE3FF;
            beam = new int[] {0xFF0E3C78, 0xFF1C78C8, 0xFF38C0F0, 0xFF9CF2FF, 0xFFFFFFFF};
            Sculpt[] kinds = {Sculpt.of("plate-a", dye, paper), Sculpt.of("plate-b", dye, paper)};
            for (int i = 0; i < COUNT; i++) {
                boolean large = lengths[i] > 27;
                plates[i] = new Plume(kinds[large ? 0 : 1], (i + 0.7) / COUNT, large ? 36 : 26, lengths[i]);
                plates[i].hard = true;
                plates[i].twist = 0.02;
                plates[i].wide = 0.94 + 0.03 * i;
                plates[i].back = 0.075 - i * 0.034;
            }
            frame = new Skin(rig, Sculpt.of("mecha-frame", dye, paper), -5, -23, 35, 30, 3);
            pack = Sculpt.of("mecha-pack", dye, paper);
            nozzle = Sculpt.of("mecha-nozzle", dye, paper);
            Pix full = new Pix(JET_W, JET_H);
            full.rect(0, 0, JET_W, JET_H, Colors.WHITE);
            jet = paper.sheet(full, JET_W / 2);
        }

        @Override
        public void repaint(double time, Paper paper) {
            Pix p = jet.art;
            for (int y = 0; y < p.h; y++) {
                double t = (y + 0.5) / p.h;
                for (int x = 0; x < p.w; x++) {
                    double wide = 8.6 * (1 - t) * (0.85 + 0.15 * Math.sin(y * 0.65 - time * 40));
                    double rough = Noise.flat(x * 0.4, y * 0.25 - time * 14, 651);
                    double in = 1 - Math.abs(x + 0.5 - p.w / 2.0) / wide - 0.6 * rough * t - 0.95 * t * t;
                    // Rings of brighter gas, as behind a real engine.
                    double ring = Math.max(0, Math.sin(y * 0.55 - 0.6)) * 0.25;
                    int color = Pix.tone(beam, in * 0.9 + ring + 0.2 * (1 - t));
                    p.c[y * p.w + x] = in < 0.02 ? 0 : Colors.fade(color, smooth(0, 0.25, in) * (0.35 + 0.5 * in));
                }
            }
            paper.paint(jet);
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            rig.set(pose);
            pack.draw(on.solid(), null);
            double pulse = 0.5 + 0.5 * Math.sin(pose.time * 2.4);
            int reactor = Colors.fade(Colors.WHITE, 0.6 + 0.4 * pulse);
            pack.glow(on.shine(), (argb, x, y, z) -> reactor);
            glow(on.soft(), 0, 0.19, 0.33, 0.26, Colors.fade(light, 0.3 + 0.2 * pulse));
            double thrust = 0.24 + 0.1 * pulse + 0.7 * Math.max(pose.air * (1 - 0.8 * pose.fall), pose.speed * 0.8);
            for (int side = -1; side <= 1; side += 2) {
                rig.side = side;
                engine(side, thrust, 0.35 + 0.5 * pose.speed, on);
                for (int i = 0; i < COUNT; i++) {
                    Plume p = plates[i];
                    int id = i;
                    // Folded plates are pulled in; they slide out one after the other.
                    double out = Math.clamp(Math.max(pose.open[Math.min(3, i / 2 + 1)], pose.speed * 0.7), 0, 1.15);
                    p.from = -1 - (i < 4 ? 0 : 5 * (1 - out)) + 3 * out;
                    quill.draw(rig, p, on.solid());
                    // Energy runs through the grooves, one plate after the other.
                    p.model.glow(on.shine(), (argb, x, y, z) -> {
                        double run = Math.max(0, Math.sin(y * 7.6 - pose.time * 4 + id * 0.9));
                        return Colors.fade(Colors.WHITE, 0.35 + 0.65 * run * run);
                    });
                    lamp(p, pose, on, i);
                }
                frame.draw(rig, on.solid());
                frame.model.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.7 + 0.3 * Math.sin(pose.time * 3 - x * 6)));
            }
        }

        private void engine(int side, double thrust, double lean, Layers on) {
            Brush b = on.solid().placed(side * 0.13, 0.44, 0.235, 0, -side * 0.12);
            Voxels.Bend tip = q -> {
                double y = q[1];
                q[1] = y * Math.cos(lean) - q[2] * Math.sin(lean);
                q[2] = y * Math.sin(lean) + q[2] * Math.cos(lean);
            };
            nozzle.draw(b, tip);
            nozzle.glow(on.shine().placed(side * 0.13, 0.44, 0.235, 0, -side * 0.12), null);
            for (int k = 0; k < 2; k++) {
                int across = 2 * k - 1;
                jet.draw(on.shine().placed(side * 0.13, 0.44, 0.235, 0, -side * 0.12), 0, 0xD0FFFFFF, (x, y, depth, to) -> {
                    double wide = (x - JET_W / 2.0) * PX * 0.48;
                    double y0 = 0.16 + y * PX * 0.5 * thrust;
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

        /** The light at the end of a plate; they blink one after the other. */
        private void lamp(Plume p, Motion.Pose pose, Layers on, int i) {
            quill.spot(4.4, p.length - 1.5, at);
            double turn = (pose.time * 0.8 - i * 0.09) % 1;
            double blink = turn < 0.12 ? 1 : 0.15;
            glow(on.soft(), at[0], at[1], at[2], 0.16, Colors.fade(light, blink * 0.8));
            glow(on.soft(), at[0], at[1], at[2], 0.06, Colors.fade(Colors.WHITE, blink));
        }
    }

    // ---- scythe ----

    /** One long scythe across the back, its blade over the right shoulder. */
    private static final class Scythe implements Piece {
        private final Sculpt scythe;
        private final Sculpt strap;

        Scythe(Dye dye, Paper paper) {
            scythe = Sculpt.of("scythe", dye, paper);
            strap = Sculpt.of("katana-strap", dye, paper);
        }

        @Override
        public void draw(Motion.Pose pose, Layers on) {
            strap.draw(on.solid(), null);
            double rattle = pose.speed * 1.6 * Math.sin(pose.beat * 2) + Math.sin(pose.time * 1.1);
            double angle = -Math.toRadians(36 + rattle - 5 * pose.crouch - 20 * pose.swayY) + pose.swayX * 0.3;
            double c = Math.cos(angle);
            double n = Math.sin(angle);
            double hop = 0.4 - 0.12 * pose.swayY;
            double lean = Math.min(0.42, 0.04 + 0.36 * pose.speed + 0.26 * pose.fall);
            double depth = 0.32 + 0.16 * lean;
            scythe.draw(on.solid(), p -> {
                double x = p[0];
                double y = p[1];
                p[0] = x * c - y * n;
                p[1] = hop + x * n + y * c;
                p[2] += depth + lean * (x * n + y * c);
            });
            scythe.glow(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.6 + 0.4 * Math.sin(pose.time * 1.8 + x * 3)));
            double sun = pose.time * 0.5 % 3.4 - 1.6;
            scythe.gleam(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.5 * bump((y - x - sun) / 0.3 + 0.5)));
        }
    }

    // ---- swords ----

    /** Two sheathed swords crossed on the back. */
    private static final class Swords implements Piece {
        /** How long the tassel's model is, in blocks. */
        private static final double TASSEL = 20 / 32.0;
        private final Sculpt sword;
        private final Sculpt tassel;
        private final Sculpt strap;
        /** The line a soft thing hangs along: x, y, z and how far it is lifted to the back. */
        private final double[][] path = new double[9][4];

        Swords(Dye dye, Paper paper) {
            sword = Sculpt.of("katana", dye, paper);
            tassel = Sculpt.of("tassel", dye, paper);
            strap = Sculpt.of("katana-strap", dye, paper);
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
            double depth = (side > 0 ? 0.38 : 0.27) + 0.16 * lean;
            sword.mirrored(side < 0).draw(on.solid(), p -> {
                double x = p[0] * side;
                double y = p[1] - middle;
                p[0] = x * c - y * n;
                p[1] = hop + x * n + y * c;
                p[2] += depth + lean * (x * n + y * c);
            });
            // The sun slides along the lacquer and the gold.
            double sun = (pose.time * 0.5 + (side > 0 ? 0.6 : 0)) % 3.4 - 0.9;
            sword.gleam(on.shine(), (argb, x, y, z) -> Colors.fade(Colors.WHITE, 0.6 * bump((y + x - sun) / 0.26 + 0.5)));
            double top = -15.5 * PX - middle;
            double low = 17 * PX - middle;
            hang(pose, on, top, 1, side, c, n, hop, depth + lean * top * c);
            hang(pose, on, low, 0.8, side + 5, c, n, hop, depth + 0.07 + lean * low * c);
        }

        /** Ties a tassel to a place along the sword. */
        private void hang(Motion.Pose pose, Layers on, double along, double size, int seed, double c, double n, double hop,
                          double depth) {
            swing(pose, -along * n, hop + along * c, depth, 0.46 * size, seed);
            tassel.draw(on.solid(), p -> beside(p[1] / TASSEL, p[0] * size * 0.8, p[2] * size * 0.8, p));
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
