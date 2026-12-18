#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:globals.glsl>
#include <create_elsewhere:stars.glsl>

layout(location = 0) in vec3 towards;

layout(location = 0) out vec4 fragColor;

// a cogwheel drawn in stars: lit at the corners of its teeth, with faint lines between them
vec4 cog(vec3 dir, vec3 middle, float size, int teeth, float turned) {
    float ahead = dot(dir, middle);
    if (ahead < 0.2)
        return vec4(0.0);
    vec3 right = normalize(cross(middle, vec3(0.13, 1.0, 0.07))), up = cross(right, middle);
    vec2 at = vec2(dot(dir, right), dot(dir, up)) / ahead / size;
    if (dot(at, at) > 1.4)
        return vec4(0.0);
    // rounded to pixels, so that it is as coarse as the stars
    float grid = 150.0 * size;
    at = (floor(at * grid) + 0.5) / grid;
    float far = length(at), turn = (atan(at.y, at.x) + turned) / TURN * float(teeth), in01 = fract(turn);
    float thin = 0.8 / grid;
    bool out0 = in01 > 0.25 && in01 < 0.75;
    float rim = out0 ? 1.0 : 0.84;
    float beside = min(abs(in01 - 0.25), abs(in01 - 0.75)) * TURN / float(teeth) * far;
    float light = 0.0;
    if (abs(far - rim) < thin || beside < thin && far > 0.84 && far < 1.0 || abs(far - 0.3) < thin)
        light = 0.28;
    float spoke = abs(fract(turn * 6.0 / float(teeth)) - 0.5) * TURN / 6.0 * far;
    if (spoke < thin && far > 0.3 && far < 0.84)
        light = 0.16;
    // a star on each corner
    if (beside < 2.2 * thin && (abs(far - 1.0) < 2.2 * thin || abs(far - 0.84) < 2.2 * thin))
        light = 0.55 + 0.45 * pulse(300.0, floor(turn * 2.0) * 0.37);
    return vec4(mix(vec3(0.42, 0.29, 0.77), vec3(0.8, 0.95, 1.0), light), light);
}

void main() {
    vec3 dir = normalize(towards);
    vec3 size = abs(dir);
    vec2 onSide;
    int side;
    if (size.y >= size.x && size.y >= size.z) {
        onSide = dir.xz / size.y;
        side = dir.y > 0.0 ? 0 : 1;
    } else if (size.x >= size.z) {
        onSide = dir.zy / size.x;
        side = dir.x > 0.0 ? 2 : 3;
    } else {
        onSide = dir.xy / size.z;
        side = dir.z > 0.0 ? 4 : 5;
    }
    ivec2 pixel = ivec2(floor(onSide * 190.0));

    // now and then a strip of it slips sideways
    int strip = cellOf(pixel, 9).y;
    float slip = random(ivec3(strip, side, beat(5.0)));
    if (slip < 0.006)
        pixel.x += 6 + int(slip * 1500.0);

    // a band of haze and many small stars, from one horizon over the top to the other
    float band = 1.0 - abs(dot(dir, normalize(vec3(0.62, 0.38, -0.7)))) * 2.6;
    vec3 wide = dir * 5.0;
    float cloud = 0.6 * smoothNoise(wide.xy + wide.z * 1.7, 60) + 0.4 * smoothNoise(wide.zy * 2.6 - wide.x * 1.3, 61);
    float glow = clamp(band, 0.0, 1.0) * cloud + dither(pixel) * 0.12;
    vec3 colour = vec3(0.027, 0.020, 0.051);
    if (glow > 0.22) colour = vec3(0.047, 0.035, 0.090);
    if (glow > 0.34) colour = vec3(0.075, 0.051, 0.153);
    if (glow > 0.46) colour = vec3(0.110, 0.071, 0.235);
    if (glow > 0.58) colour = vec3(0.129, 0.114, 0.341);
    if (glow > 0.69) colour = vec3(0.094, 0.208, 0.400);

    vec4 small = stars(pixel, 40 + side, 7, 0.10 + 0.5 * clamp(glow, 0.0, 1.0));
    colour = mix(colour, small.rgb * 0.7, small.a);
    vec4 big = stars(cellOf(pixel, 2), 50 + side, 13, 0.30);
    colour = mix(colour, big.rgb, big.a);

    float turned = GameTime * TURN;
    vec4 wheel = cog(dir, normalize(vec3(0.5, 0.62, 0.45)), 0.46, 16, turned * 3.0);
    vec4 second = cog(dir, normalize(vec3(-0.17, 0.75, 0.62)), 0.26, 9, -turned * 16.0 / 3.0 + 0.1);
    vec4 third = cog(dir, normalize(vec3(-0.75, 0.42, -0.5)), 0.33, 12, turned * 4.0);
    colour += (wheel.rgb * wheel.a + second.rgb * second.a + third.rgb * third.a) * 0.8;

    fragColor = vec4(colour, ColorModulator.a);
}
