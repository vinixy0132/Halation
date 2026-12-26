package com.vinixy.vista.core;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * A small world of blocks as the player sees it, for the previews in the menu. It is painted ray by ray with the
 * pictures of the resource packs in use, under the chosen sky.
 */
public final class Diorama {
    /** The pictures it needs, by their names in a resource pack. */
    public static final List<String> TILES = List.of("grass_block_top", "grass_block_side", "grass_block_side_overlay",
            "dirt", "stone", "oak_log", "oak_log_top", "oak_leaves", "short_grass", "poppy", "dandelion", "sand");

    /** Where the player stands: before a single block, or with a free view over the valley. */
    public enum Shot {
        BLOCK(41.35, 9.72, 6.3, -21, -11, 52), VALLEY(40, 11.2, 3, 4, -3, 60);

        private final double x;
        private final double y;
        private final double z;
        private final double[] ahead;
        private final double[] right;
        private final double[] up;
        private final double open;

        Shot(double x, double y, double z, double yaw, double pitch, double fov) {
            this.x = x;
            this.y = y;
            this.z = z;
            double a = Math.toRadians(yaw);
            double b = Math.toRadians(pitch);
            ahead = new double[] {Math.sin(a) * Math.cos(b), Math.sin(b), Math.cos(a) * Math.cos(b)};
            right = new double[] {Math.cos(a), 0, -Math.sin(a)};
            up = new double[] {-Math.sin(a) * Math.sin(b), Math.cos(b), -Math.cos(a) * Math.sin(b)};
            open = Math.tan(Math.toRadians(fov / 2));
        }

        /** Where a point of the world lies in a picture of this size. */
        double[] place(double px, double py, double pz, double width, double height) {
            double dx = px - x;
            double dy = py - y;
            double dz = pz - z;
            double far = dx * ahead[0] + dy * ahead[1] + dz * ahead[2];
            double unit = height / 2 / open / far;
            return new double[] {width / 2 + (dx * right[0] + dz * right[2]) * unit,
                height / 2 - (dx * up[0] + dy * up[1] + dz * up[2]) * unit};
        }
    }

    /** One square picture with smaller copies of itself, so that far blocks do not flicker into noise. */
    public static final class Tile {
        private final int[][] sizes;

        /** Takes the first square of the picture, which is the first moment of a moving one. */
        public Tile(int width, int[] pixels) {
            int levels = 1 + Math.max(0, 31 - Integer.numberOfLeadingZeros(Math.max(1, width)));
            sizes = new int[levels][];
            sizes[0] = Arrays.copyOf(pixels, width * width);
            for (int i = 1, w = width / 2; i < levels; i++, w /= 2) {
                int[] from = sizes[i - 1];
                int wide = (int) Math.round(Math.sqrt(from.length));
                sizes[i] = new int[w * w];
                for (int k = 0; k < w * w; k++) {
                    int at = k / w * 2 * wide + k % w * 2;
                    sizes[i][k] = blend(from[at], from[at + 1], from[at + wide], from[at + wide + 1]);
                }
            }
        }

        private static int blend(int... four) {
            int a = 0;
            int r = 0;
            int g = 0;
            int b = 0;
            for (int c : four) {
                int part = c >>> 24;
                a += part;
                r += (c >> 16 & 255) * part;
                g += (c >> 8 & 255) * part;
                b += (c & 255) * part;
            }
            return a == 0 ? 0 : a / 4 << 24 | r / a << 16 | g / a << 8 | b / a;
        }

        /** texels says how much of the picture's width one pixel of the painting covers. */
        private int at(double u, double v, double part) {
            double wide = Math.sqrt(sizes[0].length);
            int level = part * wide <= 1.2 ? 0 : (int) Math.min(sizes.length - 1, Math.log(part * wide) / Math.log(2) + 0.6);
            int[] from = sizes[level];
            int w = (int) Math.round(Math.sqrt(from.length));
            return from[Math.clamp((int) (v * w), 0, w - 1) * w + Math.clamp((int) (u * w), 0, w - 1)];
        }
    }

