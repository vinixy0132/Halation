#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

// The part of the screen that the player covers: left, bottom, right and top.
layout(location = 0) flat out vec4 body;

void main() {
    gl_Position = vec4(vec2((gl_VertexIndex << 1) & 2, gl_VertexIndex & 2) * 2.0 - 1.0, 0.0, 1.0);
    vec2 one = ColorModulator.xy * vec2(ProjMat[0][0], ProjMat[1][1]) * 0.5 + 0.5;
    vec2 two = ColorModulator.zw * vec2(ProjMat[0][0], ProjMat[1][1]) * 0.5 + 0.5;
    body = vec4(min(one, two), max(one, two));
}
