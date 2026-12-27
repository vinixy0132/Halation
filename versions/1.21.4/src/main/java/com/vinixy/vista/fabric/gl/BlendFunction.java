package com.vinixy.vista.fabric.gl;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;

/** How a colour mixes with what is already there. */
public record BlendFunction(SourceFactor from, DestFactor into, SourceFactor fromAlpha, DestFactor intoAlpha) {
    public static final BlendFunction TRANSLUCENT = new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA,
            SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);

    public BlendFunction(SourceFactor from, DestFactor into) {
        this(from, into, from, into);
    }
}