    private static final int WIDE = 80;
    private static final int HIGH = 40;
    private static final int DEEP = 104;
    private static final int GROUND = 8;
    private static final byte AIR = 0;
    private static final byte GRASS = 1;
    private static final byte DIRT = 2;
    private static final byte STONE = 3;
    private static final byte LOG = 4;
    private static final byte LEAVES = 5;
    private static final byte SAND = 6;
    private static final byte WATER = 7;
    private static final byte WEED = 8;
    private static final byte POPPY = 9;
    private static final byte DANDELION = 10;
    /** The block that stands alone in front of the player. */
    private static final int[] BLOCK = {39, GROUND, 9};
    private static final double[] SUN = {-0.52, 0.76, -0.39};
    private static final int LAWN = 0x91BD59;
    private static final int CROWN = 0x77AB2F;
    private static final int[][] TREES = {{29, 24, 5}, {52, 38, 5}, {23, 40, 6}, {58, 27, 6}, {43, 58, 5}, {31, 62, 6}, {66, 46, 5},
        {17, 30, 5}, {36, 47, 4}, {61, 66, 6}, {20, 60, 5}, {49, 74, 6}, {12, 48, 6}, {70, 34, 5}, {27, 80, 5}, {39, 84, 6}};

    /** Built when the first picture is painted. */
    private static final class World {
        static final byte[] CELLS = build();

        private static byte[] build() {
            byte[] cells = new byte[WIDE * HIGH * DEEP];
            for (int z = 0; z < DEEP; z++) {
                for (int x = 0; x < WIDE; x++) {
                    column(cells, x, z);
                }
            }
            for (int[] t : TREES) {
                tree(cells, t[0], t[1], t[2]);
            }
            return cells;
        }

        private static int height(int x, int z) {
            double aside = smooth(9, 36, Math.abs(x - 40 - 5 * Math.sin(z * 0.07)));
            double far = smooth(26, 96, z);
            double rough = Noise.cloud(x * 0.055, z * 0.055, 701);
            double rise = aside * (3 + 9 * rough) + far * 13 * rough * (0.35 + 0.65 * aside) + 1.4 * smooth(14, 30, z) * rough;
            return GROUND + (int) Math.round(rise);
        }

        private static void column(byte[] cells, int x, int z) {
            int top = Math.min(HIGH - 12, height(x, z));
            double pond = Math.hypot((x - 50) / 9.0, (z - 22) / 6.5) + 0.25 * Noise.cloud(x * 0.3, z * 0.3, 702);
            boolean wet = pond < 1 && top <= GROUND + 1;
            if (wet || pond < 1.25 && top <= GROUND + 1) {
                top = GROUND;
            }
            for (int y = 0; y < top; y++) {
                cells[at(x, y, z)] = y == top - 1 ? wet ? WATER : pond < 1.25 && top == GROUND ? SAND : GRASS
                        : y > top - 4 ? wet ? SAND : DIRT : STONE;
            }
            double luck = Noise.at(z * WIDE + x, 703);
            boolean close = Math.abs(x - BLOCK[0]) < 2 && z < BLOCK[2] + 2;
            if (cells[at(x, top - 1, z)] == GRASS && z > 5 && !close && luck < 0.2) {
                cells[at(x, top, z)] = luck < 0.022 ? POPPY : luck < 0.045 ? DANDELION : WEED;
            }
        }

        private static void tree(byte[] cells, int x, int z, int trunk) {
            int y = height(x, z);
            for (int up = trunk - 2; up <= trunk + 1; up++) {
                int half = up < trunk ? 2 : 1;
                for (int dz = -half; dz <= half; dz++) {
                    for (int dx = -half; dx <= half; dx++) {
                        boolean corner = Math.abs(dx) == half && Math.abs(dz) == half;
                        int i = at(x + dx, y + up, z + dz);
                        if (cells[i] != GRASS && (!corner || up < trunk && Noise.at(i, 704) < 0.6)) {
                            cells[i] = LEAVES;
                        }
                    }
                }
            }
            for (int up = 0; up < trunk; up++) {
                cells[at(x, y + up, z)] = LOG;
            }
        }
    }

    private static int at(int x, int y, int z) {
        return (y * DEEP + z) * WIDE + x;
    }

    private byte cell(int x, int y, int z) {
        if (shot == Shot.BLOCK && x == BLOCK[0] && y == BLOCK[1] && z == BLOCK[2]) {
            return GRASS;
        }
        return x < 0 || y < 0 || z < 0 || x >= WIDE || y >= HIGH || z >= DEEP ? AIR : World.CELLS[at(x, y, z)];
    }

