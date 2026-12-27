package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vinixy.vista.core.KnifeMesh;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A part of a knife where the game draws it. Its picture and all the light on it are drawn one after another in the same
 * place, and its surfaces share their corners, so each corner is placed only once.
 */
final class KnifeCast {
    /** From where a knife is looked at: its surfaces that face away from there are hidden behind the others. */
    enum Eye {
        /** The game's camera, which everything is drawn around. */
        HERE,
        /** The same for an arm of your own, most of which lies beside the screen and is left out. */
        OWN,
        /** Straight ahead, as for icons. */
        FLAT,
        ANYWHERE
    }

    /** Lifts light off the surface it lies on. */
    private static final float ABOVE = 0.012F;
    /** How far you can see up and down at a distance of 1. The game shows 0.7 of it, and other mods can make it wider. */
    private static final float VIEW = 1.5F;
    /** Numbers for each corner: where it is and the direction its surface faces there. */
    static final int CORNER = 6;

    /** For each part how it lies there and how light lies on it. The parts of all knives stay loaded too. */
    private static final Map<KnifeMesh.Part, KnifeCast[]> KNOWN = new IdentityHashMap<>();
    /** What the pass that is being drawn gives each corner. */
    private static int[] colors = new int[0];
    private static float[] places = new float[0];
    private static boolean[] bright = new boolean[0];

    private final float[] part;
    private final float above;
    /** Which corner each corner of a surface is, and where the part has each of them first. */
    private final int[] quads;
    private final int[] firsts;
    private final Matrix4f place = new Matrix4f();
    private Eye eye;
    /** The shape of the screen, and the directions to its inside from each of its four sides. */
    private float wide;
    private final Vector3f[] sides = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
    /** Which corners belong to a surface that can be seen, and those surfaces. */
    final boolean[] seen;
    private final int[] shown;
    private int showing;
    final float[] at;

    private KnifeCast(KnifeMesh.Part of, float above) {
        part = of.all();
        this.above = above;
        quads = of.same();
        firsts = of.firsts();
        seen = new boolean[firsts.length];
        shown = new int[quads.length / 4];
        at = new float[firsts.length * CORNER];
    }

    /** The part itself, or the light on it. */
    static KnifeCast of(KnifeMesh.Part part, PoseStack.Pose pose, Eye eye, boolean light) {
        KnifeCast cast = KNOWN.computeIfAbsent(part, p -> new KnifeCast[] {new KnifeCast(p, 0), new KnifeCast(p, ABOVE)})[light ? 1 : 0];
        float wide = eye == Eye.OWN ? (float) Minecraft.getInstance().getWindow().getWidth()
                / Math.max(1, Minecraft.getInstance().getWindow().getHeight()) : 0;
        if (cast.eye != eye || cast.wide != wide || !cast.place.equals(pose.pose())) {
            cast.eye = eye;
            cast.wide = wide;
            cast.place.set(pose.pose());
            cast.move(pose.normal());
        }
        if (colors.length < cast.firsts.length) {
            colors = new int[cast.firsts.length];
            places = new float[colors.length * 2];
            bright = new boolean[colors.length];
        }
        return cast;
    }

    /** The corners of a part are somewhere else now. */
    static void changed(KnifeMesh.Part part) {
        KnifeCast[] casts = KNOWN.get(part);
        if (casts != null) {
            casts[0].eye = null;
            casts[1].eye = null;
        }
    }

