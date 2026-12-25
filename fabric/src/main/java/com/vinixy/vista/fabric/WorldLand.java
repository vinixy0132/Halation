package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Colors;
import com.vinixy.vista.core.WorldTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Colours of grass, leaves and water. Chunks ask for them from several threads. */
public final class WorldLand {
    /** Brightness of ordinary grass, leaves and water, to tell how much lighter or darker a biome is. */
    private static final double GRASS = 0.66;
    private static final double LEAVES = 0.57;
    private static final double WATER = 0.45;

    private static volatile WorldTheme theme = WorldTheme.VANILLA;

    private WorldLand() {
    }

    static void update(ClientLevel level, WorldTheme wanted) {
        if (theme == wanted) {
            return;
        }
        theme = wanted;
        if (level != null) {
            repaint(level);
        }
    }

    /** Lets every chunk be built again. The old one stays until the new one is ready, so the world never blinks. */
    private static void repaint(ClientLevel level) {
        level.clearTintCaches();
        Minecraft minecraft = Minecraft.getInstance();
        SectionPos middle = SectionPos.of(minecraft.gameRenderer.mainCamera().position());
        int far = minecraft.options.getEffectiveRenderDistance() + 1;
        level.setSectionRangeDirty(middle.x() - far, level.getMinSectionY(), middle.z() - far, middle.x() + far,
                level.getMaxSectionY(), middle.z() + far);
    }

    public static int grass(int original, double x, double z) {
        WorldTheme t = theme;
        if (t == WorldTheme.VANILLA) {
            return original;
        }
        // Meadows are never one colour: wide patches lean towards the leaves or get a little darker.
        double patch = wave(x / 23, z / 23, 1) * 0.65 + wave(x / 7, z / 7, 2) * 0.35;
        double shade = wave(x / 41, z / 41, 3) * 0.6 + wave(x / 11, z / 11, 4) * 0.4;
        int color = Colors.mix(t.land.grass(), t.land.leaves(), Math.clamp(patch * 1.6 - 0.65, 0, 0.45));
        return blend(original, color, GRASS, 0.92 + 0.2 * shade);
    }

    public static int leaves(int original) {
        WorldTheme t = theme;
        return t == WorldTheme.VANILLA ? original : blend(original, t.land.leaves(), LEAVES, 1);
    }

    /** Fallen leaves are darker and more muted than those on the trees. */
    public static int fallenLeaves(int original) {
        WorldTheme t = theme;
        return t == WorldTheme.VANILLA ? original
                : blend(original, Colors.mix(t.land.leaves(), t.land.grass(), 0.35), LEAVES, 0.85);
    }

    public static int water(int original) {
        WorldTheme t = theme;
        return t == WorldTheme.VANILLA ? original : blend(original, t.land.water(), WATER, 1);
    }

    /** The colour under water: the theme's, as dark as the game's. */
    static Vector3fc waterFog(Vector3fc original) {
        WorldTheme t = theme;
        if (t == WorldTheme.VANILLA) {
            return original;
        }
        Vector3f water = SkyTones.color(t.land.water());
        float most = Math.max(water.x, Math.max(water.y, water.z));
        float mostBefore = Math.max(original.x(), Math.max(original.y(), original.z()));
        return SkyTones.mix(original, water.mul(mostBefore / most), 0.75F);
    }

    /** Takes the theme's colour but stays as light or dark as the biome is compared to an ordinary one. */
    private static int blend(int original, int color, double ordinary, double shade) {
        double level = Math.clamp(Math.pow(bright(original) / ordinary, 0.6), 0.7, 1.15) * shade;
        // Violet and red look much darker than green. Land may get darker with the theme, but not half as bright.
        level *= Math.max(1, Math.pow(ordinary / bright(color), 0.4));
        int result = original & 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            double themed = Math.min(255, (color >> shift & 0xFF) * level);
            result |= (int) Math.round(themed * 0.88 + (original >> shift & 0xFF) * 0.12) << shift;
        }
        return result;
    }

    private static double bright(int rgb) {
        return ((rgb >> 16 & 0xFF) * 0.2126 + (rgb >> 8 & 0xFF) * 0.7152 + (rgb & 0xFF) * 0.0722) / 255;
    }

    private static double wave(double x, double z, int salt) {
        int cx = (int) Math.floor(x);
        int cz = (int) Math.floor(z);
        double tx = x - cx;
        double tz = z - cz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = random(cx, cz, salt) * (1 - tx) + random(cx + 1, cz, salt) * tx;
        double b = random(cx, cz + 1, salt) * (1 - tx) + random(cx + 1, cz + 1, salt) * tx;
        return a * (1 - tz) + b * tz;
    }

    static double random(int x, int z, int salt) {
        long h = (x * 0x9E3779B97F4A7C15L + z * 0x632BE59BD9B4E019L + salt) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 29) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 32) >>> 11) / (double) (1L << 53);
    }
}
