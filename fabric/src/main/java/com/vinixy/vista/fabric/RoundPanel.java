package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.vinixy.vista.core.Atlas;
import com.vinixy.vista.core.Atlas.Sprite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.joml.Matrix3x2f;

/**
 * A rectangle with round corners as a single piece. The game compares every piece of a picture with those before it to find
 * out what covers what, so seven pieces for each panel cost far more than drawing them.
 *
 * @param second the colour at the other end, below or on the right
 * @param across whether the colours go from left to right
 * @param foot whether the lower corners are round too
 */
record RoundPanel(TextureSetup textureSetup, Matrix3x2f pose, int x, int y, int width, int height, int r, int first, int second,
        boolean across, boolean foot, ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
    private static final float WHITE_U = Sprite.SOLID.u(0.5);
    private static final float WHITE_V = Sprite.SOLID.v(0.5);

    static void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int r, int first, int second,
            boolean across, boolean foot) {
        ScreenRectangle clip = graphics.scissorStack.peek();
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle place = new ScreenRectangle(x, y, width, height).transformMaxBounds(pose);
        ScreenRectangle seen = clip == null ? place : clip.intersection(place);
        if (seen == null) {
            return;
        }
        AbstractTexture atlas = Minecraft.getInstance().getTextureManager().getTexture(VistaTexture.ID);
        TextureSetup texture = TextureSetup.singleTexture(atlas.getTextureView(), atlas.getSampler());
        graphics.guiRenderState.addGuiElement(
                new RoundPanel(texture, pose, x, y, width, height, r, first, second, across, foot, clip, seen));
    }

    @Override
    public RenderPipeline pipeline() {
        return RenderPipelines.GUI_TEXTURED;
    }

    @Override
    public void buildVertices(VertexConsumer out) {
        int right = x + width;
        int bottom = y + height;
        int low = foot ? bottom - r : bottom;
        for (int i = 0; i < (foot ? 4 : 2); i++) {
            boolean end = across ? i % 2 == 1 : i > 1;
            corner(out, i, i % 2 == 0 ? x : right - r, i < 2 ? y : bottom - r, end ? second : first);
        }
        if (across) {
            plain(out, x, y + r, x + r, low, first, first);
            plain(out, right - r, y + r, right, low, second, second);
            plain(out, x + r, y, right - r, bottom, first, second);
        } else {
            plain(out, x + r, y, right - r, y + r, first, first);
            plain(out, x + r, bottom - r, right - r, bottom, second, second);
            plain(out, x, y + r, right, bottom - r, first, second);
        }
    }

    private void corner(VertexConsumer out, int i, int left, int top, int argb) {
        Sprite s = Sprite.DISC;
        float half = s.width / 2f / Atlas.SIZE;
        float u = (float) s.x / Atlas.SIZE + i % 2 * half;
        float v = (float) s.y / Atlas.SIZE + i / 2 * half;
        point(out, left, top, u, v, argb);
        point(out, left, top + r, u, v + half, argb);
        point(out, left + r, top + r, u + half, v + half, argb);
        point(out, left + r, top, u + half, v, argb);
    }

    private void plain(VertexConsumer out, int left, int top, int right, int bottom, int from, int to) {
        if (right <= left || bottom <= top) {
            return;
        }
        point(out, left, top, WHITE_U, WHITE_V, from);
        point(out, left, bottom, WHITE_U, WHITE_V, across ? from : to);
        point(out, right, bottom, WHITE_U, WHITE_V, to);
        point(out, right, top, WHITE_U, WHITE_V, across ? to : from);
    }

    private void point(VertexConsumer out, int px, int py, float u, float v, int argb) {
        out.addVertexWith2DPose(pose, px, py).setUv(u, v).setColor(argb);
    }
}
