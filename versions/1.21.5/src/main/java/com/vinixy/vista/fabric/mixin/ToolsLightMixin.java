package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.ToolKit;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LightTexture.class)
abstract class ToolsLightMixin {
    /** The fifth value is how much a potion of night vision helps. The Darkness effect is applied after it. */
    @ModifyArg(method = "updateLightTexture", index = 1, at = @At(value = "INVOKE", ordinal = 4,
            target = "Lcom/mojang/blaze3d/systems/RenderPass;setUniform(Ljava/lang/String;[F)V"))
    private float[] vista$fullbright(float[] vision) {
        return new float[] {Math.max(vision[0], ToolKit.lift())};
    }
}
