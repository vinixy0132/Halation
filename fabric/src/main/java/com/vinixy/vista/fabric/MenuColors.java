package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.Colors;

/** The colours of the chosen client look. They flow over when another look is chosen. */
final class MenuColors {
    boolean white;
    private static final double SECONDS = 0.3;

    private Brand brand;
    private int[] from;
    private final int[] now;
    private double done = 1;

    MenuColors(Brand brand) {
        this.brand = brand;
        from = of(brand);
        now = of(brand);
    }

    private static int[] of(Brand b) {
        return new int[] {b.accent, b.second, b.text, b.surface, b.glow, b.ground};
    }

    /** Has to be called once per frame. */
    void follow(Brand wanted, double seconds) {
        if (wanted != brand) {
            brand = wanted;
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

    /** From 0 to 1 while the colours flow over. */
    double done() {
        return done;
    }

    int accent() {
        return now[0];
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
