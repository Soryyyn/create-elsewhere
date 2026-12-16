#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:light.glsl>
#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:sample_lightmap.glsl>

layout(location = 0) in vec3 Position;
// rgb: where in the package, 0 to 1 along each side; a: how much of it is soaked with Gloam
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
// how many pixels the package is wide and high
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;

uniform sampler2D Sampler2;

layout(location = 0) out float sphericalVertexDistance;
layout(location = 1) out float cylindricalVertexDistance;
layout(location = 2) out vec4 litColor;
layout(location = 3) out vec4 inPackage;
layout(location = 4) out vec2 texCoord0;
layout(location = 5) out vec2 pixels;
layout(location = 6) out float shade;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    litColor = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, vec4(1.0)) * sample_lightmap(Sampler2, UV2);
    inPackage = Color;
    texCoord0 = UV0;
    pixels = vec2(UV1);
    shade = 0.85 + 0.15 * Normal.y - 0.12 * abs(Normal.x);
}
