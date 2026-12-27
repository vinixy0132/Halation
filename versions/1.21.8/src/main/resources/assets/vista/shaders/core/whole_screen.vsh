#version 150

out vec2 texCoord;

// The corners (0, 0), (2, 0) and (0, 2) of a triangle that is larger than the screen.
void main() {
    texCoord = vec2(gl_VertexID == 1 ? 2.0 : 0.0, gl_VertexID == 2 ? 2.0 : 0.0);
    gl_Position = vec4(texCoord * 2.0 - 1.0, 0.0, 1.0);
}
