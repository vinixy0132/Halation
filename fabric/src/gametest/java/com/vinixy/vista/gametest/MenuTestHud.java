package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.HudElement;
import com.vinixy.vista.core.Music;
import com.vinixy.vista.core.MusicService;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.fabric.HudEditorScreen;
import com.vinixy.vista.fabric.VistaClient;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Shows every part of the HUD, moves parts with the mouse and plays songs. The songs need a folder that is on the PATH and
 * named in VISTA_SONGS; a pretend playerctl is put there, so no real player is asked.
 */
public final class MenuTestHud implements FabricClientGameTest {
    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;

    private record Song(MusicService service, String player, String title, String artist, String url, String cover) {
    }

    private static final List<Song> SONGS = List.of(
            new Song(MusicService.SPOTIFY, "spotify", "Paper Lanterns", "Mira Voss",
                    "https://open.spotify.com/track/1", "png"),
            new Song(MusicService.YOUTUBE, "firefox", "Neon Rain (Official Video)", "The Low Tides",
                    "https://www.youtube.com/watch?v=1", "jpg"),
            new Song(MusicService.AMAZON_MUSIC, "chromium", "A Very Long Way Home Through the Snow", "Northern Arcade",
                    "https://music.amazon.com/albums/1", "png"),
            new Song(MusicService.SOUNDCLOUD, "chromium", "Halcyon", "dj quiet",
                    "https://soundcloud.com/djquiet/halcyon", ""));

    private ClientGameTestContext context;

