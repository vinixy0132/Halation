package com.vinixy.vista.core;

import java.util.ArrayList;
import java.util.List;

/** The kill effects of the Mace Roulette plugin, rebuilt for the client: the same stories, in the plugin's own timing. */
final class ClassicKills {
    private ClassicKills() {
    }

    static void draw(KillEffect effect, Scene s, double t) {
        switch (effect) {
            case POOF -> ClassicParty.poof(s, t);
            case LIGHTNING -> ClassicBlasts.lightning(s, t);
            case BLOOD -> ClassicBlasts.blood(s, t);
            case SOULS -> ClassicSpirits.souls(s, t);
            case EXPLOSION -> ClassicBlasts.explosion(s, t);
            case FIREWORK -> ClassicParty.firework(s, t);
            case ENDER -> ClassicSpirits.ender(s, t);
            case TOTEM -> ClassicParty.totem(s, t);
            case CONFETTI -> ClassicParty.confetti(s, t);
            case CHERRY_BLOSSOM -> ClassicParty.cherry(s, t);
            case FROST -> ClassicBlasts.frost(s, t);
            case BLOOD_RAIN -> ClassicStorms.bloodRain(s, t);
            case SHOCKWAVE -> ClassicBlasts.shockwave(s, t);
            case INFERNO -> ClassicBlasts.inferno(s, t);
            case TORNADO -> ClassicStorms.tornado(s, t);
            case SOUL_HARVEST -> ClassicSpirits.soulHarvest(s, t);
            case METEOR -> ClassicBlasts.meteor(s, t);
            case BLACK_HOLE -> ClassicSpirits.blackHole(s, t);
            case DOOMSDAY -> ClassicSpirits.doomsday(s, t);
            default -> {
                // The others are drawn by NewKills.
            }
        }
    }

