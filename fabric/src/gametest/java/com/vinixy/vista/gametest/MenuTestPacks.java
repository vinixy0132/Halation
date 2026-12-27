package com.vinixy.vista.gametest;

import com.vinixy.vista.core.TexturePack;
import com.vinixy.vista.core.VistaSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Fetches a small texture pack from Modrinth, switches it on and off and changes to another one. Needs the internet. */
public final class MenuTestPacks extends MenuTestMouse {
    private static final int ROW = 47;

    @Override
    void use(VistaSettings s) {
        try {
            for (TexturePack pack : TexturePack.values()) {
                Files.deleteIfExists(folder().resolve(pack.file()));
            }
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        // A run before this one may have left a pack on. The game still lists files that were deleted just now.
        context.runOnClient(minecraft -> minecraft.getResourcePackRepository().setSelected(List.of()));
        page(5);
        tab(3);
        for (TexturePack.Mode mode : TexturePack.Mode.offered()) {
            chip("Popular packs for", mode.title);
            picture("packs-" + mode.name().toLowerCase(java.util.Locale.ROOT));
        }
        fetch(TexturePack.KLASIC_ROMANCE);
        picture("packs-on");
        fetch(TexturePack.WOOL_SIMPLE);
        check(!context.computeOnClient(minecraft -> on(TexturePack.KLASIC_ROMANCE)), "two packs are on");
        press(TexturePack.WOOL_SIMPLE);
        context.waitFor(minecraft -> !on(TexturePack.WOOL_SIMPLE) && minecraft.gui.overlay() == null, 1200);
        try (var files = Files.list(folder())) {
            List<String> left = files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".part")).toList();
            check(left.isEmpty(), "half files were left: " + left);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        page(7);
        tab(1);
        chip("In the world", "Sky");
        chip("In the world", "Floor");
        s.lyricBar(true);
        picture("lyrics");
        s.lyricBar(false);
        check(s.lyrics(), "the lyrics were not switched on");
        chip("In the world", "Sky");
        chip("In the world", "Floor");
        check(!s.lyrics(), "the lyrics were not switched off");
    }

    private Path folder() {
        return context.computeOnClient(Minecraft::getResourcePackDirectory);
    }

    private static boolean on(TexturePack pack) {
        return Minecraft.getInstance().getResourcePackRepository().getSelectedIds().contains("file/" + pack.file());
    }

    private void press(TexturePack pack) {
        chip("Popular packs for", pack.mode.title);
        int index = pack.mode.packs().indexOf(pack);
        int[] at = row("Packs", index * ROW, ROW);
        click(at[0] + at[2] - 30, at[1] + 11 + index * ROW);
    }

    private void fetch(TexturePack pack) {
        press(pack);
        context.waitFor(minecraft -> on(pack), 1200);
        context.waitFor(minecraft -> minecraft.gui.overlay() == null, 1200);
    }
}
