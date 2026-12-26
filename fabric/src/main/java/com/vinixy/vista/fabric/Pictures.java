package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.LoggerFactory;

/** Pictures painted by the core in the background and kept as textures while they are in use. */
final class Pictures {
    private static final long KEEP_MILLIS = 20_000;
    private static final long STALE_MILLIS = 1_500;
    private static final Map<Object, Entry> ENTRIES = new HashMap<>();
    /** A third of the processor, and only what the game leaves of it. */
    private static final int PAINTERS = Math.clamp(Runtime.getRuntime().availableProcessors() / 3, 2, 4);
    private static final ThreadPoolExecutor PAINTER = new ThreadPoolExecutor(PAINTERS, PAINTERS, 0, TimeUnit.SECONDS,
            new PriorityBlockingQueue<>(), r -> {
                Thread t = new Thread(r, "Vista painter");
                t.setDaemon(true);
                t.setPriority(Thread.MIN_PRIORITY);
                return t;
            });
    private static int next;

    /** What waits to be painted: the urgent ones first, and otherwise in the order they were asked for. */
    private record Job(boolean urgent, int number, Runnable work) implements Runnable, Comparable<Job> {
        @Override
        public void run() {
            work.run();
        }

        @Override
        public int compareTo(Job other) {
            return urgent != other.urgent ? urgent ? -1 : 1 : Integer.compare(number, other.number);
        }
    }

    private static final class Entry {
        private final Identifier id = VistaClient.id("picture/" + next++);
        private boolean ready;
        private volatile long lastUse;
    }

    private Pictures() {
    }

    /**
     * The texture for a picture, or null while it is still being painted. The same key always means the same picture.
     * Call it again every frame the picture is shown; one that is not asked for is thrown away after a while.
     */
    static Identifier get(Object key, int width, int height, boolean smooth, Supplier<int[]> paint) {
        return get(key, width, height, smooth, paint, false, () -> true);
    }

    /**
     * The same for something that was just clicked: it is painted before everything else that waits, unless it is no
     * longer wanted by then.
     */
    static Identifier urgent(Object key, int width, int height, boolean smooth, Supplier<int[]> paint, BooleanSupplier wanted) {
        return get(key, width, height, smooth, paint, true, wanted);
    }

    private static Identifier get(Object key, int width, int height, boolean smooth, Supplier<int[]> paint, boolean urgent,
                                  BooleanSupplier wanted) {
        Entry known = ENTRIES.get(key);
        if (known != null) {
            known.lastUse = Util.getMillis();
            return known.ready ? known.id : null;
        }
        forgetOld();
        Entry entry = new Entry();
        entry.lastUse = Util.getMillis();
        ENTRIES.put(key, entry);
        PAINTER.execute(new Job(urgent, next, () -> {
            // Nobody waits for it any more, for example after clicking through many pages. The ones on show go first.
            if (!wanted.getAsBoolean() || Util.getMillis() - entry.lastUse > STALE_MILLIS) {
                Minecraft.getInstance().execute(() -> ENTRIES.remove(key, entry));
                return;
            }
            try {
                int[] pixels = paint.get();
                Minecraft.getInstance().execute(() -> {
                    if (ENTRIES.get(key) == entry) {
                        upload(entry.id, pixels, width, height, smooth);
                        entry.ready = true;
                    }
                });
            } catch (RuntimeException e) {
                LoggerFactory.getLogger("Vista").error("Could not paint {}", key, e);
            }
        }));
        return null;
    }

    /** A picture that was asked for before, or null when it is not there. */
    static Identifier ready(Object key) {
        Entry known = ENTRIES.get(key);
        if (known == null || !known.ready) {
            return null;
        }
        known.lastUse = Util.getMillis();
        return known.id;
    }

    private static void forgetOld() {
        long now = Util.getMillis();
        for (Iterator<Entry> i = ENTRIES.values().iterator(); i.hasNext();) {
            Entry e = i.next();
            if (e.ready && now - e.lastUse > KEEP_MILLIS) {
                Minecraft.getInstance().getTextureManager().release(e.id);
                i.remove();
            }
        }
    }

    /** Puts pixels on the graphics card under a name, replacing what was there. Only on the render thread. */
    static DynamicTexture upload(Identifier id, int[] pixels, int width, int height, boolean smooth) {
        return upload(id, image(pixels, width, height), smooth);
    }

    static DynamicTexture upload(Identifier id, NativeImage image, boolean smooth) {
        DynamicTexture texture = new Sampled(id.toString(), image, smooth);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        return texture;
    }

    static NativeImage image(int[] pixels, int width, int height) {
        NativeImage image = new NativeImage(width, height, false);
        fill(image, pixels);
        return image;
    }

    static void fill(NativeImage image, int[] pixels) {
        // Straight into its memory: a moving knife skin changes some hundred thousand pixels many times a second.
        IntBuffer out = MemoryUtil.memIntBuffer(image.getPointer(), pixels.length);
        for (int i = 0; i < pixels.length; i++) {
            int argb = pixels[i];
            out.put(i, argb & 0xFF00FF00 | argb >> 16 & 255 | (argb & 255) << 16);
        }
    }

    private static final class Sampled extends DynamicTexture {
        Sampled(String label, NativeImage image, boolean smooth) {
            super(() -> label, image);
            sampler = RenderSystem.getSamplerCache().getClampToEdge(smooth ? FilterMode.LINEAR : FilterMode.NEAREST);
        }
    }
}
