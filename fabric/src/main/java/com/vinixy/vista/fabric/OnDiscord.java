package com.vinixy.vista.fabric;

import com.vinixy.vista.core.DiscordStatus;
import com.vinixy.vista.core.VistaSettings;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** Tells Discord which Minecraft is played with Halation, and whether in a menu, a world or on which server. */
final class OnDiscord {
    private static final int EVERY = 20;
    private static DiscordStatus status;
    private static String version;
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
        version = mod.getMetadata().getVersion().getFriendlyString();
        status = new DiscordStatus(place == null
                ? DiscordStatus.places(System.getProperty("os.name", ""), System::getenv) : List.of(place));
        status.start();
        ClientTickEvents.END_CLIENT_TICK.register(OnDiscord::tick);
    }

    private static void tick(Minecraft minecraft) {
        if (ticks++ % EVERY == 0) {
            VistaSettings settings = VistaClient.settings();
            status.show(settings.discord ? now(minecraft, settings) : null);
        }
    }

    private static DiscordStatus.Shown now(Minecraft minecraft, VistaSettings settings) {
        String where = "In the menus";
        String server = null;
        if (minecraft.level != null && minecraft.hasSingleplayerServer()) {
            where = "In a world";
        } else if (minecraft.level != null) {
            ServerData data = minecraft.getCurrentServer();
            // A Realm or a world opened to the same network belongs to friends.
            server = !settings.discordServer || data == null || data.isRealm() || data.isLan() ? null
                    : DiscordStatus.openServer(data.ip);
            where = server == null ? "On a server" : "On " + DiscordStatus.withoutPort(server);
        }
        return new DiscordStatus.Shown(game, where, DiscordStatus.about(settings, version), server);
    }
}
