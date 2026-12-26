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
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Draws a knife in the place of a sword: its parts on their hinges, what glows, and what its steel reflects. */
record WeaponKnife(Knife knife, WeaponTexture texture, Where where, boolean bare, boolean shine, boolean glint, Plate front,
                   Plate back) implements NoDataSpecialModelRenderer {
    enum Where {
        HAND, OUTSIDE, ICON
    }

    /** A picture with its light that is screwed onto one side. */
    record Plate(Identifier color, Identifier glow, int width, int height) {
    }

    private static final Identifier ROOM = VistaClient.id("weapon/room");
    /** Lifts light off the surface it lies on. */
    private static final float ABOVE = 0.012F;
    /** How much of the world shows on bare steel seen from the front, on a painted blade and on everything else. */
    private static final float ON_STEEL = 0.62F;
    private static final float ON_PAINT = 0.36F;
    private static final float ON_BODY = 0.42F;
    private static final int SUN = 0xFFF1D6;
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
        float world = where == Where.ICON ? 0 : WorldGloss.mirrored();
        // The lamps of a room would hide the world.
        float bright = shine ? brightness(light) * (1 - 0.4F * world) : 0;
        float sun = world > 0 ? 1.4F * WorldGloss.shine(light) : 0;
        pose.pushPose();
        pose.mulPose(place());
        for (int j = 0; j < placed.length; j++) {
            int joint = j;
            float[] blade = mesh.blade(j);
            float[] body = mesh.body(j);
            double[] m = placed[j];
            pose.pushPose();
            pose.mulPose(new Matrix4f((float) m[0], (float) m[1], 0, 0, (float) -m[1], (float) m[0], 0, 0, 0, 0, 1, 0,
                    (float) m[2], (float) m[3], 0, 1));
            solid(pose, collector, texture.color, blade, light, foil);
            solid(pose, collector, texture.body, body, light, foil);
            if (world > 0) {
                collector.submitCustomGeometry(pose, VistaTexture.MIRROR, (last, out) -> {
                    mirror(last, out, blade, world, bare ? ON_STEEL : ON_PAINT);
                    mirror(last, out, body, world, ON_BODY);
                });
            }
            if (texture.glows() && blade.length > 0) {
                collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(texture.glow),
                        (last, out) -> light(last, out, mesh.lit(joint), 0));
            }
            if (bright > 0) {
                collector.submitCustomGeometry(pose, VistaTexture.light(ROOM), (last, out) -> {
                    light(last, out, blade, bright);
                    light(last, out, body, bright);
                });
            }
            if (sun > 0.02F) {
                collector.submitCustomGeometry(pose, VistaTexture.light(ROOM), (last, out) -> {
                    sun(last, out, blade, sun);
                    sun(last, out, body, sun);
                });
            }
            if (j == knife.plateJoint() && where != Where.ICON) {
                plate(pose, collector, front, 1, light);
                plate(pose, collector, back, -1, light);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private void solid(PoseStack pose, SubmitNodeCollector collector, Identifier picture, float[] part, int light,
                       boolean foil) {
        if (part.length == 0) {
            return;
        }
        collector.submitCustomGeometry(pose, foil && glint ? RenderTypes.entitySolidGlint(picture)
                : RenderTypes.entitySolid(picture), (last, out) -> body(last, out, part, light));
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
            out.addVertex(pose, p[i], p[i + 1], p[i + 2]).setColor(-1).setUv(p[i + 6], p[i + 7])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, p[i + 3], p[i + 4], p[i + 5]);
        }
    }

    /** Adds light to all surfaces: with strength 0 what the finish itself gives off, otherwise a reflection. */
    private void light(PoseStack.Pose pose, VertexConsumer out, float[] p, float strength) {
        Vector3f at = new Vector3f();
        Vector3f face = new Vector3f();
        float[] uv = new float[2];
        for (int i = 0; i < p.length; i += KnifeMesh.STRIDE) {
            float x = p[i] + p[i + 9] * ABOVE;
            float y = p[i + 1] + p[i + 10] * ABOVE;
            float z = p[i + 2] + p[i + 11] * ABOVE;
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
                color = Math.round(Math.min(1, strength * p[i + 8]) * 255) << 24 | 0xFFFFFF;
            }
            out.addVertex(pose, x, y, z).setColor(color).setUv(uv[0], uv[1]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, p[i + 3], p[i + 4], p[i + 5]);
        }
    }

    /** The world around the player on everything that is polished. */
    private static void mirror(PoseStack.Pose pose, VertexConsumer out, float[] p, float strength, float front) {
        // The game draws around the eye, but not yet turned to where it looks.
        Quaternionf turned = Minecraft.getInstance().gameRenderer.mainCamera().rotation().conjugate(new Quaternionf());
        Vector3f at = new Vector3f();
        Vector3f face = new Vector3f();
        float[] uv = new float[2];
        for (int i = 0; i < p.length; i += KnifeMesh.STRIDE) {
            float x = p[i] + p[i + 9] * ABOVE;
            float y = p[i + 1] + p[i + 10] * ABOVE;
            float z = p[i + 2] + p[i + 11] * ABOVE;
            turned.transform(pose.pose().transformPosition(x, y, z, at));
            turned.transform(pose.transformNormal(p[i + 3], p[i + 4], p[i + 5], face));
            float side = KnifeShine.world(at.x, at.y, at.z, face.x, face.y, face.z, uv);
            float much = strength * p[i + 8] * (front + (0.95F - front) * side);
            out.addVertex(pose, x, y, z).setColor(Math.round(Math.min(1, much) * 255) << 24 | 0xFFFFFF).setUv(uv[0], uv[1])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(pose, p[i + 3], p[i + 4], p[i + 5]);
        }
    }

    /** The light in the sky gleams where the steel is turned towards it. */
    private static void sun(PoseStack.Pose pose, VertexConsumer out, float[] p, float strength) {
        Vector3fc to = WorldGloss.light();
        Vector3f at = new Vector3f();
        Vector3f face = new Vector3f();
        float[] much = new float[4];
        for (int i = 0; i < p.length; i += 4 * KnifeMesh.STRIDE) {
            float most = 0;
            for (int c = 0; c < 4; c++) {
                int k = i + c * KnifeMesh.STRIDE;
                pose.pose().transformPosition(p[k], p[k + 1], p[k + 2], at);
                pose.transformNormal(p[k + 3], p[k + 4], p[k + 5], face);
                much[c] = strength * p[k + 8]
                        * KnifeShine.sun(at.x, at.y, at.z, face.x, face.y, face.z, to.x(), to.y(), to.z());
                most = Math.max(most, much[c]);
            }
            for (int c = 0; c < 4 && most > 0.02F; c++) {
                int k = i + c * KnifeMesh.STRIDE;
                out.addVertex(pose, p[k] + p[k + 9] * ABOVE, p[k + 1] + p[k + 10] * ABOVE, p[k + 2] + p[k + 11] * ABOVE)
                        .setColor(Math.round(Math.min(1, much[c]) * 255) << 24 | SUN)
                        .setUv(KnifeShine.BRIGHT_U, KnifeShine.BRIGHT_V).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, p[k + 3], p[k + 4], p[k + 5]);
            }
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
