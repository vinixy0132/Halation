package com.vinixy.vista.fabric;

import net.minecraft.client.Camera;

/** What the sky looks like from the camera. */
record SkyValues(Camera camera) {
    <T> T getValue(SkyValue<T> what, float part) {
        return what.at(camera, part);
    }
}
