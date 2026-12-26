#version 330
#extension GL_ARB_separate_shader_objects : require

// The world as polished steel shows it.
uniform sampler2D Sampler0;

layout(location = 0) flat in vec4 body;

layout(location = 0) out vec4 fragColor;

// As in GlossPass.java.
const float SIZE = 160.0;

// Nobody sees themselves in their own helmet, so what lies to both sides of the player closes the gap.
vec3 world(vec2 at) {
    if (at.x <= body.x || at.x >= body.z || at.y <= body.y || at.y >= body.w) {
        return texture(Sampler0, at).rgb;
    }
    float left = clamp(body.x, 0.001, 1.0) * (body.z - at.x);
    float right = clamp(1.0 - body.z, 0.001, 1.0) * (at.x - body.x);
    // Turned over, because the last column of each side would make stripes.
    float beside = max(0.0, 2.0 * body.x - at.x);
    float beyond = min(1.0, 2.0 * body.z - at.x);
    return mix(texture(Sampler0, vec2(beside, at.y)).rgb, texture(Sampler0, vec2(beyond, at.y)).rgb, right / (left + right));
}

// Worn things are small and far from the eye, so they need a softer picture than a blade in the hand.
void main() {
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 25; i++) {
        vec2 step = (vec2(i % 5, i / 5) - 2.0) * 1.2;
        sum += world((gl_FragCoord.xy + step) / SIZE);
    }
    fragColor = vec4(sum / 25.0, 1.0);
}
