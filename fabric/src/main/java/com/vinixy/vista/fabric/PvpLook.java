package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.NativeImage;
import com.vinixy.vista.core.Atlas;
import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.Pvp;
import com.vinixy.vista.fabric.mixin.PvpTintAccessor;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.particle.HugeExplosionParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TotemParticle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Util;

/** The parts of the fight look that need no layer of their own: hurt colour, fewer particles, the warning edge. */
public final class PvpLook {
    /** The game's own hurt colour; its alpha says how much of the skin still shows. */
    private static final int HURT = 0xB2FF0000;
    private static final int EDGE = 0xFFE0202C;
    /** Below this share of your health the edge appears. */
    private static final double LOW = 0.35;

    private static int tint = HURT;
    private static double warning;
    private static long lastFrame;
    private static long lastBlast;

    private PvpLook() {
    }

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(PvpLook::paintHurt);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, VistaClient.id("low_health"), PvpLook::edge);
    }

    private static void paintHurt(Minecraft minecraft) {
        Pvp pvp = VistaClient.settings().pvp;
        int wanted = pvp.hitTint ? HURT & 0xFF000000 | pvp.hitColor & 0xFFFFFF : HURT;
        if (wanted == tint) {
            return;
        }
        tint = wanted;
        DynamicTexture texture = ((PvpTintAccessor) minecraft.gameRenderer.overlayTexture()).vista$texture();
        NativeImage pixels = texture.getPixels();
        // The upper half is for being hurt, the lower half for the white flash of things about to explode.
        for (int y = 0; y < pixels.getHeight() / 2; y++) {
            for (int x = 0; x < pixels.getWidth(); x++) {
                pixels.setPixel(x, y, tint);
            }
        }
        texture.upload();
    }

    /** Whether a new particle may appear. Particles of a totem take the effect colour on the way. */
    public static boolean keeps(Particle particle) {
        if (particle instanceof TotemParticle totem) {
            Pvp pvp = VistaClient.settings().pvp;
            ThreadLocalRandom random = ThreadLocalRandom.current();
            if (random.nextInt(100) >= VistaClient.settings().totemSparks()) {
                return false;
            }
            if (pvp.popTinted) {
                int color = VistaClient.settings().visuals.effectColor(Util.getMillis());
                double tone = random.nextDouble();
                int c = tone < 0.5 ? Colors.mix(color, 0xFFFFFFFF, tone * 1.5) : Colors.mix(color, 0xFF000000, (tone - 0.5) * 0.7);
                totem.setColor((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F);
            }
            return true;
        }
        return !(particle instanceof HugeExplosionParticle) || keepsBlast();
    }

    /** Thins out explosions. Small ones are a single puff, so one puff now and then always stays. */
    private static boolean keepsBlast() {
        int percent = VistaClient.settings().explosions();
        long now = Util.getMillis();
        if (percent > 0 && now - lastBlast > 250 || ThreadLocalRandom.current().nextInt(100) < percent) {
            lastBlast = now;
            return true;
        }
        return false;
    }

    /** The puffs of smoke that fly outwards. */
    public static boolean keepsSmoke() {
        return ThreadLocalRandom.current().nextInt(100) < VistaClient.settings().explosions();
    }

    private static void edge(GuiGraphicsExtractor graphics, DeltaTracker time) {
        LocalPlayer player = Minecraft.getInstance().player;
        long now = Util.getMillis();
        double passed = Math.min(0.1, (now - lastFrame) / 1000.0);
        lastFrame = now;
        double goal = 0;
        if (VistaClient.settings().pvp.lowHealth && player != null && !player.isCreative() && !player.isSpectator()
                && player.getMaxHealth() > 0) {
            goal = Math.clamp((LOW - player.getHealth() / player.getMaxHealth()) / LOW, 0, 1);
            // The edge has to be clearly there from the start and then grow.
            goal = goal > 0 ? 0.4 + 0.6 * goal : 0;
        }
        warning += (goal - warning) * Math.min(1, passed * 5);
        if (warning < 0.01) {
            return;
        }
        double pulse = 0.5 + 0.5 * Math.sin(now / 1000.0 * (3.2 + 2.4 * warning));
        new GuiCanvas(graphics).sprite(Atlas.Sprite.EDGE, 0, 0, graphics.guiWidth(), graphics.guiHeight(),
                Colors.fade(EDGE, warning * (0.36 + 0.28 * pulse)));
    }
}
