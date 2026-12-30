package com.vinixy.vista.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.zip.GZIPInputStream;

/**
 * Capes in the plain shape of the game's own: a flat slab with a sharp picture on it. It bends like cloth, or stays
 * straight like the game's when waving is turned off. The pictures are drawn by the scripts in art/capes.
 */
final class Posters implements Piece {
    /** 16 for each pixel of a normal cape. */
    static final int W = 160;
    static final int H = 256;
    /** The size of the game's cape in blocks: half its width, its length and its thickness. */
    private static final double HALF = 5 / 16.0;
    private static final double LONG = 1;
    private static final double THICK = 1 / 16.0;
    /** The chain it hangs on is longer than the cape. */
    private static final double CHAIN = 1.2;
    /** Behind the jacket layer of a skin, which ends at 0.141. */
    private static final double BACK = 0.147;
    private static final int ROWS = 32;

    /** What moves in a picture. */
    private enum Move { STILL, TWINKLE, SPARKS, PETALS, DRIFT, BOB, SPIN, SWAY, RUN, RAIN, GLEAM, FILM, HOLE, TEAR, FLOW }

    /** glow is how much of the picture shines in the dark, pulse how much of that comes and goes. */
    private record Style(Move move, double glow, double pulse) {
    }

    private final Style style;
    private final double wind;
    private final boolean wavy;
    private final int[] base;
    /** All pictures of a moving cape, or null. */
    private final int[][] film;
    private final CapePicture picture;
    /** What the game moves over it, and what stays in front of that. Null when there is nothing. */
    private final int[] over;
    private final int[] front;
    /** The colour of what flies through the picture. */
    private final int spark;
    private final Pix art = new Pix(W, H);
    /** The glowing matter around the black hole, or null. */
    private final Accretion matter;
    private final Flow flow;
    private final Sheet sheet;
    private final Sheet lining;
    private final double[][] frame = new double[ROWS + 1][9];
    private final int[] shade = new int[ROWS + 1];

    /** picture is only needed for the player's own cape. */
    Posters(Visuals.Cape kind, CapePicture picture, Dye dye, double wind, Paper paper) {
        this.wind = wind;
        wavy = wind > 0;
        style = switch (kind) {
            case SYNTHWAVE -> new Style(Move.TWINKLE, 0.3, 0.3);
            case MIDNIGHT -> new Style(Move.TWINKLE, 0.22, 0);
            case WAVE, SKYLINE -> new Style(Move.TWINKLE, 0.12, 0);
            case SAKURA -> new Style(Move.PETALS, 0.1, 0);
            case EMBER -> new Style(Move.SPARKS, 0.45, 0.25);
            case ROSE -> new Style(Move.STILL, 0.25, 0.5);
            case NEON_HEART -> new Style(Move.STILL, 0.6, 0.6);
            case BUTTERFLY -> new Style(Move.TWINKLE, 0.5, 0.45);
            case GLITTER -> new Style(Move.TWINKLE, 0.35, 0);
            case CLOUDS -> new Style(Move.DRIFT, 0, 0);
            case GHOST -> new Style(Move.BOB, 0.25, 0.2);
            case ECLIPSE -> new Style(Move.STILL, 0.5, 0.35);
            case SUNRISE -> new Style(Move.TWINKLE, 0.15, 0);
            case MOON -> new Style(Move.TWINKLE, 0.22, 0);
            case GALAXY -> new Style(Move.SPIN, 0.4, 0);
            case FLAME -> new Style(Move.SPARKS, 0.5, 0.25);
            case OCEAN -> new Style(Move.BOB, 0.1, 0);
            case BLOSSOM -> new Style(Move.PETALS, 0, 0);
            case AURORA -> new Style(Move.SWAY, 0.35, 0.2);
            case SKULL -> new Style(Move.STILL, 0.2, 0.6);
            case CIRCUIT, RUNES -> new Style(Move.RUN, 0.4, 0);
            case STORM -> new Style(Move.RAIN, 0.12, 0);
            case HALATION -> new Style(Move.TWINKLE, 0.35, 0.3);
            case MOONMOTH -> new Style(Move.TWINKLE, 0.3, 0.2);
            case REAPER -> new Style(Move.TWINKLE, 0.3, 0.35);
            case DUSKWING -> new Style(Move.TWINKLE, 0.15, 0);
            case KOI -> new Style(Move.PETALS, 0.08, 0);
            case EMBERFOX -> new Style(Move.SPARKS, 0.4, 0.25);
            case GLOWTIDE -> new Style(Move.BOB, 0.4, 0.25);
            case SPIDER_LILY -> new Style(Move.PETALS, 0.3, 0.2);
            case CHROME -> new Style(Move.GLEAM, 0.12, 0);
            case GLITCH -> new Style(Move.TEAR, 0.35, 0);
            case RIFT -> new Style(Move.FLOW, 0.5, 0);
            case EVENT_HORIZON -> new Style(Move.HOLE, 0.5, 0.12);
            case DRAGON, SWORDS, HEARTS, ROYAL, CHECKER, STRIPES -> new Style(Move.GLEAM, 0.06, 0);
            case MY_PICTURE -> new Style(picture.moves() ? Move.FILM : Move.STILL, 0, 0);
            default -> new Style(Move.STILL, 0, 0);
        };
        this.picture = picture;
        film = kind == Visuals.Cape.MY_PICTURE ? dyed(picture.frames, dye) : null;
        if (kind == Visuals.Cape.BLACK || kind == Visuals.Cape.WHITE) {
            base = plain(dye.own() ? kind == Visuals.Cape.BLACK ? 0x111114 : 0xF2F2F5 : dye.color());
        } else if (film != null) {
            base = film[0];
        } else {
            base = load(kind, "", dye);
        }
        over = switch (style.move) {
            case SPARKS, DRIFT, BOB, SPIN, SWAY, RUN, RAIN -> load(kind, "-over", dye);
            default -> null;
        };
        front = style.move == Move.SWAY ? load(kind, "-front", dye) : null;
        int own = style.move == Move.SPARKS ? 0xFFFFB84A : kind == Visuals.Cape.SPIDER_LILY ? 0xFFE8283E : 0xFFFFD3E0;
        flow = style.move == Move.FLOW ? new Flow(dye) : null;
        spark = dye.own() ? own : dye.over(own);
        matter = style.move == Move.HOLE ? new Accretion(dye) : null;
        paint(0);
        sheet = paper.sheet(art, W);
        Pix in = new Pix(4, 4);
        in.rect(0, 0, 4, 4, Colors.mix(average(), 0xFF000000, 0.35));
        lining = paper.sheet(in, 4);
    }

