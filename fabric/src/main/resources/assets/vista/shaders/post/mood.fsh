#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
uniform sampler2D NearSampler;
uniform sampler2D WideSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
    vec2 NearSize;
    vec2 WideSize;
};

// Single numbers first: Minecraft 1.21.11 and 26.3 disagree on where a number after a vec3 goes.
layout(std140) uniform MoodConfig {
    float Contrast;
    float Saturation;
    float KeepRed;
    vec3 Shadows;
    vec3 Highlights;
    vec3 Glow;
    vec3 Corners;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

float light(vec3 color) {
    return dot(color, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    vec3 before = texture(InSampler, texCoord).rgb;
    float bright = light(before);

    // Contrast around the middle grey of ordinary land, so that meadows stay as light as they are.
    vec3 color = before + (before - 0.3) * before * (1.0 - before) * 3.0 * Contrast;
    float red = KeepRed * smoothstep(0.08, 0.35, color.r - max(color.g, color.b));
    color = mix(vec3(light(color)), color, mix(Saturation, 1.0, red));
    float level = light(color);
    color *= mix(Shadows, vec3(1.0), smoothstep(0.0, 0.6, level));
    color *= mix(vec3(1.0), Highlights, smoothstep(0.35, 0.95, level));

    vec3 shine = texture(NearSampler, texCoord).rgb * 0.45 + texture(WideSampler, texCoord).rgb * 0.75;
    color += shine * Glow * (1.0 - clamp(color, 0.0, 1.0)) * smoothstep(0.15, 0.5, bright);

    float corner = length((texCoord - 0.5) * vec2(1.0, 0.85));
    color *= mix(vec3(1.0), Corners, smoothstep(0.34, 0.72, corner));

    // Whatever was dark stays at least as dark, in every part of its colour.
    color = mix(min(color, before), color, smoothstep(0.25, 0.45, bright));
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
