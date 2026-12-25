package com.vinixy.vista.fabric;

import com.vinixy.vista.core.GameView;
import com.vinixy.vista.fabric.mixin.ToolsCooldownAccessor;
import com.vinixy.vista.fabric.mixin.ToolsCooldownsAccessor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Facts about your own player for the HUD. */
final class BodyFacts {
    private static double speed;

    private BodyFacts() {
    }

    static void tick(Minecraft minecraft) {
        LocalPlayer p = minecraft.player;
        double now = p == null ? 0 : Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 20;
        speed += (now - speed) * 0.4;
    }

    static GameView.Body now(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return GameView.Body.NONE;
        }
        Runtime memory = Runtime.getRuntime();
        ServerData server = minecraft.getCurrentServer();
        return new GameView.Body(speed, ToolKit.movement(), cooldowns(player), player.getFoodData().getSaturationLevel(),
                server == null ? "" : server.ip, minecraft.level.getOverworldClockTime() / 24000,
                (int) ((memory.totalMemory() - memory.freeMemory()) * 100 / memory.maxMemory()),
                ToolKit.tools().armorWarning);
    }

    private static List<GameView.Cooldown> cooldowns(LocalPlayer player) {
        ToolsCooldownsAccessor all = (ToolsCooldownsAccessor) player.getCooldowns();
        List<GameView.Cooldown> waiting = new ArrayList<>();
        all.vista$all().forEach((group, wait) -> {
            ToolsCooldownAccessor time = (ToolsCooldownAccessor) wait;
            int left = time.vista$end() - all.vista$now();
            // Groups made up by a server have no item to take the name from.
            if (left > 0) {
                BuiltInRegistries.ITEM.getOptional(group).ifPresent(item -> waiting.add(new GameView.Cooldown(
                        new ItemStack(item).getHoverName().getString(),
                        left / (double) (time.vista$end() - time.vista$start()), left / 20.0)));
            }
        });
        waiting.sort(Comparator.comparingDouble(GameView.Cooldown::seconds));
        return waiting;
    }
}
