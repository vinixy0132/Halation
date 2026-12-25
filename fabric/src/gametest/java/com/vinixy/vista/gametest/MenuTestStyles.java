package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Clutter;
import com.vinixy.vista.core.HudElement;
import com.vinixy.vista.core.PvpStyle;
import com.vinixy.vista.core.Supply;
import com.vinixy.vista.core.VistaSettings;
import java.util.Locale;

/** Chooses ways of fighting in the menu and goes back to the own settings. */
public final class MenuTestStyles extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        page(5);
        chip("", Supply.COBWEB.title);
        check(s.pvp.supplies.contains(Supply.COBWEB), "cobwebs are not counted");
        context.getInput().scroll(20);
        context.waitTicks(10);
        for (PvpStyle style : new PvpStyle[] {PvpStyle.SWORD, PvpStyle.CRYSTAL, PvpStyle.MACE, PvpStyle.CART,
            PvpStyle.POT}) {
            choose(style);
            check(s.pvp.style() == style && saved().pvp.style() == style, "clicking " + style + " gave " + s.pvp.style());
            picture("style-" + style.name().toLowerCase(Locale.ROOT));
        }
        HudElement smash = s.elements.stream().filter(e -> e.id.equals("smash")).findFirst().orElseThrow();
        check(!smash.enabled, "potions need no smash damage");
        choose(PvpStyle.OWN);
        check(smash.enabled && s.pvp.supplies.contains(Supply.COBWEB) && s.pvp.supplies.size() == 5,
                "the own settings are " + s.pvp.supplies);
        picture("style-own");
        context.getInput().scroll(-20);
        picture("style-supplies");
        tab(1);
        picture("style-view");
        tab(2);
        chip("Remove completely", "Explosions");
        chip("Remove completely", "Smoke");
        picture("clean-some");
        check(s.tools.removed(Clutter.EXPLOSIONS) && s.tools.removed(Clutter.SMOKE), "removed are "
                + java.util.Arrays.stream(Clutter.values()).filter(s.tools::removed).toList());
        chip("Remove completely", "Everything");
        check(s.tools.allRemoved(), "something is left");
        picture("clean-all");
        chip("Remove completely", "Everything");
        check(!s.tools.removed(Clutter.EXPLOSIONS), "explosions did not come back");
    }

    private void choose(PvpStyle style) {
        itemTile("Style", style.ordinal());
    }
}
