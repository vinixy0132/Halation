package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.vinixy.vista.core.SkinColor;
import java.io.IOException;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

/** The colour of your own skin, read from the picture the game has already loaded. */
final class SkinTone {
    private static Identifier known;
    private static int color = SkinColor.USUAL;

    private SkinTone() {
    }

    static int of(LocalPlayer player) {
        Identifier skin = player.getSkin().body().texturePath();
        if (!skin.equals(known)) {
            known = skin;
            color = read(skin);
        }
        return color;
    }

    private static int read(Identifier skin) {
        Minecraft minecraft = Minecraft.getInstance();
        // Skins from the internet only exist as a texture, the usual ones are files of the game.
        if (minecraft.getTextureManager().getTexture(skin) instanceof DynamicTexture own && own.getPixels() != null) {
            return of(own.getPixels());
        }
        var file = minecraft.getResourceManager().getResource(skin);
        if (file.isEmpty()) {
            return SkinColor.USUAL;
        }
        try (InputStream in = file.get().open(); NativeImage image = NativeImage.read(in)) {
            return of(image);
        } catch (IOException e) {
            LoggerFactory.getLogger("Vista").warn("Could not read the skin {}", skin, e);
            return SkinColor.USUAL;
        }
    }

    private static int of(NativeImage image) {
        int fine = Math.max(1, image.getWidth() / 64);
        return image.getHeight() < 32 * fine ? SkinColor.USUAL
                : SkinColor.of((x, y) -> image.getPixel(x * fine + fine / 2, y * fine + fine / 2));
    }
}