    private boolean full(int x, int y, int z) {
        byte c = cell(x, y, z);
        return c != AIR && c < WATER;
    }

    private static double smooth(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private final Shot shot;
    private final Map<String, Tile> tiles;
    private final Look look;
    private final int width;
    private final int height;
    private final int[] sky;
    private final int lawn;
    private final int crown;
    /** Light in the shade and what the sun adds to it. */
    private final double[] shade = new double[3];
    private final double[] sun = new double[3];
    /** How wide a pixel is at a distance of one block. */
    private final double pixel;
    /** How much closer everything is, around the place that stays where it is. */
    private final double zoom;
    private final double stillX;
    private final double stillY;

    private Diorama(Look look, Shot shot, Map<String, Tile> tiles, int width, int height, double zoom) {
        this.look = look;
        this.shot = shot;
        this.tiles = tiles;
        this.width = width;
        this.height = height;
        this.zoom = zoom;
        double[] still = middle(shot, width, height);
        stillX = still[0];
        stillY = still[1];
        pixel = 2 * shot.open / height / zoom;
        double level = height / 2.0 * (1 + shot.ahead[1] / shot.up[1] / shot.open);
        int rows = Math.clamp((int) level + height / 14, 8, height);
        // More of the sky than there is room for, so that what hangs in it can be seen.
        sky = Arrays.copyOf(Backdrop.paint(look, width, rows, 46.0 / rows), width * height);
        for (int i = width * rows; i < sky.length; i++) {
            sky[i] = 0xFF000000 | look.gradient(0);
        }
        boolean usual = look.equals(SkyPreset.VANILLA.look);
        lawn = usual ? LAWN : Colors.mix(LAWN, tone(look.land()), 0.26);
        crown = usual ? CROWN : Colors.mix(CROWN, tone(look.land()), 0.26);
        int over = Colors.mix(look.middle(), look.top(), 0.35);
        double bright = Math.clamp(0.42 + 0.85 * light(Colors.mix(look.horizon(), look.middle(), 0.4)), 0.56, 1);
        for (int k = 0; k < 3; k++) {
            int shift = 16 - 8 * k;
            shade[k] = bright * 0.60 * (0.62 + 0.38 * (over >> shift & 255) / 255 / Math.max(0.2, light(over)));
            sun[k] = bright * 0.50 * (0.60 + 0.40 * (look.horizon() >> shift & 255) / 255 / Math.max(0.2, light(look.horizon())));
        }
    }

    /** The same colour as bright as grass, because the light of the scene darkens it once more. */
    private static int tone(int land) {
        double more = 0.62 / Math.max(0.05, light(land));
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            double part = 0.62 * 255 + ((land >> shift & 255) * more - 0.62 * 255) * 0.8;
            out |= (int) Math.clamp(part, 0, 255) << shift;
        }
        return out;
    }

    private static double light(int c) {
        return ((c >> 16 & 255) * 0.3 + (c >> 8 & 255) * 0.59 + (c & 255) * 0.11) / 255;
    }

    /** ARGB pixels, row by row. Where a tile is missing its block has one plain colour. */
    public static int[] paint(Look look, Shot shot, Map<String, Tile> tiles, int width, int height, double zoom) {
        return new Diorama(look, shot, tiles, width, height, zoom).paint();
    }

    /** The edges of the single block that can be seen, as lines (x0, y0, x1, y1) in a picture of this size. */
    public static double[][] edges(double width, double height) {
        double out = 0.004;
        double[][] p = new double[8][];
        for (int i = 0; i < 8; i++) {
            p[i] = Shot.BLOCK.place(BLOCK[0] + (i & 1) * (1 + out) - out / 2, BLOCK[1] + (i >> 1 & 1) * (1 + out) - out / 2,
                    BLOCK[2] + (i >> 2) * (1 + out) - out / 2, width, height);
        }
        // From here its front, its right side and its top can be seen.
        int[][] lines = {{0, 1}, {1, 3}, {3, 2}, {2, 0}, {1, 5}, {5, 7}, {7, 3}, {7, 6}, {6, 2}};
        double[][] found = new double[lines.length][];
        for (int i = 0; i < lines.length; i++) {
            double[] a = p[lines[i][0]];
            double[] b = p[lines[i][1]];
            found[i] = new double[] {a[0], a[1], b[0], b[1]};
        }
        return found;
    }

