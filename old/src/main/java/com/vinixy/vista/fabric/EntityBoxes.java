package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vinixy.vista.core.Tools;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The boxes the game shows with F3+B, in your colour and width. Walls cover them and invisible players have none. */
final class EntityBoxes {
    private static final double FAR = 64;

    private EntityBoxes() {
    }

    static void register() {
        WorldRenderEvents.BEFORE_ENTITIES.register(EntityBoxes::draw);
    }

    private static void draw(WorldRenderContext context) {
        Tools tools = ToolKit.tools();
        Minecraft minecraft = Minecraft.getInstance();
        if (tools.boxes == Tools.Boxes.NONE || minecraft.level == null) {
            return;
        }
        Vec3 eye = minecraft.gameRenderer.getMainCamera().position();
        float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        PoseStack pose = context.matrices();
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
            VoxelShape shape = Shapes.create(box);
            float width = (float) tools.boxWidth;
            context.commandQueue().submitCustomGeometry(pose, solid ? RenderTypes.lines() : RenderTypes.linesTranslucent(),
                    (last, out) -> {
                        PoseStack here = new PoseStack();
                        here.last().set(last);
                        ShapeRenderer.renderShape(here, out, shape, 0, 0, 0, color, width);
                    });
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
