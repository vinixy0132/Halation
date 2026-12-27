package com.vinixy.vista.fabric.gl;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

public final class CommandEncoder {
    private int from;
    private int into;

    CommandEncoder() {
    }

    public RenderPass createRenderPass(GpuTexture picture, OptionalInt color) {
        return new RenderPass(picture);
    }

    public void writeToTexture(GpuTexture texture, NativeImage image, int size, int x, int y, int width, int height, int fromX,
                               int fromY) {
        GlStateManager._bindTexture(texture.id);
        image.upload(size, x, y, fromX, fromY, width, height, false);
    }

    public void copyTextureToTexture(GpuTexture picture, GpuTexture copy, int size, int x, int y, int fromX, int fromY,
                                     int width, int height) {
        if (from == 0) {
            from = GlStateManager.glGenFramebuffers();
            into = GlStateManager.glGenFramebuffers();
        }
        attach(GL30.GL_READ_FRAMEBUFFER, from, picture);
        attach(GL30.GL_DRAW_FRAMEBUFFER, into, copy);
        GlStateManager._glBlitFrameBuffer(fromX, fromY, fromX + width, fromY + height, x, y, x + width, y + height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }

    static void attach(int side, int frame, GpuTexture picture) {
        GlStateManager._glBindFramebuffer(side, frame);
        GlStateManager._glFramebufferTexture2D(side, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, picture.id, 0);
    }
}
