package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vinixy.vista.core.FinishPaint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Vector3f;

/** A band of light that runs over a flat weapon when you or the weapon turn. It lights whole pixels of the item. */
public final class WeaponShine {
    private static final Identifier WHITE = VistaClient.id("weapon/white");
    /** Pixels along one side of the item. */
    private static final int GRID = 32;
    private static final float FRONT = 8.5F / 16 + 0.0016F;
    private static final float BACK = 7.5F / 16 - 0.0016F;
    private static boolean uploaded;

    private final boolean[] solid = new boolean[GRID * GRID];
    private final boolean mirrored;

    WeaponShine(FinishPaint paint) {
        mirrored = paint.mirrored();
        int step = paint.size() / GRID;
        for (int i = 0; i < solid.length; i++) {
            solid[i] = paint.solid(i % GRID * step + step / 2, i / GRID * step + step / 2);
        }
    }

    public void submit(PoseStack pose, SubmitNodeCollector collector) {
        if (!uploaded) {
            uploaded = true;
            Pictures.upload(WHITE, new int[] {-1}, 1, 1, false);
        }
        Vector3f face = pose.last().transformNormal(0, 0, 1, new Vector3f());
        var camera = Minecraft.getInstance().gameRenderer.mainCamera();
        double turn = camera.yRot() / 75.0 + camera.xRot() / 60.0 + face.x * 0.9 + face.y * 0.7;
        // Most of the time the light is somewhere beside the weapon.
        double middle = (turn - Math.floor(turn)) * GRID * 4.6 - GRID * 0.7;
        if (middle > GRID * 2.3) {
            return;
        }
        collector.submitCustomGeometry(pose, VistaTexture.light(WHITE), (last, out) -> draw(last, out, middle));
    }

    private void draw(PoseStack.Pose pose, VertexConsumer out, double middle) {
        for (int i = 0; i < solid.length; i++) {
            if (!solid[i]) {
                continue;
            }
            int x = i % GRID;
            int y = i / GRID;
            double along = (mirrored ? GRID - 1 - x : x) + GRID - 1 - y + (mirrored ? GRID - 1 - x : x) * 0.35;
            double off = along - middle;
            double strength = Math.abs(off) <= 1.5 ? 0.6 : Math.abs(off) <= 2.7 ? 0.24 
                    : Math.abs(off - 5.5) <= 0.7 ? 0.3 : 0;
            if (strength > 0) {
                int argb = (int) (strength * 255) << 24 | 0xFFF8EC;
                quad(pose, out, x, y, FRONT, 1, argb);
                quad(pose, out, x, y, BACK, -1, argb);
            }
        }
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, int x, int y, float z, int side, int argb) {
        for (int k = 0; k < 4; k++) {
            int right = k == 1 || k == 2 ? 1 : 0;
            int up = k / 2;
            out.addVertex(pose, (x + right) / (float) GRID, 1 - (y + 1 - up) / (float) GRID, z).setColor(argb)
                    .setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(pose, 0, 0, side);
        }
    }
}
