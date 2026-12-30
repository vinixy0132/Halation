package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.fabric.MenuFeatures.Feature;
import com.vinixy.vista.fabric.MenuFeatures.Group;
import java.util.List;
import org.joml.Matrix3x2fStack;

/** One window: groups on the left, a card for every feature, and a page of its own for a feature's settings. */
final class MenuWindow extends MenuBase {
    private static final int HEAD = 34;
    private static final int GAP = 6;
    private static final int CARD = 54;

    /** Stays while the menu is closed. */
    private static int group;

    private final MenuFeatures features = new MenuFeatures();
    private final Scroll cards = new Scroll();
    private Scroll list = new Scroll();
    private Feature open;
    private String topic = "";
    /** From 0 to 1 while another page comes in. */
    private double changed = 1;
    /** How far the window has been dragged from the middle. */
    private static double shiftX;
    private static double shiftY;
    private double grabX;
    private double grabY;

    @Override
    void reveal(String name, String feature) {
        for (Group g : features.groups) {
            if (g.name().equals(name)) {
                group = features.groups.indexOf(g);
                open = g.features().stream().filter(f -> f.name().equals(feature)).findFirst().orElse(null);
            }
        }
    }

    @Override
    void searched() {
        cards.top();
    }

    private void go(int index, Feature feature) {
        if (index != group) {
            cards.top();
        }
        group = index;
        open = feature;
        list = new Scroll();
        topic = feature == null || feature.settings().isEmpty() ? "" : feature.settings().getFirst().topic();
        changed = 0;
        if (feature != null && feature.settings().getFirst().chosenEnd(200) > 0) {
            int end = feature.settings().getFirst().chosenEnd(listWidth(feature)) + 14 - (height() - HEAD - 36);
            list.target = Math.max(0, end);
            list.at = list.target;
        }
    }

    private int width() {
        return Math.min(540, wide - 40);
    }

    private int height() {
        return Math.min(330, high - 24);
    }

    private int side() {
        return width() < 420 ? 74 : 92;
    }

    private static boolean pictured(Feature f) {
        return f.show() != null || f.preview() != null;
    }

    private int listWidth(Feature f) {
        int room = width() - side() - 12;
        return pictured(f) ? Math.max(150, room * 11 / 20) : room;
    }

    @Override
    void draw() {
        double in = smooth(opened * 1.3);
        changed = Setting.ease(changed, 1, seconds * 0.9);
        canvas.fill(0, 0, wide, high, Colors.fade(theme.ground(), 0.42 * in));
        int w = width();
        int h = height();
        shiftX = Math.clamp(shiftX, -(wide - w) / 2.0, (wide - w) / 2.0);
        shiftY = Math.clamp(shiftY, -(high - h) / 2.0, (high - h) / 2.0);
        int x = (int) Math.round((wide - w) / 2.0 + shiftX);
        int y = (int) Math.round((high - h) / 2.0 + shiftY);
        Matrix3x2fStack pose = canvas.graphics.pose();
        pose.pushMatrix();
        float size = (float) (0.92 + 0.08 * in);
        pose.translate(x + w / 2F, y + h / 2F).scale(size, size).translate(-x - w / 2F, -y - h / 2F);
        int behind = solid();
        cover(x, y, w, h);
        canvas.glow(x + w / 2.0, y + h / 2.0, w * 0.75, h * 0.8, Colors.fade(theme.glow(), 0.55 * in));
        glass(x, y, w, h, 11, 0.7);
        place("head", x, y, w, HEAD, (px, py) -> {
            grabX = px - shiftX;
            grabY = py - shiftY;
        }, (px, py) -> {
            shiftX = px - grabX;
            shiftY = py - grabY;
        }, null);
        logo(x + 10, y + 8);
        place("close", x + w - 23, y + 9, 16, 16, this::onClose);
        canvas.icon(MenuIcon.CLOSE, x + w - 19, y + 13, 8, Colors.mix(theme.muted(), theme.text(), hover("close")));
        int fw = Math.min(150, w / 3);
        field(x + w - fw - 32, y + 8, fw, "Search", Colors.mix(behind, theme.tint(), 0.16));
        canvas.fill(x, y + HEAD, w, 1, Colors.fade(theme.accent(), 0.25));
        int side = side();
        canvas.fill(x + side, y + HEAD, 1, h - HEAD, Colors.fade(theme.accent(), 0.25));
        side(x, y + HEAD + 8, side, h - HEAD - 12);
        int left = x + side + 7;
        int room = w - side - 12;
        int top = y + HEAD + 1;
        int down = h - HEAD - 3;
        if (open != null && search.isBlank()) {
            page(left, top, room, down, behind);
        } else {
            cards(left, top, room, down, behind);
        }
        pose.popMatrix();
    }

    private void side(int x, int y, int width, int height) {
        List<Group> all = features.groups;
        int step = Math.min(24, height / all.size());
        double marker = glide("marker", group * step, 1.3);
        if (search.isBlank()) {
            canvas.bar(x + 6, y + (int) Math.round(marker), width - 12, step - 3, 6, Colors.mix(theme.accent(), theme.ground(), 0.15),
                    theme.accent(), true);
        }
        for (int i = 0; i < all.size(); i++) {
            int at = y + i * step;
            int index = i;
            place(all.get(i), x + 6, at, width - 12, step - 3, () -> {
                search = "";
                go(index, null);
            });
            boolean now = i == group && search.isBlank();
            double over = hover(all.get(i));
            int color = now ? theme.title() : Colors.mix(theme.muted(), theme.text(), over);
            canvas.icon(all.get(i).icon(), x + 13, at + (step - 13) / 2, 10, color);
            canvas.line(all.get(i).name(), x + 29, at, step - 3, width - 40, color, now);
        }
    }

