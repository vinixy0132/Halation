package com.vinixy.vista.fabric;

import com.vinixy.vista.core.CombatLog;
import com.vinixy.vista.core.Cue;
import com.vinixy.vista.core.HitEffect;
import com.vinixy.vista.core.HitEffects;
import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.KillEffects;
import com.vinixy.vista.core.Visuals;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Notices the local player's hits, kills and totems from what the server tells every client anyway. */
public final class Combat {
    static final CombatLog LOG = new CombatLog();

    /** How long after your last hit a death still counts as yours. */
    private static final long CREDIT = 5000;
    /** The game lets nothing be hurt again sooner than this, so faster clicks are not hits. */
    private static final long PAUSE = 450;
    /** A totem this soon after your blow was used because of it. */
    private static final long FRESH = 1500;
    /** How far away others may fall and still get an effect. */
    private static final double NEARBY = 64;
    private static final int MOST_SOUNDS = 48;

    /** A living thing you hurt a moment ago. */
    private static final class Foe {
        private final LivingEntity entity;
        private long struck;
        private long shown = -PAUSE;
        /** An effect was shown for a blow that the server has not confirmed yet. */
        private boolean open;
        private float health;

        Foe(LivingEntity entity) {
            this.entity = entity;
            health = entity.getHealth();
        }
    }

    private record Fallen(Entity entity, long time) {
    }

    private record Sound(Cue cue, double x, double y, double z, long due) {
    }

    private static final Map<Integer, Foe> FOES = new HashMap<>();
    private static final Deque<Fallen> FALLEN = new ArrayDeque<>();
    private static final List<Sound> SOUNDS = new ArrayList<>();
    private static ClientLevel world;

    private Combat() {
    }

