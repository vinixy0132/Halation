package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.fabric.SkinPaper.Kind;
import com.vinixy.vista.fabric.SkinPaper.Picture;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/** One picture with a new version of every widget, bar and icon of the game's interface, in the colours of a theme. */
final class SkinSheet {
    static final int WIDTH = 512;
    private static final int WHITE = Colors.WHITE;

    /**
     * Where a part lies on the sheet, in interface pixels and with the "around" its shadow or glow needs on each side.
     * If it has borders they keep their size when the part is drawn larger, and the middle stretches.
     */
    record Patch(int x, int y, int width, int height, int around, int left, int top, int right, int bottom) {
        boolean stretches() {
            return left > 0;
        }
    }

    private record Part(String name, int width, int height, int around, int left, int top, int right, int bottom,
                        Consumer<SkinInk> art) {
    }

    final Map<String, Patch> patches = new HashMap<>();
    final int height;
    final SkinInk ink;

    private final List<Part> parts = new ArrayList<>();
    private final SkinColors c;
    private final int scale;
    private final Function<String, Picture> game;

    /** "game" gives the game's own sprite of a name, or null. It is only used for the signs that are recoloured. */
    SkinSheet(SkinColors colors, int scale, Function<String, Picture> game) {
        c = colors;
        this.scale = scale;
        this.game = game;
        widgets();
        display();
        bars();
        messages();
        containers();
        tabs();
        recipes();
        signs();
        height = pack();
        ink = new SkinInk(WIDTH, height, scale);
        for (Part part : parts) {
            Patch at = patches.get(part.name);
            ink.area(at.x + at.around, at.y + at.around, part.width, part.height, at.around);
            part.art.accept(ink);
        }
    }

    /** Rows of parts, the high ones first. Each keeps a pixel of distance to its neighbours. */
    private int pack() {
        parts.sort((a, b) -> b.height + b.around * 2 - a.height - a.around * 2);
        int x = 0;
        int y = 0;
        int row = 0;
        for (Part p : parts) {
            int w = p.width + p.around * 2;
            int h = p.height + p.around * 2;
            if (x + w > WIDTH) {
                x = 0;
                y += row + 1;
                row = 0;
            }
            row = Math.max(row, h);
            patches.put(p.name, new Patch(x, y, w, h, p.around, p.left, p.top, p.right, p.bottom));
            x += w + 1;
        }
        return y + row;
    }

    private void part(String name, int width, int height, Consumer<SkinInk> art) {
        parts.add(new Part(name, width, height, 0, 0, 0, 0, 0, art));
    }

    /** A part that can be drawn in any size. The borders include the space around it. */
    private void frame(String name, int size, int around, int border, Consumer<SkinInk> art) {
        frame(name, size, size, around, border, border, border, border, art);
    }

    private void frame(String name, int width, int height, int around, int left, int top, int right, int bottom,
                       Consumer<SkinInk> art) {
        parts.add(new Part(name, width, height, around, left, top, right, bottom, art));
    }

    // Widgets

    private enum State { PLAIN, HOT, OFF }

    /** The one button everything clickable is made of. */
    private void button(SkinInk k, double x, double y, double w, double h, double r, State state) {
        switch (state) {
            case PLAIN -> {
                k.box(x, y, w, h, r, c.raise(0.13) & 0xF4FFFFFF, c.raise(0.07) & 0xF4FFFFFF);
                k.ring(x, y, w, h, r, 1, c.raise(0.32), c.raise(0.17));
            }
            case HOT -> {
                k.box(x, y, w, h, r, Colors.mix(c.raise(0.15), c.accent(), 0.34),
                        Colors.mix(c.raise(0.07), c.accent(), 0.2));
                k.ring(x, y, w, h, r, 1, Colors.mix(c.accent(), WHITE, 0.3), c.accent());
            }
            case OFF -> {
                k.box(x, y, w, h, r, c.surface() & 0x9AFFFFFF);
                k.ring(x, y, w, h, r, 1, 0x1EFFFFFF, 0x12FFFFFF);
            }
        }
    }

    private void lifted(SkinInk k, double w, double h, State state) {
        if (state == State.HOT) {
            k.halo(0, 0, w, h, 5, 3, c.accent() & 0x50FFFFFF);
        } else if (state == State.PLAIN) {
            k.halo(0, 1, w, h, 5, 2, 0x58000000);
        }
        button(k, 0, 0, w, h, 5, state);
    }

