package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.Crosshair;
import com.vinixy.vista.core.Tools;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.fabric.HudEditorScreen;
import com.vinixy.vista.fabric.MenuScreen;

/** Uses the menu's pages with settings, in windows of several sizes, and goes to the HUD editor and back. */
public final class MenuTestSettings extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        settings(s);
        sizes();
        context.getInput().resizeWindow(854, 480);
        context.waitTicks(5);
        page(11);
        context.waitForScreen(HudEditorScreen.class);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitForScreen(MenuScreen.class);
    }

    private void settings(VistaSettings s) {
        page(5);
        tab(1);
        slide("Low fire", 1);
        slide("Low shield", 0);
        check(s.pvp.lowFire == 0.6 && s.pvp.lowShield == 0, "sliders gave " + s.pvp.lowFire + ", " + s.pvp.lowShield);
        boolean before = s.pvp.popRing;
        center(row("Light ring on a pop"));
        check(s.pvp.popRing != before, "the toggle did nothing");
        picture("pvp");
        tools(s.tools);
        page(7);
        before = s.elements.getFirst().enabled;
        center(row(s.elements.getFirst().title));
        check(s.elements.getFirst().enabled != before, "the first part of the HUD did not change");
        s.elements.getFirst().enabled = before;
        picture("hud");
        page(8);
        int[] shapes = row("Shape");
        click(shapes[0] + 14, shapes[1] + 24);
        check(s.crosshair.style == Crosshair.Style.values()[0], "the crosshair is " + s.crosshair.style);
        slide("Length", 1);
        check(s.crosshair.length == 20, "the crosshair's length is " + s.crosshair.length);
        picture("crosshair");
        slide("Length", 0.2);
        page(9);
        slide("Zoom", 1);
        check(s.zoomStrength == 10, "the zoom is " + s.zoomStrength);
        slide("Hand size", 0);
        check(s.hand.enabled && s.hand.scale == 0.3, "the hand is " + s.hand.scale);
        picture("view");
        page(10);
        slide("Particles", 0.5);
        check(s.performance.particlePercent == 50, "particles are " + s.performance.particlePercent);
        picture("speed");
    }

    private void tools(Tools t) {
        page(6);
        center(row("Fullbright"));
        check(t.fullbright, "no fullbright");
        slide("Brightness", 0.5);
        check(t.brightness == 0.55, "the brightness is " + t.brightness);
        chip("How the key works", "Press once");
        check(t.freeLookToggle, "free look still wants to be held");
        picture("tools-sight");
        tab(1);
        slide("Crits", 1);
        slide("Smoke", 0);
        check(t.particles(Tools.Kind.CRITS) == 500 && t.particles(Tools.Kind.SMOKE) == 0, "the particles are wrong");
        center(row("Crits in my colour"));
        check(t.tintCrits, "crits keep their colour");
        picture("tools-particles");
        tab(2);
        chip("Show around", "Everything");
        slide("Line width", 1);
        check(t.boxes == Tools.Boxes.EVERYTHING && t.boxWidth == 6, "the boxes are " + t.boxes + " " + t.boxWidth);
        picture("tools-boxes");
        tab(3);
        chip("Sound", "Bell");
        check(t.hitSound == Tools.HitSound.BELL, "the sound is " + t.hitSound);
        slide("Swing speed", 1);
        center(row("Sword block"));
        chip("Sprint", "Always");
        center(row("Sneak stays on"));
        check(t.swingSpeed == 2 && t.swordBlock && t.sprint == Tools.Sprint.ALWAYS && t.sneakToggle, "the hands are wrong");
        picture("tools-fight");
        tab(4);
        center(row("TNT timer"));
        slide("Low armour warning", 0);
        slide("Pumpkin frame", 1);
        check(t.tntTimer && t.armorWarning == 0 && t.pumpkin == 1, "the warnings are wrong");
        picture("tools-screen");
    }

    /** Small and large windows: everything has to stay inside, and lists have to scroll. */
    private void sizes() {
        for (int[] size : new int[][] {{640, 480, 2}, {1000, 500, 1}, {1280, 800, 3}}) {
            context.getInput().resizeWindow(size[0], size[1]);
            context.runOnClient(minecraft -> minecraft.options.guiScale().set(size[2]));
            context.waitTicks(5);
            for (int page : new int[] {0, 2, 4}) {
                page(page);
                int[] window = context.computeOnClient(m -> new int[] {m.getWindow().getGuiScaledWidth(),
                    m.getWindow().getGuiScaledHeight()});
                Object screen = screen();
                for (Object place : new Object[] {call(screen, "rail", 10), call(screen, "panel"), call(screen, "body")}) {
                    int[] b = box(place);
                    check(b[0] >= 0 && b[1] >= 0 && b[2] >= 20 && b[3] >= 12 && b[0] + b[2] <= window[0]
                            && b[1] + b[3] <= window[1], "outside the window: " + place);
                }
                picture("size-" + window[0] + "x" + window[1] + "-" + page);
            }
        }
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(0));
    }
}
