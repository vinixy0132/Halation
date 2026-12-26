package com.vinixy.vista.fabric;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vinixy.vista.core.Atlas;
import com.vinixy.vista.core.KnifeShine;
import com.vinixy.vista.core.Mould;
import com.vinixy.vista.fabric.OutfitMesh.Batch;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/**
 * Whole models that were drawn once. A corner that several quads share is placed, lit and mirrored a single time, which is
 * a third of the work and of the memory that quads with corners of their own take.
 */
final class OutfitCasts {
    private static final class Cast {
        private Mould model;
        /** The model can be drawn again as its mirror image before this one is shown. */
        private int hand;
        /** The number of its first corner. */
        private int first;
        /** Some corners have a colour that can be seen through. */
        private boolean clear;
    }

    /** x, y, z and the direction the surface faces there. */
    private static final int CORNER = 6;
    /** The cast, the quad and the colours of its corners. */
    private static final int GLEAM = 6;
    private static final float UNKNOWN = -1;

    /** Used again in the next frame, so only the first ones count. */
    private final List<Cast> casts = new ArrayList<>();
    private int count;
    private float[] corners = new float[CORNER * 1024];
    private int[] colors = new int[1024];
    private int size;
    /** How far each corner faces away from the eye, and how much light glides over it. */
    private float[] away = new float[0];
    private float[] glides = new float[0];
    private int[] gleams = new int[GLEAM * 256];
    private int gleamCount;
    /** For each corner its place in the picture of the world, how much it is seen from the side, and the sun on it. */
    private float[] seen = new float[0];
    private int light;

    void clear(int light) {
        count = 0;
        size = 0;
        gleamCount = 0;
        this.light = light;
    }

    boolean isEmpty() {
        return count == 0;
    }

    /** Puts a model into a space. What can be seen through goes to sheer, because it has to be sorted. */
    void add(Mould model, int[] tint, Matrix4f place, Batch sheer) {
        if (count == casts.size()) {
            casts.add(new Cast());
        }
        Cast cast = casts.get(count++);
        cast.model = model;
        cast.hand = model.hand;
        cast.first = size;
        cast.clear = false;
        size += model.corners.length / 2;
        if (size > colors.length) {
            colors = Arrays.copyOf(colors, Math.max(size, colors.length * 2));
            corners = Arrays.copyOf(corners, colors.length * CORNER);
        }
        place(cast, place);
        if (tint == null) {
            Arrays.fill(colors, cast.first, size, -1);
        } else {
            for (int i = cast.first; i < size; i++) {
                colors[i] = tint[model.corners[(i - cast.first) * 2] / 3];
                cast.clear |= colors[i] >>> 24 < 250;
            }
        }
        for (int q = 0; q < model.sheer.length; q++) {
            if (through(cast, q) && shows(cast, q)) {
                int to = sheer.next();
                copy(cast, q, sheer, to);
                for (int k = 0; k < 4; k++) {
                    sheer.ints[to * Batch.INTS + k] = colors[corner(cast, q, k)];
                }
                sheer.ints[to * Batch.INTS + 4] = light;
            }
        }
    }

    private void place(Cast cast, Matrix4f m) {
        double m00 = m.m00();
        double m01 = m.m01();
        double m02 = m.m02();
        double m10 = m.m10();
        double m11 = m.m11();
        double m12 = m.m12();
        double m20 = m.m20();
        double m21 = m.m21();
        double m22 = m.m22();
        double m30 = m.m30();
        double m31 = m.m31();
        double m32 = m.m32();
        double[] points = cast.model.points;
        double[] normals = cast.model.normals;
        int[] from = cast.model.corners;
        int to = cast.first * CORNER;
        for (int i = 0; i < from.length; i += 2) {
            double x = points[from[i]];
            double y = points[from[i] + 1];
            double z = points[from[i] + 2];
            corners[to] = (float) (m00 * x + m10 * y + m20 * z + m30);
            corners[to + 1] = (float) (m01 * x + m11 * y + m21 * z + m31);
            corners[to + 2] = (float) (m02 * x + m12 * y + m22 * z + m32);
            x = normals[from[i + 1]];
            y = normals[from[i + 1] + 1];
            z = normals[from[i + 1] + 2];
            float nx = (float) (m00 * x + m10 * y + m20 * z);
            float ny = (float) (m01 * x + m11 * y + m21 * z);
            float nz = (float) (m02 * x + m12 * y + m22 * z);
            // Only quads without any area have a direction without a length.
            float all = Math.max(1e-9F, (float) Math.sqrt(nx * nx + ny * ny + nz * nz));
            corners[to + 3] = nx / all;
            corners[to + 4] = ny / all;
            corners[to + 5] = nz / all;
            to += CORNER;
        }
    }

