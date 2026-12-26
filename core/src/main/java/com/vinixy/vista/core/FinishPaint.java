package com.vinixy.vista.core;

import com.vinixy.vista.core.Weapons.Kind;

/** Paints finishes onto items, pixel by pixel. The same input always gives the same picture. */
public final class FinishPaint {
    /**
     * A painted item with size pixels in each row. glow holds only the pixels that shine by themselves and is see-through
     * everywhere else.
     */
    public record Picture(int size, int[] color, int[] glow) {
        /** How many rows it has: as many as pixels in a row, except for knives. */
        public int rows() {
            return color.length / size;
        }

        public boolean glows() {
            for (int argb : glow) {
                if (argb != 0) {
                    return true;
                }
            }
            return false;
        }
    }

    private static final int INK = 0xFF0D0A14;
    private static final int LIGHT = 0xFFFFF7E6;
    private static final int SCRATCHES = 16;

    private final FinishShape shape;
    private final Finish finish;
    private final double wear;
    private final int salt;
    private final FinishPattern pattern;
    /** Only for weapons that are not flat: the trident in the hand and the knives. */
    private final FinishModel model;
    /** The knives are real shapes with light and an edge of their own, so none is painted on. */
    private final boolean solid;
    private final int[] metal;
    private final int[] grip;
    private final int[] gem;

    /** Prepares an item, given as width x width pixels, for painting. One of these can paint all pictures of a loop. */
    public FinishPaint(int[] item, int width, Kind kind, Finish finish, int seed, double wear) {
        this(new FinishShape(item, width, kind), null, finish, seed, wear);
    }

    /** The trident in the hand is a model of boxes with a texture of its own; its pictures are wrapped around them. */
    public static FinishPaint trident(int[] texture, int width, Finish finish, int seed, double wear) {
        FinishTrident model = new FinishTrident(texture, width);
        return new FinishPaint(model.shape(), model, finish, seed, wear);
    }

    /**
     * The colours for {@link KnifeModel}. Its pictures over time only hold the pattern, see {@link #dressed} and
     * {@link #body}. soft: for a knife that is seen from far away.
     */
    public static FinishPaint knife(Knife knife, Finish finish, int seed, double wear, boolean soft) {
        FinishKnife model = new FinishKnife(knife, finish, seed, wear, soft);
        return new FinishPaint(model.shape(), model, finish, seed, wear);
    }

    private FinishPaint(FinishShape shape, FinishModel model, Finish finish, int seed, double wear) {
        this.shape = shape;
        this.model = model;
        solid = model instanceof FinishKnife;
        this.finish = finish;
        this.wear = Math.clamp(wear, 0, 1);
        salt = 5000 + seed * 37;
        pattern = new FinishPattern(shape, finish, seed);
        metal = Pix.ramp(finish.metal, 8);
        grip = Pix.ramp(finish.grip, 7);
        gem = Pix.ramp(finish.accent, 7);
    }

    /** The picture at a time in seconds. */
    public Picture at(double seconds) {
        int[] color = shape.item.clone();
        int[] glow = new int[color.length];
        pattern.time(finish.moves() ? seconds / finish.loop - Math.floor(seconds / finish.loop) : 0);
        for (int i = 0; i < color.length; i++) {
            byte part = shape.part[i];
            if (finish == Finish.NONE || part == FinishShape.EMPTY || part == FinishShape.PLAIN || bare(i)) {
                continue;
            }
            double lit = solid ? 0 : lit(i);
            pattern.glow = 0;
            int c = switch (part) {
                case FinishShape.BLADE -> blade(i, lit);
                case FinishShape.GUARD -> guard(i, lit);
                default -> grip(i, lit);
            };
            c = solid ? c : outline(i, c);
            if (wear > 0) {
                double grey = FinishShape.light(c) * 255;
                int dull = 0xFF000000 | (int) (grey * 0.9) << 16 | (int) (grey * 0.86) << 8 | (int) (grey * 0.84);
                c = Colors.mix(c, dull, wear * 0.3);
                c = rub(i) > cut() - 0.035 ? Colors.mix(c, INK, 0.45) : c;
            }
            color[i] = c;
            if (pattern.glow > 0.02 && shape.edge[i] > 1.05) {
                glow[i] = Colors.fade(pattern.light, pattern.glow);
            }
        }
        return model == null ? new Picture(shape.size, color, glow) : model.wrap(color, glow);
    }

    /** What is shown of a picture from {@link #at}: for a knife its blade with that pattern, otherwise the same. */
    public Picture dressed(Picture painted) {
        return model == null ? painted : model.dressed(painted);
    }

    /** The picture for the parts of a knife that have no pattern, or null for everything else. */
    public Picture body() {
        return model == null ? null : model.body();
    }

    /** Pixels along one side of the pictures. */
    public int size() {
        return model == null ? shape.size : model.size();
    }

    /** Whether there is anything to see at a pixel, counted from the top left. */
    public boolean solid(int x, int y) {
        return shape.part[y * shape.size + x] != FinishShape.EMPTY;
    }

    /** The item points to the upper left. */
    public boolean mirrored() {
        return shape.mirrored;
    }

    /** See {@link FinishShape#plate}. */
    public double[] plate(double wide, double high) {
        return model == null ? shape.plate(wide, high) : null;
    }

