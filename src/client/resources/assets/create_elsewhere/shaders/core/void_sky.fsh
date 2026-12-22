#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:globals.glsl>
#include <minecraft:fog.glsl>
#include <create_elsewhere:stars.glsl>

layout(location = 0) in vec3 towards;

layout(location = 0) out vec4 fragColor;

vec3 byDepth(vec3 shallows, vec3 dark, vec3 deep) {
    return mix(mix(shallows, dark, ColorModulator.g), deep, ColorModulator.b);
}

const float HOLE = 0.11;

// how far it is from the middle of the whirl that lies under everything
float fromHole(vec3 dir, float size) {
    return acos(clamp(-dir.y, -1.0, 1.0)) / (0.25 * TURN) / size;
}

// how bright the whirl is there, and which of its two arms that is (0 to 1)
vec2 whirl(vec3 dir, float far) {
    float twist = atan(dir.z, dir.x) + 2.6 * log(max(far, HOLE)) - TURN * GameTime * 5.0;
    vec2 at = vec2(cos(twist), sin(twist));
    float strands = 0.5 * smoothNoise(at * (1.6 + far * 1.5) + 20.0, 70) + 0.3 * smoothNoise(at * (4.0 + far * 4.0) + 50.0, 71)
        + 0.2 * smoothNoise(at * (9.0 + far * 9.0) + 90.0, 72);
    float arms = 0.5 + 0.5 * cos(2.0 * twist);
    float light = (0.2 + 0.8 * arms) * smoothstep(0.30, 0.74, strands) * exp(-1.7 * far) * 1.25;
    return vec2(light * (1.0 - smoothstep(0.6, 1.25, far)), 0.5 + 0.5 * cos(twist));
}

// how much of the sky the fog hides: most of it round the horizon, and all of it in the Lightless and in the mist
float haze(float up) {
    float round = ColorModulator.r * mix(0.85, 0.4, ColorModulator.b) * (1.0 - smoothstep(0.0, 0.6, abs(up)));
    float dark = ColorModulator.g * (1.0 - ColorModulator.b);
    return dark > 0.99 ? 1.0 : max(max(round, dark), ColorModulator.a);
}

void main() {
    ivec2 pixel;
    int side;
    vec3 dir = onPixels(towards, pixel, side);
    float shallow = ColorModulator.r, deep = ColorModulator.b;

    // -1 straight down, 1 straight up: the void rises round the eye on the way down
    float up = asin(clamp(dir.y, -1.0, 1.0)) / (0.25 * TURN);
    float share = clamp((mix(-0.55, 1.6, shallow) - up) * 1.9, 0.0, 1.0);
    share = max(share, ColorModulator.a);
    if (share <= 0.0)
        discard;

    vec3 own = byDepth(vec3(0.545, 0.863, 0.969), vec3(0.953, 0.755, 0.600), vec3(1.000, 0.690, 0.627));
    vec3 base = byDepth(vec3(0.034, 0.033, 0.086), vec3(0.030, 0.021, 0.062), vec3(0.023, 0.016, 0.040));
    vec3 first = byDepth(vec3(0.165, 0.431, 0.580), vec3(0.340, 0.230, 0.600), vec3(0.659, 0.078, 0.180));
    vec3 other = byDepth(vec3(0.227, 0.290, 0.541), vec3(0.612, 0.243, 0.153), vec3(0.227, 0.086, 0.565));
    // the colours of the weather above, in the Event Horizon
    first = mix(first, TextureMat[0].rgb, TextureMat[3].w * deep);
    other = mix(other, TextureMat[1].rgb, TextureMat[3].w * deep);

    float far = fromHole(dir, mix(0.55, 1.15, shallow) + 0.5 * deep);
    if (far < HOLE) {
        fragColor = vec4(FogColor.rgb * haze(up), share);
        return;
    }
    vec3 wide = dir * 2.6;
    float cloud = 0.62 * smoothNoise(wide.xy + wide.z * 1.7 + 30.0, 60) + 0.38 * smoothNoise(wide.zy * 2.7 - wide.x * 1.3 + 30.0, 61);
    vec2 arm = whirl(dir, far);
    vec3 hue = mix(other, first, smoothstep(0.35, 0.65, arm.y));
    float light = arm.x + 0.26 * smoothstep(0.5, 0.85, cloud) * shallow;
    vec3 colour = base + hue * clamp(light, 0.0, 1.3);

    // the light that bends round the hole
    float rim = (far - HOLE) / HOLE;
    float ring = exp(-rim * 9.0) + 0.45 * exp(-rim * 2.2);
    colour = mix(colour, mix(own, vec3(1.0), smoothstep(0.75, 1.1, ring) * 0.7), clamp(ring, 0.0, 1.0));

    vec4 small = stars(pixel, 40 + side, 16, 0.05 + 0.40 * smoothstep(0.45, 0.8, cloud) + 0.35 * arm.x, own);
    colour = mix(colour, small.rgb * 0.75, small.a);
    vec4 big = stars(cellOf(pixel, 2), 50 + side, 34, 0.09, own);
    colour = mix(colour, big.rgb, big.a * step(HOLE * 1.6, far));

    vec4 drop = falling(atan(dir.z, dir.x) / TURN + 0.5, up, 640.0, 80, own);
    if (abs(up) < 0.7)
        colour = mix(colour, drop.rgb, drop.a * shallow);

    fragColor = vec4(mix(colour, FogColor.rgb, haze(up)), share);
}