    /** The number of one of the four corners of a quad, in the order they are drawn. */
    private static int corner(Cast cast, int quad, int k) {
        return cast.first + cast.model.quads[quad * 4 + (k * cast.hand & 3)];
    }

    private boolean through(Cast cast, int quad) {
        if (cast.model.sheer[quad]) {
            return true;
        }
        int least = 255;
        for (int k = 0; cast.clear && k < 4; k++) {
            least = Math.min(least, colors[corner(cast, quad, k)] >>> 24);
        }
        return least < 250;
    }

    /** Whether there is anything to see of a quad: its colours are not empty, and neither is its area. */
    private boolean shows(Cast cast, int quad) {
        int most = 0;
        for (int k = 0; k < 4; k++) {
            most = Math.max(most, colors[corner(cast, quad, k)] >>> 24);
        }
        int a = corner(cast, quad, 0) * CORNER;
        int b = corner(cast, quad, 1) * CORNER;
        int c = corner(cast, quad, 2) * CORNER;
        int d = corner(cast, quad, 3) * CORNER;
        float ax = corners[c] - corners[a];
        float ay = corners[c + 1] - corners[a + 1];
        float az = corners[c + 2] - corners[a + 2];
        float bx = corners[d] - corners[b];
        float by = corners[d + 1] - corners[b + 1];
        float bz = corners[d + 2] - corners[b + 2];
        float nx = ay * bz - az * by;
        float ny = az * bx - ax * bz;
        float nz = ax * by - ay * bx;
        return most >= 3 && nx * nx + ny * ny + nz * nz >= 1e-18F;
    }

    /** Writes a quad with corners of its own. */
    private void copy(Cast cast, int quad, Batch into, int to) {
        for (int k = 0; k < 4; k++) {
            int from = corner(cast, quad, k) * CORNER;
            int at = to * Batch.FLOATS + k * 8;
            System.arraycopy(corners, from, into.floats, at, 3);
            into.floats[at + 3] = left(cast, quad, k);
            into.floats[at + 4] = top(cast, quad, k);
            System.arraycopy(corners, from + 3, into.floats, at + 5, 3);
        }
    }

    private static float left(Cast cast, int quad, int k) {
        return cast.model.places[quad * 4 + (k == 0 || k == 2 + cast.hand ? 0 : 2)];
    }

    private static float top(Cast cast, int quad, int k) {
        return cast.model.places[quad * 4 + (k == 2 || k == 2 + cast.hand ? 3 : 1)];
    }