    private void well(SkinInk k, double x, double y, double w, double h, double r, boolean active) {
        k.box(x, y, w, h, r, c.sink(0.55) & 0xEEFFFFFF, c.sink(0.38) & 0xEEFFFFFF);
        k.ring(x, y, w, h, r, 1, active ? c.accent() : c.raise(0.1), active ? c.accent() : c.raise(0.24));
    }

    private void widgets() {
        for (String base : new String[] {"widget/button", "widget/realms_button", "friends/button"}) {
            frame(base, 20, 3, 10, k -> lifted(k, 20, 20, State.PLAIN));
            frame(base + "_highlighted", 20, 3, 10, k -> lifted(k, 20, 20, State.HOT));
            frame(base + "_disabled", 20, 0, 6, k -> lifted(k, 20, 20, State.OFF));
        }
        frame("widget/slider", 20, 0, 6, k -> well(k, 0, 0, 20, 20, 5, false));
        frame("widget/slider_highlighted", 20, 0, 6, k -> well(k, 0, 0, 20, 20, 5, true));
        frame("vista/slider_fill", 20, 0, 6, k -> k.box(1, 1, 18, 18, 4, c.tint(0.5), c.tint(0.34)));
        for (boolean hot : new boolean[] {false, true}) {
            frame("widget/slider_handle" + (hot ? "_highlighted" : ""), 8, 20, 2, 5, 6, 5, 6, k -> {
                // Not bright, because the slider's writing runs across it.
                k.halo(0, 0, 8, 20, 3, 2, hot ? c.accent() & 0x70FFFFFF : 0x60000000);
                k.box(0, 0, 8, 20, 3, c.tint(hot ? 0.72 : 0.56), c.tint(hot ? 0.56 : 0.42));
                k.ring(0, 0, 8, 20, 3, 1, Colors.mix(c.accent(), WHITE, hot ? 0.7 : 0.35), hot ? WHITE : c.accent());
            });
            frame("widget/text_field" + (hot ? "_highlighted" : ""), 20, 3, 9, k -> {
                if (hot) {
                    k.halo(0, 0, 20, 20, 5, 3, c.accent() & 0x48FFFFFF);
                }
                well(k, 0, 0, 20, 20, 5, hot);
            });
            part("widget/checkbox" + (hot ? "_highlighted" : ""), 20, 20, k -> {
                well(k, 1, 1, 18, 18, 5, hot);
            });
            part("widget/checkbox_selected" + (hot ? "_highlighted" : ""), 20, 20, k -> {
                k.box(1, 1, 18, 18, 5, Colors.mix(c.accent(), WHITE, 0.2), c.accent());
                k.ring(1, 1, 18, 18, 5, 1, hot ? WHITE : Colors.mix(c.accent(), WHITE, 0.45), hot ? WHITE : c.accent());
                k.stamp(6, 7, new int[] {c.onAccent()}, SkinIcons.CHECK);
            });
            part("widget/cross_button" + (hot ? "_highlighted" : ""), 14, 14, k -> {
                button(k, 0, 0, 14, 14, 4, hot ? State.HOT : State.PLAIN);
                SkinIcons.cross(k, 4, 4, c.text());
            });
        }
        for (String name : new String[] {"", "_highlighted", "_disabled"}) {
            State state = name.isEmpty() ? State.PLAIN : name.equals("_disabled") ? State.OFF : State.HOT;
            for (boolean open : new boolean[] {false, true}) {
                part("widget/" + (open ? "unlocked" : "locked") + "_button" + name, 20, 20, k -> {
                    button(k, 0, 0, 20, 20, 5, state);
                    SkinIcons.lock(k, c, open, state == State.OFF ? c.raise(0.35) : c.text());
                });
            }
        }
        frame("widget/scroller", 6, 12, 0, 2, 4, 2, 4, k -> k.box(1, 0, 4, 12, 2, c.raise(0.55), c.raise(0.42)));
        frame("widget/scroller_background", 6, 12, 0, 2, 4, 2, 4, k -> k.box(1, 0, 4, 12, 2, c.sink(0.5) & 0xA0FFFFFF));
        tab("widget/tab", 0.06, 0x18FFFFFF, false);
        tab("widget/tab_highlighted", 0.14, 0x50FFFFFF, false);
        tab("widget/tab_selected", 0.1, 0x40FFFFFF, true);
        tab("widget/tab_selected_highlighted", 0.16, 0x70FFFFFF, true);
        frame("vista/row", 20, 0, 6, k -> {
            k.box(0, 0, 20, 20, 5, c.tint(0.16) & 0xD0FFFFFF);
            k.ring(0, 0, 20, 20, 5, 1, c.raise(0.34), c.raise(0.24));
        });
        frame("vista/row_focused", 20, 0, 6, k -> {
            k.box(0, 0, 20, 20, 5, c.tint(0.24) & 0xD0FFFFFF);
            k.ring(0, 0, 20, 20, 5, 1, c.accent(), c.accent());
        });
    }

