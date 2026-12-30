#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

// The finished world, how far away everything is, and what the blocks near the player are made of (see Surfaces.java).
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
#ifdef FAR_WATER
// How far away everything is without water and glass.
uniform sampler2D Sampler3;
#endif

layout(location = 0) flat in vec4 backX;
layout(location = 1) flat in vec4 backY;
layout(location = 2) flat in vec4 backZ;
layout(location = 3) flat in vec4 backW;

layout(location = 0) out vec4 fragColor;

#define GROUND ColorModulator.r
#define REFLECTIONS ColorModulator.g
#define SHINE ColorModulator.b
// How high the clouds are above the camera.
#define CLOUD_HEIGHT ColorModulator.a
// Where the camera is on the map of blocks.
#define CAMERA ModelOffset
#define SUN TextureMat[0].xyz
#define DAY TextureMat[0].w
#define SUNLIGHT TextureMat[1].rgb
#define TIME TextureMat[1].w
#define HORIZON TextureMat[2].rgb
#define WET TextureMat[2].w
#define ZENITH TextureMat[3].rgb
#define SHADOWS TextureMat[3].w

#define WATER 1
#define GLASS 2
#define METAL 3
#define PLANT 5
#define LEAF 6

const vec3 REACH = vec3(55.0, 23.0, 55.0);
const float TURN = 6.2831853;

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

// How far in front of the camera something is, straight ahead.
float away(vec2 uv, float depth) {
    vec2 p = uv * 2.0 - 1.0;
    return 1.0 / (backX.w * p.x + backY.w * p.y + backZ.w * clip(depth) + backW.w);
}

ivec4 block(ivec3 at) {
    at &= ivec3(127, 63, 127);
    int group = (at.x >> 4) + (at.z >> 4) * 8 + (at.y >> 4) * 64;
    ivec2 corner = ivec2(group & 15, group >> 4) * 64;
    int layer = at.y & 15;
    return ivec4(texelFetch(Sampler2, corner + ivec2((layer & 3) * 16 + (at.x & 15), (layer >> 2) * 16 + (at.z & 15)), 0) * 255.0 + 0.5);
}

float bright(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

float random(vec2 at) {
    return fract(sin(dot(at, vec2(12.9898, 78.233))) * 43758.5453);
}

// Starts again after so many blotches, where the map of blocks does.
float blotches(vec2 at, float count) {
    vec2 i = floor(at);
    vec2 f = at - i;
    vec2 k = mod(i + 1.0, count);
    i = mod(i, count);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(random(i), random(vec2(k.x, i.y)), f.x), mix(random(vec2(i.x, k.y)), random(k), f.x), f.y);
}

vec3 heaven(vec3 way) {
    float high = sqrt(clamp(way.y, 0.0, 1.0));
    return mix(HORIZON, ZENITH, high);
}

// The way across the surface: the neighbour that is nearer in depth lies on the same face.
vec3 facing(ivec2 at, vec2 size, vec3 here) {
    ivec2 last = ivec2(size) - 1;
    vec3 side[4];
    for (int i = 0; i < 4; i++) {
        ivec2 q = at + ivec2(i == 0 ? 1 : i == 1 ? -1 : 0, i == 2 ? 1 : i == 3 ? -1 : 0);
        q = clamp(q, ivec2(0), last);
        side[i] = place((vec2(q) + 0.5) / size, texelFetch(Sampler1, q, 0).r) - here;
    }
    vec3 a = dot(side[0], side[0]) < dot(side[1], side[1]) && at.x < last.x || at.x == 0 ? side[0] : -side[1];
    vec3 b = dot(side[2], side[2]) < dot(side[3], side[3]) && at.y < last.y || at.y == 0 ? side[2] : -side[3];
    vec3 n = cross(a, b);
    float l = length(n);
    n = l > 0.0 ? n / l : vec3(0.0, 1.0, 0.0);
    n = dot(n, here) > 0.0 ? -n : n;
    // Most of the world is made of cubes. Exact directions keep the pictures in them still.
    vec3 k = abs(n);
    if (k.x > 0.93) {
        return vec3(sign(n.x), 0.0, 0.0);
    }
    if (k.y > 0.93) {
        return vec3(0.0, sign(n.y), 0.0);
    }
    return k.z > 0.93 ? vec3(0.0, 0.0, sign(n.z)) : n;
}