    // The picture

    private static int[] plain(int rgb) {
        int[] out = new int[W * H];
        for (int i = 0; i < out.length; i++) {
            // Woven cloth, so fine that it only takes the plastic look away.
            double thread = (i % W / 2 + i / W / 2) % 2 == 0 ? 0.035 : 0;
            out[i] = Colors.mix(0xFF000000 | rgb, 0xFF808080, thread + 0.03 * Noise.at(i, 301));
        }
        return out;
    }

    private static int[][] dyed(int[][] frames, Dye dye) {
        if (dye.own()) {
            return frames;
        }
        int[][] out = new int[frames.length][];
        for (int i = 0; i < out.length; i++) {
            out[i] = frames[i].clone();
            for (int k = 0; k < out[i].length; k++) {
                out[i][k] = dye.over(out[i][k]);
            }
        }
        return out;
    }

    private static int[] load(Visuals.Cape kind, String part, Dye dye) {
        String name = "/vista/capes/" + kind.name().toLowerCase(Locale.ROOT) + part + ".gz";
        byte[] raw;
        try (InputStream in = Posters.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("There is no picture " + name);
            }
            raw = new GZIPInputStream(in).readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        int[] out = new int[W * H];
        for (int k = 0; k < 4; k++) {
            int shift = k == 3 ? 24 : 16 - 8 * k;
            int value = 0;
            for (int i = 0; i < out.length; i++) {
                value = value + raw[k * out.length + i] & 255;
                out[i] |= value << shift;
            }
        }
        if (!dye.own()) {
            for (int i = 0; i < out.length; i++) {
                out[i] = dye.over(out[i]);
            }
        }
        return out;
    }

    private int average() {
        long r = 0;
        long g = 0;
        long b = 0;
        for (int c : base) {
            r += c >> 16 & 255;
            g += c >> 8 & 255;
            b += c & 255;
        }
        return 0xFF000000 | (int) (r / base.length) << 16 | (int) (g / base.length) << 8 | (int) (b / base.length);
    }

