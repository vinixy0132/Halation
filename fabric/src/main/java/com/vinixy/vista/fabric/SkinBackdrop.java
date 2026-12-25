package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Atlas;
import com.vinixy.vista.core.Atlas.Sprite;
import com.vinixy.vista.core.Backdrop;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Look;
import com.vinixy.vista.core.Scenery;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.Visuals.Ambience;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** The theme's landscape behind menus: a sky, the land in front of it, and what floats in the air. */
final class SkinBackdrop {
    /** How much larger than the window the picture is, so that it can move. */
    private static final double SPARE = 1.05;
    private static final int SPECKS = 34;
    private static final long FADE_MILLIS = 500;

    private static Object shown;
    private static long since;
    private static double lookX;
    private static double lookY;

    private SkinBackdrop() {
    }

    static boolean draw(GuiGraphicsExtractor graphics, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        Visuals visuals = VistaClient.settings().visuals;
        Look look = visuals.look();
        if (width <= 0 || height <= 0) {
            return false;
        }
        long now = Util.getMillis();
        double seconds = now / 1000.0 * minecraft.options.panoramaSpeed().get();
        // Leans a little to where the mouse is, and never stands quite still.
        double mouseX = minecraft.mouseHandler.xpos() / Math.max(1, minecraft.getWindow().getScreenWidth()) - 0.5;
        double mouseY = minecraft.mouseHandler.ypos() / Math.max(1, minecraft.getWindow().getScreenHeight()) - 0.5;
        double step = 1 - Math.exp(-minecraft.getDeltaTracker().getRealtimeDeltaTicks() / 6.0);
        lookX += (Math.clamp(mouseX, -0.5, 0.5) - lookX) * step;
        lookY += (Math.clamp(mouseY, -0.5, 0.5) - lookY) * step;
        double moveX = lookX * 0.8 + Math.sin(seconds * 0.11) * 0.6;
        double moveY = lookY * 0.6 + Math.sin(seconds * 0.07 + 1) * 0.3;

        // A few sizes are enough for every shape of window.
        int across = minecraft.getWindow().getWidth() > 1300 ? 1600 : 960;
        int down = (int) Math.round(across / (Math.round(5.0 * width / height) / 5.0));
        Look bare = new Look(look.top(), look.middle(), look.horizon(), look.stars(), look.aurora(), look.nebula(),
                look.body(), Scenery.NONE, look.land());
        Identifier sky = Pictures.get(List.of("backdrop", look, across, down), across, down, true,
                () -> Backdrop.paint(bare, across, down));
        Identifier land = look.scenery() == Scenery.NONE ? sky : Pictures.get(List.of("backdrop land", look, across, down),
                across, down, true, () -> land(look, bare, across, down));

        graphics.fillGradient(0, 0, width, height, look.top() | 0xFF000000, look.horizon() | 0xFF000000);
        if (sky != null && land != null) {
            if (!sky.equals(shown)) {
                shown = sky;
                since = now;
            }
            int color = Colors.fade(Colors.WHITE, Math.max(0.02, (now - since) / (double) FADE_MILLIS));
            picture(graphics, sky, width, height, across, down, -moveX * 0.35, -moveY * 0.35, color);
            if (!land.equals(sky)) {
                picture(graphics, land, width, height, across, down, -moveX, -moveY, color);
            }
        }
        specks(graphics, visuals, width, height, seconds, moveX, moveY);
        // Keeps the logo and the lines at the edges readable in front of a bright sky.
        int shade = Colors.mix(visuals.theme.surface | 0xFF000000, 0xFF000000, 0.4) & 0xFFFFFF;
        graphics.fillGradient(0, 0, width, height / 2, shade | 0x70000000, shade);
        graphics.fillGradient(0, height * 2 / 3, width, height, shade, shade | 0x90000000);
        return true;
    }

    /** Only the land: everything that is different without it. */
    private static int[] land(Look look, Look bare, int width, int height) {
        int[] all = Backdrop.paint(look, width, height);
        int[] sky = Backdrop.paint(bare, width, height);
        for (int i = 0; i < all.length; i++) {
            if (all[i] == sky[i]) {
                all[i] &= 0xFFFFFF;
            }
        }
        return all;
    }