    static List<Cue> cues(KillEffect effect) {
        List<Cue> out = new ArrayList<>();
        switch (effect) {
            case POOF -> {
                out.add(new Cue(0, "entity.chicken.egg", 0.8, 0.6));
                out.add(new Cue(0, "block.wool.break", 0.8, 0.7));
            }
            case LIGHTNING -> {
                out.add(new Cue(0, "entity.lightning_bolt.thunder", 0.6, 1.2));
                out.add(new Cue(0.35, "entity.lightning_bolt.impact", 0.65, 1.3));
            }
            case BLOOD -> {
                out.add(new Cue(0, "entity.player.attack.sweep", 0.8, 0.7));
                out.add(new Cue(0.2, "entity.player.attack.sweep", 0.6, 0.85));
                out.add(new Cue(0.2, "entity.player.hurt_sweet_berry_bush", 0.8, 0.8));
                out.add(new Cue(0.25, "block.honey_block.break", 0.8, 0.6));
            }
            case SOULS -> {
                out.add(new Cue(0, "particle.soul_escape", 0.8, 1));
                out.add(new Cue(0.5, "entity.allay.ambient_without_item", 0.8, 0.5));
            }
            case EXPLOSION -> {
                out.add(new Cue(0, "entity.tnt.primed", 0.8, 1.4));
                out.add(new Cue(0.7, "entity.generic.explode", 0.8, 1.1));
            }
            case FIREWORK -> {
                out.add(new Cue(0, "entity.firework_rocket.launch", 0.8, 1));
                out.add(new Cue(0.65, "entity.firework_rocket.blast", 0.8, 1));
                out.add(new Cue(0.98, "entity.firework_rocket.blast", 0.8, 1.15));
                out.add(new Cue(1.3, "entity.firework_rocket.blast", 0.8, 1.3));
                out.add(new Cue(1.5, "entity.firework_rocket.twinkle", 0.65, 1));
            }
            case ENDER -> {
                out.add(new Cue(0, "entity.enderman.teleport", 0.8, 0.8));
                out.add(new Cue(0, "block.end_portal_frame.fill", 0.8, 0.8));
                out.add(new Cue(2.0, "entity.ender_eye.death", 0.8, 0.8));
                out.add(new Cue(2.05, "entity.enderman.teleport", 0.8, 0.6));
            }
            case TOTEM -> out.add(new Cue(0, "item.totem.use", 0.5, 1.2));
            case CONFETTI -> {
                out.add(new Cue(0.27, "entity.firework_rocket.blast", 0.8, 1));
                out.add(new Cue(0.3, "entity.firework_rocket.twinkle", 0.8, 1.1));
                double[] pitches = {1, 1.26, 1.5, 2};
                for (int i = 0; i < pitches.length; i++) {
                    out.add(new Cue(0.35 + 0.15 * i, "block.note_block.bell", 0.8, pitches[i]));
                }
            }
            case CHERRY_BLOSSOM -> {
                out.add(new Cue(0, "block.cherry_wood.place", 0.8, 0.8));
                out.add(new Cue(0.5, "block.cherry_leaves.place", 0.8, 0.9));
                out.add(new Cue(0.7, "block.amethyst_block.chime", 0.8, 1.2));
                out.add(new Cue(1.3, "block.amethyst_block.chime", 0.8, 1.7));
                out.add(new Cue(3.25, "block.cherry_leaves.break", 0.8, 1.1));
            }
            case FROST -> {
                out.add(new Cue(0, "entity.player.hurt_freeze", 0.8, 0.8));
                for (int i = 0; i < 5; i++) {
                    out.add(new Cue(0.05 + 0.2 * i, "block.glass.place", 0.65, 1.2 + 0.12 * i));
                }
                out.add(new Cue(1.3, "block.glass.break", 0.8, 0.8));
                out.add(new Cue(1.3, "block.glass.break", 0.8, 1.3));
            }
            case BLOOD_RAIN -> {
                out.add(new Cue(0, "entity.player.hurt_sweet_berry_bush", 0.8, 0.7));
                out.add(new Cue(0.4, "weather.rain", 0.6, 0.7));
                for (int i = 0; i < 4; i++) {
                    out.add(new Cue(0.1 + 0.7 * i, "entity.warden.heartbeat", 0.8, 0.8));
                }
            }
            case SHOCKWAVE -> {
                out.add(new Cue(0, "item.mace.smash_ground_heavy", 0.8, 0.7));
                out.add(new Cue(0, "entity.generic.explode", 0.7, 0.6));
                out.add(new Cue(0.15, "entity.warden.sonic_boom", 0.5, 1.3));
                out.add(new Cue(1, "item.mace.smash_ground", 0.4, 0.6));
            }
            case INFERNO -> {
                out.add(new Cue(0, "entity.blaze.shoot", 0.8, 0.7));
                out.add(new Cue(0, "item.firecharge.use", 0.8, 0.6));
                for (int i = 0; i < 3; i++) {
                    out.add(new Cue(0.05 + 0.65 * i, "block.fire.ambient", 0.8, 0.9));
                }
                out.add(new Cue(2.2, "entity.generic.explode", 0.7, 1.4));
                out.add(new Cue(2.2, "block.fire.extinguish", 0.8, 0.8));
            }
            case TORNADO -> {
                out.add(new Cue(0, "entity.breeze.wind_burst", 0.8, 0.6));
                for (int i = 0; i < 4; i++) {
                    out.add(new Cue(0.05 + 0.75 * i, "entity.breeze.idle_air", 0.8, 0.6 + 0.1 * i));
                }
                out.add(new Cue(2.95, "entity.breeze.wind_burst", 0.8, 1.1));
            }
            case SOUL_HARVEST -> {
                out.add(new Cue(0.48, "entity.player.attack.sweep", 0.8, 0.5));
                out.add(new Cue(0.55, "particle.soul_escape", 0.8, 0.8));
                out.add(new Cue(1.5, "entity.vex.charge", 0.8, 0.7));
                out.add(new Cue(2.62, "block.sculk_catalyst.bloom", 0.8, 1));
                out.add(new Cue(2.62, "entity.experience_orb.pickup", 0.5, 0.6));
            }
            case METEOR -> {
                out.add(new Cue(0, "item.firecharge.use", 0.8, 0.5));
                out.add(new Cue(0.4, "entity.blaze.shoot", 0.8, 0.5));
                out.add(new Cue(1.2, "entity.generic.explode", 0.8, 0.7));
                out.add(new Cue(1.2, "entity.dragon_fireball.explode", 0.75, 0.8));
                out.add(new Cue(1.2, "item.mace.smash_ground_heavy", 0.7, 0.6));
            }
            case BLACK_HOLE -> {
                out.add(new Cue(0, "block.portal.trigger", 0.5, 1.8));
                out.add(new Cue(0, "entity.warden.sonic_charge", 0.8, 0.5));
                out.add(new Cue(2.88, "entity.warden.sonic_boom", 0.8, 0.6));
                out.add(new Cue(2.88, "block.respawn_anchor.deplete", 0.8, 0.6));
            }
            case DOOMSDAY -> {
                out.add(new Cue(0, "entity.wither.spawn", 0.8, 0.7));
                out.add(new Cue(0, "entity.ender_dragon.growl", 0.7, 0.6));
                out.add(new Cue(1.5, "entity.lightning_bolt.thunder", 0.8, 0.6));
                out.add(new Cue(2.4, "entity.lightning_bolt.impact", 0.5, 0.8));
                out.add(new Cue(3.4, "entity.generic.explode", 0.8, 0.6));
                out.add(new Cue(3.4, "entity.wither.break_block", 0.7, 0.6));
            }
            default -> {
                // The others have their sounds in NewKills.
            }
        }
        return out;
    }
}
