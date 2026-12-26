package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;

/** Uses the drop-down panels and the window with mouse and keys, and changes between the menus. */
public final class MenuTestWays extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        context.runOnClient(minecraft -> WorldTheme.GOLDEN_HOUR.apply(s));
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(4));
        context.waitTicks(20);
        reopen(s, MenuStyle.PANELS, "Panels");
        panels(s);
        reopen(s, MenuStyle.WINDOW, "Window");
        window(s);
        choose(s);
        context.runOnClient(minecraft -> s.menu = MenuStyle.PANELS);
        context.getInput().pressKey(InputConstants.KEY_RSHIFT);
        context.waitTicks(4);
    }

    private void panels(VistaSettings s) {
        picture("panels");
        press("Wear/Head");
        context.waitTicks(20);
        picture("panels-head");
        boolean before = s.tools.fullbright;
        press("World/Fullbright/switch");
        check(s.tools.fullbright != before, "the switch did nothing");
        press("World/Fullbright/switch");
        press("Wear/Head");
        press("Fight/Low fire");
        picture("panels-fire");
        // Drags the first panel away.
        double[] head = spot("Panel:World");
        point(head[0], head[1]);
        context.waitTicks(2);
        context.getInput().holdMouse(LEFT);
        context.waitTick();
        point(head[0] + 60, head[1] + 90);
        context.waitTicks(2);
        point(head[0] + 160, head[1] + 110);
        context.waitTicks(2);
        context.getInput().releaseMouse(LEFT);
        context.waitTicks(4);
        picture("panels-dragged");
        check(s.panels.contains("World:") && !s.panels.startsWith("World:-1"), "the panel is not kept: " + s.panels);
        press("tidy");
        check(s.panels.startsWith("World:-1"), "the panel did not go back: " + s.panels);
        type("fire");
        picture("panels-search");
        press("clear");
        // Items inside a feature are found too, and a click on a headline does nothing during a search.
        type("katana");
        spot("Wear/Wings");
        picture("panels-item");
        String folded = s.panels;
        press("Panel:Wear");
        check(s.panels.equals(folded), "a click during a search folded a panel: " + s.panels);
        press("clear");
        type("qqq");
        picture("panels-nothing");
        press("clear");
        // The figure belongs to an open row, also when that was opened before the menu was closed.
        press("Wear/Head");
        reopen(s, MenuStyle.PANELS, "Panels");
        context.waitTicks(20);
        spot("figure");
        press("Wear/Head");
        context.waitTicks(20);
        check(!there("figure"), "the figure stayed after folding");
        press("Panel:World");
        check(s.panels.startsWith("World:-1:-1:folded") || s.panels.startsWith("World:-1:") && s.panels.contains(":folded"), "not folded: " + s.panels);
        press("Panel:World");
    }

    private void window(VistaSettings s) {
        picture("window");
        press("Group:Fight");
        picture("window-fight");
        boolean before = s.tools.steadyHand;
        type("steady");
        picture("window-search");
        press("Feature:Steady hand");
        check(s.tools.steadyHand != before, "the card did nothing");
        // A new search starts at its first card.
        press("Group:Fight");
        double[] card = spot("Feature:Low shield");
        point(card[0], card[1]);
        context.getInput().scroll(-9);
        context.waitTicks(20);
        type("e");
        check((double) call(call(screen(), "cards"), "at") == 0, "the search starts further down");
        press("clear");
        press("Group:Weapons");
        press("Feature:Skins");
        spot("Chips:Weapon");
        picture("window-skins");
        press("back");
        press("Group:Wear");
        press("Feature:Wings");
        context.waitTicks(20);
        picture("window-wings");
        press("back");
        press("Group:Weapons");
        press("Feature:Knife");
        context.waitTicks(30);
        picture("window-knife");
        press("back");
        press("Group:Screen");
        picture("window-screen");
        press("Group:World");
        press("Feature:Menu");
        picture("window-menu");
        press("back");
    }

    /** Clicks another menu in the settings of the window. */
    private void choose(VistaSettings s) {
        press("Group:World");
        press("Feature:Menu");
        double[] tiles = spot("MenuChoice:Menu style");
        point(tiles[0] + (tiles[2]) * 0.38, tiles[1] + 4);
        context.waitTicks(4);
        context.getInput().pressMouse(LEFT);
        context.waitTicks(25);
        check(s.menu == MenuStyle.DRAWER, "chose " + s.menu);
        check(screen().getClass().getSimpleName().equals("MenuDrawer"), "the choice opened " + screen());
        picture("chosen");
        spot("World/Menu");
        // And back to the first menu, which then shows the same page.
        tiles = spot("MenuChoice:Menu style");
        point(tiles[0] - tiles[2] * 0.25, tiles[1] - 20);
        context.waitTicks(4);
        context.getInput().pressMouse(LEFT);
        context.waitTicks(25);
        check(s.menu == MenuStyle.STAGE && screen().getClass().getSimpleName().equals("MenuScreen"), "chose " + s.menu);
        picture("showcase");
    }
}
