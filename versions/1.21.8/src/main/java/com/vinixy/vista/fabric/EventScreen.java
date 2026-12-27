package com.vinixy.vista.fabric;

import net.minecraft.Util;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A menu that hears about clicks and keys the way menus do since 1.21.9. */
public abstract class EventScreen extends Screen {
    private static final long TWICE_MILLIS = 250;

    private long lastClick;
    private int lastButton = -1;

    protected EventScreen(Component title) {
        super(title);
    }

    @Override
    public final boolean mouseClicked(double x, double y, int button) {
        long now = Util.getMillis();
        boolean twice = button == lastButton && now - lastClick < TWICE_MILLIS;
        lastClick = now;
        lastButton = button;
        return mouseClicked(new MouseButtonEvent(x, y, button), twice);
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        return super.mouseClicked(event.x(), event.y(), event.button());
    }

    @Override
    public final boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return mouseDragged(new MouseButtonEvent(x, y, button), dx, dy);
    }

    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return super.mouseDragged(event.x(), event.y(), event.button(), dx, dy);
    }

    @Override
    public final boolean mouseReleased(double x, double y, int button) {
        return mouseReleased(new MouseButtonEvent(x, y, button));
    }

    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(event.x(), event.y(), event.button());
    }

    @Override
    public final boolean keyPressed(int key, int scancode, int modifiers) {
        return keyPressed(new KeyEvent(key, scancode, modifiers));
    }

    public boolean keyPressed(KeyEvent event) {
        return super.keyPressed(event.key(), event.scancode(), event.modifiers());
    }

    @Override
    public final boolean keyReleased(int key, int scancode, int modifiers) {
        return keyReleased(new KeyEvent(key, scancode, modifiers));
    }

    public boolean keyReleased(KeyEvent event) {
        return super.keyReleased(event.key(), event.scancode(), event.modifiers());
    }

    @Override
    public final boolean charTyped(char typed, int modifiers) {
        return charTyped(new CharacterEvent(typed));
    }

    public boolean charTyped(CharacterEvent event) {
        return false;
    }
}
