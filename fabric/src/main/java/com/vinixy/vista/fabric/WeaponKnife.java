package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.KnifeMesh;
import com.vinixy.vista.core.KnifeModel;
import com.vinixy.vista.core.KnifeShine;
import com.vinixy.vista.fabric.KnifeCast.Eye;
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
        HAND, OUTSIDE, OUTSIDE_LEFT, ICON
    }

    /** A picture with its light that is screwed onto one side. */
    record Plate(Identifier color, Identifier glow, int width, int height) {
    }

    static final Identifier ROOM = VistaClient.id("weapon/room");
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
        float bright = shine ? (where == Where.ICON ? 0.7F : brightness(light)) * (1 - 0.4F * world) : 0;
        float sun = world > 0 ? 1.4F * WorldGloss.shine(light) : 0;
        // In the interface a player is drawn without an eye that everything is seen from.
        Eye eye = where == Where.ICON ? Eye.FLAT : OutfitWear.inPicture() ? Eye.ANYWHERE : Eye.HERE;
        pose.pushPose();
        pose.mulPose(place());
        if (where == Where.HAND) {
            WeaponHand.reach(pose, knife);
            WeaponHand.submit(pose, collector, knife, light, world, bright, sun);
        }
        for (int j = 0; j < placed.length; j++) {
            int joint = j;
            KnifeMesh.Part blade = mesh.blade(j);
            KnifeMesh.Part body = mesh.body(j);
            double[] m = placed[j];
            pose.pushPose();
            pose.mulPose(new Matrix4f((float) m[0], (float) m[1], 0, 0, (float) -m[1], (float) m[0], 0, 0, 0, 0, 1, 0,
                    (float) m[2], (float) m[3], 0, 1));
            solid(pose, collector, texture.color, blade, light, foil);
            solid(pose, collector, texture.body, body, light, foil);
            if (world > 0) {
                collector.submitCustomGeometry(pose, VistaTexture.MIRROR, (last, out) -> {
                    mirror(last, out, blade, eye, world, bare ? ON_STEEL : ON_PAINT);
                    mirror(last, out, body, eye, world, ON_BODY);
                });
            }
            if (texture.glows() && blade.all().length > 0) {
                collector.submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(texture.glow),
                        (last, out) -> KnifeCast.of(mesh.lit(joint), last, eye, KnifeCast.Layer.GLOW)
                                .picture(out, LightCoordsUtil.FULL_BRIGHT));
            }
            if (bright > 0) {
                collector.submitCustomGeometry(pose, VistaTexture.light(ROOM), (last, out) -> {
                    light(last, out, blade, eye, bright);
                    light(last, out, body, eye, bright);
                });
            }
            if (sun > 0.02F) {
                collector.submitCustomGeometry(pose, VistaTexture.light(ROOM), (last, out) -> {
                    sun(last, out, blade, eye, sun);
                    sun(last, out, body, eye, sun);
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

    private void solid(PoseStack pose, SubmitNodeCollector collector, Identifier picture, KnifeMesh.Part part, int light,
                       boolean foil) {
        if (part.all().length == 0) {
            return;
        }
        // Seen from outside it also throws a shadow with some shaders, and the sun looks from somewhere else.
        Eye eye = where == Where.HAND ? Eye.HERE : where == Where.ICON ? Eye.FLAT : Eye.ANYWHERE;
        collector.submitCustomGeometry(pose, foil && glint ? RenderTypes.entitySolidGlint(picture)
                : RenderTypes.entitySolid(picture), (last, out) -> itself(last, out, part, eye, light));
    }

    static void itself(PoseStack.Pose pose, VertexConsumer out, KnifeMesh.Part part, Eye eye, int light) {
        KnifeCast.of(part, pose, eye, KnifeCast.Layer.ITSELF).picture(out, light);
    }

    /** The knife in the square of an item, leaning like a sword. */
    private Matrix4f place() {
        boolean outside = where == Where.OUTSIDE || where == Where.OUTSIDE_LEFT;
        double[] hold = outside ? KnifeModel.hold(knife, where == Where.OUTSIDE_LEFT) : new double[] {0, 0, 0, 1};
        double[] p = KnifeModel.place(knife, where != Where.ICON, hold[3]);
        return new Matrix4f().translation((float) p[3], (float) p[4], 0.5F).rotateZ((float) Math.toRadians(hold[0] - 45))
                .rotateX((float) Math.toRadians(hold[1])).rotateY((float) Math.toRadians(hold[2]))
                .scale((float) p[0]).translate((float) -p[1], (float) -p[2], 0);
    }

    /** Steel in a dark cave has nothing to reflect. */
    static float brightness(int light) {
        var level = Minecraft.getInstance().level;
        int sky = LightCoordsUtil.sky(light) - (level == null ? 0 : level.getSkyDarken());
        float most = Math.max(LightCoordsUtil.block(light), sky) / 15F;
        return 0.06F + 0.84F * Math.max(0, most) * Math.max(0, most);
    }

    /** Adds a reflection of the room to all surfaces. */
    static void light(PoseStack.Pose pose, VertexConsumer out, KnifeMesh.Part p, Eye eye, float strength) {
        KnifeCast cast = KnifeCast.of(p, pose, eye, KnifeCast.Layer.LIGHT);
        float[] at = cast.at;
        float[] uv = new float[2];
        for (int c = 0; c < cast.corners(); c++) {
            if (cast.seen[c]) {
                int i = c * KnifeCast.CORNER;
                if (eye == Eye.FLAT) {
                    KnifeShine.place(0, 0, -1, at[i + 3], at[i + 4], at[i + 5], uv);
                } else {
                    KnifeShine.place(at[i], at[i + 1], at[i + 2], at[i + 3], at[i + 4], at[i + 5], uv);
                }
                cast.light(c, strength * cast.mirrors(c), 0xFFFFFF, uv[0], uv[1]);
            }
        }
        // A glove is mostly cloth, which mirrors nothing.
        cast.lights(out, LightCoordsUtil.FULL_BRIGHT, eye != Eye.OWN);
    }

    /** The world around the player on everything that is polished. */
    static void mirror(PoseStack.Pose pose, VertexConsumer out, KnifeMesh.Part p, Eye eye, float strength, float front) {
        // The game draws around the eye, but not yet turned to where it looks.
        Quaternionf turned = Minecraft.getInstance().gameRenderer.mainCamera().rotation().conjugate(new Quaternionf());
        KnifeCast cast = KnifeCast.of(p, pose, eye, KnifeCast.Layer.LIGHT);
        Vector3f at = new Vector3f();
        Vector3f face = new Vector3f();
        float[] uv = new float[2];
        for (int c = 0; c < cast.corners(); c++) {
            if (cast.seen[c]) {
                int i = c * KnifeCast.CORNER;
                turned.transform(at.set(cast.at[i], cast.at[i + 1], cast.at[i + 2]));
                turned.transform(face.set(cast.at[i + 3], cast.at[i + 4], cast.at[i + 5]));
                float side = KnifeShine.world(at.x, at.y, at.z, face.x, face.y, face.z, uv);
                cast.light(c, strength * cast.mirrors(c) * (front + (0.95F - front) * side), 0xFFFFFF, uv[0], uv[1]);
            }
        }
        cast.lights(out, LightCoordsUtil.FULL_BRIGHT, eye != Eye.OWN);
    }

    /** The light in the sky gleams where the steel is turned towards it. */
    static void sun(PoseStack.Pose pose, VertexConsumer out, KnifeMesh.Part p, Eye eye, float strength) {
        Vector3fc to = WorldGloss.light();
        KnifeCast cast = KnifeCast.of(p, pose, eye, KnifeCast.Layer.LIGHT);
        Vector3f at = new Vector3f();
        for (int c = 0; c < cast.corners(); c++) {
            if (cast.seen[c]) {
                int i = c * KnifeCast.CORNER;
                cast.under(c, at);
                cast.light(c, strength * cast.mirrors(c) * KnifeShine.sun(at.x, at.y, at.z, cast.at[i + 3], cast.at[i + 4],
                        cast.at[i + 5], to.x(), to.y(), to.z()), SUN, KnifeShine.BRIGHT_U, KnifeShine.BRIGHT_V);
            }
        }
        cast.lights(out, LightCoordsUtil.FULL_BRIGHT, false);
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
