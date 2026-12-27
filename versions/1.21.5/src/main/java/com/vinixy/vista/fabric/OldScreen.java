package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/** What the graphics card is told directly while a menu is drawn. */
final class OldScreen {
    private OldScreen() {
    }

    /** Forgets how close everything so far lies. */
    static void clearDepth() {
        RenderSystem.getDevice().createCommandEncoder().clearDepthTexture(
                Minecraft.getInstance().getMainRenderTarget().getDepthTexture(), 1);
    }

    static void clear(RenderTarget picture) {
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(picture.getColorTexture(), 0,
                picture.getDepthTexture(), 1);
    }

    /** The part of the screen that is drawn on, or null for all of it. */
    static ScreenRectangle clip() {
        var clip = RenderSystem.SCISSOR_STATE;
        if (!clip.isEnabled()) {
            return null;
        }
        Window window = Minecraft.getInstance().getWindow();
        double size = window.getGuiScale();
        return new ScreenRectangle((int) Math.floor(clip.getX() / size),
                (int) Math.floor((window.getHeight() - clip.getY() - clip.getHeight()) / size),
                (int) Math.ceil(clip.getWidth() / size), (int) Math.ceil(clip.getHeight() / size));
    }

    /** Draws somewhere else, where that part does not count. */
    static void unclipped(Runnable work) {
        var clip = RenderSystem.SCISSOR_STATE;
        boolean clipped = clip.isEnabled();
        int x = clip.getX();
        int y = clip.getY();
        int width = clip.getWidth();
        int height = clip.getHeight();
        RenderSystem.disableScissor();
        try {
            work.run();
        } finally {
            if (clipped) {
                RenderSystem.enableScissor(x, y, width, height);
            }
        }
    }
}
