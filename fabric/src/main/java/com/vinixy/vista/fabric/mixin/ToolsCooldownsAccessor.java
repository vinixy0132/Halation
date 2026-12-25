package com.vinixy.vista.fabric.mixin;

import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemCooldowns.class)
public interface ToolsCooldownsAccessor {
    /** The values are ToolsCooldownAccessor. */
    @Accessor("cooldowns")
    Map<Identifier, ?> vista$all();

    @Accessor("tickCount")
    int vista$now();
}
