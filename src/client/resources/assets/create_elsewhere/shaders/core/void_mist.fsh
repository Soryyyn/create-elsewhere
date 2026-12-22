#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <create_elsewhere:mist.glsl>

layout(location = 0) in vec3 at;
layout(location = 1) in vec4 colour;

layout(location = 0) out vec4 fragColor;

void main() {
    if (distance(at, Bubble.xyz) < Bubble.w)
        discard;
    float far = length(at);
    vec4 mist = mix(colour, Far, smoothstep(0.35 * Corner.w, 0.95 * Corner.w, far));
    float melted = smoothstep(0.45 * Shape.w, 0.95 * Shape.w, far);
    fragColor = vec4(mix(mist.rgb, FogColor.rgb, FogColor.a * linear_fog_value(far, FogEnvironmentalStart, FogEnvironmentalEnd)), mist.a * (1.0 - melted));
}
