package com.vinixy.vista.fabric.mixin;

import com.vinixy.vista.core.Tumble;
import com.vinixy.vista.fabric.Falls;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
abstract class FeelItemStateMixin implements Falls.State {
    @Unique
    private Tumble vista$how;
    @Unique
    private boolean vista$wet;

    @Override
    public void vista$falls(Tumble how, boolean swims) {
        vista$how = how;
        vista$wet = swims;
    }

    @Override
    public Tumble vista$tumble() {
        return vista$how;
    }

    @Override
    public boolean vista$swims() {
        return vista$wet;
    }
}