// Walks from block to block towards the sun and tells how much of its light arrives.
float sunbeam(vec3 from, vec3 way) {
    vec3 safe = mix(way, vec3(1e-4), lessThan(abs(way), vec3(1e-4)));
    ivec3 at = ivec3(floor(from));
    ivec3 go = ivec3(sign(safe));
    vec3 far = abs(1.0 / safe);
    vec3 next = abs((floor(from) + max(sign(safe), 0.0) - from) / safe);
    float light = 1.0;
    for (int i = 0; i < 48; i++) {
        if (next.x < next.y && next.x < next.z) {
            next.x += far.x;
            at.x += go.x;
        } else if (next.y < next.z) {
            next.y += far.y;
            at.y += go.y;
        } else {
            next.z += far.z;
            at.z += go.z;
        }
        vec3 seen = abs(vec3(at) + 0.5 - CAMERA);
        if (any(greaterThan(seen, REACH))) {
            break;
        }
        light *= 1.0 - float(block(at).b) / 255.0;
        if (light < 0.03) {
            return 0.0;
        }
    }
    return light;
}

// Follows a mirrored ray over the screen. Gives what it meets and how sure that is.
vec4 mirrored(vec3 from, vec3 way, float dist, mat4 ahead) {
    float reach = 0.0;
    float stride = 0.07 + dist * 0.012;
    float before = 0.0;
    for (int i = 0; i < 60; i++) {
        before = reach;
        reach += stride;
        vec4 c = ahead * vec4(from + way * reach, 1.0);
        if (c.w < 0.05) {
            break;
        }
        vec2 uv = c.xy / c.w * 0.5 + 0.5;
        if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) {
            break;
        }
        float depth = textureLod(Sampler1, uv, 0.0).r;
        if (!nothing(depth)) {
            float behind = c.w - away(uv, depth);
            if (behind > 0.0 && behind < stride * 1.7 + 0.12) {
                float a = before;
                float b = reach;
                for (int k = 0; k < 6; k++) {
                    float m = (a + b) * 0.5;
                    vec4 q = ahead * vec4(from + way * m, 1.0);
                    vec2 w = q.xy / q.w * 0.5 + 0.5;
                    if (q.w > away(w, textureLod(Sampler1, w, 0.0).r)) {
                        b = m;
                        uv = w;
                    } else {
                        a = m;
                    }
                }
                vec2 e = smoothstep(0.0, 0.07, uv) * smoothstep(0.0, 0.07, 1.0 - uv);
                return vec4(textureLod(Sampler0, uv, 0.0).rgb, e.x * e.y);
            }
        }
        stride *= 1.085;
    }
    // Nothing in the way: the sky itself, if that part of it is on the screen.
    vec4 c = ahead * vec4(way, 0.0);
    if (c.w > 0.0) {
        vec2 uv = c.xy / c.w * 0.5 + 0.5;
        vec2 e = smoothstep(0.0, 0.12, uv) * smoothstep(0.0, 0.12, 1.0 - uv);
        // Exactly the pixel that was found to be sky. A blend of its neighbours has the rim of whoever stands in front in it.
        ivec2 at = ivec2(uv * vec2(textureSize(Sampler1, 0)));
        if (e.x * e.y > 0.0 && nothing(texelFetch(Sampler1, at, 0).r)) {
            return vec4(texelFetch(Sampler0, at, 0).rgb, e.x * e.y);
        }
    }
    return vec4(0.0);
}

// Every wave fits a whole number of times on the map, so that nothing jumps where it starts again.
vec3 ripples(vec2 at, float dist) {
    const vec4 waves[8] = vec4[8](vec4(13.0, 7.0, 3.0, 0.030), vec4(-9.0, 17.0, 4.0, 0.026), vec4(23.0, -11.0, 5.0, 0.022),
            vec4(31.0, 29.0, 7.0, 0.020), vec4(-41.0, 19.0, 8.0, 0.017), vec4(57.0, -37.0, 11.0, 0.014),
            vec4(-71.0, -53.0, 13.0, 0.011), vec4(101.0, 43.0, 17.0, 0.009));
    vec2 slope = vec2(0.0);
    for (int i = 0; i < 8; i++) {
        vec2 k = waves[i].xy;
        float fine = 1.0 / (1.0 + dist * length(k) * 0.0011);
        slope += normalize(k) * waves[i].w * fine * cos(TURN * (dot(k, at) / 128.0 + waves[i].z * TIME / 24.0) + float(i) * 1.7);
    }
    return normalize(vec3(-slope.x, 1.0, -slope.y));
}

