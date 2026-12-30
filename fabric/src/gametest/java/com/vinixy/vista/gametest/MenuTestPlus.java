package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Visuals;
import java.io.IOException;

/** Halation Plus from the first look to the role and back, with a stand-in for the cosmetics server. */
public final class MenuTestPlus extends MenuTestMouse {
    private static final int WEAR = 2;

    @Override
    void use(VistaSettings s) {
        context.getInput().resizeWindow(1920, 1080);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(4));
        context.waitTicks(10);
        try (WardrobeStand stand = new WardrobeStand(context)) {
            look(s, stand);
            link(s, stand);
            lose(s, stand);
            others(s);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static boolean bare(Visuals v) {
        return v.head == Visuals.HeadCosmetic.NONE && v.back == Visuals.BackCosmetic.NONE && v.cape == Visuals.Cape.NONE
                && v.suit == Visuals.Suit.NONE && v.companion == Visuals.Companion.NONE
                && v.neck == Visuals.Neck.NONE && v.feet == Visuals.Feet.NONE;
    }

    /** Everybody can try them on, and nothing of it is worn or saved. */
    private void look(VistaSettings s, WardrobeStand stand) {
        Visuals v = s.visuals;
        center(box(call(screen(), "buttonBox")));
        page(WEAR);
        tab(0);
        context.waitTicks(40);
        picture("plus-shelf");
        tile("Head", 4);
        check(bare(v), "the mask is worn");
        context.waitTicks(20);
        picture("plus-try-mask");
        tab(1);
        tile("Wings", 2);
        context.waitTicks(20);
        picture("plus-try-both");
        center(box(call(screen(), "buttonBox")));
        context.waitTicks(20);
        check("Plus".equals(call(call(screen(), "tab"), "name")), "the button leads somewhere else");
        picture("plus-alone");
        tile("Plus pieces", 8);
        context.waitTicks(20);
        picture("plus-try-suit");
        tile("Plus pieces", 8);
        tile("Plus pieces", 6);
        context.waitTicks(20);
        picture("plus-try-cape");
        check(bare(v) && bare(saved().visuals), "something tried on is worn");
        context.waitTicks(20);
        check(stand.heard.isEmpty(), "something was sent before the player pressed Link: " + stand.heard);
    }

    private void link(VistaSettings s, WardrobeStand stand) {
        button();
        until(() -> stand.heard.contains("POST /code "), "no code was asked for");
        context.waitTicks(10);
        picture("plus-code");
        button();
        context.waitTicks(3);
        check(WardrobeStand.CODE.equals(context.computeOnClient(mc -> mc.keyboardHandler.getClipboard())), "the code was not copied");
        stand.plus = "linked";
        until(() -> !s.share.link.isEmpty(), "the link was not noticed");
        check(!s.share.plus && bare(s.visuals), "linked without the role is enough");
        context.waitTicks(10);
        picture("plus-linked");
        stand.plus = "plus";
        button();
        until(() -> s.share.plus, "the role was not noticed");
        check(s.visuals.cape == Visuals.Cape.EVENT_HORIZON && s.visuals.back == Visuals.BackCosmetic.BLADE_WINGS,
                "what was tried on did not stay on");
        context.waitTicks(20);
        picture("plus-member");
        tile("Plus pieces", 0);
        check(s.visuals.head == Visuals.HeadCosmetic.ECLIPSE_HALO, "the halo is not worn");
        tile("Plus pieces", 4);
        check(s.visuals.back == Visuals.BackCosmetic.NONE, "the wings did not come off");
        context.waitTicks(20);
        picture("plus-worn");
    }

    private void lose(VistaSettings s, WardrobeStand stand) {
        stand.broken = 503;
        context.runOnClient(mc -> set("checkAt", 0L));
        context.waitTicks(30);
        check(s.share.plus && s.visuals.cape == Visuals.Cape.EVENT_HORIZON, "a server that is down takes the pieces away");
        stand.broken = 0;
        stand.plus = "linked";
        context.runOnClient(mc -> set("checkAt", 0L));
        until(() -> !s.share.plus, "losing the role was not noticed");
        context.waitTicks(3);
        check(bare(s.visuals), "the pieces stay on without the role");
        stand.plus = "plus";
        context.runOnClient(mc -> set("checkAt", 0L));
        until(() -> s.share.plus, "the role was not noticed again");
        tile("Plus pieces", 1);
        check(s.visuals.head == Visuals.HeadCosmetic.ONI_MASK, "the mask is not worn");
        context.runOnClient(mc -> s.share.link = "00000000000000000000000000000000");
        context.waitTicks(3);
        check(bare(s.visuals), "another account wears it too");
        context.runOnClient(mc -> WardrobeStand.join(mc, true));
        context.waitTicks(3);
        context.runOnClient(mc -> unlink());
        until(() -> stand.heard.contains("DELETE /link "), "the link was not taken back");
        until(() -> s.share.link.isEmpty() && !s.share.plus, "the link is still remembered");
    }

    /** The other menus have the page too, and closing one ends what is tried on. */
    private void others(VistaSettings s) {
        tab(0);
        tile("Head", 1);
        context.waitTicks(20);
        reopen(s, MenuStyle.WINDOW, "Window");
        context.runOnClient(mc -> ask(mc.gui.screen(), "reveal", "Wear", "Halation Plus"));
        context.waitTicks(20);
        picture("plus-window");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(4);
        reopen(s, MenuStyle.DRAWER, "Drawer");
        context.waitTicks(10);
        picture("plus-drawer");
        // The next test expects the usual menu.
        context.runOnClient(mc -> s.menu = MenuStyle.STAGE);
    }

    /** The button on the card. */
    private void button() {
        int[] at = row("Halation Plus");
        click(at[0] + at[2] - 9 - 6 - 23, at[1] + 17);
    }

    private interface Wish {
        boolean came();
    }

    private void until(Wish wish, String problem) {
        for (int i = 0; i < 90 && !wish.came(); i++) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
            context.waitTicks(5);
        }
        check(wish.came(), problem);
    }

    private static Class<?> plus() throws ReflectiveOperationException {
        return Class.forName("com.vinixy.vista.fabric.Plus");
    }

    private static void set(String name, Object value) {
        try {
            var field = plus().getDeclaredField(name);
            field.setAccessible(true);
            field.set(null, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void unlink() {
        try {
            var method = plus().getDeclaredMethod("unlink");
            method.setAccessible(true);
            method.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
