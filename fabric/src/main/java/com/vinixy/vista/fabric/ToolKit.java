package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.Latch;
import com.vinixy.vista.core.Tools;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.joml.Vector3f;

/** Keys, light, sounds and movement locks from the Tools page. */
public final class ToolKit {
    private static final Latch SPRINT = new Latch();
    private static final Latch SNEAK = new Latch();
    private static KeyMapping bright;
    private static KeyMapping style;
    private static long hits;

    private ToolKit() {
    }

    /** What a key of this mod is called on the player's keyboard, after they may have changed it. */
    static String key(String name) {
        KeyMapping key = KeyMapping.get("key.vista." + name);
        return key.isUnbound() ? "a key you pick in the controls" : key.getTranslatedKeyMessage().getString();
    }

    static void register(KeyMapping.Category category) {
        bright = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.vista.fullbright", InputConstants.KEY_B, category));
        // Without a key until the player picks one, because every good key is taken in fights.
        style = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.vista.style", InputConstants.UNKNOWN.getValue(), category));
        FreeView.register(category);
        EntityBoxes.register();
        FuseTimers.register();
        hide(VanillaHudElements.SCOREBOARD, () -> tools().scoreboard);
        hide(VanillaHudElements.BOSS_BAR, () -> tools().bossBars);
        // Halation's own list has their names and times, and the game's icons would lie on top of the clock.
        hide(VanillaHudElements.MOB_EFFECTS, () -> !VistaClient.settings().listsEffects());
        // Runs after Combat has decided whether the attack counts as a hit.
        AttackEntityCallback.EVENT.register((player, level, hand, target, result) -> {
            if (level.isClientSide() && Combat.LOG.hits() != hits) {
                hits = Combat.LOG.hits();
                play(tools().hitSound);
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(ToolKit::tick);
    }

    static Tools tools() {
        return VistaClient.settings().tools;
    }

    private static void hide(Identifier element, BooleanSupplier shown) {
        HudElementRegistry.replaceElement(element, old -> (graphics, delta) -> {
            if (shown.getAsBoolean()) {
                old.extractRenderState(graphics, delta);
            }
        });
    }

    private static void tick(Minecraft minecraft) {
        while (bright.consumeClick()) {
            tools().fullbright = !tools().fullbright;
            VistaClient.save();
            say(minecraft, tools().fullbright ? "message.vista.fullbright.on" : "message.vista.fullbright.off");
        }
        while (style.consumeClick()) {
            VistaClient.settings().style(VistaClient.settings().pvp.style().next());
            VistaClient.save();
            say(minecraft, "message.vista.style", VistaClient.settings().pvp.style().title);
        }
        if (minecraft.player == null || minecraft.player.isDeadOrDying()) {
            SPRINT.release();
            SNEAK.release();
        }
        FreeView.tick(minecraft);
        BodyFacts.tick(minecraft);
    }

    /** Shows a short line above the hotbar. */
    static void say(Minecraft minecraft, String key, Object... parts) {
        minecraft.gui.hud.setOverlayMessage(Component.translatable(key, parts), false);
    }

    /** Plays the sound for a hit, also as a sample in the menu. */
    static void play(Tools.HitSound sound) {
        if (sound.sound != null) {
            BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.withDefaultNamespace(sound.sound)).ifPresent(event ->
                    Minecraft.getInstance().getSoundManager().play(
                            SimpleSoundInstance.forUI(event, (float) sound.pitch, (float) tools().hitVolume)));
        }
    }

    /** Lifts the darkest light. The Darkness effect still works because the game applies it afterwards. */
    public static void light(LightmapRenderState state) {
        if (tools().fullbright) {
            state.ambientColor = new Vector3f(state.ambientColor).lerp(new Vector3f(1), (float) tools().brightness);
        }
    }

    public static boolean sprint(boolean down) {
        Minecraft minecraft = Minecraft.getInstance();
        // The game has a lock of its own. Two locks on one key would undo each other.
        boolean lock = tools().sprint == Tools.Sprint.TOGGLE && !minecraft.options.toggleSprint().get();
        boolean pressed = SPRINT.press(down, lock);
        return pressed || tools().sprint == Tools.Sprint.ALWAYS;
    }

    public static boolean sneak(boolean down) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean flying = minecraft.player != null && minecraft.player.getAbilities().flying;
        boolean lock = tools().sneakToggle && !flying && !minecraft.options.toggleCrouch().get();
        // Every movement key is up while a screen is open, and this one is no exception.
        return SNEAK.press(down, lock) && minecraft.gui.screen() == null;
    }

    static String movement() {
        boolean sprint = SPRINT.on() || tools().sprint == Tools.Sprint.ALWAYS;
        if (SNEAK.on()) {
            return sprint ? "Sprint + sneak" : "Sneak on";
        }
        return sprint ? "Sprint on" : "";
    }
}
