package com.vinixy.vista.fabric;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.resources.model.geometry.ItemQuads;

/** What finishes need from one layer of an item that is about to be drawn. Every layer of the game has it. */
public interface WeaponLayer {
    ItemQuads vista$quads();

    SpecialModelRenderer<?> vista$special();

    /** Draws a passing light on top of this layer. */
    void vista$shine(WeaponShine shine);

    /** Puts this layer where another one is. */
    void vista$sameplace(ItemStackRenderState.LayerRenderState as);
}
