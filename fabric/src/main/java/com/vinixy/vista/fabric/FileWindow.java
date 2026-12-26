package com.vinixy.vista.fabric;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.system.MemoryUtil;

/** The window of the operating system in which a file is chosen. */
final class FileWindow {
    private static final ByteBuffer NAME = MemoryUtil.memUTF8("Pictures");
    private static final ByteBuffer ENDINGS = MemoryUtil.memUTF8("png;jpg;jpeg;gif;bmp");
    private static final SDL_DialogFileFilter.Buffer FILTER = SDL_DialogFileFilter.calloc(1).name(NAME).pattern(ENDINGS);
    private static Consumer<Path> waiting;
    /** Kept for good, because the window calls it at any time and from any thread. */
    private static SDL_DialogFileCallback answer;

    private FileWindow() {
    }

    /** then gets the file, or null when none was chosen. It runs on the game's own thread. */
    static void picture(Consumer<Path> then) {
        waiting = then;
        if (answer == null) {
            answer = SDL_DialogFileCallback.create((data, files, filter) -> {
                long first = files == 0 ? 0 : MemoryUtil.memGetAddress(files);
                Path file = first == 0 ? null : Path.of(MemoryUtil.memUTF8(first));
                Minecraft.getInstance().execute(() -> waiting.accept(file));
            });
        }
        SDLDialog.SDL_ShowOpenFileDialog(answer, 0, Minecraft.getInstance().getWindow().handle(), FILTER, (ByteBuffer) null, false);
    }
}
