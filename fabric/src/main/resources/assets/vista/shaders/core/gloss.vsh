#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

// From a point of the screen and its depth back to its place in the world, seen from the camera.
layout(location = 0) flat out vec4 backX;
layout(location = 1) flat out vec4 backY;
layout(location = 2) flat out vec4 backZ;
layout(location = 3) flat out vec4 backW;

void main() {
    vec2 corner = vec2((gl_VertexIndex << 1) & 2, gl_VertexIndex & 2) * 2.0 - 1.0;
    gl_Position = vec4(corner, 0.0, 1.0);
    mat4 back = inverse(ProjMat * ModelViewMat);
    backX = back[0];
    backY = back[1];
    backZ = back[2];
    backW = back[3];
}
