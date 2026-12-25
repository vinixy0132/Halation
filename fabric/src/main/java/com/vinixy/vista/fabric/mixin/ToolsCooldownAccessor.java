package com.vinixy.vista.fabric.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.item.ItemCooldowns$CooldownInstance")
public interface ToolsCooldownAccessor {
    @Accessor("startTime")
    int vista$start();

    @Accessor("endTime")
    int vista$end();
}
