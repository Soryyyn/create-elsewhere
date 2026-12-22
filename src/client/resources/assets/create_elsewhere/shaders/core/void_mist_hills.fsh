#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <create_elsewhere:mist.glsl>

layout(location = 0) out vec4 fragColor;

const float TURN = 6.2831853;

// slow waves that bend each other, from 0 to 1: no grid, no pattern that shows
float swell(vec2 p, float seed) {
    // whole turns a day, so it doesn't jump when the time starts over
    float time = TURN * GameTime;
    p = p / 19.0 + seed;
    float sum = 0.0, weight = 0.5;
    for (int i = 0; i < 4; i++) {
        p = mat2(0.8, 0.6, -0.6, 0.8) * p;
        p += 0.7 * sin(p.yx * 1.1 + seed + time * float(14 + 9 * i));
        sum += weight * (0.5 + 0.5 * sin(p.x) * cos(p.y + 1.3));
        p *= 1.9;
        weight *= 0.5;
    }
    return clamp((sum / 0.9375 - 0.5) * 1.5 + 0.5, 0.0, 1.0);
}

void main() {
    vec2 ground = hillsCorner(mistEye()) + gl_FragCoord.xy;
    fragColor = vec4(swell(ground, 1.7), swell(ground, 4.1), 0.0, 1.0);
}
