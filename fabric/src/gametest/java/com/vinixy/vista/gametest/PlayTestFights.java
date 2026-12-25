package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.CombatLog;
import com.vinixy.vista.core.Cue;
import com.vinixy.vista.core.HitEffect;
import com.vinixy.vista.core.HitEffects;
import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.KillEffects;
import com.vinixy.vista.core.Visuals;
import com.vinixy.vista.core.WorldEffects;
import com.vinixy.vista.fabric.VistaClient;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Hits and kills real mobs and checks which of them get an effect. */
public final class PlayTestFights implements FabricClientGameTest {
    private static final HitEffect[] HITS = {HitEffect.SLASH, HitEffect.STARS, HitEffect.COMIC, HitEffect.THUNDER};
    private static final KillEffect[] KILLS = {KillEffect.DRAGON, KillEffect.SOUL_HARVEST, KillEffect.FROST,
        KillEffect.LIGHT_PILLAR, KillEffect.SWORD_RAIN};

    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(mc -> sounds());
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            server.runCommand("time set 2000");
            server.runCommand("gamerule mob_drops false");
            context.getInput().pressKey(options -> options.keyToggleGui);
            context.getInput().lookAt(0F, 10F);
            choose(context, HitEffect.SPARKS, KillEffect.SOULS, Visuals.KillScope.MINE);

            // A hit shows its effect and is counted, but a mob that lives on gets no kill effect.
            foe(context, server, 20);
            attack(context);
            check(count(context, HitEffect.class) == 1, "a hit starts one hit effect");
            double reach = context.computeOnClient(mc -> log().reach(Util.getMillis()));
            check(reach > 1 && reach < 3.1, "the reach is a melee distance: " + reach);
            check(context.computeOnClient(mc -> log().combo(Util.getMillis())) == 1, "one hit in a row");
            attack(context);
            check(count(context, HitEffect.class) == 1, "hits the game ignores show nothing");
            check(count(context, KillEffect.class) == 0, "no kill yet");

            // Taken far away while healthy: that is no kill.
            server.runCommand("execute as @e[type=husk] at @s run tp @s ~ ~ ~600");
            context.waitTicks(20);
            check(count(context, KillEffect.class) == 0, "leaving is not dying");

            // Many servers remove the loser without a word.
            context.waitTicks(10);
            foe(context, server, 1.5F);
            server.runOnServer(s -> husk(s.overworld().getAllEntities()).setPermanentlyInvulnerable(true));
            attack(context);
            server.runOnServer(s -> husk(s.overworld().getAllEntities()).discard());
            context.waitTicks(5);
            check(count(context, KillEffect.class) == 1, "removed right after a hit with no health left");

            clear(context, server);
            foe(context, server, 1);
            server.runCommand("kill @e[type=husk]");
            context.waitTicks(6);
            check(count(context, KillEffect.class) == 0, "someone else's kill shows nothing");

