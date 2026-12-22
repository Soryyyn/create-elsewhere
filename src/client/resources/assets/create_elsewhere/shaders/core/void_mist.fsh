#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>
#include <minecraft:projection.glsl>
#include <create_elsewhere:mist.glsl>

uniform sampler2D InSampler;
uniform sampler2D HillsSampler;

layout(location = 0) in vec4 at;
layout(location = 1) flat in vec4 further;

layout(location = 0) out vec4 fragColor;

const int STEPS = 16;
// how far the mist reaches over and under the middle of a bank
const float OVER = 24.0, UNDER = 20.0;

// looks of a bank: lit from above on its hills, black inside, and what light comes through seen from below
struct Bank {
    float y;
    vec3 hills;
    vec3 inside;
    vec3 thin;
    vec3 thick;
};

const Bank FEET = Bank(FEET_Y, vec3(0.170, 0.148, 0.215), vec3(0.030, 0.027, 0.050), vec3(0.200, 0.345, 0.498), vec3(0.043, 0.110, 0.180));
const Bank LIGHTLESS = Bank(LIGHTLESS_Y, vec3(0.045, 0.104, 0.185), vec3(0.008, 0.018, 0.032), vec3(0.105, 0.070, 0.180), vec3(0.028, 0.017, 0.050));
const Bank HORIZON = Bank(HORIZON_Y, vec3(0.056, 0.034, 0.090), vec3(0.011, 0.007, 0.017), vec3(0.304, 0.043, 0.144), vec3(0.077, 0.012, 0.046));

float bubble(vec3 p) {
    return ColorModulator.g < 0.0 ? 1.0 : smoothstep(ColorModulator.g, ColorModulator.g + 1.5, length(p - ModelOffset));
}

// how high the mist stands here: over the middle of its bank, and how deep it hangs under it
vec2 hills(vec2 fromCorner) {
    return textureLod(HillsSampler, fromCorner / HILLS, 0.0).rg;
}

// adds what lies in this bank between the eye and the scene. Light holds the colour so far, and how much still comes through.
void through(Bank bank, vec3 dir, float scene, vec3 eye, vec2 corner, float grain, inout vec4 light, inout float opaque) {
    float steep = abs(dir.y) < 0.0001 ? 0.0001 : dir.y;
    float a = (bank.y + OVER - eye.y) / steep, b = (bank.y - UNDER - eye.y) / steep;
    float from = max(min(a, b), 0.0), far = 2.6 * FogRenderDistanceEnd;
    float to = min(min(max(a, b), scene), far);
    if (to <= from)
        return;
    // the light of what is above comes through, but nothing shines up from below
    float shining = smoothstep(-0.35, 0.25, dir.y);
    vec4 without = light;
    float before = 0.0;
    for (int i = 0; i <= STEPS && light.a > 0.004; i++) {
        // each pixel starts elsewhere, or the steps would show as stripes
        float share = min((float(i) + grain) / float(STEPS), 1.0), end = (to - from) * share * share;
        float t = from + 0.5 * (before + end), along = end - before;
        before = end;
        vec3 p = dir * t;
        float y = eye.y + p.y - bank.y;
        // far hills are smaller than a step, and would flicker
        float detail = 1.0 - smoothstep(60.0, 230.0, t);
        bool under = y < 0.0;
        vec2 ground = corner + p.xz;
        if (under)
            ground += y * 0.5;
        float hill = 0.5;
        if (detail > 0.0) {
            vec2 both = hills(ground);
            hill = mix(0.5, under ? both.g : both.r, detail);
        }
        float reach = mix(8.0, y < 0.0 ? UNDER : OVER, hill), out01 = abs(y) / reach;
        if (out01 >= 1.0)
            continue;
        // thinner where it is higher, so that nothing shows through its valleys
        float density = mix(0.55, 4.9 / (1.0 + 0.6 * reach), smoothstep(0.0, 4.0, abs(y))) * (1.0 - smoothstep(0.2, 1.0, out01)) * bubble(p);
        float gone = light.a * (1.0 - exp(-density * along));
        if (gone < 0.0005)
            continue;
        float slope = 0.0;
        if (gone > 0.015 && detail > 0.0) {
            vec2 both = hills(ground + vec2(5.0, 3.0));
            slope = detail * (hill - (under ? both.g : both.r));
        }
        vec3 colour = y < 0.0 ? mix(bank.inside, mix(bank.thin, bank.thick, hill) * (1.0 + 1.2 * slope), shining * smoothstep(0.0, 8.0, -y))
            : mix(bank.inside, bank.hills, smoothstep(2.0, 21.0, y)) * (1.0 + 1.6 * slope);
        colour = mix(colour, FogColor.rgb, FogColor.a * linear_fog_value(t, FogEnvironmentalStart, FogEnvironmentalEnd));
        light.rgb += colour * gone;
        light.a -= gone;
        if (light.a < 0.06 && opaque < 0.0)
            opaque = t;
    }
    // far away it melts into the sky
    light = mix(light, without, smoothstep(0.45 * far, far, from));
}

void main() {
    bool fromZero = ColorModulator.r > 0.5;
    // a pixel of the mist covers several of the screen: it looks through one of them, not between them
    vec2 covers = ColorModulator.ba, middle = gl_FragCoord.xy * covers;
    ivec2 pixel = ivec2(middle);
    vec2 aside = (vec2(pixel) + 0.5 - middle) / covers;
    float depth = texelFetch(InSampler, pixel, 0).r;
    float some = max(depth, 0.00001);
    vec4 point = at + dFdx(at) * aside.x + dFdy(at) * aside.y + further * (fromZero ? some : some * 2.0 - 1.0);
    vec3 scene = point.xyz / point.w;
    vec3 dir = normalize(scene);
    float far = depth <= 0.0 ? 1000000.0 : length(scene);

    vec3 eye = mistEye();
    vec2 corner = eye.xz - hillsCorner(eye);

    float grain = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    vec4 light = vec4(0.0, 0.0, 0.0, 1.0);
    float opaque = -1.0;
    Bank feet = FEET;
    if (dir.y < 0.0) {
        through(feet, dir, far, eye, corner, grain, light, opaque);
        through(LIGHTLESS, dir, far, eye, corner, grain, light, opaque);
        through(HORIZON, dir, far, eye, corner, grain, light, opaque);
    } else {
        through(HORIZON, dir, far, eye, corner, grain, light, opaque);
        through(LIGHTLESS, dir, far, eye, corner, grain, light, opaque);
        through(feet, dir, far, eye, corner, grain, light, opaque);
    }
    fragColor = vec4(light.rgb, 1.0 - light.a);

    // where nobody sees through it any more
    gl_FragDepth = 0.0;
    if (opaque > 0.0) {
        vec4 wall = ProjMat * ModelViewMat * vec4(dir * opaque, 1.0);
        float there = wall.z / wall.w;
        gl_FragDepth = fromZero ? there : there * 0.5 + 0.5;
    }
}
