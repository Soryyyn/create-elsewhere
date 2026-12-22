#ifndef CREATE_ELSEWHERE_STARS_GLSL
#define CREATE_ELSEWHERE_STARS_GLSL

// Near black violet with coloured stars, on a pixel grid. Colours are palettes/unstable_matter.gpl. Needs globals.glsl for the time.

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

// a star's colour: most are white or the colour of the depth, a few have one of the four streaks of Unstable Matter
vec3 starColour(float at, vec3 own) {
    if (at < 0.46) return own;
    if (at < 0.80) return vec3(0.86, 0.87, 1.0);
    if (at < 0.87) return vec3(0.969, 0.451, 0.859);
    if (at < 0.91) return vec3(0.506, 0.969, 0.690);
    if (at < 0.96) return vec3(0.545, 0.863, 0.969);
    return vec3(0.953, 0.686, 0.482);
}

// one star or none in each cell: a pixel, a plus, or a plus with long arms. Alpha 0 where there is none.
vec4 stars(ivec2 pixel, int layer, int cellSize, float share, vec3 own) {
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
    vec3 colour = starColour(random(ivec3(cell, layer * 16 + 5)), own);
    return vec4(mix(colour, vec3(1.0), far == 0 && arms > 0 ? 0.7 : 0.0) * light * (far == 2 ? 0.55 : 1.0), 1.0);
}

float smoothNoise(vec2 at, int layer) {
    vec2 low = floor(at), in01 = at - low;
    in01 = in01 * in01 * (3.0 - 2.0 * in01);
    ivec2 c = ivec2(low);
    return mix(mix(random(ivec3(c, layer)), random(ivec3(c + ivec2(1, 0), layer)), in01.x),
        mix(random(ivec3(c + ivec2(0, 1), layer)), random(ivec3(c + ivec2(1, 1), layer)), in01.x), in01.y);
}

// the sky is a cube with so many pixels from the middle of a side to its edge
const float GRID = 300.0;

// the direction one looks at there, and which pixel of the sky that is, on which side of the cube
vec3 onPixels(vec3 dir, out ivec2 pixel, out int side) {
    vec3 size = abs(dir);
    vec2 onSide;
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
    pixel = ivec2(floor(onSide * GRID));
    return normalize(dir);
}

// specks that fall, each with a tail above it, in columns round the eye
vec4 falling(float around, float up, float count, int layer, vec3 own) {
    ivec2 pixel = ivec2(floor(vec2(around * count, up * count / 4.0)));
    if (random(ivec3(pixel.x, layer, 2)) > 0.05)
        return vec4(0.0);
    float speed = 40.0 + 80.0 * random(ivec3(pixel.x, layer, 1));
    float loop = 120.0 + 200.0 * random(ivec3(pixel.x, layer, 3));
    float head = loop * fract(random(ivec3(pixel.x, layer, 4)) - GameTime * floor(speed));
    float behind = mod(float(pixel.y) - head, loop), tail = 5.0 + 10.0 * random(ivec3(pixel.x, layer, 5));
    if (behind > tail)
        return vec4(0.0);
    return vec4(own, 0.6 * (1.0 - behind / tail));
}

#endif
