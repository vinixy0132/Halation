package com.vinixy.vista.fabric;

import com.vinixy.vista.core.Look;
import com.vinixy.vista.core.Scenery;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Colours and moods worked out from a sky's look, for everything around the painted picture. */
record SkyTones(Vector3f top, Vector3f fog, Vector3f clouds, Vector3f cloudLight, Vector3f cloudShade, float cover,
                Vector3f glow, float glowStrength, Vector3f toBody, float nightLevel, float dayStars, float sun) {

    static SkyTones of(Look look) {
        Vector3f top = color(look.top());
        Vector3f middle = color(look.middle());
        Vector3f horizon = color(look.horizon());
        Vector3f white = new Vector3f(1, 1, 1);
        // Skies that are already dark barely change at night, bright ones do.
        float night = 0.75F - 0.4F * smooth(0.2F, 0.5F, brightness(middle));
        boolean lowSun = look.body() == Look.Body.LOW_SUN || look.body() == Look.Body.PALE_SUN;
        boolean burning = look.body() == Look.Body.ECLIPSE;
        float cover = lowSun ? 0.6F : look.nebula() == 0 && !look.aurora() ? 0.5F : burning ? 0.55F : 0.3F;
        Vector3f warm = lowSun ? new Vector3f(1, 0.94F, 0.8F) : white;
        // Hills at the edge of the world end up in this colour. With some of the painted ridges' own in it they look like
        // one more ridge in the haze instead of bright shapes in front of them.
        boolean ridges = look.scenery() != Scenery.NONE && look.scenery() != Scenery.ISLANDS;
        Vector3f fog = mix(horizon, color(look.land()), ridges ? 0.42F : 0);
        return new SkyTones(top, fog, mix(mix(middle, horizon, 0.7F), white, burning ? 0.05F : 0.3F),
                mix(horizon, warm, burning ? 0.1F : 0.4F), mix(middle, top, lowSun ? 0.3F : 0.45F), cover,
                mix(horizon, warm, burning ? 0 : 0.35F), look.body() == Look.Body.NONE ? 0 : lowSun || burning ? 0.75F : 0.35F,
                direction(look.body()), night, (float) Math.min(1, look.stars() * 1.2), lowSun ? 1 : 0);
    }

    private static Vector3f direction(Look.Body body) {
        double turn = Math.toRadians(body.direction);
        double up = Math.toRadians(body.height);
        return new Vector3f((float) (Math.cos(turn) * Math.cos(up)), (float) Math.sin(up),
                (float) (Math.sin(turn) * Math.cos(up)));
    }

    static Vector3f color(int rgb) {
        return new Vector3f((rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F);
    }

    static Vector3f mix(Vector3fc from, Vector3fc to, float amount) {
        return from.lerp(to, amount, new Vector3f());
    }

    static float brightness(Vector3fc c) {
        return c.x() * 0.2126F + c.y() * 0.7152F + c.z() * 0.0722F;
    }

    static float smooth(float from, float to, float value) {
        float t = Math.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
