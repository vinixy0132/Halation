#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;

layout(location = 0) out vec3 direction;
layout(location = 1) out vec2 texCoord0;
layout(location = 2) out vec4 vertexColor;
layout(location = 3) flat out float quad;

// How far the horizon has sunk below eye level, see SkyPainter.
#define DROP TextureMat[2].w

void main() {
    vec3 at = Position;
#ifdef DOME
    at.y -= DROP * length(Position);
#elif defined(FRONT)
    if (distance(UV0, vec2(PLAIN_U, PLAIN_V)) < 0.002) {
        at.y -= DROP * length(Position);
    }
#endif
    gl_Position = ProjMat * ModelViewMat * vec4(at, 1.0);
    direction = Position;
    texCoord0 = UV0;
    vertexColor = Color;
    quad = fract(float(gl_VertexIndex / 4) * 0.61803);
}
