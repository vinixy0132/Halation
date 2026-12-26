package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.fabric.MenuFeatures.Group;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.input.MouseButtonEvent;

/** A panel for every group. They stand in columns until they are dragged somewhere else, and fold up with a click. */
final class MenuPanels extends MenuRows {
    private static final int WIDTH = 116;
    private static final int HEAD = 20;
    private static final int GAP = 7;
    private static final int TOP = 12;
    private static final int COLUMNS = 5;

    /** x is -1 while the panel stands in its column. */
    private static final class Panel {
        final Group group;
        final Scroll scroll = new Scroll();
        double x = -1;
        double y;
        boolean folded;
        // Where it was drawn last.
        int left;
        int top;

        Panel(Group group) {
            this.group = group;
        }

        boolean free() {
            return x >= 0;
        }
    }

    private final Scroll board = new Scroll();
    private final List<Panel> panels = new ArrayList<>();
    /** The same panels, the ones touched last at the end. */
    private final List<Panel> order = new ArrayList<>();
    private Panel grabbed;
    private double grabX;
    private double grabY;
    private boolean moved;

    MenuPanels() {
        for (Group g : features.groups) {
            Panel p = new Panel(g);
            p.folded = panels.size() >= columns();
            panels.add(p);
        }
        read();
        order.addAll(panels);
    }

    private int columns() {
        return Math.clamp((wide - 14 + GAP) / (WIDTH + GAP), 2, COLUMNS);
    }

    @Override
    boolean live() {
        return false;
    }

    @Override
    int most() {
        return Math.clamp(high * 2 / 5, 90, 190);
    }

    @Override
    boolean unfolded(Group g) {
        return panels.stream().anyMatch(p -> p.group == g && !p.folded);
    }

    @Override
    void searched() {
        board.top();
        panels.forEach(p -> p.scroll.top());
    }

    /** The lowest place for a headline, so that it never ends up below the search. */
    private int lowest() {
        return high - FIELD - 4 - HEAD;
    }

    @Override
    void reveal(String group, String feature) {
        super.reveal(group, feature);
        for (Panel p : panels) {
            p.folded &= !p.group.name().equals(group);
        }
    }

    // Keeping the places

    private void read() {
        Map<String, Panel> names = new HashMap<>();
        panels.forEach(p -> names.put(p.group.name(), p));
        for (String text : VistaClient.settings().panels.split(";")) {
            String[] parts = text.split(":");
            Panel p = parts.length == 4 ? names.get(parts[0]) : null;
            try {
                if (p != null) {
                    double x = Integer.parseInt(parts[1]);
                    p.y = Integer.parseInt(parts[2]);
                    p.x = x;
                    p.folded = parts[3].equals("folded");
                }
            } catch (NumberFormatException broken) {
                // It then simply stands in its column.
                continue;
            }
        }
    }

    private void write() {
        StringBuilder all = new StringBuilder();
        for (Panel p : panels) {
            all.append(p.group.name()).append(':').append(Math.round(p.x)).append(':').append(Math.round(p.y)).append(':')
                    .append(p.folded ? "folded" : "open").append(';');
        }
        VistaClient.settings().panels = all.toString();
    }

    // Drawing

