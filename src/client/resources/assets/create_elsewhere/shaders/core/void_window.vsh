#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 5) in vec3 Normal;

layout(location = 0) out vec3 fromCamera;
layout(location = 1) out vec4 extra;
layout(location = 2) out vec2 onFace;
layout(location = 3) flat out vec3 facing;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    fromCamera = Position;
    extra = Color;
    onFace = UV0;
    facing = Normal;
}
