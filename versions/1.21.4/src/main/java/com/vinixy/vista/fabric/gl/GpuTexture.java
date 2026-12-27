package com.vinixy.vista.fabric.gl;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/** A picture on the graphics card. */
public final class GpuTexture implements AutoCloseable {
    final int id;
    final int width;
    final int height;
    /** Where the picture belongs to, if it is what something was drawn into. */
    private final RenderTarget of;
    private final boolean depth;

    GpuTexture(int id, int width, int height, RenderTarget of, boolean depth) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.of = of;
        this.depth = depth;
    }

    public static GpuTexture color(RenderTarget target) {
        return new GpuTexture(target.getColorTextureId(), target.width, target.height, target, false);
    }

    public static GpuTexture depth(RenderTarget target) {
        return target.useDepth ? new GpuTexture(target.getDepthTextureId(), target.width, target.height, target, true) : null;
    }

    /** One that only has a number, because it was made elsewhere. */
    public static GpuTexture of(int id) {
        return new GpuTexture(id, 0, 0, null, false);
    }

    public void setTextureFilter(FilterMode filter, boolean sizes) {
        int how = filter == FilterMode.LINEAR ? GL11.GL_LINEAR : GL11.GL_NEAREST;
        if (of != null && !depth) {
            // The game remembers how it left this one.
            of.setFilterMode(how);
        } else if (!depth) {
            GlStateManager._bindTexture(id);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, !sizes ? how
                    : filter == FilterMode.LINEAR ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_NEAREST_MIPMAP_LINEAR);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, how);
        }
    }

    /** Pictures that were drawn into never repeat, and how far away things are is never smoothed. Both are so already. */
    public void setAddressMode(AddressMode edge) {
        if (of == null) {
            int how = edge == AddressMode.REPEAT ? GL11.GL_REPEAT : GL12.GL_CLAMP_TO_EDGE;
            GlStateManager._bindTexture(id);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, how);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, how);
        }
    }

    @Override
    public void close() {
        TextureUtil.releaseTextureId(id);
    }
}
