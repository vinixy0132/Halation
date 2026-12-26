#version 330
#extension GL_ARB_separate_shader_objects : require

// The finished world.
uniform sampler2D Sampler0;

layout(location = 0) out vec4 fragColor;

// As in GlossPass.java.
const float SIZE = 512.0;

// A small, slightly soft copy: polished steel is never as sharp as a mirror, and thin edges would flicker otherwise.
void main() {
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 16; i++) {
        vec2 step = (vec2(i % 4, i / 4) - 1.5) * 0.375;
        sum += texture(Sampler0, (gl_FragCoord.xy + step) / SIZE).rgb;
    }
    // Brighter and with more contrast than the world itself, or steel would look like tinted glass.
    vec3 color = min(sum / 16.0 * 1.3, 1.0);
    fragColor = vec4(mix(color, color * color * (3.0 - 2.0 * color), 0.5), 1.0);
}
