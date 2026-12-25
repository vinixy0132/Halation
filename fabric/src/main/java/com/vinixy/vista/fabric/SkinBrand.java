package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.Colors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The client's mascot and name on the title screen. It shows the chosen brand whatever the theme of the world is. */
public final class SkinBrand {
    private static final Identifier MASCOT = VistaClient.id("skin/mascot");
    /** Half the width of the title screen's buttons. */
    private static final int BUTTONS = 100;
    private static Brand uploaded;

    private SkinBrand() {
    }

    public static void draw(GuiGraphicsExtractor graphics, double visible) {
        Brand brand = VistaClient.settings().brand;
        if (brand != uploaded) {
            Pictures.upload(MASCOT, brand.mascot(), Brand.MASCOT, Brand.MASCOT, false);
            uploaded = brand;
        }
        GuiCanvas canvas = new GuiCanvas(graphics);
        int name = canvas.textWidth(brand.title, true);
        // Above the version line, or in the free corner at the top when the window is narrow.
        boolean room = 12 + Brand.MASCOT + name < graphics.guiWidth() / 2 - BUTTONS;
        int x = 4;
        int y = room ? graphics.guiHeight() - 34 : 4;
        int middle = y + Brand.MASCOT / 2;
        canvas.sprite(Sprite.GLOW, x - 18, middle - 28, 56, 56, Colors.fade(brand.glow, 0.85 * visible));
        canvas.sprite(Sprite.GLOW, x - 2, middle - 18, name + 48, 36, Colors.fade(brand.ground, 0.7 * visible));
        graphics.blit(RenderPipelines.GUI_TEXTURED, MASCOT, x, y, 0, 0, Brand.MASCOT, Brand.MASCOT, Brand.MASCOT,
                Brand.MASCOT, Colors.fade(Colors.WHITE, visible));
        int left = x + Brand.MASCOT + 5;
        canvas.text(brand.title, left, middle - 5, Colors.fade(brand.text, visible), true);
        canvas.fill(left, middle + 5, name / 2, 1, Colors.fade(brand.accent, visible));
        canvas.fill(left + name / 2 + 2, middle + 5, 3, 1, Colors.fade(brand.second, visible));
    }
}
