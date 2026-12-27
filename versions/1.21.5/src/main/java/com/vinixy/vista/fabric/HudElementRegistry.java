package com.vinixy.vista.fabric;

import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.resources.ResourceLocation;

/** Puts things on the screen while playing, or changes those of the game. */
final class HudElementRegistry {
    private HudElementRegistry() {
    }

    static void attachElementBefore(ResourceLocation before, ResourceLocation id, HudElement element) {
        HudLayerRegistrationCallback.EVENT.register(all -> all.attachLayerBefore(before, id, element::render));
    }

    static void addLast(ResourceLocation id, HudElement element) {
        HudLayerRegistrationCallback.EVENT.register(all -> all.addLayer(IdentifiedLayer.of(id, element::render)));
    }

    static void replaceElement(ResourceLocation id, UnaryOperator<HudElement> change) {
        HudLayerRegistrationCallback.EVENT.register(all -> all.replaceLayer(id,
                old -> IdentifiedLayer.of(id, change.apply(old::render)::render)));
    }
}
