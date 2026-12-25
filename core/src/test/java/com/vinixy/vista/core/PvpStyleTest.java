package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PvpStyleTest {
    private static HudElement part(VistaSettings s, String id) {
        return s.elements.stream().filter(e -> e.id.equals(id)).findFirst().orElseThrow();
    }

    @Test
    void everyPartOfTheHudThatStylesNameExists() {
        for (String id : PvpStyle.PARTS) {
            part(new VistaSettings(), id);
        }
    }

    @Test
    void yourOwnValuesComeBack(@TempDir Path dir) throws IOException {
        VistaSettings s = new VistaSettings();
        s.pvp.lowFire = 0.11;
        s.pvp.count(Supply.COBWEB, true);
        s.tools.particles(Tools.Kind.CRITS, 370);
        part(s, "combo").enabled = true;
        for (PvpStyle style : PvpStyle.values()) {
            if (style != PvpStyle.OWN) {
                s.style(style);
                assertEquals(style, s.pvp.style());
                s.pvp.crystalSize = 0.35;
            }
        }
        assertFalse(part(s, "combo").enabled);
        // Also after leaving the game in between.
        Path file = dir.resolve("vista.properties");
        s.save(file);
        s = VistaSettings.load(file);
        assertEquals(PvpStyle.UHC, s.pvp.style());
        s.style(PvpStyle.OWN);
        assertEquals(0.11, s.pvp.lowFire);
        assertEquals(1, s.pvp.crystalSize);
        assertEquals(370, s.tools.particles(Tools.Kind.CRITS));
        assertTrue(part(s, "combo").enabled);
        assertEquals(Set.of(Supply.TOTEM, Supply.CRYSTAL, Supply.PEARL, Supply.GOLDEN_APPLE, Supply.COBWEB), s.pvp.supplies);
    }

    @Test
    void choosingYourOwnAgainChangesNothing() {
        VistaSettings s = new VistaSettings();
        s.pvp.lowFire = 0.11;
        s.style(PvpStyle.OWN);
        assertEquals(0.11, s.pvp.lowFire);
    }

    @Test
    void stylesLeaveLooksAndHelpersAlone() {
        VistaSettings s = new VistaSettings();
        WorldTheme.CINDER.apply(s);
        s.tools.fullbright = true;
        s.tools.boxes = Tools.Boxes.PLAYERS;
        HitEffect hit = s.visuals.hit;
        for (PvpStyle style : PvpStyle.values()) {
            s.style(style);
            assertEquals(WorldTheme.CINDER, s.visuals.theme);
            assertEquals(hit, s.visuals.hit);
            assertTrue(s.tools.fullbright);
            assertEquals(Tools.Boxes.PLAYERS, s.tools.boxes);
            assertTrue(part(s, "effects").enabled);
            assertTrue(s.pvp.supplies.size() <= 7, "too many supplies to fit beside the hotbar");
        }
    }

    @Test
    void suppliesLeaveTheirOldPlaceUnlessYouMovedThem(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("vista.properties");
        String place = "client.look=HALATION\nhud.stock.right=true\nhud.stock.bottom=true\nhud.stock.x=%d\nhud.stock.y=5\n";
        Files.writeString(file, place.formatted(94));
        assertEquals(36, part(VistaSettings.load(file), "stock").offsetY);
        Files.writeString(file, "client.look=HALATION\nhud.cooldowns.centered=true\nhud.cooldowns.bottom=true\n"
                + "hud.cooldowns.x=0\nhud.cooldowns.y=82\n");
        assertTrue(part(VistaSettings.load(file), "cooldowns").fromMiddle);
        Files.writeString(file, place.formatted(120));
        assertEquals(5, part(VistaSettings.load(file), "stock").offsetY);
    }

    @Test
    void whatIsRemovedStaysAwayInEveryStyle(@TempDir Path dir) throws IOException {
        VistaSettings s = new VistaSettings();
        s.tools.remove(Clutter.EXPLOSIONS, true);
        s.tools.remove(Clutter.CRITS, true);
        for (PvpStyle style : PvpStyle.values()) {
            s.style(style);
            assertEquals(0, s.explosions());
            assertEquals(0, s.tools.copies(Tools.Kind.CRITS, 0));
        }
        Path file = dir.resolve("vista.properties");
        s.save(file);
        VistaSettings again = VistaSettings.load(file);
        assertTrue(again.tools.removed(Clutter.EXPLOSIONS) && !again.tools.removed(Clutter.TOTEMS));
        again.tools.remove(Clutter.EXPLOSIONS, false);
        assertEquals(again.pvp.explosionPercent, again.explosions());
    }

    @Test
    void smashDamageIsWhatTheGameAdds() {
        assertEquals(0, GameView.smash(1.5, 5));
        assertEquals(8, GameView.smash(2, 0), 1e-9);
        assertEquals(12, GameView.smash(3, 0), 1e-9);
        assertEquals(22, GameView.smash(8, 0), 1e-9);
        assertEquals(34, GameView.smash(20, 0), 1e-9);
        assertEquals(34 + 50, GameView.smash(20, 5), 1e-9);
    }

    @Test
    void anElementNearTheCrosshairStaysThereWhenTheWindowChanges() {
        HudElement smash = part(new VistaSettings(), "smash");
        assertEquals(240 / 2 - 34, smash.top(240, 16));
        assertEquals(540 / 2 - 34, smash.top(540, 16));
        smash.moveTo(100, 200, new HudElement.Size(50, 16), 640, 360);
        assertEquals(200, smash.top(360, 16));
        assertEquals(290, smash.top(540, 16));
        smash.moveTo(100, 5, new HudElement.Size(50, 16), 640, 360);
        assertEquals(5, smash.top(540, 16));
        assertEquals(List.of(false, false), List.of(smash.fromMiddle, smash.fromBottom));
    }
}
