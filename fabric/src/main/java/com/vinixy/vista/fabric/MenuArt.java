package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Atlas;
import com.vinixy.vista.core.Backdrop;
import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.Brush;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.HitEffect;
import com.vinixy.vista.core.Look;
import com.vinixy.vista.core.Motes;
import com.vinixy.vista.core.Region;
import com.vinixy.vista.core.Thumbnail;
import com.vinixy.vista.core.SkyPreset;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.Wardrobe;
import com.vinixy.vista.core.Wardrobe.Shot;
import com.vinixy.vista.core.WorldEffects;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;

/** Paints the menu's pictures. Everything here is slow and runs in the background. */
final class MenuArt {
    private static final String[] CLOUD = {
        "   #####         ", " ##########  ### ", "#################", "  ######  ###### "};

    /** The stage is seen from this many degrees above, which makes its circles this flat. */
    static final double PITCH = 12;
    static final double FLAT = Math.sin(Math.toRadians(PITCH));
    /** The podium in blocks: how far its pictures reach around the middle of its top, and its own size. */
    static final double SIDE = 1.75;
    static final double ABOVE = 1.7;
    static final double BELOW = 0.95;
    static final double RADIUS = 1.02;
    private static final double STEP = 1.2;
    private static final double THICK = 0.13;
    /** Share of the backdrop that is floor. */
    static final double FLOOR = 0.24;

    /** The podium comes in layers, so its light can take any colour and breathe. */
    enum Layer { GLASS, GLOW, TUBE }

    /** Texture positions that are already between 0 and 1. */
    private static final Region AS_IS = new Region() {
        @Override
        public float u(double amount) {
            return (float) amount;
        }

        @Override
        public float v(double amount) {
            return (float) amount;
        }
    };
    /** Six boxes of the player: x, y, z of two corners, y pointing down. */
    private static final double[][] BODY = {{-0.25, -0.5, -0.25, 0.25, 0, 0.25}, {-0.25, 0, -0.125, 0.25, 0.75, 0.125},
        {-0.5, 0, -0.125, -0.25, 0.75, 0.125}, {0.25, 0, -0.125, 0.5, 0.75, 0.125}, {-0.25, 0.75, -0.125, 0, 1.5, 0.125},
        {0, 0.75, -0.125, 0.25, 1.5, 0.125}};
    private static final Map<Object, Crop> CROPS = new ConcurrentHashMap<>();
    private static int[] atlas;

    private MenuArt() {
    }

    /** Kept only while the menu is open, because it is large. */
    private static synchronized int[] atlas() {
        if (atlas == null) {
            atlas = Atlas.pixels();
        }
        return atlas;
    }

    static synchronized void forget() {
        atlas = null;
    }

    static Wardrobe wardrobe() {
        return new Wardrobe(atlas());
    }

    /** Paints a picture of the given size. */
    interface Painter {
        int[] paint(int width, int height);
    }

    /** A square part of a picture around what matters in it, as shares of its width and height. */
    record Crop(double x, double y, double zoom) {
        private static final int LOOK = 72;

        /** Finds what is in some small pictures but not in the bare one. */
        static Crop around(Painter bare, List<Painter> pictures) {
            int[] nothing = bare.paint(LOOK, LOOK);
            int left = LOOK;
            int right = 0;
            int top = LOOK;
            int bottom = 0;
            for (Painter picture : pictures) {
                int[] pixels = picture.paint(LOOK, LOOK);
                for (int i = 0; i < pixels.length; i++) {
                    if (differs(pixels[i], nothing[i])) {
                        left = Math.min(left, i % LOOK);
                        right = Math.max(right, i % LOOK + 1);
                        top = Math.min(top, i / LOOK);
                        bottom = Math.max(bottom, i / LOOK + 1);
                    }
                }
            }
            double share = Math.max(right - left, bottom - top) * 1.2 / LOOK;
            return new Crop((left + right) / 2.0 / LOOK, (top + bottom) / 2.0 / LOOK,
                    Math.clamp(1 / Math.max(0.01, share), 1, 2.2));
        }

