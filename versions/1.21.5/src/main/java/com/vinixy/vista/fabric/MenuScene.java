package com.vinixy.vista.fabric;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * The solid part of the menu's stage: a figure and whatever happens around it, drawn with depth into one picture.
 * scale is pixels per block, floor is how many blocks the floor lies above the picture's lower edge. In the scene
 * y points up, the viewer looks along +z from a little above, and +x is on the left.
 */
public record MenuScene(EntityRenderState figure, double lift, Extras extras, boolean mirrored, double opacity, float floor,
                        int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea) {
    /** The colours in the picture are already as strong as they shine through. */
    static final RenderPipeline SHOWN = RenderPipelines.register(RenderPipeline
            .builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation(VistaClient.id("pipeline/stage"))
            .withBlend(new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA))
            .build());
    /** Two of them, because the reflection and the figure have different sizes. */
    private static StageTexture[] pictures;
    /** What everything is drawn into instead of the screen, or null. */
    private static RenderTarget target;

    interface Extras {
        void submit(PoseStack pose, SubmitNodeCollector out);
    }

    public static RenderTarget target() {
        return target;
    }

    static void draw(GuiGraphics graphics, MenuScene scene) {
        Minecraft minecraft = Minecraft.getInstance();
        int gui = (int) minecraft.getWindow().getGuiScale();
        int width = (scene.x1 - scene.x0) * gui;
        int height = (scene.y1 - scene.y0) * gui;
        if (width <= 0 || height <= 0) {
            return;
        }
        if (pictures == null) {
            pictures = new StageTexture[] {new StageTexture("stage/floor"), new StageTexture("stage/figure")};
        }
        // Whatever lies below has to be on the screen before the drawing goes somewhere else.
        graphics.flush();
        StageTexture picture = pictures[scene.mirrored ? 0 : 1];
        RenderTarget into = picture.fitting(width, height);
        OldScreen.clear(into);
        OldScreen.unclipped(() -> {
            RenderSystem.backupProjectionMatrix();
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, width, height, 0, -1000, 1000),
                    ProjectionType.ORTHOGRAPHIC);
            RenderSystem.getModelViewStack().pushMatrix().identity();
            target = into;
            try {
                PoseStack pose = new PoseStack();
                pose.translate(width / 2F, height, 0);
                pose.scale(gui * scene.scale, gui * scene.scale, -gui * scene.scale);
                scene.paint(minecraft, pose);
            } finally {
                target = null;
                RenderSystem.getModelViewStack().popMatrix();
                RenderSystem.restoreProjectionMatrix();
                Lighting.setupFor3DItems();
            }
        });
        scene.show(graphics, picture);
    }

    private void paint(Minecraft minecraft, PoseStack pose) {
        MultiBufferSource.BufferSource source = minecraft.renderBuffers().bufferSource();
        EntityRenderDispatcher drawer = minecraft.getEntityRenderDispatcher();
        SubmitNodeCollector out = SubmitNodeCollector.begin(source);
        Lighting.setupForEntityInInventory();
        float pitch = (float) Math.toRadians(MenuArt.PITCH);
        pose.translate(0, -floor, 0);
        pose.mulPose(new Quaternionf().rotateZ((float) Math.PI).rotateX(-pitch));
        if (mirrored) {
            pose.scale(1, -1, 1);
        }
        if (figure != null) {
            drawer.overrideCameraOrientation(new Quaternionf().rotateX(pitch).rotateY((float) Math.PI));
            drawer.setRenderShadow(false);
            OutfitWear.picture(true);
            try {
                Portrait.draw(figure, lift, pose, source);
            } finally {
                OutfitWear.picture(false);
                drawer.setRenderShadow(true);
            }
        }
        extras.submit(pose, out);
        SubmitNodeCollector.end(source);
        source.endBatch();
    }

    private void show(GuiGraphics graphics, StageTexture picture) {
        int light = (int) Math.round(Math.clamp(opacity, 0, 1) * 255) * 0x01010101;
        // Only how close it lies counts here. Its place has been worked out for the whole screen.
        Matrix4f place = new Matrix4f().translate(0, 0, graphics.pose().last().pose().m32());
        graphics.drawSpecial(source -> {
            VertexConsumer corner = source.getBuffer(picture.type);
            corner.addVertex(place, x0, y0, 0).setUv(0, 1).setColor(light);
            corner.addVertex(place, x0, y1, 0).setUv(0, 0).setColor(light);
            corner.addVertex(place, x1, y1, 0).setUv(1, 0).setColor(light);
            corner.addVertex(place, x1, y0, 0).setUv(1, 1).setColor(light);
        });
    }
}
