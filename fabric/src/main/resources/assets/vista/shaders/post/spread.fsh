#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform SpreadConfig {
    vec2 Direction;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// One direction of a soft round blur.
void main() {
    vec2 step = Direction / OutSize;
    if (InSize == OutSize) {
        // The same blur as below. A sample between two pixels reads both of them at once.
        vec3 near = texture(InSampler, texCoord).rgb;
        near += 1.6826 * (texture(InSampler, texCoord + step * 1.4466).rgb + texture(InSampler, texCoord - step * 1.4466).rgb);
        near += 0.8447 * (texture(InSampler, texCoord + step * 3.3775).rgb + texture(InSampler, texCoord - step * 3.3775).rgb);
        near += 0.2441 * (texture(InSampler, texCoord + step * 5.3130).rgb + texture(InSampler, texCoord - step * 5.3130).rgb);
        fragColor = vec4(near / 6.5428, 1.0);
        return;
    }
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (int i = -6; i <= 6; i++) {
        float weight = exp(-float(i * i) / 14.0);
        sum += texture(InSampler, texCoord + step * float(i)).rgb * weight;
        total += weight;
    }
    fragColor = vec4(sum / total, 1.0);
}
