package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vinixy.vista.core.Atlas;
import com.vinixy.vista.core.Brush;
import com.vinixy.vista.core.KnifeShine;
import com.vinixy.vista.core.Mould;
import com.vinixy.vista.core.Region;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4f;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/**
 * Catches quads while something is drawn once and hands them to the game later, one batch per material. Everything
 * lands in plain arrays that are used again, because tens of thousands of corners can come through here every frame.
 */
final class OutfitMesh {
    /** The world's light at a place seen from the camera, for things that are spread out. */
    interface Lamp {
        int at(double x, double y, double z);
    }

    /** Tells whether a piece of a texture has pixels you can partly see through. */
    interface Veil {
        boolean covers(float u0, float v0, float u1, float v1);
    }

    static final int FULL_BRIGHT = 0xF000F0;
    private static final List<OutfitMesh> POOL = new ArrayList<>();
    private static final int POOL_SIZE = 8;
    static final int SUN = 0xFFF1D6;
    private static long frame;

    /** Matter that hides what is behind it, matter to look through, and light on the texture of each kind. */
    final Batch solid = new Batch();
    final Batch sheer = new Batch();
    final Batch shine = new Batch();
    final Batch soft = new Batch();
    /** The world around the player on metal, lacquer and glass. */
    final Batch world = new Batch();
    /** Whole models, which are solid too. */
    final OutfitCasts casts = new OutfitCasts();

    /** Which solid quads are polished: their numbers and colours, and how much each corner reflects. */
    private int[] steel = new int[128];
    private float[] steelMuch = new float[256];
    private int steelCount;
    private final Matrix4f place = new Matrix4f();
    /** Turning something inside out also turns the direction its sides face. */
    private float facing = 1;
    /** Below this height, in blocks downwards, things are laid backwards as if on a saddle. */
    private double seat = Double.MAX_VALUE;
    private int light;
    private Lamp lamp;
    private long used;

    OutfitMesh() {
    }

    static void nextFrame() {
        frame++;
    }

    static long frame() {
        return frame;
    }

    /** An empty one. What was drawn into it this frame and the last one is left alone, as it may still be waiting. */
    static OutfitMesh take(int light, Lamp lamp) {
        OutfitMesh oldest = null;
        for (OutfitMesh m : POOL) {
            if (oldest == null || m.used < oldest.used) {
                oldest = m;
            }
        }
        if (oldest == null || frame - oldest.used < 2 && POOL.size() < POOL_SIZE) {
            oldest = new OutfitMesh();
            POOL.add(oldest);
        }
        oldest.used = frame;
        oldest.clear(light, lamp);
        return oldest;
    }

    void clear(int light, Lamp lamp) {
        this.light = light;
        this.lamp = lamp;
        seat = Double.MAX_VALUE;
        solid.count = 0;
        sheer.count = 0;
        shine.count = 0;
        soft.count = 0;
        world.count = 0;
        casts.clear(light);
        steelCount = 0;
    }

    /** Takes everything that was drawn along, without drawing it again. way may turn and shift but not stretch. */
    void move(Matrix4f way) {
        for (Batch b : new Batch[] {solid, sheer, shine, soft}) {
            move(way, b.floats, b.count * Batch.FLOATS, 8, 5);
        }
        casts.move(way);
    }

    /** Every corner takes so many numbers. Its place comes first, and the direction it faces begins at normal. */
    static void move(Matrix4f m, float[] corners, int end, int step, int normal) {
        float m00 = m.m00();
        float m01 = m.m01();
        float m02 = m.m02();
        float m10 = m.m10();
        float m11 = m.m11();
        float m12 = m.m12();
        float m20 = m.m20();
        float m21 = m.m21();
        float m22 = m.m22();
        float m30 = m.m30();
        float m31 = m.m31();
        float m32 = m.m32();
        for (int i = 0; i < end; i += step) {
            float x = corners[i];
            float y = corners[i + 1];
            float z = corners[i + 2];
            corners[i] = m00 * x + m10 * y + m20 * z + m30;
            corners[i + 1] = m01 * x + m11 * y + m21 * z + m31;
            corners[i + 2] = m02 * x + m12 * y + m22 * z + m32;
            int n = i + normal;
            x = corners[n];
            y = corners[n + 1];
            z = corners[n + 2];
            corners[n] = m00 * x + m10 * y + m20 * z;
            corners[n + 1] = m01 * x + m11 * y + m21 * z;
            corners[n + 2] = m02 * x + m12 * y + m22 * z;
        }
    }