    /** What stays in its place when a picture of this size is zoomed: the single block, or the middle of the view. */
    public static double[] middle(Shot shot, double width, double height) {
        return shot != Shot.BLOCK ? new double[] {width / 2, height / 2} : shot.place(BLOCK[0] + 0.5, BLOCK[1] + 0.5, BLOCK[2] + 0.5, width, height);
    }

    private int[] paint() {
        int[] out = new int[width * height];
        int[] what = new int[width * height];
        IntStream.range(0, height).parallel().forEach(y -> {
            Ray ray = new Ray();
            for (int x = 0; x < width; x++) {
                out[y * width + x] = ray.color(x + 0.5, y + 0.5);
                what[y * width + x] = ray.what;
            }
        });
        // Only where two things meet a pixel has to be looked at more closely.
        int[] fine = out.clone();
        IntStream.range(0, height).parallel().forEach(y -> {
            Ray ray = new Ray();
            for (int x = 0; x < width; x++) {
                int i = y * width + x;
                boolean edge = x > 0 && what[i - 1] != what[i] || x < width - 1 && what[i + 1] != what[i]
                        || y > 0 && what[i - width] != what[i] || y < height - 1 && what[i + width] != what[i];
                if (edge) {
                    fine[i] = Tile.blend(ray.color(x + 0.25, y + 0.2), ray.color(x + 0.8, y + 0.25), ray.color(x + 0.2, y + 0.75),
                            ray.color(x + 0.75, y + 0.8));
                }
            }
        });
        return fine;
    }

    /** Follows one line of sight after the other. */
    private final class Ray {
        /** What was hit last: a different number for every side of every block. */
        int what;
        private double far;
        private int cx;
        private int cy;
        private int cz;
        private int side;
        private byte found;
        private double hitX;
        private double hitY;
        private double hitZ;
        private int seen;

        int color(double px, double py) {
            px = stillX + (px - stillX) / zoom;
            py = stillY + (py - stillY) / zoom;
            double a = (px - width / 2.0) * pixel * zoom;
            double b = (height / 2.0 - py) * pixel * zoom;
            double dx = shot.ahead[0] + shot.right[0] * a + shot.up[0] * b;
            double dy = shot.ahead[1] + shot.up[1] * b;
            double dz = shot.ahead[2] + shot.right[2] * a + shot.up[2] * b;
            double n = 1 / Math.sqrt(dx * dx + dy * dy + dz * dz);
            int behind = sky[Math.min(height - 1, (int) py) * width + Math.min(width - 1, (int) px)];
            return 0xFF000000 | look(shot.x, shot.y, shot.z, dx * n, dy * n, dz * n, behind, true);
        }

        private int look(double x, double y, double z, double dx, double dy, double dz, int behind, boolean first) {
            boolean hit = go(x, y, z, dx, dy, dz, 120, true);
            if (first) {
                what = hit ? at(cx, cy, cz) * 8 + side + 1 : 0;
            }
            if (!hit) {
                return clouds(x, y, z, dx, dy, dz, behind);
            }
            double away = far;
            int color;
            if (found == WATER) {
                // Still water shows the sky and the hills on the other side.
                double wave = 0.012 * Math.sin(hitX * 5 + hitZ * 9) + 0.008 * Math.sin(hitX * 13 - hitZ * 4);
                double shine = 0.3 + 0.7 * Math.pow(1 - Math.abs(dy), 4);
                double wx = hitX;
                double wy = hitY;
                double wz = hitZ;
                int above = look.gradient(Math.toDegrees(Math.asin(Math.abs(dy))));
                int back = first ? look(wx, wy + 0.001, wz, dx + wave, -dy, dz, above, false) : above;
                color = Colors.mix(lit(0x3F78E4, 1, true), back, shine);
            } else {
                boolean sunny = found >= WEED || side == 2 || side == 0 || side == 4;
                double part = away * pixel;
                int base = seen;
                double soft = found >= WEED ? 0.95 : side == 2 ? 1 : side == 3 ? 0.5 : side > 3 ? 0.82 : 0.66;
                soft *= found >= WEED ? 1 : corners();
                double ox = hitX + (side == 0 ? -0.002 : side == 1 ? 0.002 : 0);
                double oy = hitY + (side == 2 ? 0.002 : 0) + (found >= WEED ? 0.02 : 0);
                double oz = hitZ + (side == 4 ? -0.002 : side == 5 ? 0.002 : 0);
                sunny = sunny && part < 1 && !go(ox, oy, oz, SUN[0], SUN[1], SUN[2], 34, false);
                color = lit(base, soft, sunny);
            }
            double fog = smooth(34, 100, away);
            return Colors.mix(color, behind, fog) & 0xFFFFFF;
        }

