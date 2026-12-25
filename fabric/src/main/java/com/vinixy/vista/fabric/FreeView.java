package com.vinixy.vista.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import com.vinixy.vista.core.FreeLook;
import com.vinixy.vista.core.ServerRules;
import com.vinixy.vista.core.Tools;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** Looking around from behind while the player keeps facing the same way. */
public final class FreeView {
    private static final FreeLook LOOK = new FreeLook();
    private static KeyMapping key;
    private static CameraType before;

    private FreeView() {
    }

    static void register(KeyMapping.Category category) {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vista.freelook", InputConstants.KEY_LALT, category));
    }

    static void tick(Minecraft minecraft) {
        Tools tools = ToolKit.tools();
        boolean pressed = key.consumeClick();
        while (key.consumeClick()) {
            pressed = true;
        }
        boolean here = minecraft.player != null && !minecraft.player.isDeadOrDying()
                && minecraft.getCameraEntity() == minecraft.player;
        ServerData server = minecraft.getCurrentServer();
        boolean allowed = ServerRules.allowsFreeLook(server == null ? null : server.ip);
        if (pressed && here && tools.freeLook && !allowed) {
            ToolKit.say(minecraft, "message.vista.freelook.forbidden");
        }
        boolean was = LOOK.active();
        boolean is = LOOK.key(key.isDown(), tools.freeLookToggle, here && tools.freeLook && allowed,
                here ? minecraft.player.getYRot() : 0, here ? minecraft.player.getXRot() : 0);
        if (is && !was) {
            before = minecraft.options.getCameraType();
            show(minecraft, CameraType.THIRD_PERSON_BACK);
        } else if (was && !is && minecraft.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            show(minecraft, before);
        }
    }

    /** What the game does itself when the camera key is pressed. */
    private static void show(Minecraft minecraft, CameraType type) {
        minecraft.options.setCameraType(type);
        minecraft.gameRenderer.checkEntityPostEffect(type.isFirstPerson() ? minecraft.getCameraEntity() : null);
    }

    /** Takes the mouse movement. Returns false when it should turn the player. */
    public static boolean turn(double x, double y) {
        if (LOOK.active()) {
            LOOK.turn(x, y);
        }
        return LOOK.active();
    }

    public static boolean active() {
        return LOOK.active();
    }

    public static float yaw() {
        return (float) LOOK.yaw();
    }

    public static float pitch() {
        return (float) LOOK.pitch();
    }
}
