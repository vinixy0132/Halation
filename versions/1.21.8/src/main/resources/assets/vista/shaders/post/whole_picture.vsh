#version 150

// The game's own shader for this lists the sizes of two pictures only, and looks with more of them then do not go with it.
in vec3 Position;

out vec2 texCoord;

void main() {
    texCoord = Position.xy;
    gl_Position = vec4(texCoord * 2.0 - 1.0, 0.0, 1.0);
}
