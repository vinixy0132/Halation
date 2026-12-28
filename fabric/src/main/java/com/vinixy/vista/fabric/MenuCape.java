package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.OwnCape;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;

/** The player's own picture for a cape, and the button that finds another one. */
final class MenuCape extends Setting {
    private static final int HEIGHT = 36;
    private static final int WIDE = 46;

    private double over;

    MenuCape() {
        super("My picture");
    }

    private static String about() {
        OwnCape own = VistaClient.settings().ownCape;
        return OwnCapes.busy() ? "Reading the picture" : !OwnCapes.trouble().isEmpty() ? OwnCapes.trouble()
                : own.file.isEmpty() ? "Choose one or drop it here" : own.file;
    }

    /** Wears the picture there is, or asks for one. */
    static void wear() {
        VistaSettings s = VistaClient.settings();
        if (s.ownCape.file.isEmpty()) {
            OwnCapes.choose();
        } else {
            TryOn.wear(Visuals.Cape.MY_PICTURE, (v, e) -> v.cape = e);
        }
    }

    @Override
    int height(int width) {
        return HEIGHT;
    }

    @Override
    void draw(GuiCanvas canvas, MenuColors theme, int x, int y, int width, double mouseX, double mouseY, double seconds) {
        boolean active = reacts(mouseX, mouseY, width);
        over = ease(over, active ? 1 : 0, seconds);
        int left = x + PAD;
        int wide = width - PAD * 2;
        canvas.panel(left - 1, y + 1, wide + 2, HEIGHT - 4, 7, Colors.mix(0x14FFFFFF, 0x50FFFFFF, over));
        canvas.panel(left, y + 2, wide, HEIGHT - 6, 6, Colors.mix(theme.surface(), Colors.WHITE, 0.05 + 0.04 * over));
        int room = wide - 14 - WIDE - 5;
        canvas.scaled(name, left + 7, y + 14, 1, theme.text(), true);
        MenuUpdate.fitted(canvas, about(), left + 7, y + 26, room, theme.muted(), false);
        int at = left + wide - WIDE - 6;
        String word = VistaClient.settings().ownCape.file.isEmpty() ? "Choose" : "Change";
        double lit = over * 0.85;
        canvas.panel(at, y + 10, WIDE, 14, 5, Colors.mix(0x24FFFFFF, theme.accent(), lit));
        canvas.scaled(word, at + (WIDE - canvas.textWidth(word, true)) / 2.0, y + 20, 1, Colors.mix(theme.text(), theme.ink(), lit),
                true);
    }

    @Override
    void press(double x, double y, int width) {
        if (reacts(x, y, width)) {
            OwnCapes.choose();
        }
    }

    @Override
    boolean reacts(double x, double y, int width) {
        return x >= PAD && x < width - PAD && y >= 2 && y < HEIGHT - 4;
    }
}
