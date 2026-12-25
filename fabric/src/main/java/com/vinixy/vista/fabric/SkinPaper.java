package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import java.util.Arrays;

/**
 * Redraws the game's container pictures in the theme. It works from the picture itself: panels, slots and lists are
 * found by the bevels the game draws around them, so any container in the usual style works, also those of mods.
 */
final class SkinPaper {
    private static final int PANEL = 0xC6;
    private static final int HOLLOW = 0x8B;
    private static final int SHADOW = 0x37;

    private SkinPaper() {
    }

    /** ARGB pixels, row by row. */
    record Picture(int width, int height, int[] pixels) {
        int at(int x, int y) {
            return x < 0 || y < 0 || x >= width || y >= height ? 0 : pixels[y * width + x];
        }

        /** The brightness of a grey pixel, or -1 for one with a colour or a see-through one. */
        int gray(int x, int y) {
            int argb = at(x, y);
            return argb >>> 24 < 255 || !neutral(argb) ? -1 : argb & 255;
        }
    }

    static int[] paint(Picture from, SkinColors colors, int scale) {
        SkinInk ink = new SkinInk(from.width, from.height, scale);
        boolean[] done = new boolean[from.width * from.height];
        for (int y = 0; y < from.height; y++) {
            for (int x = 0; x < from.width; x++) {
                if (!done[y * from.width + x] && from.at(x, y) >>> 24 == 255) {
                    panel(from, ink, colors, done, x, y);
                }
            }
        }
        return ink.pixels;
    }

