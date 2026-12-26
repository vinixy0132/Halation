package com.vinixy.halation.paper;

import com.vinixy.vista.core.OutfitRelay;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.event.player.PlayerShowEntityEvent;
import org.bukkit.event.player.PlayerUnregisterChannelEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

/** Passes outfits on. Only players whose mod asks for it get anything, and nothing is saved. */
public final class HalationShare extends JavaPlugin implements Listener, PluginMessageListener {
    private static final String CHANNEL = OutfitRelay.SPACE + ":" + OutfitRelay.NAME;

    private final OutfitRelay<Player> relay = new OutfitRelay<>(this::send);

    @Override
    public void onEnable() {
        getServer().getMessenger().registerOutgoingPluginChannel(this, CHANNEL);
        getServer().getMessenger().registerIncomingPluginChannel(this, CHANNEL, this);
        getServer().getPluginManager().registerEvents(this, this);
        for (Player p : getServer().getOnlinePlayers()) {
            if (p.getListeningPluginChannels().contains(CHANNEL)) {
                relay.show(p.getUniqueId(), p);
            }
        }
    }

    @Override
    public void onDisable() {
        relay.clear();
    }

    private void send(Player to, byte[] message) {
        OutfitRelay.News news = OutfitRelay.News.read(message);
        Player who = news == null ? null : Bukkit.getPlayer(news.who());
        // An outfit must not tell that someone hidden is online.
        if (who == null || to.canSee(who)) {
            to.sendPluginMessage(this, CHANNEL, message);
        }
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        relay.wear(player.getUniqueId(), message, System.currentTimeMillis());
    }

    @EventHandler
    public void onListen(PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(CHANNEL)) {
            relay.show(event.getPlayer().getUniqueId(), event.getPlayer());
        }
    }

    @EventHandler
    public void onStop(PlayerUnregisterChannelEvent event) {
        if (event.getChannel().equals(CHANNEL)) {
            relay.hide(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onAppear(PlayerShowEntityEvent event) {
        if (event.getEntity() instanceof Player shown) {
            relay.again(event.getPlayer().getUniqueId(), shown.getUniqueId());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        relay.leave(event.getPlayer().getUniqueId());
    }
}
