package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.fabric.MenuFeatures.Feature;
import com.vinixy.vista.fabric.MenuFeatures.Group;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Menus with a row for each feature that folds open to show its settings. */
abstract class MenuRows extends MenuBase {
    static final int ROW = 20;
    /** Stay as they are while the menu is closed. */
    private static final Set<String> OPEN = new HashSet<>();
    /** The feature the figure is for. By its name, because every menu makes its own features. */
    private static String shown;

    final MenuFeatures features = new MenuFeatures();
    private final Map<String, Scroll> scrolls = new HashMap<>();
    /** What the figure shows, also while it slides away. */
    private Feature figure;
    private double draggedAt;
    /** What was opened last, until all of it is in view, and where it is. */
    private String fresh;
    private int freshTop;
    private int freshBottom;

    private static String key(Group g, Feature f) {
        return g.name() + "/" + f.name();
    }

    /** How high the settings of a feature may get before they scroll. */
    abstract int most();

    /** Whether the rows of a group can be seen. */
    abstract boolean unfolded(Group g);

    List<Feature> matching(Group g) {
        return g.features().stream().filter(this::matches).toList();
    }

    int height(Group g, int width) {
        int all = 0;
        for (Feature f : matching(g)) {
            all += ROW + body(g, f, width);
        }
        return all;
    }

    private int body(Group g, Feature f, int width) {
        String key = key(g, f);
        double open = glide(List.of(key, "open"), OPEN.contains(key) ? 1 : 0, 0.9);
        return open == 0 ? 0 : (int) Math.round(open * Math.min(height(f.settings(), width) + 4, most()));
    }

    void rows(Group g, int x, int y, int width, int behind) {
        int at = y;
        boolean first = true;
        for (Feature f : matching(g)) {
            if (!first) {
                canvas.fill(x + 6, at, width - 12, 1, 0x10FFFFFF);
            }
            first = false;
            int body = body(g, f, width);
            row(g, f, x, at, width, body);
            if (body > 0) {
                String key = key(g, f);
                if (key.equals(fresh)) {
                    freshTop = at;
                    freshBottom = at + ROW + Math.min(height(f.settings(), width) + 4, most()) + 4;
                }
                canvas.fill(x, at + ROW, width, body, 0x33000000);
                settings(scrolls.computeIfAbsent(key, k -> new Scroll()), f.settings(), x, at + ROW + 1, width, body - 2, behind);
            }
            at += ROW + body;
        }
    }

    /** Scrolls so that what was opened last can be seen. */
    void bring(Scroll s, Group g, int y, int height) {
        if (fresh == null || freshBottom == 0 || !fresh.startsWith(g.name() + "/")) {
            return;
        }
        int down = Math.min(freshBottom - y - height, freshTop - y);
        if (down > 0) {
            s.target = s.at + down;
        }
        if (glide(List.of(fresh, "open"), 1, 0.9) == 1) {
            fresh = null;
        }
    }