    @Override
    void draw() {
        double in = smooth(opened);
        canvas.fill(0, 0, wide, high, Colors.fade(theme.ground(), 0.5 * in));
        int columns = columns();
        int x0 = (wide - columns * WIDTH - (columns - 1) * GAP) / 2;
        int[] bottom = new int[columns];
        Arrays.fill(bottom, TOP);
        double figure = figure();
        int tall = tall() ? Math.min(170, high / 2) : 82;
        int floor = high - FIELD - 16;
        // A dragged panel leaves its column as it is. Only a search closes the gaps.
        List<Panel> standing = panels.stream().filter(this::there).toList();
        int[] rooms = new int[panels.size()];
        int full = 0;
        for (int i = 0; i < standing.size(); i++) {
            Panel p = standing.get(i);
            if (p.free()) {
                continue;
            }
            int c = i % columns;
            // Whatever comes below keeps room for at least its headline.
            int below = 0;
            for (int k = i + columns; k < standing.size(); k += columns) {
                below += standing.get(k).free() ? 0 : HEAD + GAP;
            }
            int end = c == columns - 1 ? (int) Math.round(floor - figure * (tall + 4 - (high - floor - 8))) : floor;
            int room = Math.max(most() / 2, end - bottom[c] - HEAD - below);
            rooms[panels.indexOf(p)] = room;
            p.left = x0 + c * (WIDTH + GAP);
            p.top = bottom[c];
            bottom[c] += HEAD + open(p, room) + GAP;
            full = Math.max(full, bottom[c]);
        }
        begin(board, 0, 0, wide, high, full + FIELD + 10);
        int down = (int) Math.round(board.at);
        for (Panel p : List.copyOf(order)) {
            if (!there(p)) {
                continue;
            }
            int room = rooms[panels.indexOf(p)];
            if (p.free()) {
                p.left = (int) Math.round(Math.clamp(p.x, 0, wide - WIDTH));
                p.top = (int) Math.round(Math.clamp(p.y, 0, lowest()));
                room = Math.max(most() / 2, high - p.top - HEAD - 6);
            } else {
                p.top -= down;
            }
            panel(p, room, smooth(opened * 1.5 - 0.1 * (p.left / (WIDTH + GAP))));
        }
        unclip();
        // Panels that reach further down go under the search.
        int foot = Colors.fade(theme.ground(), 0.92 * in);
        canvas.fall(0, floor, wide, 12, 0, foot);
        canvas.fill(0, floor + 12, wide, high - floor - 12, foot);
        cover(0, floor + 12, wide, high - floor - 12);
        if (standing.isEmpty()) {
            // Right over the game the words need something dark behind them.
            int plate = 130;
            glass((wide - plate) / 2, floor / 2 - 12, plate, 24, 6, 0.5);
            nothing((wide - plate) / 2, floor / 2 - 12, plate, 24);
        }
        if (figure > 0.02) {
            int across = tall() ? WIDTH : WIDTH + 24;
            int right = x0 + columns * (WIDTH + GAP) - GAP;
            figure(right - across, high - 8 - (int) Math.round(tall * figure), across, tall);
        }
        int w = Math.min(190, wide - 20);
        int y = high - (int) Math.round((FIELD + 9) * in);
        field((wide - w) / 2, y, w, "Search everything", solid());
        if (panels.stream().anyMatch(Panel::free)) {
            int x = (wide + w) / 2 + 7;
            place("tidy", x, y, FIELD, FIELD, () -> {
                panels.forEach(p -> p.x = -1);
                write();
            });
            glass(x, y, FIELD, FIELD, 9, 0.4 + 0.6 * hover("tidy"));
            canvas.icon(MenuIcon.PRESETS, x + 5, y + 5, 9, Colors.mix(theme.muted(), theme.text(), hover("tidy")));
        }
    }

    /** While searching, only panels with something in them are there. */
    private boolean there(Panel p) {
        return search.isBlank() || !matching(p.group).isEmpty();
    }

    private int open(Panel p, int room) {
        double open = glide(List.of(p, "open"), p.folded && search.isBlank() ? 0 : 1, 0.9);
        return (int) Math.round(open * Math.min(height(p.group, WIDTH) + 3, room));
    }

    private void panel(Panel p, int room, double in) {
        int x = p.left;
        int y = p.top - (int) Math.round((1 - in) * 14);
        int inside = (int) Math.round(open(p, room) * in);
        int behind = solid();
        cover(x, y, WIDTH, HEAD + inside);
        glass(x, y, WIDTH, HEAD + inside, 8, 0.75);
        boolean bare = inside < 3;
        int accent = theme.accent();
        double over = hover(p);
        canvas.bar(x, y, WIDTH, HEAD, 8, Colors.mix(Colors.mix(accent, theme.ground(), 0.22), accent, over), Colors.mix(accent, Colors.WHITE, 0.08 + 0.1 * over), bare);
        canvas.icon(p.group.icon(), x + 7, y + 5, 10, theme.title());
        canvas.line(p.group.name(), x + 22, y, HEAD, WIDTH - 42, theme.title(), true);
        arrow(x + WIDTH - 16, y + 6, 8, p.folded && search.isBlank() ? 0 : 1, theme.title());
        place(p, x, y, WIDTH, HEAD, (px, py) -> {
            grabbed = p;
            grabX = px - p.left;
            grabY = py - p.top;
            moved = false;
            order.remove(p);
            order.add(p);
        }, (px, py) -> {
            moved |= Math.hypot(px - grabX - p.left, py - grabY - p.top) > 4;
            if (moved) {
                p.x = Math.clamp(px - grabX, 0, wide - WIDTH);
                p.y = Math.clamp(py - grabY, 0, lowest());
            }
        }, (px, py) -> fold(p));
        if (!bare) {
            int full = height(p.group, WIDTH);
            begin(p.scroll, x, y + HEAD, WIDTH, inside - 2, full);
            rows(p.group, x, y + HEAD - (int) Math.round(p.scroll.at), WIDTH, behind);
            bring(p.scroll, p.group, y + HEAD, inside - 2);
            end(p.scroll, x, y + HEAD, WIDTH, inside - 2, full, behind);
        }
    }

    private void fold(Panel p) {
        if (!search.isBlank()) {
            // All panels are open then, so nobody would see what the click did.
            return;
        }
        p.folded = !p.folded;
        write();
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (grabbed != null) {
            if (moved) {
                write();
            } else {
                fold(grabbed);
            }
            grabbed = null;
        }
        return super.mouseReleased(event);
    }
}
