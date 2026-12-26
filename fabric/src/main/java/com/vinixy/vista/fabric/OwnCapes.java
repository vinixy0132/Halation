package com.vinixy.vista.fabric;

import com.vinixy.vista.core.CapePicture;
import com.vinixy.vista.core.OwnCape;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

/** The player's own pictures for capes. They are copied into a folder of the mod and never leave this computer. */
public final class OwnCapes {
    private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve("vista").resolve("capes");

    private record Cut(String file, boolean whole, double zoom, double x, double y) {
        static Cut of(OwnCape o) {
            return new Cut(o.file, o.whole, o.zoom, o.x, o.y);
        }
    }

    private record Made(CapePicture.Source source, CapePicture picture, Cut cut) {
    }

    private static Made now;
    /** What was tried last, so that a picture that does not work is not read again and again. */
    private static Cut tried;
    private static CompletableFuture<Made> coming;
    private static CompletableFuture<String> taking;
    private static String trouble = "";

    private OwnCapes() {
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(OwnCapes::tick);
    }

    static boolean busy() {
        return taking != null || coming != null && now == null;
    }

    /** Why the last picture did not work, or nothing. */
    static String trouble() {
        return trouble;
    }

    /** Opens the window in which a picture is chosen. */
    static void choose() {
        FileWindow.picture(file -> {
            if (file != null) {
                take(file);
            }
        });
    }

    /** Files that were dropped on a menu. */
    static void drop(List<Path> files) {
        if (!files.isEmpty()) {
            take(files.getFirst());
        }
    }

    /** Wears a picture from anywhere on the computer. */
    public static void take(Path file) {
        if (taking != null) {
            return;
        }
        trouble = "";
        taking = CompletableFuture.supplyAsync(() -> {
            try {
                // Reading it first tells whether it is a picture at all.
                PictureFile.read(file);
                return keep(file);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, Util.backgroundExecutor());
    }

    /** Puts a copy into the folder, under a name that is still free unless it is the same picture. */
    private static String keep(Path file) throws IOException {
        Files.createDirectories(FOLDER);
        String name = file.getFileName().toString().replaceAll("[^\\p{L}\\p{N}. _-]", "_");
        int dot = name.lastIndexOf('.');
        byte[] bytes = Files.readAllBytes(file);
        for (int i = 1;; i++) {
            String free = i == 1 ? name : dot < 0 ? name + " " + i : name.substring(0, dot) + " " + i + name.substring(dot);
            Path to = FOLDER.resolve(free);
            if (!Files.exists(to)) {
                Files.write(to, bytes);
                return free;
            }
            if (Arrays.equals(Files.readAllBytes(to), bytes)) {
                return free;
            }
        }
    }

    private static String reason(CompletionException e) {
        Throwable cause = e.getCause() instanceof UncheckedIOException io ? io.getCause() : e.getCause();
        if (cause instanceof PictureFile.Unreadable) {
            return cause.getMessage();
        }
        VistaClient.LOGGER.warn("Could not read a picture for a cape", cause);
        return "That picture could not be read";
    }

    private static void tick(Minecraft minecraft) {
        VistaSettings s = VistaClient.settings();
        Visuals v = s.visuals;
        if (taking != null && taking.isDone()) {
            try {
                String name = taking.join();
                s.ownCape.file = name;
                s.ownCape.straight();
                v.cape = Visuals.Cape.MY_PICTURE;
                tried = null;
            } catch (CompletionException e) {
                trouble = reason(e);
            }
            taking = null;
        }
        if (coming != null && coming.isDone()) {
            try {
                now = coming.join();
                trouble = "";
            } catch (CompletionException e) {
                now = null;
                trouble = reason(e);
            }
            coming = null;
        }
        Cut wanted = Cut.of(s.ownCape);
        v.picture = now != null && now.cut.file.equals(wanted.file) ? now.picture : null;
        boolean useful = v.cape == Visuals.Cape.MY_PICTURE || VistaClient.ours(minecraft.gui.screen());
        if (coming == null && useful && !wanted.file.isEmpty() && !Objects.equals(wanted, tried)) {
            tried = wanted;
            CapePicture.Source known = now != null && now.cut.file.equals(wanted.file) ? now.source : null;
            coming = CompletableFuture.supplyAsync(() -> {
                try {
                    // Only a name, never a way out of the folder.
                    CapePicture.Source source = known != null ? known
                            : PictureFile.read(FOLDER.resolve(Path.of(wanted.file).getFileName()));
                    return new Made(source, new CapePicture(source, wanted.whole, wanted.zoom, wanted.x, wanted.y), wanted);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }, Util.backgroundExecutor());
        }
    }
}
