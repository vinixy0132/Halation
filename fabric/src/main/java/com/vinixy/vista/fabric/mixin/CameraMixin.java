package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Camera.class)
abstract class CameraMixin {
    /** Only the world's field of view is zoomed; the hand keeps its own. */
    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;calculateFov(F)F"))
    private float vista$zoom(float fov) {
        return VistaClient.zoomFov(fov);
    }

    /** A narrower picture filling the same window makes everything look wider. */
    @WrapOperation(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Camera;setupPerspective(FFFFF)V"))
    private void vista$stretch(Camera self, float near, float far, float fov, float width, float height,
                               Operation<Void> original) {
        original.call(self, near, far, fov, width / (float) VistaClient.settings().visuals.stretch, height);
    }
}