    /** Puts everything drawn from now on into this space. */
    void place(PoseStack.Pose pose) {
        place.set(pose.pose());
        facing = place.determinant3x3() < 0 ? -1 : 1;
    }

    void seat(double height) {
        seat = height;
    }

    /** Matter. Shapes with their own colours use the texture's plain spot. No veil means that only that spot is solid. */
    Brush matter(Region plain, Veil veil) {
        return new Brush(new Pen(solid, sheer, veil), plain);
    }

    Brush light(Batch into, Region plain) {
        return new Brush(new Pen(into, into, null), plain);
    }

    /**
     * Lets light glide over everything solid that was drawn. It is added on top in the shape of the texture, so metal
     * and silk gleam in their own colours while black cloth stays black.
     *
     * @param to the way to the light
     * @param look the way from the eye, or null when everything is drawn around the eye
     */
    void polish(float strength, Vector3fc to, Vector3fc look) {
        float[] f = solid.floats;
        float[] much = new float[4];
        casts.polish(strength, to, look);
        for (int q = 0; q < solid.count; q++) {
            if (away(q * Batch.FLOATS, look)) {
                continue;
            }
            float most = 0;
            for (int c = 0; c < 4; c++) {
                int at = q * Batch.FLOATS + c * 8;
                float x = look == null ? f[at] : look.x();
                float y = look == null ? f[at + 1] : look.y();
                float z = look == null ? f[at + 2] : look.z();
                float nx = f[at + 5];
                float ny = f[at + 6];
                float nz = f[at + 7];
                much[c] = OutfitCasts.glide(strength, x, y, z, nx, ny, nz, x * nx + y * ny + z * nz, to.x(), to.y(), to.z());
                most = Math.max(most, much[c]);
            }
            if (most < 0.03F) {
                continue;
            }
            int into = shine.next();
            System.arraycopy(f, q * Batch.FLOATS, shine.floats, into * Batch.FLOATS, Batch.FLOATS);
            for (int c = 0; c < 4; c++) {
                int own = solid.ints[q * Batch.INTS + c];
                shine.ints[into * Batch.INTS + c] = Math.round(Math.min(1, much[c]) * 255) << 24 | own & 0xFFFFFF;
            }
            shine.ints[into * Batch.INTS + 4] = FULL_BRIGHT;
        }
    }

    /** Whether a solid quad faces away from the eye. Nobody sees light on the far side of a thing, and half of all quads are there. */
    private boolean away(int quad, Vector3fc look) {
        float[] f = solid.floats;
        for (int at = quad; at < quad + Batch.FLOATS; at += 8) {
            float x = look == null ? f[at] : look.x();
            float y = look == null ? f[at + 1] : look.y();
            float z = look == null ? f[at + 2] : look.z();
            if (x * f[at + 5] + y * f[at + 6] + z * f[at + 7] < 0) {
                return false;
            }
        }
        return true;
    }

    boolean polished() {
        return steelCount > 0 || casts.polished();
    }

    /** Makes the box larger until everything solid is in it. It is left, bottom, right and top, one block in front of the eye. */
    void cover(Vector4f box, Quaternionfc turned) {
        Vector3f at = new Vector3f();
        // One corner of every third quad is close enough.
        for (int i = 0; i < solid.count * Batch.FLOATS; i += 3 * Batch.FLOATS) {
            cover(box, turned.transform(at.set(solid.floats[i], solid.floats[i + 1], solid.floats[i + 2])));
        }
        casts.cover(box, turned);
    }

