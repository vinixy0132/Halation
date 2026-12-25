package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Quaternionf;

/**
 * The solid part of the menu's stage: a figure and whatever happens around it, drawn with depth into one picture.
 * scale is pixels per block, floor is how many blocks the floor lies above the picture's lower edge. In the scene
 * y points up, the viewer looks along +z from a little above, and +x is on the left.
 */
record MenuScene(EntityRenderState figure, double lift, Extras extras, boolean mirrored, double opacity, float floor,
                 int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea, ScreenRectangle bounds)
        implements PictureInPictureRenderState {

    interface Extras {
        void submit(PoseStack pose, SubmitNodeCollector out);
    }

    MenuScene(EntityRenderState figure, double lift, Extras extras, boolean mirrored, double opacity, float floor,
              int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissor) {
        this(figure, lift, extras, mirrored, opacity, floor, x0, y0, x1, y1, scale, scissor,
                PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissor));
    }

    static final class Renderer extends PictureInPictureRenderer<MenuScene> {
        Renderer(MultiBufferSource.BufferSource buffers) {
            super(buffers);
        }

        @Override
        public Class<MenuScene> getRenderStateClass() {
            return MenuScene.class;
        }

        @Override
        protected String getTextureLabel() {
            return "vista stage";
        }

        @Override
        protected void renderToTexture(MenuScene scene, PoseStack pose) {
            Minecraft minecraft = Minecraft.getInstance();
            FeatureRenderDispatcher drawer = minecraft.gameRenderer.getFeatureRenderDispatcher();
            SubmitNodeCollector out = drawer.getSubmitNodeStorage();
            minecraft.gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
            float pitch = (float) Math.toRadians(MenuArt.PITCH);
            pose.translate(0, -scene.floor, 0);
            pose.mulPose(new Quaternionf().rotateZ((float) Math.PI).rotateX(-pitch));
            if (scene.mirrored) {
                pose.scale(1, -1, 1);
            }
            if (scene.figure != null) {
                CameraRenderState camera = new CameraRenderState();
                camera.orientation = new Quaternionf().rotateX(pitch).rotateY((float) Math.PI);
                OutfitWear.picture(true);
                try {
                    minecraft.getEntityRenderDispatcher().submit(scene.figure, camera, 0, scene.lift, 0, pose, out);
                } finally {
                    OutfitWear.picture(false);
                }
            }
            scene.extras.submit(pose, out);
            drawer.renderAllFeatures();
        }

        @Override
        protected void blitTexture(MenuScene scene, GuiRenderState gui) {
            int light = (int) Math.round(Math.clamp(scene.opacity, 0, 1) * 255) * 0x01010101;
            // The picture is always put on the screen at full strength, so its last step is caught and tinted here.
            super.blitTexture(scene, new GuiRenderState() {
                @Override
                public void submitBlitToCurrentLayer(BlitRenderState b) {
                    gui.submitBlitToCurrentLayer(new BlitRenderState(b.pipeline(), b.textureSetup(), b.pose(), b.x0(), b.y0(),
                            b.x1(), b.y1(), b.u0(), b.u1(), b.v0(), b.v1(), light, b.scissorArea(), b.bounds()));
                }
            });
        }
    }
}