    private void tab(String name, double light, int edge, boolean selected) {
        frame(name, 20, 24, 0, 8, 8, 8, 1, k -> {
            double y = selected ? 1 : 4;
            k.box(0, y, 20, 40, 6, c.raise(light) & (selected ? 0xF0FFFFFF : 0xB0FFFFFF));
            k.ring(0, y, 20, 40, 6, 1, edge, edge);
            if (selected) {
                k.clip(0, 0, 20, 2);
                k.box(0, 0, 20, 40, 7, c.accent());
                k.clip(0, 0, 20, 24);
            }
        });
    }

    // What is on screen while playing

    private void display() {
        part("hud/hotbar", 182, 22, k -> {
            k.box(0, 0, 182, 22, 6, c.surface() & 0xC4FFFFFF);
            for (int i = 0; i < 9; i++) {
                k.box(2.5 + i * 20, 2.5, 17, 17, 4, c.sink(0.7) & 0x90FFFFFF, c.sink(0.5) & 0x70FFFFFF);
                k.ring(2.5 + i * 20, 2.5, 17, 17, 4, 1, 0x30000000, 0x18FFFFFF);
            }
            k.ring(0, 0, 182, 22, 6, 1, c.raise(0.34) & 0xD0FFFFFF, c.raise(0.18) & 0xD0FFFFFF);
        });
        part("hud/hotbar_selection", 24, 23, k -> {
            k.box(1, 1, 22, 22, 6, c.accent() & 0x5CFFFFFF, c.accent() & 0x30FFFFFF);
            k.ring(1, 1, 22, 22, 6, 2, c.sink(0.5), c.sink(0.5));
            k.ring(1, 1, 22, 22, 6, 1.5, Colors.mix(c.accent(), WHITE, 0.35), c.accent());
        });
        for (int side = 0; side < 2; side++) {
            int x = side * 7;
            part(side == 0 ? "hud/hotbar_offhand_left" : "hud/hotbar_offhand_right", 29, 24, k -> {
                k.box(x, 1, 22, 22, 6, c.surface() & 0xC4FFFFFF);
                k.box(x + 2.5, 3.5, 17, 17, 4, c.sink(0.7) & 0x90FFFFFF, c.sink(0.5) & 0x70FFFFFF);
                k.ring(x + 2.5, 3.5, 17, 17, 4, 1, 0x30000000, 0x18FFFFFF);
                k.ring(x, 1, 22, 22, 6, 1, c.raise(0.34) & 0xD0FFFFFF, c.raise(0.18) & 0xD0FFFFFF);
            });
        }
        part("hud/hotbar_attack_indicator_background", 18, 18, k -> SkinIcons.sword(k, c, false));
        part("hud/hotbar_attack_indicator_progress", 18, 18, k -> SkinIcons.sword(k, c, true));
        for (String kind : new String[] {"", "poisoned_", "withered_", "frozen_", "absorbing_"}) {
            for (String core : new String[] {"", "hardcore_"}) {
                for (String fill : new String[] {"full", "half"}) {
                    heart(kind + core + fill);
                    heart(kind + core + fill + "_blinking");
                }
            }
        }
        for (String name : new String[] {"container", "container_blinking", "container_hardcore",
            "container_hardcore_blinking", "vehicle_container", "vehicle_full", "vehicle_half"}) {
            heart(name);
        }
        for (String name : new String[] {"empty", "half", "full"}) {
            part("hud/food_" + name, 9, 9, k -> SkinIcons.food(k, c, name));
            part("hud/food_" + name + "_hunger", 9, 9, k -> SkinIcons.food(k, c, name + "_hunger"));
            part("hud/armor_" + name, 9, 9, k -> SkinIcons.armor(k, c, name));
        }
        for (String name : new String[] {"air", "air_bursting", "air_empty"}) {
            part("hud/" + name, 9, 9, k -> SkinIcons.air(k, c, name));
        }
        for (boolean ambient : new boolean[] {false, true}) {
            String end = ambient ? "effect_background_ambient" : "effect_background";
            part("hud/" + end, 24, 24, k -> effect(k, 24, ambient));
            frame("container/inventory/" + end, 32, 0, 8, k -> effect(k, 32, ambient));
        }
    }

