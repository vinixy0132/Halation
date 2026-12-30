package com.vinixy.vista.gametest;

import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;

/** The shelves with the pieces made of pixels, and whether a click puts them on. */
public final class MenuTestPixel extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(4));
        context.waitTicks(10);
        page(2);
        for (String name : new String[] {"Head", "Wings", "Cape", "Companion"}) {
            tab(name);
            context.waitTicks(25);
            picture("pixel-" + name.toLowerCase(java.util.Locale.ROOT));
        }
        tab("Neck");
        tile("Neck", 1);
        check(s.visuals.neck == Visuals.Neck.GOLD_CHAIN, "the chain is not worn");
        context.waitTicks(25);
        picture("pixel-neck");
        tab("Feet");
        // The burning steps of Halation Plus come first.
        tile("Feet", 2);
        check(s.visuals.feet == Visuals.Feet.FIRE_STEPS, "the feet do not burn");
        context.waitTicks(25);
        picture("pixel-feet");
        check(saved().visuals.feet == Visuals.Feet.FIRE_STEPS, "it is not saved");
    }
}
