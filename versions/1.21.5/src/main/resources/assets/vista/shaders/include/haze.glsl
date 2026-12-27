#version 150

// Where the fog of the land begins and ends, where the fog of the sky ends, and the shape: 0 is round, 1 a cylinder.
uniform vec4 VistaFog;
uniform vec4 VistaFogColor;

#define FogColor VistaFogColor
#define FogRenderDistanceStart VistaFog.x
#define FogRenderDistanceEnd VistaFog.y
#define FogSkyEnd VistaFog.z
// There is only one fog at a time in this version of the game.
#define FogEnvironmentalStart 1.0e9
#define FogEnvironmentalEnd 2.0e9

float linear_fog_value(float dist, float start, float end) {
    if (dist <= start) {
        return 0.0;
    }
    return dist < end ? smoothstep(start, end, dist) : 1.0;
}

float fog_cylindrical_distance(vec3 at) {
    return VistaFog.w < 0.5 ? length(at) : max(length(at.xz), abs(at.y));
}

float total_fog_value(float round, float cylinder, float nearStart, float nearEnd, float start, float end) {
    return max(linear_fog_value(round, nearStart, nearEnd), linear_fog_value(cylinder, start, end));
}