    // Cards

    private void cards(int x, int y, int width, int height, int behind) {
        List<Feature> shown = search.isBlank() ? features.groups.get(group).features()
                : features.groups.stream().flatMap(g -> g.features().stream()).filter(this::matches).toList();
        int columns = Math.max(2, (width - 6 + GAP) / 118);
        int w = (width - 6 - GAP * (columns - 1)) / columns;
        int full = (shown.size() + columns - 1) / columns * (CARD + GAP) + 8;
        begin(cards, x, y, width, height, full);
        if (shown.isEmpty()) {
            nothing(x, y, width, height);
        }
        for (int i = 0; i < shown.size(); i++) {
            int left = x + 1 + i % columns * (w + GAP);
            int top = y + 7 + i / columns * (CARD + GAP) - (int) Math.round(cards.at) + (int) Math.round((1 - changed) * 10);
            if (top + CARD > y && top < y + height) {
                card(shown.get(i), left, top, w);
            }
        }
        end(cards, x, y, width, height, full, behind);
    }

    private void card(Feature f, int x, int y, int w) {
        place(f, x, y, w, CARD, () -> {
            if (f.action() != null) {
                f.action().run();
            } else if (f.settings().isEmpty()) {
                f.flip();
            } else {
                for (int i = 0; i < features.groups.size(); i++) {
                    if (features.groups.get(i).features().contains(f)) {
                        go(i, f);
                    }
                }
                search = "";
            }
        });
        double over = hover(f);
        double lit = glide(List.of(f, "lit"), f.lit() ? 1 : 0, 1);
        int accent = theme.accent();
        canvas.panel(x - 1, y - 1, w + 2, CARD + 2, 8, Colors.mix(Colors.fade(accent, 0.24 + 0.3 * over), accent, lit));
        int base = Colors.mix(solid(), theme.tint(), 0.1 + 0.05 * over);
        canvas.panel(x, y, w, CARD, 7, base);
        if (lit > 0.01) {
            canvas.sheet(x, y, w, CARD, 7, Colors.fade(accent, 0.34 * lit), Colors.fade(accent, 0.1 * lit));
        }
        canvas.icon(f.icon(), x + 8, y + 8, 13, Colors.mix(theme.muted(), Colors.mix(accent, Colors.WHITE, 0.45), Math.max(lit, over)));
        if (f.on() != null) {
            toggle(List.of(f, "switch"), x + w - 30, y + 9, f);
        }
        boolean more = !f.settings().isEmpty();
        int room = w - 16 - (more ? 14 : 0);
        int name = Colors.mix(Colors.mix(theme.muted(), theme.text(), 0.45), theme.text(), Math.max(lit, over));
        String value = value(f);
        canvas.line(f.name(), x + 8, y + CARD - (value.isEmpty() ? 18 : 27), 12, room, name, true);
        if (!value.isEmpty()) {
            canvas.line(value, x + 8, y + CARD - 16, 11, room, Colors.mix(theme.muted(), accent, 0.5), false);
        }
        if (more) {
            canvas.icon(MenuIcon.SLIDERS, x + w - 18, y + CARD - 17, 10, Colors.mix(theme.muted(), theme.text(), over));
        }
    }

    // The settings of one feature

    private void page(int x, int y, int width, int height, int behind) {
        place("back", x, y + 7, 70, 20, () -> go(group, null));
        double over = hover("back");
        canvas.panel(x, y + 8, 18, 18, 6, Colors.fade(theme.accent(), 0.2 + 0.4 * over));
        canvas.icon(MenuIcon.BACK, x + 5, y + 13, 8, theme.text());
        canvas.icon(open.icon(), x + 25, y + 11, 12, theme.accent());
        canvas.scaled(open.name(), x + 42, y + 21, 1.15, theme.text(), true);
        if (open.on() != null) {
            toggle("page switch", x + width - 34, y + 12, open);
        }
        int top = y + 31;
        int room = height - 33;
        int wideList = listWidth(open);
        int slide = (int) Math.round((1 - changed) * 14);
        settings(list, open.settings(), x - 4 + slide, top, wideList, room, behind);
        if (!pictured(open)) {
            return;
        }
        int left = x + wideList + 2;
        int w = width - wideList - 6;
        if (open.show() != null) {
            place("figure", left, top, w, room, (px, py) -> grabX = px, (px, py) -> {
                stage.turnBy(px - grabX);
                grabX = px;
            }, null);
            canvas.panel(left - 1, top, w + 2, room - 3, 9, Colors.fade(theme.accent(), 0.3));
            canvas.panel(left, top + 1, w, room - 5, 8, Colors.mix(theme.ground(), theme.glow(), 0.25));
            clip(left, top + 1, w, room - 5);
            canvas.glow(left + w / 2.0, top + room * 0.5, w * 0.8, room * 0.6, Colors.fade(theme.glow(), 0.9));
            stage.draw(canvas, theme, VistaClient.settings().visuals, open.show(), left + 2, top + 8, w - 4, room - 14, seconds, 1);
            unclip();
        } else {
            open.preview().show(canvas, theme, over(), seconds, left + w / 2, top + 4 + MenuPreview.height(w - 6) / 2, w - 6,
                    Math.max(0.05, changed));
        }
    }

    /** The setting that was under the mouse last, which decides what the picture shows. */
    private String over() {
        open.settings().stream().filter(this::hot).map(Setting::topic).filter(t -> !t.isEmpty()).findFirst().ifPresent(t -> topic = t);
        return topic.isEmpty() ? open.settings().getFirst().topic() : topic;
    }

    @Override
    boolean live() {
        return false;
    }

    @Override
    boolean back() {
        if (open == null) {
            return false;
        }
        go(group, null);
        return true;
    }
}
