package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.GameView;
import com.vinixy.vista.core.HudElement;
import com.vinixy.vista.core.VistaSettings;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Drag to move an element, right-click to turn it on or off. Edges snap to each other unless Shift is held. */
public final class HudEditorScreen extends Screen {
    static final List<ItemStack> GEAR = List.of(new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
            new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS));
    /** Distance to the edge of the screen that looks tidy, and how close a line has to be to catch an element. */
    private final MenuColors colors = new MenuColors(VistaClient.settings().brand);
    private static final int MARGIN = 5;
    private static final int CATCH = 3;

    private final GameView sample = GameView.sample(VistaClient.settings().pvp);
    private final Screen parent;
    private HudElement dragged;
    private int grabX;
    private int grabY;
    /** Where a guide is shown while dragging, or -1. */
    private int guideX = -1;
    private int guideY = -1;
    private double shown;
    private double helping;
    private int helpY;
    private long lastNanos = System.nanoTime();

    /** A line that caught the element and how far the element has to move to touch it. */
    private record Snap(int line, int shift) {
    }

    public HudEditorScreen(Screen parent) {
        super(Component.literal("Move HUD"));
        this.parent = parent;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // Without blur, so the HUD can be placed around what is really there.
        graphics.fillGradient(0, 0, width, height, 0x50000000, 0x68000000);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        long now = System.nanoTime();
        double seconds = Math.min(0.1, (now - lastNanos) / 1e9);
        shown = Setting.ease(shown, 1, seconds * 0.6);
        // Out of the way while something is being moved.
        helping = dragged == null ? Setting.ease(helping, 1, seconds * 0.5) : Setting.ease(helping, 0, seconds * 2);
        lastNanos = now;
        VistaSettings s = VistaClient.settings();
        GuiCanvas canvas = new GuiCanvas(graphics, GEAR);
        lines(canvas, s.brand.accent);
        HudElement hovered = dragged != null ? dragged : at(mouseX, mouseY);
        hint(canvas, s, hovered);
        for (HudElement e : s.elements) {
            HudElement.Size size = e.size(canvas, sample);
            int x = e.left(width, size.width());
            int y = e.top(height, size.height());
            if (e == hovered) {
                canvas.panel(x - 2, y - 2, size.width() + 4, size.height() + 4, 6, s.brand.accent);
                canvas.panel(x - 1, y - 1, size.width() + 2, size.height() + 2, 5, colors.surface());
            }
            e.draw(canvas, sample, s.theme, x, y);
            if (!e.enabled) {
                canvas.panel(x, y, size.width(), size.height(), 5, 0xA8101214);
                canvas.icon(MenuIcon.NONE, x + size.width() / 2 - 5, y + size.height() / 2 - 5, 10, 0xFFB8BEC4);
            }
        }
        if (hovered != null) {
            graphics.requestCursor(CursorTypes.RESIZE_ALL);
        }
    }

    /** The middle of the screen as quiet lines, and the line that has just caught an element as a bright one. */
    private void lines(GuiCanvas canvas, int accent) {
        double fade = dragged == null ? 0.05 : 0.16;
        canvas.fill(width / 2, 0, 1, height, Colors.fade(Colors.WHITE, fade * shown));
        canvas.fill(0, height / 2, width, 1, Colors.fade(Colors.WHITE, fade * shown));
        if (dragged != null && guideX >= 0) {
            canvas.fill(Math.min(guideX, width - 1), 0, 1, height, accent);
        }
        if (dragged != null && guideY >= 0) {
            canvas.fill(0, Math.min(guideY, height - 1), width, 1, accent);
        }
    }

    private void hint(GuiCanvas canvas, VistaSettings s, HudElement hovered) {
        String title = hovered == null ? "Move your HUD" : hovered.title + (hovered.enabled ? "" : " (off)");
        String first = "Drag to move  ·  Right-click for on or off";
        int wide = Math.max(canvas.textWidth(first, false), canvas.textWidth(title, true)) + 24;
        int x = (width - wide) / 2;
        int high = 42;
        if (dragged == null) {
            helpY = free(x, wide, high);
        }
        int y = helpY;
        canvas.panel(x - 1, y - 1, wide + 2, high + 2, 9, Colors.fade(s.brand.accent, 0.5 * helping));
        canvas.panel(x, y, wide, high, 8, Colors.fade(colors.surface(), helping));
        canvas.textCentered(title, x, y + 4, wide, 12, Colors.fade(s.brand.accent, helping), true);
        canvas.textCentered(first, x, y + 16, wide, 12, Colors.fade(s.brand.text, helping), false);
        canvas.textCentered("Shift for no snapping  ·  Esc when done", x, y + 27, wide, 12,
                Colors.fade(s.brand.text, helping), false);
    }

    /** The place for the help that covers no element and is closest to the middle of the screen. */
    private int free(int x, int wide, int high) {
        int middle = (height - high) / 2;
        for (int away = 0; away < middle - 4; away += 4) {
            for (int y : new int[] {middle - away, middle + away}) {
                boolean covers = false;
                for (HudElement e : VistaClient.settings().elements) {
                    HudElement.Size size = size(e);
                    int left = e.left(width, size.width());
                    int top = e.top(height, size.height());
                    covers |= left < x + wide + 4 && left + size.width() > x - 4 && top < y + high + 4
                            && top + size.height() > y - 4;
                }
                if (!covers) {
                    return y;
                }
            }
        }
        return middle;
    }

    /** The last element is drawn on top, so it is also the first one to be picked. */
    private HudElement at(double x, double y) {
        for (HudElement e : VistaClient.settings().elements.reversed()) {
            HudElement.Size size = size(e);
            int left = e.left(width, size.width());
            int top = e.top(height, size.height());
            if (x >= left && x < left + size.width() && y >= top && y < top + size.height()) {
                return e;
            }
        }
        return null;
    }

    private HudElement.Size size(HudElement element) {
        return element.size(new GuiCanvas(null), sample);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        HudElement e = at(event.x(), event.y());
        if (e == null) {
            return super.mouseClicked(event, doubleClick);
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            e.enabled = !e.enabled;
        } else if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            HudElement.Size size = size(e);
            dragged = e;
            guideX = -1;
            guideY = -1;
            grabX = (int) event.x() - e.left(width, size.width());
            grabY = (int) event.y() - e.top(height, size.height());
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragged == null) {
            return super.mouseDragged(event, dx, dy);
        }
        HudElement.Size size = size(dragged);
        int x = (int) event.x() - grabX;
        int y = (int) event.y() - grabY;
        // The event only knows the keys from when the button went down.
        boolean free = minecraft.hasShiftDown();
        Snap across = free ? null : snap(x, size.width(), width, true);
        Snap down = free ? null : snap(y, size.height(), height, false);
        guideX = across == null ? -1 : across.line;
        guideY = down == null ? -1 : down.line;
        dragged.moveTo(x + (across == null ? 0 : across.shift), y + (down == null ? 0 : down.shift), size, width, height);
        return true;
    }

    /** The closest line for one direction: the screen's margins and middle, and the edges of the other elements. */
    private Snap snap(int from, int length, int screen, boolean across) {
        Snap best = closer(null, MARGIN, from);
        best = closer(best, screen - MARGIN, from + length);
        best = closer(best, screen / 2, from + length / 2);
        for (HudElement e : VistaClient.settings().elements) {
            HudElement.Size size = size(e);
            if (e == dragged || !e.enabled || size.width() == 0) {
                continue;
            }
            int start = across ? e.left(width, size.width()) : e.top(height, size.height());
            int end = start + (across ? size.width() : size.height());
            best = closer(best, start, from);
            best = closer(best, end, from + length);
            // Next to each other with the same gap that the elements have from the start.
            best = closer(best, end + 3, from);
            best = closer(best, start - 3, from + length);
        }
        return best;
    }

    private static Snap closer(Snap best, int line, int edge) {
        int shift = line - edge;
        return Math.abs(shift) <= CATCH && (best == null || Math.abs(shift) < Math.abs(best.shift)) ? new Snap(line, shift)
                : best;
    }

    /** The arrow keys move the element under the mouse by one pixel. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        int dx = event.key() == InputConstants.KEY_LEFT ? -1 : event.key() == InputConstants.KEY_RIGHT ? 1 : 0;
        int dy = event.key() == InputConstants.KEY_UP ? -1 : event.key() == InputConstants.KEY_DOWN ? 1 : 0;
        double scale = minecraft.getWindow().getGuiScale();
        HudElement e = at(minecraft.mouseHandler.xpos() / scale, minecraft.mouseHandler.ypos() / scale);
        if (dx == 0 && dy == 0 || e == null) {
            return super.keyPressed(event);
        }
        HudElement.Size size = size(e);
        e.moveTo(e.left(width, size.width()) + dx, e.top(height, size.height()) + dy, size, width, height);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragged = null;
        return super.mouseReleased(event);
    }

    @Override
    public void removed() {
        VistaClient.save();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
