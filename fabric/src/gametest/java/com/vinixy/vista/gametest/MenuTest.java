package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.HalationPlus;
import com.vinixy.vista.core.HitEffect;
import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.SkyPreset;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldTheme;
import java.util.List;
import java.util.Locale;

/** Uses the menu's pages with pictures the way a player does: client looks, themes, skies, outfits and effects. */
public final class MenuTest extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        looks(s);
        themes(s);
        wear(s.visuals);
        effects(s.visuals);
    }

    private void looks(VistaSettings s) {
        for (int i = Brand.values().length - 1; i >= 0; i--) {
            Brand brand = Brand.values()[i];
            int[] row = row("Look");
            click(row[0] + 9 + (i + 0.5) * (row[2] - 14) / Brand.values().length, row[1] + row[3] / 2.0);
            check(s.brand == brand, "clicking " + brand + " gave " + s.brand);
            check(saved().brand == brand, brand + " was not saved");
            check(s.theme.accent == brand.accent, brand + " did not reach the HUD");
            picture("look-" + brand.name().toLowerCase(Locale.ROOT));
        }
    }

    private void themes(VistaSettings s) {
        tile("Theme", WorldTheme.MOONLIT.ordinal());
        check(s.visuals.theme == WorldTheme.MOONLIT && s.visuals.sky == WorldTheme.MOONLIT.sky, "no moonlit theme");
        check(s.brand == Brand.HALATION, "a world theme changed the client look");
        picture("themes");
        page(1);
        tile("Sky", SkyPreset.AURORA.ordinal());
        check(s.visuals.sky == SkyPreset.AURORA, "clicking the aurora gave " + s.visuals.sky);
        picture("sky");
        page(0);
        tile("Theme", WorldTheme.VANILLA.ordinal());
        check(s.visuals.sky == SkyPreset.VANILLA, "the vanilla theme left " + s.visuals.sky);
    }

    /** Where a free piece is on its shelf: after none, the own picture among the capes, and the pieces of Halation Plus. */
    private static int shelved(Enum<?> piece) {
        int at = 0;
        for (Enum<?> other : piece.getDeclaringClass().getEnumConstants()) {
            at += other.ordinal() < piece.ordinal() || HalationPlus.has(other) || other == Visuals.Cape.MY_PICTURE ? 1 : 0;
        }
        return at;
    }

    private void wear(Visuals v) {
        page(2);
        List<Enum<?>> wanted = List.of(Visuals.HeadCosmetic.KOI_HEADBAND, Visuals.BackCosmetic.VOID_WINGS, Visuals.Cape.CHROME,
                Visuals.Tail.CAT, Visuals.Suit.MAGMA, Visuals.Companion.WISP, Visuals.Aura.RISING);
        String[] tabs = {"Head", "Wings", "Cape", "Tail", "Suit", "Companion", "Aura"};
        for (int i = 0; i < tabs.length; i++) {
            tab(tabs[i]);
            tile(tabs[i], shelved(wanted.get(i)));
            picture("wear-" + tabs[i].toLowerCase(Locale.ROOT));
        }
        check(wanted.equals(List.of(v.head, v.back, v.cape, v.tail, v.suit, v.companion, v.aura)),
                "the outfit is " + v.head + " " + v.back + " " + v.cape + " " + v.tail + " " + v.suit + " " + v.companion);
        boolean own = v.ownColors;
        int[] colors = row("Own colour");
        click(colors[0] + 9 + 2 * 17 + 5, colors[1] + 23);
        check(own && !v.ownColors && (v.cosmeticColor & 0xFFFFFF) == 0x37DBE4, "the colour is " + v.cosmeticColor);
        cursor(160, 130);
        context.getInput().holdMouse(LEFT);
        context.waitTick();
        for (int i = 0; i < 8; i++) {
            context.getInput().moveCursor(-20, 0);
            context.waitTick();
        }
        picture("wear-turned");
        context.getInput().releaseMouse(LEFT);
        tab(0);
        center(box(call(screen(), "buttonBox")));
        check(v.head == Visuals.HeadCosmetic.NONE && v.back == Visuals.BackCosmetic.NONE && v.cape == Visuals.Cape.NONE
                && v.tail == Visuals.Tail.NONE && v.suit == Visuals.Suit.NONE && v.companion == Visuals.Companion.NONE
                && v.aura == Visuals.Aura.NONE, "something stayed on");
    }

    private void effects(Visuals v) {
        page(3);
        String[] tabs = {"Hits", "Kills", "Jumps", "Trail", "Air"};
        int[] items = {HitEffect.HEARTS.ordinal(), KillEffect.DRAGON.ordinal(), 4, 3, 2};
        for (int i = 0; i < tabs.length; i++) {
            tab(i);
            tile(tabs[i], items[i]);
            context.waitTicks(i == 1 ? 30 : 0);
            picture("effects-" + tabs[i].toLowerCase(Locale.ROOT));
        }
        check(v.hit == HitEffect.HEARTS && v.kill == KillEffect.DRAGON && v.jump.ordinal() == 4 && v.trail.ordinal() == 3
                && v.ambience.ordinal() == 2, "the effects are " + v.hit + " " + v.kill + " " + v.jump + " " + v.trail);
    }
}
