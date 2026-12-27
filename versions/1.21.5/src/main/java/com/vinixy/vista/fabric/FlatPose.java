package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;

/** Moves, turns and scales what is drawn in a menu. Before 1.21.6 menus are drawn in space, and later ones lie closer. */
public record FlatPose(PoseStack space) {
    public static FlatPose of(GuiGraphics graphics) {
        return new FlatPose(graphics.pose());
    }

    public FlatPose pushMatrix() {
        space.pushPose();
        return this;
    }

    public FlatPose popMatrix() {
        space.popPose();
        return this;
    }

    public FlatPose translate(float x, float y) {
        space.translate(x, y, 0);
        return this;
    }

    public FlatPose scale(float x, float y) {
        space.scale(x, y, 1);
        return this;
    }

    public FlatPose rotate(float angle) {
        space.mulPose(Axis.ZP.rotation(angle));
        return this;
    }

    float m00() {
        return space.last().pose().m00();
    }

    float m11() {
        return space.last().pose().m11();
    }

    float m20() {
        return space.last().pose().m30();
    }

    float m21() {
        return space.last().pose().m31();
    }

    /** What is drawn from here on lies on top of everything so far, items included. */
    static void next(GuiGraphics graphics) {
        graphics.flush();
        OldScreen.clearDepth();
    }

    /**
     * The game's own writing lies a hair closer than an area at the same depth, so it would shine through a panel that is
     * drawn over it later. This one only counts by when it is drawn.
     */
    static void write(GuiGraphics graphics, Font font, Component text, int x, int y, int argb) {
        font.drawInBatch(text, x, y, MenuSkin.text(argb), false, graphics.pose().last().pose(),
                Minecraft.getInstance().renderBuffers().bufferSource(), Font.DisplayMode.SEE_THROUGH, 0, LightTexture.FULL_BRIGHT);
    }

    static ScreenRectangle place(GuiGraphics graphics, int x, int y, int width, int height) {
        return new ScreenRectangle(x, y, width, height).transformAxisAligned(graphics.pose().last().pose());
    }
}
