package com.vinixy.vista.fabric;

import com.vinixy.vista.core.HudElement;
import com.vinixy.vista.core.Music;
import com.vinixy.vista.core.MusicReader;
import com.vinixy.vista.core.VistaSettings;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Keeps the music element up to date with whatever is playing on this computer. */
final class MusicPlayer {
    private static final int COVER = 128;
    private static final Identifier PICTURE = VistaClient.id("music_cover");
    private static final MusicReader READER = new MusicReader();
    private static final Path FOLDER = VistaClient.FILE.resolveSibling("vista");
    /** The number of the picture that is being decoded or shown, and of the one that is on the graphics card. */
    private static int asked;
    private static int ready;

    private MusicPlayer() {
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(MusicPlayer::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(minecraft -> READER.stop());
    }

    private static void tick(Minecraft minecraft) {
        READER.run(wanted(minecraft), FOLDER, System.currentTimeMillis());
        Music music = READER.music();
        LyricsFinder.tick(VistaClient.settings().lyrics() ? music : null);
        int cover = music == null ? 0 : music.cover();
        if (cover == asked) {
            return;
        }
        asked = cover;
        byte[] file = cover == 0 ? null : READER.cover();
        if (file == null) {
            forget(minecraft);
            return;
        }
        CompletableFuture.supplyAsync(() -> decode(file)).thenAcceptAsync(pixels -> {
            if (asked != cover) {
                return;
            }
            if (pixels == null) {
                forget(minecraft);
            } else {
                // Putting a new picture under the same name frees the old one.
                Pictures.upload(PICTURE, pixels, COVER, COVER, true);
                ready = cover;
            }
        }, minecraft);
    }

    private static boolean wanted(Minecraft minecraft) {
        VistaSettings s = VistaClient.settings();
        Screen screen = minecraft.gui.screen();
        return (minecraft.player != null || screen instanceof HudEditorScreen || screen instanceof MenuScreen || screen instanceof MenuBase)
                && (s.lyrics() || s.hudVisible && s.elements.stream().anyMatch(e -> e.enabled && isMusic(e)));
    }

    private static boolean isMusic(HudElement element) {
        return element.id.equals("music");
    }

    private static void forget(Minecraft minecraft) {
        if (ready != 0) {
            minecraft.getTextureManager().release(PICTURE);
            ready = 0;
        }
    }

    /** What is playing now, or null. */
    static Music current() {
        Music music = READER.music();
        return music == null ? null : music.with(LyricsFinder.of(music));
    }

    /** The texture of a song's picture, or null while there is none. */
    static Identifier cover(int number) {
        return number != 0 && number == ready ? PICTURE : null;
    }

    /** Reads PNG and JPEG files, cuts out the middle square and gives it round corners. Null when it is damaged. */
    private static int[] decode(byte[] file) {
        ByteBuffer raw = MemoryUtil.memAlloc(file.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            raw.put(file).flip();
            IntBuffer width = stack.mallocInt(1);
            IntBuffer height = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(raw, width, height, stack.mallocInt(1), 4);
            if (pixels == null) {
                return null;
            }
            try {
                return square(pixels, width.get(0), height.get(0));
            } finally {
                STBImage.stbi_image_free(pixels);
            }
        } finally {
            MemoryUtil.memFree(raw);
        }
    }

    private static int[] square(ByteBuffer from, int width, int height) {
        int side = Math.min(width, height);
        int left = (width - side) / 2;
        int top = (height - side) / 2;
        int[] out = new int[COVER * COVER];
        double radius = COVER * 0.15;
        for (int i = 0; i < out.length; i++) {
            int x = i % COVER;
            int y = i / COVER;
            int x0 = left + x * side / COVER;
            int x1 = Math.max(x0 + 1, left + (x + 1) * side / COVER);
            int y0 = top + y * side / COVER;
            int y1 = Math.max(y0 + 1, top + (y + 1) * side / COVER);
            long[] sum = new long[3];
            for (int py = y0; py < y1; py++) {
                for (int px = x0; px < x1; px++) {
                    for (int c = 0; c < 3; c++) {
                        sum[c] += from.get((py * width + px) * 4 + c) & 255;
                    }
                }
            }
            int count = (x1 - x0) * (y1 - y0);
            double qx = Math.max(0, Math.abs(x + 0.5 - COVER / 2.0) - COVER / 2.0 + radius);
            double qy = Math.max(0, Math.abs(y + 0.5 - COVER / 2.0) - COVER / 2.0 + radius);
            int alpha = (int) Math.round(255 * Math.clamp(radius - Math.hypot(qx, qy) + 0.5, 0, 1));
            out[i] = alpha << 24 | (int) (sum[0] / count) << 16 | (int) (sum[1] / count) << 8 | (int) (sum[2] / count);
        }
        return out;
    }
}
