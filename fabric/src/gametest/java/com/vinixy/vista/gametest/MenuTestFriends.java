package com.vinixy.vista.gametest;

import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.fabric.OutfitShare;
import java.util.Arrays;

/** The page where outfits are shared, with everything it can say about the cosmetics server. */
public final class MenuTestFriends extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(4));
        context.waitTicks(10);
        WardrobeStand.set("address", "");
        page(2);
        tab("Friends");
        context.waitTicks(20);
        picture("friends-closed");
        // Nobody listens there, and nothing is asked in a world for one.
        WardrobeStand.set("address", "http://127.0.0.1:9");
        int[] mine = row("Others see mine");
        click(mine[0] + mine[2] - 12, mine[1] + mine[3] / 2.0);
        check(s.share.mine, "the switch does nothing");
        for (Object state : states()) {
            if (state.toString().equals("REFUSED") || state.toString().equals("CLOSED")) {
                continue;
            }
            WardrobeStand.set("state", state);
            context.waitTicks(5);
            picture("friends-" + state.toString().toLowerCase(java.util.Locale.ROOT));
        }
        WardrobeStand.set("refused", true);
        context.waitTicks(5);
        picture("friends-refused");
        WardrobeStand.set("refused", false);
        WardrobeStand.set("address", "");
        s.share.mine = false;
        int[] discord = row("Show on my profile");
        click(discord[0] + discord[2] - 12, discord[1] + discord[3] / 2.0);
        check(!s.discord, "the switch for Discord does nothing");
        context.waitTicks(10);
        picture("friends-discord-off");
        s.discord = true;
        int[] server = row("Show the server");
        click(server[0] + server[2] - 12, server[1] + server[3] / 2.0);
        check(!s.discordServer, "the switch for the server on Discord does nothing");
        s.discordServer = true;
    }

    private static Object[] states() {
        return Arrays.stream(OutfitShare.class.getDeclaredClasses()).filter(Class::isEnum).findFirst().orElseThrow().getEnumConstants();
    }
}
