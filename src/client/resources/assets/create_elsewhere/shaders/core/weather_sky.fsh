#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:globals.glsl>
#include <minecraft:fog.glsl>
#include <create_elsewhere:stars.glsl>

// The sky of the End in its weather. ColorModulator: how much there is of a comet shower, a pressure wind and a black frost.
// ModelOffset: where the comets fall to, or where the wind blows to. TextureMat: how far over the sky the dark of a gust has come, and how far the light after it.

layout(location = 0) in vec3 towards;

layout(location = 0) out vec4 fragColor;

const vec3 BLUE = vec3(0.545, 0.863, 0.969), VIOLET = vec3(0.450, 0.300, 0.900);

vec4 over(vec4 below, vec3 colour, float share) {
    float all = share + below.a * (1.0 - share);
    return all <= 0.0 ? vec4(0.0) : vec4(mix(below.rgb, colour, share / all), all);
}

// all of them come from one place in the sky, and their light fans out from it
vec4 shower(vec3 dir) {
    vec3 from = -normalize(ModelOffset), side = normalize(cross(from, vec3(0.0, 0.0, 1.0))), back = cross(from, side);
    float off = acos(clamp(dot(dir, from), -1.0, 1.0)) / (0.25 * TURN);
    vec2 round = normalize(vec2(dot(dir, side), dot(dir, back)) + 1.0e-5);
    vec2 drift = 9.0 * vec2(cos(GameTime * TURN), sin(GameTime * TURN));
    float rays = 0.6 * smoothNoise(round * 5.0 + 20.0 + drift, 90) + 0.4 * smoothNoise(round * 17.0 + 60.0 - drift, 91);
    float cloud = smoothNoise(dir.xz * 5.0 + 30.0 + drift, 89) * 0.6 + smoothNoise(dir.xz * 13.0 + 70.0 - drift, 88) * 0.4;
    // the rays begin a way off from where the comets come from, so that they never run together into one point
    float light = smoothstep(0.34, 0.85, rays) * exp(-1.2 * off) * smoothstep(0.5, 1.05, off) * 1.4
        + smoothstep(0.2, 0.8, cloud) * exp(-5.0 * off * off) * 0.55;
    // all round that point the colour is one, or it too would run together there in wedges
    float shade = mix(0.5, smoothNoise(round * 3.0 + 90.0, 92), smoothstep(0.3, 0.9, off));
    vec3 hue = mix(VIOLET, BLUE, smoothstep(0.3, 0.7, shade) * 0.8 + 0.2 * exp(-4.0 * off));
    vec4 sky = over(vec4(0.0), vec3(0.018, 0.026, 0.062), 0.75);
    return over(sky, hue, 0.62 * clamp(light, 0.0, 1.0));
}

// long torn clouds that drift over the whole sky
vec4 storm(vec3 dir, float up) {
    vec2 way = normalize(ModelOffset.xz + 1.0e-5), flat_ = dir.xz / (abs(dir.y) + 0.16);
    float along = dot(flat_, way), across = dot(flat_, vec2(-way.y, way.x)), seconds = GameTime * 1200.0;
    float torn = 0.5 * smoothNoise(vec2(along * 0.55 - seconds * 0.22, across * 2.2) + 400.0, 94)
        + 0.32 * smoothNoise(vec2(along * 1.2 - seconds * 0.4, across * 6.0) + 400.0, 95)
        + 0.18 * smoothNoise(vec2(along * 2.6 - seconds * 0.7, across * 15.0) + 400.0, 96);
    float cloud = clamp(smoothstep(0.38, 0.78, torn), 0.0, 1.0);
    vec4 sky = over(vec4(0.0), mix(vec3(0.036, 0.032, 0.066), mix(vec3(0.200, 0.180, 0.330), vec3(0.330, 0.400, 0.470), smoothstep(0.45, 0.95, cloud)), cloud), 0.8 + 0.15 * cloud);
    // the lights go out from where a gust comes from, over the eye and away, and come back the same way
    float off = 0.5 + 0.5 * dot(dir, vec3(way.x, 0.0, way.y)) + 0.22 * (smoothNoise(dir.xz * 6.0 + 500.0 + 9.5 * vec2(cos(GameTime * TURN), sin(GameTime * TURN)), 97) - 0.5);
    float comes = smoothstep(0.0, 0.14, TextureMat[0][0] * 1.5 - 0.15 - off), goes = smoothstep(0.0, 0.14, TextureMat[0][1] * 1.5 - 0.15 - off);
    sky = over(sky, vec3(0.330, 0.400, 0.470), 0.55 * clamp(4.0 * comes * (1.0 - comes), 0.0, 1.0));
    sky = over(sky, vec3(0.010, 0.008, 0.018), 0.98 * clamp(comes * (1.0 - goes), 0.0, 1.0));
    return over(sky, FogColor.rgb, 1.0 - smoothstep(0.0, up > 0.0 ? 0.30 : 0.6, abs(up)));
}

