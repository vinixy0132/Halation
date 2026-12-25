#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

// The place of whatever is seen at a point of the screen is nearest + depth * further, as a homogeneous point.
layout(location = 0) out vec4 nearest;
layout(location = 1) flat out vec4 further;

void main() {
    vec2 corner = vec2((gl_VertexIndex << 1) & 2, gl_VertexIndex & 2) * 2.0 - 1.0;
    gl_Position = vec4(corner, 0.0, 1.0);
    mat4 back = inverse(ProjMat * ModelViewMat);
    nearest = back * vec4(corner, 0.0, 1.0);
    further = back[2];
}
