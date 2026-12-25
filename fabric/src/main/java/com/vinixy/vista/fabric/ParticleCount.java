package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Clutter;
import com.vinixy.vista.core.Tools;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleConsumer;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Util;

/** More or fewer of the game's particles, and crits in your colour. */
public final class ParticleCount {
    private static final Map<ParticleType<?>, Tools.Kind> KINDS = Map.ofEntries(
            Map.entry(ParticleTypes.CRIT, Tools.Kind.CRITS),
            Map.entry(ParticleTypes.ENCHANTED_HIT, Tools.Kind.SHARPNESS),
            Map.entry(ParticleTypes.SWEEP_ATTACK, Tools.Kind.SWEEP),
            Map.entry(ParticleTypes.DAMAGE_INDICATOR, Tools.Kind.DAMAGE),
            Map.entry(ParticleTypes.EFFECT, Tools.Kind.POTIONS),
            Map.entry(ParticleTypes.INSTANT_EFFECT, Tools.Kind.POTIONS),
            Map.entry(ParticleTypes.ENTITY_EFFECT, Tools.Kind.POTIONS),
            Map.entry(ParticleTypes.SMOKE, Tools.Kind.SMOKE),
            Map.entry(ParticleTypes.LARGE_SMOKE, Tools.Kind.SMOKE),
            Map.entry(ParticleTypes.WHITE_SMOKE, Tools.Kind.SMOKE),
            Map.entry(ParticleTypes.CAMPFIRE_COSY_SMOKE, Tools.Kind.SMOKE),
            Map.entry(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, Tools.Kind.SMOKE),
            Map.entry(ParticleTypes.BLOCK, Tools.Kind.BLOCKS),
            Map.entry(ParticleTypes.GUST, Tools.Kind.WIND),
            Map.entry(ParticleTypes.SMALL_GUST, Tools.Kind.WIND),
            Map.entry(ParticleTypes.DUST_PILLAR, Tools.Kind.DUST),
            Map.entry(ParticleTypes.FIREWORK, Tools.Kind.ROCKETS));
    /** What can only be removed. Everything without an entry here or above counts as the rest. */
    private static final Map<ParticleType<?>, Clutter> CLUTTER = Map.ofEntries(
            Map.entry(ParticleTypes.EXPLOSION, Clutter.EXPLOSIONS),
            Map.entry(ParticleTypes.EXPLOSION_EMITTER, Clutter.EXPLOSIONS),
            Map.entry(ParticleTypes.TOTEM_OF_UNDYING, Clutter.TOTEMS),
            Map.entry(ParticleTypes.FLAME, Clutter.FLAMES),
            Map.entry(ParticleTypes.SMALL_FLAME, Clutter.FLAMES),
            Map.entry(ParticleTypes.SOUL_FIRE_FLAME, Clutter.FLAMES),
            Map.entry(ParticleTypes.COPPER_FIRE_FLAME, Clutter.FLAMES),
            Map.entry(ParticleTypes.LAVA, Clutter.FLAMES),
            Map.entry(ParticleTypes.GUST_EMITTER_LARGE, Clutter.WIND),
            Map.entry(ParticleTypes.GUST_EMITTER_SMALL, Clutter.WIND),
            Map.entry(ParticleTypes.BLOCK_CRUMBLE, Clutter.BLOCKS),
            Map.entry(ParticleTypes.FLASH, Clutter.ROCKETS),
            Map.entry(ParticleTypes.POOF, Clutter.DEATHS),
            Map.entry(ParticleTypes.PORTAL, Clutter.PORTALS),
            Map.entry(ParticleTypes.REVERSE_PORTAL, Clutter.PORTALS),
            Map.entry(ParticleTypes.ITEM, Clutter.CRUMBS),
            Map.entry(ParticleTypes.RAIN, Clutter.WATER),
            Map.entry(ParticleTypes.SPLASH, Clutter.WATER),
            Map.entry(ParticleTypes.BUBBLE, Clutter.WATER),
            Map.entry(ParticleTypes.BUBBLE_POP, Clutter.WATER),
            Map.entry(ParticleTypes.DRIPPING_WATER, Clutter.WATER),
            Map.entry(ParticleTypes.FALLING_WATER, Clutter.WATER),
            Map.entry(ParticleTypes.UNDERWATER, Clutter.WATER));
    /** The part of a broken block's pieces that is kept right now. */
    private static double kept = 1;
    /** A firework is making a spark that has already been counted. */
    private static boolean counted;

    private ParticleCount() {
    }

    @FunctionalInterface
    public interface Maker {
        Particle make(double x, double y, double z, double xd, double yd, double zd);
    }

    /** Makes a particle as often as the settings say. Returns the last one, or null for none. */
    public static Particle make(ParticleOptions options, Maker maker, double x, double y, double z,
                                double xd, double yd, double zd) {
        Tools.Kind kind = KINDS.get(options.getType());
        if (counted) {
            return maker.make(x, y, z, xd, yd, zd);
        }
        if (kind == null) {
            // The signs of invisible blocks only show while you hold one, so they are never in the way.
            boolean gone = options.getType() != ParticleTypes.BLOCK_MARKER
                    && ToolKit.tools().removed(CLUTTER.getOrDefault(options.getType(), Clutter.OTHERS));
            return gone ? null : maker.make(x, y, z, xd, yd, zd);
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Particle last = null;
        for (int i = ToolKit.tools().copies(kind, random.nextDouble()); i > 0; i--) {
            // The last one is where the game wants it. The others spread around it, or they would hide each other.
            double spread = i == 1 ? 0 : 0.5;
            double pace = i == 1 ? 1 : random.nextDouble(0.6, 1.5);
            last = maker.make(x + (random.nextDouble() - 0.5) * spread, y + (random.nextDouble() - 0.5) * spread,
                    z + (random.nextDouble() - 0.5) * spread, xd * pace, yd * pace, zd * pace);
            if (last instanceof SingleQuadParticle quad
                    && (kind == Tools.Kind.CRITS || kind == Tools.Kind.SHARPNESS) && ToolKit.tools().tintCrits) {
                int rgb = VistaClient.settings().visuals.effectColor(Util.getMillis());
                quad.setColor((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F);
            }
        }
        return last;
    }

    /** Makes a spark of an exploding firework as often as the settings say, at a different pace each time. */
    public static void sparks(DoubleConsumer spark) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = ToolKit.tools().copies(Tools.Kind.ROCKETS, random.nextDouble()); i > 0; i--) {
            counted = true;
            try {
                spark.accept(i == 1 ? 1 : random.nextDouble(0.6, 1.2));
            } finally {
                counted = false;
            }
        }
    }

    /** Runs what throws a block's pieces around, more than once for more of them. */
    public static void pieces(Runnable burst) {
        int percent = ToolKit.tools().shown(Tools.Kind.BLOCKS);
        for (int left = percent; left > 0; left -= 100) {
            kept = Math.min(1, left / 100.0);
            burst.run();
        }
        kept = 1;
    }

    public static boolean keepsPiece() {
        return kept >= 1 || ThreadLocalRandom.current().nextDouble() < kept;
    }
}
