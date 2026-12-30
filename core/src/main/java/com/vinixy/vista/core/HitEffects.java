package com.vinixy.vista.core;

import java.util.List;

/**
 * Paints hit effects. Everything is laid out as the player sees the target: x to the right, y up, z towards the player,
 * with 0, 0, 0 in the middle of the target. The middle of the view is clear again after a moment, so none of them hides
 * who you are fighting.
 */
public final class HitEffects {
    private HitEffects() {
    }

    static void draw(HitEffect effect, Scene world, double t) {
        double turn = Math.atan2(-world.viewer[0], world.viewer[2]);
        Scene s = new Scene(world.solid.placed(0, 0, 0, turn, 0), world.glow.placed(0, 0, 0, turn, 0), world.width,
                world.height, world.viewer, world.color, (long) (world.rnd(0, 0) * 100_000));
        // Just outside the target, where the weapon lands.
        double front = s.width + 0.08;
        switch (effect) {
            case NONE, RANDOM -> {
            }
            case SPARKS -> HitStrikes.sparks(s, t);
            case SLASH -> HitStrikes.slash(s, t);
            case STARS -> HitBursts.stars(s, t, front);
            case BLOOD -> HitStrikes.blood(s, t);
            case THUNDER -> HitStrikes.thunder(s, t);
            case HEARTS -> HitBursts.hearts(s, t, front);
            case NOTES -> HitBursts.notes(s, t, front);
            case PETALS -> HitBursts.petals(s, t, front);
            case FLAMES -> HitStrikes.flames(s, t);
            case SNOW -> HitBursts.snow(s, t, front);
            case INK -> HitBursts.ink(s, t, front);
            case VOID -> HitStrikes.rift(s, t);
            case SOULS -> HitBursts.souls(s, t, front);
            case COINS -> HitBursts.coins(s, t, front);
            case COMIC -> HitStrikes.comic(s, t);
            case SHARDS -> HitStrikes.shards(s, t);
            case SONIC -> HitStrikes.sonic(s, t);
            case PIXELS -> HitBursts.pixels(s, t, front);
        }
    }

    /** Quiet, because they play on top of the game's own hit sound. */
    public static List<Cue> cues(HitEffect effect) {
        return switch (effect) {
            case NONE, RANDOM, BLOOD -> List.of();
            case SPARKS -> List.of(new Cue(0, "block.anvil.land", 0.1, 1.9));
            case SLASH -> List.of(new Cue(0, "entity.player.attack.sweep", 0.25, 1.5));
            case STARS -> List.of(new Cue(0, "block.amethyst_block.chime", 0.35, 1.5));
            case THUNDER -> List.of(new Cue(0, "entity.lightning_bolt.impact", 0.15, 1.9));
            case HEARTS -> List.of(new Cue(0, "block.note_block.bell", 0.2, 1.2),
                    new Cue(0.1, "block.note_block.bell", 0.15, 1.6));
            case NOTES -> List.of(new Cue(0, "block.note_block.pling", 0.2, 1),
                    new Cue(0.12, "block.note_block.pling", 0.2, 1.5));
            case PETALS -> List.of(new Cue(0, "block.cherry_leaves.break", 0.35, 1.2));
            case FLAMES -> List.of(new Cue(0, "item.firecharge.use", 0.2, 1.4));
            case SNOW -> List.of(new Cue(0, "block.powder_snow.break", 0.35, 1.1));
            case INK -> List.of(new Cue(0, "entity.squid.squirt", 0.25, 1.2));
            case VOID -> List.of(new Cue(0, "entity.illusioner.mirror_move", 0.25, 1.4));
            case SOULS -> List.of(new Cue(0, "particle.soul_escape", 0.35, 1.2));
            case COINS -> List.of(new Cue(0, "entity.experience_orb.pickup", 0.12, 1.8),
                    new Cue(0.35, "block.chain.hit", 0.2, 1.9));
            case COMIC -> List.of(new Cue(0, "entity.chicken.egg", 0.3, 0.8));
            case SHARDS -> List.of(new Cue(0, "block.glass.break", 0.18, 1.7));
            case SONIC -> List.of(new Cue(0, "entity.warden.sonic_boom", 0.12, 1.8));
            case PIXELS -> List.of(new Cue(0, "block.note_block.bit", 0.2, 1.4));
        };
    }

    /** A piece that also shines by itself, so it stays bright at night. */
    static void hot(Scene s, double x, double y, double z, double size, double yaw, double pitch, int argb) {
        s.cube(x, y, z, size, yaw, pitch, argb);
        s.box(x, y, z, size * 1.7, size * 1.7, size * 1.7, yaw, pitch, 0, Colors.fade(argb, 0.22), s.glow);
    }

    /** From white hot to burnt out. */
    static int[] tones(int color) {
        int[] dark = Pix.ramp(color & 0xFFFFFF, 6);
        return new int[] {Colors.WHITE, Colors.mix(color, Colors.WHITE, 0.7), Colors.mix(color, Colors.WHITE, 0.25), color,
            dark[1], dark[0]};
    }
}
