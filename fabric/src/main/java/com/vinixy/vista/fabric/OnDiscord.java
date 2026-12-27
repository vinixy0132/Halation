package com.vinixy.vista.fabric;

import com.vinixy.vista.core.DiscordStatus;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;

/** Tells Discord whether the player is in a menu, a world or on a server. Never which one. */
final class OnDiscord {
    private static final int EVERY = 20;
    private static DiscordStatus status;
    private static String about;
    private static String game;
    private static int ticks;

    private OnDiscord() {
    }

    static void register() {
        String place = System.getProperty("vista.discord");
        // A test must not show up on the profile of whoever runs it.
        if (place == null && FabricLoader.getInstance().isDevelopmentEnvironment()) {
            return;
        }
        ModContainer mod = FabricLoader.getInstance().getModContainer("vista").orElseThrow();
        game = "Minecraft " + FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion()
                .getFriendlyString();
        about = "Halation " + mod.getMetadata().getVersion().getFriendlyString() + ", " + game;
        status = new DiscordStatus(place == null
                ? DiscordStatus.places(System.getProperty("os.name", ""), System::getenv) : List.of(place));
        status.start();
        ClientTickEvents.END_CLIENT_TICK.register(OnDiscord::tick);
    }

    private static void tick(Minecraft minecraft) {
        if (ticks++ % EVERY == 0) {
            String where = minecraft.level == null ? "In the menus"
                    : minecraft.hasSingleplayerServer() ? "In a world" : "On a server";
            status.show(VistaClient.settings().discord
                    ? new DiscordStatus.Shown(where, DiscordStatus.look(VistaClient.settings(), game), about) : null);
        }
    }
}
