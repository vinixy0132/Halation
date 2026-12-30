package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.MenuColor;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;

/** The menu with the stage in black and in the colours of the client look. */
public final class MenuTestColor extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(4));
        context.waitTicks(10);
        s.visuals.head = Visuals.HeadCosmetic.KITSUNE_MASK;
        s.visuals.back = Visuals.BackCosmetic.KATANAS;
        s.visuals.cape = Visuals.Cape.CRESCENT;
        look(s, MenuColor.BLACK, Brand.HALATION);
        look(s, MenuColor.THEME, Brand.HALATION);
        look(s, MenuColor.THEME, Brand.EMBERFOX);
        check(saved().menuColor == MenuColor.THEME, "the colour of the menu is not saved");
        look(s, MenuColor.BLACK, Brand.HALATION);
        page(0);
        picture("color-black-themes");
        reopen(s, MenuStyle.WINDOW, "Window");
        picture("color-black-window");
        reopen(s, MenuStyle.PANELS, "Panels");
        picture("color-black-panels");
        reopen(s, MenuStyle.DRAWER, "Drawer");
        picture("color-black-drawer");
        context.runOnClient(minecraft -> {
            s.menu = MenuStyle.STAGE;
            // The tests after this one start undressed.
            s.visuals.head = Visuals.HeadCosmetic.NONE;
            s.visuals.back = Visuals.BackCosmetic.NONE;
            s.visuals.cape = Visuals.Cape.NONE;
        });
    }

    private void look(VistaSettings s, MenuColor color, Brand brand) {
        context.runOnClient(minecraft -> s.brand = brand);
        page(0);
        tab("Menu");
        chip("Menu colour", color.title);
        check(s.menuColor == color, "clicking " + color + " gave " + s.menuColor);
        String name = color.title.toLowerCase(java.util.Locale.ROOT).replace(' ', '-') + "-" + brand.title.toLowerCase(java.util.Locale.ROOT);
        context.waitTicks(25);
        picture("color-" + name + "-menu");
        page(2);
        context.waitTicks(35);
        picture("color-" + name + "-wear");
        page(9);
        context.waitTicks(25);
        picture("color-" + name + "-view");
    }
}