    private void paint(double t) {
        System.arraycopy(style.move == Move.FILM ? film[picture.frame(t)] : base, 0, art.c, 0, base.length);
        switch (style.move) {
            case TWINKLE -> twinkle(t);
            case SPARKS -> {
                flames(t);
                sparks(t);
            }
            case PETALS -> petals(t);
            case DRIFT -> shifted((int) Math.floor(t * 4), 0);
            case BOB -> shifted(0, (int) Math.round(5 * Math.sin(t * 1.7)));
            case SPIN -> spin(t);
            case SWAY -> sway(t);
            case RUN -> run(t);
            case RAIN -> rain(t);
            case GLEAM -> gleam(t);
            case TEAR -> tear(t);
            case FLOW -> flow.paint(art.c, t);
            case HOLE -> {
                twinkle(t);
                matter.paint(art.c, t);
            }
            default -> {
            }
        }
    }

    /** A bad signal: for a moment bands of the picture slip aside and its colours come apart. */
    private void tear(double t) {
        double since = t % 4.3;
        double much = since < 0.45 ? 1 : since > 2.1 && since < 2.3 ? 0.7 : 0;
        int step = (int) (t * 12);
        // A faint band of light always runs down.
        int band = (int) (t * 46) % (H + 60) - 30;
        for (int y = 0; y < H; y++) {
            int block = y / (7 + (int) (12 * Noise.at(step / 2, 611)));
            boolean off = Noise.at(block + step * 31, 612) < 0.42 * much;
            int slip = off ? (int) ((Noise.at(block + step * 17, 613) - 0.5) * 70) : 0;
            int split = much > 0 ? 2 + (int) (4 * much * Noise.at(step, 614)) : Noise.at(step / 5, 615) < 0.5 ? 1 : 0;
            double light = 1 + 0.22 * Math.max(0, 1 - Math.abs(y - band) / 14.0);
            for (int x = 0; x < W; x++) {
                int red = base[y * W + Math.floorMod(x + slip - split, W)] >> 16 & 255;
                int mid = base[y * W + Math.floorMod(x + slip, W)] >> 8 & 255;
                int blue = base[y * W + Math.floorMod(x + slip + split, W)] & 255;
                art.c[y * W + x] = 0xFF000000 | Math.min(255, (int) (red * light)) << 16
                        | Math.min(255, (int) (mid * light)) << 8 | Math.min(255, (int) (blue * light));
            }
        }
    }

    private void lay(int x, int y, int argb, double amount) {
        if (x >= 0 && y >= 0 && x < W && y < H && amount > 0) {
            art.c[y * W + x] = Colors.mix(art.c[y * W + x], argb | 0xFF000000, Math.min(1, amount)) | 0xFF000000;
        }
    }

    private void shifted(int dx, int dy) {
        for (int i = 0; i < over.length; i++) {
            int y = i / W - dy;
            int c = y < 0 || y >= H ? 0 : over[y * W + Math.floorMod(i % W + dx, W)];
            lay(i % W, i / W, c, (c >>> 24) / 255.0);
        }
    }

    /** Turns the galaxy around its middle, slowly. */
    private void spin(double t) {
        double cos = Math.cos(t * 0.12);
        double sin = Math.sin(t * 0.12);
        for (int y = 98 - 78; y < 98 + 78; y++) {
            for (int x = 80 - 78; x < 80 + 78; x++) {
                int dx = x - 80;
                int dy = y - 98;
                if (dx * dx + dy * dy >= 78 * 78) {
                    continue;
                }
                double fx = 80 + dx * cos - dy * sin;
                double fy = 98 + dx * sin + dy * cos;
                int left = (int) fx;
                int top = (int) fy;
                double a = 0;
                double r = 0;
                double g = 0;
                double b = 0;
                for (int k = 0; k < 4; k++) {
                    int c = over[(top + k / 2) * W + left + k % 2];
                    double part = (k % 2 == 0 ? 1 - fx + left : fx - left) * (k / 2 == 0 ? 1 - fy + top : fy - top) * (c >>> 24);
                    a += part;
                    r += part * (c >> 16 & 255);
                    g += part * (c >> 8 & 255);
                    b += part * (c & 255);
                }
                if (a > 0) {
                    lay(x, y, (int) (r / a) << 16 | (int) (g / a) << 8 | (int) (b / a), a / 255);
                }
            }
        }
    }