    @Override
    public void runTest(ClientGameTestContext game) {
        context = game;
        VistaSettings s = VistaClient.settings();
        String songs = System.getenv("VISTA_SONGS");
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            for (String command : new String[] {"gamerule minecraft:show_advancement_messages false",
                "item replace entity @p armor.head with diamond_helmet[damage=300]",
                "item replace entity @p armor.chest with netherite_chestplate[damage=20]",
                "item replace entity @p armor.legs with diamond_leggings[damage=100]",
                "item replace entity @p armor.feet with iron_boots[damage=150]",
                "item replace entity @p weapon.mainhand with diamond_sword",
                "item replace entity @p weapon.offhand with totem_of_undying", "give @p totem_of_undying 2",
                "give @p end_crystal 76", "give @p ender_pearl 16", "give @p golden_apple 8",
                "give @p enchanted_golden_apple 2",
                "effect give @p speed 90 1", "effect give @p strength 45 0"}) {
                world.getServer().runCommand(command);
            }
            s.elements.forEach(e -> e.enabled = true);
            context.getInput().lookAt(0, 10);
            context.waitTicks(30);
            context.takeScreenshot("menu-hud-all");
            List<?> stock = ((List<?>) context.computeOnClient(minecraft -> ask("HudLayer", "stock", minecraft.player))).subList(0, 4);
            check(stock.equals(List.of(3, 76, 16, 10)), "the supplies are " + stock);

            // The made-up songs below are not looked up on the internet.
            s.lyricBar(false);
            editor(s);
            if (songs != null) {
                music(s, Path.of(songs));
            }
        }
    }

    private void editor(VistaSettings s) {
        context.setScreen(() -> new HudEditorScreen(null));
        context.waitTicks(10);
        HudElement fps = s.elements.getFirst();
        // Any of the others could catch the pill on its way.
        List<HudElement> others = s.elements.stream().filter(e -> e != fps && e.enabled).toList();
        others.forEach(e -> e.enabled = false);
        drag(fps, 70, 85, false);
        others.stream().filter(e -> !List.of("smash", "day", "server", "memory").contains(e.id))
                .forEach(e -> e.enabled = true);
        check(fps.offsetX == 75 && fps.offsetY == 90, "drag ended at " + fps.offsetX + ", " + fps.offsetY);
        drag(fps, -68, -87, false);
        check(fps.offsetX == 5 && fps.offsetY == 5, "no snapping to the edge: " + fps.offsetX + ", " + fps.offsetY);
        drag(fps, 2, 2, true);
        check(fps.offsetX == 7 && fps.offsetY == 7, "Shift did not stop the snapping: " + fps.offsetX + ", " + fps.offsetY);
        context.getInput().pressMouse(RIGHT);
        context.waitTicks(2);
        check(!fps.enabled, "right-click did not turn the element off");
        context.getInput().pressKey(InputConstants.KEY_RIGHT);
        context.getInput().pressKey(InputConstants.KEY_DOWN);
        context.waitTick();
        check(fps.offsetX == 8 && fps.offsetY == 8, "the arrow keys moved it to " + fps.offsetX + ", " + fps.offsetY);
        context.takeScreenshot("menu-hud-editor");
        context.getInput().pressMouse(RIGHT);
        fps.moveTo(5, 5, new HudElement.Size(10, 10), 427, 240);
        // Held in the middle, the guides stay on the picture.
        HudElement music = s.elements.stream().filter(e -> e.id.equals("music")).findFirst().orElseThrow();
        int[] at = grab(music);
        cursor(at[0] - 60, at[1] - 40);
        context.waitTicks(4);
        context.takeScreenshot("menu-hud-editor-drag");
        cursor(at[0], at[1]);
        context.waitTick();
        context.getInput().releaseMouse(LEFT);
        check(fps.enabled, "right-click did not turn the element on again");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(null);
    }

    /** Takes an element with the left button a little inside its corner. */
    private int[] grab(HudElement e) {
        int[] corner = context.computeOnClient(minecraft -> {
            Object size = ask(minecraft.gui.screen(), "size", e);
            HudElement.Size its = (HudElement.Size) size;
            return new int[] {e.left(minecraft.getWindow().getGuiScaledWidth(), its.width()) + 4,
                e.top(minecraft.getWindow().getGuiScaledHeight(), its.height()) + 4};
        });
        cursor(corner[0], corner[1]);
        context.waitTick();
        context.getInput().holdMouse(LEFT);
        context.waitTick();
        return corner;
    }

    private void drag(HudElement e, int dx, int dy, boolean shift) {
        int[] from = grab(e);
        if (shift) {
            context.getInput().holdShift();
        }
        cursor(from[0] + dx, from[1] + dy);
        context.waitTick();
        context.getInput().releaseMouse(LEFT);
        if (shift) {
            context.getInput().releaseShift();
        }
        context.waitTick();
    }

    private void cursor(double x, double y) {
        double scale = context.computeOnClient(minecraft -> (double) minecraft.getWindow().getGuiScale());
        context.getInput().setCursorPos(x * scale, y * scale);
    }

    private void music(VistaSettings s, Path folder) {
        try {
            Path script = Files.writeString(folder.resolve("playerctl"), "#!/bin/sh\ncd '" + folder
                    + "'\ncase \"$*\" in\n*artUrl*) cat art ;;\n*) cat song ;;\nesac\n");
            check(script.toFile().setExecutable(true), "no permission for the pretend player");
            for (Song song : SONGS) {
                String name = song.service.name().toLowerCase(Locale.ROOT);
                String art = "https://example.com/cover.png";
                if (!song.cover.isEmpty()) {
                    Path file = folder.resolve(name + " cover." + song.cover);
                    ImageIO.write(cover(song.service.ordinal()), song.cover, file.toFile());
                    art = "file://" + file.toString().replace(" ", "%20");
                }
                Files.writeString(folder.resolve("art"), art + "\n");
                Files.writeString(folder.resolve("song"), String.join("\t", song.player, "Playing", "83000000", "214000000",
                        song.title, song.artist, song.url) + "\n");
                context.waitFor(minecraft -> playing(song), 400);
                context.waitTicks(4);
                context.takeScreenshot("menu-music-" + name);
            }
            s.elements.stream().filter(e -> e.id.equals("music")).forEach(e -> e.enabled = false);
            context.waitFor(minecraft -> ask("MusicPlayer", "current") == null, 100);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static boolean playing(Song song) {
        Music now = (Music) ask("MusicPlayer", "current");
        return now != null && now.service() == song.service && song.title.startsWith(now.title())
                && (song.cover.isEmpty() ? now.cover() == 0 : ask("MusicPlayer", "cover", now.cover()) != null);
    }

    /** A made-up record sleeve: a sun behind waves. */
    private static BufferedImage cover(int hue) {
        BufferedImage image = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setPaint(new GradientPaint(0, 0, Color.getHSBColor(hue * 0.17F, 0.75F, 0.95F), 0, 300,
                Color.getHSBColor(hue * 0.17F + 0.18F, 0.8F, 0.35F)));
        g.fillRect(0, 0, 300, 300);
        g.setColor(Color.getHSBColor(hue * 0.17F + 0.5F, 0.25F, 1));
        g.fillOval(90, 60, 120, 120);
        for (int i = 0; i < 5; i++) {
            g.setColor(Color.getHSBColor(hue * 0.17F + 0.12F + i * 0.02F, 0.85F, 0.75F - i * 0.13F));
            for (int x = 0; x < 300; x++) {
                int y = (int) (160 + i * 28 + 10 * Math.sin(x / 28.0 + i * 1.7));
                g.fillRect(x, y, 1, 300 - y);
            }
        }
        g.dispose();
        return image;
    }

    /** Asks something that is not public: a static method of a class of the mod, or a method of an object. */
    private static Object ask(Object where, String name, Object... values) {
        try {
            Class<?> type = where instanceof String s ? Class.forName(VistaClient.class.getPackageName() + "." + s)
                    : where.getClass();
            for (Method m : type.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == values.length) {
                    m.setAccessible(true);
                    return m.invoke(where, values);
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        throw new AssertionError("no " + name + " in " + where);
    }

    private static void check(boolean right, String problem) {
        if (!right) {
            throw new AssertionError(problem);
        }
    }
}
