package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.MenuStyle;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** A small drawing of each menu. Picking one changes to it at once. */
final class MenuChoice extends Setting {
    static final String NAME = "Menu style";
    private static final MenuStyle[] ALL = MenuStyle.values();
    private static final int GAP = 6;
    private static final int FOOT = 14;

    private final double[] over = new double[ALL.length];
    private final double[] chosen = new double[ALL.length];

    MenuChoice() {
        super(NAME);
    }

    @Override
    List<String> items() {
        return Arrays.stream(ALL).map(m -> m.title).toList();
    }

    /** The menu the player has chosen. */
    static Screen open() {
        return switch (VistaClient.settings().menu) {
            case STAGE -> new MenuScreen();
            case PANELS -> new MenuPanels();
            case WINDOW -> new MenuWindow();
            case DRAWER -> new MenuDrawer();
        };
    }

    /** The same, showing the place where the menu can be changed again. */
    private static Screen choosing() {
        Screen screen = open();
        if (screen instanceof MenuBase menu) {
            menu.reveal("World", "Menu");
            return screen;
        }
        return MenuScreen.choosing();
    }

    private static int columns(int width) {
        return width >= 300 ? 4 : 2;
    }

    private static int wide(int width) {
        return (width - PAD * 2 + GAP) / columns(width) - GAP;
    }

    private static int tall(int width) {
        return Math.round(wide(width) * 0.58F) + FOOT;
    }

    private static int head(int width) {
        int most = 0;
        for (MenuStyle style : ALL) {
            most = Math.max(most, new Note(style.hint).height(width));
        }
        return most;
    }

    @Override
    int height(int width) {
        return head(width) + (tall(width) + GAP) * ALL.length / columns(width) + 4;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
        int mouse = at(mouseX, mouseY, width);
        MenuStyle now = VistaClient.settings().menu;
        new Note((mouse < 0 ? now : ALL[mouse]).hint).draw(canvas, theme, x, y, width, 0, 0, seconds);
        for (int i = 0; i < ALL.length; i++) {
            over[i] = ease(over[i], i == mouse ? 1 : 0, seconds);
            chosen[i] = ease(chosen[i], ALL[i] == now ? 1 : 0, seconds * 1.2);
            int left = x + PAD + i % columns(width) * (wide(width) + GAP);
            int top = y + head(width) + 3 + i / columns(width) * (tall(width) + GAP) - (int) Math.round(over[i] * 1.4);
            tile(canvas, theme, i, left, top, wide(width), tall(width));
        }
    }

    private void tile(GuiCanvas canvas, MenuColors theme, int i, int x, int y, int w, int h) {
        canvas.glow(x + w / 2, y + h / 2, w * 0.7, h * 0.8, Colors.fade(theme.accent(), 0.35 * chosen[i]));
        canvas.panel(x - 1, y - 1, w + 2, h + 2, 7,
                Colors.mix(Colors.mix(0x26FFFFFF, 0x70FFFFFF, over[i]), theme.accent(), chosen[i]));
        canvas.panel(x, y, w, h, 6, Colors.mix(theme.ground(), theme.glow(), 0.3 + 0.2 * over[i]));
        int high = h - FOOT;
        int light = Colors.mix(theme.muted(), theme.accent(), 0.5);
        int dark = Colors.mix(theme.surface(), theme.ground(), 0.3);
        int bright = theme.accent();
        double u = w / 60.0;
        switch (ALL[i]) {
            case STAGE -> {
                for (int k = 0; k < 4; k++) {
                    part(canvas, x, y, u, 3, 5 + k * 5, 9, 3, k == 1 ? bright : light);
                }
                part(canvas, x, y, u, 20, 7, 5, 5, light);
                part(canvas, x, y, u, 18, 13, 9, 9, light);
                part(canvas, x, y, u, 15, 25, 15, 2, bright);
                part(canvas, x, y, u, 35, 3, 22, 28, dark);
                for (int k = 0; k < 6; k++) {
                    part(canvas, x, y, u, 37 + k % 3 * 6.4, 6 + k / 3 * 8, 5, 6.5, k == 1 ? bright : light);
                }
            }
            case PANELS -> {
                double[] tall = {20, 26, 15, 22};
                for (int k = 0; k < 4; k++) {
                    part(canvas, x, y, u, 3 + k * 14, 3, 12, tall[k], dark);
                    part(canvas, x, y, u, 3 + k * 14, 3, 12, 4, bright);
                    for (int r = 0; r < (tall[k] - 6) / 5; r++) {
                        part(canvas, x, y, u, 5 + k * 14, 9 + r * 4.6, 8, 1.6, light);
                    }
                }
            }
            case WINDOW -> {
                part(canvas, x, y, u, 8, 4, 44, 26, dark);
                for (int k = 0; k < 4; k++) {
                    part(canvas, x, y, u, 10, 8 + k * 5, 7, 3, k == 2 ? bright : light);
                }
                for (int k = 0; k < 6; k++) {
                    part(canvas, x, y, u, 20 + k % 3 * 10.4, 8 + k / 3 * 10, 9, 8.6, k % 2 == 0 ? bright : light);
                }
            }
            case DRAWER -> {
                part(canvas, x, y, u, 40, 0, 20, high / u, dark);
                for (int k = 0; k < 5; k++) {
                    part(canvas, x, y, u, 42, 5 + k * 5.2, 16, 3.6, k == 2 ? bright : light);
                }
            }
        }
        canvas.line(ALL[i].title, x + (w - Math.min(w - 8, canvas.textWidth(ALL[i].title, true))) / 2.0, y + high - 1, FOOT, w - 8,
                Colors.mix(theme.muted(), theme.text(), Math.max(over[i], chosen[i])), true);
    }

    private static void part(GuiCanvas canvas, int x, int y, double unit, double left, double top, double w, double h, int argb) {
        int x0 = x + (int) Math.round(left * unit);
        int y0 = y + (int) Math.round(top * unit);
        canvas.panel(x0, y0, Math.max(1, x + (int) Math.round((left + w) * unit) - x0),
                Math.max(1, y + (int) Math.round((top + h) * unit) - y0), 2, argb);
    }

    private static int at(double x, double y, int width) {
        int column = (int) Math.floor((x - PAD) / (wide(width) + GAP));
        int row = (int) Math.floor((y - head(width) - 3) / (tall(width) + GAP));
        int index = row * columns(width) + column;
        return x < PAD || column >= columns(width) || row < 0 || index >= ALL.length ? -1 : index;
    }

    @Override
    void press(double x, double y, int width) {
        int index = at(x, y, width);
        if (index >= 0 && ALL[index] != VistaClient.settings().menu) {
            VistaClient.settings().menu = ALL[index];
            Minecraft.getInstance().gui.setScreen(choosing());
        }
    }

    @Override
    boolean reacts(double x, double y, int width) {
        return at(x, y, width) >= 0;
    }
}
