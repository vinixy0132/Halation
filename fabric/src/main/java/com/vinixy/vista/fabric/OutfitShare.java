package com.vinixy.vista.fabric;

import com.vinixy.vista.core.OutfitCode;
import com.vinixy.vista.core.OutfitRelay;
import com.vinixy.vista.core.Share;
import java.nio.charset.StandardCharsets;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ClientboundPlayChannelEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Util;

/**
 * Swaps outfits with others through the server everyone is on. A server only hears from this when it says that it passes
 * outfits on and the player has switched it on.
 */
public final class OutfitShare {
    /** Time to click through a shelf without telling everyone about each piece. */
    private static final long PAUSE = 1000;
    private static final int EVERY = 5;

    /** The bare message. What is in it is checked by those who read it. */
    public record Words(byte[] bytes) implements CustomPacketPayload {
        static final Type<Words> TYPE = new Type<>(Identifier.fromNamespaceAndPath(OutfitRelay.SPACE, OutfitRelay.NAME));
        static final StreamCodec<FriendlyByteBuf, Words> CODEC = StreamCodec.of((buf, w) -> buf.writeBytes(w.bytes), buf -> {
            byte[] all = new byte[buf.readableBytes()];
            buf.readBytes(all);
            return new Words(all);
        });

        @Override
        public Type<Words> type() {
            return TYPE;
        }
    }

    /** For friends who join a world of the player's own. */
    private static final OutfitRelay<ServerPlayer> OWN_WORLD = new OutfitRelay<>((to, message) -> {
        if (ServerPlayNetworking.canSend(to, Words.TYPE)) {
            ServerPlayNetworking.send(to, new Words(message));
        }
    });

    private static boolean passes;
    private static boolean listens;
    /** What the server was told last, or null when it knows nothing yet. */
    private static String told;
    private static String wanted = "";
    private static long wantedSince;
    private static int ticks;

    private OutfitShare() {
    }

    /** Whether the server the player is on passes outfits on. */
    public static boolean passes() {
        return passes;
    }

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Words.TYPE, Words.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Words.TYPE, Words.CODEC);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, minecraft) -> minecraft.execute(OutfitShare::forget));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, minecraft) -> minecraft.execute(OutfitShare::forget));
        ClientTickEvents.END_CLIENT_TICK.register(OutfitShare::tick);

        ServerPlayNetworking.registerGlobalReceiver(Words.TYPE, (words, from) ->
                OWN_WORLD.wear(from.player().getUUID(), words.bytes, Util.getMillis()));
        ClientboundPlayChannelEvents.REGISTER.register((handler, sender, server, channels) -> {
            if (channels.contains(Words.TYPE.id())) {
                server.execute(() -> OWN_WORLD.show(handler.player.getUUID(), handler.player));
            }
        });
        ClientboundPlayChannelEvents.UNREGISTER.register((handler, sender, server, channels) -> {
            if (channels.contains(Words.TYPE.id())) {
                server.execute(() -> OWN_WORLD.hide(handler.player.getUUID()));
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                server.execute(() -> OWN_WORLD.leave(handler.player.getUUID())));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> OWN_WORLD.clear());
    }

    private static void forget() {
        passes = false;
        listens = false;
        told = null;
        Guests.clear();
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.player == null || ++ticks % EVERY != 0) {
            return;
        }
        Share s = VistaClient.settings().share;
        passes = ClientPlayNetworking.canSend(Words.TYPE);
        if (!passes) {
            return;
        }
        if (s.others != listens) {
            listens = s.others;
            if (listens) {
                ClientPlayNetworking.registerReceiver(Words.TYPE, (words, from) -> hear(words));
            } else {
                ClientPlayNetworking.unregisterReceiver(Words.TYPE.id());
                Guests.clear();
            }
        }
        String now = s.mine ? OutfitCode.write(VistaClient.settings().visuals) : "";
        long time = Util.getMillis();
        if (!now.equals(wanted)) {
            wanted = now;
            wantedSince = time;
        }
        // Someone who shares nothing is not even mentioned to the server.
        if (!now.equals(told == null ? "" : told) && time - wantedSince >= PAUSE) {
            told = now;
            ClientPlayNetworking.send(new Words(now.getBytes(StandardCharsets.US_ASCII)));
        }
    }

    private static void hear(Words words) {
        OutfitRelay.News news = OutfitRelay.News.read(words.bytes);
        if (news != null) {
            Guests.news(news);
        }
    }
}