    static void cover(Vector4f box, Vector3f at) {
        float far = Math.max(0.2F, -at.z);
        box.x = Math.min(box.x, at.x / far);
        box.y = Math.min(box.y, at.y / far);
        box.z = Math.max(box.z, at.x / far);
        box.w = Math.max(box.w, at.y / far);
    }

    /**
     * Shows the world on everything polished and lets the sun gleam there.
     *
     * @param strength how much of the world shows
     * @param sun how bright the light in the sky is
     * @param turned from how the game draws the world, around the eye, to how the player looks at it
     */
    void mirror(float strength, float sun, Vector3fc to, Quaternionfc turned) {
        float[] f = solid.floats;
        Vector3f at = new Vector3f();
        Vector3f face = new Vector3f();
        float[] uv = new float[2];
        float[] gleam = new float[4];
        float u = Atlas.Sprite.SOLID.u(0.5);
        float v = Atlas.Sprite.SOLID.v(0.5);
        casts.mirror(strength, sun, to, turned, world, soft);
        for (int k = 0; k < steelCount; k++) {
            int from = steel[k * 2] * Batch.FLOATS;
            if (away(from, null)) {
                continue;
            }
            int into = world.next();
            float most = 0;
            for (int c = 0; c < 4; c++) {
                int i = from + c * 8;
                int o = into * Batch.FLOATS + c * 8;
                float much = steelMuch[k * 4 + c];
                gleam[c] = sun * much * KnifeShine.sun(f[i], f[i + 1], f[i + 2], f[i + 5], f[i + 6], f[i + 7], to.x(), to.y(),
                        to.z());
                most = Math.max(most, gleam[c]);
                turned.transform(at.set(f[i], f[i + 1], f[i + 2]));
                turned.transform(face.set(f[i + 5], f[i + 6], f[i + 7]));
                float side = KnifeShine.world(at.x, at.y, at.z, face.x, face.y, face.z, uv);
                System.arraycopy(f, i, world.floats, o, 8);
                world.floats[o + 3] = uv[0];
                world.floats[o + 4] = uv[1];
                world.ints[into * Batch.INTS + c] = reflected(strength, much, side) | steel[k * 2 + 1];
            }
            world.ints[into * Batch.INTS + 4] = FULL_BRIGHT;
            if (most < 0.02F) {
                continue;
            }
            int lit = soft.next();
            System.arraycopy(f, from, soft.floats, lit * Batch.FLOATS, Batch.FLOATS);
            for (int c = 0; c < 4; c++) {
                soft.floats[lit * Batch.FLOATS + c * 8 + 3] = u;
                soft.floats[lit * Batch.FLOATS + c * 8 + 4] = v;
                soft.ints[lit * Batch.INTS + c] = Math.round(Math.min(1, gleam[c]) * 255) << 24 | SUN;
            }
            soft.ints[lit * Batch.INTS + 4] = FULL_BRIGHT;
        }
    }

    /** How much of the world a corner shows, as the highest byte of a colour. */
    static int reflected(float strength, float much, float side) {
        // Even lacquer is a mirror when seen from the side, but cloth next to it never is.
        float full = strength * Math.min(1, much * 8) * (much + (0.9F - much) * side);
        return Math.round(Math.clamp(full, 0, 1) * 255) << 24;
    }

    private void steel(int quad, int color, float[] much) {
        if ((steelCount + 1) * 2 > steel.length) {
            steel = Arrays.copyOf(steel, steel.length * 2);
            steelMuch = Arrays.copyOf(steelMuch, steelMuch.length * 2);
        }
        steel[steelCount * 2] = quad;
        steel[steelCount * 2 + 1] = color;
        System.arraycopy(much, 0, steelMuch, steelCount * 4, 4);
        steelCount++;
    }