    private void heart(String name) {
        part("hud/heart/" + name, 9, 9, k -> SkinIcons.heart(k, c, name));
    }

    private void effect(SkinInk k, int size, boolean ambient) {
        k.box(0, 0, size, size, 6, c.surface() & 0xD8FFFFFF);
        k.ring(0, 0, size, size, 6, 1, ambient ? c.accent() : c.raise(0.34), ambient ? c.accent() : c.raise(0.18));
    }

    // Bars

    private void track(SkinInk k, int width, int argb) {
        k.box(0, 0, width, 5, 2.5, argb & 0xE8FFFFFF);
        k.ring(0, 0, width, 5, 2.5, 1, c.sink(0.7), c.raise(0.16));
    }

    /** The filled part of a bar. It has the full width; the game shows as much of it as it needs. */
    private void fill(SkinInk k, int width, int argb) {
        k.box(1, 1, width - 2, 3, 1.5, Colors.mix(argb, WHITE, 0.42), Colors.mix(argb, 0xFF000000, 0.14));
    }

    private void bars() {
        int empty = c.sink(0.5);
        part("hud/experience_bar_background", 182, 5, k -> track(k, 182, empty));
        part("hud/experience_bar_progress", 182, 5, k -> fill(k, 182, c.accent()));
        int warn = c.lean(0xFF8A3C, 10);
        part("hud/jump_bar_background", 182, 5, k -> {
            track(k, 182, empty);
            // A jump charged up to here is not at its best any more.
            k.clip(161, 0, 21, 5);
            k.box(1, 1, 180, 3, 1.5, warn & 0x50FFFFFF);
        });
        part("hud/jump_bar_cooldown", 182, 5, k -> track(k, 182, Colors.mix(empty, 0xFFB02848, 0.45)));
        part("hud/jump_bar_progress", 182, 5, k -> {
            k.clip(0, 0, 161, 5);
            fill(k, 182, c.accent());
            k.clip(161, 0, 21, 5);
            fill(k, 182, warn);
        });
        frame("vista/bar", 20, 0, 6, k -> well(k, 0, 0, 20, 20, 4, false));
        frame("vista/bar_fill", 14, 0, 4, k -> k.box(0, 0, 14, 14, 3, Colors.mix(c.accent(), WHITE, 0.25), c.accent()));
        frame("hud/locator_bar_background", 12, 5, 0, 5, 1, 5, 1, k -> track(k, 12, empty));
        Object[][] bosses = {{"pink", 0xFFF05CB8}, {"blue", 0xFF45B6F5}, {"red", 0xFFF2463C}, {"green", 0xFF46D86C},
            {"yellow", 0xFFF5D142}, {"purple", 0xFF9B62F7}, {"white", 0xFFEDF0F5}};
        for (Object[] boss : bosses) {
            int color = (Integer) boss[1];
            part("boss_bar/" + boss[0] + "_background", 182, 5, k -> track(k, 182, Colors.mix(empty, color, 0.24)));
            part("boss_bar/" + boss[0] + "_progress", 182, 5, k -> fill(k, 182, color));
        }
        for (int notches : new int[] {6, 10, 12, 20}) {
            part("boss_bar/notched_" + notches + "_background", 182, 5, k -> notches(k, notches, c.raise(0.4) & 0xB0FFFFFF));
            part("boss_bar/notched_" + notches + "_progress", 182, 5, k -> notches(k, notches, c.sink(0.75)));
        }
        part("container/villager/experience_bar_background", 102, 5, k -> track(k, 102, empty));
        part("container/villager/experience_bar_current", 102, 5, k -> fill(k, 102, c.accent()));
        part("container/villager/experience_bar_result", 102, 5, k -> fill(k, 102, 0xFFF4F1EA));
        frame("container/bundle/bundle_progressbar_border", 12, 0, 4, k -> k.ring(0, 0, 12, 12, 3, 1, c.edge(), c.edge()));
        frame("container/bundle/bundle_progressbar_fill", 6, 0, 2, k -> k.box(0, 0, 6, 6, 1, c.accent()));
        frame("container/bundle/bundle_progressbar_full", 6, 0, 2, k -> k.box(0, 0, 6, 6, 1, 0xFFF25B55));
    }

