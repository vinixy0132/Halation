#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

// The world before the hands were drawn over it, and how far away the hands are.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

layout(location = 0) flat in vec4 backX;
layout(location = 1) flat in vec4 backY;
layout(location = 2) flat in vec4 backZ;
layout(location = 3) flat in vec4 backW;

layout(location = 0) out vec4 fragColor;

// How much of the world comes through.
#define CLEAR ColorModulator.a
// The colour of the rim.
#define RIM ColorModulator.rgb

const vec3 LAMP = vec3(-0.46, 0.76, 0.46);

bool nothing(float depth) {
    if (depth <= 0.0) {
        return true;
    }
    return false;
}

float clip(float depth) {
#ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    depth = depth * 2.0 - 1.0;
#endif
    return depth;
}

vec3 place(vec2 uv, float depth) {
    vec2 p = uv * 2.0 - 1.0;
    vec4 at = backX * p.x + backY * p.y + backZ * clip(depth) + backW;
    return at.xyz / at.w;
}

// The way across the surface. Depth grows evenly over a flat face, so the side where it does is the same face.
vec3 across(ivec2 at, ivec2 step, vec2 size, vec3 here, float depth) {
    float next = texelFetch(Sampler1, at + step, 0).r;
    float last = texelFetch(Sampler1, at - step, 0).r;
    float after = abs(2.0 * next - texelFetch(Sampler1, at + step * 2, 0).r - depth);
    float before = abs(2.0 * last - texelFetch(Sampler1, at - step * 2, 0).r - depth);
    return after < before ? place((vec2(at + step) + 0.5) / size, next) - here
            : here - place((vec2(at - step) + 0.5) / size, last);
}

float streak(float at, float middle, float wide) {
    float away = abs(fract(at * 1.7) / 1.7 - middle - 0.2);
    return 1.0 - smoothstep(wide * 0.7, wide, away);
}

void main() {
    ivec2 at = ivec2(gl_FragCoord.xy);
    float depth = texelFetch(Sampler1, at, 0).r;
    if (nothing(depth)) {
        discard;
    }
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 uv = gl_FragCoord.xy / size;
    vec3 here = place(uv, depth);
    vec3 eye = normalize(here);
    vec3 side = normalize(cross(across(at, ivec2(1, 0), size, here, depth), across(at, ivec2(0, 1), size, here, depth)));
    side *= dot(side, eye) > 0.0 ? -1.0 : 1.0;
    float slope = 1.0 - abs(dot(side, eye));

    // The outline: how much of what is close by is not the hand.
    float wide = max(1.0, size.y / 300.0);
    float edge = 0.0;
    for (int i = 0; i < 12; i++) {
        float turn = float(i) * 0.5235988;
        vec2 by = vec2(cos(turn), sin(turn)) * wide * (i % 2 == 0 ? 1.0 : 2.0);
        ivec2 to = clamp(at + ivec2(round(by)), ivec2(0), ivec2(size) - 1);
        edge += nothing(texelFetch(Sampler1, to, 0).r) ? 1.0 : 0.0;
    }
    edge = min(1.0, edge / 5.0);

    // The world behind, bent like through a thick piece of glass.
    vec2 bend = vec2(side.x * size.y / size.x, side.y) * (0.03 + 0.05 * slope) - (uv - 0.5) * 0.012;
    vec3 behind = vec3(0.0);
    for (int i = 0; i < 4; i++) {
        vec2 by = vec2(i % 2 == 0 ? 1.0 : -1.0, i < 2 ? 1.0 : -1.0) * wide * 0.7 / size;
        behind += textureLod(Sampler0, clamp(uv + bend + by, vec2(0.001), vec2(0.999)), 0.0).rgb * 0.25;
    }
    float shine = pow(max(dot(reflect(eye, side), normalize(LAMP)), 0.0), 18.0);
    vec3 color = behind * mix(vec3(0.95), RIM, 0.10) + RIM * (0.03 + 0.22 * slope * slope) + 0.30 * shine;
    // Two slanted streaks of light that stay with the eye, so they slide over the glass when the hand moves.
    float slant = here.x * 0.8 + here.y * 0.6 + 0.22 * side.x + 0.16 * side.y;
    float light = streak(slant, 0.055, 0.045) + 0.6 * streak(slant, 0.155, 0.016);
    color += mix(vec3(1.0), RIM, 0.25) * 0.26 * light;
    color = mix(color, mix(RIM, vec3(1.0), 0.45), 0.75 * edge);
    fragColor = vec4(min(color, vec3(1.0)), mix(CLEAR, max(CLEAR, 0.75), edge));
}
