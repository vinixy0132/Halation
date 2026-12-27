package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.VistaSettings;
import net.minecraft.client.KeyMapping;

/** The list of Halation's keys: choosing, giving up, taking away and going back. */
public final class MenuTestKeys extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(4));
        context.waitTicks(10);
        page(6);
        tab(5);
        context.waitTicks(40);
        picture("keys");
        ask("Zoom (hold)");
        context.waitTicks(10);
        picture("keys-waiting");
        context.getInput().pressKey(InputConstants.KEY_G);
        is("zoom", InputConstants.KEY_G);
        ask("Zoom (hold)");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        is("zoom", InputConstants.KEY_G);
        check(screen() != null, "Escape closed the menu");
        ask("Fullbright on or off");
        context.getInput().pressKey(InputConstants.KEY_E);
        is("fullbright", InputConstants.KEY_E);
        ask("Next PvP style");
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_MIDDLE);
        check(context.computeOnClient(m -> KeyMapping.get("key.vista.style").saveString()).equals("key.mouse.middle"), "no mouse button");
        ask("Inspect weapon");
        context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        check(context.computeOnClient(m -> KeyMapping.get("key.vista.inspect").isUnbound()), "the key is still there");
        ask("Open settings");
        context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
        is("menu", InputConstants.KEY_RSHIFT);
        context.waitTicks(20);
        picture("keys-changed");
        chip("", "Back to the usual keys");
        check(context.computeOnClient(m -> java.util.Arrays.stream(m.options.keyMappings)
                .filter(k -> k.getName().startsWith("key.vista.")).allMatch(KeyMapping::isDefault)), "not the usual keys");
        for (MenuStyle style : new MenuStyle[] {MenuStyle.WINDOW, MenuStyle.PANELS, MenuStyle.DRAWER}) {
            String name = style.name().charAt(0) + style.name().substring(1).toLowerCase(java.util.Locale.ROOT);
            reopen(s, style, name);
            context.runOnClient(minecraft -> ask(minecraft.gui.screen(), "reveal", "World", "Keys"));
            context.waitTicks(30);
            press("MenuKey:Zoom (hold)");
            picture("keys-" + name.toLowerCase(java.util.Locale.ROOT));
            context.getInput().pressKey(InputConstants.KEY_G);
            is("zoom", InputConstants.KEY_G);
            check(call(screen(), "search").equals(""), "the letter went into the search");
            // The first Escape only goes back to the cards of the window.
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitTicks(4);
            context.runOnClient(m -> {
                KeyMapping zoom = KeyMapping.get("key.vista.zoom");
                zoom.setKey(zoom.getDefaultKey());
                KeyMapping.resetMapping();
            });
        }
        // The end of the test closes the menu it started with.
        while (screen() != null) {
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitTicks(12);
        }
        context.runOnClient(m -> s.menu = MenuStyle.values()[0]);
        context.getInput().pressKey(InputConstants.KEY_RSHIFT);
        context.waitTicks(20);
    }

    private void ask(String row) {
        int[] at = row(row);
        click(at[0] + at[2] - 20, at[1] + 10);
    }

    private void is(String name, int key) {
        String now = context.computeOnClient(m -> KeyMapping.get("key.vista." + name).saveString());
        String right = InputConstants.Type.KEYBOARD.getOrCreate(key).getName();
        check(now.equals(right), name + " is " + now + " and not " + right);
    }
}