    private void move(Matrix3f turn) {
        for (int c = 0; c < firsts.length; c++) {
            int i = firsts[c];
            float x = part[i] + part[i + 9] * above;
            float y = part[i + 1] + part[i + 10] * above;
            float z = part[i + 2] + part[i + 11] * above;
            at[c * CORNER] = place.m00() * x + place.m10() * y + place.m20() * z + place.m30();
            at[c * CORNER + 1] = place.m01() * x + place.m11() * y + place.m21() * z + place.m31();
            at[c * CORNER + 2] = place.m02() * x + place.m12() * y + place.m22() * z + place.m32();
        }
        Arrays.fill(seen, false);
        showing = 0;
        if (eye == Eye.OWN) {
            Quaternionf looks = Minecraft.getInstance().gameRenderer.mainCamera().rotation();
            for (int s = 0; s < 4; s++) {
                float way = s % 2 * 2 - 1;
                sides[s].set(s < 2 ? way : 0, s < 2 ? 0 : way, s < 2 ? -VIEW * wide : -VIEW).rotate(looks);
            }
        }
        // Turning something inside out also turns the way its corners go around.
        float hand = place.determinant3x3() < 0 ? -1 : 1;
        for (int q = 0; q < shown.length; q++) {
            int a = quads[q * 4];
            int b = quads[q * 4 + 1];
            int c = quads[q * 4 + 2];
            int d = quads[q * 4 + 3];
            if (eye == Eye.ANYWHERE || (towards(a, b, c) * hand > 0 || towards(c, d, a) * hand > 0)
                    && (eye != Eye.OWN || !beside(a, b, c, d))) {
                shown[showing++] = q;
                seen[a] = true;
                seen[b] = true;
                seen[c] = true;
                seen[d] = true;
            }
        }
        for (int c = 0; c < firsts.length; c++) {
            if (seen[c]) {
                int i = firsts[c] + 3;
                float x = turn.m00() * part[i] + turn.m10() * part[i + 1] + turn.m20() * part[i + 2];
                float y = turn.m01() * part[i] + turn.m11() * part[i + 1] + turn.m21() * part[i + 2];
                float z = turn.m02() * part[i] + turn.m12() * part[i + 1] + turn.m22() * part[i + 2];
                float unit = 1 / (float) Math.sqrt(x * x + y * y + z * z);
                at[c * CORNER + 3] = x * unit;
                at[c * CORNER + 4] = y * unit;
                at[c * CORNER + 5] = z * unit;
            }
        }
    }

    /** More than 0 when three corners turn towards the eye. */
    private float towards(int first, int second, int third) {
        int a = first * CORNER;
        int b = second * CORNER;
        int c = third * CORNER;
        float ax = at[b] - at[a];
        float ay = at[b + 1] - at[a + 1];
        float az = at[b + 2] - at[a + 2];
        float bx = at[c] - at[a];
        float by = at[c + 1] - at[a + 1];
        float bz = at[c + 2] - at[a + 2];
        float flat = ax * by - ay * bx;
        return eye == Eye.FLAT ? flat
                : -((ay * bz - az * by) * at[a] + (az * bx - ax * bz) * at[a + 1] + flat * at[a + 2]);
    }

    /** Whether a whole surface lies beyond one side of the screen. */
    private boolean beside(int a, int b, int c, int d) {
        for (Vector3f side : sides) {
            if (inside(side, a) < 0 && inside(side, b) < 0 && inside(side, c) < 0 && inside(side, d) < 0) {
                return true;
            }
        }
        return false;
    }

    private float inside(Vector3f side, int corner) {
        int i = corner * CORNER;
        return side.x * at[i] + side.y * at[i + 1] + side.z * at[i + 2];
    }

    int corners() {
        return firsts.length;
    }

    /** Where a corner is on the surface itself, below the light. */
    Vector3f under(int corner, Vector3f out) {
        int i = firsts[corner];
        return place.transformPosition(part[i], part[i + 1], part[i + 2], out);
    }

    /** How much of its surroundings a corner mirrors. */
    float mirrors(int corner) {
        return part[firsts[corner] + 8];
    }

    /** What a corner gets in the pass that is drawn next. */
    void light(int corner, float much, int color, float u, float v) {
        colors[corner] = Math.round(Math.min(1, much) * 255) << 24 | color;
        bright[corner] = much > 0.02F;
        places[corner * 2] = u;
        places[corner * 2 + 1] = v;
    }

    /** Draws the light that every corner was given. Where there is hardly any, it can be left out. */
    void lights(VertexConsumer out, int light, boolean all) {
        for (int s = 0; s < showing; s++) {
            int q = shown[s] * 4;
            if (all || bright[quads[q]] || bright[quads[q + 1]] || bright[quads[q + 2]] || bright[quads[q + 3]]) {
                for (int c = q; c < q + 4; c++) {
                    int own = quads[c];
                    corner(out, own, colors[own], places[own * 2], places[own * 2 + 1], light);
                }
            }
        }
    }

    /** Draws the part with its own picture. */
    void picture(VertexConsumer out, int light) {
        for (int s = 0; s < showing; s++) {
            for (int c = shown[s] * 4; c < shown[s] * 4 + 4; c++) {
                corner(out, quads[c], -1, part[c * KnifeMesh.STRIDE + 6], part[c * KnifeMesh.STRIDE + 7], light);
            }
        }
    }

    private void corner(VertexConsumer out, int corner, int color, float u, float v, int light) {
        int i = corner * CORNER;
        Corner.put(out, at[i], at[i + 1], at[i + 2], color, u, v, light, at[i + 3], at[i + 4], at[i + 5]);
    }
}
