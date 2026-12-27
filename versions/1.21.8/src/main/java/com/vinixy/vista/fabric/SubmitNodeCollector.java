package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

/**
 * Newer versions of the game collect everything first and then draw it in order. Before 1.21.9 it draws each thing at
 * once, so a light on one player would vanish behind the hat of the next. This collects what the client draws itself,
 * for the whole world, a hand or a picture, and draws it when the game is done with its own things.
 */
public final class SubmitNodeCollector {
    /** Draws the shape of something. The place is the one it had when it was handed in. */
    public interface CustomGeometryRenderer {
        void render(PoseStack.Pose pose, VertexConsumer out);
    }

    private static final int ORDERS = 4;
    /** What is being drawn now, or null outside of all of it. */
    private static SubmitNodeCollector open;

    private final List<List<Consumer<MultiBufferSource>>> waiting = new ArrayList<>();
    private MultiBufferSource source;
    private int order;

    private SubmitNodeCollector() {
        for (int i = 0; i < ORDERS; i++) {
            waiting.add(new ArrayList<>());
        }
    }

    /** From here on everything waits for "end". */
    public static SubmitNodeCollector begin(MultiBufferSource source) {
        open = new SubmitNodeCollector();
        open.source = source;
        return open;
    }

    /** Draws what has come together, after everything the game has not put on the screen yet. */
    public static void end(MultiBufferSource.BufferSource source) {
        SubmitNodeCollector done = open;
        open = null;
        if (done != null && done.waiting.stream().anyMatch(list -> !list.isEmpty())) {
            source.endBatch();
            done.flush(source);
            source.endBatch();
        }
    }

    /** Hands in something for what is being drawn, or draws it at once when nothing waits. */
    public static void draw(MultiBufferSource source, Consumer<SubmitNodeCollector> work) {
        SubmitNodeCollector now = open == null ? new SubmitNodeCollector() : open;
        MultiBufferSource before = now.source;
        now.source = source;
        work.accept(now);
        now.source = before;
        if (now != open) {
            // Items wait in the game's buffers and would cover what is drawn on them.
            if (source instanceof MultiBufferSource.BufferSource all) {
                all.endBatch();
            }
            now.flush(source);
        }
    }

    private void flush(MultiBufferSource into) {
        waiting.forEach(list -> list.forEach(drawing -> drawing.accept(into)));
    }

    public SubmitNodeCollector order(int next) {
        order = next;
        return this;
    }

    private void later(Consumer<MultiBufferSource> drawing) {
        waiting.get(order).add(drawing);
        order = 0;
    }

    public void submitCustomGeometry(PoseStack pose, RenderType type, CustomGeometryRenderer shape) {
        PoseStack.Pose place = pose.last().copy();
        later(into -> shape.render(place, into.getBuffer(type)));
    }

    public void submitText(PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode,
                           int light, int color, int background, int outline) {
        Matrix4f place = new Matrix4f(pose.last().pose());
        later(into -> Minecraft.getInstance().font.drawInBatch(text, x, y, color, shadow, place, into, mode, background, light));
    }

    // The game uses one state for all players, so models are drawn right away.

    public <S extends EntityRenderState> void submitModel(EntityModel<? super S> model, S state, PoseStack pose, RenderType type,
                                                          int light, int overlay, int outline, Object cracks) {
        model.setupAnim(state);
        model.renderToBuffer(pose, source.getBuffer(type), light, overlay);
    }

    public void submitModelPart(ModelPart part, PoseStack pose, RenderType type, int light, int overlay, Object sprite) {
        part.render(pose, source.getBuffer(type), light, overlay);
    }

    public void submitModelPart(ModelPart part, PoseStack pose, RenderType type, int light, int overlay, Object sprite,
                                boolean sheeted, boolean glint, int tint, Object cracks, int outline) {
        part.render(pose, ItemRenderer.getFoilBuffer(source, type, sheeted, glint), light, overlay, tint);
    }
}
