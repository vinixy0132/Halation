package com.vinixy.vista.fabric;

import com.vinixy.vista.fabric.gl.RenderPass;

/** One triangle that covers a whole picture. The shader works out its corners. */
final class WholeScreen {
    private WholeScreen() {
    }

    static void draw(RenderPass pass) {
        pass.draw(0, 3);
    }
}
