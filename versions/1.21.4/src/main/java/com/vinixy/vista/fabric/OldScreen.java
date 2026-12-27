package com.vinixy.vista.fabric;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.lwjgl.opengl.GL11;

/** What the graphics card is told directly while a menu is drawn. */
public final class OldScreen {
    /** The part of the screen that is drawn on, or null for all of it. */
    private static ScreenRectangle clip;

    private OldScreen() {
    }

    public static void clipped(ScreenRectangle now) {
        clip = now;
    }

    static ScreenRectangle clip() {
        return clip;
    }

    /** Forgets how close everything so far lies. */
    static void clearDepth() {
        unclipped(() -> RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT));
    }

    /**
     * Only the part of the screen that is drawn on would be cleared, in every picture. "unclipped" brings that part back,
     * and the picture's own size stays set for what is drawn into it next.
     */
    static void clear(RenderTarget picture) {
        RenderSystem.disableScissor();
        picture.setClearColor(0, 0, 0, 0);
        picture.clear();
    }

    /** Draws somewhere else, where that part does not count. */
    static void unclipped(Runnable work) {
        RenderSystem.disableScissor();
        try {
            work.run();
        } finally {
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
            if (clip != null) {
                Window window = Minecraft.getInstance().getWindow();
                double size = window.getGuiScale();
                RenderSystem.enableScissor((int) (clip.left() * size), (int) (window.getHeight() - clip.bottom() * size),
                        (int) (clip.width() * size), (int) (clip.height() * size));
            }
        }
    }
}
