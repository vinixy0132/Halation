package com.vinixy.vista.fabric;

import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

/** This version keeps the colours of the world as whole numbers and the newer one as vectors. */
public final class WorldColors {
    private WorldColors() {
    }

    /** Replaces colours the game asks for at the place of the camera. */
    public static Object replace(EnvironmentAttribute<?> attribute, Object value) {
        if (!(value instanceof Integer packed)) {
            return WorldLook.replace(attribute, value);
        }
        if (attribute == EnvironmentAttributes.CLOUD_COLOR) {
            Vector4f cloud = new Vector4f(SkyTones.color(packed), ARGB.alpha(packed) / 255F);
            return WorldLook.replace(attribute, cloud) instanceof Vector4fc c && c != cloud
                    ? (Integer) ARGB.colorFromFloat(c.w(), c.x(), c.y(), c.z()) : value;
        }
        if (attribute != EnvironmentAttributes.SKY_COLOR && attribute != EnvironmentAttributes.FOG_COLOR
                && attribute != EnvironmentAttributes.WATER_FOG_COLOR) {
            return value;
        }
        Vector3f color = SkyTones.color(packed);
        return WorldLook.replace(attribute, color) instanceof Vector3fc c && c != color ? (Integer) packed(c) : value;
    }

    public static int fog(int color) {
        Vector3f plain = SkyTones.color(color);
        Vector3fc met = SkyPainter.fog(plain);
        return met == plain ? color : packed(met);
    }

    private static int packed(Vector3fc color) {
        return ARGB.colorFromFloat(1, color.x(), color.y(), color.z());
    }
}