    private static void notches(SkinInk k, int count, int argb) {
        for (int i = 1; i < count; i++) {
            k.box(Math.round(182.0 * i / count) - 0.5, 0.5, 1, 4, 0, argb);
        }
    }

    // Tooltips, messages and windows

    private void window(SkinInk k, double x, double y, double w, double h, double r, int alpha) {
        k.box(x, y, w, h, r, c.raise(0.03) & 0xFFFFFF | alpha << 24, c.surface() & 0xFFFFFF | alpha << 24);
        k.ring(x, y, w, h, r, 1, c.raise(0.34), c.raise(0.16));
    }

    private void messages() {
        // The game leaves twelve pixels around the text, of which it paints four.
        frame("tooltip/background", 34, 0, 15, k -> {
            k.halo(8, 9, 18, 18, 5, 7, 0x70000000);
            k.box(8, 8, 18, 18, 5, c.raise(0.03) & 0xF6FFFFFF);
        });
        frame("tooltip/frame", 34, 0, 15, k -> k.ring(8, 8, 18, 18, 5, 1, Colors.mix(c.surface(), c.accent(), 0.85),
                c.tint(0.3)));
        for (String name : new String[] {"toast/advancement", "toast/now_playing", "toast/recipe", "toast/tutorial",
            "friends/toast_background"}) {
            frame(name, 32, 0, 10, k -> toast(k, 32));
        }
        frame("toast/system", 40, 48, 0, 18, 32, 8, 8, k -> {
            toast(k, 48);
            k.box(5, 6, 9, 9, 4.5, c.accent());
            k.box(9, 8, 1, 3, 0, c.onAccent());
            k.box(9, 12, 1, 1, 0, c.onAccent());
        });
        for (String name : new String[] {"popup/background", "social_interactions/background", "friends/background",
            "friends/background_dark"}) {
            frame(name, 34, 0, 13, k -> {
                window(k, 0, 0, 34, 34, 7, 255);
                k.box(6, 6, 22, 22, 4, c.sink(0.45), c.sink(0.45));
                k.ring(6, 6, 22, 22, 4, 1, c.sink(0.62), c.raise(0.13));
            });
        }
        frame("advancements/box_obtained", 200, 26, 0, 8, 10, 8, 10, k -> box(k, c.tint(0.5), c.tint(0.36), c.accent()));
        frame("advancements/box_unobtained", 200, 26, 0, 8, 10, 8, 10,
                k -> box(k, c.raise(0.17), c.raise(0.1), c.raise(0.4)));
        frame("advancements/title_box", 24, 26, 0, 8, 10, 8, 10, k -> {
            k.box(0, 3, 24, 20, 5, c.sink(0.2));
            k.ring(0, 3, 24, 20, 5, 1, c.raise(0.28), c.raise(0.16));
        });
    }

    private static void box(SkinInk k, int from, int to, int edge) {
        k.box(0, 3, 200, 20, 5, from, to);
        k.ring(0, 3, 200, 20, 5, 1, edge, edge);
    }

    private void toast(SkinInk k, int height) {
        int w = height == 32 ? 32 : 40;
        window(k, 0, 0, w, height, 7, 0xF6);
        k.clip(0, 0, 3, height);
        k.box(0, 0, w, height, 7, c.accent());
        k.clip(0, 0, w, height);
    }

    // Containers

