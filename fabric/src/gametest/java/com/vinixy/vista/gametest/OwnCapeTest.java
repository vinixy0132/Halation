package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldTheme;
import com.vinixy.vista.fabric.MenuScreen;
import com.vinixy.vista.fabric.OwnCapes;
import com.vinixy.vista.fabric.VistaClient;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Own pictures as a cape: still, moving, whole, zoomed, on an elytra, and a file that is no picture. */
public final class OwnCapeTest implements FabricClientGameTest {
    /** The mod takes files, so the pictures are laid out as files first. */
    private static Path pictures() {
        try {
            Path folder = Files.createTempDirectory("vista-capes");
            for (String name : List.of("evening.png", "evening.jpg", "skincape.png", "rings.gif", "broken.png")) {
                try (InputStream in = OwnCapeTest.class.getResourceAsStream("/capes/" + name)) {
                    Files.copy(in, folder.resolve(name));
                }
            }
            return folder;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        Path pictures = pictures();
        var settings = VistaClient.settings();
        Visuals v = settings.visuals;
        context.getInput().resizeWindow(1280, 720);
        context.runOnClient(mc -> mc.options.guiScale().set(3));
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            for (String c : List.of("gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false",
                    "gamerule show_advancement_messages false", "time set 4000")) {
                world.getServer().runCommand(c);
            }
            world.getServer().runOnServer(server -> WorldLookTest.landscape(server.overworld()));
            WorldLookTest.plant(world);
            world.getServer().runCommand("fill -1 -57 35 1 -54 37 air");
            world.getServer().runCommand("fill -1 -58 35 1 -58 37 barrier");
            settings.hudVisible = false;
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("tp @p 0 -57 36 200 8");
            context.runOnClient(mc -> {
                WorldTheme.VANILLA.wear(v);
                mc.player.getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(2.6);
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            });
            for (String name : List.of("evening.png", "evening.jpg", "skincape.png", "rings.gif")) {
                context.runOnClient(mc -> OwnCapes.take(pictures.resolve(name)));
                context.waitFor(mc -> v.picture != null && settings.ownCape.file.equals(name), 200);
                context.waitTicks(20);
                context.takeScreenshot(name.replace('.', '_'));
            }
            context.waitTicks(5);
            context.takeScreenshot("rings_later");
            context.runOnClient(mc -> OwnCapes.take(pictures.resolve("evening.png")));
            context.waitFor(mc -> v.picture != null && settings.ownCape.file.equals("evening.png"), 200);
            settings.ownCape.whole = true;
            context.waitTicks(20);
            context.takeScreenshot("evening_whole");
            settings.ownCape.whole = false;
            settings.ownCape.zoom = 2.2;
            settings.ownCape.x = 0.1;
            world.getServer().runCommand("item replace entity @p armor.chest with elytra");
            context.waitTicks(40);
            context.takeScreenshot("elytra");
            world.getServer().runCommand("item replace entity @p armor.chest with air");
            context.runOnClient(mc -> mc.gui.setScreen(new MenuScreen()));
            context.waitTicks(20);
            context.runOnClient(mc -> {
                try {
                    var open = MenuScreen.class.getDeclaredMethod("open", int.class, int.class);
                    open.setAccessible(true);
                    open.invoke(mc.gui.screen(), 2, 2);
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError(e);
                }
            });
            context.waitTicks(60);
            context.takeScreenshot("menu");
            context.runOnClient(mc -> mc.gui.screen().onFilesDrop(List.of(pictures.resolve("broken.png"))));
            context.waitTicks(20);
            context.takeScreenshot("menu_broken");
        }
    }
}
