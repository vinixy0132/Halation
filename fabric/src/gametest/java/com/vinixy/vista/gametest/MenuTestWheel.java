package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.Quick;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldTheme;

/** The side drawer, the quick wheel, and every menu in the smallest window. */
public final class MenuTestWheel extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        context.runOnClient(minecraft -> WorldTheme.GOLDEN_HOUR.apply(s));
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(4));
        context.waitTicks(20);
        reopen(s, MenuStyle.DRAWER, "Drawer");
        drawer(s);
        wheel(s);
        small(s);
        context.runOnClient(minecraft -> s.menu = MenuStyle.PANELS);
        context.getInput().pressKey(InputConstants.KEY_RSHIFT);
        context.waitTicks(4);
    }

    private void drawer(VistaSettings s) {
        picture("drawer");
        press("World/Theme");
        context.waitTicks(20);
        picture("drawer-theme");
        press("World");
        press("Wear");
        press("Wear/Cape");
        context.waitTicks(20);
        picture("drawer-cape");
        press("Wear/Cape");
        press("Wear");
        press("Fight");
        context.runOnClient(minecraft -> {
            s.pvp.popSize = 1;
            s.pvp.heldTotem = 1;
        });
        press("Fight/Small totem/switch");
        check(s.pvp.popSize == 0.4, "the totem is " + s.pvp.popSize);
        press("close");
        context.waitTicks(10);
        check(screen() == null, "the drawer is still open");
    }

    private void wheel(VistaSettings s) {
        boolean before = s.tools.fullbright;
        context.getInput().holdKey(InputConstants.KEY_Z);
        context.waitTicks(12);
        double wide = (int) call(screen(), "wide");
        double high = (int) call(screen(), "high");
        check(screen() != null && screen().getClass().getSimpleName().equals("QuickWheel"), "no wheel but " + screen());
        point(wide / 2 + 60, high / 2 - 60);
        context.waitTicks(4);
        picture("wheel");
        context.getInput().releaseKey(InputConstants.KEY_Z);
        context.waitTicks(4);
        check(screen() == null, "the wheel stayed open");
        check(s.tools.fullbright != before, "the wheel did nothing");
        context.runOnClient(minecraft -> s.tools.fullbright = before);
        // A favourite with many choices is turned with the mouse wheel.
        Visuals.Cape cape = s.visuals.cape;
        context.getInput().holdKey(InputConstants.KEY_Z);
        context.waitTicks(12);
        point(wide / 2 + 60, high / 2 + 60);
        context.waitTicks(4);
        context.getInput().scroll(-1);
        context.waitTicks(2);
        context.getInput().scroll(-1);
        picture("wheel-cape");
        context.getInput().releaseKey(InputConstants.KEY_Z);
        context.waitTicks(4);
        check(s.visuals.cape.ordinal() == cape.ordinal() + 2, "the cape is " + s.visuals.cape);
        // A short tap leaves the wheel open for a click.
        context.getInput().pressKey(InputConstants.KEY_Z);
        context.waitTicks(10);
        check(screen() != null, "a tap did not leave the wheel open");
        point(wide / 2 - 60, high / 2 + 60);
        context.waitTicks(4);
        context.getInput().pressMouse(LEFT);
        context.waitTicks(6);
        check(screen() == null, "the click did not close the wheel");
        check(s.quick().size() == 8 && s.quick().getFirst() == Quick.THEME, "the wheel has " + s.quick());
    }

    /** The smallest window the game starts with. */
    private void small(VistaSettings s) {
        context.getInput().resizeWindow(854, 480);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(2));
        context.waitTicks(10);
        reopen(s, MenuStyle.PANELS, "Panels");
        picture("small-panels");
        reopen(s, MenuStyle.WINDOW, "Window");
        press("Group:Fight");
        picture("small-window");
        press("Feature:Low fire");
        picture("small-window-fire");
        press("back");
        reopen(s, MenuStyle.DRAWER, "Drawer");
        picture("small-drawer");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(12);
        context.getInput().holdKey(InputConstants.KEY_Z);
        context.waitTicks(12);
        picture("small-wheel");
        context.getInput().releaseKey(InputConstants.KEY_Z);
        context.waitTicks(6);
        check(screen() == null, "the wheel is still open");
    }
}