    /** See {@link OutfitMesh#polish}. */
    void polish(float strength, Vector3fc to, Vector3fc look) {
        if (glides.length < size) {
            glides = new float[colors.length];
            away = new float[colors.length];
        }
        Arrays.fill(glides, 0, size, UNKNOWN);
        gleamCount = 0;
        float toX = to.x();
        float toY = to.y();
        float toZ = to.z();
        boolean flat = look != null;
        float lookX = flat ? look.x() : 0;
        float lookY = flat ? look.y() : 0;
        float lookZ = flat ? look.z() : 0;
        for (int i = 0, at = 0; i < size; i++, at += CORNER) {
            float x = flat ? lookX : corners[at];
            float y = flat ? lookY : corners[at + 1];
            float z = flat ? lookZ : corners[at + 2];
            away[i] = x * corners[at + 3] + y * corners[at + 4] + z * corners[at + 5];
        }
        for (int n = 0; n < count; n++) {
            Cast cast = casts.get(n);
            for (int q = 0; q < cast.model.sheer.length; q++) {
                int a = corner(cast, q, 0);
                int b = corner(cast, q, 1);
                int c = corner(cast, q, 2);
                int d = corner(cast, q, 3);
                if (!(away[a] < 0 || away[b] < 0 || away[c] < 0 || away[d] < 0) || through(cast, q)) {
                    continue;
                }
                float most = 0;
                for (int k = 0; k < 4; k++) {
                    int i = corner(cast, q, k);
                    if (glides[i] == UNKNOWN) {
                        int at = i * CORNER;
                        float x = flat ? lookX : corners[at];
                        float y = flat ? lookY : corners[at + 1];
                        float z = flat ? lookZ : corners[at + 2];
                        glides[i] = glide(strength, x, y, z, corners[at + 3], corners[at + 4], corners[at + 5], away[i], toX,
                                toY, toZ);
                    }
                    most = Math.max(most, glides[i]);
                }
                if (most < 0.03F) {
                    continue;
                }
                if ((gleamCount + 1) * GLEAM > gleams.length) {
                    gleams = Arrays.copyOf(gleams, gleams.length * 2);
                }
                int into = gleamCount++ * GLEAM;
                gleams[into] = n;
                gleams[into + 1] = q;
                gleams[into + 2] = gleam(a);
                gleams[into + 3] = gleam(b);
                gleams[into + 4] = gleam(c);
                gleams[into + 5] = gleam(d);
            }
        }
    }

    /** A soft streak where a surface mirrors the light, and a little at every rim. */
    static float glide(float strength, float x, float y, float z, float nx, float ny, float nz, float towards, float toX,
                       float toY, float toZ) {
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        float straight = towards / length;
        float glance = 2 * straight;
        float mirror = (x / length - glance * nx) * toX + (y / length - glance * ny) * toY + (z / length - glance * nz) * toZ;
        float spot = Math.max(0, mirror);
        spot *= spot;
        spot *= spot;
        float rim = 1 - Math.abs(straight);
        return strength * (0.35F * spot + 0.75F * spot * spot * spot * spot + 0.30F * rim * rim * rim);
    }

    private int gleam(int corner) {
        return Math.round(Math.min(1, glides[corner]) * 255) << 24 | colors[corner] & 0xFFFFFF;
    }

    boolean polished() {
        for (int n = 0; n < count; n++) {
            if (casts.get(n).model.metal != null) {
                return true;
            }
        }
        return false;
    }

    /** One corner of every fourth is close enough. */
    void cover(Vector4f box, Quaternionfc turned) {
        Vector3f at = new Vector3f();
        for (int i = 0; i < size * CORNER; i += 4 * CORNER) {
            OutfitMesh.cover(box, turned.transform(at.set(corners[i], corners[i + 1], corners[i + 2])));
        }
    }

