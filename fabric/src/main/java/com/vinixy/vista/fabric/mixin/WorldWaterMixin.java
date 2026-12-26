package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.vinixy.vista.fabric.WorldGloss;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;

/** The game draws land and water in one go. The high quality mode has to look at the land in between. */
@Mixin(LevelRenderer.class)
abstract class WorldWaterMixin {
    @WrapMethod(method = "executeClassicTransparency")
    private void vista$betweenLandAndWater(ChunkSectionsToRender chunks, FeatureRenderDispatcher.PreparedFrame frame,
                                           RenderPass land, Operation<Void> original) {
        if (!WorldGloss.active()) {
            original.call(chunks, frame, land);
            return;
        }
        // The game closes this one again later, which does nothing then.
        land.close();
        WorldGloss.beforeWater();
        RenderTarget screen = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        try (RenderPass water = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Vista water",
                screen.getColorTextureView(), Optional.empty(), screen.getDepthTextureView(), OptionalDouble.empty())) {
            RenderSystem.bindDefaultUniforms(water);
            original.call(chunks, frame, water);
        }
    }
}
