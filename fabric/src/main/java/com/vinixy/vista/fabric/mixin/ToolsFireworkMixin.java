package com.vinixy.vista.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vinixy.vista.fabric.ParticleCount;
import it.unimi.dsi.fastutil.ints.IntList;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "net.minecraft.client.particle.FireworkParticles$Starter")
abstract class ToolsFireworkMixin {
    /** The game paints every spark right after making it, so a spark that is not wanted must not be asked for at all. */
    @WrapMethod(method = "createParticle")
    private void vista$sparks(double x, double y, double z, double xd, double yd, double zd, IntList colors, IntList fades,
                              boolean trail, boolean twinkle, Operation<Void> original) {
        ParticleCount.sparks(pace -> original.call(x, y, z, xd * pace, yd * pace, zd * pace, colors, fades, trail, twinkle));
    }
}
