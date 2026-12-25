package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.LyricStage;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.KeyMapping;

/** Every switch of the menus over the world, twice each, and what the features without a switch do. */
public final class MenuTestSwitch extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        context.runOnClient(minecraft -> {
            WorldTheme.CINDER.apply(s);
            s.pvp.popSize = 0.3;
            s.pvp.heldTotem = 0.5;
            s.lyricBar(false);
            s.lyrics(LyricStage.Place.SKY, true);
        });
        int switches = 0;
        for (int round = 0; round < 2; round++) {
            // The second menu has to know what the first one switched off.
            reopen(s, round == 0 ? MenuStyle.WINDOW : MenuStyle.PANELS, round == 0 ? "Window" : "Panels");
            for (Object group : (List<?>) call(call(screen(), "features"), "groups")) {
                for (Object feature : (List<?>) call(group, "features")) {
                    if (call(feature, "on") instanceof BooleanSupplier on) {
                        flip(s, feature, on);
                        switches++;
                    }
                }
            }
        }
        check(switches > 100, "only " + switches + " switches");

        String wings = s.visuals.back.name();
        off("Wings");
        reopen(s, MenuStyle.DRAWER, "Drawer");
        check(s.visuals.back.name().equals("NONE"), "the wings are still there");
        off("Wings");
        check(s.visuals.back.name().equals(wings), "the wings came back as " + s.visuals.back);

        // Other keys change the hints and nothing else.
        rebind("freelook", InputConstants.KEY_G);
        rebind("inspect", InputConstants.UNKNOWN.getValue());
        reopen(s, MenuStyle.WINDOW, "Window");
        context.runOnClient(minecraft -> ask(minecraft.gui.screen(), "reveal", "World", "Free look"));
        context.waitTicks(10);
        picture("other-key");
        context.runOnClient(minecraft -> ask(minecraft.gui.screen(), "reveal", "Weapons", "Inspect"));
        context.waitTicks(10);
        picture("no-key");
        context.runOnClient(minecraft -> ask(minecraft.gui.screen(), "reveal", "Weapons", "Knife"));
        context.waitTicks(20);
        picture("sword");
        // Escape first goes back to the cards.
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(4);
        reopen(s, MenuStyle.DRAWER, "Drawer");

        // Moving the HUD comes back to the menu it was opened from.
        run("Move HUD");
        context.waitTicks(5);
        check(screen().getClass().getSimpleName().equals("HudEditorScreen"), "moving the HUD opened " + screen());
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(10);
        check(screen() != null && screen().getClass().getSimpleName().equals("MenuDrawer"), "came back to " + screen());
        run("Take all off");
        check(s.visuals.back.name().equals("NONE") && s.visuals.head.name().equals("NONE"), "something is still worn");
        reopen(s, MenuStyle.PANELS, "Panels");
    }

    private void flip(VistaSettings s, Object feature, BooleanSupplier on) {
        String name = (String) call(feature, "name");
        List<String> before = text(s);
        boolean lit = on.getAsBoolean();
        call(feature, "flip");
        check(on.getAsBoolean() != lit, name + " does not switch");
        call(feature, "flip");
        check(on.getAsBoolean() == lit, name + " does not switch back");
        List<String> after = text(s);
        List<String> changed = after.stream().filter(line -> !before.contains(line)).toList();
        check(changed.isEmpty(), name + " lost something: " + changed);
    }

    private List<String> text(VistaSettings s) {
        return context.computeOnClient(minecraft -> {
            try {
                Path file = Files.createTempFile("switch", ".properties");
                s.save(file);
                List<String> lines = Files.readAllLines(file).stream().filter(line -> !line.startsWith("#")).toList();
                Files.delete(file);
                return lines;
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private void rebind(String name, int key) {
        context.runOnClient(minecraft -> {
            KeyMapping.get("key.vista." + name).setKey(InputConstants.Type.KEYBOARD.getOrCreate(key));
            KeyMapping.resetMapping();
        });
    }

    private Object feature(String name) {
        for (Object group : (List<?>) call(call(screen(), "features"), "groups")) {
            for (Object feature : (List<?>) call(group, "features")) {
                if (name.equals(call(feature, "name"))) {
                    return feature;
                }
            }
        }
        throw new AssertionError("no " + name);
    }

    private void off(String name) {
        call(feature(name), "flip");
    }

    private void run(String name) {
        Runnable action = (Runnable) call(feature(name), "action");
        context.runOnClient(minecraft -> action.run());
    }
}
