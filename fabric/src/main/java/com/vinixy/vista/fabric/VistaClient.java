package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Zoom;
import java.io.IOException;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VistaClient implements ClientModInitializer {
    static final Logger LOGGER = LoggerFactory.getLogger("Vista");
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("vista.properties");
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(id("main"));

    private static final KeyMapping MENU = new KeyMapping("key.vista.menu", InputConstants.KEY_RSHIFT, CATEGORY);
    private static final KeyMapping ZOOM_KEY = new KeyMapping("key.vista.zoom", InputConstants.KEY_C, CATEGORY);
    private static final KeyMapping HUD_KEY = new KeyMapping("key.vista.hud", InputConstants.KEY_H, CATEGORY);

    private static final Zoom ZOOM = new Zoom();
    private static long lastZoomNanos;
    /** Stays close without holding the key, until the key is pressed. */
    static boolean zoomed;
    private static VistaSettings settings = new VistaSettings();
    /** Ticks between looks at whether something was changed in an open menu. */
    private static final int SAVE_EVERY = 20;
    private static int ticks;
    /** What the settings were when they were last written. */
    private static int written;

    @Override
    public void onInitializeClient() {
        try {
            settings = VistaSettings.load(FILE);
        } catch (IOException e) {
            LOGGER.warn("Could not read {}, using default settings", FILE, e);
        }
        written = settings.state();
        KeyMappingHelper.registerKeyMapping(MENU);
        KeyMappingHelper.registerKeyMapping(ZOOM_KEY);
        KeyMappingHelper.registerKeyMapping(HUD_KEY);
        // The last layers are drawn together with the subtitles, which can be after the screens and messages of the game.
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("hud"), new HudLayer());
        new EffectsLayer().register();
        new LyricLayer().register();
        Combat.register();
        WorldLook.register();
        MenuSkin.register();
        MusicPlayer.register();
        ToolKit.register(CATEGORY);
        QuickWheel.register(CATEGORY);
        WeaponLook.register(CATEGORY);
        Updates.register();
        OwnCapes.register();
        AirLook.register();
        OutfitShare.register();
        OnDiscord.register();
        ClientLifecycleEvents.CLIENT_STARTED.register(minecraft -> VistaTexture.upload());
        ClientTickEvents.END_CLIENT_TICK.register(VistaClient::handleKeys);
        ClientLifecycleEvents.CLIENT_STOPPING.register(minecraft -> saveChanges());
    }

    private static void handleKeys(Minecraft minecraft) {
        while (HUD_KEY.consumeClick()) {
            settings.hudVisible = !settings.hudVisible;
            save();
        }
        while (MENU.consumeClick()) {
            if (minecraft.gui.screen() == null) {
                minecraft.gui.setScreen(MenuChoice.open());
            }
        }
        // A game that crashes or is closed with the menu open keeps what was set.
        if (++ticks % SAVE_EVERY == 0 && ours(minecraft.gui.screen())) {
            saveChanges();
        }
        QuickWheel.tick(minecraft);
        zoomed &= minecraft.player != null;
    }

    public static VistaSettings settings() {
        return settings;
    }

    static boolean ours(Screen screen) {
        return screen instanceof MenuBase || screen instanceof MenuScreen || screen instanceof HudEditorScreen;
    }

    private static void saveChanges() {
        if (settings.state() != written) {
            save();
        }
    }

    public static void save() {
        try {
            settings.save(FILE);
            written = settings.state();
        } catch (IOException e) {
            LOGGER.warn("Could not save {}", FILE, e);
        }
    }

    /** Called once per frame with the game's field of view. */
    public static float zoomFov(float fov) {
        long now = System.nanoTime();
        zoomed &= !ZOOM_KEY.isDown();
        ZOOM.advance(ZOOM_KEY.isDown() || zoomed, Math.min(0.1, (now - lastZoomNanos) / 1e9));
        lastZoomNanos = now;
        return (float) (ZOOM.apply(fov, settings.zoomStrength) * Moments.fov());
    }

    /** Slows the mouse by the same amount as the zoom, so aiming feels the same on screen. */
    public static double zoomMouse(double movement) {
        return ZOOM.apply(movement, settings.zoomStrength);
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("vista", path);
    }
}
