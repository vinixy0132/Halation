package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.Colors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;

/** A short message in the corner that looks like the menu. A new one takes the place of the last. */
final class MenuNotice implements Toast {
    private static final int SHOWN = 7000;
    private static final int HEIGHT = 34;
    private static final int TEXT = 36;
    /** The message does not touch the edge of the window. */
    private static final int EDGE = 5;

    private String title;
    private String text;
    private int width;
    private long since = -1;
    private Visibility visibility = Visibility.SHOW;

    private MenuNotice() {
    }

    static void show(ToastManager manager, String title, String text) {
        MenuNotice shown = manager.getToast(MenuNotice.class, NO_TOKEN);
        MenuNotice notice = shown == null ? new MenuNotice() : shown;
        notice.say(title, text);
        if (shown == null) {
            manager.addToast(notice);
        }
    }

    private void say(String title, String text) {
        this.title = title;
        this.text = text;
        GuiCanvas measure = new GuiCanvas(null);
        width = TEXT + Math.max(measure.textWidth(title, true), measure.textWidth(text, false)) + 11 + EDGE;
        since = -1;
    }

    @Override
    public Visibility getWantedVisibility() {
        return visibility;
    }

    @Override
    public void update(ToastManager manager, long time) {
        since = since < 0 ? time : since;
        visibility = time - since < SHOWN * manager.getNotificationDisplayTimeMultiplier() ? Visibility.SHOW : Visibility.HIDE;
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return HEIGHT + EDGE;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long time) {
        GuiCanvas canvas = new GuiCanvas(graphics);
        Brand brand = VistaClient.settings().brand;
        MenuColors colors = new MenuColors(brand);
        int wide = width - EDGE;
        canvas.panel(0, EDGE, wide, HEIGHT, 8, Colors.mix(colors.surface(), colors.accent(), 0.55));
        canvas.panel(1, EDGE + 1, wide - 2, HEIGHT - 2, 7, colors.surface());
        canvas.mascot(brand, 18, EDGE + HEIGHT / 2, 24, Colors.WHITE);
        canvas.textMiddle(title, TEXT, EDGE + 6, 11, colors.text(), true);
        canvas.textMiddle(text, TEXT, EDGE + 17, 11, colors.muted(), false);
    }
}
