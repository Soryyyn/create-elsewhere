#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>
#include <create_elsewhere:stars.glsl>

layout(location = 0) in vec3 fromCamera;
// red: its radius, in 16 blocks; green: how far it turned; blue: over a half for a cogwheel, else a hole
layout(location = 1) in vec4 extra;
// from its middle, in blocks
layout(location = 2) in vec2 onFace;
layout(location = 3) flat in vec3 facing;

layout(location = 0) out vec4 fragColor;

const vec3 CYAN = vec3(0.275, 0.886, 0.961), PINK = vec3(0.969, 0.451, 0.859), VIOLET = vec3(0.549, 0.302, 0.941);

// how far in from the hole's ragged rim, in blocks
float inside(vec2 at, float radius) {
    float angle = atan(at.y, at.x) / TURN + 0.5;
    int part = int(floor(angle * 40.0));
    float jag = random(ivec3(part, 1, beat(14.0))) * 0.5 + random(ivec3(part / 4, 2, beat(40.0))) * 0.8;
    return radius - jag - length(at);
}

// on the lines of a cogwheel with 12 teeth
bool onCog(vec2 at, float radius, float turned, float thick) {
    float far = length(at), angle = atan(at.y, at.x) + turned;
    float tooth = cos(angle * 12.0);
    float rim = radius * (tooth > 0.15 ? 1.0 : 0.87);
    bool line = abs(far - rim) < thick || abs(tooth - 0.15) < 0.5 * thick && far > radius * 0.87 && far < radius;
    bool spoke = far > radius * 0.24 && far < radius * 0.66 && abs(sin(angle * 2.0)) * far < thick * 1.6;
    return line || spoke || abs(far - radius * 0.66) < thick || abs(far - radius * 0.24) < thick;
}

void main() {
    float radius = extra.r * 16.0;
    vec3 colour;
    if (extra.b > 0.5) {
        ivec2 pixel = ivec2(floor(onFace * 8.0));
        vec2 at = (vec2(pixel) + 0.5) / 8.0;
        float turned = extra.g * TURN / 12.0;
        bool middle = onCog(at, radius, turned, 0.09);
        bool ahead = onCog(at, radius, turned + 0.02, 0.06), behind = onCog(at, radius, turned - 0.02, 0.06);
        float r = random(ivec3(pixel, beat(9.0)));
        if (!(middle || ahead || behind) || r > 0.62)
            discard;
        colour = middle ? mix(VIOLET, vec3(0.9, 0.95, 1.0), r) : ahead ? CYAN * 0.8 : PINK * 0.8;
    } else {
        ivec2 pixel = ivec2(floor(onFace * 4.0));
        vec2 at = (vec2(pixel) + 0.5) / 4.0;
        float in0 = inside(at, radius);
        if (in0 > 0.0) {
            colour = in0 < 0.25 ? vec3(0.9, 1.0, 1.0) : in0 < 0.55 ? CYAN : window(fromCamera, facing);
        } else if (inside(at + vec2(0.35, 0.0), radius) > 0.0) {
            colour = PINK;
        } else {
            // pieces that came off the rim
            ivec2 piece = cellOf(pixel, 2);
            if (in0 < -1.8 || random(ivec3(piece, beat(14.0))) > 0.16 * (1.8 + in0))
                discard;
            colour = random(ivec3(piece, 9)) < 0.6 ? CYAN : VIOLET;
        }
    }
    fragColor = apply_fog(vec4(colour, 1.0), fog_spherical_distance(fromCamera), fog_cylindrical_distance(fromCamera),
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
