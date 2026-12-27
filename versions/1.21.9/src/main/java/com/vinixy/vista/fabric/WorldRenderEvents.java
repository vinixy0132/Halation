package com.vinixy.vista.fabric;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The moments of a frame in which the client draws into the world, named like those Fabric offers in newer versions. */
public final class WorldRenderEvents {
    public static final WorldRenderEvents BEFORE_ENTITIES = new WorldRenderEvents();
    public static final WorldRenderEvents BEFORE_TRANSLUCENT = new WorldRenderEvents();
    public static final WorldRenderEvents END_MAIN = new WorldRenderEvents();

    private final List<Consumer<WorldRenderContext>> all = new ArrayList<>();

    private WorldRenderEvents() {
    }

    public void register(Consumer<WorldRenderContext> drawing) {
        all.add(drawing);
    }

    public void now(WorldRenderContext context) {
        all.forEach(drawing -> drawing.accept(context));
    }
}