    void submit(PoseStack pose, SubmitNodeCollector collector, Batch batch, RenderType type) {
        if (batch.count > 0) {
            collector.submitCustomGeometry(pose, type, batch);
        }
    }

    void submit(PoseStack pose, SubmitNodeCollector collector, SubmitNodeCollector.CustomGeometryRenderer models, RenderType type) {
        if (!casts.isEmpty()) {
            collector.submitCustomGeometry(pose, type, models);
        }
    }

    static final class Batch implements SubmitNodeCollector.CustomGeometryRenderer {
        /** Four times x, y, z, u, v and the direction the surface faces there. */
        static final int FLOATS = 32;
        /** Four colours and the light. */
        static final int INTS = 5;

        float[] floats = new float[FLOATS * 64];
        int[] ints = new int[INTS * 64];
        private int count;

        int size() {
            return count;
        }

        int next() {
            if ((count + 1) * FLOATS > floats.length) {
                floats = Arrays.copyOf(floats, floats.length * 2);
                ints = Arrays.copyOf(ints, ints.length * 2);
            }
            return count++;
        }

        @Override
        public void render(PoseStack.Pose ignored, VertexConsumer out) {
            for (int q = 0; q < count; q++) {
                int f = q * FLOATS;
                int i = q * INTS;
                for (int c = 0; c < 4; c++) {
                    int at = f + c * 8;
                    Corner.put(out, floats[at], floats[at + 1], floats[at + 2], ints[i + c], floats[at + 3], floats[at + 4],
                            ints[i + 4], floats[at + 5], floats[at + 6], floats[at + 7]);
                }
            }
        }
    }

    /** Waits for all four corners, because the lighting needs to know which way the quad faces. */
    private final class Pen implements Brush.Sink {
        private final Batch opaque;
        private final Batch clear;
        private final Veil veil;
        private final float[] x = new float[4];
        private final float[] y = new float[4];
        private final float[] z = new float[4];
        private final float[] u = new float[4];
        private final float[] v = new float[4];
        private final int[] color = new int[4];
        /** The directions at the corners of round things. */
        private final float[] turned = new float[12];
        private boolean round;
        /** How much of the world the corners reflect, and in which colour. */
        private final float[] much = new float[4];
        private int metal;
        private boolean polished;
        private int next;

        Pen(Batch opaque, Batch clear, Veil veil) {
            this.opaque = opaque;
            this.clear = clear;
            this.veil = veil;
        }

        @Override
        public boolean mould(Mould model, int[] tint) {
            if (veil == null || lamp != null || seat != Double.MAX_VALUE) {
                return false;
            }
            if (model.sheer == null) {
                model.sheer = new boolean[model.quads.length / 4];
                for (int q = 0; q < model.sheer.length; q++) {
                    model.sheer[q] = veil.covers(model.places[q * 4], model.places[q * 4 + 1], model.places[q * 4 + 2],
                            model.places[q * 4 + 3]);
                }
            }
            casts.add(model, tint, place, clear);
            return true;
        }

        @Override
        public void polished(float corner, int tint) {
            much[next] = corner;
            metal = tint;
            polished |= corner > 0.03F;
        }

        @Override
        public void vertex(double px, double py, double pz, float pu, float pv, int argb, double nx, double ny, double nz) {
            // Laid over a saddle the direction would be wrong, so there every quad finds its own again.
            round = py <= seat;
            int i = next * 3;
            turned[i] = (float) (place.m00() * nx + place.m10() * ny + place.m20() * nz);
            turned[i + 1] = (float) (place.m01() * nx + place.m11() * ny + place.m21() * nz);
            turned[i + 2] = (float) (place.m02() * nx + place.m12() * ny + place.m22() * nz);
            vertex(px, py, pz, pu, pv, argb);
        }

