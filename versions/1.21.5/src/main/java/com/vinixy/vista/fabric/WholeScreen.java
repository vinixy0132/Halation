package com.vinixy.vista.fabric;

import com.mojang.blaze3d.buffers.BufferType;
import com.mojang.blaze3d.buffers.BufferUsage;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;

/** One triangle that covers a whole picture. The shader works out its corners, but before 1.21.9 there has to be a buffer. */
final class WholeScreen {
    private static GpuBuffer nothing;

    private WholeScreen() {
    }

    static void draw(RenderPass pass) {
        if (nothing == null) {
            nothing = RenderSystem.getDevice().createBuffer(() -> "Vista whole screen", BufferType.VERTICES,
                    BufferUsage.STATIC_WRITE, 16);
        }
        pass.setVertexBuffer(0, nothing);
        pass.draw(0, 3);
    }
}
