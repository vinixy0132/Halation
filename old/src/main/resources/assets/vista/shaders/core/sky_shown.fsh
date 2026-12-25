#version 330

#moj_import <minecraft:dynamictransforms.glsl>

// The finished sky, as large as the screen, and how far away everything is that has been drawn so far.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

in vec2 texCoord;

out vec4 fragColor;

void main() {
    ivec2 at = ivec2(gl_FragCoord.xy);
    // Usually the sky comes first and nothing is there yet. Some mods draw the land before it, which has to stay.
    if (texelFetch(Sampler1, at, 0).r < 1.0) {
        discard;
    }
    fragColor = vec4(texelFetch(Sampler0, at, 0).rgb, ColorModulator.a);
}