    /** Curtains of light that swing and come and go, behind the mountains. */
    private void sway(double t) {
        for (int x = 0; x < W; x++) {
            int from = Math.clamp(Math.round(x + 5 * Math.sin(x * 0.045 + t * 0.6) + 2 * Math.sin(x * 0.13 - t * 0.9)), 0, W - 1);
            double light = 0.72 + 0.2 * Math.sin(x * 0.07 - t * 0.8) + 0.12 * Math.sin(x * 0.21 + t * 1.7);
            for (int y = 0; y < H; y++) {
                int c = over[y * W + from];
                lay(x, y, c, (c >>> 24) / 255.0 * light);
            }
        }
        for (int i = 0; i < front.length; i++) {
            lay(i % W, i / W, front[i], (front[i] >>> 24) / 255.0);
        }
    }

    /** Light that runs outwards from the middle, along the lines of the picture. */
    private void run(double t) {
        for (int i = 0; i < over.length; i++) {
            int c = over[i];
            if (c >>> 24 > 0) {
                double far = Math.hypot(i % W - 80, i / W - 114);
                double wave = 0.5 + 0.5 * Math.sin(far * 0.07 - t * 2.6);
                lay(i % W, i / W, c, (c >>> 24) / 255.0 * (0.3 + 0.7 * wave * wave));
            }
        }
    }

    /** Rain, and lightning that flickers for half a second now and then. */
    private void rain(double t) {
        double since = (t + 4) % 6.5;
        double flash = since > 0.55 ? 0 : (1 - since / 0.55) * (Math.sin(since * 48) > -0.35 ? 1 : 0.25);
        if (flash > 0) {
            for (int i = 0; i < over.length; i++) {
                lay(i % W, i / W, over[i], (over[i] >>> 24) / 255.0 * flash);
            }
        }
        for (int i = 0; i < 70; i++) {
            double fall = t * (1.5 + 0.7 * Noise.at(i, 341)) + Noise.at(i, 342);
            double k = fall - Math.floor(fall);
            double x = Noise.at(i + 71 * (int) Math.floor(fall), 343) * (W + 50) - k * 50;
            int length = 5 + (int) (6 * Noise.at(i, 344));
            for (int d = 0; d < length; d++) {
                lay((int) (x + d * 0.2), (int) (k * (H + 20)) - d, 0xFFC4DCF0, 0.12 + 0.3 * (1 - (double) d / length));
            }
        }
    }

    /** A band of light that slides over gold, steel and stones. Dark parts do not reflect it. */
    private void gleam(double t) {
        double at = (t * 95 + 380) % 520 - 60;
        for (int i = 0; i < base.length; i++) {
            double off = (i % W + i / W * 0.6 - at) / 11;
            if (off * off < 6) {
                int c = base[i];
                double light = ((c >> 16 & 255) * 0.4 + (c >> 8 & 255) * 0.5 + (c & 255) * 0.1) / 255;
                lay(i % W, i / W, 0xFFFFFFF0, 0.75 * Math.exp(-off * off) * Math.clamp((light - 0.3) * 1.8, 0, 1));
            }
        }
    }

    /** The tips of the flames swing more than their feet, and they grow and shrink a little. */
    private void flames(double t) {
        for (int y = 0; y < H - 2; y++) {
            double up = 1 - (double) y / H;
            double swing = 13 * up * Math.sin(y * 0.06 + t * 5.2) + 5 * up * Math.sin(y * 0.15 + t * 8.3);
            for (int x = 2; x < W - 2; x++) {
                double grow = 1 + 0.09 * Math.sin(t * 4.1 + x * 0.07) + 0.05 * Math.sin(t * 7.3 - x * 0.11);
                int from = H - 1 - (int) ((H - 1 - y) * grow);
                int c = from < 0 ? 0 : over[from * W + Math.floorMod(x + (int) Math.round(swing), W)];
                lay(x, y, c, (c >>> 24) / 255.0);
            }
        }
    }

    private void sparks(double t) {
        for (int i = 0; i < 26; i++) {
            double life = t * (0.22 + 0.2 * Noise.at(i, 311)) + Noise.at(i, 312);
            double k = life - Math.floor(life);
            double x = 12 + Noise.at(i + 31 * (int) Math.floor(life), 313) * (W - 24) + 6 * Math.sin(t * 2 + i);
            dot(x, 196 - k * 176, 1.7 - k, spark, Math.min(1, k * 8) * (1 - k));
        }
    }