void main() {
    ivec2 at = ivec2(gl_FragCoord.xy);
    vec2 size = vec2(textureSize(Sampler1, 0));
    vec2 uv = gl_FragCoord.xy / size;
    vec3 seen = texelFetch(Sampler0, at, 0).rgb;
    fragColor = vec4(seen, 1.0);
    float depth = texelFetch(Sampler1, at, 0).r;
    if (nothing(depth)) {
        return;
    }
    vec3 here = place(uv, depth);
    float dist = length(here);
    float keep = 1.0 - total_fog_value(dist, fog_cylindrical_distance(here), FogEnvironmentalStart, FogEnvironmentalEnd,
            FogRenderDistanceStart, FogRenderDistanceEnd);
    // The game's block clouds are no ground.
    bool cloud = here.y > CLOUD_HEIGHT - 0.5 && here.y < CLOUD_HEIGHT + 5.0;
    if (keep < 0.01 || cloud) {
        return;
    }
    vec3 look = here / dist;
    vec3 n = facing(at, size, here);
    float close = 0.02 + dist * 0.0015;
    bool known = all(lessThan(abs(here), REACH));
    ivec4 inside = known ? block(ivec3(floor(here - n * close + CAMERA))) : ivec4(4, 14, 255, 0);
    ivec4 outside = known ? block(ivec3(floor(here + n * close + CAMERA))) : ivec4(0, 0, 0, 240);
    int matter = inside.r;
#ifdef FAR_WATER
    bool film = texelFetch(Sampler3, at, 0).r != depth;
    if (film && !known && n.y > 0.9) {
        matter = WATER;
    } else if (film && matter == 0) {
        // Smoke and sparks.
        return;
    }
#endif
    if (outside.r == WATER && matter != WATER && look.y < -0.02) {
        // Some settings draw water without noting how far away it is. Then this is the ground below it, and the way back
        // to the camera leads through the surface.
        vec3 from = here + CAMERA;
        float top = floor(from.y + n.y * close) + 0.89;
        vec3 over = from + look * (top - from.y) / look.y;
        for (int i = 0; i < 12 && block(ivec3(floor(over + vec3(0.0, 0.5, 0.0)))).r == WATER; i++) {
            top += 1.0;
            over = from + look * (top - from.y) / look.y;
        }
        here = over - CAMERA;
        dist = length(here);
        n = vec3(0.0, 1.0, 0.0);
        matter = WATER;
        outside = block(ivec3(floor(over + vec3(0.0, 0.5, 0.0))));
    }
    float smooth_ = float(inside.g) / 255.0;
    float open = float(outside.a >> 4) / 15.0;
    float lamp = float(outside.a & 15) / 15.0;
    if (matter == PLANT) {
        n = vec3(0.0, 1.0, 0.0);
        open = float(inside.a >> 4) / 15.0;
        lamp = float(inside.a & 15) / 15.0;
    }
    if (matter == LEAF) {
        // Leaves are full of holes, so the side of their block says which way they face.
        vec3 middle = fract(here + CAMERA) - 0.5;
        vec3 far = abs(middle);
        n = far.y >= max(far.x, far.z) ? vec3(0.0, sign(middle.y), 0.0) : far.x > far.z ? vec3(sign(middle.x), 0.0, 0.0)
                : vec3(0.0, 0.0, sign(middle.z));
        ivec4 beside = block(ivec3(floor(here + CAMERA + n * 0.6)));
        open = max(open, float(beside.a >> 4) / 15.0);
        lamp = max(lamp, float(beside.a & 15) / 15.0);
    }
    float edge = known ? smoothstep(1.0, 0.86, max(max(abs(here.x) / REACH.x, abs(here.z) / REACH.z), abs(here.y) / REACH.y)) : 0.0;

    // Shadows of blocks. The sun stands a little to the side, or there would be none at noon.
    vec3 sun = normalize(SUN + vec3(0.0, 0.0, 0.28));
    float towards = dot(n, sun);
    float lit = smoothstep(0.0, 0.25, towards);
    if (lit > 0.0 && edge > 0.0 && open > 0.1 && DAY > 0.0) {
        vec3 from = here + n * (close + 0.01) + CAMERA;
        vec3 a = normalize(cross(sun, vec3(0.0, 1.0, 0.01))) * 0.018;
        vec3 b = cross(sun, a);
        float beams = sunbeam(from, normalize(sun + a)) + sunbeam(from, normalize(sun - a)) + sunbeam(from, normalize(sun + b))
                + sunbeam(from, normalize(sun - b));
        lit *= mix(1.0, beams * 0.25, edge);
    }
    if (matter == LEAF || matter == PLANT) {
        // Light shines through leaves.
        lit = mix(0.45, 1.0, lit);
    }
    float outdoors = smoothstep(0.1, 0.65, open);
    vec3 shade = mix(vec3(0.36, 0.42, 0.56), vec3(1.16, 1.10, 0.98), lit);
    float much = DAY * SHADOWS * outdoors * (1.0 - 0.8 * lamp * lamp) * keep * (matter == WATER ? 0.5 : 1.0);
    if (matter == 0) {
        // Players and animals already come with a dark side of their own.
        much *= 0.3;
    }
    shade = mix(vec3(1.0), shade, much);
    // Sunlight may make bright things brighter, but whatever is dark stays as it is.
    vec3 color = seen * mix(min(shade, vec3(1.0)), shade, smoothstep(0.25, 0.45, bright(seen)));

    // How much of a mirror it is.
    vec3 m = n;
    float mirror = 0.0;
    float strength = REFLECTIONS;
    vec2 ground = (here + CAMERA).xz;
    float flat_ = max(0.0, n.y);
    bool glassy = false;
    if (matter == WATER) {
        m = n.y > 0.9 ? ripples(ground, dist) : n;
    }
    float straight = clamp(-dot(look, m), 0.0, 1.0);
    float grazing = 1.0 - straight;
    if (matter == WATER) {
        mirror = 0.05 + 0.95 * pow(grazing, 4.0);
    } else if (matter == GLASS) {
        mirror = smooth_ * (0.10 + 0.90 * pow(grazing, 3.0));
    } else if (matter == METAL) {
        mirror = smooth_ * (0.55 + 0.35 * pow(grazing, 3.0));
    } else if (matter != PLANT && matter != LEAF && matter != 0) {
        mirror = smooth_ * (0.12 + 0.88 * pow(grazing, 3.5));
        // Rain leaves everything under the open sky wet, with puddles where the ground is lowest.
        float wet = WET * step(0.95, open) * flat_;
        if (wet > 0.0) {
            float puddle = smoothstep(0.46, 0.62, 0.65 * blotches(ground * 0.25, 32.0) + 0.35 * blotches(ground, 128.0));
            mirror = max(mirror, wet * mix(0.25, 1.0, puddle) * (0.10 + 0.90 * pow(grazing, 2.5)));
            color *= 1.0 - wet * mix(0.22, 0.40, puddle);
        }
    }
    mirror *= strength;
    if (matter != PLANT && matter != LEAF && matter != 0 && matter != WATER && flat_ > 0.9) {
        // The glass over the ground: clear when you look down on it, a mirror further away.
        mirror = max(mirror, GROUND * (0.16 + 0.84 * pow(grazing, 2.0)));
        glassy = true;
    }
    mirror = clamp(mirror * keep, 0.0, 0.96);
    vec3 way = reflect(look, m);
    way.y = n.y > 0.9 ? max(way.y, 0.01) : way.y;
    if (mirror > 0.01) {
        vec4 met = mirrored(here + n * close, way, dist, ProjMat * ModelViewMat);
        // In a closed room there is no sky to mirror, only more of the same.
        vec3 other = mix(seen * 0.5, heaven(way), smoothstep(0.3, 0.9, open));
        vec3 picture = mix(other, met.rgb, met.a);
        if (glassy) {
            // Polished ground swallows some light. Without that a bright sky looks like fog on it.
            picture = mix(picture, picture * picture, 0.45);
        }
        if (matter == METAL && flat_ < 0.9 || matter == METAL && GROUND < 0.05) {
            vec3 own = seen / max(0.05, max(seen.r, max(seen.g, seen.b)));
            color = mix(color, picture * own * 1.1, mirror);
        } else {
            color = mix(color, picture, mirror);
        }
    }

    // The sun itself on whatever is smooth, and a soft shine on the rest.
    if (matter != PLANT && matter != LEAF && SHINE > 0.0) {
        vec3 to = normalize(SUN);
        float polish = matter == WATER ? 1.0 : max(smooth_, max(GROUND, WET * step(0.95, open)) * step(0.9, flat_));
        float sharp = pow(max(0.0, dot(way, to)), mix(12.0, 420.0, polish)) * mix(0.10, 1.6, polish);
        color += SUNLIGHT * sharp * SHINE * lit * outdoors * keep;
    }
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
