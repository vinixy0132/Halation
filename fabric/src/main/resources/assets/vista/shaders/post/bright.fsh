#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// Keeps only what is bright, in a much smaller picture. Every pixel counts, so that thin bright lines do not flicker:
// each sample lies between four of them, and large screens get more samples.
void main() {
    vec2 cell = 1.0 / OutSize;
    vec3 sum = vec3(0.0);
    int count = InSize.x > OutSize.x * 4.5 ? 4 : 2;
    for (int x = 0; x < count; x++) {
        for (int y = 0; y < count; y++) {
            vec3 color = texture(InSampler, texCoord + ((vec2(x, y) + 0.5) / float(count) - 0.5) * cell).rgb;
            float light = dot(color, vec3(0.2126, 0.7152, 0.0722));
            sum += color * smoothstep(0.55, 0.95, light);
        }
    }
    fragColor = vec4(sum / float(count * count), 1.0);
}
