#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

// The finished world without the hands, and how far away everything is.
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

layout(location = 0) flat in vec4 backX;
layout(location = 1) flat in vec4 backY;
layout(location = 2) flat in vec4 backZ;
layout(location = 3) flat in vec4 backW;

layout(location = 0) out vec4 fragColor;

// How much of the way since the last picture is smeared.
#define AMOUNT ColorModulator.x
// 1 when the player is in the picture. The camera turns around them, so they stay sharp.
#define SEEN ColorModulator.y
#define PLAYER ModelOffset
// From a place in the world, seen from the camera now, to where it was in the last picture.
#define BEFORE TextureMat

const int MOST = 40;
// A long smear needs more looks at the picture than a short one, or it turns into stripes.
const float APART = 2.5;
// No smear is longer than this part of the screen's height.
const float LONGEST = 0.16;

float clip(float depth) {
#ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    depth = depth * 2.0 - 1.0;
#endif
    return depth;
}

// Even noise, which the eye takes for grain and not for stripes.
float grain(vec2 at) {
    return fract(52.9829189 * fract(dot(at, vec2(0.06711056, 0.00583715))));
}

void main() {
    ivec2 at = ivec2(gl_FragCoord.xy);
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 uv = gl_FragCoord.xy / size;
    vec4 here = texelFetch(Sampler0, at, 0);
    vec2 p = uv * 2.0 - 1.0;
    vec4 place = backX * p.x + backY * p.y + backZ * clip(texelFetch(Sampler1, at, 0).r) + backW;
    vec4 was = BEFORE * place;
    vec2 way = (uv - (was.xy / was.w * 0.5 + 0.5)) * AMOUNT;
    if (SEEN > 0.5) {
        way *= smoothstep(0.85, 1.25, length((place.xyz / place.w - PLAYER) / vec3(0.85, 1.35, 0.85)));
    }
    float length = length(way * vec2(size.x / size.y, 1.0));
    way *= min(1.0, LONGEST / max(length, 1e-5));
    if (length * size.y < 0.7) {
        fragColor = here;
        return;
    }
    int steps = int(clamp(min(length, LONGEST) * size.y / APART, 5.0, float(MOST)));
    float shift = grain(gl_FragCoord.xy) - 0.5;
    vec3 all = vec3(0.0);
    for (int i = 0; i < steps; i++) {
        float along = (float(i) + 0.5 + shift) / float(steps) - 0.5;
        all += textureLod(Sampler0, clamp(uv + way * along, vec2(0.001), vec2(0.999)), 0.0).rgb;
    }
    fragColor = vec4(all / float(steps), here.a);
}
