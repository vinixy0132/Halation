package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.MenuColor;

/** The colours of the chosen client look. They flow over when another look is chosen. */
final class MenuColors {
    boolean white;
    private static final double SECONDS = 0.3;

    private Brand brand;
    /** Black instead of the colours of the look, so that only the accent has any. */
    private boolean black = black();
    private int[] from;
    private final int[] now;
    private double done = 1;

    MenuColors(Brand brand) {
        this.brand = brand;
        from = of(brand);
        now = of(brand);
    }

    private static boolean black() {
        return VistaClient.settings().menuColor == MenuColor.BLACK;
    }

    private int[] of(Brand b) {
        if (black) {
            return new int[] {b.accent, b.second, 0xFFF4F3F7, 0xFF0E0E10, 0xFF242428, 0xFF050506};
        }
        return new int[] {b.accent, b.second, b.text, b.surface, b.glow, b.ground};
    }

    /** Has to be called once per frame. */
    void follow(Brand wanted, double seconds) {
        if (wanted != brand || black != black()) {
            brand = wanted;
            black = black();
            from = now.clone();
            done = 0;
        }
        done = Math.min(1, done + seconds / SECONDS);
        double t = done * done * (3 - 2 * done);
        int[] to = of(brand);
        for (int i = 0; i < now.length; i++) {
            now[i] = Colors.mix(from[i], to[i], t);
        }
    }

    boolean isBlack() {
        return black;
    }

    /** From 0 to 1 while the colours flow over. */
    double done() {
        return done;
    }

    int accent() {
        return now[0];
    }

    /** What lifts cards off the surface: a little of the accent, or grey where all is black. */
    int tint() {
        return black ? 0xFF8C8C92 : now[0];
    }

    /** A second highlight next to the accent. */
    int second() {
        return now[1];
    }

    int text() {
        return now[2];
    }

    /** For labels that should step back behind their values. */
    int muted() {
        return Colors.fade(now[2], 0.62);
    }

    int surface() {
        return now[3];
    }

    /** The light behind everything, and the dark it fades into. */
    int glow() {
        return now[4];
    }

    int ground() {
        return now[5];
    }

    /** For headlines on large areas of the accent: white, unless the accent is too bright for that. */
    int title() {
        int c = now[0];
        double light = (0.2126 * (c >> 16 & 255) + 0.7152 * (c >> 8 & 255) + 0.0722 * (c & 255)) / 255;
        return light < 0.56 ? Colors.WHITE : ink();
    }

    /** The knob of a switch that is on. The menus over the world have white ones wherever those can be seen. */
    int knob() {
        return white ? title() : ink();
    }

    /** For writing on top of the accent. */
    int ink() {
        return Colors.mix(now[3], 0xFF000000, 0.35);
    }
}
