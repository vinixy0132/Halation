package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Clutter;
import com.vinixy.vista.core.HitEffect;
import com.vinixy.vista.core.KillEffect;
import com.vinixy.vista.core.Tools;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.fabric.VistaClient;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Removes the particles of explosions, fireworks and everything else, and counts what is left. */
public final class PlayTestClean implements FabricClientGameTest {
    private static final String FIREWORK = "summon firework_rocket 0 -56 8 {LifeTime:1,FireworksItem:{id:\"firework_rocket\","
            + "count:1,components:{\"fireworks\":{explosions:[{shape:\"large_ball\",colors:[I;16711680],fade_colors:[I;255],"
            + "has_trail:true,has_twinkle:true}]}}}}";
    private static final String TNT = "summon tnt 0 -59 9 {fuse:1}";
    private static final String CRYSTAL = "damage @e[type=end_crystal,limit=1] 1 player_attack by @p";

    @Override
    public void runTest(ClientGameTestContext context) {
        VistaSettings s = VistaClient.settings();
        Tools t = s.tools;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            TestServerContext server = world.getServer();
            for (String command : new String[] {"time set 3000", "gamerule spawn_mobs false", "gamerule mob_drops false",
                "gamerule tnt_explosion_drop_decay false", "gamemode creative @p", "kill @e[type=!player]",
                "tp @p 0 -60 0 0 0"}) {
                server.runCommand(command);
            }
            context.runOnClient(mc -> {
                s.visuals.hit = HitEffect.NONE;
                s.visuals.kill = KillEffect.NONE;
                s.pvp.explosionPercent = 100;
            });
            context.waitTicks(20);

            check(after(context, server, 4, TNT) > 10, "an explosion has clouds");
            context.takeScreenshot("tnt_normal");
            t.remove(Clutter.EXPLOSIONS, true);
            check(after(context, server, 4, TNT) == 0, "clouds are left from TNT");
            context.takeScreenshot("tnt_removed");
            server.runCommand("summon end_crystal 0 -60 9 {ShowBottom:0b}");
            context.waitTicks(3);
            check(after(context, server, 4, CRYSTAL) == 0, "clouds are left from a crystal");
            t.remove(Clutter.EXPLOSIONS, false);
            server.runCommand("summon end_crystal 0 -60 9 {ShowBottom:0b}");
            context.waitTicks(3);
            check(after(context, server, 4, CRYSTAL) > 0, "the crystal did not explode");

            int usual = after(context, server, 6, FIREWORK);
            check(usual > 100, "a firework has " + usual + " sparks");
            context.takeScreenshot("firework_normal");
            t.particles(Tools.Kind.ROCKETS, 30);
            int fewer = after(context, server, 6, FIREWORK);
            check(fewer > 0 && fewer < usual * 0.6, "fewer sparks are " + fewer + " of " + usual);
            t.particles(Tools.Kind.ROCKETS, 200);
            int more = after(context, server, 6, FIREWORK);
            check(more > usual * 1.5, "more sparks are " + more + " of " + usual);
            t.remove(Clutter.ROCKETS, true);
            int none = after(context, server, 6, FIREWORK);
            // What is left is the firework itself, which has no picture but makes the sound.
            check(none <= 1, "sparks are left: " + none);

            String[] all = {TNT, FIREWORK, "setblock 0 -59 6 torch", "particle poof 0 -58 6 1 1 1 0 20",
                "particle portal 0 -58 6 1 1 1 0 20", "particle heart 0 -58 6 1 1 1 0 20", "particle splash 0 -58 6 1 1 1 0 20",
                "particle gust_emitter_large 0 -58 6", "particle block{block_state:stone} 0 -58 6 1 1 1 0 20",
                "particle item{item:cooked_beef} 0 -58 6 1 1 1 0 20", "particle totem_of_undying 0 -58 6 1 1 1 0 20"};
            t.removeAll(false);
            check(after(context, server, 6, all) > 150, "there is nothing to remove");
            context.takeScreenshot("all_normal");
            t.removeAll(true);
            int left = after(context, server, 6, all);
            check(left <= 1, "everything is removed, but not " + left);
            context.takeScreenshot("all_removed");
            t.removeAll(false);
        }
    }

    /** How many particles there are a moment after some commands. */
    private static int after(ClientGameTestContext context, TestServerContext server, int ticks, String... commands) {
        context.waitTicks(4);
        context.runOnClient(mc -> mc.particleEngine.clearParticles());
        for (String command : commands) {
            server.runCommand(command);
        }
        context.waitTicks(ticks);
        return context.computeOnClient(mc -> Integer.parseInt(mc.particleEngine.countParticles().replaceAll(".*\\D", "")));
    }

    private static void check(boolean right, String what) {
        if (!right) {
            throw new AssertionError(what);
        }
    }
}
