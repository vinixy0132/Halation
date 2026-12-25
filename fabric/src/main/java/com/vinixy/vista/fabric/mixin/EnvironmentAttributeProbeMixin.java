package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.vinixy.vista.fabric.WorldLook;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnvironmentAttributeProbe.class)
abstract class EnvironmentAttributeProbeMixin {
    @ModifyReturnValue(method = "getValue", at = @At("RETURN"))
    private Object vista$recolor(Object value, @Local(argsOnly = true) EnvironmentAttribute<?> attribute) {
        return WorldLook.replace(attribute, value);
    }
}