    /** Finds everything connected to a pixel and draws it as one rounded panel with its contents. */
    private static void panel(Picture from, SkinInk ink, SkinColors colors, boolean[] done, int startX, int startY) {
        int w = from.width;
        boolean[] mine = new boolean[done.length];
        int[] queue = new int[done.length];
        int tail = 0;
        int x0 = startX;
        int x1 = startX;
        int y0 = startY;
        int y1 = startY;
        queue[tail++] = startY * w + startX;
        done[startY * w + startX] = true;
        for (int head = 0; head < tail; head++) {
            int at = queue[head];
            int x = at % w;
            int y = at / w;
            mine[at] = true;
            x0 = Math.min(x0, x);
            x1 = Math.max(x1, x);
            y0 = Math.min(y0, y);
            y1 = Math.max(y1, y);
            for (int side = 0; side < 4; side++) {
                int nx = x + (side == 0 ? 1 : side == 1 ? -1 : 0);
                int ny = y + (side == 2 ? 1 : side == 3 ? -1 : 0);
                if (from.at(nx, ny) >>> 24 == 255 && !done[ny * w + nx]) {
                    done[ny * w + nx] = true;
                    queue[tail++] = ny * w + nx;
                }
            }
        }
        int width = x1 - x0 + 1;
        int height = y1 - y0 + 1;
        boolean framed = width > 60 && height > 20;
        ink.area(0, 0, w, from.height, 0);
        if (framed) {
            ink.box(x0, y0, width, height, 6, colors.surface());
            ink.ring(x0, y0, width, height, 6, 1, colors.edge(), colors.edge());
            punch(from, ink, x0, y0, x1, y1);
        }
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                int at = y * w + x;
                if (!mine[at]) {
                    continue;
                }
                int inside = Math.min(Math.min(x - x0, x1 - x), Math.min(y - y0, y1 - y));
                if (framed && inside < 4 && from.gray(x, y) >= 0) {
                    continue;
                }
                int[] well = well(from, x, y);
                int[] flat = well == null ? flat(from, x, y) : null;
                if (well != null) {
                    hollow(from, ink, colors, x, y, well[0], well[1]);
                    forget(mine, at, w, well[0], well[1]);
                } else if (flat != null) {
                    // Its edge has another shape than usual and was already painted.
                    ink.box(x - 1, y - 1, flat[0] + 2, flat[1] + 2, 0, colors.surface());
                    slot(ink, colors, x - 1, y - 1, flat[0] + 2, flat[1] + 2);
                    forget(mine, at - 1, w, flat[0] + 2, flat[1] + 1);
                } else {
                    mark(from, ink, colors, x, y);
                }
            }
        }
    }

    private static void forget(boolean[] mine, int at, int row, int width, int height) {
        for (int y = 0; y < height; y++) {
            Arrays.fill(mine, at + y * row, at + y * row + width, false);
        }
    }

    /** Leaves windows in a panel, such as the one advancements are seen through, as they are in the picture. */
    private static void punch(Picture from, SkinInk ink, int x0, int y0, int x1, int y1) {
        int s = ink.scale;
        for (int y = y0 + 4; y <= y1 - 4; y++) {
            for (int x = x0 + 4; x <= x1 - 4; x++) {
                int argb = from.at(x, y);
                for (int i = 0; argb >>> 24 < 255 && i < s * s; i++) {
                    ink.pixels[(y * s + i / s) * ink.width + x * s + i % s] = argb;
                }
            }
        }
    }

    /** The size of the hollow whose top left corner is here, or null. A hollow has a dark edge and a light one. */
    private static int[] well(Picture from, int x, int y) {
        if (from.gray(x, y) != SHADOW || from.gray(x + 1, y + 1) == PANEL) {
            return null;
        }
        int right = x;
        while (from.gray(right + 1, y) == SHADOW) {
            right++;
        }
        int bottom = y;
        while (from.gray(x, bottom + 1) == SHADOW) {
            bottom++;
        }
        int width = right - x + 2;
        int height = bottom - y + 2;
        if (width < 10 || height < 10) {
            return null;
        }
        // Pipes and dividing lines may cross the light edge.
        int lit = 0;
        for (int i = 1; i < width; i++) {
            lit += lit(from, x + i, y + height - 1) ? 1 : 0;
        }
        for (int i = 1; i < height; i++) {
            lit += lit(from, x + width - 1, y + i) ? 1 : 0;
        }
        if (lit < (width + height) * 0.6) {
            return null;
        }
        return new int[] {width, height};
    }

    /** The size of an even field in the colour of slots that starts here, or null if it is too small to be a slot. */
    private static int[] flat(Picture from, int x, int y) {
        int width = 0;
        while (from.gray(x + width, y) == HOLLOW) {
            width++;
        }
        int height = 0;
        while (from.gray(x, y + height) == HOLLOW) {
            height++;
        }
        if (width < 10 || height < 9) {
            return null;
        }
        for (int i = 0; i < width * height; i++) {
            if (from.gray(x + i % width, y + i / width) != HOLLOW) {
                return null;
            }
        }
        return new int[] {width, height};
    }

    private static boolean lit(Picture from, int x, int y) {
        return from.gray(x, y) == 255 || wood(from.at(x, y));
    }

    /** The brown the game uses for the ground of lists of patterns, recipes and spells. */
    private static boolean wood(int argb) {
        int red = argb >> 16 & 255;
        int spread = red - (argb & 255);
        return red > (argb >> 8 & 255) && spread * 100 > red * 25 && spread * 100 < red * 32;
    }

    private static void hollow(Picture from, SkinInk ink, SkinColors colors, int x, int y, int width, int height) {
        slot(ink, colors, x, y, width, height);
        int ground = from.at(x + 1, y + 1);
        for (int j = 1; j < height - 1; j++) {
            for (int i = 1; i < width - 1; i++) {
                int argb = from.at(x + i, y + j);
                if (argb == ground) {
                    continue;
                }
                int gray = from.gray(x + i, y + j);
                ink.dot(x + i, y + j, gray == SHADOW ? colors.sink(0.62) : gray == 0 ? colors.sink(0.6)
                        : gray >= 0 ? colors.raise(gray / 255.0 * 0.4) : dark(argb) ? colors.raise(0.08) : argb);
            }
        }
    }

    /** A place for an item, or any other sunken field. */
    static void slot(SkinInk ink, SkinColors colors, double x, double y, double width, double height) {
        double r = Math.min(4, Math.min(width, height) / 5);
        ink.box(x + 0.5, y + 0.5, width - 1, height - 1, r, colors.sink(0.5), colors.sink(0.34));
        ink.ring(x + 0.5, y + 0.5, width - 1, height - 1, r, 1, colors.sink(0.66), colors.raise(0.16));
    }

    private static boolean dark(int argb) {
        return Math.max(argb >> 16 & 255, Math.max(argb >> 8 & 255, argb & 255)) < 0x70;
    }

    /** Things printed on the panel: arrows, lines, tools. */
    private static void mark(Picture from, SkinInk ink, SkinColors colors, int x, int y) {
        int gray = from.gray(x, y);
        int argb = from.at(x, y);
        // Pure red is the game's marker for a place that something else always covers.
        // The same goes for brown areas with their edges.
        boolean covered = argb == 0xFFFF0000 || wood(argb) || gray == 255 && (wood(from.at(x - 1, y))
                || wood(from.at(x, y - 1)) || wood(from.at(x - 1, y - 1)));
        if (gray != PANEL && !covered) {
            ink.dot(x, y, gray < 0 ? argb : onPanel(gray, colors));
        }
    }

    private static int onPanel(int gray, SkinColors colors) {
        if (gray <= SHADOW + 8) {
            return colors.sink(0.45);
        }
        if (Math.abs(gray - HOLLOW) < 12) {
            return colors.sign();
        }
        return gray > PANEL ? colors.raise(0.2 + (gray - PANEL) / 57.0 * 0.1) : Colors.mix(colors.surface(),
                colors.raise(0.2), Math.abs(PANEL - gray) / (double) PANEL);
    }

    /** What the greys of a small picture mean. */
    enum Kind { PANEL, SIGN, FRAME, GHOST }

    /** Recolours a small picture pixel by pixel. */
    static void tint(Picture from, SkinInk ink, SkinColors colors, Kind kind) {
        for (int y = 0; y < from.height; y++) {
            for (int x = 0; x < from.width; x++) {
                int argb = from.at(x, y);
                if (argb >>> 24 != 0) {
                    ink.dot(x, y, argb & 0xFF000000 | tint(argb, colors, kind) & 0xFFFFFF);
                }
            }
        }
    }

    private static int tint(int argb, SkinColors c, Kind kind) {
        int red = argb >> 16 & 255;
        int green = argb >> 8 & 255;
        int blue = argb & 255;
        double light = (red * 0.3 + green * 0.59 + blue * 0.11) / 255;
        if (!neutral(argb)) {
            if (blue >= green - 4 && green >= red - 24 && blue - red > 10 && kind != Kind.PANEL) {
                // The game marks what the mouse is over in a pale blue.
                return light > 0.9 ? Colors.WHITE : light < 0.2 ? c.sink(0.6) : Colors.mix(c.sink(0.2), c.accent(),
                        light * 1.6);
            }
            if (kind == Kind.FRAME && red > green && green > blue) {
                return Colors.mix(c.sink(0.5), Colors.mix(c.accent(), Colors.WHITE, Math.max(0, light - 0.55)), light * 1.8);
            }
            return argb;
        }
        return switch (kind) {
            case GHOST -> c.raise(0.34);
            case SIGN -> light < 0.1 ? c.sink(0.65) : Colors.mix(c.raise(0.06), c.text(), light * light);
            case FRAME -> light < 0.1 ? c.sink(0.65) : c.raise(0.05 + light * light * 0.3);
            case PANEL -> light > 0.85 ? Colors.mix(c.accent(), Colors.WHITE, 0.15)
                    : Math.abs(light - PANEL / 255.0) < 0.05 ? c.surface()
                    : Math.abs(light - 0x68 / 255.0) < 0.02 ? Colors.mix(c.accent(), c.surface(), 0.45)
                    : onPanel(red, c);
        };
    }

    private static boolean neutral(int argb) {
        int red = argb >> 16 & 255;
        int green = argb >> 8 & 255;
        int blue = argb & 255;
        return Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue)) < 13;
    }
}
