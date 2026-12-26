package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.Colors;
import java.util.Arrays;
import java.util.List;
import net.minecraft.resources.Identifier;

/** One tile for each of the client's own names, side by side. */
final class MenuLooks extends Setting {
    private static final int GAP = 4;
    private static final int FOOT = 13;
    private static final Brand[] ALL = Brand.values();

    private final double[] over = new double[ALL.length];
    private final double[] chosen = new double[ALL.length];

    MenuLooks() {
        super("Look");
    }

    @Override
    List<String> items() {
        return Arrays.stream(ALL).map(b -> b.title).toList();
    }

    /** All in one row, unless they would get too narrow for that. */
    private static int columns(int width) {
        return width < 146 ? 3 : ALL.length;
    }

    private static double step(int width) {
        return (width - PAD * 2 + GAP) / (double) columns(width);
    }

    private static int tall(int width) {
        return room(width) + FOOT + 8;
    }

    /** Wide tiles would only make the row high, so they stop growing at some point. */
    private static int room(int width) {
        return Math.min((int) step(width) - GAP - 4, 44);
    }

    @Override
    int height(int width) {
        return (ALL.length + columns(width) - 1) / columns(width) * tall(width) + 4;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
        int mouse = at(mouseX, mouseY, width);
        for (int i = 0; i < ALL.length; i++) {
            over[i] = ease(over[i], i == mouse ? 1 : 0, seconds);
            chosen[i] = ease(chosen[i], ALL[i] == VistaClient.settings().brand ? 1 : 0, seconds * 1.2);
            int column = i % columns(width);
            int left = x + PAD + (int) Math.round(column * step(width));
            int right = x + PAD + (int) Math.round((column + 1) * step(width)) - GAP;
            tile(canvas, i, left, y + 4 + i / columns(width) * tall(width) - (int) Math.round(over[i] * 1.4), right - left, room(width) + FOOT + 2);
        }
    }

    private void tile(GuiCanvas canvas, int i, int x, int y, int w, int h) {
        Brand b = ALL[i];
        canvas.glow(x + w / 2, y + h / 2, w * 0.8, h * 0.8, Colors.fade(b.accent, 0.4 * chosen[i]));
        int rim = Colors.mix(Colors.mix(0x26FFFFFF, 0x70FFFFFF, over[i]), b.accent, chosen[i]);
        canvas.panel(x - 1, y - 1, w + 2, h + 2, 7, rim);
        canvas.panel(x, y, w, h, 6, b.surface);
        int scale = canvas.pixels;
        Identifier back = Pictures.get(List.of("look", b, w, h, scale), w * scale, h * scale, true,
                () -> MenuArt.look(b, w * scale, h * scale, 6 * scale));
        if (back != null) {
            canvas.picture(back, x, y, w, h, Colors.WHITE);
        }
        int room = h - FOOT;
        canvas.mascot(b, x + w / 2, y + room / 2 + 1, room - 4, Colors.WHITE);
        double size = 1;
        for (Brand each : ALL) {
            size = Math.min(size, (w - 3.0) / canvas.textWidth(each.title, true));
        }
        canvas.scaled(b.title, x + (w - canvas.textWidth(b.title, true) * size) / 2, y + h - 4, size,
                Colors.mix(Colors.fade(b.text, 0.75), b.text, Math.max(over[i], chosen[i])), true);
    }

    private static int at(double x, double y, int width) {
        int column = (int) Math.floor((x - PAD) / step(width));
        int index = (int) Math.floor((y - 3) / tall(width)) * columns(width) + column;
        return x < PAD || y < 3 || column >= columns(width) || index >= ALL.length ? -1 : index;
    }

    @Override
    void press(double x, double y, int width) {
        int index = at(x, y, width);
        if (index >= 0) {
            ALL[index].apply(VistaClient.settings());
            VistaClient.save();
        }
    }

    @Override
    boolean reacts(double x, double y, int width) {
        return at(x, y, width) >= 0;
    }
}
