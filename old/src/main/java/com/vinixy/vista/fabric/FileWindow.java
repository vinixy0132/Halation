package com.vinixy.vista.fabric;

import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

/** The window of the operating system in which a file is chosen. */
final class FileWindow {
    private static final String[] ENDINGS = {"*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"};

    private FileWindow() {
    }

    /** then gets the file, or null when none was chosen. It runs on the game's own thread. */
    static void picture(Consumer<Path> then) {
        // The call waits for an answer. Only macOS insists on the thread of the game, which stands still that long.
        if (Util.getPlatform() == Util.OS.OSX) {
            then.accept(ask());
            return;
        }
        Thread thread = new Thread(() -> {
            Path file = ask();
            Minecraft.getInstance().execute(() -> then.accept(file));
        }, "Vista file window");
        thread.setDaemon(true);
        thread.start();
    }

    private static Path ask() {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer endings = stack.mallocPointer(ENDINGS.length);
            for (String ending : ENDINGS) {
                endings.put(stack.UTF8(ending));
            }
            String file = TinyFileDialogs.tinyfd_openFileDialog("Choose a picture", null, endings.flip(), "Pictures", false);
            return file == null ? null : Path.of(file);
        }
    }
}