        /** The same picture from closer up. */
        int[] paint(Painter picture, int width, int height) {
            int wide = (int) Math.ceil(width * zoom);
            int high = (int) Math.ceil(height * zoom);
            int left = Math.clamp((int) (x * wide - width / 2.0), 0, wide - width);
            int top = Math.clamp((int) (y * high - height / 2.0), 0, high - height);
            int[] large = picture.paint(wide, high);
            int[] out = new int[width * height];
            for (int row = 0; row < height; row++) {
                System.arraycopy(large, (top + row) * wide + left, out, row * width, width);
            }
            return out;
        }
    }

    /** An item on the mannequin, moved closer until it fills the picture. */
    static int[] worn(Visuals item, Shot shot, int width, int height) {
        Wardrobe wardrobe = wardrobe();
        Painter picture = (w, h) -> wardrobe.picture(item, shot, w, h);
        Painter bare = (w, h) -> wardrobe.picture(new Visuals(), shot, w, h);
        Crop crop = Crop.around(bare, List.of(picture));
        int[] out = crop.paint(picture, width, height);
        int[] nothing = crop.paint(bare, width, height);
        // The mannequin melts away towards the edges instead of being cut off. Companions float where there is none.
        for (int i = 0; i < out.length; i++) {
            if (nothing[i] >>> 24 != 0 && !differs(out[i], nothing[i])) {
                double x = (i % width + 0.5) / width;
                double y = (i / width + 0.5) / height;
                double edge = Math.clamp(Math.min(Math.min(x, 1 - x), Math.min(y, 1 - y)) / 0.26, 0, 1);
                out[i] = item.companion == Visuals.Companion.NONE ? Colors.fade(out[i], edge * edge * (3 - 2 * edge)) : 0;
            }
        }
        return out;
    }

    /**
     * An effect some seconds after it began, also moved closer. All pictures of one effect are cropped in the same way, or
     * it would jump around.
     */
    static int[] effect(Object what, double length, double seconds, int color, int width, int height) {
        Wardrobe wardrobe = wardrobe();
        Crop crop = CROPS.computeIfAbsent(what, e -> {
            List<Painter> moments = new ArrayList<>();
            for (double share : new double[] {0.15, 0.36, 0.6}) {
                moments.add((w, h) -> wardrobe.effect(e, share * length, color, w, h));
            }
            // Long after its end only the ground is left.
            return Crop.around((w, h) -> wardrobe.effect(e, length + 60, color, w, h), moments);
        });
        int[] out = crop.paint((w, h) -> wardrobe.effect(what, seconds, color, w, h), width, height);
        if (what == HitEffect.INK) {
            // Black drops need something pale behind them.
            for (int i = 0; i < out.length; i++) {
                double far = Math.hypot((i % width + 0.5) / width - 0.5, (i / width + 0.5) / height - 0.5) / 0.5;
                out[i] = over(Colors.fade(0xFFB9AEDB, 0.55 * Math.max(0, 1 - far * far)), out[i]);
            }
        }
        return out;
    }

