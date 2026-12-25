package com.vinixy.vista.fabric;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.vinixy.vista.core.Brush;
import com.vinixy.vista.core.Look;
import com.vinixy.vista.core.SkyArt;
import com.vinixy.vista.core.SkyMesh;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import org.joml.Vector3f;

/** The shapes of one sky on the graphics card: dome, lights and front, drawn in this order. */
final class SkyModel implements AutoCloseable {
    static final int PARTS = 3;
    private static final double RADIUS = 45;
    /** So many quads in a row are drawn or left out together. */
    private static final int PIECE = 128;

    final Look look;
    final SkyTones tones;
    private final GpuBuffer[] corners = new GpuBuffer[PARTS];
    private final int[] quads = new int[PARTS];
    private final Cone[][] pieces = new Cone[PARTS][];
    private final GpuBuffer order;

    /** Everything of a piece lies less than angle away from a direction. */
    private record Cone(float x, float y, float z, double angle) {
        /** From three numbers for each of the corners. */
        static Cone around(float[] corners, int from, int to) {
            Vector3f middle = new Vector3f();
            for (int i = from; i < to; i += 3) {
                middle.add(new Vector3f(corners[i], corners[i + 1], corners[i + 2]).normalize());
            }
            if (middle.length() < 0.001F) {
                return new Cone(0, 1, 0, Math.PI);
            }
            middle.normalize();
            double widest = 0;
            for (int i = from; i < to; i += 3) {
                widest = Math.max(widest, middle.angle(new Vector3f(corners[i], corners[i + 1], corners[i + 2])));
            }
            // Corners that reach further than a quarter turn may enclose more than they show.
            return new Cone(middle.x, middle.y, middle.z, widest > 1.5 ? Math.PI : widest + 0.01);
        }

        boolean seen(float toX, float toY, float toZ, double view) {
            double reach = angle + view;
            return reach >= Math.PI || x * toX + y * toY + z * toZ > Math.cos(reach);
        }
    }

    /** Shapes still in main memory. Working them out takes long enough to be felt, so another thread does it. */
    record Draft(Look look, List<Part> parts, ByteBuffer order) implements AutoCloseable {
        private record Part(ByteBufferBuilder memory, MeshData mesh, Cone[] pieces) {
        }

        static Draft of(Look look) {
            List<Part> parts = new ArrayList<>();
            int most = 0;
            for (BiConsumer<Look, Brush> shape : List.<BiConsumer<Look, Brush>>of(Draft::dome, SkyMesh::lights,
                    SkyMesh::front)) {
                ByteBufferBuilder memory = new ByteBufferBuilder(1 << 18);
                BufferBuilder builder = new BufferBuilder(memory, PrimitiveTopology.QUADS,
                        DefaultVertexFormat.POSITION_TEX_COLOR);
                FloatArrayList corners = new FloatArrayList();
                shape.accept(look, new Brush((x, y, z, u, v, argb) -> {
                    builder.addVertex((float) x, (float) y, (float) z).setUv(u, v).setColor(argb);
                    corners.add((float) x);
                    corners.add((float) y);
                    corners.add((float) z);
                }, SkyArt.SOLID));
                int numbers = PIECE * 4 * 3;
                Cone[] pieces = new Cone[(corners.size() + numbers - 1) / numbers];
                for (int i = 0; i < pieces.length; i++) {
                    pieces[i] = Cone.around(corners.elements(), i * numbers, Math.min(corners.size(), (i + 1) * numbers));
                }
                Part part = new Part(memory, builder.build(), pieces);
                parts.add(part);
                most = Math.max(most, quads(part));
            }
            ByteBuffer order = ByteBuffer.allocateDirect(Math.max(1, most) * 6 * Integer.BYTES).order(ByteOrder.nativeOrder());
            for (int q = 0; q < most; q++) {
                for (int corner : new int[] {0, 1, 2, 2, 3, 0}) {
                    order.putInt(q * 4 + corner);
                }
            }
            return new Draft(look, parts, order.rewind());
        }

        /** The sky and, below its lower edge, a bowl for everything further down than land reaches. */
        private static void dome(Look look, Brush brush) {
            SkyMesh.dome(look, brush);
            int sides = 48;
            double[] stops = {-3.9, -12, -24, -40, -60, -90};
            for (int i = 0; i + 1 < stops.length; i++) {
                for (int side = 0; side < sides; side++) {
                    below(brush, look, (side + 1.0) / sides, stops[i]);
                    below(brush, look, (double) side / sides, stops[i]);
                    below(brush, look, (double) side / sides, stops[i + 1]);
                    below(brush, look, (side + 1.0) / sides, stops[i + 1]);
                }
            }
        }

        private static void below(Brush brush, Look look, double turn, double up) {
            double a = turn * Math.TAU;
            double b = Math.toRadians(up);
            brush.point(SkyArt.SOLID, Math.cos(a) * Math.cos(b) * RADIUS, Math.sin(b) * RADIUS,
                    Math.sin(a) * Math.cos(b) * RADIUS, 0.5, 0.5, 0xFF000000 | look.horizon());
        }

        private static int quads(Part part) {
            return part.mesh == null ? 0 : part.mesh.drawState().vertexCount() / 4;
        }

        @Override
        public void close() {
            for (Part part : parts) {
                if (part.mesh != null) {
                    part.mesh.close();
                }
                part.memory.close();
            }
        }
    }

    SkyModel(Draft draft) {
        look = draft.look;
        tones = SkyTones.of(look);
        for (int i = 0; i < PARTS; i++) {
            Draft.Part part = draft.parts.get(i);
            quads[i] = Draft.quads(part);
            pieces[i] = part.pieces;
            if (quads[i] > 0) {
                corners[i] = RenderSystem.getDevice().createBuffer(() -> "Vista sky", GpuBuffer.USAGE_VERTEX,
                        part.mesh.vertexBuffer());
            }
        }
        order = RenderSystem.getDevice().createBuffer(() -> "Vista sky order", GpuBuffer.USAGE_INDEX, draft.order);
    }

    /** Draws what lies less than an angle away from the direction x, y, z. */
    void draw(RenderPass pass, int part, float x, float y, float z, double angle) {
        if (quads[part] == 0) {
            return;
        }
        pass.setVertexBuffer(0, corners[part].slice());
        pass.setIndexBuffer(order, IndexType.INT);
        Cone[] all = pieces[part];
        int from = 0;
        for (int i = 0; i <= all.length; i++) {
            if (i < all.length && all[i].seen(x, y, z, angle)) {
                continue;
            }
            if (i > from) {
                pass.drawIndexed((Math.min(quads[part], i * PIECE) - from * PIECE) * 6, 1, from * PIECE * 6, 0, 0);
            }
            from = i + 1;
        }
    }

    @Override
    public void close() {
        for (GpuBuffer buffer : corners) {
            if (buffer != null) {
                buffer.close();
            }
        }
        order.close();
    }
}