    private void row(Group g, Feature f, int x, int y, int width, int body) {
        String key = key(g, f);
        place(key, x, y, width, ROW, (px, py) -> use(g, f, width), null, (px, py) -> fold(g, f, width));
        double over = hover(key);
        double lit = glide(List.of(key, "lit"), f.lit() ? 1 : 0, 1);
        canvas.fill(x, y, width, ROW, Colors.fade(theme.accent(), 0.17 * lit + 0.05 * (body > 0 ? 1 : 0)));
        canvas.fill(x, y, width, ROW, Colors.fade(Colors.WHITE, 0.07 * over));
        double strong = f.on() == null ? 1 : Math.max(lit, over);
        int name = Colors.mix(theme.muted(), theme.text(), strong);
        int right = x + width - 8;
        double open = OPEN.contains(key) ? 1 : 0;
        open = glide(List.of(key, "open"), open, 0.9);
        int quiet = Colors.mix(Colors.fade(theme.text(), 0.45), theme.text(), Math.max(over, open));
        if (f.value() != null) {
            arrow(right - 7, y + 7, 7, open, quiet);
            String value = value(f);
            int wide = canvas.textWidth(f.name(), false);
            int room = Math.max(24, right - 12 - x - 8 - wide - 6);
            double size = Math.min(1, (double) room / Math.max(1, canvas.textWidth(value, false)));
            int taken = (int) Math.min(room, Math.ceil(canvas.textWidth(value, false) * Math.max(0.8, size)));
            canvas.line(value, right - 12 - taken, y, ROW, room, Colors.mix(theme.muted(), theme.accent(), 0.6), false);
            canvas.line(f.name(), x + 8, y, ROW, right - 16 - taken - x - 8, name, false);
        } else if (f.action() != null) {
            canvas.icon(f.icon(), right - 10, y + 5, 10, quiet);
            canvas.line(f.name(), x + 8, y, ROW, width - 30, name, false);
        } else {
            toggle(key + "/switch", right - 22, y + 5, f);
            int room = width - 16 - 28;
            if (!f.settings().isEmpty()) {
                arrow(right - 34, y + 7, 7, open, quiet);
                room -= 11;
            }
            canvas.line(f.name(), x + 8, y, ROW, room, name, false);
        }
    }

    private void use(Group g, Feature f, int width) {
        if (f.action() != null) {
            f.action().run();
        } else if (f.settings().isEmpty()) {
            f.flip();
        } else {
            fold(g, f, width);
        }
    }

    private void fold(Group g, Feature f, int width) {
        String key = key(g, f);
        if (f.settings().isEmpty()) {
            return;
        }
        if (!OPEN.remove(key)) {
            OPEN.add(key);
            fresh = key;
            freshBottom = 0;
            // The world itself shows what is changed there.
            shown = g.name().equals("World") ? null : key;
            if (f.preview() != null) {
                f.preview().open(f.settings().getFirst().topic());
            }
            // Long shelves open where the chosen item is.
            Scroll s = scrolls.computeIfAbsent(key, k -> new Scroll());
            s.target = Math.max(0, f.settings().getFirst().chosenEnd(width) + 14 - most());
            s.at = s.target;
        } else if (key.equals(shown)) {
            shown = null;
        }
    }

    @Override
    void reveal(String group, String feature) {
        OPEN.clear();
        fresh = group + "/" + feature;
        freshBottom = 0;
        OPEN.add(fresh);
        shown = null;
    }

    // The player or the weapon, for what cannot be seen from one's own eyes

    /** From 0 to 1 while there is something to show. */
    double figure() {
        Feature now = null;
        for (Group g : features.groups) {
            for (Feature f : g.features()) {
                if (key(g, f).equals(shown) && (search.isBlank() ? unfolded(g) : matches(f))
                        && (f.show() != null || f.preview() instanceof MenuWeapons)) {
                    now = f;
                }
            }
        }
        if (now != null) {
            figure = now;
        }
        return glide("figure", now == null ? 0 : 1, 0.8);
    }

    /** Draws it into a small glass panel. */
    void figure(int x, int y, int width, int height) {
        if (figure == null) {
            return;
        }
        place("figure", x, y, width, height, (px, py) -> draggedAt = px, (px, py) -> {
            stage.turnBy(px - draggedAt);
            draggedAt = px;
        }, null);
        glass(x, y, width, height, 9, 0.6);
        clip(x, y, width, height);
        if (figure.show() != null) {
            canvas.glow(x + width / 2.0, y + height * 0.55, width * 0.7, height * 0.6, Colors.fade(theme.glow(), 0.8));
            stage.draw(canvas, theme, VistaClient.settings().visuals, figure.show(), x + 2, y + 6, width - 4, height - 8, seconds, 1);
        } else {
            figure.preview().draw(canvas, theme, "", seconds, x + 3, y + 3, width - 6, height - 6);
        }
        unclip();
    }

    /** Weapons need a wide picture, a figure a tall one. */
    boolean tall() {
        return figure == null || figure.show() != null;
    }
}
