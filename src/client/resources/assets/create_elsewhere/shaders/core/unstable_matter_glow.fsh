#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:oit.glsl>

layout(location = 0) in float sphericalVertexDistance;
layout(location = 1) in float cylindricalVertexDistance;
layout(location = 2) in vec4 vertexColor;
layout(location = 3) in vec2 fromMiddle;

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

void main() {
    #ifdef BLOCKS
    vec2 pixel = floor(fromMiddle * 16.0);
    vec2 toMiddle = inverse(mat2(dFdx(fromMiddle), dFdy(fromMiddle))) * ((pixel + 0.5) / 16.0 - fromMiddle);
    vec4 color = clamp(vertexColor + dFdx(vertexColor) * toMiddle.x + dFdy(vertexColor) * toMiddle.y, 0.0, 1.0);
    float left = min(pixel.x, pixel.y) < 1.0 || max(pixel.x, pixel.y) > 14.0 ? 1.3 : 1.0;
    #else
    vec4 color = vertexColor;
    float left = max(0.0, 1.0 - length(fromMiddle));
    #endif
    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    // it adds to what is behind it, so fog only takes it away
    float light = left * left * color.a * (1.0 - fog);

    #ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, light);
    #elif defined(OIT_ACCUMULATE)
    fragColor = sampleColorForAccumulation(vec4(color.rgb * light, 1.0));
    #else
    fragColor = vec4(color.rgb * light, 1.0);
    #endif
}
