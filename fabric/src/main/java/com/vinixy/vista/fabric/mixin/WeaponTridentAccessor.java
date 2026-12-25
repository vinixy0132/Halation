package com.vinixy.vista.fabric.mixin;

import net.minecraft.client.model.object.projectile.TridentModel;
import net.minecraft.client.renderer.special.TridentSpecialRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TridentSpecialRenderer.class)
public interface WeaponTridentAccessor {
    @Accessor("model")
    TridentModel vista$model();
}
