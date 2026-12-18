#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>
#include <create_elsewhere:stars.glsl>

layout(location = 0) in vec3 fromCamera;
// 1 for each side of the face where the window ends: left, right, bottom, top
layout(location = 1) in vec4 ends;
layout(location = 2) in vec2 onFace;
layout(location = 3) flat in vec3 facing;

layout(location = 0) out vec4 fragColor;

const vec3 CYAN = vec3(0.275, 0.886, 0.961), RED = vec3(1.0, 0.29, 0.416), YELLOW = vec3(1.0, 0.847, 0.369);

// a line of a pixel along a side, some of its pixels moved inward for a moment
void edge(inout vec3 colour, float end, int from, int along, int seed, vec3 line) {
    if (end < 0.5)
        return;
    float r = random(ivec3(along, seed, beat(4.0)));
    int moved = r < 0.05 ? 1 + int(r * 60.0) : 0;
    if (from == moved)
        colour = moved > 0 ? YELLOW : line;
    else if (from == moved + 1 && random(ivec3(along, seed, 7)) < 0.3)
        colour = mix(colour, line, 0.45);
}

void main() {
    vec3 colour = window(fromCamera, facing);
    ivec2 pixel = clamp(ivec2(floor(onFace * 16.0)), ivec2(0), ivec2(15));
    vec3 world = vec3(CameraBlockPos & ivec3(1023)) - CameraOffset + fromCamera;
    ivec2 place = ivec2(floor(onPlane(world, facing) * 16.0));
    edge(colour, ends.r, pixel.x, place.y, 1, CYAN);
    edge(colour, ends.a, 15 - pixel.y, place.x, 2, CYAN);
    edge(colour, ends.g, 15 - pixel.x, place.y, 3, RED);
    edge(colour, ends.b, pixel.y, place.x, 4, RED);
    fragColor = apply_fog(vec4(colour, 1.0), fog_spherical_distance(fromCamera), fog_cylindrical_distance(fromCamera),
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
