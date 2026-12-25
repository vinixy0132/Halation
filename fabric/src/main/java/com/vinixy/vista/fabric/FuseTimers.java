package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** The seconds left above everything with a burning fuse. Walls cover them. */
final class FuseTimers {
    private static final double FAR = 48;
    private static final int FULL_LIGHT = 0xF000F0;

    private FuseTimers() {
    }

    static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(FuseTimers::draw);
    }

    private static void draw(LevelRenderContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ToolKit.tools().tntTimer || minecraft.level == null) {
            return;
        }
        Camera camera = minecraft.gameRenderer.mainCamera();
        float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (Entity e : minecraft.level.entitiesForRendering()) {
            int fuse = e instanceof PrimedTnt tnt ? tnt.getFuse() : e instanceof MinecartTNT cart && cart.isPrimed()
                    ? cart.getFuse() : -1;
            Vec3 at = e.getPosition(partial).subtract(camera.position());
            if (fuse >= 0 && at.length() < FAR) {
                timer(context, minecraft.font, camera, at.add(0, e instanceof MinecartTNT ? 1.5 : 1.35, 0),
                        Math.max(0, fuse - partial) / 20);
            }
        }
    }

    private static void timer(LevelRenderContext context, Font font, Camera camera, Vec3 at, double seconds) {
        int color = seconds > 2 ? 0xFF7CFF6B : seconds > 1 ? 0xFFFFD24A : 0xFFFF5C5C;
        FormattedCharSequence text = Component.literal(String.format(Locale.ROOT, "%.1f", seconds)).getVisualOrderText();
        // Far away it shrinks more slowly than the world, so that it can still be read.
        float size = 0.03F * (float) Math.max(1, Math.sqrt(at.length() / 6));
        PoseStack pose = context.poseStack();
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(new Matrix4f().rotation(camera.rotation()));
        pose.scale(size, -size, size);
        context.submitNodeCollector().submitText(pose, -font.width(text) / 2F, -4, text, false, Font.DisplayMode.NORMAL,
                FULL_LIGHT, color, 0xC0101014, 0);
        pose.popPose();
    }
}