    private void containers() {
        part("container/slot", 18, 18, k -> SkinPaper.slot(k, c, 0, 0, 18, 18));
        part("container/horse/chest_slots", 90, 54, k -> {
            for (int i = 0; i < 15; i++) {
                SkinPaper.slot(k, c, i % 5 * 18, i / 5 * 18, 18, 18);
            }
        });
        part("container/crafter/disabled_slot", 18, 18, k -> {
            k.box(0.5, 0.5, 17, 17, 3.5, c.raise(0.05));
            k.ring(0.5, 0.5, 17, 17, 3.5, 1, c.raise(0.16), c.raise(0.1));
            SkinIcons.cross(k, 6, 6, c.raise(0.22));
        });
        for (String base : new String[] {"container/", "container/bundle/"}) {
            frame(base + "slot_highlight_back", 24, 0, 8, k -> k.box(3.5, 3.5, 17, 17, 3.5, c.accent() & 0x66FFFFFF,
                    c.accent() & 0x40FFFFFF));
            frame(base + "slot_highlight_front", 24, 0, 8, k -> k.ring(3.5, 3.5, 17, 17, 3.5, 1,
                    Colors.mix(c.accent(), WHITE, 0.3), c.accent()));
        }
        part("container/bundle/slot_background", 24, 24, k -> SkinPaper.slot(k, c, 3, 3, 18, 18));
        for (String place : new String[] {"creative_inventory", "loom", "stonecutter"}) {
            part("container/" + place + "/scroller", 12, 15, k -> grip(k, 12, 15, true));
            part("container/" + place + "/scroller_disabled", 12, 15, k -> grip(k, 12, 15, false));
        }
        part("container/villager/scroller", 6, 27, k -> grip(k, 6, 27, true));
        part("container/villager/scroller_disabled", 6, 27, k -> grip(k, 6, 27, false));
        choice("container/enchanting_table/enchantment_slot", 108, 19, 4, "", "_highlighted", "_disabled", null);
        choice("container/loom/pattern", 14, 14, 2.5, "", "_highlighted", null, "_selected");
        choice("container/stonecutter/recipe", 16, 18, 3, "", "_highlighted", null, "_selected");
        choice("container/beacon/button", 22, 22, 4, "", "_highlighted", "_disabled", "_selected");
        part("container/anvil/text_field", 110, 16, k -> well(k, 0, 0, 110, 16, 4, true));
        part("container/anvil/text_field_disabled", 110, 16, k -> well(k, 0, 0, 110, 16, 4, false));
        part("gamemode_switcher/slot", 26, 26, k -> {
            k.box(1, 1, 24, 24, 6, c.surface() & 0xE0FFFFFF);
            k.ring(1, 1, 24, 24, 6, 1, c.raise(0.3), c.raise(0.16));
        });
        part("gamemode_switcher/selection", 26, 26, k -> k.ring(1, 1, 24, 24, 6, 1.5, Colors.mix(c.accent(), WHITE, 0.35),
                c.accent()));
        part("statistics/header", 18, 18, k -> button(k, 0, 0, 18, 18, 4, State.PLAIN));
    }

    private void grip(SkinInk k, int w, int h, boolean on) {
        k.box(0, 0, w, h, Math.min(3, w / 2.0), on ? c.raise(0.42) : c.raise(0.1), on ? c.raise(0.3) : c.raise(0.07));
        k.ring(0, 0, w, h, Math.min(3, w / 2.0), 1, on ? c.raise(0.6) : c.raise(0.18), on ? c.raise(0.36) : c.raise(0.12));
        for (int i = -1; i < 2 && w > 8; i++) {
            k.box(3, h / 2.0 - 0.5 + i * 2.5, w - 6, 1, 0.5, on ? c.accent() : c.raise(0.2));
        }
    }

    /** A picture that can be clicked, in its different states. A state without a name does not exist. */
    private void choice(String base, int w, int h, double r, String plain, String hot, String off, String on) {
        part(base + plain, w, h, k -> button(k, 0, 0, w, h, r, State.PLAIN));
        part(base + hot, w, h, k -> button(k, 0, 0, w, h, r, State.HOT));
        if (off != null) {
            part(base + off, w, h, k -> {
                k.box(0, 0, w, h, r, c.sink(0.3));
                k.ring(0, 0, w, h, r, 1, c.sink(0.45), c.raise(0.08));
            });
        }
        if (on != null) {
            part(base + on, w, h, k -> {
                k.box(0, 0, w, h, r, c.tint(0.3));
                k.ring(0, 0, w, h, r, 1.5, c.accent(), c.accent());
            });
        }
    }

    // Tabs that stick to the side of a window

    private static final int UP = 0;
    private static final int DOWN = 1;
    private static final int LEFT = 2;
    private static final int RIGHT = 3;