// the stars go dim, and curtains of cold light hang over the frost and wave slowly: a white lower edge, rays of cyan above it
vec4 frost(vec3 dir, float up, ivec2 pixel, int side) {
    vec4 sky = over(vec4(0.0), vec3(0.004, 0.007, 0.013), 0.98);
    vec4 star = stars(pixel, 120 + side, 46, 0.12, BLUE);
    sky = over(sky, star.rgb, star.a * 0.4 * smoothstep(0.3, 0.6, up));
    // the day is the time's whole turn: everything goes round a whole number of times in it, so nothing jumps when it starts over
    float around = atan(dir.z, dir.x) / TURN, day = GameTime * TURN, light = 0.0, edge = 0.0;
    for (int i = 0; i < 3; i++) {
        float c = float(i), k = 2.0 + c;
        float bottom = 0.17 + 0.11 * c + 0.07 * sin(TURN * around * k + day * (6.0 + 2.0 * c) + 2.1 * c)
            + 0.03 * sin(TURN * around * (3.0 * k + 1.0) - day * 10.0);
        float rays = clamp(0.5 + 0.25 * sin(TURN * around * 53.0 + day * 38.0 + c) + 0.25 * sin(TURN * around * 97.0 - day * 25.0 + 2.0 * c)
            + 0.2 * sin(TURN * around * 173.0 + day * 59.0 + 3.0 * c), 0.0, 1.0);
        float part = smoothstep(0.25, 0.75, 0.5 + 0.5 * sin(TURN * around * (1.0 + c) + 3.0 * c + day * 2.0));
        float above = up - bottom;
        float curtain = above > 0.0 ? exp(-above / (0.06 + 0.10 * rays)) : exp(above * 80.0);
        light += curtain * part * (0.25 + 0.75 * rays);
        edge += exp(-abs(above) * 45.0) * part * rays;
    }
    vec3 colour = mix(vec3(0.47, 0.84, 0.86), vec3(0.88, 0.98, 1.0), clamp(0.2 + edge, 0.0, 1.0));
    sky = over(sky, colour, 0.85 * clamp(clamp(light, 0.0, 1.0) * step(-0.02, up), 0.0, 1.0));
    return over(sky, FogColor.rgb, 1.0 - smoothstep(-0.02, 0.16, up));
}

void main() {
    ivec2 pixel;
    int side;
    vec3 dir = onPixels(towards, pixel, side);
    float up = asin(clamp(dir.y, -1.0, 1.0)) / (0.25 * TURN);
    vec4 sky = ColorModulator.r > 0.0 ? shower(dir) : ColorModulator.g > 0.0 ? storm(dir, up) : frost(dir, up, pixel, side);
    fragColor = vec4(sky.rgb, sky.a * max(ColorModulator.r, max(ColorModulator.g, ColorModulator.b)));
}