    /** Fills the window with a picture whatever their shapes are. The move is a share of what there is to spare. */
    private static void picture(GuiGraphicsExtractor graphics, Identifier id, int width, int height, int across, int down,
                                double moveX, double moveY, int color) {
        double scale = Math.max(width / (double) across, height / (double) down) * SPARE;
        double spare = Math.min(width, height) * (SPARE - 1) / 2;
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) ((width - across * scale) / 2 + moveX * spare),
                (float) ((height - down * scale) / 2 + moveY * spare));
        graphics.pose().scale((float) scale, (float) scale);
        graphics.blit(RenderPipelines.GUI_TEXTURED, id, 0, 0, 0, 0, across, down, across, down, color);
        graphics.pose().popMatrix();
    }

    private static void specks(GuiGraphicsExtractor graphics, Visuals visuals, int width, int height, double seconds,
                               double moveX, double moveY) {
        Ambience style = visuals.ambience;
        if (style == Ambience.NONE) {
            return;
        }
        int accent = visuals.theme.accent | 0xFF000000;
        for (int i = 0; i < SPECKS; i++) {
            double near = random(i, 1);
            double phase = random(i, 2) * Math.TAU;
            double fall = switch (style) {
                case EMBERS -> -0.05 - 0.05 * near;
                case FIREFLIES, STARDUST, NONE -> 0.006;
                case SNOW -> 0.035 + 0.04 * near;
                case PETALS, LEAVES -> 0.028 + 0.03 * near;
            };
            double drift = style == Ambience.PETALS || style == Ambience.LEAVES ? 0.02 : 0.004;
            double x = wrap(random(i, 3) + seconds * drift * (0.5 + near) + 0.012 * Math.sin(seconds * 0.6 + phase)
                    - moveX * 0.02 * near) * width;
            double y = wrap(random(i, 4) + seconds * fall + 0.008 * Math.sin(seconds * 0.4 + phase * 2)
                    - moveY * 0.02 * near) * height;
            double blink = 0.5 + 0.5 * Math.sin(seconds * (0.8 + near) + phase * 3);
            double turn = seconds * (0.3 + near * 0.5) + phase;
            double flat = 0.45 + 0.55 * Math.abs(Math.sin(seconds * 0.7 + phase * 2));
            int pale = Colors.mix(accent, Colors.WHITE, 0.35 + 0.4 * random(i, 5));
            switch (style) {
                case NONE -> {
                }
                case FIREFLIES, EMBERS -> {
                    speck(graphics, Sprite.GLOW, x, y, 7 + 9 * near, 1, 0, Colors.fade(accent, 0.5 * blink));
                    speck(graphics, Sprite.GLOW, x, y, 2 + 2 * near, 1, 0, Colors.fade(pale, 0.4 + 0.6 * blink));
                }
                case STARDUST -> speck(graphics, Sprite.SPARK, x, y, 5 + 11 * near, 1, 0,
                        Colors.fade(pale, 0.2 + 0.7 * blink));
                case SNOW -> speck(graphics, near > 0.7 ? Sprite.SNOW : Sprite.GLOW, x, y, 3 + 5 * near, 1, turn * 0.5,
                        Colors.fade(Colors.mix(pale, Colors.WHITE, 0.6), 0.45 + 0.45 * near));
                case PETALS -> speck(graphics, Sprite.PETAL, x, y, 4 + 7 * near, flat, turn,
                        Colors.fade(pale, 0.55 + 0.4 * near));
                case LEAVES -> speck(graphics, Sprite.LEAF, x, y, 5 + 7 * near, flat, turn, Colors.fade(Colors.mix(accent,
                        0xFFD9482E, random(i, 6) * 0.7), 0.6 + 0.4 * near));
            }
        }
    }

    private static void speck(GuiGraphicsExtractor graphics, Sprite sprite, double x, double y, double size, double flat,
                              double turn, int argb) {
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y).rotate((float) turn);
        graphics.pose().scale((float) (size / sprite.width), (float) (size / sprite.width * flat));
        graphics.blit(RenderPipelines.GUI_TEXTURED, VistaTexture.ID, -sprite.width / 2, -sprite.height / 2, sprite.x,
                sprite.y, sprite.width, sprite.height, sprite.width, sprite.height, Atlas.SIZE, Atlas.SIZE, argb);
        graphics.pose().popMatrix();
    }

    /** From 0 to 1, always the same for the same numbers. */
    private static double random(int index, int salt) {
        long h = (index * 0x9E3779B97F4A7C15L) ^ (salt * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
        return ((h ^ h >>> 29) >>> 11) / (double) (1L << 53);
    }

    private static double wrap(double amount) {
        // A little beyond the edges, so that nothing appears in plain view.
        return (amount - Math.floor(amount)) * 1.1 - 0.05;
    }
}
