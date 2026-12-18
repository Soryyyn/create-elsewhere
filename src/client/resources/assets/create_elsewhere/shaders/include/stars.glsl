#ifndef CREATE_ELSEWHERE_STARS_GLSL
#define CREATE_ELSEWHERE_STARS_GLSL

// The void of the Ruins: near black violet with coloured stars, on a pixel grid. Colours are palettes/gloam.gpl and
// palettes/ruins.gpl. Needs globals.glsl for the time.

const float TURN = 6.2831853;

uint scramble(uint x) {
    x ^= x >> 16;
    x *= 0x45d9f3bu;
    x ^= x >> 16;
    x *= 0x45d9f3bu;
    return x ^ (x >> 16);
}

float random(ivec3 at) {
    return float(scramble(uint(at.x) ^ scramble(uint(at.y) ^ scramble(uint(at.z) + 0x9e3779b9u))) >> 8) / 16777216.0;
}

ivec2 cellOf(ivec2 pixel, int size) {
    return ivec2(floor(vec2(pixel) / float(size)));
}

// goes round a whole number of times a day, so it doesn't jump when the time starts over
float pulse(float timesADay, float phase) {
    return 0.5 + 0.5 * sin(TURN * (GameTime * timesADay + phase));
}

// counts up every few ticks
int beat(float ticks) {
    return int(floor(GameTime * 24000.0 / ticks));
}

vec3 streak(float at) {
    if (at < 0.22) return vec3(0.969, 0.451, 0.859);
    if (at < 0.42) return vec3(0.506, 0.969, 0.690);
    if (at < 0.64) return vec3(0.545, 0.863, 0.969);
    if (at < 0.80) return vec3(0.953, 0.686, 0.482);
    return vec3(0.93, 0.93, 1.0);
}

// one star or none in each cell: a pixel, a plus, or a plus with long arms. Alpha 0 where there is none.
vec4 stars(ivec2 pixel, int layer, int cellSize, float share) {
    ivec2 cell = cellOf(pixel, cellSize);
    if (random(ivec3(cell, layer * 16)) > share)
        return vec4(0.0);
    float kind = random(ivec3(cell, layer * 16 + 1));
    float room = float(cellSize - 6);
    ivec2 middle = ivec2(3) + ivec2(vec2(random(ivec3(cell, layer * 16 + 2)), random(ivec3(cell, layer * 16 + 3))) * room);
    ivec2 off = abs(pixel - cell * cellSize - middle);
    int far = off.x + off.y;
    int arms = kind < 0.62 ? 0 : kind < 0.93 ? 1 : 2;
    if (min(off.x, off.y) > 0 || far > arms)
        return vec4(0.0);
    float light = 0.45 + 0.55 * floor(pulse(200.0 + floor(kind * 300.0), random(ivec3(cell, layer * 16 + 4))) * 3.99) / 3.0;
    vec3 colour = streak(random(ivec3(cell, layer * 16 + 5)));
    return vec4(mix(colour, vec3(1.0), far == 0 && arms > 0 ? 0.7 : 0.0) * light * (far == 2 ? 0.55 : 1.0), 1.0);
}

float smoothNoise(vec2 at, int layer) {
    vec2 low = floor(at), in01 = at - low;
    in01 = in01 * in01 * (3.0 - 2.0 * in01);
    ivec2 c = ivec2(low);
    return mix(mix(random(ivec3(c, layer)), random(ivec3(c + ivec2(1, 0), layer)), in01.x),
        mix(random(ivec3(c + ivec2(0, 1), layer)), random(ivec3(c + ivec2(1, 1), layer)), in01.x), in01.y);
}

float dither(ivec2 pixel) {
    ivec2 p = pixel & 3;
    int v = ((p.x ^ p.y) & 1) * 8 + (p.y & 1) * 4 + (((p.x ^ p.y) >> 1) & 1) * 2 + ((p.y >> 1) & 1);
    return float(v) / 16.0;
}

// what lies behind the stars, in steps of Gloam's dark violets
vec3 haze(ivec2 pixel, float size, int layer) {
    vec2 at = vec2(pixel) / size;
    float n = 0.65 * smoothNoise(at, layer) + 0.35 * smoothNoise(at * 2.7, layer + 1);
    float step5 = clamp((n - 0.34) * 9.0 + dither(pixel) - 0.5, 0.0, 4.0);
    if (step5 < 1.0) return vec3(0.039, 0.031, 0.067);
    if (step5 < 2.0) return vec3(0.059, 0.047, 0.094);
    if (step5 < 3.0) return vec3(0.082, 0.063, 0.149);
    if (step5 < 3.9) return vec3(0.106, 0.078, 0.200);
    return vec3(0.137, 0.090, 0.278);
}

vec2 onPlane(vec3 at, vec3 normal) {
    vec3 n = abs(normal);
    return n.y > 0.5 ? at.xz : n.x > 0.5 ? at.zy : at.xy;
}

// the void seen through a window at this place: its stars lie on planes further and further behind it
vec3 window(vec3 fromCamera, vec3 normal) {
    vec3 world = vec3(CameraBlockPos & ivec3(1023)) - CameraOffset + fromCamera;
    vec3 into = normalize(fromCamera);
    into /= max(0.08, abs(dot(into, normal)));
    vec3 colour = haze(ivec2(floor(onPlane(world + into * 9.0, normal) * 5.0)), 34.0, 90);
    for (int i = 4; i >= 0; i--) {
        float behind = 0.35 + float(i * i) * 1.7;
        ivec2 pixel = ivec2(floor(onPlane(world + into * behind, normal) * 16.0 / (1.0 + behind * 0.09)));
        vec4 star = stars(pixel, 20 + i, 18 - i, 0.5);
        colour = mix(colour, star.rgb * (1.0 - float(i) * 0.11), star.a);
    }
    return colour;
}

#endif
