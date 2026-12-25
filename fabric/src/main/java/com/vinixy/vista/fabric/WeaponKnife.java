package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.KnifeMesh;
import com.vinixy.vista.core.KnifeModel;
import com.vinixy.vista.core.KnifeShine;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Draws a knife in the place of a sword: its parts on their hinges, what glows, and what its steel reflects. */
record WeaponKnife(Knife knife, WeaponTexture texture, Where where, boolean shine, boolean glint, Plate front, Plate back)
        implements NoDataSpecialModelRenderer {
    enum Where {
        HAND, OUTSIDE, ICON
    }

    /** A picture with its light that is screwed onto one side. */
    record Plate(Identifier color, Identifier glow, int width, int height) {
    }

    private static final Identifier ROOM = VistaClient.id("weapon/room");
    /** Lifts light off the surface it lies on. */
    private static final float ABOVE = 0.012F;
    private static boolean uploaded;

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (!uploaded) {
            uploaded = true;
            Pictures.upload(ROOM, KnifeShine.pixels(), KnifeShine.SIZE, KnifeShine.SIZE, true);
        }
        double[] hinges = where == Where.HAND ? WeaponLook.hinges() : new double[2];
        double[][] placed = knife.placed(hinges[0], hinges[1]);
        KnifeMesh mesh = KnifeModel.of(knife);
        float bright = shine ? brightness(light) : 0;
        pose.pushPose();
        pose.mulPose(place());
        for (int j = 0; j < placed.length; j++) {
            float[] part = mesh.part(j);
            double[] m = placed[j];
            pose.pushPose();
            pose.mulPose(new Matrix4f((float) m[0], (float) m[1], 0, 0, (float) -m[1], (float) m[0], 0, 0, 0, 0, 1, 0,
                    (float) m[2], (float) m[3], 0, 1));
            collector.submitCustomGeometry(pose, foil && glint ? RenderTypes.entitySolidGlint(texture.color)
                    : RenderTypes.entitySolid(texture.color), (last, out) -> body(last, out, part, light));
            if (texture.glows()) {
                collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(texture.glow),
                        (last, out) -> light(last, out, part, 0));
            }
            if (bright > 0) {
                collector.submitCustomGeometry(pose, VistaTexture.light(ROOM), (last, out) -> light(last, out, part, bright));
            }
            if (j == knife.plateJoint() && where != Where.ICON) {
                plate(pose, collector, front, 1, light);
                plate(pose, collector, back, -1, light);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    /** The knife in the square of an item, leaning like a sword. */
    private Matrix4f place() {
        double[] p = KnifeModel.place(knife, where != Where.ICON, where == Where.OUTSIDE ? 1.35 : 1);
        return new Matrix4f().translation((float) p[3], (float) p[4], 0.5F).rotateZ((float) Math.toRadians(-45))
                .scale((float) p[0]).translate((float) -p[1], (float) -p[2], 0);
    }

    /** Steel in a dark cave has nothing to reflect. */
    private float brightness(int light) {
        if (where == Where.ICON) {
            return 0.7F;
        }
        var level = Minecraft.getInstance().level;
        int sky = LightCoordsUtil.sky(light) - (level == null ? 0 : level.getSkyDarken());
        float most = Math.max(LightCoordsUtil.block(light), sky) / 15F;
        return 0.06F + 0.84F * Math.max(0, most) * Math.max(0, most);
    }

    private static void body(PoseStack.Pose pose, VertexConsumer out, float[] p, int light) {
        for (int i = 0; i < p.length; i += KnifeMesh.STRIDE) {
            int grey = Math.round(p[i + 8] * 255);
            out.addVertex(pose, p[i], p[i + 1], p[i + 2]).setColor(0xFF000000 | grey * 0x010101).setUv(p[i + 6], p[i + 7])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, p[i + 3], p[i + 4], p[i + 5]);
        }
    }

    /** Adds light to all surfaces: with strength 0 what the finish itself gives off, otherwise a reflection. */
    private void light(PoseStack.Pose pose, VertexConsumer out, float[] p, float strength) {
        Vector3f at = new Vector3f();
        Vector3f face = new Vector3f();
        float[] uv = new float[2];
        for (int i = 0; i < p.length; i += KnifeMesh.STRIDE) {
            float x = p[i] + p[i + 10] * ABOVE;
            float y = p[i + 1] + p[i + 11] * ABOVE;
            float z = p[i + 2] + p[i + 12] * ABOVE;
            int color = -1;
            uv[0] = p[i + 6];
            uv[1] = p[i + 7];
            if (strength > 0) {
                pose.transformNormal(p[i + 3], p[i + 4], p[i + 5], face);
                if (where == Where.ICON) {
                    at.set(0, 0, -1);
                } else {
                    pose.pose().transformPosition(x, y, z, at);
                }
                KnifeShine.place(at.x, at.y, at.z, face.x, face.y, face.z, uv);
                color = Math.round(Math.min(1, strength * p[i + 9]) * 255) << 24 | 0xFFFFFF;
            }
            out.addVertex(pose, x, y, z).setColor(color).setUv(uv[0], uv[1]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, p[i + 3], p[i + 4], p[i + 5]);
        }
    }

    private void plate(PoseStack pose, SubmitNodeCollector collector, Plate plate, int side, int light) {
        if (plate == null) {
            return;
        }
        collector.submitCustomGeometry(pose, RenderTypes.entitySolid(plate.color), (last, out) -> sheet(last, out, plate, side, light));
        collector.submitCustomGeometry(pose, VistaTexture.light(plate.glow),
                (last, out) -> sheet(last, out, plate, side, LightCoordsUtil.FULL_BRIGHT));
    }

    private void sheet(PoseStack.Pose pose, VertexConsumer out, Plate plate, int side, int light) {
        double[] p = knife.plate();
        // Read from the tip towards the handle, like the plates on swords.
        float half = (float) p[3] / 2;
        float high = Math.min(half * plate.height / plate.width, (float) p[4] / 2);
        for (int k = 0; k < 4; k++) {
            float u = k == 1 || k == 2 ? 1 : 0;
            float v = k < 2 ? 1 : 0;
            float along = u * 2 - 1;
            float up = 1 - v * 2;
            out.addVertex(pose, (float) p[0] + side * up * high, (float) p[1] - along * half, side * (float) p[2])
                    .setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, side);
        }
    }

    @Override
    public void getExtents(Consumer<Vector3fc> out) {
        double[] b = KnifeModel.bounds(knife);
        Matrix4f place = place();
        for (int i = 0; i < 8; i++) {
            out.accept(place.transformPosition(new Vector3f((float) b[i % 2 * 3], (float) b[1 + i / 2 % 2 * 3],
                    (float) b[2 + i / 4 * 3])));
        }
    }
}