        private int lit(int base, double soft, boolean sunny) {
            int out = 0;
            for (int k = 0; k < 3; k++) {
                int shift = 16 - 8 * k;
                double value = (base >> shift & 255) * soft * (shade[k] + (sunny ? sun[k] : 0));
                out |= (int) Math.min(255, value) << shift;
            }
            return out;
        }

        /** Flat clouds of large squares, as in the game, by day only. */
        private int clouds(double x, double y, double z, double dx, double dy, double dz, int behind) {
            if (look.stars() > 0.2 || dy < 0.03) {
                return behind & 0xFFFFFF;
            }
            double t = (46 - y) / dy;
            double u = (x + dx * t) / 11 + 40;
            double v = (z + dz * t) / 11 + 40;
            if (Noise.cloud(Math.floor(u) * 0.37, Math.floor(v) * 0.37, 705) < 0.56) {
                return behind & 0xFFFFFF;
            }
            return Colors.mix(behind, Colors.mix(0xFFFFFF, look.horizon(), 0.25), 0.72 * smooth(420, 120, t)) & 0xFFFFFF;
        }

        /** Darker where blocks meet, as the game's smooth lighting does it. */
        private double corners() {
            int nx = side == 0 ? -1 : side == 1 ? 1 : 0;
            int ny = side == 2 ? 1 : side == 3 ? -1 : 0;
            int nz = side == 4 ? -1 : side == 5 ? 1 : 0;
            double u = side < 2 ? hitZ - cz : hitX - cx;
            double v = side == 2 || side == 3 ? hitZ - cz : hitY - cy;
            double sum = 0;
            for (int i = 0; i < 4; i++) {
                int a = i % 2 * 2 - 1;
                int b = i / 2 * 2 - 1;
                boolean one = near(nx, ny, nz, a, 0);
                boolean two = near(nx, ny, nz, 0, b);
                int closed = one && two ? 3 : (one ? 1 : 0) + (two ? 1 : 0) + (near(nx, ny, nz, a, b) ? 1 : 0);
                sum += (a < 0 ? 1 - u : u) * (b < 0 ? 1 - v : v) * (1 - 0.17 * closed);
            }
            return sum;
        }

        private boolean near(int nx, int ny, int nz, int a, int b) {
            return side < 2 ? full(cx + nx, cy + b, cz + a) : side < 4 ? full(cx + a, cy + ny, cz + b)
                    : full(cx + a, cy + b, cz + nz);
        }

        /** Steps from block to block until something is in the way. */
        private boolean go(double x, double y, double z, double dx, double dy, double dz, double most, boolean paint) {
            int ix = (int) Math.floor(x);
            int iy = (int) Math.floor(y);
            int iz = (int) Math.floor(z);
            int sx = dx > 0 ? 1 : -1;
            int sy = dy > 0 ? 1 : -1;
            int sz = dz > 0 ? 1 : -1;
            double stepX = 1 / Math.max(1e-9, Math.abs(dx));
            double stepY = 1 / Math.max(1e-9, Math.abs(dy));
            double stepZ = 1 / Math.max(1e-9, Math.abs(dz));
            double tx = (dx > 0 ? ix + 1 - x : x - ix) * stepX;
            double ty = (dy > 0 ? iy + 1 - y : y - iy) * stepY;
            double tz = (dz > 0 ? iz + 1 - z : z - iz) * stepZ;
            double t = 0;
            int face = -1;
            while (t < most) {
                byte c = cell(ix, iy, iz);
                if (c != AIR && (face >= 0 || c >= WEED)) {
                    if (paint ? hit(c, x, y, z, dx, dy, dz, t, ix, iy, iz, face) : c < WATER) {
                        return true;
                    }
                }
                if (tx < ty && tx < tz) {
                    ix += sx;
                    t = tx;
                    tx += stepX;
                    face = sx > 0 ? 0 : 1;
                } else if (ty < tz) {
                    iy += sy;
                    t = ty;
                    ty += stepY;
                    face = sy > 0 ? 3 : 2;
                } else {
                    iz += sz;
                    t = tz;
                    tz += stepZ;
                    face = sz > 0 ? 4 : 5;
                }
                if (iy < 0 || iy >= HIGH && dy > 0 || iz >= DEEP && dz > 0 || iz < 0 && dz < 0
                        || ix < 0 && dx < 0 || ix >= WIDE && dx > 0) {
                    return false;
                }
            }
            return false;
        }

