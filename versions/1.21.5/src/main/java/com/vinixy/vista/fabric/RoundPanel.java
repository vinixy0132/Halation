package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Atlas;
import com.vinixy.vista.core.Atlas.Sprite;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;

/** A rectangle with round corners. Before 1.21.6 pieces are drawn straight away, so it does not matter how many there are. */
final class RoundPanel {
    private RoundPanel() {
    }

    /** The colours go from left to right or from top to bottom. With foot the lower corners are round too. */
    static void draw(GuiGraphics graphics, int x, int y, int width, int height, int r, int first, int second, boolean across,
            boolean foot) {
        int right = x + width;
        int bottom = y + height;
        for (int i = 0; i < (foot ? 4 : 2); i++) {
            boolean end = across ? i % 2 == 1 : i > 1;
            Sprite s = Sprite.DISC;
            int half = s.width / 2;
            graphics.blit(RenderType::guiTextured, VistaTexture.ID, i % 2 == 0 ? x : right - r, i < 2 ? y : bottom - r,
                    s.x + i % 2 * half, s.y + i / 2 * half, r, r, half, half, Atlas.SIZE, Atlas.SIZE, end ? second : first);
        }
        if (across) {
            int low = foot ? bottom - r : bottom;
            graphics.fill(x, y + r, x + r, low, first);
            graphics.fill(right - r, y + r, right, low, second);
            FlatPose.of(graphics).pushMatrix().translate(x + r, bottom).rotate((float) (-Math.PI / 2));
            graphics.fillGradient(0, 0, height, width - r * 2, first, second);
            FlatPose.of(graphics).popMatrix();
        } else {
            graphics.fill(x + r, y, right - r, y + r, first);
            graphics.fill(x + r, bottom - r, right - r, bottom, second);
            graphics.fillGradient(x, y + r, right, bottom - r, first, second);
        }
    }
}
