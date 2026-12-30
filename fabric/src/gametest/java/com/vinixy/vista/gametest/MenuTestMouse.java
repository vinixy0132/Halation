package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.fabric.MenuScreen;
import com.vinixy.vista.fabric.VistaClient;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;

/** Finds the parts of the open menu and uses them only by moving, clicking, dragging and scrolling the mouse. */
abstract class MenuTestMouse implements FabricClientGameTest {
    static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private static final int BLEND = 9;

    ClientGameTestContext context;

    /** The part between opening the menu in a new world and closing it. */
    abstract void use(VistaSettings s);

    @Override
    public final void runTest(ClientGameTestContext game) {
        context = game;
        VistaSettings s = VistaClient.settings();
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            context.getInput().pressKey(InputConstants.KEY_RSHIFT);
            context.waitForScreen(MenuScreen.class);
            use(s);
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitForScreen(null);
            VistaSettings saved = saved();
            check(saved.visuals.kill == s.visuals.kill && saved.pvp.lowFire == s.pvp.lowFire
                    && saved.tools.boxes == s.tools.boxes && saved.weapons.knife == s.weapons.knife
                    && saved.weapons.sword == s.weapons.sword, "closing did not save");
        }
    }

    // Finding things on the screen

    Object screen() {
        return context.computeOnClient(minecraft -> minecraft.gui.screen());
    }

    /** Asks a part of the menu that is not public, on the game's own thread. A name is a method or a field. */
    Object call(Object target, String name, Object... values) {
        return context.computeOnClient(minecraft -> ask(target, name, values));
    }

    static Object ask(Object target, String name, Object... values) {
        try {
            for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
                for (Method m : c.getDeclaredMethods()) {
                    if (m.getName().equals(name) && m.getParameterCount() == values.length) {
                        m.setAccessible(true);
                        return m.invoke(target, values);
                    }
                }
                for (Field f : c.getDeclaredFields()) {
                    if (f.getName().equals(name)) {
                        f.setAccessible(true);
                        return f.get(target);
                    }
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        throw new AssertionError("no " + name + " in " + target);
    }

    int[] box(Object box) {
        return Arrays.stream(new String[] {"x", "y", "width", "height"}).mapToInt(n -> (int) call(box, n)).toArray();
    }

    /** Every row of the open page with its place. */
    private List<Object[]> rows() {
        Object screen = screen();
        List<Object[]> all = new ArrayList<>();
        int[] body = box(call(screen, "body"));
        int y = body[1] - (int) Math.round((double) call(screen, "scroll"));
        for (Object setting : (List<?>) call(call(screen, "tab"), "body")) {
            int height = (int) call(setting, "height", body[2]);
            all.add(new Object[] {setting, new int[] {body[0], y, body[2], height}, true});
            y += height;
        }
        int[] panel = box(call(screen, "panel"));
        y = panel[1] + panel[3] - (int) call(screen, "footHeight");
        for (Object setting : (List<?>) call(call(screen, "tab"), "foot")) {
            int height = (int) call(setting, "height", panel[2]);
            all.add(new Object[] {setting, new int[] {panel[0], y, panel[2], height}, false});
            y += height;
        }
        return all;
    }

    private Object[] find(String name) {
        for (Object[] row : rows()) {
            if (name.equals(call(row[0], "name"))) {
                return row;
            }
        }
        throw new AssertionError("no " + name + " on this page");
    }

    /** Scrolls until some part of a row is comfortably in view, and says where the row is then. */
    int[] row(String name) {
        return row(name, 0, 30);
    }

    int[] row(String name, int from, int height) {
        Object[] row = find(name);
        if ((boolean) row[2]) {
            int[] body = box(call(screen(), "body"));
            int top = ((int[]) row[1])[1] + from;
            int down = top + height - body[1] - body[3] + 8;
            if (down > 0 || top < body[1]) {
                cursor(body[0] + 20, body[1] + 20);
                context.getInput().scroll(-(down > 0 ? down + 29 : top - body[1] - 29) / 30);
                context.waitTicks(BLEND);
                row = find(name);
            }
        }
        return (int[]) row[1];
    }

    // The menus that lie over the world

    /** Closes what is open and opens another menu. */
    void reopen(VistaSettings s, MenuStyle style, String name) {
        if (screen() != null) {
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitTicks(12);
        }
        check(screen() == null, "the menu did not close but shows " + screen());
        context.runOnClient(minecraft -> s.menu = style);
        context.getInput().pressKey(InputConstants.KEY_RSHIFT);
        context.waitTicks(20);
        check(screen().getClass().getSimpleName().equals("Menu" + name), "opened " + screen());
        List<?> missing = (List<?>) call(call(screen(), "features"), "missing");
        check(missing.isEmpty(), "not in the new menus: " + missing);
    }

    /** Clicks the place whose key reads like this. */
    void press(String key) {
        double[] at = spot(key);
        point(at[0], at[1]);
        context.waitTicks(2);
        context.getInput().pressMouse(LEFT);
        context.waitTicks(12);
    }

    /** The middle and the width of a place, which has to be in view. */
    double[] spot(String key) {
        Object screen = screen();
        for (Object place : ((List<?>) call(screen, "places")).reversed()) {
            Object k = call(place, "key");
            String name = k.getClass().isRecord() || k.getClass().getPackageName().startsWith("com.vinixy") ? name(k) : k.toString();
            if (name.equals(key)) {
                int top = (int) call(place, "top");
                int bottom = (int) call(place, "bottom");
                if (bottom - top > 3) {
                    int left = (int) call(place, "left");
                    int right = (int) call(place, "right");
                    return new double[] {(left + right) / 2.0, (top + bottom) / 2.0, right - left};
                }
            }
        }
        throw new AssertionError("no " + key + " in " + screen);
    }

    /** Whether a place is in view. */
    boolean there(String key) {
        try {
            spot(key);
            return true;
        } catch (AssertionError no) {
            return false;
        }
    }

    private static String name(Object key) {
        try {
            String type = key.getClass().getSimpleName();
            return type + ":" + ask(type.equals("Panel") ? ask(key, "group") : key, "name");
        } catch (AssertionError other) {
            return key.toString();
        }
    }

    void point(double x, double y) {
        double factor = (double) call(screen(), "factor");
        cursor(x * factor, y * factor);
    }

    void type(String text) {
        context.getInput().typeChars(text);
        context.waitTicks(8);
    }

    // Using the mouse

    /** Clicks one of several choices. */
    void chip(String row, String choice) {
        int[] at = row(row);
        Object chips = find(row)[0];
        List<?> all = (List<?>) call(chips, "chips");
        List<?> places = (List<?>) call(chips, "places", at[2]);
        for (int i = 0; i < all.size(); i++) {
            if (choice.equals(call(all.get(i), "name"))) {
                Object p = places.get(i);
                at = row(row, (int) call(p, "y"), 20);
                click(at[0] + (int) call(p, "x") + 6, at[1] + (int) call(p, "y") + 7);
                return;
            }
        }
        throw new AssertionError("no choice " + choice + " in " + row);
    }

    void cursor(double x, double y) {
        double scale = context.computeOnClient(minecraft -> (double) minecraft.getWindow().getGuiScale());
        context.getInput().setCursorPos(x * scale, y * scale);
    }

    void click(double x, double y) {
        cursor(x, y);
        context.waitTick();
        context.getInput().pressMouse(LEFT);
        context.waitTick();
    }

    void center(int[] box) {
        click(box[0] + box[2] / 2.0, box[1] + box[3] / 2.0);
    }

    void page(int index) {
        center(box(call(screen(), "rail", index)));
        context.waitTicks(2);
    }

    void tab(String name) {
        List<?> all = (List<?>) call(call(screen(), "page"), "tabs");
        for (int i = 0; i < all.size(); i++) {
            if (name.equals(call(all.get(i), "name"))) {
                tab(i);
                return;
            }
        }
        throw new AssertionError("no tab " + name);
    }

    void tab(int index) {
        center(box(((List<?>) call(screen(), "tabs")).get(index)));
        context.waitTicks(2);
    }

    void tile(String shelf, int index) {
        Object tiles = find(shelf)[0];
        int width = ((int[]) find(shelf)[1])[2];
        int columns = (int) call(tiles, "columns", width);
        int w = (int) call(tiles, "tileWidth", width) + 5;
        int h = (int) call(tiles, "tileHeight", width) + 5;
        int[] row = row(shelf, index / columns * h, h);
        click(row[0] + 9 + (index % columns + 0.5) * w, row[1] + 3 + (index / columns + 0.5) * h);
    }

    /** Clicks a tile that shows an item. */
    void itemTile(String shelf, int index) {
        Object tiles = find(shelf)[0];
        int width = ((int[]) find(shelf)[1])[2];
        int columns = 3;
        int tall = (int) call(tiles, "tall", width) + 5;
        int head = (int) call(tiles, "head", width);
        int[] row = row(shelf, head + index / columns * tall, tall);
        click(row[0] + 9 + (index % columns + 0.4) * (double) call(tiles, "step", width),
                row[1] + head + 3 + (index / columns + 0.5) * tall);
    }

    /** Drags a slider's knob from the middle to some part of its length. */
    void slide(String name, double part) {
        int[] row = row(name);
        cursor(row[0] + row[2] / 2.0, row[1] + 21);
        context.waitTick();
        context.getInput().holdMouse(LEFT);
        context.waitTick();
        cursor(row[0] + 9 + part * (row[2] - 18), row[1] + 40);
        context.waitTick();
        context.getInput().releaseMouse(LEFT);
        context.waitTick();
    }

    void picture(String name) {
        context.waitTicks(BLEND);
        context.takeScreenshot("menu-" + name);
    }

    static VistaSettings saved() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("vista.properties");
        try {
            return VistaSettings.load(file);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    static void check(boolean right, String problem) {
        if (!right) {
            throw new AssertionError(problem);
        }
    }
}
