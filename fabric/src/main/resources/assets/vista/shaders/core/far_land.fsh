#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>

// The finished sky, and how far away everything in the finished world is.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

layout(location = 0) in vec4 nearest;
layout(location = 1) flat in vec4 further;

layout(location = 0) out vec4 fragColor;

#define CLOUD_HEIGHT ModelOffset.y

// Whatever has been swallowed by the fog at the edge of the world becomes sky, exactly as far as it was swallowed.
void main() {
    ivec2 at = ivec2(gl_FragCoord.xy);
    float depth = texelFetch(Sampler1, at, 0).r;
    if (depth <= 0.0) {
        discard;
    }
#ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    depth = depth * 2.0 - 1.0;
#endif
    vec4 place = nearest + depth * further;
    vec3 land = place.xyz / place.w;
    // The game's block clouds end much further away than land does.
    if (land.y > CLOUD_HEIGHT - 0.5 && land.y < CLOUD_HEIGHT + 5.0) {
        discard;
    }
    float swallowed = linear_fog_value(fog_cylindrical_distance(land), FogRenderDistanceStart, FogRenderDistanceEnd);
    if (swallowed <= 0.0) {
        discard;
    }
    fragColor = vec4(texelFetch(Sampler0, at, 0).rgb, swallowed * ColorModulator.a);
}
