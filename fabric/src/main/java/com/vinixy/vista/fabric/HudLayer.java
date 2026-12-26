package com.vinixy.vista.fabric;

import com.vinixy.vista.core.GameView;
import com.vinixy.vista.core.HudDodge;
import com.vinixy.vista.core.Supply;
import com.vinixy.vista.fabric.mixin.HudChatAccessor;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Util;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** Reads the local player once per frame and draws the HUD from it. */
final class HudLayer implements HudElement {
    private static final List<EquipmentSlot> ARMOR =
            List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    /** Enchanted apples heal the same hearts, so they are counted with the golden ones. */
    private static final Map<Item, Supply> SUPPLIES = Map.ofEntries(
            Map.entry(Items.TOTEM_OF_UNDYING, Supply.TOTEM), Map.entry(Items.END_CRYSTAL, Supply.CRYSTAL),
            Map.entry(Items.ENDER_PEARL, Supply.PEARL), Map.entry(Items.GOLDEN_APPLE, Supply.GOLDEN_APPLE),
            Map.entry(Items.ENCHANTED_GOLDEN_APPLE, Supply.GOLDEN_APPLE), Map.entry(Items.OBSIDIAN, Supply.OBSIDIAN),
            Map.entry(Items.RESPAWN_ANCHOR, Supply.ANCHOR), Map.entry(Items.GLOWSTONE, Supply.GLOWSTONE),
            Map.entry(Items.WIND_CHARGE, Supply.WIND_CHARGE), Map.entry(Items.FIREWORK_ROCKET, Supply.ROCKET),
            Map.entry(Items.TNT_MINECART, Supply.TNT_CART), Map.entry(Items.RAIL, Supply.RAIL),
            Map.entry(Items.POWERED_RAIL, Supply.RAIL), Map.entry(Items.DETECTOR_RAIL, Supply.RAIL),
            Map.entry(Items.ACTIVATOR_RAIL, Supply.RAIL), Map.entry(Items.ARROW, Supply.ARROW),
            Map.entry(Items.SPECTRAL_ARROW, Supply.ARROW), Map.entry(Items.TIPPED_ARROW, Supply.ARROW),
            Map.entry(Items.EXPERIENCE_BOTTLE, Supply.XP_BOTTLE), Map.entry(Items.COBWEB, Supply.COBWEB));

    private final HudDodge dodge = new HudDodge();
    /** Not Util.getMillis(): the game changes the clock behind that when its window opens. */
    private final long startNanos = System.nanoTime();

    HudLayer() {
        MenuStage.register();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        long now = Util.getMillis();
        if (player == null || minecraft.gui.hud.isHidden() || minecraft.gui.hud.getDebugOverlay().showDebugScreen()
                || minecraft.gui.screen() instanceof HudEditorScreen || minecraft.gui.screen() instanceof MenuScreen
                || minecraft.gui.screen() instanceof MenuBase menu && !menu.live()) {
            return;
        }
        Moments.glow(new GuiCanvas(graphics), graphics.guiWidth(), graphics.guiHeight());
        List<ItemStack> armor = ARMOR.stream().map(player::getItemBySlot).filter(i -> !i.isEmpty()).toList();
        VistaClient.settings().drawHud(new GuiCanvas(graphics, armor), read(minecraft, player, now, armor),
                graphics.guiWidth(), graphics.guiHeight(), dodge(minecraft, graphics.guiHeight(), now));
    }

    /** Finds out where the chat is right now. */
    private HudDodge dodge(Minecraft minecraft, int height, long now) {
        ChatComponent chat = minecraft.gui.hud.getChat();
        HudChatAccessor inside = (HudChatAccessor) chat;
        boolean open = minecraft.gui.screen() instanceof ChatScreen;
        if (!open && minecraft.options.chatVisibility().get() == ChatVisiblity.HIDDEN) {
            dodge.chat(null, now);
            return dodge;
        }
        List<GuiMessage.Line> all = inside.vista$lines();
        int lines = 0;
        for (int i = 0; i < Math.min(all.size(), chat.getLinesPerPage()); i++) {
            // Messages fade out ten seconds after they came.
            if (open || minecraft.gui.hud.getGuiTicks() - all.get(i).addedTime() < 200) {
                lines = i + 1;
            }
        }
        if (lines == 0) {
            // An open chat without any messages still has its line for typing.
            dodge.chat(open ? new HudDodge.Box(0, height - 14, minecraft.getWindow().getGuiScaledWidth(), 14) : null, now);
            return dodge;
        }
        double scale = minecraft.options.chatScale().get();
        int bottom = open ? height : height - 40;
        int top = height - 40 - (int) Math.ceil(lines * inside.vista$lineHeight() * scale);
        dodge.chat(new HudDodge.Box(0, top, inside.vista$width() + (int) Math.ceil(12 * scale), bottom - top), now);
        return dodge;
    }