    /** How much light a pixel gets from the upper left, about -0.4 to 0.4. The item's own shading has its say in it. */
    private double lit(int i) {
        double own = shape.part[i] != FinishShape.BLADE ? 0.24 : switch (shape.kind) {
            case MACE -> 0.62;
            case TRIDENT -> 0.4;
            case AXE, TOOL, BOW, CROSSBOW -> 0.34;
            default -> 0.22;
        };
        return -(shape.faceX[i] * 0.6 + shape.faceY[i] * 0.8) * 0.24 + (shape.tone[i] - 0.5) * own;
    }

    private int blade(int i, double lit) {
        double u = shape.along(i);
        double v = shape.across(i);
        int c = pattern.paint(i, u, v, lit);
        double e = shape.edge[i];
        boolean cutting = switch (shape.kind) {
            case SWORD, SPEAR -> true;
            case AXE -> shape.faceX[i] * 0.95 + shape.faceY[i] * 0.3 < -0.35 && v < 0;
            default -> false;
        };
        if (cutting && !solid && e > 1.05 && u > shape.from + 2.5) {
            // The ground edge of the blade: brighter, with a thin line where the flat begins. On a straight blade it is
            // straight as well and does not follow the steps of the item's outline.
            double in = shape.kind == Kind.SWORD ? Math.min(7.6 - Math.abs(v), (shape.to - u) * 0.8 + 1) : e;
            if (in < 2.4 || e < 1.6) {
                c = v < 0 ? Colors.mix(c, LIGHT, 0.46) : Colors.mix(c, INK, 0.12);
                pattern.glow *= 0.5;
            } else if (in < 3.1) {
                c = Colors.mix(c, INK, v < 0 ? 0.3 : 0.18);
            }
        }
        return c;
    }

    private int guard(int i, double lit) {
        double u = shape.along(i);
        double v = shape.across(i);
        double e = shape.edge[i];
        double level = 0.5 + lit * 1.3 + (e > 2.4 && e < 3.3 ? -0.22 : 0);
        if (shape.kind == Kind.SWORD && shape.guard > 0) {
            // A stone in the middle of the guard and a small one in the pommel.
            boolean top = u > shape.from * 0.5;
            double middle = top ? shape.from - 7 : 4.6;
            double r = Math.hypot(u - middle, v) / (top ? 1 : 0.62);
            if (r < 3.1) {
                double spot = Math.hypot(u - middle, v + 1.3);
                return Pix.tone(gem, spot < 0.9 ? 0.99 : 0.5 - v * 0.09 + (r > 2.3 ? -0.2 : 0));
            }
            if (r < 4.1) {
                return Pix.tone(metal, 0.1);
            }
            if (r < 5.1) {
                level += 0.24 - v * 0.05;
            }
        }
        return Pix.tone(metal, level);
    }

    /** A cord wound around the grip, held by rings where the grip is long. */
    private int grip(int i, double lit) {
        double u = shape.along(i);
        double v = shape.across(i);
        if (shape.kind != Kind.SWORD) {
            double ring = shape.kind == Kind.SPEAR ? u % 34 - 20 : u - 34;
            if (Math.abs(ring) < 2.6) {
                return Pix.tone(metal, 0.55 + lit * 1.2 + (Math.abs(ring) > 1.7 ? -0.25 : 0.1));
            }
        }
        double turn = (u + v * 0.75) / 4.3;
        turn -= Math.floor(turn);
        return Pix.tone(grip, 0.5 + lit * 1.4 + (turn < 0.24 ? -0.3 : turn > 0.62 ? 0.16 : 0));
    }

    private int outline(int i, int c) {
        double e = shape.edge[i];
        boolean sunny = shape.faceX[i] * 0.6 + shape.faceY[i] * 0.8 < 0;
        if (e <= 1.05) {
            return Colors.mix(c, INK, sunny ? 0.68 : 0.86);
        }
        return e <= 1.5 ? Colors.mix(c, INK, sunny ? 0.16 : 0.4) : c;
    }

    // ---- Wear

    /** Paint comes off where the item is touched most. The places that are bare stay bare as the wear grows. */
    private boolean bare(int i) {
        return wear > 0 && (rub(i) > cut() || scratched(i));
    }

    private double cut() {
        return 0.93 - wear * 0.5;
    }

    private double rub(int i) {
        double u = shape.along(i);
        double v = shape.across(i);
        double edge = 1 - Math.min(5, shape.edge[i]) / 5;
        return 0.62 * Noise.cloud(u / 8, v / 6, salt + 11) + 0.18 * Noise.flat(u / 1.6, v / 1.6, salt + 21) + 0.34 * edge;
    }

    private boolean scratched(int i) {
        double u = shape.along(i);
        double v = shape.across(i);
        for (int k = 0; k < SCRATCHES && wear > 0.06 + 0.9 * k / SCRATCHES; k++) {
            double cu = shape.from + (shape.to - shape.from) * Noise.at(k, salt + 31);
            double cv = shape.left + (shape.right - shape.left) * Noise.at(k, salt + 32);
            double angle = (Noise.at(k, salt + 33) - 0.5) * 1.5;
            double half = 1.5 + 4 * Noise.at(k, salt + 34);
            double du = Math.cos(angle) * half;
            double dv = Math.sin(angle) * half;
            if (FinishPattern.line(u, v, cu - du, cv - dv, cu + du, cv + dv) < 0.42) {
                return true;
            }
        }
        return false;
    }
}
