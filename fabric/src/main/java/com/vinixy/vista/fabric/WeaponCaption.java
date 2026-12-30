package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Finish;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.InspectMotion;
import com.vinixy.vista.core.Theme;
import com.vinixy.vista.core.Weapons;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** What a finish is called, how special and how worn it is, while you look at it. */
final class WeaponCaption {
    private static final int HEIGHT = 32;
    /** Just above the hearts, the armour and the name of the held item. */
    private static final int FROM_BOTTOM = 64;

    private WeaponCaption() {
    }

    static void draw(GuiGraphicsExtractor graphics, InspectMotion motion, Weapons.Kind kind) {
        Weapons w = WeaponLook.weapons();
        double shown = motion.caption();
        Minecraft minecraft = Minecraft.getInstance();
        if (!w.caption || kind == null || shown <= 0 || minecraft.gui.hud.isHidden() || !WeaponSkins.changed(w, kind)
                || !minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }
        Theme theme = VistaClient.settings().theme;
        Finish finish = w.finish(kind);
        GuiCanvas c = new GuiCanvas(graphics);
        String name = w.plateName();
        Knife knife = WeaponLook.knife();
        String paint = finish == Finish.NONE ? "Bare Steel" : finish.title;
        String whole = knife == Knife.NONE ? paint : knife.title + " - " + paint;
        String title = name.isEmpty() ? whole : whole + "  \"" + name + "\"";
        String wear = Weapons.wearTitle(w.wear) + String.format(Locale.ROOT, "  %.2f", w.wear);
        String kills = w.counter ? w.kills(kind) + (w.kills(kind) == 1 ? " kill" : " kills") : "";
        int tier = c.textWidth(finish.tier.title, true);
        int left = Math.max(c.textWidth(title, true) + 16 + tier, c.textWidth(wear, false) + 24 + c.textWidth(kills, false));
        int width = Math.max(150, left + 22);
        double ease = shown * shown * (3 - 2 * shown);
        int x = (graphics.guiWidth() - width) / 2;
        int y = graphics.guiHeight() - FROM_BOTTOM - HEIGHT + (int) Math.round((1 - ease) * 6);
        c.panel(x, y, width, HEIGHT, 5, Colors.fade(theme.panel(), ease));
        c.panel(x + 5, y + 6, 2, HEIGHT - 12, 1, Colors.fade(finish.tier.color, ease));
        c.fade(x + 7, y + 6, width / 2, HEIGHT - 12, Colors.fade(finish.tier.color, ease * 0.2),
                finish.tier.color & 0xFFFFFF);
        c.text(title, x + 12, y + 7, Colors.fade(theme.text, ease), true);
        c.text(finish.tier.title, x + width - 10 - tier, y + 7, Colors.fade(finish.tier.color, ease), true);
        c.text(wear, x + 12, y + 20, Colors.fade(theme.muted(), ease), false);
        if (!kills.isEmpty()) {
            c.text(kills, x + width - 10 - c.textWidth(kills, false), y + 20, Colors.fade(theme.text, ease), false);
        }
    }
}
