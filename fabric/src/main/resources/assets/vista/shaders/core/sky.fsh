#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>

// The dome reads clouds from this, everything else reads pictures of stars and moons.
uniform sampler2D Sampler0;

layout(location = 0) in vec3 direction;
layout(location = 1) in vec2 texCoord0;
layout(location = 2) in vec4 vertexColor;
layout(location = 3) flat in float quad;

layout(location = 0) out vec4 fragColor;

// SkyPainter packs what it knows about the sky into the unused texture matrix.
#define TIME TextureMat[0].x
#define COVER TextureMat[0].y
#define THICK TextureMat[0].z
#define BODY_LEVEL TextureMat[0].w
#define CLOUD_LIGHT TextureMat[1].rgb
#define STARS TextureMat[1].w
#define CLOUD_SHADE TextureMat[2].rgb
#define GLOW TextureMat[3].rgb
#define TO_BODY ModelOffset

#ifdef DOME
float cloud(vec2 at) {
    vec3 far = texture(Sampler0, at * vec2(0.11, 0.055) + TIME * vec2(0.0011, 0.0002)).rgb;
    vec3 near = texture(Sampler0, at * vec2(0.17, 0.13) + TIME * vec2(0.0017, -0.0003)).rgb;
    float shape = mix(far.r, near.g, 0.45) + (near.b - 0.5) * 0.09;
    return smoothstep(0.62 - COVER * 0.28, 0.80 - COVER * 0.20, shape);
}
#endif

void main() {
    vec3 look = normalize(direction);
    // As far as the game's own flat sky would be in this direction, so that water and heavy fog hide both alike.
    float haze = THICK * clamp(16.0 / max(look.y, 0.001) / FogSkyEnd, 0.0, 1.0);
#ifdef DOME
    vec4 color = vec4(vertexColor.rgb, 1.0);
    float near = max(dot(look, TO_BODY), 0.0);
    vec3 glow = GLOW * (0.32 * pow(near, 5.0) + 0.5 * pow(near, 40.0));
    color.rgb += glow * (1.0 - color.rgb);
    if (look.y > 0.0) {
        vec2 at = look.xz / (look.y + 0.14);
        float body = cloud(at);
        // Edges that point to the light shine, the side behind them stays in shade.
        float lit = clamp(0.5 + 1.6 * (body - cloud(at + TO_BODY.xz * 0.22)) + 0.55 * pow(near, 6.0), 0.0, 1.0);
        vec3 tone = mix(CLOUD_SHADE, CLOUD_LIGHT, lit);
        color.rgb = mix(color.rgb, tone, body * 0.72 * smoothstep(0.035, 0.24, look.y));
    }
    color.rgb *= ColorModulator.rgb;
    // The very edge always takes the fog's colour, whatever changed it.
    color.rgb = mix(FogColor.rgb, color.rgb, smoothstep(-0.01, 0.075, look.y) * (1.0 - haze));
    // Seen from above, the haze thins out towards the ground and shows a dim reflection of the sky.
    float down = smoothstep(0.0, 0.5, -look.y) * (1.0 - THICK);
    color.rgb = mix(color.rgb, CLOUD_SHADE * ColorModulator.rgb, 0.6 * down);
    // Less than one step of brightness, against bands in the gradient.
    color.rgb += (fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5) / 255.0;
#else
    bool plain = distance(texCoord0, vec2(PLAIN_U, PLAIN_V)) < 0.002;
    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
#ifdef LIGHTS
    if (plain) {
        // The aurora: waves of light wander along the curtain.
        float along = atan(direction.z, direction.x);
        color.a *= 0.62 + 0.38 * sin(along * 5.0 + TIME * 0.21) * sin(along * 11.0 - TIME * 0.34)
                + 0.12 * sin(along * 90.0 + TIME * 1.7);
    } else if (texCoord0.x > STAR_U && texCoord0.y > STAR_V) {
        color.a *= 0.72 + 0.28 * sin(TIME * (0.8 + 2.4 * quad) + quad * 60.0);
    }
    color.a *= STARS;
#else
    color.rgb *= plain ? ColorModulator.rgb : vec3(BODY_LEVEL);
    if (!plain) {
        color.a *= 1.0 - 0.8 * smoothstep(0.75, 1.25, COVER);
    }
#endif
    color.a *= 1.0 - haze;
#endif
    fragColor = vec4(color.rgb, color.a * ColorModulator.a);
}