    private static boolean differs(int a, int b) {
        int most = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            most = Math.max(most, Math.abs((a >>> shift & 255) - (b >>> shift & 255)));
        }
        return most > 40;
    }

    /** A landscape that mirrors itself in a polished floor and melts away into whatever is behind it. */
    static int[] stage(Look look, boolean clouds, int width, int height) {
        int horizon = (int) Math.round(height * (1 - FLOOR));
        int[] land = Backdrop.paint(look, width, horizon);
        if (clouds && look == SkyPreset.VANILLA.look) {
            clouds(land, width, horizon);
        }
        int[] out = new int[width * height];
        for (int y = 0; y < height; y++) {
            double depth = (y - horizon + 0.5) / (height - horizon);
            for (int x = 0; x < width; x++) {
                int color;
                if (y < horizon) {
                    color = Colors.fade(land[y * width + x], 0.8 - 0.25 * Math.pow(1 - (double) y / horizon, 2));
                } else {
                    color = mirrored(land, width, horizon, x, y - horizon, depth);
                }
                double edge = Math.min(x + 0.5, width - x - 0.5) / width;
                double t = Math.clamp((edge - 0.07) / 0.28, 0, 1);
                out[y * width + x] = Colors.fade(color, t * t * (3 - 2 * t));
            }
        }
        return out;
    }

    /** Two blocky clouds, because the plain blue sky would be empty behind the player. */
    private static void clouds(int[] land, int width, int height) {
        cloud(land, width, (int) (width * 0.25), (int) (height * 0.32), height / 46.0);
        cloud(land, width, (int) (width * 0.67), (int) (height * 0.48), height / 66.0);
    }

    private static void cloud(int[] land, int width, int left, int top, double cell) {
        int wide = (int) (CLOUD[0].length() * cell);
        int high = (int) (CLOUD.length * cell);
        for (int i = 0; i < wide * high; i++) {
            int row = (int) (i / wide / cell);
            int column = (int) (i % wide / cell);
            if (left + i % wide < width && CLOUD[row].charAt(column) == '#') {
                int at = (top + i / wide) * width + left + i % wide;
                double shade = row / (double) CLOUD.length;
                land[at] = Colors.mix(land[at], Colors.mix(0xFFFFFFFF, 0xFFB9CDF2, shade), 0.72);
            }
        }
    }

    /** The reflection gets softer and darker towards the viewer. */
    private static int mirrored(int[] land, int width, int horizon, int x, int down, double depth) {
        int row = Math.max(0, horizon - 1 - (int) (down * 1.7));
        int reach = 1 + (int) (depth * width * 0.02);
        double r = 0;
        double g = 0;
        double b = 0;
        for (int i = -3; i <= 3; i++) {
            int c = land[row * width + Math.clamp(x + i * reach, 0, width - 1)];
            r += c >> 16 & 255;
            g += c >> 8 & 255;
            b += c & 255;
        }
        int soft = 0xFF000000 | (int) (r / 7) << 16 | (int) (g / 7) << 8 | (int) (b / 7);
        double line = 0.12 * Math.exp(-down / (horizon * 0.012));
        return Colors.fade(Colors.mix(soft, Colors.WHITE, line), 0.5 - 0.42 * Math.pow(depth, 0.7));
    }

    /** One layer of the podium. Glass brings its own dark colours, light is white and gets tinted when it is drawn. */
    static int[] podium(Layer layer, int width, int height) {
        int[] out = new int[width * height];
        double pixel = SIDE * 2 / width;
        IntStream.range(0, height).parallel().forEach(row -> {
            double y = (row + 0.5) * pixel - ABOVE;
            for (int column = 0; column < width; column++) {
                double x = (column + 0.5) * pixel - SIDE;
                out[row * width + column] = switch (layer) {
                    case GLASS -> glass(x, y, pixel);
                    case GLOW -> Colors.fade(Colors.WHITE, glow(x, y));
                    case TUBE -> Colors.fade(Colors.WHITE, tube(x, y, pixel));
                };
            }
        });
        return out;
    }

    private static int glass(double x, double y, double pixel) {
        double shadow = 0.8 * Math.exp(-Math.pow(Math.max(0, round(x, y - THICK * 1.7) / STEP - 0.98) / 0.12, 2));
        int color = Colors.fade(0xFF020306, shadow);
        color = drum(color, x, y - THICK, STEP, THICK * 0.7, pixel, 0xFF0B0D14);
        color = drum(color, x, y, RADIUS, THICK, pixel, 0xFF10131C);
        double r = round(x, y);
        double top = Math.clamp((RADIUS - r) / pixel + 0.5, 0, 1);
        // Fine engraved lines and a sheen from the back of the stage.
        double lines = 0.09 * Math.exp(-Math.pow((r - 0.42) / 0.008, 2)) + 0.07 * Math.exp(-Math.pow((r - 0.8) / 0.006, 2));
        double angle = Math.abs(Math.sin(Math.atan2(y / FLAT, x) * 24)) * r / 24;
        lines += r > 0.8 && r < 0.86 ? 0.2 * Math.exp(-Math.pow(angle / 0.006, 2)) : 0;
        double sheen = 0.13 * Math.exp(-Math.pow((y / FLAT + 0.75) / 0.45, 2)) + 0.05 * (1 - r);
        return Colors.mix(color, Colors.mix(0xFF141823, Colors.WHITE, sheen + lines), top);
    }

    /** The side of a round slab whose top is at y = 0, lit in vertical streaks like polished metal. */
    private static int drum(int under, double x, double y, double radius, double thick, double pixel, int base) {
        double half = radius * radius - x * x;
        if (half <= 0) {
            return under;
        }
        double rim = Math.sqrt(half) * FLAT;
        double cover = Math.clamp((rim + thick - y) / pixel + 0.5, 0, 1) * Math.clamp((y + rim) / pixel + 0.5, 0, 1);
        double turn = Math.asin(x / radius);
        double streak = 0.16 * Math.exp(-Math.pow((turn + 0.75) / 0.18, 2))
                + 0.1 * Math.exp(-Math.pow((turn - 0.95) / 0.12, 2));
        double edge = 0.22 * Math.exp(-Math.pow((y - rim) / (pixel * 1.3), 2));
        return over(under, Colors.fade(Colors.mix(base, Colors.WHITE, streak + edge), cover));
    }

    private static double glow(double x, double y) {
        double light = halo(x, y, 0.93, 0.1) + 0.6 * halo(x, y - THICK * 1.15, 1.13, 0.09) + 0.35 * halo(x, y, 0.56, 0.05);
        // The rings shine on the floor around them.
        double floor = round(x, y - THICK * 1.7) / STEP;
        light += floor > 0.9 ? 0.34 * Math.exp(-(floor - 0.9) * 5.5) : 0;
        // A curtain of light stands on the outer ring. It looks densest where one looks along it.
        if (y < 0 && Math.abs(x) < 0.93) {
            double along = 1 / Math.sqrt(1.02 - Math.pow(x / 0.93, 2));
            double front = Math.sqrt(1 - Math.pow(x / 0.93, 2)) * 0.93 * FLAT;
            // Without a wide fade its sides would be hard lines on black.
            double soft = Math.clamp((0.93 - Math.abs(x)) / 0.6, 0, 1);
            light += 0.075 * soft * soft * (3 - 2 * soft) * along * Math.exp((y - front) / 0.55) * Math.clamp((ABOVE + y) / 0.5, 0, 1);
        }
        double border = Math.min(1, Math.min(SIDE - Math.abs(x), BELOW - y) / 0.3);
        return Math.min(0.95, light) * Math.max(0, border);
    }

    private static double tube(double x, double y, double pixel) {
        double thin = Math.max(0.011, pixel * 0.6);
        return Math.min(1, line(x, y, 0.93, thin * 1.5) + 0.8 * line(x, y - THICK * 1.15, 1.13, thin)
                * (y - THICK * 1.15 > -0.02 || round(x, y) > RADIUS ? 1 : 0) + 0.45 * line(x, y, 0.56, thin * 0.7));
    }

    private static double line(double x, double y, double radius, double half) {
        double d = away(x, y, radius);
        return Math.exp(-Math.pow(d / half, 4));
    }

    private static double halo(double x, double y, double radius, double wide) {
        double d = away(x, y, radius);
        return 0.6 * Math.exp(-d / (wide * 0.35)) + 0.28 * Math.exp(-Math.pow(d / wide, 2));
    }

    /** Distance from the middle on a floor seen at an angle. */
    private static double round(double x, double y) {
        return Math.hypot(x, y / FLAT);
    }

    /** How far a point on the screen is from a circle on the floor. */
    private static double away(double x, double y, double radius) {
        double r = Math.max(1e-6, round(x, y));
        return Math.abs(r - radius) * r / Math.max(1e-6, Math.hypot(x, y / (FLAT * FLAT)));
    }

    private static int over(int under, int color) {
        double a = (color >>> 24) / 255.0;
        double b = (under >>> 24) / 255.0 * (1 - a);
        double alpha = a + b;
        if (alpha <= 0) {
            return 0;
        }
        return Colors.mix(under, color, a / alpha) & 0xFFFFFF | (int) Math.round(alpha * 255) << 24;
    }

    /** A landscape with round corners and a dark foot for its name. */
    static int[] card(Look look, int width, int height, double radius, int foot) {
        int[] out = Backdrop.paint(look, width, height);
        for (int i = 0; i < out.length; i++) {
            int x = i % width;
            int y = i / width;
            double low = Math.clamp((y - height * 0.45) / (height * 0.42), 0, 1);
            out[i] = Colors.fade(Colors.mix(out[i], foot | 0xFF000000, 0.86 * low * low * (3 - 2 * low)),
                    rounded(x + 0.5, y + 0.5, width, height, radius));
        }
        return out;
    }

    /** The back of a client look's tile: its light in the middle, melting into its dark. */
    static int[] look(Brand brand, int width, int height, double radius) {
        int[] out = new int[width * height];
        for (int i = 0; i < out.length; i++) {
            double x = i % width + 0.5;
            double y = i / width + 0.5;
            double far = Math.min(1, Math.hypot((x - width / 2.0) / width, (y - height * 0.42) / height) / 0.62);
            out[i] = Colors.fade(Colors.mix(brand.glow, brand.surface, far * far * (3 - 2 * far)),
                    rounded(x, y, width, height, radius));
        }
        return out;
    }

    /** How much of a pixel lies inside a rectangle with round corners. */
    private static double rounded(double x, double y, int width, int height, double radius) {
        double qx = Math.abs(x - width / 2.0) - width / 2.0 + radius;
        double qy = Math.abs(y - height / 2.0) - height / 2.0 + radius;
        return Math.clamp(0.5 - Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) - Math.min(Math.max(qx, qy), 0) + radius, 0, 1);
    }

    static int[] aura(Visuals.Aura aura, double seconds, int color, int width, int height) {
        Thumbnail t = new Thumbnail(width, height).view(24, PITCH, 2.6, 0, 0.5);
        t.solid(new int[] {0xFF4B4957}, 1, MenuArt::body);
        Brush[] out = new Brush[1];
        t.glow(atlas(), Atlas.SIZE, b -> out[0] = upright(b, 24, PITCH));
        Motes.aura(aura, (long) (seconds * 1000), 0, 0, 0, color, out[0].moved(0, -1.5, 0));
        return t.pixels();
    }

    static int[] air(Visuals.Ambience air, double seconds, int color, int width, int height) {
        Thumbnail t = new Thumbnail(width, height).view(0, 0, 2, 0, 0);
        Brush[] out = new Brush[1];
        t.glow(atlas(), Atlas.SIZE, b -> out[0] = upright(b, 0, 0));
        // The specks are far apart, so several parts of the air are laid over each other.
        for (int i = 0; i < 12; i++) {
            Motes.ambience(air, (long) (seconds * 1000), 0, i * 1.9, -6, color, out[0].moved(0, 0, -5));
        }
        return t.pixels();
    }

    /** Someone running to the right leaves this behind. */
    static int[] trail(Visuals.Trail trail, double seconds, int color, int width, int height) {
        Visuals v = new Visuals();
        v.trail = trail;
        v.effectColor = color;
        WorldEffects effects = new WorldEffects();
        for (int i = 0; i <= 22; i++) {
            long at = (long) (seconds * 1000) + i * 50L;
            effects.tick(v, runX(at), runY(at), 0, false, 0, at);
        }
        long now = (long) (seconds * 1000) + 22 * 50L;
        Thumbnail t = new Thumbnail(width, height).view(14, 16, 2.7, -0.15, -0.72);
        Brush none = new Brush((x, y, z, u, w, argb) -> {
        });
        double x = runX(now) - 1.05;
        t.solid(atlas(), Atlas.SIZE, b -> effects.draw(v, now, true, x, 0, 0, new double[3], upright(b, 14, 16), none));
        t.glow(atlas(), Atlas.SIZE, b -> effects.draw(v, now, true, x, 0, 0, new double[3], none, upright(b, 14, 16)));
        return t.pixels();
    }

    static double runX(long millis) {
        return millis / 1000.0 * 2.3;
    }

    static double runY(long millis) {
        return 0.12 * Math.abs(Math.sin(millis / 1000.0 * 5));
    }

    /** The game's y points up, a picture's y points down. */
    static Brush upright(Brush b, double yaw, double pitch) {
        Brush turned = new Brush((x, y, z, u, v, argb) -> b.point(AS_IS, x, -y, z, u, v, argb));
        return turned.facing((float) (180 - yaw), (float) -pitch);
    }

    private static void body(Brush brush) {
        for (double[] p : BODY) {
            for (int side = 0; side < 6; side++) {
                for (int corner = 0; corner < 4; corner++) {
                    int a = corner == 1 || corner == 2 ? 3 : 0;
                    int b = corner >= 2 ? 3 : 0;
                    int c = side % 2 * 3;
                    double x = p[side < 2 ? c : a];
                    double y = p[1 + (side < 2 ? a : side < 4 ? c : b)];
                    double z = p[2 + (side < 4 ? b : c)];
                    brush.point(AS_IS, x, y, z, 0.5, 0.5, Colors.WHITE);
                }
            }
        }
    }
}
