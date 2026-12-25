package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.fabric.ToolKit;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LightTexture.class)
abstract class ToolsLightMixin {
    /** The fourth number is how much a potion of night vision helps. The Darkness effect is applied after it. */
    @ModifyArg(method = "updateLightTexture", at = @At(value = "INVOKE", ordinal = 3,
            target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;"))
    private float vista$fullbright(float vision) {
        return Math.max(vision, ToolKit.lift());
    }
}