        @Override
        public void vertex(double px, double py, double pz, float pu, float pv, int argb) {
            double sy = py;
            double sz = pz;
            if (sy > seat) {
                sz += (sy - seat) * 0.98;
                sy = seat + (sy - seat) * 0.14;
            }
            int i = next++;
            x[i] = (float) (place.m00() * px + place.m10() * sy + place.m20() * sz + place.m30());
            y[i] = (float) (place.m01() * px + place.m11() * sy + place.m21() * sz + place.m31());
            z[i] = (float) (place.m02() * px + place.m12() * sy + place.m22() * sz + place.m32());
            u[i] = pu;
            v[i] = pv;
            color[i] = argb;
            if (next == 4) {
                next = 0;
                finish();
                round = false;
                polished = false;
            }
        }

        private void finish() {
            int most = Math.max(Math.max(color[0] >>> 24, color[1] >>> 24), Math.max(color[2] >>> 24, color[3] >>> 24));
            if (most < 3) {
                return;
            }
            // The diagonals give a usable direction even when two corners meet in a point.
            float ax = x[2] - x[0];
            float ay = y[2] - y[0];
            float az = z[2] - z[0];
            float bx = x[3] - x[1];
            float by = y[3] - y[1];
            float bz = z[3] - z[1];
            float nx = ay * bz - az * by;
            float ny = az * bx - ax * bz;
            float nz = ax * by - ay * bx;
            float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (length < 1e-9F) {
                return;
            }
            float unit = facing / length;
            nx *= unit;
            ny *= unit;
            nz *= unit;
            if (lamp != null && (u[0] == Brush.THIN || u[0] != u[2] || v[0] != v[2])) {
                // Petals and flakes are so thin that light shines through them. Shaded like walls they turn grey whenever
                // they tip over, so both of their sides are lit nearly as if they faced the sky.
                float seen = nx * x[0] + ny * y[0] + nz * z[0] > 0 ? -1 : 1;
                nx *= 0.4F;
                nz *= 0.4F;
                ny = ny * 0.4F + seen;
                float all = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                nx /= all;
                ny /= all;
                nz /= all;
            }
            Batch into = opaque == clear || seeThrough() ? clear : opaque;
            int q = into.next();
            float[] f = into.floats;
            int[] n = into.ints;
            int at = q * Batch.FLOATS;
            for (int i = 0; i < 4; i++) {
                f[at + i * 8] = x[i];
                f[at + i * 8 + 1] = y[i];
                f[at + i * 8 + 2] = z[i];
                f[at + i * 8 + 3] = u[i];
                f[at + i * 8 + 4] = v[i];
                f[at + i * 8 + 5] = nx;
                f[at + i * 8 + 6] = ny;
                f[at + i * 8 + 7] = nz;
                if (round) {
                    float sx = turned[i * 3];
                    float sy = turned[i * 3 + 1];
                    float sz = turned[i * 3 + 2];
                    float all = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
                    if (all > 1e-9F) {
                        f[at + i * 8 + 5] = sx / all;
                        f[at + i * 8 + 6] = sy / all;
                        f[at + i * 8 + 7] = sz / all;
                    }
                }
                n[q * Batch.INTS + i] = color[i];
            }
            if (polished && into == solid) {
                steel(q, metal, much);
            }
            n[q * Batch.INTS + 4] = opaque == clear ? FULL_BRIGHT : lamp == null ? light
                    : lamp.at((x[0] + x[2]) / 2, (y[0] + y[2]) / 2, (z[0] + z[2]) / 2);
        }

        private boolean seeThrough() {
            int least = Math.min(Math.min(color[0] >>> 24, color[1] >>> 24), Math.min(color[2] >>> 24, color[3] >>> 24));
            if (least < 250) {
                return true;
            }
            if (veil == null) {
                // A soft sprite; only the plain spot has no edge that fades out.
                return u[0] != u[2] || v[0] != v[2] || u[1] != u[3] || v[1] != v[3];
            }
            return veil.covers(Math.min(u[0], u[2]), Math.min(v[0], v[2]), Math.max(u[0], u[2]), Math.max(v[0], v[2]));
        }
    }
}
