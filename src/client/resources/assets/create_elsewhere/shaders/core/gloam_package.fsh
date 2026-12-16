#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>
#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec4 litColor;
layout(location = 3) in vec4 inPackage;
layout(location = 4) in vec2 texCoord0;
layout(location = 5) in vec2 pixels;
layout(location = 6) in float shade;

layout(location = 0) out vec4 fragColor;

const vec3 DARK[3] = vec3[](vec3(0.059, 0.047, 0.094), vec3(0.082, 0.063, 0.149), vec3(0.106, 0.078, 0.200));
const vec3 RIM = vec3(0.239, 0.141, 0.510);
const vec3 LIGHT = vec3(0.788, 0.663, 1.000);
// how far the Gloam is over a pixel when the pixel has stopped glowing, of the package's height
const float GLOW = 0.4;
const float RAGGED = 0.22;

float random(vec3 at) {
    return fract(sin(dot(at, vec3(12.9898, 78.233, 37.719))) * 43758.5453);
}

void main() {
    vec4 texel = texture(Sampler0, texCoord0);
    if (texel.a < 0.1) {
        discard;
    }

    vec3 size = pixels.xyx;
    vec3 pixel = clamp(floor(inPackage.xyz * size), vec3(0.0), size - 1.0);
    float soaked = inPackage.a * (1.0 + RAGGED + GLOW) - (pixel.y + random(pixel) * RAGGED * size.y) / size.y;

    vec3 color = texel.rgb * litColor.rgb;
    if (soaked > 0.0) {
        float ticks = GameTime * 24000.0;
        float drift = sin(pixel.x * 0.7 + ticks * 0.11) + sin(pixel.z * 0.6 - ticks * 0.09) + sin(pixel.y * 0.8 - ticks * 0.16);
        vec3 gloam = DARK[int(clamp(floor(drift * 0.5 + 1.5), 0.0, 2.0))];
        vec3 atEnd = vec3(lessThan(pixel, vec3(0.5))) + vec3(greaterThan(pixel, size - 1.5));
        if (atEnd.x + atEnd.y + atEnd.z > 1.5) {
            gloam = RIM;
        }
        float cooled = min(1.0, soaked / GLOW);
        color = mix(mix(LIGHT, RIM, min(1.0, cooled * 2.0)), gloam * shade, smoothstep(0.3, 1.0, cooled));
    }

    fragColor = apply_fog(vec4(color, 1.0), sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