    /** See {@link OutfitMesh#mirror}. */
    void mirror(float strength, float sun, Vector3fc to, Quaternionfc turned, Batch world, Batch soft) {
        if (seen.length < size * 4) {
            seen = new float[colors.length * 4];
        }
        for (int i = 0; i < size; i++) {
            seen[i * 4 + 3] = UNKNOWN;
        }
        Vector3f at = new Vector3f();
        Vector3f face = new Vector3f();
        float[] uv = new float[2];
        float[] much = new float[4];
        float[] gleam = new float[4];
        float u = Atlas.Sprite.SOLID.u(0.5);
        float v = Atlas.Sprite.SOLID.v(0.5);
        for (int n = 0; n < count; n++) {
            Cast cast = casts.get(n);
            Mould model = cast.model;
            for (int q = 0; model.metal != null && q < model.metal.length; q++) {
                boolean polished = false;
                boolean faces = false;
                for (int k = 0; k < 4; k++) {
                    much[k] = model.polished(q, k * cast.hand & 3);
                    polished |= much[k] > 0.03F;
                }
                for (int k = 0; polished && k < 4; k++) {
                    int i = corner(cast, q, k) * CORNER;
                    faces |= corners[i] * corners[i + 3] + corners[i + 1] * corners[i + 4] + corners[i + 2] * corners[i + 5] < 0;
                }
                if (!faces || through(cast, q)) {
                    continue;
                }
                int into = world.next();
                copy(cast, q, world, into);
                float most = 0;
                for (int k = 0; k < 4; k++) {
                    int own = corner(cast, q, k) * 4;
                    if (seen[own + 3] == UNKNOWN) {
                        int i = own / 4 * CORNER;
                        turned.transform(at.set(corners[i], corners[i + 1], corners[i + 2]));
                        turned.transform(face.set(corners[i + 3], corners[i + 4], corners[i + 5]));
                        seen[own + 2] = KnifeShine.world(at.x, at.y, at.z, face.x, face.y, face.z, uv);
                        seen[own] = uv[0];
                        seen[own + 1] = uv[1];
                        seen[own + 3] = KnifeShine.sun(corners[i], corners[i + 1], corners[i + 2], corners[i + 3], corners[i + 4],
                                corners[i + 5], to.x(), to.y(), to.z());
                    }
                    gleam[k] = sun * much[k] * seen[own + 3];
                    most = Math.max(most, gleam[k]);
                    int o = into * Batch.FLOATS + k * 8;
                    world.floats[o + 3] = seen[own];
                    world.floats[o + 4] = seen[own + 1];
                    world.ints[into * Batch.INTS + k] = OutfitMesh.reflected(strength, much[k], seen[own + 2]) | model.metal[q];
                }
                world.ints[into * Batch.INTS + 4] = OutfitMesh.FULL_BRIGHT;
                if (most < 0.02F) {
                    continue;
                }
                int lit = soft.next();
                copy(cast, q, soft, lit);
                for (int k = 0; k < 4; k++) {
                    soft.floats[lit * Batch.FLOATS + k * 8 + 3] = u;
                    soft.floats[lit * Batch.FLOATS + k * 8 + 4] = v;
                    soft.ints[lit * Batch.INTS + k] = Math.round(Math.min(1, gleam[k]) * 255) << 24 | OutfitMesh.SUN;
                }
                soft.ints[lit * Batch.INTS + 4] = OutfitMesh.FULL_BRIGHT;
            }
        }
    }

    /** See {@link OutfitMesh#move}. */
    void move(Matrix4f way) {
        OutfitMesh.move(way, corners, size * CORNER, CORNER, 3);
    }

    /** Draws the models themselves. */
    void solid(PoseStack.Pose ignored, VertexConsumer out) {
        for (int n = 0; n < count; n++) {
            Cast cast = casts.get(n);
            for (int q = 0; q < cast.model.sheer.length; q++) {
                if (through(cast, q)) {
                    continue;
                }
                for (int k = 0; k < 4; k++) {
                    int i = corner(cast, q, k);
                    draw(out, cast, q, k, i, colors[i], light);
                }
            }
        }
    }

    /** Draws the light that glides over them. */
    void shine(PoseStack.Pose ignored, VertexConsumer out) {
        for (int g = 0; g < gleamCount * GLEAM; g += GLEAM) {
            Cast cast = casts.get(gleams[g]);
            int q = gleams[g + 1];
            for (int k = 0; k < 4; k++) {
                draw(out, cast, q, k, corner(cast, q, k), gleams[g + 2 + k], OutfitMesh.FULL_BRIGHT);
            }
        }
    }

    private void draw(VertexConsumer out, Cast cast, int quad, int k, int corner, int color, int light) {
        int i = corner * CORNER;
        Corner.put(out, corners[i], corners[i + 1], corners[i + 2], color, left(cast, quad, k), top(cast, quad, k), light,
                corners[i + 3], corners[i + 4], corners[i + 5]);
    }
}
