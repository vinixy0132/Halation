package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vinixy.vista.fabric.SkyPainter;
import com.vinixy.vista.fabric.VistaClient;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
abstract class CameraMixin {
    /** Only the world's field of view is zoomed; the hand keeps its own. */
    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private float vista$zoom(float fov, Camera camera, float partial, boolean world) {
        return world ? SkyPainter.seen(VistaClient.zoomFov(fov)) : fov;
    }

    /** A narrower picture filling the same window makes everything look wider. */
    @WrapOperation(method = "getProjectionMatrix", at = @At(value = "INVOKE",
            target = "Lorg/joml/Matrix4f;perspective(FFFF)Lorg/joml/Matrix4f;", remap = false))
    private Matrix4f vista$stretch(Matrix4f self, float fov, float sides, float near, float far,
                                   Operation<Matrix4f> original) {
        return original.call(self, fov, sides / (float) VistaClient.settings().visuals.stretch, near, far);
    }
}
