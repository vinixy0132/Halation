package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.fabric.MenuFeatures.Group;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Slides in from the right and leaves the rest of the world as it is, so every change can be seen at once. */
final class MenuDrawer extends MenuRows {
    private static final int HEAD = 24;
    private static final int GAP = 5;
    private static final int EDGE = 8;
    /** Stay open while the menu is closed. */
    private static final Set<String> OPEN = new HashSet<>(Set.of("World"));

    private final Scroll scroll = new Scroll();
    private boolean leaving;

    private int width() {
        return Math.clamp(wide * 3 / 10, 168, 200);
    }

    @Override
    int most() {
        return Math.clamp(high / 2, 100, 230);
    }

    @Override
    boolean unfolded(Group g) {
        return OPEN.contains(g.name());
    }

    @Override
    void searched() {
        scroll.top();
    }

    @Override
    void reveal(String group, String feature) {
        super.reveal(group, feature);
        OPEN.clear();
        OPEN.add(group);
    }

    @Override
    void draw() {
        double in = leaving ? glide("in", 0, 1.1) : smooth(opened);
        if (leaving && in < 0.02) {
            onClose();
            return;
        }
        set("in", in);
        int w = width();
        int x = wide - (int) Math.round(w * in);
        int behind = solid();
        // A shadow that lets the edge stand out in front of a bright sky.
        canvas.fade(x - 14, 0, 14, high, 0, Colors.fade(theme.ground(), 0.45 * in));
        cover(x, 0, w, high);
        canvas.fill(x, 0, w, high, Colors.fade(behind, 0.985));
        canvas.fill(x - 1, 0, 1, high, Colors.fade(theme.accent(), 0.8));
        logo(x + EDGE, 8);
        place("close", x + w - 22, 8, 16, 16, () -> leaving = true);
        canvas.icon(MenuIcon.CLOSE, x + w - 18, 12, 8, Colors.mix(theme.muted(), theme.text(), hover("close")));
        field(x + EDGE, 34, w - EDGE * 2, "Search", Colors.mix(behind, theme.accent(), 0.16));
        int top = 62;
        int wideBox = w - EDGE * 2;
        int full = 4;
        List<Group> groups = features.groups.stream().filter(g -> search.isBlank() || !matching(g).isEmpty()).toList();
        for (Group g : groups) {
            full += HEAD + open(g, wideBox) + GAP;
        }
        begin(scroll, x, top, w, high - top, full);
        int y = top + 1 - (int) Math.round(scroll.at);
        for (Group g : groups) {
            int open = open(g, wideBox);
            box(g, x + EDGE, y, wideBox, open, behind);
            bring(scroll, g, top, high - top);
            y += HEAD + open + GAP;
        }
        end(scroll, x, top, w, high - top, full, behind);
        if (groups.isEmpty()) {
            nothing(x, top, w, 40);
        }
        double figure = figure();
        if (figure > 0.02) {
            int fw = tall() ? Math.min(140, (wide - w) / 2) : Math.min(200, wide - w - 24);
            int fh = tall() ? Math.min(200, high * 3 / 5) : fw * 5 / 8;
            figure(x - fw - 10, high - (int) Math.round((fh + 10) * figure), fw, fh);
        }
    }

    private int open(Group g, int width) {
        double open = glide(List.of(g.name(), "group"), OPEN.contains(g.name()) || !search.isBlank() ? 1 : 0, 0.9);
        return open == 0 ? 0 : (int) Math.round(open * (height(g, width - 2) + 4));
    }

    private void box(Group g, int x, int y, int width, int open, int behind) {
        double over = hover(g.name());
        double lit = glide(List.of(g.name(), "group"), OPEN.contains(g.name()) || !search.isBlank() ? 1 : 0, 0.9);
        int back = Colors.mix(behind, theme.accent(), 0.11 + 0.05 * over);
        canvas.panel(x - 1, y - 1, width + 2, HEAD + open + 2, 8,
                Colors.mix(Colors.fade(theme.accent(), 0.22 + 0.2 * over), theme.accent(), lit));
        canvas.panel(x, y, width, HEAD + open, 7, back);
        place(g.name(), x, y, width, HEAD, () -> {
            // While searching everything is open, so nobody would see what the click did.
            if (search.isBlank() && !OPEN.remove(g.name())) {
                OPEN.add(g.name());
            }
        });
        canvas.icon(g.icon(), x + 8, y + 7, 10, Colors.mix(theme.muted(), theme.accent(), lit));
        canvas.line(g.name(), x + 24, y, HEAD, width - 46, theme.text(), true);
        arrow(x + width - 18, y + 8, 8, lit, Colors.mix(theme.muted(), theme.text(), Math.max(over, lit)));
        if (open > 3) {
            clip(x, y + HEAD, width, open - 3);
            rows(g, x + 1, y + HEAD, width - 2, back);
            unclip();
        }
    }

    @Override
    boolean back() {
        if (leaving) {
            return false;
        }
        leaving = true;
        return true;
    }

    @Override
    void outside() {
        leaving = true;
    }
}