    private void petals(double t) {
        for (int i = 0; i < 13; i++) {
            double fall = t * (0.045 + 0.03 * Noise.at(i, 321)) + Noise.at(i, 322);
            double k = fall - Math.floor(fall);
            double x = Noise.at(i, 323) * (W + 60) - k * 60 + 7 * Math.sin(t * 1.3 + i * 2);
            double y = 40 + k * 212;
            // They turn over while they fall.
            double wide = 0.5 + 2.6 * Math.abs(Math.sin(t * 1.9 + i));
            for (int dy = -4; dy <= 4; dy++) {
                for (int dx = -4; dx <= 4; dx++) {
                    double a = (dx * 0.8 + dy * 0.6) / 3.6;
                    double b = (dy * 0.8 - dx * 0.6) / wide;
                    lay((int) x + dx, (int) y + dy, spark, (1.15 - a * a - b * b) * 2 * Math.min(1, 6 * Math.min(k, 1 - k)));
                }
            }
        }
    }

    /** Small lights that are already in the picture flare up one after the other. */
    private void twinkle(double t) {
        for (int i = 0; i < W * H; i++) {
            int c = base[i];
            if ((c >> 8 & 255) < 170 || (c & 255) < 170 || i % W < 5 || i % W > W - 6 || i / W < 5 || i / W > H - 6) {
                continue;
            }
            if (dark(base[i - 5]) && dark(base[i + 5]) && dark(base[i - 5 * W]) && dark(base[i + 5 * W])) {
                double way = 0.5 + 0.5 * Math.sin(t * (1.2 + 2.5 * Noise.at(i / W / 8 * 40 + i % W / 8, 331)) + 40 * Noise.at(i / W / 8 * 40 + i % W / 8, 332));
                art.c[i] = Colors.mix(c, base[i - 5], 0.75 * way);
            }
        }
    }

    private static boolean dark(int c) {
        return (c >> 8 & 255) < 130;
    }

    private void dot(double x, double y, double r, int argb, double amount) {
        for (int dy = -3; dy <= 3; dy++) {
            for (int dx = -3; dx <= 3; dx++) {
                double d = Math.hypot((int) x + dx + 0.5 - x, (int) y + dy + 0.5 - y);
                lay((int) x + dx, (int) y + dy, argb, amount * Math.clamp(r + 0.7 - d, 0, 1));
            }
        }
    }

    @Override
    public void repaint(double time, Paper paper) {
        if (style.move != Move.STILL) {
            paint(time);
            paper.paint(sheet);
        }
    }

    @Override
    public Pix picture() {
        return art;
    }

    // The slab

    @Override
    public void draw(Motion.Pose pose, Layers on) {
        hang(pose);
        body(on.solid());
        if (style.glow > 0) {
            double light = style.glow * (1 - style.pulse * (0.5 + 0.5 * Math.sin(pose.time * 2.1)));
            // Light adds to what is there, so the black parts of the picture stay black.
            int tint = (int) (255 * light) << 24 | 0xFFFFFF;
            for (int row = 0; row < ROWS; row++) {
                corner(on.shine(), row, -1, THICK + 0.003, tint);
                corner(on.shine(), row + 1, -1, THICK + 0.003, tint);
                corner(on.shine(), row + 1, 1, THICK + 0.003, tint);
                corner(on.shine(), row, 1, THICK + 0.003, tint);
            }
        }
    }

