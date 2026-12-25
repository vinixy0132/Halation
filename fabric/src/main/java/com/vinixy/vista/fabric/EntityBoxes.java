package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.Tools;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/** The boxes the game shows with F3+B, in your colour and width. Walls cover them and invisible players have none. */
final class EntityBoxes {
    private static final double FAR = 64;

    private EntityBoxes() {
    }

    static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(EntityBoxes::draw);
    }

    private static void draw(LevelRenderContext context) {
        Tools tools = ToolKit.tools();
        Minecraft minecraft = Minecraft.getInstance();
        if (tools.boxes == Tools.Boxes.NONE || minecraft.level == null) {
            return;
        }
        Vec3 eye = minecraft.gameRenderer.mainCamera().position();
        float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        PoseStack pose = context.poseStack();
        for (Entity e : minecraft.level.entitiesForRendering()) {
            boolean own = e == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
            Vec3 at = e.getPosition(partial);
            if (own || e.isInvisible() || !wanted(e, tools.boxes) || at.distanceToSqr(eye) > FAR * FAR) {
                continue;
            }
            AABB box = e.getBoundingBox().move(-e.getX(), -e.getY(), -e.getZ());
            int color = e == minecraft.crosshairPickEntity ? tools.boxAimColor : tools.boxColor;
            boolean solid = color >>> 24 == 255;
            pose.pushPose();
            pose.translate(at.x - eye.x, at.y - eye.y, at.z - eye.z);
            context.submitNodeCollector().submitShapeOutline(pose, Shapes.create(box),
                    solid ? RenderTypes.lines() : RenderTypes.linesTranslucent(), color, (float) tools.boxWidth, !solid);
            pose.popPose();
        }
    }

    private static boolean wanted(Entity e, Tools.Boxes boxes) {
        return switch (boxes) {
            case NONE -> false;
            case PLAYERS -> e instanceof Player;
            case LIVING -> e instanceof LivingEntity;
            case EVERYTHING -> true;
        };
    }
}
