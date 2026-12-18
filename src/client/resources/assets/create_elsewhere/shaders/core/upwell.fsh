#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>
#include <create_elsewhere:stars.glsl>

layout(location = 0) in vec3 fromCamera;
// how far it goes up in red, in 64 blocks
layout(location = 1) in vec4 extra;
// across from the middle and up from the Upwell, in blocks
layout(location = 2) in vec2 onFace;
layout(location = 3) flat in vec3 facing;

layout(location = 0) out vec4 fragColor;

const int STRANDS = 6;
const float PIXELS = 8.0;

vec3 strandColour(int i) {
    if (i == 0) return vec3(0.275, 0.886, 0.961);
    if (i == 1) return vec3(0.145, 0.478, 0.949);
    if (i == 2) return vec3(0.549, 0.302, 0.941);
    if (i == 3) return vec3(0.969, 0.451, 0.859);
    if (i == 4) return vec3(0.608, 0.878, 0.290);
    return vec3(0.506, 0.969, 0.690);
}

void main() {
    ivec2 pixel = ivec2(floor(onFace * PIXELS));
    vec2 at = (vec2(pixel) + 0.5) / PIXELS;
    float high = extra.r * 64.0, left = high - at.y;
    float time = GameTime * TURN;
    // wide where it leaves the stone, then a tight braid, loose again at its end
    float swing = 0.42 + 0.75 * exp(-at.y * 0.55) + 0.55 * exp(-max(left, 0.0) * 0.28);

    vec3 colour = vec3(0.0);
    float nearest = -9.0;
    for (int i = 0; i < STRANDS; i++) {
        float own = float(i) / float(STRANDS);
        float turn = at.y * (0.55 + 0.13 * float(i % 3)) - time * (420.0 + 60.0 * float(i % 4)) + own * TURN;
        float across = swing * sin(turn) + 0.12 * sin(at.y * 1.9 + time * 300.0 + own * 11.0);
        float near = cos(turn);
        float wide = 0.11 + 0.07 * near;
        if (abs(at.x - across) < wide && near > nearest) {
            nearest = near;
            // light runs up it in pieces
            float run = fract(at.y * 0.35 - GameTime * 900.0 + own * 3.0);
            colour = strandColour(i) * (near > 0.0 ? 1.0 : 0.55) * (run < 0.12 ? 1.0 : 0.78);
            if (run < 0.06)
                colour = mix(colour, vec3(1.0), 0.6);
        }
    }
    float core = 0.1 + 0.05 * sin(at.y * 3.0 - time * 900.0);
    if (nearest < 0.35 && abs(at.x) < core) {
        colour = vec3(0.93, 1.0, 0.97);
        nearest = 0.35;
    }
    // loose pixels round it, and it falls apart into them at its end
    float r = random(ivec3(pixel.x, pixel.y - beat(1.5), 3));
    if (nearest < -1.0) {
        if (r > 0.012 || abs(at.x) > swing + 0.5)
            discard;
        colour = streak(r * 80.0);
    }
    if (left < 6.0 && random(ivec3(pixel.x, pixel.y - beat(2.0), 5)) > left / 6.0)
        discard;
    fragColor = apply_fog(vec4(colour, 1.0), fog_spherical_distance(fromCamera), fog_cylindrical_distance(fromCamera),
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
