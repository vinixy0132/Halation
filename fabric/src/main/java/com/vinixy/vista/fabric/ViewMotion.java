package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Feel;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** What happens to the finished world before the hands come into the picture: motion blur, and a copy for hands of glass. */
public final class ViewMotion {
    /** At this many pictures a second, full strength smears exactly from one to the next. */
    private static final double USUAL = 60;
    /** Someone who gets further than this between two pictures was teleported. */
    private static final double JUMP = 6;
    private static final double MOST = 12;

    private static final Matrix4f BEFORE = new Matrix4f();
    private static Vec3 stood;
    private static long lastNanos;
    private static CameraType seen;

    private ViewMotion() {
    }

    private static Feel feel() {
        return VistaClient.settings().feel;
    }

    private static boolean glass() {
        return feel().glassHands && !ViewPass.broken() && !ShaderPacks.used();
    }

    /** view turns the world to the camera, projection puts that on the screen. */
    public static void world(Matrix4f projection, Matrix4f view, Vec3 camera) {
        long now = System.nanoTime();
        double seconds = (now - lastNanos) / 1e9;
        Minecraft minecraft = Minecraft.getInstance();
        CameraType type = minecraft.options.getCameraType();
        double blur = feel().blur;
        if (blur > 0 && !ViewPass.broken() && !ShaderPacks.used()) {
            Matrix4f full = new Matrix4f(projection).mul(view);
            // After a pause, a jump or another view there is no way from the last picture to this one.
            if (stood != null && seen == type && seconds < 0.25 && stood.distanceTo(camera) < JUMP) {
                Matrix4f before = new Matrix4f(BEFORE).translate((float) (camera.x - stood.x), (float) (camera.y - stood.y),
                        (float) (camera.z - stood.z));
                if (!before.equals(full, 1e-5F)) {
                    ViewPass.blur(view, new Vector4f((float) (blur * Math.min(MOST, 1 / (USUAL * Math.max(1e-4, seconds)))),
                            type.isFirstPerson() ? 0 : 1, 0, 0), player(minecraft, camera), before);
                }
            }
            BEFORE.set(full);
            stood = camera;
        } else {
            stood = null;
        }
        seen = type;
        lastNanos = now;
        if (glass() && type.isFirstPerson()) {
            ViewPass.keep();
        }
    }

    private static Vector3f player(Minecraft minecraft, Vec3 camera) {
        Entity me = minecraft.getCameraEntity();
        if (me == null) {
            return new Vector3f();
        }
        Vec3 at = me.getPosition(minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        return new Vector3f((float) (at.x - camera.x), (float) (at.y + me.getBbHeight() * 0.5 - camera.y), (float) (at.z - camera.z));
    }

    /** Whether the hands that were just drawn should turn to glass. */
    public static boolean wantsGlass() {
        return glass() && ViewPass.kept();
    }

    static Vector4f glassColors() {
        int c = VistaClient.settings().theme.accent;
        return new Vector4f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, (float) (1 - feel().glass));
    }
}
