#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// The table has light from blocks to the right and light from the sky upwards. The result is multiplied with it.
void main() {
    vec2 level = floor(texCoord * 16.0) / 15.0;
    float lamp = smoothstep(0.1, 0.9, level.x) * (1.0 - 0.7 * level.y * ColorModulator.a);
    fragColor = vec4(clamp(mix(ColorModulator.rgb, ModelOffset, lamp), 0.0, 1.0), 1.0);
}