    /** For every row: a point in the middle of its inner side, the way to the player's left and the way outwards. */
    private void hang(Motion.Pose pose) {
        int last = pose.cape.length - 1;
        // Straight only works with nothing in the way.
        boolean bends = wavy || pose.bulk != null || pose.seat < 2;
        double run = pose.time * 2.4 + pose.run * 3;
        double swell = pose.seat < 2 ? 0 : bends ? wind * (0.022 + 0.03 * pose.speed + 0.03 * pose.air) : 0;
        double[] top = pose.cape[0];
        double[] end = pose.cape[last - 2];
        double far = Math.max(1e-6, Math.sqrt(square(end[0] - top[0]) + square(end[1] - top[1]) + square(end[2] - top[2])));
        for (int row = 0; row <= ROWS; row++) {
            double s = (double) row / ROWS;
            double[] f = frame[row];
            if (bends) {
                double at = s * LONG / CHAIN * last;
                int i = Math.min(last - 1, (int) at);
                double t = at - i;
                for (int k = 0; k < 3; k++) {
                    double b = pose.cape[i][k];
                    double c = pose.cape[i + 1][k];
                    double a = i > 0 ? pose.cape[i - 1][k] : 2 * b - c;
                    double d = i + 2 <= last ? pose.cape[i + 2][k] : 2 * c - b;
                    f[k] = b + 0.5 * t * (c - a + t * (2 * a - 5 * b + 4 * c - d + t * (3 * (b - c) + d - a)));
                }
            } else {
                for (int k = 0; k < 3; k++) {
                    f[k] = top[k] + (end[k] - top[k]) / far * s * LONG;
                }
            }
            // Waves run down the cape and only ever push outwards, so it never waves into the player.
            f[2] = Math.max(f[2], BACK) + swell * Math.pow(s, 1.3) * (1 + Math.sin(s * 6.8 - run));
        }
        for (int row = 0; row <= ROWS; row++) {
            double[] a = frame[Math.max(0, row - 1)];
            double[] b = frame[Math.min(ROWS, row + 1)];
            double[] f = frame[row];
            double s = (double) row / ROWS;
            // At the shoulders it is held level, further down it leans along.
            double free = pose.seat < 2 ? 0 : Math.min(1, s * 1.6);
            double tx = (b[0] - a[0]) * 0.75 * free * free * (3 - 2 * free);
            double ty = b[1] - a[1];
            double tz = b[2] - a[2];
            double length = Math.max(1e-9, Math.sqrt(tx * tx + ty * ty + tz * tz));
            tx /= length;
            ty /= length;
            tz /= length;
            double flat = Math.max(0.1, Math.sqrt(1 - tx * tx));
            f[3] = flat;
            f[4] = -tx * ty / flat;
            f[5] = -tx * tz / flat;
            f[6] = f[4] * tz - f[5] * ty;
            f[7] = f[5] * tx - f[3] * tz;
            f[8] = f[3] * ty - f[4] * tx;
            // Bends show better with a little shade where the cape faces the ground.
            shade[row] = 0xFF000000 | 0x010101 * (255 - (int) (70 * Math.clamp(f[7] + 0.05, 0, 0.6)));
        }
    }

    private static double square(double a) {
        return a * a;
    }

    private void body(Brush brush) {
        for (int row = 0; row < ROWS; row++) {
            corner(brush, row, -1, THICK, shade[row]);
            corner(brush, row + 1, -1, THICK, shade[row + 1]);
            corner(brush, row + 1, 1, THICK, shade[row + 1]);
            corner(brush, row, 1, THICK, shade[row]);
            inner(brush, row, 1);
            inner(brush, row + 1, 1);
            inner(brush, row + 1, -1);
            inner(brush, row, -1);
            for (int side = -1; side <= 1; side += 2) {
                rim(brush, side < 0 ? row : row + 1, side, 0);
                rim(brush, side < 0 ? row + 1 : row, side, 0);
                rim(brush, side < 0 ? row + 1 : row, side, THICK);
                rim(brush, side < 0 ? row : row + 1, side, THICK);
            }
        }
        for (int end = 0; end <= ROWS; end += ROWS) {
            int near = end == 0 ? 1 : -1;
            rim(brush, end, -near, 0);
            rim(brush, end, -near, THICK);
            rim(brush, end, near, THICK);
            rim(brush, end, near, 0);
        }
    }

    /** side is -1 where the picture's left is, which is the player's left. */
    private void corner(Brush brush, int row, int side, double out, int tint) {
        point(brush, sheet, row, side, out, side < 0 ? 0 : 1, (double) row / ROWS, tint);
    }

    private void inner(Brush brush, int row, int side) {
        point(brush, lining, row, side, 0, 0.5, 0.5, 0xFFFFFFFF);
    }

    /** The thin sides carry on the colours at the edge of the picture. */
    private void rim(Brush brush, int row, int side, double out) {
        double v = Math.clamp((double) row / ROWS, 0.5 / H, 1 - 0.5 / H);
        point(brush, sheet, row, side, out, side < 0 ? 0.5 / W : 1 - 0.5 / W, v, 0xFFC8C8C8);
    }

    private void point(Brush brush, Sheet from, int row, int side, double out, double u, double v, int tint) {
        double[] f = frame[row];
        double x = -side * HALF;
        brush.point(from, f[0] + f[3] * x + f[6] * out, f[1] + f[4] * x + f[7] * out, f[2] + f[5] * x + f[8] * out, u, v, tint);
    }
}
