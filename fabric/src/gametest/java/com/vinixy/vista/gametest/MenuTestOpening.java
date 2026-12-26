package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Watches the small picture of the game while it opens: it has to be complete from the start. */
public final class MenuTestOpening extends MenuTestMouse {
    private static final int WEAPONS = 4;
    private static final int VIEW = 9;

    @Override
    void use(VistaSettings s) {
        context.runOnClient(minecraft -> {
            WorldTheme.VANILLA.apply(s);
            s.weapons.knife = Knife.BUTTERFLY;
        });
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(4));
        context.waitTicks(40);
        open(VIEW, "view");
        open(WEAPONS, "weapons");
        // The same box on a page of the window.
        reopen(s, MenuStyle.WINDOW, "Window");
        press("Group:World");
        point(spot("Feature:Block outline")[0], spot("Feature:Block outline")[1]);
        context.waitTick();
        context.getInput().pressMouse(LEFT);
        watch("window");
        // On an inner page Escape goes back first, and only then closes the menu.
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(5);
    }

    private void open(int page, String name) {
        center(box(call(screen(), "rail", page)));
        watch(name);
    }

    private void watch(String name) {
        for (int i = 1; i <= 4; i++) {
            context.waitTick();
            context.takeScreenshot("menu-opening-" + name + "-" + i);
        }
        context.waitTicks(40);
        picture("opened-" + name);
        Set<Object> sizes = context.computeOnClient(minecraft -> sizes());
        // One for the first menu and one for the window.
        check(sizes.size() <= 2, name + " painted the landscape or a knife in " + sizes.size() + " sizes: " + sizes);
    }

    /** Every size in which a landscape or a moment of an inspect was painted for the box. */
    private static Set<Object> sizes() {
        Set<Object> all = new HashSet<>();
        try {
            Field entries = Class.forName("com.vinixy.vista.fabric.Pictures").getDeclaredField("ENTRIES");
            entries.setAccessible(true);
            for (Object key : ((Map<?, ?>) entries.get(null)).keySet()) {
                if (key instanceof List<?> parts && parts.contains("plain")) {
                    all.add("landscape " + parts.get(3) + " x " + parts.get(4));
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        return all;
    }
}
