package com.vinixy.vista.gametest;

import com.vinixy.vista.core.VistaSettings;

/** Large pictures of the menu for the page where the client is offered. */
public final class MenuTestPage extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(4));
        context.waitTicks(10);
        String[] names = {"themes", "sky", "wear", "effects", "weapons", "pvp"};
        for (int i = 0; i < names.length; i++) {
            page(i);
            context.waitTicks(20);
            picture("page-" + names[i]);
        }
    }
}
