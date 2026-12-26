package com.vinixy.vista.fabric;

import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

/** Tells whether the Iris mod draws the world with a shader pack. That has its own reflections and shadows. */
final class ShaderPacks {
    private static final BooleanSupplier USED = find();

    private ShaderPacks() {
    }

    static boolean used() {
        return USED.getAsBoolean();
    }

    private static BooleanSupplier find() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            return () -> false;
        }
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object iris = api.getMethod("getInstance").invoke(null);
            Method used = api.getMethod("isShaderPackInUse");
            return () -> {
                try {
                    return (boolean) used.invoke(iris);
                } catch (ReflectiveOperationException e) {
                    return true;
                }
            };
        } catch (ReflectiveOperationException e) {
            LoggerFactory.getLogger("Vista").warn("Could not ask Iris about shader packs, so the high quality mode stays off", e);
            return () -> true;
        }
    }
}
