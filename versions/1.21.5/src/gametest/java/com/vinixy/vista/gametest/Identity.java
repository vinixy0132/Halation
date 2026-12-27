package com.vinixy.vista.gametest;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;

/** Everything an item is drawn from. Newer versions of the game keep this themselves. */
final class Identity {
    private Identity() {
    }

    static Object of(ItemStackRenderState state) {
        try {
            List<Object> all = new ArrayList<>();
            Object[] layers = (Object[]) read(state, ItemStackRenderState.LayerRenderState[].class);
            for (int i = 0; i < (int) read(state, int.class); i++) {
                all.add(List.copyOf((List<?>) read(layers[i], List.class)));
                for (Class<?> part : List.of(RenderType.class, ItemStackRenderState.FoilType.class, SpecialModelRenderer.class, Object.class)) {
                    all.add(read(layers[i], part));
                }
            }
            return Arrays.asList(all.toArray());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** By type, because the finished game has other names than the one tests usually run in. */
    private static Object read(Object from, Class<?> type) throws IllegalAccessException {
        for (Field field : from.getClass().getDeclaredFields()) {
            if (field.getType() == type && !Modifier.isStatic(field.getModifiers())) {
                field.setAccessible(true);
                return field.get(from);
            }
        }
        throw new IllegalStateException("no field of the type " + type);
    }
}
