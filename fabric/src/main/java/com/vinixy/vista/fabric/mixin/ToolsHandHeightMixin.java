package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.core.SwingStyle;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FirstPersonHandsAndItems.class)
abstract class ToolsHandHeightMixin {
    /** The item sinks by how little the attack has recovered. Changing the item still lowers it. */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"))
    private float vista$steadyHand(LocalPlayer player, float partial, Operation<Float> original) {
        // A chosen swing style would sink out of sight before it is over.
        return VistaClient.settings().tools.steadyHand || VistaClient.settings().feel.swing != SwingStyle.NORMAL ? 1
                : original.call(player, partial);
    }
}
