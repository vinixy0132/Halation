package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** One row of the menu. Mouse positions are relative to the row's top-left corner. */
abstract class Setting {
    static final int PAD = 9;
    final String name;
    /** Follows the mouse from 0 to 1, so highlights glide instead of jumping. */
    double hover;

    Setting(String name) {
        this.name = name;
    }

    abstract int height(int width);

    /** The names of the items that can be chosen here, for the search. */
    List<String> items() {
        return List.of();
    }

    /** The lower edge of what is chosen here, or -1 if that does not matter. */
    int chosenEnd(int width) {
        return -1;
    }

    abstract void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY,
            double seconds);

    abstract void press(double x, double y, int width);

    void drag(double x, int width) {
    }

    /** Whether a click here does something. */
    boolean reacts(double x, double y, int width) {
        return true;
    }

    /** What the preview shows while the mouse is here. Empty when there is nothing to show. */
    String topic() {
        return name;
    }

    static double ease(double from, double to, double seconds) {
        return from + (to - from) * (1 - Math.exp(-seconds * 16));
    }

    /** Turns GOLDEN_HOUR into "Golden hour". */
    static String label(Enum<?> value) {
        String text = value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** A setting that is only there while it makes sense. */
    static final class When extends Setting {
        private final BooleanSupplier now;
        private final Setting inner;

        When(BooleanSupplier now, Setting inner) {
            super(inner.name);
            this.now = now;
            this.inner = inner;
        }

        @Override
        int height(int width) {
            return now.getAsBoolean() ? inner.height(width) : 0;
        }

        @Override
        List<String> items() {
            return now.getAsBoolean() ? inner.items() : List.of();
        }

        @Override
        void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
            if (now.getAsBoolean()) {
                inner.hover = hover;
                inner.draw(canvas, theme, x, y, width, mouseX, mouseY, seconds);
            }
        }

        @Override
        void press(double x, double y, int width) {
            inner.press(x, y, width);
        }

        @Override
        void drag(double x, int width) {
            inner.drag(x, width);
        }

        @Override
        boolean reacts(double x, double y, int width) {
            return now.getAsBoolean() && inner.reacts(x, y, width);
        }

        @Override
        String topic() {
            return inner.topic();
        }
    }

    /** A headline between groups of settings. */
    static final class Heading extends Setting {
        Heading(String name) {
            super(name);
        }

        @Override
        String topic() {
            return "";
        }

        @Override
        int height(int width) {
            return 22;
        }

        @Override
        void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY,
                double seconds) {
            canvas.line(name, x + PAD, y + 5, 14, width - PAD * 2, theme.accent(), true);
            int from = x + PAD + canvas.textWidth(name, true) + 7;
            canvas.fill(from, y + 12, Math.max(0, x + width - PAD - from), 1, 0x1EFFFFFF);
        }

        @Override
        void press(double x, double y, int width) {
        }

        @Override
        boolean reacts(double x, double y, int width) {
            return false;
        }
    }

    /** A few words of explanation. */
    static final class Note extends Setting {
        private static final int LINE = 11;

        Note(String text) {
            super(text);
        }

        List<String> lines(int width) {
            GuiCanvas measure = new GuiCanvas(null);
            List<String> all = new ArrayList<>();
            String line = "";
            for (String word : name.split(" ")) {
                String longer = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && measure.textWidth(longer, false) > width - PAD * 2) {
                    all.add(line);
                    longer = word;
                }
                line = longer;
            }
            all.add(line);
            return all;
        }

        @Override
        String topic() {
            return "";
        }

        @Override
        int height(int width) {
            return lines(width).size() * LINE + 6;
        }

        @Override
        void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY,
                double seconds) {
            int at = y + 2;
            for (String line : lines(width)) {
                canvas.textMiddle(line, x + PAD, at, LINE, theme.muted(), false);
                at += LINE;
            }
        }

        @Override
        void press(double x, double y, int width) {
        }

        @Override
        boolean reacts(double x, double y, int width) {
            return false;
        }
    }

    static final class Toggle extends Setting {
        final BooleanSupplier get;
        final Consumer<Boolean> set;
        private double on = -1;

        Toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
            super(name);
            this.get = get;
            this.set = set;
        }

        @Override
        int height(int width) {
            return 21;
        }

        @Override
        void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY,
                double seconds) {
            double target = get.getAsBoolean() ? 1 : 0;
            on = on < 0 ? target : ease(on, target, seconds);
            canvas.panel(x + 3, y + 1, width - 6, 19, 6, Colors.fade(0x16FFFFFF, hover));
            int left = x + width - PAD - 22;
            canvas.line(name, x + PAD, y, 21, left - x - PAD - 5, Colors.mix(theme.muted(), theme.text(), Math.max(on, hover)), false);
            canvas.panel(left, y + 5, 22, 11, 5, Colors.mix(0x30FFFFFF, theme.accent(), on));
            canvas.panel(left + 2 + (int) Math.round(on * 11), y + 7, 7, 7, 3, Colors.mix(0xFFD8DCD6, theme.knob(), on));
        }

        @Override
        void press(double x, double y, int width) {
            set.accept(!get.getAsBoolean());
        }
    }

    static final class Slider extends Setting {
        private final double min;
        private final double max;
        private final double step;
        final DoubleSupplier get;
        final DoubleConsumer set;
        final DoubleFunction<String> format;
        private double shown = -1;

        Slider(String name, double min, double max, double step, DoubleSupplier get, DoubleConsumer set,
               DoubleFunction<String> format) {
            super(name);
            this.min = min;
            this.max = max;
            this.step = step;
            this.get = get;
            this.set = set;
            this.format = format;
        }

        @Override
        int height(int width) {
            return 29;
        }

        @Override
        void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY,
                double seconds) {
            double part = Math.clamp((get.getAsDouble() - min) / (max - min), 0, 1);
            shown = shown < 0 ? part : ease(shown, part, seconds * 1.6);
            String value = format.apply(get.getAsDouble());
            int wide = canvas.textWidth(value, true);
            canvas.line(name, x + PAD, y + 2, 15, width - PAD * 2 - wide - 5, Colors.mix(theme.muted(), theme.text(), hover), false);
            canvas.textMiddle(value, x + width - PAD - wide, y + 2, 15, theme.text(), true);
            int track = width - PAD * 2;
            int at = (int) Math.round(shown * track);
            canvas.panel(x + PAD, y + 20, track, 3, 1, 0x30FFFFFF);
            canvas.fade(x + PAD, y + 20, Math.max(3, at), 3, theme.second(), theme.accent());
            int knob = x + PAD + Math.clamp(at - 4, 0, track - 8);
            int halo = (int) Math.round(hover * 3);
            canvas.panel(knob - halo, y + 17 - halo, 8 + halo * 2, 8 + halo * 2, 4 + halo,
                    Colors.fade(theme.accent(), 0.3 * hover));
            canvas.panel(knob, y + 17, 8, 8, 4, theme.text());
        }

        @Override
        void press(double x, double y, int width) {
            drag(x, width);
        }

        @Override
        void drag(double x, int width) {
            double part = Math.clamp((x - PAD) / (width - PAD * 2), 0, 1);
            double value = Math.round((min + part * (max - min)) / step) * step;
            // Without tails like 0.30000000000000004. Adding 0.0 turns -0.0 into 0.0, so no minus sign shows up.
            set.accept(Math.clamp(Math.round(value * 1e6) / 1e6 + 0.0, min, max));
        }
    }

    /**
     * Round colour dots. The last one opens two bars for a colour of one's own: hue, and from light to dark.
     * Transparency is kept.
     */
    static final class Swatches extends Setting {
        private static final int[] COLORS = {0xA06BFF, 0x6C9BFF, 0x37DBE4, 0xA6ECBD, 0xFFC46B, 0xFF8A3D, 0xFF6F9C,
            0xF0B6FF, 0xFFFFFF};
        private static final int BARS = 27;
        private final IntSupplier get;
        private final IntConsumer set;
        private boolean open;
        private double shown;
        private int bar = -1;
        private double hue;
        private double shade = 0.5;

        Swatches(String name, IntSupplier get, IntConsumer set) {
            super(name);
            this.get = get;
            this.set = set;
        }

        @Override
        int height(int width) {
            return 34 + (int) Math.round(shown * BARS);
        }

        private static double space(int width) {
            return Math.min(17, (width - PAD * 2 - 10) / (double) COLORS.length);
        }

        @Override
        void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY,
                double seconds) {
            shown = ease(shown, open ? 1 : 0, seconds * 1.1);
            canvas.textMiddle(name, x + PAD, y + 2, 14, Colors.mix(theme.muted(), theme.text(), hover), false);
            int current = get.getAsInt() & 0xFFFFFF;
            boolean listed = false;
            for (int i = 0; i < COLORS.length; i++) {
                listed |= COLORS[i] == current;
                dot(canvas, theme, x + PAD + (int) Math.round(i * space(width)), y + 18, COLORS[i], COLORS[i] == current);
            }
            int own = x + PAD + (int) Math.round(COLORS.length * space(width));
            if (listed) {
                canvas.sprite(Sprite.DISC, own, y + 18, 10, 10, 0x38FFFFFF);
                canvas.fill(own + 3, y + 22, 4, 1, theme.text());
                canvas.fill(own + 4, y + 21, 1, 3, theme.text());
            } else {
                dot(canvas, theme, own, y + 18, current, true);
            }
            if (shown > 0.6) {
                bars(canvas, x + PAD, y + 34, width - PAD * 2, (shown - 0.6) / 0.4);
            }
        }

        private void bars(GuiCanvas canvas, int x, int y, int width, double fade) {
            int parts = 40;
            for (int i = 0; i < parts; i++) {
                int from = width * i / parts;
                int to = width * (i + 1) / parts;
                canvas.fill(x + from, y, to - from, 8, Colors.fade(color((i + 0.5) / parts, 0.42), fade));
                canvas.fill(x + from, y + 12, to - from, 8, Colors.fade(color(hue, (i + 0.5) / parts), fade));
            }
            knob(canvas, x + (int) Math.round(hue * width), y, fade);
            knob(canvas, x + (int) Math.round(shade * width), y + 12, fade);
        }

        private static void knob(GuiCanvas canvas, int x, int y, double fade) {
            canvas.panel(x - 3, y - 1, 6, 10, 2, Colors.fade(0xFF14181C, fade));
            canvas.panel(x - 2, y, 4, 8, 1, Colors.fade(Colors.WHITE, fade));
        }

        private static void dot(GuiCanvas canvas, MenuColors theme, int x, int y, int rgb, boolean selected) {
            if (selected) {
                canvas.panel(x - 2, y - 2, 14, 14, 7, theme.text());
                canvas.panel(x - 1, y - 1, 12, 12, 6, theme.surface());
            }
            canvas.panel(x, y, 10, 10, 5, 0xFF000000 | rgb);
        }

        /** hue goes around the colour wheel, shade from white over the full colour to black. */
        private static int color(double hue, double shade) {
            int full = 0xFF;
            for (int offset : new int[] {0, 4, 2}) {
                double wave = Math.clamp(Math.abs((hue * 6 + offset) % 6 - 3) - 1, 0, 1);
                full = full << 8 | (int) Math.round(255 * wave);
            }
            return shade < 0.5 ? Colors.mix(Colors.WHITE, full, shade * 2) : Colors.mix(full, 0xFF000000, shade * 2 - 1);
        }

        private int dotAt(double x, double y, int width) {
            int index = (int) Math.floor((x - PAD + 3) / space(width));
            return y >= 14 && y < 32 && index >= 0 && index <= COLORS.length ? index : -1;
        }

        @Override
        void press(double x, double y, int width) {
            int index = dotAt(x, y, width);
            bar = !open || y < 32 ? -1 : y < 44 ? 0 : 1;
            if (index == COLORS.length) {
                open = !open;
            } else if (index >= 0) {
                set.accept(get.getAsInt() & 0xFF000000 | COLORS[index]);
            }
            drag(x, width);
        }

        @Override
        void drag(double x, int width) {
            if (bar < 0) {
                return;
            }
            double at = Math.clamp((x - PAD) / (width - PAD * 2), 0, 1);
            if (bar == 0) {
                hue = at;
            } else {
                shade = at;
            }
            set.accept(get.getAsInt() & 0xFF000000 | color(hue, shade) & 0xFFFFFF);
        }

        @Override
        boolean reacts(double x, double y, int width) {
            return dotAt(x, y, width) >= 0 || open && y >= 32;
        }
    }

    /** Small buttons in a row that wrap to the next line. Each one can be on or off by itself. */
    static class Chips extends Setting {
        private static final int HEIGHT = 15;
        private static final int GAP = 3;

        record Chip(String name, BooleanSupplier on, Runnable press) {
            static Chip toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
                return new Chip(name, get, () -> set.accept(!get.getAsBoolean()));
            }
        }

        private record Place(int x, int y, int width) {
        }

        private final List<Chip> chips;
        private final double[] on;
        private final double[] over;

        Chips(String name, List<Chip> chips) {
            super(name);
            this.chips = chips;
            on = new double[chips.size()];
            over = new double[chips.size()];
        }

        /** One of several choices. */
        static <E extends Enum<E>> Chips of(String name, Class<E> type, Supplier<E> get, Consumer<E> set) {
            List<Chip> all = new ArrayList<>();
            for (E value : type.getEnumConstants()) {
                all.add(new Chip(label(value), () -> get.get() == value, () -> set.accept(value)));
            }
            return new Chips(name, all);
        }

        @Override
        List<String> items() {
            return chips.stream().map(Chip::name).toList();
        }

        private int head() {
            return name.isEmpty() ? 3 : 17;
        }

        private List<Place> places(int width) {
            GuiCanvas measure = new GuiCanvas(null);
            List<Place> all = new ArrayList<>();
            int x = 0;
            int y = head();
            for (Chip chip : chips) {
                int w = measure.textWidth(chip.name, false) + 12;
                if (x > 0 && x + w > width - PAD * 2 + 4) {
                    x = 0;
                    y += HEIGHT + GAP;
                }
                all.add(new Place(PAD - 2 + x, y, w));
                x += w + GAP;
            }
            return all;
        }

        @Override
        int height(int width) {
            return places(width).getLast().y + HEIGHT + 4;
        }

        @Override
        void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY,
                double seconds) {
            if (!name.isEmpty()) {
                canvas.line(name, x + PAD, y + 1, 14, width - PAD * 2, theme.muted(), false);
            }
            List<Place> places = places(width);
            int mouse = at(mouseX, mouseY, places);
            for (int i = 0; i < chips.size(); i++) {
                Place p = places.get(i);
                on[i] = ease(on[i], chips.get(i).on.getAsBoolean() ? 1 : 0, seconds * 1.2);
                over[i] = ease(over[i], i == mouse ? 1 : 0, seconds);
                int back = Colors.mix(Colors.mix(0x18FFFFFF, 0x34FFFFFF, over[i]), theme.accent(), on[i]);
                canvas.panel(x + p.x, y + p.y, p.width, HEIGHT, 6, back);
                canvas.textCentered(chips.get(i).name, x + p.x, y + p.y, p.width, HEIGHT,
                        Colors.mix(Colors.mix(theme.muted(), theme.text(), over[i]), theme.ink(), on[i]), false);
            }
        }

        private static int at(double x, double y, List<Place> places) {
            for (int i = 0; i < places.size(); i++) {
                Place p = places.get(i);
                if (x >= p.x && x < p.x + p.width && y >= p.y && y < p.y + HEIGHT) {
                    return i;
                }
            }
            return -1;
        }

        @Override
        void press(double x, double y, int width) {
            int index = at(x, y, places(width));
            if (index >= 0) {
                chips.get(index).press.run();
            }
        }

        @Override
        boolean reacts(double x, double y, int width) {
            return at(x, y, places(width)) >= 0;
        }
    }
}