    private void tabs() {
        for (int i = 1; i <= 7; i++) {
            int column = i;
            for (boolean on : new boolean[] {false, true}) {
                String end = (on ? "_selected_" : "_unselected_") + i;
                part("container/creative_inventory/tab_top" + end, 26, 32,
                        k -> sideTab(k, 26, 32, 4, UP, on, column == 1, column == 7));
                part("container/creative_inventory/tab_bottom" + end, 26, 32,
                        k -> sideTab(k, 26, 32, 4, DOWN, on, column == 1, column == 7));
            }
        }
        for (boolean on : new boolean[] {false, true}) {
            String end = on ? "_selected" : "";
            for (int i = 0; i < 3; i++) {
                int place = i;
                String across = new String[] {"_left", "_middle", "_right"}[i];
                String along = new String[] {"_top", "_middle", "_bottom"}[i];
                part("advancements/tab_above" + across + end, 28, 32,
                        k -> sideTab(k, 28, 32, 4, UP, on, place == 0, place == 2));
                part("advancements/tab_below" + across + end, 28, 32,
                        k -> sideTab(k, 28, 32, 4, DOWN, on, place == 0, place == 2));
                part("advancements/tab_left" + along + end, 32, 28,
                        k -> sideTab(k, 28, 32, 4, LEFT, on, place == 0, place == 2));
                part("advancements/tab_right" + along + end, 32, 28,
                        k -> sideTab(k, 28, 32, 4, RIGHT, on, place == 0, place == 2));
            }
            part("recipe_book/tab" + end, 35, 27, k -> sideTab(k, 27, on ? 35 : 30, on ? 3 : 0, LEFT, on, false, false));
        }
    }

    /**
     * A tab is painted standing up and then turned. The selected one opens into the window: it covers the window's edge
     * with its last rows ("over"), except where it stands at the window's corner ("first", "last").
     */
    private void sideTab(SkinInk k, int w, int h, int over, int side, boolean on, boolean first, boolean last) {
        SkinInk t = new SkinInk(w, h, scale);
        int from = on ? 0 : 3;
        int until = h - over;
        t.clip(0, 0, w, on ? h : until);
        t.box(0, from, w, h + 20, 6, on ? c.surface() : c.sink(0.24));
        t.clip(0, 0, w, on ? until + 1 : until);
        t.ring(0, from, w, h + 20, 6, 1, c.edge(), c.edge());
        if (on) {
            t.clip(5, 0, w - 10, 2);
            t.box(5, 0, w - 10, 2, 1, c.accent());
            t.clip(0, until, w, over);
            if (first) {
                t.box(0, until, 1, over, 0, c.edge());
            }
            if (last) {
                t.box(w - 1, until, 1, over, 0, c.edge());
            }
        }
        k.copy(t, side);
    }

    // The recipe book

    private void recipes() {
        for (boolean hot : new boolean[] {false, true}) {
            State state = hot ? State.HOT : State.PLAIN;
            String end = hot ? "_highlighted" : "";
            part("recipe_book/button" + end, 20, 18, k -> {
                button(k, 0, 0, 20, 18, 4, state);
                SkinIcons.book(k, c, 4, 3);
            });
            for (boolean furnace : new boolean[] {false, true}) {
                String kind = furnace ? "recipe_book/furnace_" : "recipe_book/";
                for (boolean on : new boolean[] {false, true}) {
                    String name = kind + "filter_" + (on ? "enabled" : "disabled");
                    Picture own = game.apply(name);
                    part(name + end, 26, 16, k -> {
                        button(k, 0, 0, 26, 16, 4, state);
                        if (on) {
                            k.box(1, 1, 24, 14, 3, c.accent() & 0x40FFFFFF);
                            k.stamp(3, 5, new int[] {c.accent()}, SkinIcons.CHECK);
                        } else {
                            SkinIcons.cross(k, 3, 5, c.raise(0.5));
                        }
                        lift(k, own, 11, 1);
                    });
                }
                for (boolean off : new boolean[] {false, true}) {
                    part("recipe_book/" + (furnace ? "furnace" : "crafting") + "_overlay" + (off ? "_disabled" : "") + end,
                            24, 24, k -> overlay(k, furnace, off, state));
                }
            }
        }
        frame("recipe_book/overlay_recipe", 32, 0, 8, k -> window(k, 0, 0, 32, 32, 6, 255));
        for (boolean many : new boolean[] {false, true}) {
            for (boolean can : new boolean[] {false, true}) {
                part("recipe_book/slot_" + (many ? "many_" : "") + (can ? "craftable" : "uncraftable"), 25, 25, k -> {
                    int fill = can ? c.raise(0.13) : Colors.mix(c.sink(0.2), 0xFFB03038, 0.24);
                    int edge = can ? c.raise(0.34) : Colors.mix(c.surface(), 0xFFE0484C, 0.62);
                    if (many) {
                        k.box(3, 3, 22, 22, 5, Colors.mix(fill, c.surface(), 0.4));
                        k.ring(3, 3, 22, 22, 5, 1, edge, edge);
                    }
                    double size = many ? 22.5 : 24;
                    k.box(0.5, 0.5, size, size, 5, fill);
                    k.ring(0.5, 0.5, size, size, 5, 1, edge, Colors.mix(edge, c.surface(), 0.4));
                });
            }
        }
    }