        private boolean hit(byte c, double x, double y, double z, double dx, double dy, double dz, double t, int ix, int iy,
                            int iz, int face) {
            if (c >= WEED) {
                return weed(c, x, y, z, dx, dy, dz, ix, iy, iz);
            }
            hitX = x + dx * t;
            hitY = y + dy * t;
            hitZ = z + dz * t;
            double u = Math.clamp(face < 2 ? hitZ - iz : hitX - ix, 0, 1);
            double v = Math.clamp(face == 2 || face == 3 ? hitZ - iz : iy + 1 - hitY, 0, 1);
            double turn = Math.abs(face < 2 ? dx : face < 4 ? dy : dz);
            double part = t * pixel / Math.max(0.12, turn);
            int color = switch (c) {
                case GRASS -> face == 2 ? tinted("grass_block_top", u, v, part, lawn, 0xA8A8A8)
                        : face == 3 ? tile("dirt", u, v, part, 0x866043) : edge(u, v, part);
                case DIRT -> tile("dirt", u, v, part, 0x866043);
                case STONE -> tile("stone", u, v, part, 0x7D7D7D);
                case SAND -> tile("sand", u, v, part, 0xDBCFA3);
                case LOG -> face == 2 || face == 3 ? tile("oak_log_top", u, v, part, 0x97794A) : tile("oak_log", u, v, part, 0x6D5533);
                case LEAVES -> tinted("oak_leaves", u, v, part, crown, 0x909090);
                default -> 0xFFFFFFFF;
            };
            if (color >>> 24 < (part > 0.05 ? 60 : 110)) {
                return false;
            }
            take(c, t, ix, iy, iz, face, color);
            return true;
        }

        private void take(byte c, double t, int ix, int iy, int iz, int face, int color) {
            found = c;
            far = t;
            cx = ix;
            cy = iy;
            cz = iz;
            side = face;
            seen = color;
        }

        /** Two pictures that stand crosswise. */
        private boolean weed(byte c, double x, double y, double z, double dx, double dy, double dz, int ix, int iy, int iz) {
            double lx = x - ix;
            double lz = z - iz;
            double best = Double.MAX_VALUE;
            int color = 0;
            for (int i = 0; i < 2; i++) {
                double t = i == 0 ? (lz - lx) / (dx - dz) : (1 - lx - lz) / (dx + dz);
                double u = lx + dx * t;
                double v = iy + 1 - (y + dy * t);
                if (t <= 0 || t >= best || u < 0.08 || u > 0.92 || v < 0 || v > 1) {
                    continue;
                }
                double part = t * pixel * 1.3;
                int here = c == WEED ? tinted("short_grass", u, v, part, lawn, 0) : tile(c == POPPY ? "poppy" : "dandelion", u, v, part, 0);
                if (here >>> 24 > 90) {
                    best = t;
                    color = here;
                }
            }
            if (color == 0) {
                return false;
            }
            hitX = x + dx * best;
            hitY = y + dy * best;
            hitZ = z + dz * best;
            take(c, best, ix, iy, iz, 2, color);
            return true;
        }

        /** The side of a grass block: earth with grass that hangs over it. */
        private int edge(double u, double v, double part) {
            int earth = tile("grass_block_side", u, v, part, v < 0.2 ? 0x6E8F45 : 0x866043);
            int over = tinted("grass_block_side_overlay", u, v, part, lawn, 0);
            return 0xFF000000 | Colors.mix(earth, over, (over >>> 24) / 255.0);
        }

        private int tile(String name, double u, double v, double part, int plain) {
            Tile t = tiles.get(name);
            return t == null ? plain == 0 ? 0 : 0xFF000000 | plain : t.at(u, v, part);
        }

        private int tinted(String name, double u, double v, double part, int tint, int plain) {
            int c = tile(name, u, v, part, plain);
            return c & 0xFF000000 | Backdrop.multiply(c, tint);
        }
    }
}
