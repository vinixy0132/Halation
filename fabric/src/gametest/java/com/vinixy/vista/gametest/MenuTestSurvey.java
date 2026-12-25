package com.vinixy.vista.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.Brand;
import com.vinixy.vista.core.MenuStyle;
import com.vinixy.vista.core.Quick;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.WorldTheme;
import java.util.List;
import java.util.Locale;

/** Takes a picture of every feature's page in the window, or of the menus in other sizes and looks. */
public final class MenuTestSurvey extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        if ("looks".equals(System.getenv("VISTA_SHOTS"))) {
            looks(s);
        } else {
            pages(s, System.getenv("VISTA_SHOTS"));
        }
        if (screen() == null) {
            context.getInput().pressKey(InputConstants.KEY_RSHIFT);
            context.waitTicks(4);
        }
    }

    private void size(int width, int height, int scale) {
        context.getInput().resizeWindow(width, height);
        context.runOnClient(minecraft -> minecraft.options.guiScale().set(scale));
        context.waitTicks(8);
    }

    /** only has the names of a few features, or is null for all. */
    private void pages(VistaSettings s, String only) {
        context.runOnClient(minecraft -> {
            WorldTheme.VOID_GARDEN.apply(s);
            if (System.getenv("VISTA_LOOK") != null) {
                s.visuals.themeMenus = false;
                s.brand = Brand.valueOf(System.getenv("VISTA_LOOK"));
            }
        });
        size(1280, 720, 3);
        reopen(s, MenuStyle.WINDOW, "Window");
        for (Object group : (List<?>) call(call(screen(), "features"), "groups")) {
            for (Object feature : (List<?>) call(group, "features")) {
                if (((List<?>) call(feature, "settings")).isEmpty()) {
                    continue;
                }
                String name = (String) call(feature, "name");
                if (only != null && !only.contains(name)) {
                    continue;
                }
                context.runOnClient(minecraft -> ask(minecraft.gui.screen(), "reveal", ask(group, "name"), name));
                context.waitTicks(6);
                picture("page-" + name.toLowerCase(Locale.ROOT).replace(' ', '-'));
            }
        }
        // Escape goes back to the cards first, so the menu is left from there.
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(4);
    }

    private void looks(VistaSettings s) {
        MenuStyle[] styles = {MenuStyle.PANELS, MenuStyle.WINDOW, MenuStyle.DRAWER};
        String[] names = {"Panels", "Window", "Drawer"};
        int[][] sizes = {{2560, 1440, 2}, {2560, 1080, 4}, {1024, 768, 2}, {1600, 900, 1}};
        Brand[] brands = Brand.values();
        for (int i = 0; i < sizes.length; i++) {
            size(sizes[i][0], sizes[i][1], sizes[i][2]);
            int look = i + 1;
            context.runOnClient(minecraft -> {
                s.visuals.themeMenus = false;
                s.brand = brands[look % brands.length];
                WorldTheme.values()[look * 2 % WorldTheme.values().length].apply(s);
            });
            for (int k = 0; k < styles.length; k++) {
                reopen(s, styles[k], names[k]);
                picture("look-" + i + "-" + names[k].toLowerCase(Locale.ROOT));
            }
            if (i == 1) {
                context.runOnClient(minecraft -> {
                    s.quick(Quick.SKY, true);
                    s.quick(Quick.FIGHT, true);
                });
            } else if (i == 2) {
                context.runOnClient(minecraft -> {
                    for (Quick q : Quick.values()) {
                        s.quick(q, false);
                    }
                });
            }
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitTicks(12);
            context.getInput().holdKey(InputConstants.KEY_Z);
            context.waitTicks(10);
            picture("look-" + i + "-wheel");
            context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
            context.getInput().releaseKey(InputConstants.KEY_Z);
            context.waitTicks(4);
        }
    }
}
