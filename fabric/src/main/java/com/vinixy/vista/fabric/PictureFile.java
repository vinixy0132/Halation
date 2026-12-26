package com.vinixy.vista.fabric;

import com.vinixy.vista.core.CapePicture;
import com.vinixy.vista.core.GifFrames;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import org.lwjgl.PointerBuffer;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Reads a picture from a file, with all frames if it moves. */
final class PictureFile {
    private static final int MOST_BYTES = 24 << 20;
    private static final int MOST_SIDE = 8192;
    /** How much memory all frames of a moving picture may take while they are read. */
    private static final long MOST_ROOM = 480L << 20;
    private static final int MOST_FRAMES = 60;
    /** Larger than this makes no difference on a cape. */
    private static final int STILL = 1280;
    private static final int MOVING = 384;

    /** The message is for the player. */
    static final class Unreadable extends IOException {
        Unreadable(String message) {
            super(message);
        }
    }

    private PictureFile() {
    }

    static CapePicture.Source read(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new Unreadable("The picture is gone");
        }
        if (Files.size(file) > MOST_BYTES) {
            throw new Unreadable("That picture is too large");
        }
        byte[] bytes = Files.readAllBytes(file);
        ByteBuffer data = MemoryUtil.memAlloc(bytes.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            data.put(bytes).flip();
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer more = stack.mallocInt(1);
            if (!STBImage.stbi_info_from_memory(data, w, h, more)) {
                throw new Unreadable("Only PNG, JPG, GIF and BMP work");
            }
            if (w.get(0) > MOST_SIDE || h.get(0) > MOST_SIDE) {
                throw new Unreadable("That picture is too large");
            }
            String name = file.getFileName().toString();
            int frames = GifFrames.count(bytes);
            if (frames < 2) {
                ByteBuffer pixels = STBImage.stbi_load_from_memory(data, w, h, more, 4);
                if (pixels == null) {
                    throw new Unreadable("That picture is damaged");
                }
                try {
                    int[][] one = {colors(pixels, 0, w.get(0) * h.get(0))};
                    return new CapePicture.Source(name, w.get(0), h.get(0), one, new int[] {0}).within(STILL);
                } finally {
                    STBImage.stbi_image_free(pixels);
                }
            }
            if ((long) w.get(0) * h.get(0) * 4 * frames > MOST_ROOM) {
                throw new Unreadable("That moving picture is too large");
            }
            return moving(name, data, stack);
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    private static CapePicture.Source moving(String name, ByteBuffer data, MemoryStack stack) throws IOException {
        PointerBuffer times = stack.callocPointer(1);
        IntBuffer w = stack.mallocInt(1);
        IntBuffer h = stack.mallocInt(1);
        IntBuffer count = stack.mallocInt(1);
        ByteBuffer pixels = STBImage.stbi_load_gif_from_memory(data, times, w, h, count, stack.mallocInt(1), 4);
        if (pixels == null) {
            throw new Unreadable("That picture is damaged");
        }
        try {
            int all = count.get(0);
            int kept = Math.min(all, MOST_FRAMES);
            int size = w.get(0) * h.get(0);
            int[][] frames = new int[kept][];
            int[] delays = new int[kept];
            IntBuffer lasts = times.get(0) == 0 ? null : MemoryUtil.memIntBuffer(times.get(0), all);
            for (int i = 0; i < all; i++) {
                int into = (int) ((long) i * kept / all);
                if (frames[into] == null) {
                    CapePicture.Source one = new CapePicture.Source(name, w.get(0), h.get(0),
                            new int[][] {colors(pixels, i * size, size)}, new int[1]).within(MOVING);
                    frames[into] = one.frames()[0];
                }
                int millis = lasts == null ? 100 : lasts.get(i);
                // Browsers show pictures without a proper time ten times a second, and most are made for that.
                delays[into] += millis < 20 ? 100 : millis;
            }
            int[] shape = CapePicture.Source.within(w.get(0), h.get(0), MOVING);
            return new CapePicture.Source(name, shape[0], shape[1], frames, delays);
        } finally {
            STBImage.stbi_image_free(pixels);
            if (times.get(0) != 0) {
                STBImage.nstbi_image_free(times.get(0));
            }
        }
    }

    private static int[] colors(ByteBuffer rgba, int first, int size) {
        int[] all = new int[size];
        for (int i = 0; i < size; i++) {
            int at = (first + i) * 4;
            all[i] = (rgba.get(at + 3) & 255) << 24 | (rgba.get(at) & 255) << 16 | (rgba.get(at + 1) & 255) << 8
                    | rgba.get(at + 2) & 255;
        }
        return all;
    }
}
