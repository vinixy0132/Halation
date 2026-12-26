package com.vinixy.vista.core;

/** A picture of the player's own, cut to the shape of a cape. A moving one has several frames. */
public final class CapePicture {
    private static final int W = Posters.W;
    private static final int H = Posters.H;
    /** Reading more points than this for one pixel no longer makes a difference. */
    private static final int MOST_POINTS = 7;

    /** A picture as it was read. delays are milliseconds for each frame. */
    public record Source(String name, int width, int height, int[][] frames, int[] delays) {
        /** Whether it is a cape as skins use them, where only a small part is the outside of the cape. */
        boolean layout() {
            return width == height * 2 && width % 64 == 0;
        }

        /** Its size when no side may be longer than this. */
        public static int[] within(int width, int height, int side) {
            double by = Math.min(1, (double) side / Math.max(width, height));
            return new int[] {Math.max(1, (int) (width * by)), Math.max(1, (int) (height * by))};
        }

        /** The same picture no larger than this. */
        public Source within(int side) {
            int[] size = within(width, height, side);
            if (size[0] == width && size[1] == height) {
                return this;
            }
            int[][] all = new int[frames.length][];
            for (int i = 0; i < all.length; i++) {
                all[i] = smaller(frames[i], size[0], size[1]);
            }
            return new Source(name, size[0], size[1], all, delays);
        }

        private int[] smaller(int[] from, int w, int h) {
            int[] out = new int[w * h];
            for (int y = 0; y < h; y++) {
                int top = (int) ((long) y * height / h);
                int bottom = Math.max(top + 1, (int) ((long) (y + 1) * height / h));
                for (int x = 0; x < w; x++) {
                    int left = (int) ((long) x * width / w);
                    int right = Math.max(left + 1, (int) ((long) (x + 1) * width / w));
                    out[y * w + x] = average(from, left, top, right, bottom);
                }
            }
            return out;
        }

        /** Colours count as much as they are solid, or the invisible ones would leave a dark rim. */
        private int average(int[] from, int left, int top, int right, int bottom) {
            long a = 0;
            long r = 0;
            long g = 0;
            long b = 0;
            for (int y = top; y < bottom; y++) {
                for (int x = left; x < right; x++) {
                    int c = from[y * width + x];
                    int solid = c >>> 24;
                    a += solid;
                    r += (c >> 16 & 255) * solid;
                    g += (c >> 8 & 255) * solid;
                    b += (c & 255) * solid;
                }
            }
            int count = (right - left) * (bottom - top);
            return a == 0 ? 0 : (int) (a / count) << 24 | (int) (r / a) << 16 | (int) (g / a) << 8 | (int) (b / a);
        }
    }

    final int[][] frames;
    private final int[] delays;
    private final int length;

    /** whole shows all of the picture, otherwise it fills the cape. x and y from -1 to 1 move what is seen. */
    public CapePicture(Source from, boolean whole, double zoom, double x, double y) {
        delays = from.delays;
        int all = 0;
        for (int d : delays) {
            all += Math.max(20, d);
        }
        length = Math.max(1, all);
        double left = 0;
        double top = 0;
        double wide = from.width;
        double high = from.height;
        boolean fits = whole;
        if (from.layout()) {
            double unit = from.width / 64.0;
            left = unit;
            top = unit;
            wide = 10 * unit;
            high = 16 * unit;
            fits = false;
        }
        double across = wide / W;
        double down = high / H;
        double step = (fits ? Math.max(across, down) : Math.min(across, down)) / Math.max(1, zoom);
        double startX = left + (wide - W * step) / 2 * (1 + x);
        double startY = top + (high - H * step) / 2 * (1 + y);
        frames = new int[from.frames.length][];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = cut(from, from.frames[i], startX, startY, step, new double[] {left, top, left + wide, top + high});
        }
    }

    private static int[] cut(Source from, int[] pixels, double startX, double startY, double step, double[] box) {
        int back = edge(from, pixels, box);
        int points = Math.clamp((int) Math.ceil(step * 1.5), 1, MOST_POINTS);
        int[] out = new int[W * H];
        for (int i = 0; i < out.length; i++) {
            double r = 0;
            double g = 0;
            double b = 0;
            for (int p = 0; p < points * points; p++) {
                double sx = startX + (i % W + (p % points + 0.5) / points) * step;
                double sy = startY + (i / W + (p / points + 0.5) / points) * step;
                int c = back;
                if (sx >= box[0] && sy >= box[1] && sx < box[2] && sy < box[3]) {
                    c = Colors.mix(back, 0xFF000000 | pixels[(int) sy * from.width + (int) sx],
                            (pixels[(int) sy * from.width + (int) sx] >>> 24) / 255.0);
                }
                r += c >> 16 & 255;
                g += c >> 8 & 255;
                b += c & 255;
            }
            double all = points * points;
            out[i] = 0xFF000000 | (int) (r / all + 0.5) << 16 | (int) (g / all + 0.5) << 8 | (int) (b / all + 0.5);
        }
        return out;
    }

    /** The colour around the picture: what its rim has on average, a little darker. */
    private static int edge(Source from, int[] pixels, double[] box) {
        double r = 0;
        double g = 0;
        double b = 0;
        double all = 0;
        int steps = 64;
        for (int i = 0; i < steps * 4; i++) {
            double along = (i % steps + 0.5) / steps;
            double sx = i / steps < 2 ? along : i / steps == 2 ? 0 : 1;
            double sy = i / steps >= 2 ? along : i / steps;
            int px = Math.clamp((int) (box[0] + sx * (box[2] - box[0])), (int) box[0], (int) box[2] - 1);
            int py = Math.clamp((int) (box[1] + sy * (box[3] - box[1])), (int) box[1], (int) box[3] - 1);
            int c = pixels[py * from.width + px];
            double solid = (c >>> 24) / 255.0;
            r += (c >> 16 & 255) * solid;
            g += (c >> 8 & 255) * solid;
            b += (c & 255) * solid;
            all += solid;
        }
        if (all < 1) {
            return 0xFF17141F;
        }
        return Colors.mix(0xFF000000 | (int) (r / all) << 16 | (int) (g / all) << 8 | (int) (b / all), 0xFF000000, 0.2);
    }

    boolean moves() {
        return frames.length > 1;
    }

    /** Which frame is on after this many seconds. */
    int frame(double seconds) {
        long at = (long) (seconds * 1000) % length;
        for (int i = 0; i < frames.length; i++) {
            at -= Math.max(20, delays[i]);
            if (at < 0) {
                return i;
            }
        }
        return frames.length - 1;
    }
}