    private GameView read(Minecraft minecraft, LocalPlayer player, long now, List<ItemStack> armor) {
        Options o = minecraft.options;
        List<GameView.Gear> gear = new ArrayList<>();
        for (ItemStack stack : armor) {
            int max = stack.isDamageableItem() ? stack.getMaxDamage() : 0;
            gear.add(new GameView.Gear(max - stack.getDamageValue(), max));
        }
        List<GameView.Effect> effects = new ArrayList<>();
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.showIcon()) {
                effects.add(new GameView.Effect(effect.getEffect().value().getDisplayName().getString(),
                        effect.getAmplifier() + 1, effect.isInfiniteDuration() ? -1 : effect.getDuration(),
                        effect.getEffect().value().getColor()));
            }
        }
        return new GameView(minecraft.getFps(), player.getX(), player.getY(), player.getZ(), player.getYRot(),
                ping(minecraft, player),
                new GameView.Keys(o.keyUp.isDown(), o.keyLeft.isDown(), o.keyDown.isDown(), o.keyRight.isDown(),
                        o.keyJump.isDown(), o.keyAttack.isDown(), o.keyUse.isDown()),
                Clicks.left(), Clicks.right(), gear, effects,
                (System.nanoTime() - startNanos) / 1_000_000, LocalTime.now(),
                combat(player, now), MusicPlayer.current(), BodyFacts.now(minecraft));
    }

    /** How many of each chosen supply the player carries, in the order of Supply. */
    private static List<Integer> stock(LocalPlayer player) {
        int[] counts = new int[Supply.values().length];
        Inventory carried = player.getInventory();
        for (int slot = 0; slot < carried.getContainerSize(); slot++) {
            ItemStack stack = carried.getItem(slot);
            Supply supply = stack.isEmpty() ? null : supply(stack);
            if (supply != null && VistaClient.settings().pvp.supplies.contains(supply)) {
                counts[supply.ordinal()] += stack.getCount();
            }
        }
        return Arrays.stream(counts).boxed().toList();
    }

    private static Supply supply(ItemStack stack) {
        Item item = stack.getItem();
        if (item instanceof SplashPotionItem || item instanceof LingeringPotionItem) {
            PotionContents inside = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            return inside.is(Potions.HEALING) || inside.is(Potions.STRONG_HEALING) ? Supply.HEALING : null;
        }
        return SUPPLIES.get(item);
    }

    private static GameView.Combat combat(LocalPlayer player, long now) {
        ItemStack held = player.getMainHandItem();
        double fall = held.is(Items.MACE) && !player.isFallFlying() && !player.isSpectator() ? player.fallDistance : 0;
        int density = 0;
        for (Holder<Enchantment> each : held.getEnchantments().keySet()) {
            density = each.is(Enchantments.DENSITY) ? held.getEnchantments().getLevel(each) : density;
        }
        return new GameView.Combat(stock(player), player.getAttackStrengthScale(0), Combat.LOG.combo(now),
                Combat.LOG.reach(now), fall, GameView.smash(fall, density), drawn(player));
    }

    /** How far the weapon in use is drawn, from 0 to 1, or -1 when nothing is being drawn. */
    private static double drawn(LocalPlayer player) {
        if (!player.isUsingItem()) {
            return -1;
        }
        ItemStack used = player.getUseItem();
        int ticks = player.getTicksUsingItem();
        if (used.getItem() instanceof BowItem) {
            return BowItem.getPowerForTime(ticks);
        }
        if (used.getItem() instanceof CrossbowItem) {
            return ticks / (double) Math.max(1, CrossbowItem.getChargeDuration(used, player));
        }
        return used.getItem() instanceof TridentItem ? ticks / (double) TridentItem.THROW_THRESHOLD_TIME : -1;
    }

    /** -1 hides the ping in single player, where it means nothing. */
    private static int ping(Minecraft minecraft, LocalPlayer player) {
        ClientPacketListener connection = minecraft.getConnection();
        if (connection == null || minecraft.hasSingleplayerServer()) {
            return -1;
        }
        PlayerInfo info = connection.getPlayerInfo(player.getUUID());
        return info == null ? -1 : info.getLatency();
    }
}