    static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, target, unknown) -> {
            if (level.isClientSide() && player == Minecraft.getInstance().player && !player.isSpectator()) {
                strike(player, target);
            }
            return InteractionResult.PASS;
        });
        ClientEntityEvents.ENTITY_UNLOAD.register(Combat::gone);
        ClientTickEvents.END_CLIENT_TICK.register(Combat::tick);
        PvpLook.register();
    }

    /** What can be fought, for the parts of a dragon the dragon. */
    private static LivingEntity fighter(Entity e) {
        if (e instanceof EnderDragonPart part) {
            return part.parentMob;
        }
        return e instanceof LivingEntity living && !(e instanceof ArmorStand) ? living : null;
    }

    private static void strike(Player player, Entity target) {
        LivingEntity living = fighter(target);
        if (living == null || living.isDeadOrDying()) {
            return;
        }
        Moments.strike(player, living);
        long now = Util.getMillis();
        Foe foe = foe(living, now);
        if (now - foe.shown < PAUSE) {
            return;
        }
        foe.open = true;
        Vec3 eye = player.getEyePosition();
        HitResult seen = Minecraft.getInstance().hitResult;
        LOG.hit(seen instanceof EntityHitResult hit && hit.getEntity() == target ? eye.distanceTo(hit.getLocation())
                : Math.sqrt(target.getBoundingBox().distanceToSqr(eye)), now);
        burst(foe, now);
    }

    private static Foe foe(LivingEntity living, long now) {
        Foe foe = FOES.get(living.getId());
        // A player who comes back keeps the number but is a new entity.
        if (foe == null || foe.entity != living) {
            foe = new Foe(living);
            FOES.put(living.getId(), foe);
        }
        foe.struck = now;
        return foe;
    }

    private static void burst(Foe foe, long now) {
        foe.shown = now;
        Visuals v = VistaClient.settings().visuals;
        if (v.hit == HitEffect.NONE) {
            return;
        }
        LivingEntity e = foe.entity;
        double middle = e.getY() + e.getBbHeight() / 2;
        HitEffect played = EffectsLayer.EFFECTS.hit(v.hit, e.getX(), middle, e.getZ(), e.getBbWidth() / 2, e.getBbHeight(), now);
        play(HitEffects.cues(played), e.getX(), middle, e.getZ(), now);
    }

    /** The server says who was hurt and by whom, so arrows, tridents and explosions count too. */
    public static void hurt(Entity victim, DamageSource source) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (victim == player) {
            if (source.getEntity() != null && source.getEntity() != player) {
                LOG.hurt();
            }
            return;
        }
        LivingEntity living = fighter(victim);
        if (source.getEntity() != player || living == null) {
            return;
        }
        long now = Util.getMillis();
        Foe foe = foe(living, now);
        if (foe.open && source.getDirectEntity() == player) {
            foe.open = false;
        } else if (now - foe.shown >= PAUSE) {
            burst(foe, now);
        }
    }

    /** The server announced a death. */
    public static void died(Entity e) {
        LivingEntity living = fighter(e);
        if (living != null) {
            Foe foe = FOES.get(living.getId());
            fall(living, foe != null && foe.entity == living && Util.getMillis() - foe.struck < CREDIT);
        }
    }

    public static void saved(Entity e) {
        Foe foe = FOES.get(e.getId());
        Moments.saved(e, foe != null && foe.entity == e && Util.getMillis() - foe.struck < FRESH);
        if (VistaClient.settings().pvp.popRing) {
            EffectsLayer.EFFECTS.pop(e.getX(), e.getY(), e.getZ(), Util.getMillis());
        }
    }

    private static void tick(Minecraft minecraft) {
        long now = Util.getMillis();
        if (minecraft.level != world) {
            world = minecraft.level;
            FOES.clear();
            FALLEN.clear();
            SOUNDS.clear();
        }
        if (world == null) {
            return;
        }
        while (!FALLEN.isEmpty() && now - FALLEN.peek().time > CREDIT) {
            FALLEN.remove();
        }
        if (!FOES.isEmpty()) {
            List<LivingEntity> dead = new ArrayList<>();
            for (Iterator<Foe> i = FOES.values().iterator(); i.hasNext();) {
                Foe foe = i.next();
                if (now - foe.struck > CREDIT) {
                    i.remove();
                } else if (foe.entity.isDeadOrDying()) {
                    dead.add(foe.entity);
                    i.remove();
                } else {
                    foe.health = foe.entity.getHealth();
                }
            }
            dead.forEach(e -> fall(e, true));
        }
        for (Iterator<Sound> i = SOUNDS.iterator(); i.hasNext();) {
            Sound s = i.next();
            if (now >= s.due) {
                i.remove();
                // Names this version of the game does not know are left out.
                Identifier id = Identifier.tryParse(s.cue.sound());
                if (id != null) {
                    BuiltInRegistries.SOUND_EVENT.getOptional(id).ifPresent(sound -> world.playLocalSound(s.x, s.y, s.z,
                            sound, SoundSource.PLAYERS, (float) s.cue.volume(), (float) s.cue.pitch(), false));
                }
            }
        }
    }

    /**
     * Many servers take the loser away before anyone hears of a death. Someone who disappears close by, right after your
     * blow and with next to no health left, fell; someone who walks out of sight is far away.
     */
    private static void gone(Entity e, ClientLevel level) {
        Foe foe = FOES.get(e.getId());
        LocalPlayer player = Minecraft.getInstance().player;
        if (foe == null || foe.entity != e) {
            return;
        }
        FOES.remove(e.getId());
        if (player == null || Minecraft.getInstance().level != level || player.level() != level
                || e.getRemovalReason() == Entity.RemovalReason.UNLOADED_TO_CHUNK) {
            return;
        }
        long since = Util.getMillis() - foe.struck;
        float health = Math.min(foe.health, foe.entity.getHealth());
        boolean finished = health <= 0 || since < 2500 && health <= 2 || since < 800 && health <= 6 && e instanceof Player;
        if (finished && player.distanceToSqr(e) < 16 * 16) {
            fall(foe.entity, true);
        }
    }

    private static void fall(LivingEntity e, boolean mine) {
        LocalPlayer player = Minecraft.getInstance().player;
        long now = Util.getMillis();
        if (player == null || e == player || FALLEN.stream().anyMatch(f -> f.entity == e)) {
            return;
        }
        FALLEN.add(new Fallen(e, now));
        if (mine) {
            WeaponLook.felled(e);
        }
        Visuals v = VistaClient.settings().visuals;
        boolean wanted = mine || v.killScope == Visuals.KillScope.EVERYONE && player.distanceToSqr(e) < NEARBY * NEARBY;
        if (v.kill == KillEffect.NONE || !wanted) {
            return;
        }
        double floor = floor(e);
        KillEffect played = EffectsLayer.EFFECTS.kill(v.kill, e.getX(), floor, e.getZ(), e.getBbWidth() / 2, e.getBbHeight(), now);
        play(KillEffects.cues(played), e.getX(), floor, e.getZ(), now);
    }

    /** Whoever dies in the air still gets the effect on the ground, as long as it is near. */
    private static double floor(Entity e) {
        Level level = e.level();
        Vec3 from = new Vec3(e.getX(), e.getY() + 0.5, e.getZ());
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(0, -8, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, e));
        return hit.getType() == HitResult.Type.MISS || hit.isInside() ? e.getY() : hit.getLocation().y;
    }

    private static void play(List<Cue> cues, double x, double y, double z, long now) {
        if (!VistaClient.settings().visuals.effectSounds) {
            return;
        }
        for (Cue cue : cues) {
            if (SOUNDS.size() < MOST_SOUNDS) {
                SOUNDS.add(new Sound(cue, x, y, z, now + Math.round(cue.at() * 1000)));
            }
        }
    }
}