    private void overlay(SkinInk k, boolean furnace, boolean off, State state) {
        button(k, 0, 0, 24, 24, 4, state);
        if (off) {
            k.box(1, 1, 22, 22, 3, 0x48C0303A);
        }
        if (furnace) {
            k.box(6, 6, 12, 12, 2.5, c.sink(0.45));
            return;
        }
        for (int i = 0; i < 9; i++) {
            k.box(3 + i % 3 * 6.25, 3 + i / 3 * 6.25, 5.5, 5.5, 1.5, c.sink(0.45));
        }
    }

    /** Copies what stands out from the plain ground of one of the game's sprites, right of a column. */
    private static void lift(SkinInk k, Picture from, int fromX, int inset) {
        if (from == null) {
            return;
        }
        int ground = from.at(inset, inset);
        for (int y = inset; y < from.height() - inset; y++) {
            for (int x = fromX; x < from.width() - inset; x++) {
                int argb = from.at(x, y);
                if (argb != ground && argb >>> 24 == 255) {
                    k.dot(x, y, argb);
                }
            }
        }
    }

    // Signs that keep the game's shape

    private void signs() {
        for (String place : new String[] {"furnace", "smoker", "blast_furnace"}) {
            sign(Kind.PANEL, "container/" + place + "/burn_progress", "container/" + place + "/lit_progress");
        }
        sign(Kind.PANEL, "container/brewing_stand/brew_progress", "container/brewing_stand/bubbles",
                "container/anvil/error", "container/smithing/error", "container/grindstone/error",
                "container/cartography_table/error", "container/villager/out_of_stock");
        sign(Kind.SIGN, "container/villager/trade_arrow", "container/villager/trade_arrow_out_of_stock",
                "world_list/join", "world_list/join_highlighted", "world_list/marked_join",
                "world_list/marked_join_highlighted", "server_list/join", "server_list/join_highlighted",
                "server_list/move_up", "server_list/move_up_highlighted", "server_list/move_down",
                "server_list/move_down_highlighted", "transferable_list/select", "transferable_list/select_highlighted",
                "transferable_list/unselect", "transferable_list/unselect_highlighted", "transferable_list/move_up",
                "transferable_list/move_up_highlighted", "transferable_list/move_down",
                "transferable_list/move_down_highlighted", "recipe_book/page_forward",
                "recipe_book/page_forward_highlighted",
                "recipe_book/page_backward", "recipe_book/page_backward_highlighted", "statistics/sort_up",
                "statistics/sort_down", "spectator/scroll_left", "spectator/scroll_right");
        for (String shape : new String[] {"task", "goal", "challenge"}) {
            sign(Kind.FRAME, "advancements/" + shape + "_frame_obtained", "advancements/" + shape + "_frame_unobtained");
        }
        for (String item : new String[] {"amethyst_shard", "axe", "banner", "banner_pattern", "boots", "brewing_fuel",
            "chestplate", "diamond", "dye", "emerald", "helmet", "hoe", "horse_armor", "ingot", "lapis_lazuli", "leggings",
            "llama_armor", "nautilus_armor", "nautilus_armor_inventory", "pickaxe", "potion", "quartz", "redstone_dust",
            "saddle", "shield", "shovel", "smithing_template_armor_trim", "smithing_template_netherite_upgrade", "spear",
            "sword"}) {
            sign(Kind.GHOST, "container/slot/" + item);
        }
        sign(Kind.SIGN, "widget/slot_frame");
    }

    private void sign(Kind kind, String... names) {
        for (String name : names) {
            Picture own = game.apply(name);
            if (own != null) {
                part(name, own.width(), own.height(), k -> SkinPaper.tint(own, k, c, kind));
            }
        }
    }
}