            choose(context, HitEffect.SPARKS, KillEffect.SOULS, Visuals.KillScope.EVERYONE);
            foe(context, server, 1);
            server.runCommand("execute at @p run summon husk ~2 ~ ~5 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
            context.waitTicks(4);
            server.runCommand("kill @e[type=husk]");
            context.waitTicks(6);
            check(count(context, KillEffect.class) == 2, "it does when all kills are wanted, also for two at once");
            context.takeScreenshot("kill_two_at_once");
            choose(context, HitEffect.SPARKS, KillEffect.SOULS, Visuals.KillScope.MINE);

            clear(context, server);
            foe(context, server, 1);
            shoot(server);
            context.waitTicks(5);
            check(count(context, HitEffect.class) == 1, "an own arrow counts as a hit");
            check(count(context, KillEffect.class) == 1, "an own arrow counts as a kill");

            for (HitEffect hit : HITS) {
                clear(context, server);
                choose(context, hit, KillEffect.NONE, Visuals.KillScope.MINE);
                foe(context, server, 20);
                attack(context);
                pictures(context, "hit_" + hit.name().toLowerCase(Locale.ROOT), 0.1, 0.3);
            }
            for (KillEffect kill : KILLS) {
                clear(context, server);
                choose(context, HitEffect.NONE, kill, Visuals.KillScope.MINE);
                foe(context, server, 0.5F);
                attack(context);
                check(count(context, KillEffect.class) == 1, "a kill starts one kill effect");
                pictures(context, "kill_" + kill.name().toLowerCase(Locale.ROOT), 0.5, kill.seconds * 0.5);
            }
        }
    }

    private static void sounds() {
        List<Cue> all = new ArrayList<>();
        for (HitEffect hit : HitEffect.values()) {
            all.addAll(HitEffects.cues(hit));
        }
        for (KillEffect kill : KillEffect.values()) {
            all.addAll(KillEffects.cues(kill));
        }
        check(all.size() > 50, "effects have sounds");
        for (Cue cue : all) {
            check(BuiltInRegistries.SOUND_EVENT.containsKey(Identifier.parse(cue.sound())), "the game has " + cue.sound());
        }
    }

    private static void choose(ClientGameTestContext context, HitEffect hit, KillEffect kill, Visuals.KillScope scope) {
        context.runOnClient(mc -> {
            Visuals v = VistaClient.settings().visuals;
            v.hit = hit;
            v.kill = kill;
            v.killScope = scope;
        });
    }

    private static void clear(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("kill @e[type=!player]");
        context.waitTicks(22);
        context.runOnClient(mc -> effects().clear());
    }

    private static void foe(ClientGameTestContext context, TestServerContext server, float health) {
        server.runCommand("execute at @p run summon husk ~ ~ ~2.6 {NoAI:1b,Silent:1b,Rotation:[180f,0f],Health:"
                + health + "f}");
        context.waitFor(mc -> husk(mc.level.entitiesForRendering()) != null);
        context.waitTicks(3);
    }

    private static Husk husk(Iterable<Entity> all) {
        for (Entity e : all) {
            if (e instanceof Husk husk && ((LivingEntity) e).isAlive()) {
                return husk;
            }
        }
        return null;
    }

    private static void attack(ClientGameTestContext context) {
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
    }

    private static void shoot(TestServerContext server) {
        server.runOnServer(s -> {
            var player = s.getPlayerList().getPlayers().getFirst();
            Arrow arrow = new Arrow(s.overworld(), player, new ItemStack(Items.ARROW), null);
            arrow.setPos(player.getX(), player.getEyeY(), player.getZ() + 0.6);
            arrow.shoot(0, 0, 1, 1.5F, 0);
            s.overworld().addFreshEntity(arrow);
        });
    }

    /** Pictures at these moments, in seconds after the effect began. */
    private static void pictures(ClientGameTestContext context, String name, double... seconds) {
        long start = context.computeOnClient(mc -> newest());
        for (double at : seconds) {
            context.waitFor(mc -> Util.getMillis() - start >= at * 1000);
            context.takeScreenshot(name + "_" + Math.round(at * 100));
        }
    }

    // The effects are not visible to other mods, so the test looks inside.

    private static Object read(Object owner, Class<?> type, String field) {
        try {
            Field f = type.getDeclaredField(field);
            f.setAccessible(true);
            return f.get(owner);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Object inside(String type, String field) {
        try {
            return read(null, Class.forName("com.vinixy.vista.fabric." + type), field);
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
    }

    private static CombatLog log() {
        return (CombatLog) inside("Combat", "LOG");
    }

    private static WorldEffects effects() {
        return (WorldEffects) inside("EffectsLayer", "EFFECTS");
    }

    private static List<Object> runs() {
        List<Object> out = new ArrayList<>();
        ((Iterable<?>) read(effects(), WorldEffects.class, "runs")).forEach(out::add);
        return out;
    }

    private static long count(ClientGameTestContext context, Class<?> kind) {
        return context.computeOnClient(mc -> runs().stream()
                .filter(r -> kind.isInstance(read(r, r.getClass(), "what"))).count());
    }

    private static long newest() {
        return runs().stream().mapToLong(r -> (long) read(r, r.getClass(), "born")).max().orElse(Util.getMillis());
    }

    private static void check(boolean right, String what) {
        if (!right) {
            throw new AssertionError("Not true: " + what);
        }
    }
}
