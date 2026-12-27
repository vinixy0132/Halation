package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;

/** What is needed to draw something into the world. */
public record WorldRenderContext(GameRenderer gameRenderer, PoseStack matrices, SubmitNodeCollector commandQueue) {
}
